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
    String id; boolean group; Personas.P girl; LinearLayout list; ScrollView sc; TextView sub, pop; View dots; boolean busy; volatile boolean popcorn; Handler h = new Handler(); int dotN;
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
        if (group) { pop = Ui.text(this, "🍿", 24, Ui.TXT, false); pop.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0); pop.setContentDescription("Modo palomitas"); pop.setAlpha(0.6f); pop.setOnClickListener(v -> togglePop()); top.addView(pop); }
        else { TextView gift = Ui.text(this, "🎁", 24, Ui.TXT, false); gift.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0); gift.setContentDescription("Regalo"); gift.setOnClickListener(v -> giftDialog()); top.addView(gift); }
        root.addView(top, Ui.full());
        sc = new ScrollView(this); list = Ui.col(this); list.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8)); sc.addView(list);
        root.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout bar = Ui.row(this); bar.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 8));
        EditText et = Ui.input(this, group ? "Mensaje al grupo… (@Nombre pa’ que conteste ella)" : "Mensaje para " + girl.nombre + "…"); et.setMaxLines(5);
        bar.addView(et, Ui.weight());
        TextView send = Ui.text(this, "➤", 26, Ui.PINK, true); send.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 6), 0); send.setContentDescription("Enviar"); bar.addView(send);
        send.setOnClickListener(v -> { String t = et.getText().toString().trim(); if (t.isEmpty() || busy) return; et.setText(""); send(t); });
        root.addView(bar, Ui.full());
        setContentView(root); render();
        String pre = getIntent().getStringExtra("send"); if (pre != null && b == null) send(pre);
    }
    String idle() { if (!group) return girl.edad + " · " + Social.level(Store.aff(this, id)) + (Store.relMe(this, id).isEmpty() ? "" : " · " + Store.relMe(this, id)); StringBuilder s = new StringBuilder(); for (String m : Store.members(this, id)) s.append(s.length() > 0 ? ", " : "").append(Engine.name(this, m)); return s.toString(); }
    JSONArray data() { return Store.chat(this, id); }
    void render() {
        list.removeAllViews(); JSONArray a = data();
        if (a.length() == 0) { TextView e = Ui.text(this, group ? "Salúdalas 😏  o prende 🍿 y mira cómo platican entre ellas" : "Escríbele a " + girl.nombre + " 💬  o mándale un 🎁", 15, Ui.DIM, false); e.setGravity(Gravity.CENTER); e.setPadding(0, Ui.dp(this, 30), 0, 0); list.addView(e, Ui.full()); }
        for (int i = 0; i < a.length(); i++) list.addView(bubble(a.optJSONObject(i)), Ui.m(Ui.full(), this, 0, 3, 0, 3));
        dots = typingRow(); dots.setVisibility(View.GONE); list.addView(dots);
        sc.post(() -> sc.fullScroll(View.FOCUS_DOWN));
    }
    View typingRow() { TextView t = Ui.text(this, "•••", 20, Ui.DIM, true); t.setPadding(Ui.dp(this, 14), Ui.dp(this, 2), Ui.dp(this, 14), Ui.dp(this, 2)); t.setBackground(Ui.round(Ui.CARD, 16, this)); LinearLayout r = Ui.row(this); r.addView(t); return r; }
    final Runnable dotAnim = new Runnable() { @Override public void run() { if (dots == null) return; TextView t = (TextView) ((LinearLayout) dots).getChildAt(0); dotN = (dotN + 1) % 3; t.setText(dotN == 0 ? "•  " : dotN == 1 ? "•• " : "•••"); h.postDelayed(this, 350); } };
    void typing(Personas.P g) { runOnUiThread(() -> { if (g == null) { dots.setVisibility(View.GONE); sub.setText(idle()); h.removeCallbacks(dotAnim); return; } sub.setText(g.nombre + " está escribiendo…"); dots.setVisibility(View.VISIBLE); h.removeCallbacks(dotAnim); h.post(dotAnim); sc.post(() -> sc.fullScroll(View.FOCUS_DOWN)); }); }
    View bubble(JSONObject m) {
        String from = m.optString("from"); boolean mine = "me".equals(from); Personas.P g = mine ? null : Personas.get(this, from);
        LinearLayout r = Ui.row(this); r.setGravity(Gravity.TOP);
        LinearLayout b = Ui.col(this); b.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        boolean gift = "gift".equals(m.optString("kind"));
        b.setBackground(gift ? Ui.stroke(0xFF2A1240, Ui.PINK, 16, this) : Ui.round(mine ? 0xFF3A1550 : Ui.CARD, 16, this));
        if (!mine && group && g != null) b.addView(Ui.text(this, g.nombre, 13, g.colorInt(), true));
        TextView t = Ui.text(this, m.optString("text"), gift ? 18 : 16, Ui.TXT, false); t.setTextIsSelectable(true); b.addView(t, Ui.full());
        LinearLayout foot = Ui.row(this); foot.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        if (g != null) { TextView sp = Ui.text(this, "🔊", 17, Ui.TXT, false); sp.setPadding(0, Ui.dp(this, 2), Ui.dp(this, 12), 0); sp.setContentDescription("Oír");
            sp.setOnClickListener(v -> Voz.speak(this, g.voz, m.optString("text"), s -> sp.setText(s == Voz.LOADING ? "⏳" : s == Voz.PLAYING ? "⏹" : "🔊"))); foot.addView(sp); }
        foot.addView(Ui.text(this, Ui.ago(m.optLong("t")) + (mine ? "  ✓✓" : ""), 11, Ui.DIM, false)); b.addView(foot, Ui.full());
        if (!mine && group && g != null) { View av = Ui.face(this, g, 32); r.addView(av); r.addView(b, Ui.m(Ui.weight(), this, 6, 0, 0, 0)); }
        else r.addView(b, Ui.m(Ui.weight(), this, mine ? 28 : 0, 0, mine ? 0 : 28, 0));
        return r;
    }
    void add(String from, String text, String kind) { Store.addMsg(this, id, from, text, kind); }
    void send(String t) {
        add("me", t, null); render();
        String gd = Guard.guard(t);
        if (gd != null) { Prefs p = new Prefs(this); if (p.adult() && Guard.minorSignal(t)) p.put("adult", false); add(group ? Store.members(this, id).get(0) : id, gd, null); render(); return; }
        List<Personas.P> who = new ArrayList<>();
        if (group) {
            String low = t.toLowerCase(); List<String> mem = Store.members(this, id);
            for (String m : mem) { Personas.P p = Personas.get(this, m); if (low.contains(p.nombre.toLowerCase())) who.add(p); }
            if (who.isEmpty()) { List<String> sh = new ArrayList<>(mem); Collections.shuffle(sh); int n = Math.min(sh.size(), mem.size() <= 3 ? mem.size() : 2 + Engine.R.nextInt(2)); for (int i = 0; i < n; i++) who.add(Personas.get(this, sh.get(i))); }
            if (who.size() > 3) who = who.subList(0, 3);
        } else who.add(girl);
        reply(who);
    }
    void reply(List<Personas.P> who) {
        busy = true; final List<Personas.P> w = who;
        new Thread(() -> {
            for (int i = 0; i < w.size(); i++) {
                Personas.P g = w.get(i);
                if (i > 0) sleep(700 + Engine.R.nextInt(1300));
                typing(g);
                try { String r = Engine.safe(Ai.complete(this, Personas.system(this, g, group ? "grupo" : "dm", id), history(g), 500, false)); sleep(500 + Math.min(2500, r.length() * 18)); add(g.id, r, null); }
                catch (Exception e) { add(g.id, "uy, se me fue la señal 😅 (" + e.getMessage() + ". Revisa tus llaves en ⚙)", null); typing(null); runOnUiThread(this::render); break; }
                runOnUiThread(this::render);
            }
            busy = false; typing(null);
            for (Personas.P g : w) Memory.maybeUpdate(getApplicationContext(), g.id, false);
        }).start();
    }
    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException ignored) { } }
    void togglePop() {
        if (popcorn) { popcorn = false; pop.setAlpha(0.6f); return; }
        popcorn = true; pop.setAlpha(1f); android.widget.Toast.makeText(this, "🍿 Platican entre ellas (" + Cfg.POPCORN_TURNS + " mensajes). Escribe cuando quieras", android.widget.Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            List<String> mem = Store.members(this, id); String last = "";
            for (int i = 0; i < Cfg.POPCORN_TURNS && popcorn; i++) {
                while (busy && popcorn) sleep(500);
                if (!popcorn) break;
                JSONArray a = data(); if (a.length() > 0) last = a.optJSONObject(a.length() - 1).optString("from");
                List<String> sh = new ArrayList<>(mem); Collections.shuffle(sh); String pick = sh.get(0); if (pick.equals(last) && sh.size() > 1) pick = sh.get(1);
                Personas.P g = Personas.get(this, pick); typing(g);
                try {
                    List<Ai.Msg> hist = history(g); Ai.Msg lastM = hist.remove(hist.size() - 1);
                    hist.add(new Ai.Msg("user", lastM.text + "\n\n(Modo palomitas: " + new Prefs(this).me() + " solo está leyendo. Platica con las otras del grupo: contéstale a alguna, saca chisme, tírale carrilla o cambia de tema, según sus relaciones. Solo tu mensaje.)"));
                    String r = Engine.safe(Ai.complete(this, Personas.system(this, g, "grupo", id), hist, 300, false));
                    sleep(900 + Math.min(2500, r.length() * 15)); if (!popcorn && busy) break; add(g.id, r, null);
                } catch (Exception e) { break; }
                runOnUiThread(this::render); sleep(800 + Engine.R.nextInt(1200));
            }
            popcorn = false; typing(null); runOnUiThread(() -> { pop.setAlpha(0.6f); render(); });
            for (String m : mem) if (Store.memPending(this, m) >= Cfg.MEM_EVERY) { Memory.maybeUpdate(getApplicationContext(), m, false); break; }
        }).start();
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
    List<Ai.Msg> history(Personas.P g) {
        JSONArray a = data(); List<Ai.Msg> l = new ArrayList<>();
        for (int i = Math.max(0, a.length() - 24); i < a.length(); i++) {
            JSONObject m = a.optJSONObject(i); String f = m.optString("from");
            if (f.equals(g.id)) l.add(new Ai.Msg("assistant", m.optString("text")));
            else l.add(new Ai.Msg("user", group ? Engine.name(this, f) + ": " + m.optString("text") : m.optString("text")));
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
