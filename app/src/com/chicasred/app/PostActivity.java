package com.chicasred.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Publicación completa: tarjeta, estadísticas y veredicto (si es tuya), hilo de comentarios donde ellas se contestan entre sí. */
public class PostActivity extends Activity {
    JSONObject p; LinearLayout list; ScrollView sc; Handler h = new Handler(); int lastN = -1; TextView typing;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); Ui.dark(this);
        p = Store.findPost(this, getIntent().getStringExtra("id")); if (p == null) { finish(); return; }
        LinearLayout root = Ui.col(this); root.setBackgroundColor(Ui.BG);
        LinearLayout top = Ui.row(this); top.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 6));
        TextView back = Ui.text(this, "←", 24, Ui.TXT, true); back.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 14), 0); back.setOnClickListener(v -> finish()); top.addView(back);
        top.addView(Ui.text(this, "Publicación", 19, Ui.TXT, true), Ui.weight()); root.addView(top, Ui.full());
        sc = new ScrollView(this); list = Ui.col(this); sc.addView(list); root.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1f));
        typing = Ui.text(this, "", 13, Ui.CYAN, false); typing.setPadding(Ui.dp(this, 16), 0, 0, Ui.dp(this, 2)); root.addView(typing);
        LinearLayout bar = Ui.row(this); bar.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 8));
        bar.addView(Ui.me(this, 34)); EditText et = Ui.input(this, "Agrega un comentario…"); et.setMaxLines(4); bar.addView(et, Ui.m(Ui.weight(), this, 8, 0, 0, 0));
        TextView send = Ui.text(this, "Publicar", 15, Ui.CYAN, true); send.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 4), 0); bar.addView(send); root.addView(bar, Ui.full());
        send.setOnClickListener(v -> { String t = et.getText().toString().trim(); if (t.isEmpty()) return; et.setText(""); myComment(t); });
        setContentView(root); render(); h.postDelayed(tick, 1500);
    }
    final Runnable tick = new Runnable() { @Override public void run() { int n = p.optJSONArray("comments").length() + (p.has("verdict") ? 100 : 0) + (p.has("desc") ? 1000 : 0); if (n != lastN) render(); h.postDelayed(this, 1500); } };
    void render() {
        lastN = p.optJSONArray("comments").length() + (p.has("verdict") ? 100 : 0) + (p.has("desc") ? 1000 : 0);
        list.removeAllViews(); list.addView(Cards.post(this, p, true, this::render), Ui.full());
        boolean mine = "me".equals(p.optString("who"));
        if (mine) {
            LinearLayout s = Ui.col(this); s.setBackground(Ui.stroke(Ui.CARD, 0xFF3A2A60, 16, this)); s.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
            if (p.has("verdict")) {
                TextView v = Ui.text(this, p.optString("verdict"), 26, Ui.PINK, true); v.setGravity(Gravity.CENTER); s.addView(v, Ui.full());
                LinearLayout r = Ui.row(this);
                r.addView(st(Ui.k(p.optInt("reach")), "alcance"), Ui.weight()); r.addView(st(Ui.k(Store.likeCount(p)), "likes"), Ui.weight());
                r.addView(st(String.valueOf(p.optJSONArray("comments").length()), "comentarios"), Ui.weight()); r.addView(st((p.optInt("gained") >= 0 ? "+" : "") + p.optInt("gained"), "seguidores"), Ui.weight());
                s.addView(r, Ui.m(Ui.full(), this, 0, 8, 0, 0));
            } else s.addView(Ui.text(this, "📊 Calculando alcance… ellas están viendo tu publicación 👀", 14, Ui.DIM, false));
            if (p.has("desc")) s.addView(Ui.text(this, "👁 Lo que ven en tu foto: " + p.optString("desc"), 12.5f, Ui.DIM, false), Ui.m(Ui.full(), this, 0, 8, 0, 0));
            list.addView(s, Ui.m(Ui.full(), this, 12, 6, 12, 8));
        }
        JSONArray cm = p.optJSONArray("comments");
        for (int i = 0; i < cm.length(); i++) {
            JSONObject c = cm.optJSONObject(i); int re = c.optInt("re", -1);
            LinearLayout r = Ui.row(this); r.setGravity(Gravity.TOP); r.setPadding(Ui.dp(this, re >= 0 ? 52 : 14), Ui.dp(this, 7), Ui.dp(this, 14), Ui.dp(this, 7));
            String who = c.optString("who"); View av = Ui.who(this, who, re >= 0 ? 28 : 34); r.addView(av);
            if (!"me".equals(who)) av.setOnClickListener(v -> Ui.go(this, new Intent(this, ProfileActivity.class).putExtra("id", who)));
            LinearLayout col = Ui.col(this); col.setPadding(Ui.dp(this, 10), 0, 0, 0);
            TextView t = Ui.text(this, "", 14.5f, Ui.TXT, false);
            android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(); String n = Engine.name(this, who); sb.append(n);
            sb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, n.length(), 0); sb.append("  ");
            if (re >= 0 && re < cm.length()) { String to = "@" + Engine.name(this, cm.optJSONObject(re).optString("who")) + " "; int s0 = sb.length(); if (!c.optString("text").startsWith("@")) { sb.append(to); sb.setSpan(new android.text.style.ForegroundColorSpan(Ui.CYAN), s0, sb.length(), 0); } }
            sb.append(c.optString("text")); t.setText(sb); t.setTextIsSelectable(true); col.addView(t, Ui.full());
            col.addView(Ui.text(this, Ui.ago(c.optLong("t")) + "   Responder", 12, Ui.DIM, false));
            r.addView(col, Ui.weight());
            list.addView(r, Ui.full());
        }
        typing.setText(mine && !p.has("verdict") ? "Están escribiendo… ✍️" : "");
    }
    View st(String n, String l) { LinearLayout c = Ui.col(this); c.setGravity(Gravity.CENTER); c.addView(Ui.text(this, n, 17, Ui.TXT, true)); c.addView(Ui.text(this, l, 11.5f, Ui.DIM, false)); return c; }
    void myComment(String t) {
        String g = Guard.guard(t); if (g != null) { android.widget.Toast.makeText(this, g, android.widget.Toast.LENGTH_LONG).show(); return; }
        int idx; synchronized (Store.class) { JSONArray cm = p.optJSONArray("comments"); cm.put(Store.msg("me", t)); try { cm.optJSONObject(cm.length() - 1).put("who", "me"); } catch (Exception ignored) { } idx = cm.length() - 1; }
        Store.save(this); render(); sc.post(() -> sc.fullScroll(View.FOCUS_DOWN)); typing.setText("Te están contestando… ✍️");
        final android.content.Context app = getApplicationContext();
        new Thread(() -> { Engine.replyToMine(app, p, idx); runOnUiThread(() -> { typing.setText(""); render(); sc.post(() -> sc.fullScroll(View.FOCUS_DOWN)); }); }).start();
    }
    @Override protected void onDestroy() { h.removeCallbacksAndMessages(null); super.onDestroy(); }
    @Override public void finish() { super.finish(); Ui.back(this); }
}
