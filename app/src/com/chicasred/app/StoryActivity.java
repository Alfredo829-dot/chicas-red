package com.chicasred.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Historias a pantalla completa: su foto + su frase. Toca para pasar; se van solas cada 5 s. */
public class StoryActivity extends Activity {
    List<JSONObject> items = new ArrayList<>(); int idx = 0; Handler h = new Handler(); FrameLayout root;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); Ui.dark(this);
        String who = getIntent().getStringExtra("who"); JSONArray a = Store.stories(this);
        for (int i = a.length() - 1; i >= 0; i--) { JSONObject s = a.optJSONObject(i); if (who.equals(s.optString("who"))) items.add(s); }
        root = new FrameLayout(this); root.setBackgroundColor(0xFF000000); setContentView(root);
        root.setOnClickListener(v -> next()); show();
    }
    void show() {
        if (idx >= items.size()) { finish(); return; }
        JSONObject s = items.get(idx); Personas.P g = Personas.get(this, s.optString("who")); root.removeAllViews();
        ImageView iv = new ImageView(this); iv.setScaleType(ImageView.ScaleType.CENTER_CROP); iv.setAlpha(0.55f); root.addView(iv, new FrameLayout.LayoutParams(-1, -1)); Img.avatar(this, g.id, iv, false);
        LinearLayout top = Ui.row(this); top.setPadding(Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 14), 0);
        top.addView(Ui.avatar(this, g, 40, true)); TextView n = Ui.text(this, "  " + g.nombre + " · " + Ui.ago(s.optLong("t")), 16, Ui.TXT, true); top.addView(n);
        root.addView(top, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        TextView t = Ui.text(this, s.optString("text"), 28, 0xFFFFFFFF, true); t.setGravity(Gravity.CENTER); t.setPadding(Ui.dp(this, 24), 0, Ui.dp(this, 24), 0);
        t.setShadowLayer(12, 0, 0, g.colorInt()); root.addView(t, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
        h.removeCallbacksAndMessages(null); h.postDelayed(this::next, 5000);
    }
    void next() { idx++; show(); }
    @Override protected void onDestroy() { h.removeCallbacksAndMessages(null); super.onDestroy(); }
}
