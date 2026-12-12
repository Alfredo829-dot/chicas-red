package com.chicasred.app;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Estilo neón oscuro, todo por código (sin XML). */
final class Ui {
    static final int BG = 0xFF0B0814, CARD = 0xFF161026, CARD2 = 0xFF1F1636, TXT = 0xFFF3ECFF, DIM = 0xFFA99BC6, PINK = 0xFFFF4ECD, CYAN = 0xFF58E6FF, PURPLE = 0xFFA855F7;
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
    static GradientDrawable round(int color, float r, Context c) { GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(c, r)); return g; }
    static GradientDrawable stroke(int color, int strokeColor, float r, Context c) { GradientDrawable g = round(color, r, c); g.setStroke(dp(c, 1.5f), strokeColor); return g; }
    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c); t.setText(s); t.setTextSize(sp); t.setTextColor(color); if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLineSpacing(0, 1.12f); return t;
    }
    static LinearLayout col(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l; }
    static LinearLayout row(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    static LinearLayout.LayoutParams wrap() { return lp(-2, -2); }
    static LinearLayout.LayoutParams full() { return lp(-1, -2); }
    static LinearLayout.LayoutParams weight() { return new LinearLayout.LayoutParams(0, -2, 1f); }
    static LinearLayout.LayoutParams m(LinearLayout.LayoutParams p, Context c, int l, int t, int r, int b) { p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b)); return p; }
    static Button btn(Context c, String s, int color) {
        Button b = new Button(c); b.setText(s); b.setAllCaps(false); b.setTextColor(Color.WHITE); b.setTextSize(15);
        b.setBackground(round(color, 22, c)); b.setPadding(dp(c, 16), dp(c, 6), dp(c, 16), dp(c, 6)); b.setMinHeight(0); b.setMinimumHeight(dp(c, 42)); return b;
    }
    static TextView chip(Context c, String s) {
        TextView t = text(c, s, 15, TXT, false); t.setPadding(dp(c, 12), dp(c, 8), dp(c, 12), dp(c, 8)); t.setBackground(round(CARD2, 18, c)); return t;
    }
    static EditText input(Context c, String hint) {
        EditText e = new EditText(c); e.setHint(hint); e.setHintTextColor(DIM); e.setTextColor(TXT); e.setTextSize(16);
        e.setBackground(round(CARD2, 20, c)); e.setPadding(dp(c, 14), dp(c, 10), dp(c, 14), dp(c, 10)); return e;
    }
    /** Avatar en círculo con aro de color. */
    static ImageView avatar(Context c, Personas.P p, int sizeDp, boolean ring) {
        ImageView v = new ImageView(c); v.setScaleType(ImageView.ScaleType.CENTER_CROP);
        int pad = ring ? dp(c, 3) : 0; v.setPadding(pad, pad, pad, pad);
        GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(CARD2); if (ring) g.setStroke(dp(c, 2.5f), p == null ? CYAN : p.colorInt()); v.setBackground(g);
        v.setOutlineProvider(new ViewOutlineProvider() { @Override public void getOutline(View vw, Outline o) { o.setOval(0, 0, vw.getWidth(), vw.getHeight()); } });
        v.setClipToOutline(true);
        v.setLayoutParams(lp(dp(c, sizeDp), dp(c, sizeDp)));
        if (p != null) Img.avatar(c, p.id, v, sizeDp < 120);
        return v;
    }
    /** Avatar de Alfredo: inicial sobre círculo. */
    static TextView meAvatar(Context c, String name, int sizeDp) {
        TextView t = text(c, name.substring(0, 1).toUpperCase(), sizeDp / 2.6f, Color.WHITE, true); t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColors(new int[]{CYAN, PURPLE}); t.setBackground(g);
        t.setLayoutParams(lp(dp(c, sizeDp), dp(c, sizeDp))); return t;
    }
    static String ago(long t) {
        long s = (System.currentTimeMillis() - t) / 1000;
        if (s < 60) return "ahorita"; if (s < 3600) return (s / 60) + " min"; if (s < 86400) return (s / 3600) + " h"; return (s / 86400) + " d";
    }
    static void dark(Activity a) { a.getWindow().setStatusBarColor(BG); a.getWindow().setNavigationBarColor(BG); a.getWindow().getDecorView().setBackgroundColor(BG); }

    /** Aro de historia degradado (rosa → morado → cian) estilo IG. seen = gris. */
    static android.widget.FrameLayout ring(Context c, View inner, int sizeDp, boolean active) {
        android.widget.FrameLayout f = new android.widget.FrameLayout(c);
        GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL);
        if (active) { g.setGradientType(GradientDrawable.SWEEP_GRADIENT); g.setColors(new int[]{PINK, PURPLE, CYAN, 0xFFFFB86B, PINK}); } else g.setColor(0xFF3A3150);
        f.setBackground(g); int pad = dp(c, 3); f.setPadding(pad, pad, pad, pad);
        android.widget.FrameLayout gap = new android.widget.FrameLayout(c); GradientDrawable gb = new GradientDrawable(); gb.setShape(GradientDrawable.OVAL); gb.setColor(BG); gap.setBackground(gb);
        int p2 = dp(c, 2.5f); gap.setPadding(p2, p2, p2, p2); gap.addView(inner, new android.widget.FrameLayout.LayoutParams(-1, -1));
        f.addView(gap, new android.widget.FrameLayout.LayoutParams(-1, -1)); f.setLayoutParams(lp(dp(c, sizeDp), dp(c, sizeDp)));
        return f;
    }
    static ImageView circle(Context c) {
        ImageView v = new ImageView(c); v.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(CARD2); v.setBackground(g);
        v.setOutlineProvider(new ViewOutlineProvider() { @Override public void getOutline(View vw, Outline o) { o.setOval(0, 0, vw.getWidth(), vw.getHeight()); } });
        v.setClipToOutline(true); return v;
    }
    /** Avatar de chica (sin aro) para listas. */
    static ImageView face(Context c, Personas.P p, int sizeDp) { ImageView v = circle(c); v.setLayoutParams(lp(dp(c, sizeDp), dp(c, sizeDp))); Img.avatar(c, p.id, v, sizeDp < 120); return v; }
    /** Avatar de Alfredo: su foto si la puso, si no la inicial. */
    static View me(Context c, int sizeDp) {
        java.io.File f = Img.meFile(c);
        if (f.exists()) { ImageView v = circle(c); v.setLayoutParams(lp(dp(c, sizeDp), dp(c, sizeDp))); Img.file(c, f.getAbsolutePath(), v, sizeDp < 120 ? 256 : 720); return v; }
        return meAvatar(c, new Prefs(c).me(), sizeDp);
    }
    static View who(Context c, String id, int sizeDp) { if ("me".equals(id)) return me(c, sizeDp); Personas.P p = Personas.get(c, id); return p == null ? meAvatar(c, "?", sizeDp) : face(c, p, sizeDp); }
    static TextView badge(Context c, int n) {
        TextView t = text(c, n > 99 ? "99+" : String.valueOf(n), 11, Color.WHITE, true); t.setGravity(Gravity.CENTER);
        t.setBackground(round(PINK, 10, c)); t.setPadding(dp(c, 6), 0, dp(c, 6), 0); t.setMinWidth(dp(c, 18)); return t;
    }
    static String k(int n) { if (n >= 1_000_000) return String.format(java.util.Locale.US, "%.1fM", n / 1e6); if (n >= 10_000) return (n / 1000) + "k"; if (n >= 1000) return String.format(java.util.Locale.US, "%.1fk", n / 1000.0); return String.valueOf(n); }
    static void go(Activity a, android.content.Intent i) { a.startActivity(i); a.overridePendingTransition(R.anim.in_right, R.anim.out_left); }
    static void back(Activity a) { a.overridePendingTransition(R.anim.in_left, R.anim.out_right); }
    /** Corazón grande que aparece y se desvanece (doble tap). */
    static void heartBurst(android.widget.FrameLayout host) {
        Context c = host.getContext(); TextView h = text(c, "💜", 96, Color.WHITE, false); h.setGravity(Gravity.CENTER);
        host.addView(h, new android.widget.FrameLayout.LayoutParams(-1, -1)); h.setScaleX(0.3f); h.setScaleY(0.3f); h.setAlpha(0f);
        h.animate().scaleX(1.15f).scaleY(1.15f).alpha(1f).setDuration(220).withEndAction(() -> h.animate().scaleX(1f).scaleY(1f).alpha(0f).setStartDelay(380).setDuration(260).withEndAction(() -> host.removeView(h)).start()).start();
    }
    static void pop(View v) { v.animate().scaleX(1.3f).scaleY(1.3f).setDuration(120).withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(120).start()).start(); }
}
