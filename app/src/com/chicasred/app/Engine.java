package com.chicasred.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Actividad de la red: se genera al abrir / 🔄 (sin servidor), con tope para cuidar la cuota gratis. Máx. ~4 llamadas por ronda. */
final class Engine {
    static final Random R = new Random();
    static volatile boolean running = false;

    static String id() { return Long.toString(System.currentTimeMillis(), 36) + Integer.toString(R.nextInt(1296), 36); }

    /** Devuelve mensaje para toast o null. */
    static String maybeRun(Context c, boolean manual) {
        Prefs p = new Prefs(c);
        if (!manual && !p.flag("auto", true)) return null;
        long last = Store.get(c).optLong("lastGen", 0), gap = manual ? Cfg.MANUAL_MIN_GAP : Cfg.AUTO_MIN_GAP, now = System.currentTimeMillis();
        if (running) return manual ? "Ya están en eso, espérate tantito ⏳" : null;
        if (now - last < gap) return manual ? "Ahorita no, déjalas descansar " + Math.max(1, (gap - (now - last)) / 60000) + " min (cuida tu cuota gratis)" : null;
        running = true;
        try { Store.get(c).put("lastGen", now); Store.save(c); } catch (Exception ignored) { }
        try { return run(c); } finally { running = false; }
    }

    static String run(Context c) {
        List<Personas.P> all = new ArrayList<>(Personas.all(c)); Collections.shuffle(all);
        int ok = 0; String err = null;
        // 1) una publicación nueva (+ historia) de alguien que no publicó al último
        JSONArray posts = Store.posts(c); String lastWho = posts.length() > 0 ? posts.optJSONObject(0).optString("who") : "";
        Personas.P w = all.get(0).id.equals(lastWho) ? all.get(1) : all.get(0);
        try { newPost(c, w); ok++; } catch (Exception e) { err = e.getMessage(); }
        // 2) dos comentarios: primero a publicaciones de Alfredo sin comentar
        for (int i = 0; i < 2; i++) {
            JSONObject target = pickTarget(c); if (target == null) break;
            Personas.P who = pickCommenter(c, target, all);
            if (who == null) break;
            try { comment(c, target, who); ok++; } catch (Exception e) { err = e.getMessage(); break; }
        }
        // 3) likes al azar (sin llamada)
        randomLikes(c, all);
        Store.save(c);
        return ok > 0 ? null : ("No pudieron publicar: " + (err == null ? "sin llaves" : err) + ". Revisa tus llaves en ⚙");
    }

    static JSONObject pickTarget(Context c) {
        JSONArray a = Store.posts(c);
        for (int i = 0; i < Math.min(a.length(), 10); i++) { JSONObject p = a.optJSONObject(i); if (p != null && "me".equals(p.optString("who")) && p.optJSONArray("comments").length() < 3) return p; }
        List<JSONObject> l = new ArrayList<>();
        for (int i = 0; i < Math.min(a.length(), 6); i++) { JSONObject p = a.optJSONObject(i); if (p != null && p.optJSONArray("comments").length() < 4) l.add(p); }
        return l.isEmpty() ? null : l.get(R.nextInt(l.size()));
    }
    static Personas.P pickCommenter(Context c, JSONObject post, List<Personas.P> all) {
        JSONArray cm = post.optJSONArray("comments");
        for (Personas.P p : all) {
            if (p.id.equals(post.optString("who"))) continue;
            boolean done = false; for (int i = 0; i < cm.length(); i++) if (p.id.equals(cm.optJSONObject(i).optString("who"))) done = true;
            if (!done) return p;
        }
        return null;
    }

    static String safe(String t) throws Exception { if (Guard.badOutput(t)) throw new Exception("respuesta descartada por el filtro"); return t; }

    static void newPost(Context c, Personas.P w) throws Exception {
        String sys = Personas.system(c, w, "post");
        List<Ai.Msg> m = new ArrayList<>();
        m.add(new Ai.Msg("user", "Haz tu publicación nueva. Devuelve SOLO JSON así: {\"texto\":\"tu publicación\",\"foto\":\"descripción corta EN INGLÉS de una foto SIN PERSONAS que acompaña el post (un lugar, comida, objeto, paisaje, tu moto, tu café...) o vacío\",\"historia\":\"frase cortita para tu historia\"}"));
        String r = Ai.complete(c, sys, m, 300, true);
        String texto = r, foto = "", hist = "";
        try { int a = r.indexOf('{'), b = r.lastIndexOf('}'); JSONObject j = new JSONObject(r.substring(a, b + 1)); texto = j.optString("texto", r); foto = j.optString("foto", ""); hist = j.optString("historia", ""); } catch (Exception ignored) { }
        texto = safe(Ai.clean(texto));
        JSONObject p = new JSONObject();
        p.put("id", id()).put("who", w.id).put("text", texto).put("t", System.currentTimeMillis()).put("likes", new JSONArray()).put("comments", new JSONArray());
        if (new Prefs(c).flag("fotos", true) && !Guard.imgBlocked(foto)) p.put("img", Img.polliUrl(foto, R.nextInt(99999)));
        Store.addPost(c, p);
        if (!hist.trim().isEmpty() && !Guard.badOutput(hist)) Store.addStory(c, w.id, Ai.clean(hist));
    }

    static void comment(Context c, JSONObject post, Personas.P who) throws Exception {
        String me = new Prefs(c).me();
        String author = "me".equals(post.optString("who")) ? me : Personas.get(c, post.optString("who")).nombre;
        StringBuilder ctx = new StringBuilder("Publicación de " + author + ": «" + post.optString("text") + "»");
        JSONArray cm = post.optJSONArray("comments");
        for (int i = 0; i < cm.length(); i++) { JSONObject x = cm.optJSONObject(i); ctx.append("\n").append(name(c, x.optString("who"))).append(" comentó: ").append(x.optString("text")); }
        ctx.append("\n\nEscribe SOLO tu comentario.");
        List<Ai.Msg> m = new ArrayList<>(); m.add(new Ai.Msg("user", ctx.toString()));
        String t = safe(Ai.complete(c, Personas.system(c, who, "comentario"), m, 160, false));
        synchronized (Store.class) {
            cm.put(new JSONObject().put("who", who.id).put("text", t).put("t", System.currentTimeMillis()));
            JSONArray likes = post.optJSONArray("likes"); boolean has = false; for (int i = 0; i < likes.length(); i++) if (who.id.equals(likes.optString(i))) has = true;
            if (!has) likes.put(who.id);
        }
        Store.save(c);
    }
    static String name(Context c, String id) { if ("me".equals(id)) return new Prefs(c).me(); Personas.P p = Personas.get(c, id); return p == null ? id : p.nombre; }

    static void randomLikes(Context c, List<Personas.P> all) {
        JSONArray a = Store.posts(c);
        for (int i = 0; i < Math.min(a.length(), 8); i++) {
            JSONObject p = a.optJSONObject(i); if (p == null) continue; JSONArray likes = p.optJSONArray("likes");
            for (Personas.P g : all) {
                if (g.id.equals(p.optString("who")) || R.nextInt(4) != 0) continue;
                boolean has = false; for (int k = 0; k < likes.length(); k++) if (g.id.equals(likes.optString(k))) has = true;
                if (!has) likes.put(g.id);
            }
        }
    }

    /** Alfredo publicó: 2-3 chicas reaccionan (likes + comentarios). */
    static void reactToMine(Context c, JSONObject post) {
        List<Personas.P> all = new ArrayList<>(Personas.all(c)); Collections.shuffle(all);
        JSONArray likes = post.optJSONArray("likes");
        for (int i = 0; i < 5; i++) likes.put(all.get(i).id);
        int n = 2 + R.nextInt(2);
        for (int i = 0; i < n; i++) { try { comment(c, post, all.get(i)); } catch (Exception e) { break; } }
        Store.save(c);
    }
}
