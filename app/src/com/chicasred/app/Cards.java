package com.chicasred.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

/** Tarjeta de publicación estilo Instagram: cuadrada, doble tap = like, ❤️ 💬 ➤, comentarios y stats. */
final class Cards {
    static View post(Activity a, JSONObject p, boolean detail, Runnable changed) {
        String who = p.optString("who"); boolean mine = "me".equals(who); Personas.P g = mine ? null : Personas.get(a, who);
        LinearLayout card = Ui.col(a); card.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 10));
        // encabezado
        LinearLayout h = Ui.row(a); h.setPadding(Ui.dp(a, 12), Ui.dp(a, 4), Ui.dp(a, 12), Ui.dp(a, 8));
        View av = Ui.who(a, who, 36); h.addView(av);
        LinearLayout nm = Ui.col(a); nm.setPadding(Ui.dp(a, 10), 0, 0, 0);
        nm.addView(Ui.text(a, mine ? new Prefs(a).me() : g.nombre, 15, Ui.TXT, true));
        String sub = Ui.ago(p.optLong("t")) + (mine ? "" : " · " + g.vibe);
        TextView st = Ui.text(a, sub, 12, Ui.DIM, false); st.setMaxLines(1); st.setEllipsize(android.text.TextUtils.TruncateAt.END); nm.addView(st);
        h.addView(nm, Ui.weight());
        View.OnClickListener prof = v -> { if (mine) { if (a instanceof MainActivity) ((MainActivity) a).tab("perfil"); } else Ui.go(a, new Intent(a, ProfileActivity.class).putExtra("id", who)); };
        av.setOnClickListener(prof); nm.setOnClickListener(prof);
        card.addView(h, Ui.full());
        // cuadro
        FrameLayout sq = new FrameLayout(a) { @Override protected void onMeasure(int w, int hh) { super.onMeasure(w, w); } };
        if (!p.optString("photo").isEmpty()) { ImageView iv = new ImageView(a); iv.setScaleType(ImageView.ScaleType.CENTER_CROP); iv.setBackgroundColor(Ui.CARD2); sq.addView(iv, new FrameLayout.LayoutParams(-1, -1)); Img.file(a, p.optString("photo"), iv, 1080); }
        else if (!p.optString("img").isEmpty()) { ImageView iv = new ImageView(a); iv.setScaleType(ImageView.ScaleType.CENTER_CROP); iv.setBackgroundColor(Ui.CARD2); sq.addView(iv, new FrameLayout.LayoutParams(-1, -1)); Img.url(a, p.optString("img"), iv);
        }
        else {
            int col = g == null ? Ui.CYAN : g.colorInt();
            GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{(col & 0x00FFFFFF) | 0xFF000000, 0xFF1A0F2E, 0xFF0B0814}); sq.setBackground(bg);
            TextView t = Ui.text(a, p.optString("text"), p.optString("text").length() > 140 ? 19 : 24, 0xFFFFFFFF, true); t.setGravity(Gravity.CENTER); t.setPadding(Ui.dp(a, 26), 0, Ui.dp(a, 26), 0);
            t.setShadowLayer(14, 0, 0, col); sq.addView(t, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
        }
        card.addView(sq, Ui.full());
        // acciones
        LinearLayout act = Ui.row(a); act.setPadding(Ui.dp(a, 8), Ui.dp(a, 4), Ui.dp(a, 8), 0);
        TextView heart = Ui.text(a, Store.liked(p, "me") ? "💜" : "🤍", 25, Ui.TXT, false); heart.setPadding(Ui.dp(a, 6), Ui.dp(a, 4), Ui.dp(a, 10), Ui.dp(a, 4)); heart.setContentDescription("Me gusta");
        TextView com = Ui.text(a, "💬", 24, Ui.TXT, false); com.setPadding(Ui.dp(a, 6), Ui.dp(a, 4), Ui.dp(a, 10), Ui.dp(a, 4)); com.setContentDescription("Comentarios");
        TextView share = Ui.text(a, "➤", 24, Ui.TXT, false); share.setPadding(Ui.dp(a, 6), Ui.dp(a, 4), Ui.dp(a, 10), Ui.dp(a, 4)); share.setContentDescription("Compartir");
        act.addView(heart); act.addView(com); act.addView(share);
        if (mine && p.has("verdict")) { TextView v = Ui.text(a, p.optString("verdict"), 13, Ui.CYAN, true); v.setGravity(Gravity.END); act.addView(v, Ui.weight()); }
        card.addView(act, Ui.full());
        TextView likes = Ui.text(a, likesLine(a, p), 14, Ui.TXT, true); likes.setPadding(Ui.dp(a, 14), 0, Ui.dp(a, 14), Ui.dp(a, 2)); card.addView(likes, Ui.full());
        Runnable toggle = () -> { boolean on = !Store.liked(p, "me"); Store.like(p, "me", on); Store.save(a); heart.setText(on ? "💜" : "🤍"); Ui.pop(heart); likes.setText(likesLine(a, p)); };
        heart.setOnClickListener(v -> toggle.run());
        GestureDetector gd = new GestureDetector(a, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onDoubleTap(MotionEvent e) { if (!Store.liked(p, "me")) toggle.run(); Ui.heartBurst(sq); return true; }
            @Override public boolean onSingleTapConfirmed(MotionEvent e) { if (!detail) openPost(a, p); return true; }
        });
        sq.setOnTouchListener((v, e) -> gd.onTouchEvent(e));
        Runnable open = () -> openPost(a, p);
        com.setOnClickListener(v -> open.run());
        share.setOnClickListener(v -> sharePost(a, p));
        // texto
        if (!p.optString("photo").isEmpty() || detail || !p.optString("img").isEmpty()) {
            TextView cap = Ui.text(a, "", 14.5f, Ui.TXT, false); cap.setPadding(Ui.dp(a, 14), Ui.dp(a, 2), Ui.dp(a, 14), Ui.dp(a, 2));
            android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(); String n = mine ? new Prefs(a).me() : g.nombre; sb.append(n);
            sb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, n.length(), 0); sb.append("  ").append(p.optString("text")); cap.setText(sb);
            if (!p.optString("text").isEmpty()) card.addView(cap, Ui.full());
        }
        if (mine && p.has("reach")) {
            TextView s = Ui.text(a, "📊 " + Ui.k(p.optInt("reach")) + " cuentas alcanzadas · ❤️ " + Ui.k(Store.likeCount(p)) + " · 💬 " + p.optJSONArray("comments").length() + " · " + (p.optInt("gained") >= 0 ? "+" : "") + p.optInt("gained") + " seguidores", 12.5f, Ui.DIM, false);
            s.setPadding(Ui.dp(a, 14), Ui.dp(a, 2), Ui.dp(a, 14), 0); card.addView(s, Ui.full());
        }
        if (!detail) {
            JSONArray cm = p.optJSONArray("comments");
            if (cm.length() > 2) { TextView all = Ui.text(a, "Ver los " + cm.length() + " comentarios", 14, Ui.DIM, false); all.setPadding(Ui.dp(a, 14), Ui.dp(a, 2), Ui.dp(a, 14), 0); all.setOnClickListener(v -> open.run()); card.addView(all, Ui.full()); }
            for (int i = Math.max(0, cm.length() - 2); i < cm.length(); i++) {
                JSONObject c = cm.optJSONObject(i); TextView t = Ui.text(a, "", 14, Ui.TXT, false); t.setPadding(Ui.dp(a, 14), Ui.dp(a, 1), Ui.dp(a, 14), 0);
                android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(); String n = Engine.name(a, c.optString("who")); sb.append(n);
                sb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, n.length(), 0); sb.append("  ").append(c.optString("text"));
                t.setText(sb); t.setMaxLines(2); t.setEllipsize(android.text.TextUtils.TruncateAt.END); t.setOnClickListener(v -> open.run()); card.addView(t, Ui.full());
            }
        }
        return card;
    }
    static String likesLine(Activity a, JSONObject p) {
        JSONArray l = p.optJSONArray("likes"); int n = Store.likeCount(p);
        if (n == 0) return "Sé el primero en darle like";
        String first = null; for (int i = 0; i < l.length(); i++) if (!"me".equals(l.optString(i))) { first = Engine.name(a, l.optString(i)); break; }
        if (first == null) return Ui.k(n) + " Me gusta";
        return n == 1 ? "Le gusta a " + first : "Le gusta a " + first + " y " + Ui.k(n - 1) + " más";
    }
    static void openPost(Activity a, JSONObject p) { Ui.go(a, new Intent(a, PostActivity.class).putExtra("id", p.optString("id"))); }
    static void sharePost(Activity a, JSONObject p) {
        List<Personas.P> all = Personas.all(a); String[] n = new String[all.size()]; for (int i = 0; i < n.length; i++) n[i] = all.get(i).nombre;
        new AlertDialog.Builder(a).setTitle("Mandar por privado a…").setItems(n, (d, w) -> {
            String txt = "📎 Mira esta publicación de " + Engine.name(a, p.optString("who")) + ": «" + Memory.cut(p.optString("text"), 200) + "»" + (p.optString("desc").isEmpty() ? "" : " [foto: " + Memory.cut(p.optString("desc"), 200) + "]");
            Ui.go(a, new Intent(a, ChatActivity.class).putExtra("id", all.get(w).id).putExtra("send", txt));
        }).show();
    }
}
