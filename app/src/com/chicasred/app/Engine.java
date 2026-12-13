package com.chicasred.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Actividad de la red (sin servidor): al abrir / 🔄 / job ligero. Todo con tope diario para cuidar la cuota gratis. */
final class Engine {
    static final Random R = new Random();
    static volatile boolean running = false;
    interface Step { void done(); }

    static String id() { return Long.toString(System.currentTimeMillis(), 36) + Integer.toString(R.nextInt(1296), 36); }
    static String name(Context c, String id) { if ("me".equals(id)) return new Prefs(c).me(); Personas.P p = Personas.get(c, id); return p == null ? id : p.nombre; }
    static String safe(String t) throws Exception { if (Guard.badOutput(t)) throw new Exception("respuesta descartada por el filtro"); return t; }

    static String maybeRun(Context c, boolean manual, Step step) {
        Prefs p = new Prefs(c);
        if (!manual && !p.flag("auto", true)) return null;
        long last = Store.get(c).optLong("lastGen", 0), gap = manual ? Cfg.MANUAL_MIN_GAP : Cfg.AUTO_MIN_GAP, now = System.currentTimeMillis();
        if (running) return manual ? "Ya están en eso, espérate tantito ⏳" : null;
        if (now - last < gap) return manual ? "Déjalas descansar " + Math.max(1, (gap - (now - last)) / 60000) + " min (cuida tu cuota gratis)" : null;
        if (!Store.spend(c, 5)) return manual ? "Ya gastaron su cuota de hoy 😴 mañana siguen (tope " + Cfg.DAILY_AUTO_CALLS + ")" : null;
        running = true;
        try { Store.get(c).put("lastGen", now); Store.save(c); } catch (Exception ignored) { }
        try { return run(c, step); } finally { running = false; }
    }

    static String run(Context c, Step step) {
        List<Personas.P> all = new ArrayList<>(Personas.all(c)); Collections.shuffle(all);
        int ok = 0; String err = null;
        JSONArray posts = Store.posts(c); String lastWho = posts.length() > 0 ? posts.optJSONObject(0).optString("who") : "";
        Personas.P w = all.get(0).id.equals(lastWho) ? all.get(1) : all.get(0);
        try { newPost(c, w); ok++; if (step != null) step.done(); } catch (Exception e) { err = e.getMessage(); }
        for (int i = 0; i < 2; i++) {
            JSONObject target = pickTarget(c); if (target == null) break;
            Personas.P who = pickCommenter(c, target, all); if (who == null) break;
            try { comment(c, target, who, null); ok++; if (step != null) step.done(); } catch (Exception e) { err = e.getMessage(); break; }
        }
        randomLikes(c, all); maybeFollows(c, all);
        if (R.nextInt(3) == 0) { try { if (dmFirst(c) != null) ok++; } catch (Exception ignored) { } }
        Store.save(c);
        return ok > 0 ? null : ("No pudieron publicar: " + (err == null ? "sin llaves" : err) + ". Revisa tus llaves en ⚙");
    }

    static JSONObject pickTarget(Context c) {
        JSONArray a = Store.posts(c);
        for (int i = 0; i < Math.min(a.length(), 10); i++) { JSONObject p = a.optJSONObject(i); if (p != null && "me".equals(p.optString("who")) && p.optJSONArray("comments").length() < 5) return p; }
        List<JSONObject> l = new ArrayList<>();
        for (int i = 0; i < Math.min(a.length(), 6); i++) { JSONObject p = a.optJSONObject(i); if (p != null && p.optJSONArray("comments").length() < 5) l.add(p); }
        return l.isEmpty() ? null : l.get(R.nextInt(l.size()));
    }
    static Personas.P pickCommenter(Context c, JSONObject post, List<Personas.P> all) {
        JSONArray cm = post.optJSONArray("comments"); String lastWho = cm.length() > 0 ? cm.optJSONObject(cm.length() - 1).optString("who") : "";
        // primero alguien con relación fuerte con la autora o con quien comentó al último (para que se arme el pleito/cotorreo)
        for (Personas.P p : all) {
            if (p.id.equals(post.optString("who")) || p.id.equals(lastWho)) continue;
            if (!lastWho.isEmpty() && !"me".equals(lastWho) && !Store.relPair(c, p.id, lastWho).isEmpty() && R.nextBoolean()) return p;
        }
        for (Personas.P p : all) {
            if (p.id.equals(post.optString("who")) || p.id.equals(lastWho)) continue;
            int mine = 0; for (int i = 0; i < cm.length(); i++) if (p.id.equals(cm.optJSONObject(i).optString("who"))) mine++;
            if (mine == 0) return p;
        }
        return null;
    }

    static void newPost(Context c, Personas.P w) throws Exception {
        String sys = Personas.system(c, w, "post");
        List<Ai.Msg> m = new ArrayList<>();
        m.add(new Ai.Msg("user", "Haz tu publicación nueva. Devuelve SOLO JSON así: {\"texto\":\"tu publicación\",\"foto\":\"descripción corta EN INGLÉS de una foto SIN PERSONAS que acompaña el post (un lugar, comida, objeto, paisaje, tu moto, tu café...) o vacío\",\"historia\":\"frase cortita para tu historia\"}"));
        String r = Ai.complete(c, sys, m, 300, true);
        String texto = r, foto = "", hist = "";
        try { int a = r.indexOf('{'), b = r.lastIndexOf('}'); JSONObject j = new JSONObject(r.substring(a, b + 1)); texto = j.optString("texto", r); foto = j.optString("foto", ""); hist = j.optString("historia", ""); } catch (Exception ignored) { }
        texto = safe(Ai.clean(texto));
        JSONObject p = new JSONObject();
        p.put("id", id()).put("who", w.id).put("text", texto).put("t", System.currentTimeMillis()).put("likes", new JSONArray()).put("comments", new JSONArray()).put("crowdLikes", 20 + R.nextInt(300));
        if (new Prefs(c).flag("fotos", true) && !Guard.imgBlocked(foto)) p.put("img", Img.polliUrl(foto, R.nextInt(99999))).put("desc", foto);
        Store.addPost(c, p);
        if (!hist.trim().isEmpty() && !Guard.badOutput(hist)) Store.addStory(c, w.id, Ai.clean(hist));
    }

    /** Un comentario en personaje. replyTo = índice del comentario al que contesta (o null = elige ella). */
    static void comment(Context c, JSONObject post, Personas.P who, Integer replyTo) throws Exception {
        String me = new Prefs(c).me(); String authorId = post.optString("who");
        String author = name(c, authorId);
        StringBuilder ctx = new StringBuilder("Publicación de " + author + ": «" + post.optString("text") + "»");
        if (!post.optString("desc").isEmpty()) ctx.append("\nLA FOTO (tú la ves así): ").append(post.optString("desc"));
        if (!"me".equals(authorId)) { String r = Store.relPair(c, who.id, authorId); if (!r.isEmpty()) ctx.append("\n(Tú y ").append(author).append(" son ").append(r).append(".)"); }
        JSONArray cm = post.optJSONArray("comments");
        for (int i = Math.max(0, cm.length() - 8); i < cm.length(); i++) { JSONObject x = cm.optJSONObject(i); ctx.append("\n#").append(i).append(" ").append(name(c, x.optString("who"))).append(" comentó: ").append(x.optString("text")); }
        ctx.append("\n\nEscribe tu comentario. Si quieres contestarle a alguien de los comentarios (pelear, defender, burlarte, apoyar), empieza con @Nombre. ");
        if ("me".equals(authorId)) ctx.append("Es la publicación de ").append(me).append(": reacciona a lo que se ve en la foto y a lo que escribió, según lo que es él para ti. ");
        ctx.append("Devuelve SOLO JSON: {\"c\":\"tu comentario corto\",\"a\":número del comentario al que contestas o -1}");
        List<Ai.Msg> m = new ArrayList<>(); m.add(new Ai.Msg("user", ctx.toString()));
        String r = Ai.complete(c, Personas.system(c, who, "comentario"), m, 180, true);
        String t = r; int a = -1;
        try { int i1 = r.indexOf('{'), i2 = r.lastIndexOf('}'); JSONObject j = new JSONObject(r.substring(i1, i2 + 1)); t = j.optString("c", r); a = j.optInt("a", -1); } catch (Exception ignored) { }
        if (replyTo != null) a = replyTo;
        t = safe(Ai.clean(t));
        synchronized (Store.class) {
            JSONObject x = new JSONObject().put("who", who.id).put("text", t).put("t", System.currentTimeMillis());
            if (a >= 0 && a < cm.length()) x.put("re", a);
            cm.put(x); Store.like(post, who.id, true);
            if ("me".equals(authorId)) Store.activity(c, "comment", who.id, "comentó: " + Memory.cut(t, 80), post.optString("id"));
            else if (a >= 0 && a < cm.length() && "me".equals(cm.optJSONObject(a).optString("who"))) Store.activity(c, "reply", who.id, "te contestó: " + Memory.cut(t, 80), post.optString("id"));
        }
        Store.save(c);
    }

    static void randomLikes(Context c, List<Personas.P> all) {
        JSONArray a = Store.posts(c);
        for (int i = 0; i < Math.min(a.length(), 8); i++) {
            JSONObject p = a.optJSONObject(i); if (p == null) continue;
            for (Personas.P g : all) { if (g.id.equals(p.optString("who")) || R.nextInt(4) != 0) continue; Store.like(p, g.id, true); }
        }
    }
    static void maybeFollows(Context c, List<Personas.P> all) {
        for (Personas.P g : all) if (!Store.follows(c, g.id) && (Store.aff(c, g.id) >= 20 || R.nextInt(5) == 0)) { Store.follow(c, g.id); break; }
    }

    /** Alfredo publicó: ven la foto, le dan like, comentan y se contestan entre ellas, lo siguen; luego stats + veredicto. */
    static void reactToMine(Context c, JSONObject post, Step step) {
        try {
            if (post.has("photo") && !post.has("desc")) {
                byte[] jpg = Img.forVision(c, post.optString("photo"));
                String d = jpg == null ? "" : Ai.vision(c, jpg);
                if (d.contains("POSIBLE MENOR")) d = "una foto (no la describo a detalle)";
                if (!d.isEmpty()) { post.put("desc", d); Store.save(c); }
            }
        } catch (Exception ignored) { }
        List<Personas.P> all = new ArrayList<>(Personas.all(c));
        // primero las que tienen más afinidad / relación con él
        Collections.shuffle(all); all.sort((x, y) -> Integer.compare(score(c, y), score(c, x)));
        for (int i = 0; i < Math.min(all.size(), 5 + R.nextInt(5)); i++) Store.like(post, all.get(i).id, true);
        if (step != null) step.done();
        int n = 3 + R.nextInt(2);
        for (int i = 0; i < n; i++) {
            Personas.P who = i < 2 ? all.get(i) : pickCommenter(c, post, all);
            if (who == null) break;
            try { comment(c, post, who, null); if (step != null) step.done(); } catch (Exception e) { break; }
        }
        maybeFollows(c, all);
        Social.stats(c, post); Store.activity(c, "stats", "me", "Tu publicación: " + post.optString("verdict") + " · " + post.optInt("reach") + " cuentas alcanzadas", post.optString("id"));
        Store.save(c); if (step != null) step.done();
    }
    static int score(Context c, Personas.P p) { return Store.aff(c, p.id) + (Store.relMe(c, p.id).isEmpty() ? 0 : 25); }

    /** Alfredo comentó: la autora (si es chica) y/o alguien más le contesta. */
    static void replyToMine(Context c, JSONObject post, int myIdx) {
        List<Personas.P> who = new ArrayList<>();
        Personas.P author = Personas.get(c, post.optString("who")); if (author != null) who.add(author);
        List<Personas.P> all = new ArrayList<>(Personas.all(c)); Collections.shuffle(all);
        for (Personas.P p : all) if (who.size() < 2 && !who.contains(p) && R.nextBoolean()) who.add(p);
        if (who.isEmpty()) who.add(all.get(0));
        for (Personas.P p : who) { try { comment(c, post, p, myIdx); } catch (Exception e) { break; } }
    }

    /** Una chica le escribe primero a Alfredo. Devuelve su id o null. Tope diario. */
    /** v2.4 frecuencia: poco / normal / mucho (por defecto mucho). {máx por día, horas mínimas entre una y otra} */
    static String dmFreq(Context c) { String f = new Prefs(c).str("dm_freq", "mucho"); return f.equals("poco") || f.equals("normal") ? f : "mucho"; }
    static int dmCap(Context c) { String f = dmFreq(c); return f.equals("poco") ? 3 : f.equals("normal") ? 6 : 12; }
    static long dmGap(Context c) { String f = dmFreq(c); return (f.equals("poco") ? 4 : f.equals("normal") ? 2 : 1) * 3600_000L - 10 * 60_000L; }
    static boolean quietHours() { int h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY); return h >= 1 && h < 8; }

    /** Una chica le escribe primero a Alfredo. Devuelve su id o null. Tope diario según frecuencia, rotando chicas, sin horas de descanso 1–8 AM. */
    static String dmFirst(Context c) {
        if (quietHours()) return null;
        if (Store.dmFirstToday(c) >= dmCap(c)) return null;
        long lastDm = Store.get(c).optLong("lastDmFirst", 0);
        if (System.currentTimeMillis() - lastDm < dmGap(c)) return null;
        String lastGirl = Store.get(c).optString("lastDmGirl", "");
        List<Personas.P> all = new ArrayList<>(Personas.all(c)); Collections.shuffle(all);
        all.sort((x, y) -> Integer.compare(score(c, y) + R.nextInt(30), score(c, x) + R.nextInt(30)));
        Personas.P g = all.get(0); if (g.id.equals(lastGirl) && all.size() > 1) g = all.get(1);
        String me = new Prefs(c).me(); boolean adult = new Prefs(c).adult();
        List<Ai.Msg> h = new ArrayList<>(); JSONArray a = Store.chat(c, g.id);
        StringBuilder ctx = new StringBuilder();
        for (int i = Math.max(0, a.length() - 6); i < a.length(); i++) { JSONObject m = a.optJSONObject(i); ctx.append(name(c, m.optString("from"))).append(": ").append(m.optString("text")).append("\n"); }
        h.add(new Ai.Msg("user", (ctx.length() > 0 ? "Así quedó su último chat:\n" + ctx + "\n" : "Todavía no han platicado por privado.\n")
                + "Ahora TÚ le escribes primero a " + me + " por privado, de la nada, como amiga real: usa lo que RECUERDAS de él (datos, momentos juntos, chistes internos, lo que le gusta) para hacer un recuerdo, una indirecta" + (adult ? " o un coqueteo subido de tono según el nivel +21" : " o coquetear suave") + ", por algo que viste en la red o un chisme del grupo. 1 o 2 mensajes cortos, con tu estilo. "
                + "NUNCA le reclames que no contesta, que está callado o que no te escribe; si no ha contestado, sigue como si nada con algo nuevo. Solo el texto."));
        try {
            String t = safe(Ai.complete(c, Personas.system(c, g, "dm"), h, 220, false));
            if (Talk.complainsSilence(t)) return null;
            Store.addMsg(c, g.id, g.id, t, null); Store.setUnread(c, g.id, Store.unread(c, g.id) + 1);
            Store.dmFirstInc(c); Store.get(c).put("lastDmFirst", System.currentTimeMillis()); Store.get(c).put("lastDmGirl", g.id); Store.save(c);
            Notif.dm(c, g, t);
            return g.id;
        } catch (Exception e) { return null; }
    }
}
