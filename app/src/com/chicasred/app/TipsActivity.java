package com.chicasred.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

/** Tablero Tips / Hallazgos: tarjetas sacadas de la discusión del grupo. ⭐ Me interesa → profundizar; descartar. */
public class TipsActivity {
    static String filter = "nuevos"; static boolean visitMarked; static long visitStart;
    static void endVisit(android.content.Context c) { if (!visitMarked) return; visitMarked = false; try { Store.get(c).put("tipsVisit", System.currentTimeMillis()); } catch (Exception ignored) { } Store.save(c); }
    static int newCount(android.content.Context c) { JSONArray a = Store.tips(c); long v = visitMarked ? visitStart : Store.get(c).optLong("tipsVisit", 0); int n = 0; for (int i = 0; i < a.length(); i++) { JSONObject t = a.optJSONObject(i); if (t.optLong("t") > v && !t.optBoolean("discarded")) n++; } return n; }
    static String when(long t) { java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("d MMM, HH:mm", new java.util.Locale("es", "MX")); return f.format(new java.util.Date(t)); }

    static void render(MainActivity a, LinearLayout content) {
        JSONArray tips = Store.tips(a);
        if (!visitMarked) { visitMarked = true; visitStart = Store.get(a).optLong("tipsVisit", 0); }
        LinearLayout chips = Ui.row(a); chips.setPadding(Ui.dp(a, 10), Ui.dp(a, 4), Ui.dp(a, 10), Ui.dp(a, 6));
        int nuevos = Research.newCount(a);
        for (String[] f : new String[][]{{"nuevos", "✨ Nuevos" + (nuevos > 0 ? " (" + nuevos + ")" : "")}, {"todos", "Todos"}, {"star", "⭐ Me interesan"}, {"desc", "Descartados"}}) {
            TextView c = Ui.text(a, f[1], 13, filter.equals(f[0]) ? 0xFFFFFFFF : Ui.DIM, true); c.setPadding(Ui.dp(a, 12), Ui.dp(a, 6), Ui.dp(a, 12), Ui.dp(a, 6));
            c.setBackground(Ui.round(filter.equals(f[0]) ? Ui.PURPLE : Ui.CARD2, 16, a)); c.setOnClickListener(v -> { filter = f[0]; a.render(); });
            chips.addView(c, Ui.m(Ui.wrap(), a, 0, 0, 6, 0));
        }
        content.addView(chips, Ui.full());
        LinearLayout act = Ui.row(a); act.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 6));
        TextView go = Ui.btn(a, "🔬 Nueva ronda de investigación", Ui.PINK);
        go.setOnClickListener(v -> {
            String gid = "grupo"; Talk.setSerious(a, gid, true); if (Talk.topic(a, gid).isEmpty() || Engine.R.nextBoolean()) Talk.setTopic(a, gid, Research.pickTopic(a, Talk.topic(a, gid)));
            Ui.go(a, new Intent(a, ChatActivity.class).putExtra("id", gid).putExtra("auto", true));
        });
        act.addView(go, Ui.weight()); content.addView(act, Ui.full());
        LinearLayout act2 = Ui.row(a); act2.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 6));
        TextView sp = Ui.btn(a, "🕷️ Araña (captura)", 0xFF2E2350); sp.setOnClickListener(v -> Ui.go(a, new Intent(a, SpiderActivity.class)));
        TextView sh = Ui.btn(a, "🛡️ ¿Me están manipulando?", 0xFF2E2350); sh.setOnClickListener(v -> Ui.go(a, new Intent(a, ShieldActivity.class)));
        act2.addView(sp, Ui.m(Ui.weight(), a, 0, 0, 6, 0)); act2.addView(sh, Ui.weight()); content.addView(act2, Ui.full());
        TextView note = Ui.text(a, "💡 Ideas que salen de la discusión entre varias chicas, cada una desde su especialidad. Etiquetas: ✅ verificado (con fuente que puedes abrir), 🧪 hipótesis (hay que probarla), ❓ suposición (depende de algo que no sabemos).", 12, Ui.DIM, false);
        note.setPadding(Ui.dp(a, 14), 0, Ui.dp(a, 14), Ui.dp(a, 6)); content.addView(note, Ui.full());
        int shown = 0;
        for (int i = tips.length() - 1; i >= 0; i--) {
            JSONObject t = tips.optJSONObject(i);
            boolean disc = t.optBoolean("discarded"), star = t.optBoolean("star"), nw = t.optLong("t") > visitStart && !disc;
            if (filter.equals("nuevos") && !nw) continue;
            if (filter.equals("todos") && disc) continue;
            if (filter.equals("star") && (!star || disc)) continue;
            if (filter.equals("desc") && !disc) continue;
            content.addView(card(a, t, nw), Ui.m(Ui.full(), a, 12, 4, 12, 8)); shown++;
        }
        if (shown == 0) {
            String msg = filter.equals("nuevos") ? "No hay tips nuevos desde tu última visita.\n\nDale «🔬 Nueva ronda» o prende ▶️ Auto en modo 🧠 Serio en el grupo: cada 6 turnos sacan tips de lo que discuten." : "Nada por aquí todavía.";
            TextView e = Ui.text(a, msg, 15, Ui.DIM, false); e.setGravity(Gravity.CENTER); e.setPadding(Ui.dp(a, 24), Ui.dp(a, 30), Ui.dp(a, 24), 0); content.addView(e, Ui.full());
        }
        // "nuevos" = los que llegaron después de la visita anterior; al salir de la app se marca la visita
    }

    static View card(MainActivity a, JSONObject t, boolean nw) {
        LinearLayout c = Ui.col(a); c.setBackground(Ui.stroke(Ui.CARD, nw ? Ui.PINK : 0xFF2E2350, 16, a)); c.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 10));
        LinearLayout top = Ui.row(a);
        TextView tag = Ui.text(a, "# " + t.optString("topic"), 12, Ui.CYAN, true); tag.setBackground(Ui.round(Ui.CARD2, 8, a)); tag.setPadding(Ui.dp(a, 8), Ui.dp(a, 2), Ui.dp(a, 8), Ui.dp(a, 2)); top.addView(tag);
        if (nw) { TextView n = Ui.text(a, "NUEVO", 11, 0xFFFFFFFF, true); n.setBackground(Ui.round(Ui.PINK, 8, a)); n.setPadding(Ui.dp(a, 6), Ui.dp(a, 1), Ui.dp(a, 6), Ui.dp(a, 1)); top.addView(n, Ui.m(Ui.wrap(), a, 6, 0, 0, 0)); }
        TextView d = Ui.text(a, when(t.optLong("t")), 12, Ui.DIM, false); d.setGravity(Gravity.END); top.addView(d, Ui.weight());
        c.addView(top, Ui.full());
        c.addView(Ui.text(a, ("spider".equals(t.optString("kind")) ? "🕷️ Respuesta chida: " : "") + t.optString("title"), 17.5f, Ui.TXT, true), Ui.m(Ui.full(), a, 0, 6, 0, 4));
        if (t.optString("photo").length() > 0 && new java.io.File(t.optString("photo")).exists()) { android.widget.ImageView th = new android.widget.ImageView(a); th.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP); th.setBackground(Ui.round(Ui.CARD2, 10, a)); th.setClipToOutline(true); Img.file(a, t.optString("photo"), th, 400); c.addView(th, Ui.m(Ui.lp(Ui.dp(a, 110), Ui.dp(a, 110)), a, 0, 0, 0, 6)); }
        TextView s = Ui.text(a, t.optString("summary"), 14.5f, 0xFFE6DDF7, false); s.setTextIsSelectable(true); c.addView(s, Ui.full());
        JSONArray pts = t.optJSONArray("points");
        if (pts != null) for (int i = 0; i < pts.length(); i++) { JSONObject q = pts.optJSONObject(i); TextView pt = Ui.text(a, lblIcon(q.optString("tipo")) + " " + q.optString("txt"), 13.5f, 0xFFE6DDF7, false); c.addView(pt, Ui.m(Ui.full(), a, 0, 4, 0, 0)); }
        c.addView(labelRow(a, t), Ui.m(Ui.full(), a, 0, 8, 0, 0));
        JSONArray who = t.optJSONArray("who"); LinearLayout w = Ui.row(a);
        TextView lc = Ui.text(a, "Lo construyeron (cada una desde su especialidad):", 12, Ui.DIM, false); c.addView(lc, Ui.m(Ui.full(), a, 0, 8, 0, 2));
        LinearLayout faces = Ui.row(a); LinearLayout lines = Ui.col(a);
        if (who != null) for (int i = 0; i < who.length(); i++) { Personas.P p = Personas.get(a, who.optString(i)); if (p == null) continue; faces.addView(Ui.face(a, p, 24), Ui.m(Ui.lp(Ui.dp(a, 24), Ui.dp(a, 24)), a, i == 0 ? 0 : -6, 0, 0, 0));
            lines.addView(Ui.text(a, p.nombre + " · " + Research.specBadge(p.id), 12, Ui.CYAN, false), Ui.full()); }
        w.addView(faces, Ui.wrap()); w.addView(lines, Ui.m(Ui.weight(), a, 8, 0, 0, 0));
        c.addView(w, Ui.m(Ui.full(), a, 0, 0, 0, 6));
        LinearLayout b = Ui.row(a);
        boolean star = t.optBoolean("star");
        TextView st = Ui.btn(a, star ? "★ Te interesa" : "⭐ Me interesa", star ? 0xFF6D28D9 : 0xFF2E2350);
        st.setOnClickListener(v -> { try { t.put("star", !t.optBoolean("star")); } catch (Exception ignored) { } Store.save(a); a.render(); });
        b.addView(st, Ui.m(Ui.weight(), a, 0, 0, 6, 0));
        if (star) { TextView dp = Ui.btn(a, "🔎 Profundizar", Ui.PINK); dp.setOnClickListener(v -> deepen(a, t)); b.addView(dp, Ui.m(Ui.weight(), a, 0, 0, 6, 0)); }
        TextView ds = Ui.btn(a, t.optBoolean("discarded") ? "↩ Recuperar" : "🗑", 0xFF2E2350);
        ds.setOnClickListener(v -> { try { t.put("discarded", !t.optBoolean("discarded")); } catch (Exception ignored) { } Store.save(a); a.render(); });
        b.addView(ds, t.optBoolean("discarded") ? Ui.weight() : Ui.wrap());
        c.addView(b, Ui.full());
        c.setOnLongClickListener(v -> { new AlertDialog.Builder(a).setTitle("De dónde salió").setMessage(t.optString("excerpt")).setPositiveButton("Cerrar", null).show(); return true; });
        return c;
    }

    static String lblIcon(String l) { return "verificado".equals(l) ? "✅" : "suposicion".equals(l) ? "❓" : "🧪"; }
    static String lblName(String l) { return "verificado".equals(l) ? "✅ verificado" : "suposicion".equals(l) ? "❓ suposición" : "🧪 hipótesis"; }
    static View labelRow(MainActivity a, JSONObject t) {
        String l = t.optString("lbl", "hipotesis"); LinearLayout r = Ui.col(a);
        TextView chip = Ui.text(a, lblName(l), 12.5f, 0xFFFFFFFF, true);
        chip.setBackground(Ui.round("verificado".equals(l) ? 0xFF15803D : "suposicion".equals(l) ? 0xFF4B5563 : 0xFFB45309, 10, a)); chip.setPadding(Ui.dp(a, 8), Ui.dp(a, 2), Ui.dp(a, 8), Ui.dp(a, 2));
        LinearLayout row = Ui.row(a); row.addView(chip, Ui.wrap()); r.addView(row, Ui.full());
        String u = t.optString("src_url");
        if ("verificado".equals(l) && !u.isEmpty()) {
            TextView lk = Ui.text(a, "🔗 Fuente: " + t.optString("src_title") + " (abrir)", 12.5f, Ui.CYAN, false); lk.setPaintFlags(lk.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
            lk.setOnClickListener(v -> { try { a.startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(u))); } catch (Exception e) { Toast.makeText(a, u, Toast.LENGTH_LONG).show(); } });
            r.addView(lk, Ui.m(Ui.full(), a, 0, 4, 0, 0));
        } else if ("verificado".equals(l)) r.addView(Ui.text(a, "🔗 Fuente: lo que se ve en tu captura", 12.5f, Ui.DIM, false), Ui.m(Ui.full(), a, 0, 4, 0, 0));
        return r;
    }

    static void deepen(MainActivity a, JSONObject t) {
        JSONArray who = t.optJSONArray("who"); java.util.List<String> opts = new java.util.ArrayList<>(); java.util.List<String> ids = new java.util.ArrayList<>();
        opts.add("👯 En el grupo de las 12"); ids.add("grupo");
        if (who != null) for (int i = 0; i < who.length(); i++) { Personas.P p = Personas.get(a, who.optString(i)); if (p != null) { opts.add("💬 Por privado con " + p.nombre); ids.add(p.id); } }
        new AlertDialog.Builder(a).setTitle("Profundizar: " + t.optString("title")).setItems(opts.toArray(new String[0]), (d, w) -> {
            String target = ids.get(w);
            String msg = "🔎 Profundicemos en este hallazgo: «" + t.optString("title") + "». " + t.optString("summary") + " ¿Cómo lo llevo a la práctica paso a paso?";
            if (target.equals("grupo")) { Talk.setSerious(a, "grupo", true); Talk.setTopic(a, "grupo", t.optString("topic")); }
            Ui.go(a, new Intent(a, ChatActivity.class).putExtra("id", target).putExtra("send", msg));
        }).show();
    }
}
