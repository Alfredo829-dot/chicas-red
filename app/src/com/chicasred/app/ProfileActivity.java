package com.chicasred.app;
import android.widget.EditText;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

/** Perfil de una chica: foto, stats, bio, relación contigo, afinidad, regalos, lo que recuerda de ti y su cuadrícula. */
public class ProfileActivity extends Activity {
    Personas.P g; static final int PICK = 41;
    @Override protected void onCreate(Bundle b) { super.onCreate(b); Ui.dark(this); g = Personas.get(this, getIntent().getStringExtra("id")); if (g == null) { finish(); return; } render(); }
    @Override protected void onResume() { super.onResume(); if (g != null) render(); }
    void render() {
        ScrollView sc = new ScrollView(this); LinearLayout root = Ui.col(this); root.setBackgroundColor(Ui.BG); sc.addView(root);
        LinearLayout top = Ui.row(this); top.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 6));
        TextView back = Ui.text(this, "←", 24, Ui.TXT, true); back.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 12), 0); back.setOnClickListener(v -> finish()); top.addView(back);
        top.addView(Ui.text(this, g.nombre.toLowerCase().replace(" ", "_") + "_" + g.edad, 19, Ui.TXT, true), Ui.weight()); root.addView(top, Ui.full());
        JSONArray a = Store.posts(this); int posts = 0; for (int i = 0; i < a.length(); i++) if (g.id.equals(a.optJSONObject(i).optString("who"))) posts++;
        LinearLayout h = Ui.row(this); h.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 8));
        ImageView av = Ui.circle(this); Img.avatar(this, g.id, av, false);
        boolean story = false; JSONArray st = Store.stories(this); for (int i = 0; i < st.length(); i++) if (g.id.equals(st.optJSONObject(i).optString("who"))) story = true;
        View ring = Ui.ring(this, av, 96, story); final boolean s2 = story;
        ring.setOnClickListener(v -> { if (s2) Ui.go(this, new Intent(this, StoryActivity.class).putExtra("who", g.id)); else bigPhoto(); }); h.addView(ring);
        int fol = 1200 + Math.abs(g.id.hashCode() % 9000) + Store.aff(this, g.id) * 3;
        h.addView(stat(String.valueOf(posts), "publicaciones"), Ui.weight()); h.addView(stat(Ui.k(fol), "seguidores"), Ui.weight()); h.addView(stat("12", "seguidos"), Ui.weight());
        root.addView(h, Ui.full());
        LinearLayout info = Ui.col(this); info.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 6));
        LinearLayout nr = Ui.row(this); nr.addView(Ui.text(this, g.nombre + ", " + g.edad, 16, Ui.TXT, true));
        if (Store.follows(this, g.id)) { TextView fy = Ui.text(this, "Te sigue", 11.5f, Ui.DIM, true); fy.setBackground(Ui.round(Ui.CARD2, 6, this)); fy.setPadding(Ui.dp(this, 6), Ui.dp(this, 1), Ui.dp(this, 6), Ui.dp(this, 1)); nr.addView(fy, Ui.m(Ui.wrap(), this, 8, 0, 0, 0)); }
        info.addView(nr);
        info.addView(Ui.text(this, g.vibe, 13.5f, g.colorInt(), true));
        if (Research.spec(g.id) != null) info.addView(Ui.text(this, "Especialidad: " + Research.specBadge(g.id), 13, Ui.CYAN, true), Ui.m(Ui.full(), this, 0, 4, 0, 0));
        info.addView(Ui.text(this, g.bio, 14.5f, Ui.TXT, false), Ui.m(Ui.full(), this, 0, 4, 0, 6));
        // relación + afinidad
        int af = Store.aff(this, g.id); String rel = Store.relMe(this, g.id);
        LinearLayout box = Ui.col(this); box.setBackground(Ui.round(Ui.CARD, 14, this)); box.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        LinearLayout r1 = Ui.row(this); r1.addView(Ui.text(this, "Para ti es: " + (rel.isEmpty() ? "— (toca para elegir)" : rel), 14, Ui.TXT, true), Ui.weight());
        r1.addView(Ui.text(this, Social.level(af), 13, Ui.PINK, true)); box.addView(r1, Ui.full());
        r1.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("¿Qué es " + g.nombre + " para ti?").setItems(withNone(Social.ME), (d, w) -> { Store.setRelMe(this, g.id, w == 0 ? "" : Social.ME[w - 1]); render(); }).show());
        ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); pb.setMax(100); pb.setProgress(af);
        pb.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.PINK)); box.addView(pb, Ui.m(Ui.full(), this, 0, 6, 0, 0));
        box.addView(Ui.text(this, "Afinidad " + af + "/100 · sube con regalos 🎁 y platicando", 12, Ui.DIM, false));
        JSONArray gf = Store.gifts(this, g.id);
        if (gf.length() > 0) { StringBuilder e = new StringBuilder("Regalos: "); for (int i = Math.max(0, gf.length() - 12); i < gf.length(); i++) e.append(gf.optJSONObject(i).optString("emoji")); box.addView(Ui.text(this, e.toString(), 16, Ui.TXT, false), Ui.m(Ui.full(), this, 0, 6, 0, 0)); }
        info.addView(box, Ui.full());
        // botones
        LinearLayout btns = Ui.row(this);
        TextView msg = Ui.btn(this, "Mensaje", Ui.PINK); msg.setOnClickListener(v -> Ui.go(this, new Intent(this, ChatActivity.class).putExtra("id", g.id)));
        TextView voz = Ui.btn(this, "🔊", 0xFF2E2350); voz.setContentDescription("Oírla");
        voz.setOnClickListener(v -> Voz.speak(this, Persona.male(this, g.id) ? "hombre" : g.voz, "Hola, soy " + g.nombre + ". " + g.bio, s -> voz.setText(s == Voz.LOADING ? "⏳" : s == Voz.PLAYING ? "⏹" : "🔊")));
        TextView foto = Ui.btn(this, "📷", 0xFF2E2350); foto.setContentDescription("Cambiar foto");
        foto.setOnClickListener(v -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), PICK));
        btns.addView(msg, Ui.m(Ui.weight(), this, 0, 0, 6, 0)); btns.addView(voz, Ui.m(Ui.wrap(), this, 0, 0, 6, 0)); btns.addView(foto, Ui.wrap());
        info.addView(btns, Ui.m(Ui.full(), this, 0, 10, 0, 0));
        if (Img.customAvatar(this, g.id).exists()) { TextView rs = Ui.text(this, "↺ Volver a la foto original", 13, Ui.CYAN, false); rs.setPadding(0, Ui.dp(this, 8), 0, 0);
            rs.setOnClickListener(v -> { Img.customAvatar(this, g.id).delete(); Img.clear(g.id); render(); }); info.addView(rs); }
        // lo que recuerda
        String mem = Store.mem(this, g.id);
        TextView mind = Ui.text(this, "💭 Lo que recuerda de ti " + (mem.isEmpty() ? "(todavía nada: platiquen)" : "▾"), 14, Ui.CYAN, true); mind.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 2)); info.addView(mind);
        if (!mem.isEmpty()) { TextView mt = Ui.text(this, mem, 13.5f, Ui.DIM, false); mt.setVisibility(View.GONE); info.addView(mt); mind.setOnClickListener(v -> mt.setVisibility(mt.getVisibility() == View.GONE ? View.VISIBLE : View.GONE)); }
        TextView mb = Ui.btn(this, "💭 Lo que recuerdo de ti (ver / editar)", 0xFF2E2350); mb.setOnClickListener(v -> Ui.go(this, new android.content.Intent(this, MemoryActivity.class).putExtra("id", g.id)));
        info.addView(mb, Ui.m(Ui.full(), this, 0, 10, 0, 0));
        LinearLayout nb = Ui.row(this);
        TextView rn = Ui.btn(this, "✏️ Cambiar nombre", 0xFF2E2350); rn.setOnClickListener(v -> renameDialog());
        nb.addView(rn, Ui.m(Ui.weight(), this, 0, 0, 6, 0));
        if (Names.renamed(this, g)) { TextView rs = Ui.btn(this, "↩ Nombre original", 0xFF2E2350); rs.setOnClickListener(v -> { Names.reset(this, g); render(); }); nb.addView(rs, Ui.weight()); }
        info.addView(nb, Ui.m(Ui.full(), this, 0, 10, 0, 0));
        if (Names.renamed(this, g)) info.addView(Ui.text(this, "Nombre original: " + g.orig, 12, Ui.DIM, false), Ui.m(Ui.full(), this, 0, 2, 0, 0));
        TextView pbtn = Ui.btn(this, "🎭 Personalidad" + (Persona.male(this, g.id) ? " (🧔 Hombre)" : ""), 0xFF2E2350); pbtn.setOnClickListener(v -> Ui.go(this, new android.content.Intent(this, PersonaActivity.class).putExtra("id", g.id)));
        info.addView(pbtn, Ui.m(Ui.full(), this, 0, 8, 0, 0));
        root.addView(info, Ui.full());
        View sep = new View(this); sep.setBackgroundColor(0xFF1C1430); root.addView(sep, Ui.m(Ui.lp(-1, Ui.dp(this, 1)), this, 0, 10, 0, 2));
        GridLayout grid = new GridLayout(this); grid.setColumnCount(3);
        int w = getResources().getDisplayMetrics().widthPixels / 3;
        for (int i = 0; i < a.length(); i++) {
            JSONObject p = a.optJSONObject(i); if (!g.id.equals(p.optString("who"))) continue;
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(); lp.width = w - Ui.dp(this, 2); lp.height = w - Ui.dp(this, 2); lp.setMargins(Ui.dp(this, 1), Ui.dp(this, 1), Ui.dp(this, 1), Ui.dp(this, 1));
            View t = MainActivity.tile(this, p); t.setOnClickListener(x -> Cards.openPost(this, p)); grid.addView(t, lp);
        }
        root.addView(grid);
        if (posts == 0) { TextView e = Ui.text(this, "Aún no publica nada", 14, Ui.DIM, false); e.setGravity(Gravity.CENTER); e.setPadding(0, Ui.dp(this, 20), 0, Ui.dp(this, 30)); root.addView(e, Ui.full()); }
        setContentView(sc);
    }
    static String[] withNone(String[] a) { String[] o = new String[a.length + 1]; o[0] = "— Ninguna"; System.arraycopy(a, 0, o, 1, a.length); return o; }
    View stat(String n, String l) { LinearLayout c = Ui.col(this); c.setGravity(Gravity.CENTER); c.addView(Ui.text(this, n, 18, Ui.TXT, true)); c.addView(Ui.text(this, l, 12.5f, Ui.DIM, false)); return c; }
    void bigPhoto() {
        FrameLayout f = new FrameLayout(this); ImageView iv = new ImageView(this); iv.setAdjustViewBounds(true); f.addView(iv, new FrameLayout.LayoutParams(-1, -2)); Img.avatar(this, g.id, iv, false);
        new AlertDialog.Builder(this).setView(f).show();
    }
    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req != PICK || res != RESULT_OK || data == null) return;
        try { Img.saveFrom(this, data.getData(), Img.customAvatar(this, g.id)); Img.clear(g.id); Toast.makeText(this, "Foto de " + g.nombre + " cambiada ✅", Toast.LENGTH_SHORT).show(); render(); }
        catch (Exception e) { Toast.makeText(this, "No pude usar esa foto", Toast.LENGTH_SHORT).show(); }
    }
    @Override public void finish() { super.finish(); Ui.back(this); }
    void renameDialog() {
        EditText e = Ui.input(this, "Nuevo nombre (máx. 20 letras)"); e.setText(g.nombre); e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(Names.MAX)});
        new AlertDialog.Builder(this).setTitle("✏️ Cambiar nombre de " + g.nombre).setView(e).setMessage("Se usa en todos lados. Su foto, voz, especialidad y memoria no cambian.")
            .setPositiveButton("Guardar", (d, w) -> { String n = Names.clean(e.getText().toString()); if (n.isEmpty()) { Toast.makeText(this, "El nombre no puede quedar vacío", Toast.LENGTH_SHORT).show(); return; } Names.set(this, g, n); render(); })
            .setNeutralButton("↩ Nombre original", (d, w) -> { Names.reset(this, g); render(); }).setNegativeButton("Cancelar", null).show();
    }
}
