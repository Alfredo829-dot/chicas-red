package com.chicasred.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Ajustes: llaves (3 Groq + 3 Gemini, cifradas), +18, voz, fotos, respaldo exportar/importar. */
public class SettingsActivity extends Activity {
    static final int EXP_JSON = 51, EXP_TXT = 52, IMP = 53;
    Prefs p; LinearLayout root;
    @Override protected void onCreate(Bundle b) { super.onCreate(b); Ui.dark(this); p = new Prefs(this); render(); }
    void sec(String s) { root.addView(Ui.text(this, s, 18, Ui.PINK, true), Ui.m(Ui.full(), this, 0, 18, 0, 6)); }
    void note(String s) { root.addView(Ui.text(this, s, 13.5f, Ui.DIM, false), Ui.m(Ui.full(), this, 0, 2, 0, 4)); }
    void render() {
        ScrollView sc = new ScrollView(this); root = Ui.col(this); root.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 40)); root.setBackgroundColor(Ui.BG); sc.addView(root);
        LinearLayout top = Ui.row(this); TextView back = Ui.text(this, "←", 24, Ui.TXT, true); back.setPadding(0, 0, Ui.dp(this, 14), 0); back.setOnClickListener(v -> finish());
        top.addView(back); top.addView(Ui.text(this, "Ajustes ⚙️", 22, Ui.TXT, true)); root.addView(top);
        sec("👤 Tu nombre");
        EditText name = Ui.input(this, "Alfredo"); name.setText(p.me()); root.addView(name, Ui.full());
        TextView sn = Ui.btn(this, "💾 Guardar nombre", 0xFF2E2350); sn.setOnClickListener(v -> { p.put("me_name", name.getText().toString().trim()); Toast.makeText(this, "Listo ✅", Toast.LENGTH_SHORT).show(); });
        root.addView(sn, Ui.m(Ui.wrap(), this, 0, 6, 0, 0));
        keys("groq", "🧠 Llaves de Groq (cerebro principal)", "https://console.groq.com/keys");
        keys("gemini", "✨ Llaves de Gemini (respaldo + voz 🔊)", "https://aistudio.google.com/apikey");
        note("Se guardan cifradas solo en este cel (Android Keystore). Nunca van en la app ni en internet salvo para hablar con Groq/Gemini. Si una llave se topa (429) o falla, pasa sola a la siguiente. Sin llaves usan Pollinations (gratis, más lento).");
        sec("🔞 Modo +21");
        CheckBox ad = new CheckBox(this); ad.setText("Modo +21 (texto explícito entre adultas de 21+, sin fotos sexuales)"); ad.setTextColor(Ui.TXT); ad.setChecked(p.adult());
        ad.setOnCheckedChangeListener((c, on) -> {
            if (!on) { p.put("adult", false); return; }
            new AlertDialog.Builder(this).setTitle("¿Confirmas?").setMessage("Confirmo que soy mayor de edad. Todas son adultas de 21+; si sale algo de menores, el +21 se apaga solo.")
                .setPositiveButton("Sí, confirmo", (d, w) -> p.put("adult", true)).setNegativeButton("No", (d, w) -> c.setChecked(false)).setCancelable(false).show();
        });
        root.addView(ad);
        note("Intensidad del +21 (solo aplica con el +21 prendido):");
        LinearLayout lv = Ui.row(this);
        for (int k = 0; k < Adult.LEVELS.length; k++) { final String lk = Adult.LEVELS[k]; TextView b = Ui.text(this, Adult.LEVEL_NAMES[k], 13.5f, Ui.TXT, true); b.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
            b.setBackground(Ui.round(Adult.level(this).equals(lk) ? Ui.PINK : Ui.CARD2, 14, this)); b.setOnClickListener(v -> { Adult.setLevel(this, lk); render(); }); lv.addView(b, Ui.m(Ui.wrap(), this, 0, 0, 6, 0)); }
        root.addView(lv, Ui.m(Ui.full(), this, 0, 4, 0, 4));
        CheckBox ag = new CheckBox(this); ag.setText("😈 En el grupo, que también liguen y sean explícitas entre ellas (solo con +21 prendido, también en Auto)"); ag.setTextColor(Ui.TXT); ag.setChecked(Adult.groupOn(this));
        ag.setOnCheckedChangeListener((c, on) -> Adult.setGroup(this, on)); root.addView(ag);
        TextView bf = Ui.btn(this, "💋 Ver fantasías y gustos de cada una (+21)", 0xFF2E2350); bf.setOnClickListener(v -> {
            if (!p.adult()) { Toast.makeText(this, "Primero prende el +21", Toast.LENGTH_SHORT).show(); return; }
            bf.setText("⏳ Preguntándoles…"); final android.content.Context app = getApplicationContext();
            new Thread(() -> { StringBuilder sb = new StringBuilder(); for (Personas.P g : Personas.all(app)) sb.append(g.nombre).append(" (").append(g.edad).append(") · ").append(Adult.dyn(g.id)).append("\n").append(Plus.fantasy(app, g)).append("\n\n");
                final String txt = sb.toString().trim(); runOnUiThread(() -> { bf.setText("💋 Ver fantasías y gustos de cada una (+21)"); new AlertDialog.Builder(this).setTitle("💋 Fantasías y gustos (+21, solo texto)").setMessage(txt).setPositiveButton("Cerrar", null).show(); }); }).start(); });
        root.addView(bf, Ui.m(Ui.wrap(), this, 0, 6, 0, 0));
        note("También puedes prenderlo desde el chat escribiendo «prende el +21» y apagarlo con «apaga el +21». Si un modelo gratis se niega, se reintenta con otro.");
        note("Nada con menores, nada juvenil, nada sin consentimiento. Fotos solo de lugares y cosas, nunca de cuerpos.");
        sec("🔬 Grupo de investigación");
        EditText rt = Ui.input(this, "Un tema por línea"); rt.setText(p.str("research_topics", Research.DEFAULT_TOPICS)); rt.setMinLines(3); root.addView(rt, Ui.full());
        TextView srt = Ui.btn(this, "💾 Guardar temas", 0xFF2E2350); srt.setOnClickListener(v -> { p.put("research_topics", rt.getText().toString().trim()); Toast.makeText(this, "Temas guardados ✅", Toast.LENGTH_SHORT).show(); });
        root.addView(srt, Ui.m(Ui.wrap(), this, 0, 6, 0, 0));
        note("Las chicas investigan estos temas en modo 🧠 Serio (o «Que ellas elijan»). Cada chica aporta desde su especialidad y su IA coach le corrige. Los tips salen de su discusión. En segundo plano (cada ~3 h) hacen una ronda solas, dentro del tope diario gratis.");
        sec("📰 Red social");
        CheckBox au = new CheckBox(this); au.setText("Que publiquen solas al abrir la app (máx. 1 vez cada 30 min)"); au.setTextColor(Ui.TXT); au.setChecked(p.flag("auto", true)); au.setOnCheckedChangeListener((c, on) -> p.put("auto", on)); root.addView(au);
        CheckBox fo = new CheckBox(this); fo.setText("Fotos en sus publicaciones (Pollinations, gratis)"); fo.setTextColor(Ui.TXT); fo.setChecked(p.flag("fotos", true)); fo.setOnCheckedChangeListener((c, on) -> p.put("fotos", on)); root.addView(fo);
        sec("💌 Que te escriban primero");
        LinearLayout fq = Ui.row(this);
        for (String[] f : new String[][]{{"poco", "Poco"}, {"normal", "Normal"}, {"mucho", "Mucho"}}) { final String fk = f[0]; TextView b = Ui.text(this, f[1], 13.5f, Ui.TXT, true); b.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
            b.setBackground(Ui.round(Engine.dmFreq(this).equals(fk) ? Ui.PINK : Ui.CARD2, 14, this)); b.setOnClickListener(v -> { p.put("dm_freq", fk); render(); }); fq.addView(b, Ui.m(Ui.wrap(), this, 0, 0, 6, 0)); }
        root.addView(fq, Ui.m(Ui.full(), this, 0, 4, 0, 4));
        note("Revisan cada ~1 h, rotando chicas, y usan lo que recuerdan de ti. Nunca entre 1 y 8 AM. Poco ≈ 3 al día, normal ≈ 6, mucho ≈ 12.");
        CheckBox nt = new CheckBox(this); nt.setText("Que me escriban primero con notificación"); nt.setTextColor(Ui.TXT); nt.setChecked(p.flag("notif", true)); nt.setOnCheckedChangeListener((c, on) -> { p.put("notif", on); Notif.schedule(this); }); root.addView(nt);
        note("Cada 🔄 gasta máx. ~5 llamadas (1 publicación + historia, 2 comentarios, a veces un DM). Tope automático: " + Cfg.DAILY_AUTO_CALLS + " llamadas al día; lo que tú escribes en chats no cuenta. Tu foto: 1 llamada de visión + 3–4 comentarios.");
        sec("🔊 Voces");
        note("Mili 22 mexicana: Vale, Luna, Mora, Rosa, Kira, Aline, Mili Bestial\nLía 24 fresa: Lía, Nieve\nRenata 25 norteña: Renata, Brisa, Yatziriy\nSi tu llave es de otro proyecto de Google, la voz se crea sola una vez por llave.");
        TextView cl = Ui.btn(this, "🧹 Borrar audios guardados", 0xFF2E2350); cl.setOnClickListener(v -> { Voz.clearCache(this); Toast.makeText(this, "Listo", Toast.LENGTH_SHORT).show(); }); root.addView(cl, Ui.m(Ui.wrap(), this, 0, 6, 0, 0));
        sec("💾 Respaldo");
        note("Exporta todo (publicaciones, historias, chats y grupo) para seguirle después o pasarlo a otro cel. Las llaves NO se exportan.");
        TextView ej = Ui.btn(this, "📤 Exportar respaldo (.json)", Ui.PURPLE); ej.setOnClickListener(v -> create(EXP_JSON, "application/json", ".json")); root.addView(ej, Ui.m(Ui.wrap(), this, 0, 6, 0, 0));
        TextView et = Ui.btn(this, "📄 Exportar chats en texto (.txt)", Ui.PURPLE); et.setOnClickListener(v -> create(EXP_TXT, "text/plain", ".txt")); root.addView(et, Ui.m(Ui.wrap(), this, 0, 6, 0, 0));
        TextView im = Ui.btn(this, "📥 Importar respaldo (.json)", Ui.PINK); im.setOnClickListener(v -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), IMP)); root.addView(im, Ui.m(Ui.wrap(), this, 0, 6, 0, 0));
        TextView del = Ui.btn(this, "🗑️ Borrar todo el historial", 0xFF5A1530);
        del.setOnClickListener(v -> new AlertDialog.Builder(this).setMessage("¿Borrar publicaciones, historias y chats?").setPositiveButton("Borrar", (d, w) -> { Store.replace(this, new JSONObject()); Toast.makeText(this, "Borrado", Toast.LENGTH_SHORT).show(); }).setNegativeButton("No", null).show());
        root.addView(del, Ui.m(Ui.wrap(), this, 0, 14, 0, 0));
        note("\nChicas Red " + Cfg.VER + " · solo para adultos. Último cerebro usado: " + (Ai.last.isEmpty() ? "—" : Ai.last));
        setContentView(sc);
    }
    void keys(String prov, String title, String link) {
        sec(title);
        for (int i = 0; i < Prefs.MAX_KEYS; i++) {
            final String kn = Prefs.keyName(prov, i); String cur = p.secret(kn);
            LinearLayout r = Ui.row(this);
            EditText e = Ui.input(this, cur.isEmpty() ? "Llave " + (i + 1) + " (vacía)" : "Llave " + (i + 1) + ": " + Prefs.mask(cur));
            e.setSingleLine(true); e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD); e.setTransformationMethod(android.text.method.PasswordTransformationMethod.getInstance()); e.setTextSize(14); e.setTag("key_" + kn);
            r.addView(e, Ui.weight());
            TextView s = Ui.text(this, "💾", 22, Ui.TXT, false); s.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 4), 0); s.setTag("save_" + kn);
            s.setOnClickListener(v -> { String val = e.getText().toString(); if (val.trim().isEmpty()) return; boolean ok = p.setSecret(kn, val); Toast.makeText(this, ok ? "Llave guardada 🔒" : "No se pudo guardar", Toast.LENGTH_SHORT).show(); render(); });
            r.addView(s);
            if (!cur.isEmpty()) { TextView x = Ui.text(this, "✖", 20, 0xFFFF6B6B, false); x.setPadding(Ui.dp(this, 8), 0, 0, 0); x.setOnClickListener(v -> { p.setSecret(kn, ""); render(); }); r.addView(x); }
            root.addView(r, Ui.m(Ui.full(), this, 0, 4, 0, 0));
        }
        LinearLayout r = Ui.row(this);
        TextView get = Ui.text(this, "Sacar llave gratis ↗", 14, Ui.CYAN, true); get.setPadding(0, Ui.dp(this, 8), Ui.dp(this, 20), Ui.dp(this, 4));
        get.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)))); r.addView(get);
        TextView test = Ui.text(this, "🧪 Probar", 14, Ui.CYAN, true); test.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
        test.setOnClickListener(v -> { Toast.makeText(this, "Probando…", Toast.LENGTH_SHORT).show(); new Thread(() -> {
            StringBuilder sb = new StringBuilder(); int n = 1;
            for (String k : p.keys(prov)) { String er = Ai.testKey(prov, k); sb.append("Llave ").append(n++).append(": ").append(er == null ? "✅ sirve" : "❌ " + er).append("\n"); }
            String out = sb.length() == 0 ? "No hay llaves" : sb.toString().trim();
            runOnUiThread(() -> new AlertDialog.Builder(this).setTitle("Resultado").setMessage(out).setPositiveButton("Ok", null).show()); }).start(); });
        r.addView(test); root.addView(r);
    }
    void create(int req, String mime, String ext) {
        String n = "chicas-red-" + new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date()) + ext;
        startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE, n), req);
    }
    static String toTxt(android.content.Context c) {
        StringBuilder sb = new StringBuilder("Chicas Red — respaldo de chats\n"); SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        sb.append("\n=== Grupo: Las 12 ===\n"); line(c, sb, Store.group(c), f);
        for (Personas.P g : Personas.all(c)) { JSONArray a = Store.chat(c, g.id); if (a.length() == 0) continue; sb.append("\n=== ").append(g.nombre).append(" ===\n"); line(c, sb, a, f); }
        sb.append("\n=== Publicaciones ===\n"); JSONArray ps = Store.posts(c);
        for (int i = ps.length() - 1; i >= 0; i--) { JSONObject p = ps.optJSONObject(i); sb.append("[").append(f.format(new Date(p.optLong("t")))).append("] ").append(Engine.name(c, p.optString("who"))).append(" publicó: ").append(p.optString("text")).append("\n");
            JSONArray cm = p.optJSONArray("comments"); for (int k = 0; k < cm.length(); k++) sb.append("    ↳ ").append(Engine.name(c, cm.optJSONObject(k).optString("who"))).append(": ").append(cm.optJSONObject(k).optString("text")).append("\n"); }
        return sb.toString();
    }
    static void line(android.content.Context c, StringBuilder sb, JSONArray a, SimpleDateFormat f) {
        for (int i = 0; i < a.length(); i++) { JSONObject m = a.optJSONObject(i); sb.append("[").append(f.format(new Date(m.optLong("t")))).append("] ").append("me".equals(m.optString("from")) ? "Tú" : Engine.name(c, m.optString("from"))).append(": ").append(m.optString("text")).append("\n"); }
    }
    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        Uri u = data.getData();
        try {
            if (req == EXP_JSON || req == EXP_TXT) {
                String out = req == EXP_JSON ? new JSONObject().put("app", "chicas-red").put("ver", Cfg.VER).put("estado", Store.get(this)).toString(1) : toTxt(this);
                try (OutputStream o = getContentResolver().openOutputStream(u, "wt")) { o.write(out.getBytes(StandardCharsets.UTF_8)); }
                Toast.makeText(this, "Exportado ✅", Toast.LENGTH_SHORT).show();
            } else if (req == IMP) {
                byte[] b; try (InputStream in = getContentResolver().openInputStream(u)) { b = Img.read(in); }
                JSONObject j = new JSONObject(new String(b, StandardCharsets.UTF_8)); JSONObject est = j.has("estado") ? j.getJSONObject("estado") : j;
                if (!est.has("posts") && !est.has("chats")) throw new Exception("no es respaldo");
                new AlertDialog.Builder(this).setMessage("¿Reemplazar todo con este respaldo?").setPositiveButton("Sí", (d, w) -> { Store.replace(this, est); Toast.makeText(this, "Importado ✅", Toast.LENGTH_SHORT).show(); }).setNegativeButton("No", null).show();
            }
        } catch (Exception e) { Toast.makeText(this, "No se pudo: ese archivo no es un respaldo de Chicas Red", Toast.LENGTH_LONG).show(); }
    }
}
