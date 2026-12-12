package com.chicasred.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;

/** Nueva publicación (foto de la galería + texto) o historia de texto. */
public class ComposeActivity extends Activity {
    static final int PICK = 61; String photo; ImageView prev; TextView hint; boolean story;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); Ui.dark(this); story = getIntent().getBooleanExtra("story", false);
        LinearLayout root = Ui.col(this); root.setBackgroundColor(Ui.BG);
        LinearLayout top = Ui.row(this); top.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        TextView x = Ui.text(this, "✕", 22, Ui.TXT, true); x.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 14), 0); x.setOnClickListener(v -> finish()); top.addView(x);
        top.addView(Ui.text(this, story ? "Nueva historia" : "Nueva publicación", 19, Ui.TXT, true), Ui.weight());
        TextView share = Ui.text(this, "Compartir", 17, Ui.CYAN, true); share.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0); top.addView(share);
        root.addView(top, Ui.full());
        EditText et = Ui.input(this, story ? "Tu historia (máx. 180)…" : "Escribe un pie de foto…"); et.setMaxLines(6);
        if (!story) {
            FrameLayout sq = new FrameLayout(this) { @Override protected void onMeasure(int w, int h) { super.onMeasure(w, w); } }; sq.setBackgroundColor(Ui.CARD);
            prev = new ImageView(this); prev.setScaleType(ImageView.ScaleType.CENTER_CROP); sq.addView(prev, new FrameLayout.LayoutParams(-1, -1));
            hint = Ui.text(this, "📷\nToca para elegir una foto de tu galería\n(opcional)", 16, Ui.DIM, false); hint.setGravity(Gravity.CENTER); sq.addView(hint, new FrameLayout.LayoutParams(-1, -1));
            sq.setOnClickListener(v -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), PICK));
            root.addView(sq, Ui.full());
            root.addView(Ui.text(this, "  Ellas ven tu foto (con IA de visión gratis) y comentan lo que hay en ella.", 12.5f, Ui.DIM, false), Ui.m(Ui.full(), this, 8, 6, 8, 0));
        }
        root.addView(et, Ui.m(Ui.full(), this, 12, 10, 12, 0));
        share.setOnClickListener(v -> publish(et.getText().toString().trim()));
        setContentView(root);
    }
    @Override protected void onActivityResult(int req, int res, Intent d) {
        if (req != PICK || res != RESULT_OK || d == null) return;
        try { File f = new File(Store.photoDir(this), Engine.id() + ".jpg"); photo = Img.saveFrom(this, d.getData(), f); Img.file(this, photo, prev, 1080); hint.setVisibility(View.GONE); }
        catch (Exception e) {
            // SOLO build de prueba: el emulador no tiene galería real → usa assets/test.jpg (no va en el APK normal)
            if (Cfg.TEST) { try { File tj = new File(getCacheDir(), "test.jpg"); try (java.io.InputStream in = getAssets().open("test.jpg"); java.io.FileOutputStream o = new java.io.FileOutputStream(tj)) { o.write(Img.read(in)); }
                File f = new File(Store.photoDir(this), Engine.id() + ".jpg"); photo = Img.saveFrom(this, android.net.Uri.fromFile(tj), f); Img.file(this, photo, prev, 1080); hint.setVisibility(View.GONE); return; } catch (Exception ignored) { } }
            Toast.makeText(this, "No pude usar esa foto", Toast.LENGTH_SHORT).show(); }
    }
    void publish(String t) {
        if (t.isEmpty() && photo == null) { Toast.makeText(this, story ? "Escribe algo" : "Pon una foto o un texto", Toast.LENGTH_SHORT).show(); return; }
        String g = Guard.guard(t); if (g != null) { Toast.makeText(this, g, Toast.LENGTH_LONG).show(); return; }
        if (story) { Store.addStory(this, "me", t.length() > 180 ? t.substring(0, 180) : t); Toast.makeText(this, "Historia arriba ✨", Toast.LENGTH_SHORT).show(); finish(); return; }
        try {
            JSONObject p = new JSONObject().put("id", Engine.id()).put("who", "me").put("text", t).put("t", System.currentTimeMillis()).put("likes", new JSONArray()).put("comments", new JSONArray());
            if (photo != null) p.put("photo", photo);
            Store.addPost(this, p);
            final android.content.Context app = getApplicationContext();
            new Thread(() -> Engine.reactToMine(app, p, null)).start();
            Toast.makeText(this, "Publicado 🚀 ahorita llegan los likes y comentarios", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, PostActivity.class).putExtra("id", p.optString("id"))); finish();
        } catch (Exception e) { Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
    }
    @Override public void finish() { super.finish(); Ui.back(this); }
}
