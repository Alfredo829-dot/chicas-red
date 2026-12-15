package com.chicasred.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Chat privado o grupo (2–3 chicas o las 12). Burbujas a lo ancho, puntitos de "escribiendo", respuestas escalonadas, 🍿 y 🎁. */
public class ChatActivity extends Activity {
    String id; boolean group; final java.util.Queue<String> pendingQueue = new java.util.ArrayDeque<>(); Personas.P girl; LinearLayout list; ScrollView sc; TextView sub, pop; View dots; boolean busy; volatile boolean popcorn; Handler h = new Handler(); int dotN;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); Ui.dark(this);
        id = getIntent().getStringExtra("id"); group = id.equals("grupo") || id.startsWith("g_"); if (!group) girl = Personas.get(this, id);
        Store.setUnread(this, id, 0);
        LinearLayout root = Ui.col(this); root.setBackgroundColor(Ui.BG);
        LinearLayout top = Ui.row(this); top.setBackgroundColor(Ui.CARD); top.setPadding(Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        TextView back = Ui.text(this, "←", 24, Ui.TXT, true); back.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 10), 0); back.setOnClickListener(v -> finish()); top.addView(back);
        if (!group) { View av = Ui.face(this, girl, 40); av.setOnClickListener(v -> Ui.go(this, new Intent(this, ProfileActivity.class).putExtra("id", id))); top.addView(av); }
        LinearLayout tt = Ui.col(this); tt.setPadding(Ui.dp(this, 10), 0, 0, 0);
        tt.addView(Ui.text(this, group ? Store.groupName(this, id) : girl.nombre, 17, Ui.TXT, true));
        sub = Ui.text(this, idle(), 12.5f, Ui.DIM, false); sub.setMaxLines(1); sub.setEllipsize(android.text.TextUtils.TruncateAt.END); tt.addView(sub);
        top.addView(tt, Ui.weight());
        if (group) { pop = Ui.text(this, "▶️ Auto", 15, Ui.TXT, true); pop.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6)); pop.setContentDescription("Auto"); pop.setBackground(Ui.round(Ui.CARD2, 16, this)); pop.setOnClickListener(v -> togglePop()); top.addView(pop); }
        else { TextView gift = Ui.text(this, "🎁", 24, Ui.TXT, false); gift.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0); gift.setContentDescription("Regalo"); gift.setOnClickListener(v -> giftDialog()); top.addView(gift); }
        { TextView hot = Ui.text(this, "🔥", 22, Ui.TXT, false); hot.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0); hot.setContentDescription("+21"); hot.setOnClickListener(v -> plusMenu()); top.addView(hot); }
        root.addView(top, Ui.full());
        if (group) root.addView(talkBar(), Ui.full());
        sc = new ScrollView(this); list = Ui.col(this); list.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8)); sc.addView(list);
        root.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout bar = Ui.row(this); bar.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 8));
        EditText et = Ui.input(this, group ? Persona.anyMale(this) ? "Mensaje al grupo… (@Nombre pa’ que conteste)" : "Mensaje al grupo… (@Nombre pa’ que conteste ella)" : "Mensaje para " + girl.nombre + "…"); et.setMaxLines(5);
        bar.addView(et, Ui.weight());
        TextView send = Ui.text(this, "➤", 26, Ui.PINK, true); send.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 6), 0); send.setContentDescription("Enviar"); bar.addView(send);
        send.setOnClickListener(v -> { String t = et.getText().toString().trim(); if (t.isEmpty()) return; et.setText(""); send(t); });
        root.addView(bar, Ui.full());
        setContentView(root); render();
        String pre = getIntent().getStringExtra("send"); if (pre != null && b == null) send(pre);
        if (group && getIntent().getBooleanExtra("auto", false) && b == null && !popcorn) h.postDelayed(this::togglePop, 800);
    }
    String idle() { if (!group) return girl.edad + " · " + Social.level(Store.aff(this, id)) + (Store.relMe(this, id).isEmpty() ? "" : " · " + Store.relMe(this, id)); StringBuilder s = new StringBuilder(); for (String m : Store.members(this, id)) s.append(s.length() > 0 ? ", " : "").append(Engine.name(this, m)); return s.toString(); }
    JSONArray data() { return Store.chat(this, id); }
    void render() {
        list.removeAllViews(); JSONArray a = data();
        if (a.length() == 0) { TextView e = Ui.text(this, group ? Persona.anyMale(this) ? "Saluda 😏  o prende 🍿 y mira cómo platican" : "Salúdalas 😏  o prende 🍿 y mira cómo platican entre ellas" : "Escríbele a " + girl.nombre + " 💬  o mándale un 🎁", 15, Ui.DIM, false); e.setGravity(Gravity.CENTER); e.setPadding(0, Ui.dp(this, 30), 0, 0); list.addView(e, Ui.full()); }
        for (int i = 0; i < a.length(); i++) list.addView(bubble(a.optJSONObject(i)), Ui.m(Ui.full(), this, 0, 3, 0, 3));
        dots = typingRow(); dots.setVisibility(View.GONE); list.addView(dots);
        sc.post(() -> sc.fullScroll(View.FOCUS_DOWN));
    }
    View typingRow() { TextView t = Ui.text(this, "•••", 20, Ui.DIM, true); t.setPadding(Ui.dp(this, 14), Ui.dp(this, 2), Ui.dp(this, 14), Ui.dp(this, 2)); t.setBackground(Ui.round(Ui.CARD, 16, this)); LinearLayout r = Ui.row(this); r.addView(t); return r; }
    final Runnable dotAnim = new Runnable() { @Override public void run() { if (dots == null) return; TextView t = (TextView) ((LinearLayout) dots).getChildAt(0); dotN = (dotN + 1) % 3; t.setText(dotN == 0 ? "•  " : dotN == 1 ? "•• " : "•••"); h.postDelayed(this, 350); } };
    void typing(Personas.P g) { runOnUiThread(() -> { if (g == null) { dots.setVisibility(View.GONE); sub.setText(idle()); h.removeCallbacks(dotAnim); return; } sub.setText(g.nombre + " está escribiendo…"); dots.setVisibility(View.VISIBLE); h.removeCallbacks(dotAnim); h.post(dotAnim); sc.post(() -> sc.fullScroll(View.FOCUS_DOWN)); }); }
    View bubble(JSONObject m) {
        String from = m.optString("from");
        if ("coach".equals(m.optString("kind"))) {
            Personas.P cg = Personas.get(this, from); LinearLayout cr = Ui.row(this);
            LinearLayout cb = Ui.col(this); cb.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
            cb.setBackground(Ui.stroke(0xFF0E1A24, Ui.CYAN, 12, this));
            cb.addView(Ui.text(this, "🤖 IA de " + (cg == null ? from : cg.nombre) + (cg == null ? "" : "  ·  " + Research.specName(cg.id)), 12, Ui.CYAN, true));
            TextView ct = Ui.text(this, m.optString("text"), 13.5f, 0xFFD6F6FF, false); ct.setTextIsSelectable(true); cb.addView(ct, Ui.full());
            cr.addView(cb, Ui.m(Ui.weight(), this, 44, 0, 28, 0)); return cr;
        }
        if ("topic".equals(m.optString("kind"))) { TextView tt = Ui.text(this, m.optString("text"), 13, Ui.CYAN, true); tt.setGravity(Gravity.CENTER); return tt; } boolean mine = "me".equals(from); Personas.P g = mine ? null : Personas.get(this, from);
        LinearLayout r = Ui.row(this); r.setGravity(Gravity.TOP);
        LinearLayout b = Ui.col(this); b.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        boolean gift = "gift".equals(m.optString("kind"));
        b.setBackground(gift ? Ui.stroke(0xFF2A1240, Ui.PINK, 16, this) : Ui.round(mine ? 0xFF3A1550 : Ui.CARD, 16, this));
        if (!mine && group && g != null) { LinearLayout nm = Ui.row(this); nm.addView(Ui.text(this, g.nombre, 13, g.colorInt(), true)); if (Talk.serious(this, id)) nm.addView(Ui.text(this, "  " + Research.specBadge(g.id), 11, Ui.DIM, false)); b.addView(nm, Ui.full()); }
        TextView t = Ui.text(this, m.optString("text"), gift ? 18 : 16, Ui.TXT, false); t.setTextIsSelectable(true); b.addView(t, Ui.full());
        LinearLayout foot = Ui.row(this); foot.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        if (g != null) { TextView sp = Ui.text(this, "🔊", 17, Ui.TXT, false); sp.setPadding(0, Ui.dp(this, 2), Ui.dp(this, 12), 0); sp.setContentDescription("Oír");
            sp.setOnClickListener(v -> Voz.speak(this, Persona.male(this, g.id) ? "hombre" : g.voz, m.optString("text"), s -> sp.setText(s == Voz.LOADING ? "⏳" : s == Voz.PLAYING ? "⏹" : "🔊"))); foot.addView(sp); }
        foot.addView(Ui.text(this, Ui.ago(m.optLong("t")) + (mine ? "  ✓✓" : ""), 11, Ui.DIM, false)); b.addView(foot, Ui.full());
        if (!mine && group && g != null) { View av = Ui.face(this, g, 32); r.addView(av); r.addView(b, Ui.m(Ui.weight(), this, 6, 0, 0, 0)); }
        else r.addView(b, Ui.m(Ui.weight(), this, mine ? 28 : 0, 0, mine ? 0 : 28, 0));
        return r;
    }
    void add(String from, String text, String kind) { Store.addMsg(this, id, from, text, kind); }
    void send(String t) {
        add("me", t, null); render();
        if (busy) { pendingQueue.add(t); return; }   // no se pierde: se contesta al terminar la respuesta en curso
        dispatch(t);
    }
    void dispatch(String t) {
        String gd = Guard.guard(t);
        if (gd != null) { Prefs p = new Prefs(this); if (p.adult() && Guard.minorSignal(t)) p.put("adult", false); add(group ? Store.members(this, id).get(0) : id, gd, null); render(); return; }
        String ac = Adult.command(this, t);
        if (ac != null) { add(group ? Store.members(this, id).get(0) : id, ac, "topic"); render(); return; }
        boolean resumeAuto = group && popcorn;
        if (resumeAuto) { popcorn = false; autoGen++; refreshTalk(); }   // pausa: primero le contestan a él, luego siguen entre ellas
        List<Personas.P> who = new ArrayList<>();
        if (group) {
            String low = t.toLowerCase(); List<String> mem = Store.members(this, id);
            for (String m : mem) { Personas.P p = Personas.get(this, m); if (low.contains(p.nombre.toLowerCase())) who.add(p); }
            if (who.isEmpty()) { List<String> sh = new ArrayList<>(mem); Collections.shuffle(sh); int n = Math.min(sh.size(), mem.size() <= 3 ? mem.size() : 2 + Engine.R.nextInt(2)); for (int i = 0; i < n; i++) who.add(Personas.get(this, sh.get(i))); }
            if (who.size() > 3) who = who.subList(0, 3);
        } else who.add(girl);
        reply(who, resumeAuto ? () -> { if (!isFinishing()) togglePop(); } : null);
    }
    void reply(List<Personas.P> who) { reply(who, null); }
    void reply(List<Personas.P> who, Runnable after) {
        busy = true; final List<Personas.P> w = who;
        new Thread(() -> {
            for (int i = 0; i < w.size(); i++) {
                Personas.P g = w.get(i);
                if (i > 0) sleep(700 + Engine.R.nextInt(1300));
                typing(g);
                try { List<Ai.Msg> hist = history(g); hist.add(new Ai.Msg("user", "(" + new Prefs(this).me() + " te acaba de escribir: contéstale a él directamente, en tu personaje. No sigas la plática entre ustedes ignorándolo. Solo tu mensaje.)")); String r = Engine.safe(Ai.complete(this, Personas.system(this, g, group ? "grupo" : "dm", id, group && Talk.serious(this, id)), hist, 500, false)); sleep(500 + Math.min(2500, r.length() * 18)); add(g.id, r, null); }
                catch (Exception e) { add(g.id, "uy, se me fue la señal 😅 (" + e.getMessage() + ". Revisa tus llaves en ⚙)", null); typing(null); runOnUiThread(this::render); break; }
                runOnUiThread(this::render);
            }
            busy = false; typing(null);
            runOnUiThread(() -> { String next = pendingQueue.poll(); if (next != null) dispatch(next); else if (after != null) after.run(); });
            for (Personas.P g : w) Memory.maybeUpdate(getApplicationContext(), g.id, false);
        }).start();
    }
    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException ignored) { } }
    // ---------- v2.1: tono, tema y Auto ----------
    LinearLayout talk; TextView tDes, tSer, tTopic, counter; String pendingHim; int sessionTurns; volatile int autoGen;
    LinearLayout talkBar() {
        talk = Ui.col(this); talk.setBackgroundColor(Ui.CARD); talk.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), Ui.dp(this, 8));
        LinearLayout r = Ui.row(this);
        tDes = Ui.text(this, "🎉 Desmadre", 13.5f, Ui.TXT, true); tDes.setPadding(Ui.dp(this, 12), Ui.dp(this, 5), Ui.dp(this, 12), Ui.dp(this, 5)); tDes.setContentDescription("Tono desmadre");
        tSer = Ui.text(this, "🧠 Serio", 13.5f, Ui.TXT, true); tSer.setPadding(Ui.dp(this, 12), Ui.dp(this, 5), Ui.dp(this, 12), Ui.dp(this, 5)); tSer.setContentDescription("Tono serio");
        tDes.setOnClickListener(v -> { Talk.setSerious(this, id, false); refreshTalk(); });
        tSer.setOnClickListener(v -> { Talk.setSerious(this, id, true); refreshTalk(); });
        r.addView(tDes); r.addView(tSer, Ui.m(Ui.wrap(), this, 6, 0, 0, 0));
        counter = Ui.text(this, "", 12.5f, Ui.DIM, false); counter.setGravity(Gravity.END); r.addView(counter, Ui.weight());
        talk.addView(r, Ui.full());
        tTopic = Ui.text(this, "", 13, Ui.CYAN, false); tTopic.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6)); tTopic.setBackground(Ui.stroke(Ui.CARD2, 0xFF3A2A60, 14, this));
        tTopic.setContentDescription("Tema"); tTopic.setOnClickListener(v -> topicDialog()); talk.addView(tTopic, Ui.m(Ui.full(), this, 0, 6, 0, 0));
        refreshTalk(); return talk;
    }
    void refreshTalk() {
        if (!group || tDes == null) return;
        boolean se = Talk.serious(this, id);
        tDes.setBackground(Ui.round(se ? 0x00000000 : Ui.PINK, 14, this)); tSer.setBackground(Ui.round(se ? Ui.PURPLE : 0x00000000, 14, this));
        tDes.setAlpha(se ? 0.6f : 1f); tSer.setAlpha(se ? 1f : 0.6f);
        tTopic.setVisibility(se ? View.VISIBLE : View.GONE);
        String t = Talk.topic(this, id); tTopic.setText("🧠 Tema: " + (t.isEmpty() ? "(sin tema: toca aquí)" : t) + "   ✏️");
        counter.setText(popcorn || sessionTurns > 0 ? sessionTurns + "/" + Talk.SESSION_CAP + " auto" : "");
        pop.setText(popcorn ? "⏸ Pausa" : "▶️ Auto"); pop.setBackground(Ui.round(popcorn ? Ui.PINK : Ui.CARD2, 16, this));
    }
    void topicDialog() {
        EditText e = Ui.input(this, "Ej.: cómo ganar dinero con IA, relaciones, música urbana, salud mental, noticias…"); e.setText(Talk.topic(this, id));
        LinearLayout l = Ui.col(this); l.setPadding(Ui.dp(this, 20), Ui.dp(this, 10), Ui.dp(this, 20), 0); l.addView(e, Ui.full());
        new AlertDialog.Builder(this).setTitle("¿De qué platican en serio?").setView(l)
            .setPositiveButton("Poner tema", (d, w) -> { String t = e.getText().toString().trim(); if (!t.isEmpty()) Talk.setTopic(this, id, t); refreshTalk(); })
            .setNeutralButton(Persona.anyMale(this) ? "🎲 Que ellos elijan" : "🎲 Que ellas elijan", (d, w) -> { Talk.setTopic(this, id, Research.pickTopic(this, Talk.topic(this, id))); refreshTalk(); })
            .setNegativeButton("Cancelar", null).show();
    }
    void togglePop() {
        if (popcorn) { popcorn = false; refreshTalk(); return; }
        popcorn = true; sessionTurns = 0; final int my = ++autoGen; refreshTalk();
        if (Talk.serious(this, id) && Talk.topic(this, id).isEmpty()) Talk.chooseTopic(this, id);
        refreshTalk();
        new Thread(() -> {
            List<String> mem = Store.members(this, id); int fails = 0; int roundTurns = 0; int roundFrom = data().length();
            while (popcorn && my == autoGen && sessionTurns < Talk.SESSION_CAP) {
                while (busy && popcorn) sleep(400);
                if (!popcorn || my != autoGen) break;
                JSONArray a = data(); String lastId = a.length() > 0 ? a.optJSONObject(a.length() - 1).optString("from") : "";
                String him = pendingHim; pendingHim = null;
                String pick;
                if (him != null) { pick = pickSpeaker(mem, "", him); }
                else { pick = pickSpeaker(mem, lastId, null); }
                Personas.P g = Personas.get(this, pick); if (g == null) break;
                typing(g);
                String line = null, coach = "";
                boolean research = Talk.serious(this, id);
                try {
                    for (int attempt = 0; attempt < 3 && line == null; attempt++) {
                        List<Ai.Msg> hist = history(g);
                        String instr = Talk.instruction(this, id, him != null, "me".equals(lastId) ? "" : Engine.name(this, lastId));
                        if (research) instr += Research.researchRules(this, g, roundTurns + 1);
                        if (attempt > 0) instr += " (OJO: tu intento anterior le hablaba a " + new Prefs(this).me() + " o mencionaba que no contesta; NO lo hagas, habla solo con las demás del grupo.)";
                        hist.add(new Ai.Msg("user", instr));
                        String r = Ai.complete(this, Personas.system(this, g, "grupo", id, research), hist, research ? 450 : 320, research);
                        if (research) { Research.Turn t = Research.parse(r); r = t.msg; coach = t.coach; } else r = Ai.clean(r);
                        if (r.isEmpty()) continue;
                        Engine.safe(r);
                        boolean bad = him != null ? Talk.complainsSilence(r) : Talk.addressesHim(this, r);
                        if (!bad) line = r;
                    }
                } catch (Exception e) { fails++; if (fails >= 3) { popcorn = false; runOnUiThread(() -> android.widget.Toast.makeText(this, "Se cortó la plática: " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show()); } }
                if (line != null) {
                    fails = 0; sleep(500 + Math.min(2500, line.length() * 12));
                    if (!popcorn || my != autoGen) break;
                    add(g.id, line, null); sessionTurns++; roundTurns++;
                    if (research && !coach.isEmpty() && !Guard.badOutput(coach) && !Talk.addressesHim(this, coach)) add(g.id, coach.replaceFirst("^IA de [^:]{2,20}:\\s*", ""), "coach");
                    if (him == null && research) Talk.topicTick(this, id);
                    if (research && roundTurns >= 6 && roundTurns % 6 == 0) { Research.extract(this, id, Talk.topic(this, id), roundFrom); roundFrom = data().length(); }
                    Store.save(this);
                }
                runOnUiThread(() -> { render(); refreshTalk(); });
                typing(null);
                long wait = Talk.TURN_GAP_MIN + Engine.R.nextInt((int) Talk.TURN_GAP_VAR); long t0 = System.currentTimeMillis();
                while (popcorn && my == autoGen && System.currentTimeMillis() - t0 < wait) sleep(300);
            }
            if (Talk.serious(this, id) && roundTurns >= 3) Research.extract(this, id, Talk.topic(this, id), roundFrom);
            if (my == autoGen) {
                boolean cap = sessionTurns >= Talk.SESSION_CAP; popcorn = false; typing(null);
                runOnUiThread(() -> { refreshTalk(); if (cap) android.widget.Toast.makeText(this, "Llegaron al tope de " + Talk.SESSION_CAP + " mensajes de esta sesión (cuida tu cuota). Dale ▶️ para seguir", android.widget.Toast.LENGTH_LONG).show(); });
            }
            for (String m : mem) if (Store.memPending(this, m) >= Cfg.MEM_EVERY) { Memory.maybeUpdate(getApplicationContext(), m, false); break; }
        }).start();
    }
    /** Siguiente en hablar: al azar, sin repetir a la última; si nombran a alguien con @Nombre, le toca a ella. */
    String pickSpeaker(List<String> mem, String lastId, String mentionFrom) {
        JSONArray a = data();
        int look = mentionFrom != null ? 1 : 2;
        for (int k = 0; k < look && a.length() - 1 - k >= 0; k++) {
            String t = a.optJSONObject(a.length() - 1 - k).optString("text").toLowerCase();
            for (String m : mem) { Personas.P p = Personas.get(this, m); if (p != null && t.contains("@" + p.nombre.toLowerCase()) && !m.equals(a.optJSONObject(a.length() - 1 - k).optString("from")) && Engine.R.nextInt(3) != 0) return m; }
        }
        List<String> sh = new ArrayList<>(mem); Collections.shuffle(sh); String pick = sh.get(0);
        if (pick.equals(lastId) && sh.size() > 1) pick = sh.get(1);
        return pick;
    }
    /** v2.4: menú +21 (solo con el +21 prendido). */
    void plusMenu() {
        if (!new Prefs(this).adult()) { android.widget.Toast.makeText(this, "Primero prende el +21: escribe «prende el +21» o ve a ⚙️ Ajustes", android.widget.Toast.LENGTH_LONG).show(); return; }
        java.util.List<String> o = new java.util.ArrayList<>();
        o.add("😈 Reto caliente"); o.add("🎭 Roleplay (elegir lugar)");
        if (group) o.add("🤫 Ronda de confesiones"); else o.add("💋 Sus fantasías y gustos");
        new AlertDialog.Builder(this).setTitle("🔥 +21 · " + Adult.levelName(Adult.level(this))).setItems(o.toArray(new String[0]), (d, w) -> {
            int k = w; if (k == 1) { scenarioDialog(); return; }
            String ins;
            if (k == 0) ins = group ? "(+21 · RETO CALIENTE) Propón un reto caliente, atrevido y juguetón, en texto, para otra del grupo o para él, con tu estilo y la intensidad elegida. Corto." : "(+21 · RETO CALIENTE) Mándale un reto caliente, atrevido y juguetón, en texto, con tu estilo y la intensidad elegida. Corto.";
            else if (group) ins = "(+21 · RONDA DE CONFESIONES) Confiesa a las demás, en texto y con tu estilo, un pensamiento sucio o una fantasía tuya entre adultos. Corto, y pregúntale a otra qué confiesa ella.";
            else ins = "(+21) Cuéntale, en texto y con tu estilo, tus fantasías y lo que más te gusta (tus gustos), según la intensidad elegida. Corto y directo.";
            inject(ins);
        }).show();
    }
    void scenarioDialog() {
        String[] sc = {"🏨 Un hotel de lujo", "🏖️ La playa de noche", "🚗 En el carro estacionado", "🌧️ Una cabaña con lluvia", "🎉 Una fiesta donde nadie los ve", "💼 La jefa y su empleado", "🏋️ El gimnasio después de cerrar", "🔥 Dominación y sumisión"};
        new AlertDialog.Builder(this).setTitle("🎭 Escenario de roleplay (texto, entre adultos)").setItems(sc, (d, w) -> inject("(+21 · ROLEPLAY EN TEXTO) Empieza un roleplay de texto entre adultos en este escenario: " + sc[w] + ". Todos adultos de 21+. Narra y actúa con tu estilo y la intensidad elegida. Corto para arrancar.")).show();
    }
    /** Mete una instrucción como si fuera su mensaje y ellas responden en personaje. */
    void inject(String ins) {
        List<Personas.P> who = new ArrayList<>();
        if (group) { List<String> mem = Store.members(this, id); Collections.shuffle(mem); for (int i = 0; i < Math.min(3, mem.size()); i++) who.add(Personas.get(this, mem.get(i))); } else who.add(girl);
        add("me", ins.replaceFirst("^\\(\\+21[^)]*\\)\\s*", "🔥 "), "topic"); render(); reply(who);
    }
    void giftDialog() {
        String[] n = new String[Social.GIFTS.length]; for (int i = 0; i < n.length; i++) n[i] = Social.GIFTS[i].emoji + "  " + Social.GIFTS[i].name + "   (+" + Social.GIFTS[i].pts + " 💗)";
        new AlertDialog.Builder(this).setTitle("Regalo gratis para " + girl.nombre).setItems(n, (d, w) -> sendGift(Social.GIFTS[w])).show();
    }
    void sendGift(Social.Gift gf) {
        if (busy) return;
        add("me", gf.emoji + " Te regalé " + gf.name, "gift");
        try { Store.gifts(this, id).put(new JSONObject().put("emoji", gf.emoji).put("name", gf.name).put("t", System.currentTimeMillis())); } catch (Exception ignored) { }
        Store.addAff(this, id, gf.pts); render(); busy = true; typing(girl);
        new Thread(() -> {
            try {
                List<Ai.Msg> hist = history(girl); Ai.Msg lastM = hist.remove(hist.size() - 1);
                hist.add(new Ai.Msg("user", lastM.text + "\n\n(" + new Prefs(this).me() + " te acaba de regalar " + gf.emoji + " " + gf.name + ". Reacciona en tu personaje. Devuelve SOLO JSON: {\"dm\":\"lo que le contestas por privado\",\"post\":\"publicación corta en tu muro presumiendo/comentando el regalo (sin decir datos privados)\"})"));
                String r = Ai.complete(this, Personas.system(this, girl, "dm", id), hist, 400, true);
                String dm = r, post = "";
                try { JSONObject j = new JSONObject(r.substring(r.indexOf('{'), r.lastIndexOf('}') + 1)); dm = j.optString("dm", r); post = j.optString("post", ""); } catch (Exception ignored) { }
                add(girl.id, Engine.safe(Ai.clean(dm)), null);
                if (!post.trim().isEmpty() && !Guard.badOutput(post)) {
                    JSONObject p = new JSONObject().put("id", Engine.id()).put("who", girl.id).put("text", gf.emoji + " " + Ai.clean(post)).put("t", System.currentTimeMillis()).put("likes", new JSONArray()).put("comments", new JSONArray()).put("crowdLikes", 50 + Engine.R.nextInt(200)).put("gift", gf.emoji);
                    Store.addPost(this, p);
                }
            } catch (Exception e) { add(girl.id, "aww gracias 😳💗 (no pude contestar bien: " + e.getMessage() + ")", null); }
            busy = false; typing(null); runOnUiThread(this::render);
        }).start();
    }
    List<Ai.Msg> history(Personas.P g) { return historyOf(this, id, g); }
    static List<Ai.Msg> historyOf(android.content.Context ctx, String id, Personas.P g) {
        final boolean group = id.equals("grupo") || id.startsWith("g_");
        JSONArray a = Store.chat(ctx, id); List<Ai.Msg> l = new ArrayList<>();
        for (int i = Math.max(0, a.length() - 24); i < a.length(); i++) {
            JSONObject m = a.optJSONObject(i); String f = m.optString("from");
            if ("coach".equals(m.optString("kind"))) l.add(new Ai.Msg("user", "🤖 IA de " + Engine.name(ctx, f) + " (coach): " + m.optString("text")));
            else if (f.equals(g.id)) l.add(new Ai.Msg("assistant", m.optString("text")));
            else l.add(new Ai.Msg("user", group ? ("topic".equals(m.optString("kind")) ? "" : Engine.name(ctx, f) + ": ") + m.optString("text") : m.optString("text")));
        }
        List<Ai.Msg> o = new ArrayList<>();
        for (Ai.Msg m : l) { if (!o.isEmpty() && o.get(o.size() - 1).role.equals(m.role)) { Ai.Msg p = o.remove(o.size() - 1); o.add(new Ai.Msg(m.role, p.text + "\n" + m.text)); } else o.add(m); }
        if (!o.isEmpty() && o.get(0).role.equals("assistant")) o.add(0, new Ai.Msg("user", "(sigue la plática)"));
        if (o.isEmpty() || o.get(o.size() - 1).role.equals("assistant")) o.add(new Ai.Msg("user", "(te toca)"));
        return o;
    }
    @Override protected void onPause() {
        super.onPause(); popcorn = false; Store.setUnread(this, id, 0);
        final android.content.Context app = getApplicationContext(); final List<String> mem = Store.members(this, id);
        new Thread(() -> { int done = 0; for (String m : mem) { if (done >= 2) break; if (Store.memPending(app, m) >= 3) { Memory.maybeUpdate(app, m, true); done++; } } }).start();
    }
    @Override protected void onDestroy() { h.removeCallbacksAndMessages(null); super.onDestroy(); }
    @Override public void finish() { super.finish(); Ui.back(this); }
}
