package com.chicasred.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 🕷️ Araña (v2.2): analiza una captura de pantalla SIN accesibilidad ni captura de pantalla del sistema.
 * Entra por "Compartir → Chicas Red" (ACTION_SEND image/*) o con el botón de galería. Visión gratis (Gemini primero, luego Groq/Pollinations),
 * las chicas discuten en el grupo de investigación (cada una desde su especialidad, con coach) y sale UNA tarjeta "respuesta chida" en Tips.
 */
public class SpiderActivity extends Activity {
    static final int PICK = 71, TURNS = 8;
    static final String PROMPT = "Esto es una captura de pantalla de un celular. Descríbela en español sencillo y corto (máximo 8 renglones): 1) qué app o pantalla es y qué está pasando; 2) el texto importante que se lee, copiado tal cual entre comillas, con números y nombres; 3) detalles clave (montos, fechas, botones, avisos). No inventes lo que no se ve. Si hay personas, no adivines quiénes son.";
    String photo; ImageView prev; EditText q; TextView go, log; LinearLayout res; boolean busy;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); Ui.dark(this);
        ScrollView sc = new ScrollView(this); LinearLayout root = Ui.col(this); root.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 40)); root.setBackgroundColor(Ui.BG); sc.addView(root);
        LinearLayout top = Ui.row(this); TextView back = Ui.text(this, "←", 24, Ui.TXT, true); back.setPadding(0, 0, Ui.dp(this, 14), 0); back.setOnClickListener(v -> finish());
        top.addView(back); top.addView(Ui.text(this, "🕷️ Araña", 22, Ui.TXT, true)); root.addView(top);
        root.addView(Ui.text(this, "Toma una captura con tu cel, dale Compartir → Chicas Red (o elígela aquí). Las 12 la analizan desde su especialidad y te dejan una respuesta en Tips. No usa accesibilidad ni graba tu pantalla.", 13.5f, Ui.DIM, false), Ui.m(Ui.full(), this, 0, 8, 0, 8));
        prev = new ImageView(this); prev.setAdjustViewBounds(true); prev.setMaxHeight(Ui.dp(this, 260)); prev.setVisibility(android.view.View.GONE); prev.setBackground(Ui.round(Ui.CARD2, 10, this));
        root.addView(prev, Ui.full());
        TextView pick = Ui.btn(this, "🖼️ Elegir captura de la galería", 0xFF2E2350); pick.setOnClickListener(v -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), PICK));
        root.addView(pick, Ui.m(Ui.full(), this, 0, 8, 0, 0));
        q = Ui.input(this, "¿Qué quieres saber? (opcional)"); root.addView(q, Ui.m(Ui.full(), this, 0, 8, 0, 0));
        go = Ui.btn(this, "🕷️ Analizar con las 12", Ui.PINK); go.setOnClickListener(v -> start()); root.addView(go, Ui.m(Ui.full(), this, 0, 8, 0, 8));
        log = Ui.text(this, "", 13, Ui.DIM, false); root.addView(log, Ui.full());
        res = Ui.col(this); root.addView(res, Ui.full());
        setContentView(sc); handle(getIntent());
    }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); handle(i); }
    void handle(Intent i) {
        if (i == null || !Intent.ACTION_SEND.equals(i.getAction())) return;
        Uri u = i.getParcelableExtra(Intent.EXTRA_STREAM); if (u == null) return;
        String t = i.getStringExtra(Intent.EXTRA_TEXT); if (t != null && q.getText().length() == 0) q.setText(t);
        load(u);
    }
    void load(Uri u) {
        try { File f = new File(Store.photoDir(this), Engine.id() + ".jpg"); photo = Img.saveFrom(this, u, f); prev.setVisibility(android.view.View.VISIBLE); Img.file(this, photo, prev, 1080); }
        catch (Exception e) { Toast.makeText(this, "No pude abrir esa imagen", Toast.LENGTH_SHORT).show(); }
    }
    @Override protected void onActivityResult(int req, int res, Intent d) {
        if (req != PICK) return;
        if (res == RESULT_OK && d != null && d.getData() != null) { load(d.getData()); if (photo != null) return; }
        if (Cfg.TEST) { try { File tj = new File(getCacheDir(), "test.jpg"); try (java.io.InputStream in = getAssets().open("test.jpg"); java.io.FileOutputStream o = new java.io.FileOutputStream(tj)) { o.write(Img.read(in)); } load(Uri.fromFile(tj)); } catch (Exception ignored) { } }
    }
    void say(String s) { runOnUiThread(() -> log.setText(s)); }
    void start() {
        if (busy) return; if (photo == null) { Toast.makeText(this, "Primero elige o comparte una captura", Toast.LENGTH_SHORT).show(); return; }
        String question = q.getText().toString().trim(); String g = Guard.guard(question); if (g != null) { Toast.makeText(this, g, Toast.LENGTH_LONG).show(); return; }
        busy = true; go.setText("⏳ Trabajando…"); res.removeAllViews(); final android.content.Context app = getApplicationContext(); final String ph = photo;
        new Thread(() -> {
            String err = null; JSONObject tip = null;
            try { tip = run(app, ph, question, this::say); } catch (Exception e) { err = e.getMessage() == null ? "algo falló" : e.getMessage(); }
            final JSONObject ft = tip; final String fe = err;
            runOnUiThread(() -> { busy = false; go.setText("🕷️ Analizar con las 12");
                if (ft == null) { log.setText("No pude: " + fe); return; }
                log.setText("Listo ✅ ya quedó en 💡 Tips y la plática en el grupo.");
                res.addView(Ui.text(this, "🕷️ Respuesta chida: " + ft.optString("title"), 17.5f, Ui.TXT, true), Ui.full());
                res.addView(Ui.text(this, ft.optString("summary"), 14.5f, 0xFFE6DDF7, false), Ui.m(Ui.full(), this, 0, 6, 0, 0));
                TextView open = Ui.btn(this, "💡 Ver en Tips", Ui.PINK); open.setOnClickListener(v -> { Ui.go(this, new Intent(this, MainActivity.class).putExtra("tab", "tips").addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)); finish(); });
                res.addView(open, Ui.m(Ui.full(), this, 0, 10, 0, 0)); });
        }).start();
    }

    interface Say { void say(String s); }
    /** Todo el flujo. Devuelve el tip guardado. */
    static JSONObject run(android.content.Context c, String photo, String question, Say say) throws Exception {
        say.say("🕷️ Viendo la captura…");
        byte[] jpg = Img.forScreen(c, photo); if (jpg == null) throw new Exception("no pude leer la imagen");
        String desc = Ai.vision(c, jpg, PROMPT, 700, true);
        if (desc.isEmpty()) throw new Exception("ningún modelo de visión gratis respondió. Revisa tus llaves de Gemini/Groq en Ajustes o intenta en un minuto");
        if (Guard.badOutput(desc)) throw new Exception("esa captura no la puedo analizar");
        String gid = "grupo"; Store.spend(c, TURNS + 2);
        Talk.setSerious(c, gid, true); Talk.setTopic(c, gid, "Captura de pantalla (Araña)");
        Store.chat(c, gid).put(Store.msg("me", "🕷️ Araña: " + Memory.cut(desc, 220) + (question.isEmpty() ? "" : "\nPregunta: " + question)).put("kind", "topic"));
        List<String> mem = Store.members(c, gid); Collections.shuffle(mem); StringBuilder tr = new StringBuilder(); List<String> who = new ArrayList<>(); int turn = 0;
        for (String id : mem) {
            if (turn >= TURNS) break; Personas.P g = Personas.get(c, id); if (g == null) continue;
            say.say("💬 " + g.nombre + " opina (" + (turn + 1) + "/" + TURNS + ")…");
            try {
                String line = null, coach = "";
                for (int at = 0; at < 2 && line == null; at++) {
                    List<Ai.Msg> hist = ChatActivity.historyOf(c, gid, g);
                    hist.add(new Ai.Msg("user", Talk.instruction(c, gid, false, "") + Research.spiderRules(c, g, turn + 1, desc, question)));
                    Research.Turn t = Research.parse(Ai.complete(c, Personas.system(c, g, "grupo", gid, true), hist, 450, true));
                    if (t.msg.isEmpty() || Guard.badOutput(t.msg) || Talk.addressesHim(c, t.msg)) continue;
                    line = t.msg; coach = t.coach;
                }
                if (line == null) continue;
                Store.addMsg(c, gid, g.id, line, null); tr.append(g.nombre).append(": ").append(line).append("\n");
                if (!coach.isEmpty() && !Guard.badOutput(coach) && !Talk.addressesHim(c, coach)) { Store.addMsg(c, gid, g.id, coach, "coach"); tr.append("  🤖 ").append(coach.replace("\n", " | ")).append("\n"); }
                who.add(g.id); turn++;
            } catch (Exception e) { if (turn == 0 && e.getMessage() != null && e.getMessage().contains("llave")) throw e; }
        }
        if (turn < 2) throw new Exception("las chicas no alcanzaron a platicar (¿sin llaves o sin internet?)");
        say.say("🧩 Armando la respuesta chida…");
        String sys = "Eres la secretaria del grupo. Con la descripción de una captura y la discusión de varias chicas armas UNA respuesta concentrada en español mexicano sencillo, sin palabras técnicas ni servicios pagados, sin la frase «primer paso». "
                + "«verificado» SOLO para datos que se leen en la descripción de la captura: copia en «cita» un pedazo EXACTO (mín. 3 palabras) de la descripción. Interpretaciones o consejos son «hipotesis»; lo que depende de algo que no se ve es «suposicion».";
        List<Ai.Msg> m = new ArrayList<>();
        m.add(new Ai.Msg("user", "DESCRIPCIÓN DE LA CAPTURA:\n" + desc + "\n\n" + (question.isEmpty() ? "Él no preguntó nada: explica qué pasa y qué hacer." : "Pregunta de él: " + question) + "\n\nDISCUSIÓN:\n" + tr
                + "\nDevuelve SOLO JSON: {\"titulo\":\"corto\",\"que_pasa\":\"1 a 3 frases\",\"que_hacer\":\"UNA acción de menos de 15 min, gratis y desde el cel\",\"puntos\":[{\"txt\":\"punto corto\",\"tipo\":\"verificado|hipotesis|suposicion\",\"cita\":\"\"}]} con 3 a 5 puntos."));
        String r = Ai.complete(c, sys, m, 900, true);
        JSONObject j = new JSONObject(r.substring(r.indexOf('{'), r.lastIndexOf('}') + 1));
        String title = Research.cutWords(j.optString("titulo", "Respuesta de la captura"), 70), pasa = Research.tight(j.optString("que_pasa"), 3, 320), hacer = Research.tight(j.optString("que_hacer"), 2, 240);
        if (pasa.isEmpty() || hacer.isEmpty() || Guard.badOutput(title + pasa + hacer)) throw new Exception("la respuesta salió vacía, intenta otra vez");
        JSONArray pts = new JSONArray(), src = j.optJSONArray("puntos"); String fd = Research.flat(desc); int rank = 2;
        for (int i = 0; src != null && i < src.length() && i < 5; i++) {
            JSONObject p = src.optJSONObject(i); String tipo = Talk.norm(p.optString("tipo")), txt = Research.tight(p.optString("txt"), 1, 160); if (txt.isEmpty()) continue;
            if (tipo.startsWith("verif")) { String ct = Research.flat(p.optString("cita")); tipo = ct.split(" ").length >= 3 && fd.contains(ct) ? "verificado" : "hipotesis"; } else tipo = tipo.startsWith("supo") ? "suposicion" : "hipotesis";
            rank = Math.min(rank, "suposicion".equals(tipo) ? 0 : "hipotesis".equals(tipo) ? 1 : 2);
            pts.put(new JSONObject().put("txt", txt).put("tipo", tipo));
        }
        String lbl = rank == 2 && pts.length() > 0 ? "verificado" : rank == 0 ? "suposicion" : "hipotesis";
        JSONArray wj = new JSONArray(); for (String s : who) wj.put(s);
        JSONObject tip = new JSONObject().put("id", Engine.id()).put("title", title).put("summary", "📍 Qué pasa: " + pasa + "\n👉 Qué hacer (menos de 15 min): " + hacer).put("topic", "🕷️ Araña").put("who", wj)
                .put("kind", "spider").put("photo", photo).put("points", pts).put("lbl", lbl).put("src_url", "").put("src_title", "tu captura")
                .put("t", System.currentTimeMillis()).put("group", gid).put("seen", false).put("star", false).put("discarded", false).put("excerpt", Memory.cut("Captura: " + desc + "\n\n" + tr, 1500));
        Research.addTip(c, tip);
        Store.chat(c, gid).put(Store.msg("me", "🕷️ Respuesta chida lista: «" + title + "» (está en 💡 Tips)").put("kind", "topic"));
        Store.setUnread(c, gid, Store.unread(c, gid) + 1); Store.save(c);
        return tip;
    }
    @Override public void finish() { super.finish(); Ui.back(this); }
}
