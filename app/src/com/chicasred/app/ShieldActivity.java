package com.chicasred.app;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 🛡️ ¿Me están manipulando? (v2.2) Solo DEFENSIVO: Alfredo pega un mensaje o cuenta una situación y las chicas dicen si hay
 * tácticas de presión, las explican en palabras simples, cómo detectarlas y cómo contestar tranquilo.
 * Las chicas NUNCA usan estas tácticas ni con él ni entre ellas (regla dura en Personas.system).
 */
public class ShieldActivity extends Activity {
    /** Los 12 patrones: nombre en palabras simples + qué es. */
    static final String[][] PAT = {
        {"Te quitan el mando", "Se meten a decidir por ti hasta que ya casi no decides tú."},
        {"Te ponen en un callejón sin salida", "Te piden cosas que se contradicen entre sí, así que hagas lo que hagas quedas mal."},
        {"Resistirte sale más caro que ceder", "Hacen que decir «no» te cueste más (enojos, culpa, castigos) que decir «sí»."},
        {"Te empujan a rendirte pronto", "Te llevan rápido al punto donde ya te cansaste y cedes para que acabe."},
        {"Te quitan el derecho a decir que no", "En un tema en particular ya no se vale decir «no»."},
        {"Te hacen justificarte a ti", "Tú tienes que explicar y demostrar todo; la otra persona no explica nada."},
        {"Te cierran las salidas con dignidad", "Te dejan sin forma de echarte para atrás sin quedar mal."},
        {"Te meten obligaciones que parecen tuyas", "Te hacen sentir que tú elegiste algo que en realidad te pusieron."},
        {"Juntan ventaja desigual contra ti", "Poco a poco la otra persona se queda con más poder, información o favores que tú."},
        {"Te castigan por dudar", "Si dudas, preguntas o piensas, te cae burla, enojo, silencio o culpa."},
        {"Te vuelven dependiente", "Lo que empezó como apoyo se convierte en que ya no puedes sin esa persona."},
        {"Ceder poquito a poquito, una y otra vez", "Te piden algo chiquito, luego otro poco más, y así vas cediendo en ciclo."},
    };
    LinearLayout out; EditText in; TextView go; boolean busy;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); Ui.dark(this);
        ScrollView sc = new ScrollView(this); LinearLayout root = Ui.col(this); root.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 40)); root.setBackgroundColor(Ui.BG); sc.addView(root);
        LinearLayout top = Ui.row(this); TextView back = Ui.text(this, "←", 24, Ui.TXT, true); back.setPadding(0, 0, Ui.dp(this, 14), 0); back.setOnClickListener(v -> finish());
        top.addView(back); top.addView(Ui.text(this, "🛡️ ¿Me están manipulando?", 21, Ui.TXT, true)); root.addView(top);
        root.addView(Ui.text(this, "Pega el mensaje o cuenta qué está pasando. Las chicas te dicen si hay presión, cómo se nota y cómo contestar tranquilo. Solo sirve para defenderte; ellas nunca usan esas tácticas contigo.", 13.5f, Ui.DIM, false), Ui.m(Ui.full(), this, 0, 8, 0, 8));
        in = Ui.input(this, "Pega aquí el mensaje o platica la situación…"); in.setMinLines(5); in.setGravity(Gravity.TOP); in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        root.addView(in, Ui.full());
        go = Ui.btn(this, "🔍 Revisar", Ui.PINK); go.setOnClickListener(v -> analyze()); root.addView(go, Ui.m(Ui.full(), this, 0, 8, 0, 8));
        out = Ui.col(this); root.addView(out, Ui.full());
        setContentView(sc);
        if (getIntent().hasExtra("text")) in.setText(getIntent().getStringExtra("text"));
    }

    void analyze() {
        if (busy) return;
        String txt = in.getText().toString().trim();
        if (txt.length() < 8) { Toast.makeText(this, "Escribe o pega un poco más", Toast.LENGTH_SHORT).show(); return; }
        String g = Guard.guard(txt); if (g != null) { Toast.makeText(this, g, Toast.LENGTH_LONG).show(); return; }
        busy = true; go.setText("⏳ Revisando…"); out.removeAllViews();
        final android.content.Context app = getApplicationContext();
        new Thread(() -> {
            String err = null; JSONObject res = null;
            try { res = run(app, txt); } catch (Exception e) { err = e.getMessage() == null ? "no pude analizar" : e.getMessage(); }
            final JSONObject fr = res; final String fe = err;
            runOnUiThread(() -> { busy = false; go.setText("🔍 Revisar"); if (fr == null) out.addView(Ui.text(this, "No pude revisar ahorita: " + fe + "\nRevisa tus llaves en Ajustes o intenta en un minuto.", 14, Ui.DIM, false)); else show(fr); });
        }).start();
    }

    static JSONObject run(android.content.Context c, String txt) throws Exception {
        StringBuilder pats = new StringBuilder();
        for (int i = 0; i < PAT.length; i++) pats.append(i + 1).append(") ").append(PAT[i][0]).append(": ").append(PAT[i][1]).append("\n");
        String sys = "Eres un detector DEFENSIVO de manipulación para una persona adulta. Lees un mensaje o una situación que alguien te cuenta y dices si hay tácticas de presión, explicado en español mexicano sencillo, sin términos técnicos, concentrado y directo. "
                + "Solo ayudas a defenderse: nunca enseñas a manipular a otros ni sugieres contraatacar con las mismas tácticas. Si no hay señales claras, dilo honestamente; NO inventes señales ni exageres. Cada señal debe apoyarse en una frase real del texto. "
                + "Las respuestas sugeridas son tranquilas, cortas, firmes y respetuosas. Si ves amenazas, violencia o riesgo, dilo y recomienda hablar con alguien de confianza o buscar ayuda real.\nPATRONES POSIBLES:\n" + pats;
        List<Personas.P> three = new ArrayList<>(); for (String id : new String[]{"mora", "brisa", "nieve"}) { Personas.P p = Personas.get(c, id); if (p != null) three.add(p); }
        StringBuilder vz = new StringBuilder();
        for (Personas.P p : three) vz.append("- ").append(p.id).append(" (").append(p.nombre).append(", ").append(p.vibe).append(", especialidad ").append(Research.specName(p.id)).append(")\n");
        List<Ai.Msg> m = new ArrayList<>();
        m.add(new Ai.Msg("user", "TEXTO A REVISAR:\n«" + Memory.cut(txt, 2500) + "»\n\nTres chicas dan su comentario corto (1 frase de máx. 20 palabras, en su estilo, hablándole al usuario de «tú», sin tácticas de presión):\n" + vz
                + "\nDevuelve SOLO JSON: {\"veredicto\":\"sin_senales|posibles|claras\",\"resumen\":\"1 o 2 frases\",\"senales\":[{\"patron\":1,\"cita\":\"frase exacta del texto\",\"que_es\":\"qué hace en palabras simples\",\"como_se_nota\":\"cómo detectarlo la próxima vez\",\"como_contestar\":\"qué decir con calma\"}],\"chicas\":[{\"id\":\"mora\",\"texto\":\"...\"}]}. Máximo 4 señales. Si no hay, senales va vacío."));
        String r = Ai.complete(c, sys, m, 1400, true);
        JSONObject j = new JSONObject(r.substring(r.indexOf('{'), r.lastIndexOf('}') + 1));
        // filtro de salida: nada raro ni inventado
        if (Guard.badOutput(j.toString())) throw new Exception("la respuesta no pasó el filtro, intenta otra vez");
        String flat = Research.flat(txt); JSONArray ok = new JSONArray(), sg = j.optJSONArray("senales");
        if (sg != null) for (int i = 0; i < sg.length(); i++) {
            JSONObject s = sg.optJSONObject(i); int p = s.optInt("patron", 0); if (p < 1 || p > 12) continue;
            String cita = Research.flat(s.optString("cita")); if (cita.length() < 4 || !(flat.contains(cita) || cita.length() > 12 && flat.contains(cita.substring(0, Math.min(cita.length(), 30))))) continue;
            ok.put(s);
        }
        j.put("senales", ok);
        if (ok.length() == 0 && !"sin_senales".equals(j.optString("veredicto"))) j.put("veredicto", "sin_senales").put("resumen", "No encontré una frase clara que muestre presión. Si algo te late raro, cuéntame más detalle.");
        return j;
    }

    void show(JSONObject j) {
        String v = j.optString("veredicto", "sin_senales");
        int col = "claras".equals(v) ? 0xFFDC2626 : "posibles".equals(v) ? 0xFFD97706 : 0xFF15803D;
        String head = "claras".equals(v) ? "🔴 Sí hay presión clara" : "posibles".equals(v) ? "🟡 Puede haber presión" : "🟢 No veo presión clara";
        LinearLayout h = Ui.col(this); h.setBackground(Ui.stroke(Ui.CARD, col, 14, this)); h.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        h.addView(Ui.text(this, head, 18, col, true)); h.addView(Ui.text(this, j.optString("resumen"), 14.5f, Ui.TXT, false), Ui.m(Ui.full(), this, 0, 4, 0, 0));
        out.addView(h, Ui.full());
        JSONArray sg = j.optJSONArray("senales");
        for (int i = 0; sg != null && i < sg.length(); i++) {
            JSONObject s = sg.optJSONObject(i); int p = s.optInt("patron", 1) - 1;
            LinearLayout c = Ui.col(this); c.setBackground(Ui.stroke(Ui.CARD, 0xFF2E2350, 14, this)); c.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
            c.addView(Ui.text(this, "⚠️ " + PAT[p][0], 16.5f, Ui.TXT, true));
            c.addView(Ui.text(this, "Lo que dice: «" + s.optString("cita") + "»", 13.5f, Ui.DIM, false), Ui.m(Ui.full(), this, 0, 4, 0, 0));
            c.addView(Ui.text(this, "Qué es: " + s.optString("que_es", PAT[p][1]), 14, 0xFFE6DDF7, false), Ui.m(Ui.full(), this, 0, 4, 0, 0));
            c.addView(Ui.text(this, "👀 Cómo se nota: " + s.optString("como_se_nota"), 14, 0xFFE6DDF7, false), Ui.m(Ui.full(), this, 0, 4, 0, 0));
            c.addView(Ui.text(this, "💬 Contesta con calma: «" + s.optString("como_contestar") + "»", 14, Ui.CYAN, false), Ui.m(Ui.full(), this, 0, 4, 0, 0));
            out.addView(c, Ui.m(Ui.full(), this, 0, 10, 0, 0));
        }
        JSONArray ch = j.optJSONArray("chicas");
        for (int i = 0; ch != null && i < ch.length(); i++) {
            JSONObject x = ch.optJSONObject(i); Personas.P p = Personas.get(this, x.optString("id")); String t = Research.tight(x.optString("texto"), 2, 200);
            if (p == null || t.isEmpty()) continue;
            LinearLayout r = Ui.row(this); r.setGravity(Gravity.CENTER_VERTICAL); r.addView(Ui.face(this, p, 36));
            LinearLayout b = Ui.col(this); b.addView(Ui.text(this, p.nombre + " · " + Research.specName(p.id), 11.5f, p.colorInt(), true)); b.addView(Ui.text(this, t, 14, Ui.TXT, false));
            b.setBackground(Ui.round(Ui.CARD, 14, this)); b.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
            r.addView(b, Ui.m(Ui.weight(), this, 8, 0, 0, 0)); out.addView(r, Ui.m(Ui.full(), this, 0, 10, 0, 0));
        }
        out.addView(Ui.text(this, "Esto es una guía, no un diagnóstico. Si hay amenazas o violencia, habla con alguien de confianza o busca ayuda real.", 12, Ui.DIM, false), Ui.m(Ui.full(), this, 0, 12, 0, 0));
    }
    @Override public void finish() { super.finish(); Ui.back(this); }
}
