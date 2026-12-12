package com.chicasred.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.FileOutputStream;
import java.io.InputStream;

/** Perfil: foto, bio, seguidores, cuadrícula de publicaciones, mensaje, oír su voz y cambiar su foto. */
public class ProfileActivity extends Activity {
    Personas.P g; static final int PICK = 41;
    @Override protected void onCreate(Bundle b) { super.onCreate(b); Ui.dark(this); g = Personas.get(this, getIntent().getStringExtra("id")); render(); }
    void render() {
        ScrollView sc = new ScrollView(this); LinearLayout root = Ui.col(this); root.setBackgroundColor(Ui.BG); sc.addView(root);
        LinearLayout top = Ui.row(this); top.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), 0);
        TextView back = Ui.text(this, "←", 24, Ui.TXT, true); back.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 12), 0); back.setOnClickListener(v -> finish()); top.addView(back);
        top.addView(Ui.text(this, g.nombre, 20, Ui.TXT, true)); root.addView(top, Ui.full());
        ImageView big = new ImageView(this); big.setScaleType(ImageView.ScaleType.CENTER_CROP); big.setAdjustViewBounds(true);
        root.addView(big, Ui.m(Ui.lp(-1, Ui.dp(this, 380)), this, 0, 8, 0, 0)); Img.avatar(this, g.id, big, false);
        LinearLayout h = Ui.col(this); h.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 8));
        h.addView(Ui.text(this, g.nombre + ", " + g.edad, 24, Ui.TXT, true));
        h.addView(Ui.text(this, g.vibe, 14, g.colorInt(), true));
        int posts = 0; JSONArray a = Store.posts(this); for (int i = 0; i < a.length(); i++) if (g.id.equals(a.optJSONObject(i).optString("who"))) posts++;
        int followers = 1 + 11; // Alfredo + las demás
        h.addView(Ui.text(this, posts + " publicaciones   ·   " + followers + " seguidores   ·   12 siguiendo", 14, Ui.DIM, false));
        TextView bio = Ui.text(this, g.bio, 16, Ui.TXT, false); h.addView(bio, Ui.m(Ui.full(), this, 0, 8, 0, 8));
        LinearLayout btns = Ui.row(this);
        TextView msg = Ui.btn(this, "💬 Mensaje", Ui.PINK); msg.setOnClickListener(v -> startActivity(new Intent(this, ChatActivity.class).putExtra("id", g.id)));
        TextView voz = Ui.btn(this, "🔊 Oírla", Ui.PURPLE);
        voz.setOnClickListener(v -> Voz.speak(this, g.voz, "Hola, soy " + g.nombre + ". " + g.bio, s -> voz.setText(s == Voz.LOADING ? "⏳" : s == Voz.PLAYING ? "⏹ Parar" : "🔊 Oírla")));
        TextView foto = Ui.btn(this, "📷 Foto", 0xFF2E2350);
        foto.setOnClickListener(v -> { Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"); startActivityForResult(i, PICK); });
        btns.addView(msg, Ui.m(Ui.weight(), this, 0, 0, 6, 0)); btns.addView(voz, Ui.m(Ui.weight(), this, 0, 0, 6, 0)); btns.addView(foto, Ui.weight());
        h.addView(btns, Ui.full());
        if (Img.customAvatar(this, g.id).exists()) { TextView rs = Ui.text(this, "↺ Volver a la foto original", 13, Ui.CYAN, false); rs.setPadding(0, Ui.dp(this, 8), 0, 0);
            rs.setOnClickListener(v -> { Img.customAvatar(this, g.id).delete(); Img.clear(g.id); render(); }); h.addView(rs); }
        root.addView(h, Ui.full());
        GridLayout grid = new GridLayout(this); grid.setColumnCount(3); grid.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 4), Ui.dp(this, 16));
        int w = (getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 8)) / 3;
        for (int i = 0; i < a.length(); i++) {
            JSONObject p = a.optJSONObject(i); if (!g.id.equals(p.optString("who"))) continue;
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(); lp.width = w - Ui.dp(this, 4); lp.height = w - Ui.dp(this, 4); lp.setMargins(Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2));
            if (!p.optString("img").isEmpty()) { ImageView iv = new ImageView(this); iv.setScaleType(ImageView.ScaleType.CENTER_CROP); iv.setBackgroundColor(Ui.CARD2); grid.addView(iv, lp); Img.url(this, p.optString("img"), iv); }
            else { TextView t = Ui.text(this, p.optString("text"), 12, Ui.TXT, false); t.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8)); t.setBackgroundColor(Ui.CARD); t.setGravity(Gravity.CENTER); t.setEllipsize(android.text.TextUtils.TruncateAt.END); t.setMaxLines(6); grid.addView(t, lp); }
        }
        root.addView(grid);
        setContentView(sc);
    }
    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req != PICK || res != RESULT_OK || data == null) return;
        Uri u = data.getData();
        try (InputStream in = getContentResolver().openInputStream(u); FileOutputStream o = new FileOutputStream(Img.customAvatar(this, g.id))) {
            byte[] b = new byte[16384]; int n; while ((n = in.read(b)) > 0) o.write(b, 0, n);
            Img.clear(g.id); Toast.makeText(this, "Foto de " + g.nombre + " cambiada ✅", Toast.LENGTH_SHORT).show(); render();
        } catch (Exception e) { Toast.makeText(this, "No pude usar esa foto", Toast.LENGTH_SHORT).show(); }
    }
}
