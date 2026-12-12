package com.chicasred.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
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

/** Chat privado 1 a 1 o grupo con las 12. Burbujas a lo ancho, texto completo, sin scroll interno. */
public class ChatActivity extends Activity {
    String id; boolean group; Personas.P girl; LinearLayout list; ScrollView sc; TextView typing; boolean busy;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); Ui.dark(this);
        id = getIntent().getStringExtra("id"); group = "grupo".equals(id); if (!group) girl = Personas.get(this, id);
        LinearLayout root = Ui.col(this); root.setBackgroundColor(Ui.BG);
        LinearLayout top = Ui.row(this); top.setBackgroundColor(Ui.CARD); top.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        TextView back = Ui.text(this, "←", 24, Ui.TXT, true); back.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 12), 0); back.setOnClickListener(v -> finish()); top.addView(back);
        if (!group) { View av = Ui.avatar(this, girl, 40, true); av.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class).putExtra("id", id))); top.addView(av); }
        LinearLayout tt = Ui.col(this); tt.setPadding(Ui.dp(this, 10), 0, 0, 0);
        tt.addView(Ui.text(this, group ? "👯 Las 12" : girl.nombre, 17, Ui.TXT, true));
        typing = Ui.text(this, group ? "Todas aquí" : girl.edad + " · " + girl.vibe, 12.5f, Ui.DIM, false); tt.addView(typing);
        top.addView(tt, Ui.weight()); root.addView(top, Ui.full());
        sc = new ScrollView(this); list = Ui.col(this); list.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8)); sc.addView(list);
        root.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout bar = Ui.row(this); bar.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 8));
        EditText et = Ui.input(this, group ? "Escríbele al grupo… (@Nombre pa’ que conteste ella)" : "Escríbele a " + girl.nombre + "…"); et.setMaxLines(5);
        bar.addView(et, Ui.weight());
        TextView send = Ui.text(this, "➤", 26, Ui.PINK, true); send.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 6), 0); bar.addView(send);
        send.setOnClickListener(v -> { String t = et.getText().toString().trim(); if (t.isEmpty() || busy) return; et.setText(""); send(t); });
        root.addView(bar, Ui.full());
        setContentView(root); render();
    }
    JSONArray data() { return group ? Store.group(this) : Store.chat(this, id); }
    void render() {
        list.removeAllViews(); JSONArray a = data();
        if (a.length() == 0) { TextView e = Ui.text(this, group ? "Aquí están las 12. Salúdalas 😏" : "Escríbele a " + girl.nombre + " 💬", 15, Ui.DIM, false); e.setGravity(Gravity.CENTER); e.setPadding(0, Ui.dp(this, 30), 0, 0); list.addView(e, Ui.full()); }
        for (int i = 0; i < a.length(); i++) list.addView(bubble(a.optJSONObject(i)), Ui.m(Ui.full(), this, 0, 3, 0, 3));
        sc.post(() -> sc.fullScroll(View.FOCUS_DOWN));
    }
    View bubble(JSONObject m) {
        String from = m.optString("from"); boolean mine = "me".equals(from); Personas.P g = mine ? null : Personas.get(this, from);
        LinearLayout r = Ui.row(this); r.setGravity(Gravity.TOP);
        LinearLayout b = Ui.col(this); b.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        b.setBackground(Ui.round(mine ? 0xFF3A1550 : Ui.CARD, 16, this));
        if (!mine && group && g != null) b.addView(Ui.text(this, g.nombre, 13, g.colorInt(), true));
        TextView t = Ui.text(this, m.optString("text"), 16, Ui.TXT, false); t.setTextIsSelectable(true); b.addView(t, Ui.full());
        LinearLayout foot = Ui.row(this); foot.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        if (g != null) { TextView sp = Ui.text(this, "🔊", 17, Ui.TXT, false); sp.setPadding(0, Ui.dp(this, 2), Ui.dp(this, 12), 0);
            sp.setOnClickListener(v -> Voz.speak(this, g.voz, m.optString("text"), s -> sp.setText(s == Voz.LOADING ? "⏳" : s == Voz.PLAYING ? "⏹" : "🔊"))); foot.addView(sp); }
        foot.addView(Ui.text(this, Ui.ago(m.optLong("t")), 11, Ui.DIM, false)); b.addView(foot, Ui.full());
        if (!mine && group && g != null) { View av = Ui.avatar(this, g, 32, false); r.addView(av); r.addView(b, Ui.m(Ui.weight(), this, 6, 0, 0, 0)); }
        else r.addView(b, Ui.m(Ui.weight(), this, mine ? 28 : 0, 0, mine ? 0 : 28, 0));
        return r;
    }
    void add(String from, String text) { synchronized (Store.class) { data().put(Store.msg(from, text)); } Store.save(this); }
    void send(String t) {
        add("me", t); render();
        String gd = Guard.guard(t);
        if (gd != null) {
            Prefs p = new Prefs(this); if (p.adult() && Guard.minorSignal(t)) p.put("adult", false);
            add(group ? Personas.all(this).get(0).id : id, gd); render(); return;
        }
        busy = true;
        new Thread(() -> {
            List<Personas.P> who = new ArrayList<>();
            if (group) {
                String low = t.toLowerCase();
                for (Personas.P p : Personas.all(this)) if (low.contains("@" + p.nombre.toLowerCase()) || low.contains(p.nombre.toLowerCase())) who.add(p);
                if (who.isEmpty()) { List<Personas.P> sh = new ArrayList<>(Personas.all(this)); Collections.shuffle(sh); who.addAll(sh.subList(0, 2 + Engine.R.nextInt(2))); }
                if (who.size() > 3) who = who.subList(0, 3);
            } else who.add(girl);
            for (Personas.P g : who) {
                runOnUiThread(() -> typing.setText(g.nombre + " está escribiendo…"));
                try { String r = Engine.safe(Ai.complete(this, Personas.system(this, g, group ? "grupo" : "dm"), history(g), 500, false)); add(g.id, r); }
                catch (Exception e) { add(g.id, "uy, se me fue la señal 😅 (" + e.getMessage() + ". Revisa tus llaves en ⚙)"); break; }
                runOnUiThread(this::render);
            }
            busy = false;
            runOnUiThread(() -> { typing.setText(group ? "Todas aquí" : girl.edad + " · " + girl.vibe); render(); });
        }).start();
    }
    /** Últimos 24 mensajes. En grupo: los de las demás llegan como «Nombre: texto». */
    List<Ai.Msg> history(Personas.P g) {
        JSONArray a = data(); List<Ai.Msg> l = new ArrayList<>(); String me = new Prefs(this).me();
        for (int i = Math.max(0, a.length() - 24); i < a.length(); i++) {
            JSONObject m = a.optJSONObject(i); String f = m.optString("from");
            if (f.equals(g.id)) l.add(new Ai.Msg("assistant", m.optString("text")));
            else l.add(new Ai.Msg("user", group ? Engine.name(this, f).replace(me, me) + ": " + m.optString("text") : m.optString("text")));
        }
        // Groq/Gemini necesitan que empiece con "user" y no dos seguidos raros: juntar
        List<Ai.Msg> o = new ArrayList<>();
        for (Ai.Msg m : l) { if (!o.isEmpty() && o.get(o.size() - 1).role.equals(m.role)) { Ai.Msg p = o.remove(o.size() - 1); o.add(new Ai.Msg(m.role, p.text + "\n" + m.text)); } else o.add(m); }
        if (!o.isEmpty() && o.get(0).role.equals("assistant")) o.add(0, new Ai.Msg("user", "(sigue la plática)"));
        if (o.isEmpty() || o.get(o.size() - 1).role.equals("assistant")) o.add(new Ai.Msg("user", "(te toca)"));
        return o;
    }
}
