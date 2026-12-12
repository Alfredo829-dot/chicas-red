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
}
