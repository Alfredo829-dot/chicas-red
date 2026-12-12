package com.chicasred.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

public class MainActivity extends Activity {
    static final Handler MAIN = new Handler(Looper.getMainLooper());
    LinearLayout content; ScrollView scroll; String tab = "inicio"; TextView status; LinearLayout nav;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); Ui.dark(this);
        LinearLayout root = Ui.col(this); root.setBackgroundColor(Ui.BG);
        // barra de arriba
        LinearLayout top = Ui.row(this); top.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 8));
        TextView title = Ui.text(this, "Chicas Red 💜", 22, Ui.PINK, true); top.addView(title, Ui.weight());
        TextView ref = Ui.text(this, "🔄", 24, Ui.TXT, false); ref.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0); ref.setOnClickListener(v -> refresh(true)); ref.setContentDescription("Actualizar");
        TextView set = Ui.text(this, "⚙️", 24, Ui.TXT, false); set.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0); set.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class))); set.setContentDescription("Ajustes");
        top.addView(ref); top.addView(set); root.addView(top, Ui.full());
        status = Ui.text(this, "", 13, Ui.CYAN, false); status.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 4)); status.setVisibility(View.GONE); root.addView(status, Ui.full());
        scroll = new ScrollView(this); content = Ui.col(this); content.setPadding(0, 0, 0, Ui.dp(this, 16)); scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        nav = Ui.row(this); nav.setBackgroundColor(Ui.CARD); nav.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        for (String[] t : new String[][]{{"inicio", "🏠\nInicio"}, {"chats", "💬\nChats"}, {"yo", "👤\nYo"}}) {
            TextView x = Ui.text(this, t[1], 13, Ui.DIM, true); x.setGravity(Gravity.CENTER); x.setTag(t[0]);
            x.setOnClickListener(v -> { tab = (String) v.getTag(); render(); scroll.scrollTo(0, 0); }); nav.addView(x, Ui.weight());
        }
        root.addView(nav, Ui.full());
        setContentView(root);
        if (!new Prefs(this).flag("gate_ok", false)) gate(); else start();
    }
    void gate() {
        new AlertDialog.Builder(this).setTitle("Solo +18 🔞").setCancelable(false)
            .setMessage("Chicas Red es una app privada para adultos. Todas las chicas son mujeres adultas de 21+ y aquí no hay nada con menores.\n\n¿Tienes 18 años o más?")
            .setPositiveButton("Sí, soy mayor de 18", (d, w) -> { new Prefs(this).put("gate_ok", true); start(); })
            .setNegativeButton("No, salir", (d, w) -> finish()).show();
    }
    void start() {
        render();
        if (!new Prefs(this).anyKey()) showStatus("Sin llaves: platican con Pollinations (lento). Pon tus llaves gratis en ⚙ Ajustes 🔑");
        refresh(false);
    }
    @Override protected void onResume() { super.onResume(); if (content != null && new Prefs(this).flag("gate_ok", false)) render(); }

    void showStatus(String s) { status.setText(s); status.setVisibility(s == null || s.isEmpty() ? View.GONE : View.VISIBLE); }
    void refresh(boolean manual) {
        if (Engine.running) { if (manual) Toast.makeText(this, "Ya están en eso ⏳", Toast.LENGTH_SHORT).show(); return; }
        showStatus("Las chicas andan publicando… ✨");
        new Thread(() -> {
            String r = Engine.maybeRun(this, manual);
            MAIN.post(() -> { showStatus(null); if (r != null) Toast.makeText(this, r, Toast.LENGTH_LONG).show(); render(); });
        }).start();
    }

    void render() {
        for (int i = 0; i < nav.getChildCount(); i++) { TextView x = (TextView) nav.getChildAt(i); x.setTextColor(tab.equals(x.getTag()) ? Ui.PINK : Ui.DIM); }
        content.removeAllViews();
        if (tab.equals("chats")) renderChats(); else if (tab.equals("yo")) renderMe(); else renderFeed();
    }

    // ---------------- INICIO ----------------
    void renderFeed() {
        List<Personas.P> all = Personas.all(this);
        HorizontalScrollView hs = new HorizontalScrollView(this); hs.setHorizontalScrollBarEnabled(false);
        LinearLayout st = Ui.row(this); st.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 8));
        JSONArray stories = Store.stories(this);
        for (Personas.P p : all) {
            boolean has = false; for (int i = 0; i < stories.length(); i++) if (p.id.equals(stories.optJSONObject(i).optString("who"))) has = true;
            LinearLayout c = Ui.col(this); c.setGravity(Gravity.CENTER_HORIZONTAL); c.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
            ImageView av = Ui.avatar(this, p, 64, true); if (!has) av.setAlpha(0.75f); c.addView(av);
            TextView n = Ui.text(this, p.nombre, 12, has ? Ui.TXT : Ui.DIM, has); n.setGravity(Gravity.CENTER); c.addView(n);
            final boolean h2 = has;
            c.setOnClickListener(v -> { if (h2) startActivity(new Intent(this, StoryActivity.class).putExtra("who", p.id)); else openProfile(p.id); });
            st.addView(c);
        }
        hs.addView(st); content.addView(hs);
        // publicar
        LinearLayout comp = Ui.col(this); comp.setBackground(Ui.round(Ui.CARD, 18, this)); comp.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        EditText et = Ui.input(this, "¿Qué onda, " + new Prefs(this).me() + "? Publica algo…"); comp.addView(et, Ui.full());
        TextView pub = Ui.btn(this, "Publicar 🚀", Ui.PINK); LinearLayout r = Ui.row(this); r.setGravity(Gravity.END); r.addView(pub); comp.addView(r, Ui.m(Ui.full(), this, 0, 8, 0, 0));
        pub.setOnClickListener(v -> publish(et.getText().toString().trim()));
        content.addView(comp, Ui.m(Ui.full(), this, 10, 0, 10, 8));
        JSONArray posts = Store.posts(this);
        if (posts.length() == 0) { TextView e = Ui.text(this, "Todavía nadie publica. Dale 🔄 arriba o publica tú primero 😏", 15, Ui.DIM, false); e.setPadding(Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 20), 0); content.addView(e); }
        for (int i = 0; i < posts.length(); i++) content.addView(postView(posts.optJSONObject(i)), Ui.m(Ui.full(), this, 10, 4, 10, 8));
    }
    void publish(String t) {
        if (t.isEmpty()) return;
        String g = Guard.guard(t); if (g != null) { Toast.makeText(this, g, Toast.LENGTH_LONG).show(); return; }
        try {
            JSONObject p = new JSONObject().put("id", Engine.id()).put("who", "me").put("text", t).put("t", System.currentTimeMillis()).put("likes", new JSONArray()).put("comments", new JSONArray());
            Store.addPost(this, p); render(); showStatus("Las chicas están viendo tu publicación… 👀");
            new Thread(() -> { Engine.reactToMine(this, p); MAIN.post(() -> { showStatus(null); render(); }); }).start();
        } catch (Exception ignored) { }
    }
    View postView(JSONObject p) {
        String who = p.optString("who"); Personas.P g = Personas.get(this, who); String me = new Prefs(this).me();
        LinearLayout card = Ui.col(this); card.setBackground(Ui.round(Ui.CARD, 18, this)); card.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 10));
        LinearLayout head = Ui.row(this);
        View av = g != null ? Ui.avatar(this, g, 44, true) : Ui.meAvatar(this, me, 44); head.addView(av);
        LinearLayout nm = Ui.col(this); nm.setPadding(Ui.dp(this, 10), 0, 0, 0);
        nm.addView(Ui.text(this, g != null ? g.nombre : me, 16, Ui.TXT, true));
        nm.addView(Ui.text(this, (g != null ? g.edad + " · " + g.vibe + " · " : "") + Ui.ago(p.optLong("t")), 12, Ui.DIM, false));
        head.addView(nm, Ui.weight());
        if (g != null) head.setOnClickListener(v -> openProfile(g.id));
        card.addView(head, Ui.full());
        TextView body = Ui.text(this, p.optString("text"), 16, Ui.TXT, false); body.setTextIsSelectable(true);
        card.addView(body, Ui.m(Ui.full(), this, 0, 10, 0, 6));
        String img = p.optString("img", "");
        if (!img.isEmpty()) {
            ImageView iv = new ImageView(this); iv.setScaleType(ImageView.ScaleType.CENTER_CROP); iv.setBackground(Ui.round(Ui.CARD2, 14, this)); iv.setClipToOutline(true);
            card.addView(iv, Ui.m(Ui.lp(-1, Ui.dp(this, 260)), this, 0, 4, 0, 6)); Img.url(this, img, iv);
        }
        JSONArray likes = p.optJSONArray("likes"); boolean liked = false; for (int i = 0; i < likes.length(); i++) if ("me".equals(likes.optString(i))) liked = true;
        LinearLayout acts = Ui.row(this);
        TextView lk = Ui.text(this, (liked ? "❤️ " : "🤍 ") + likes.length(), 16, Ui.TXT, false); lk.setPadding(0, Ui.dp(this, 6), Ui.dp(this, 18), Ui.dp(this, 6));
        final boolean lkd = liked;
        lk.setOnClickListener(v -> { try { if (lkd) { for (int i = likes.length() - 1; i >= 0; i--) if ("me".equals(likes.optString(i))) likes.remove(i); } else likes.put("me"); Store.save(this); render(); } catch (Exception ignored) { } });
        acts.addView(lk);
        acts.addView(Ui.text(this, "💬 " + p.optJSONArray("comments").length(), 16, Ui.TXT, false));
        if (g != null) { TextView sp = Ui.text(this, "🔊", 18, Ui.TXT, false); sp.setPadding(Ui.dp(this, 18), Ui.dp(this, 6), 0, Ui.dp(this, 6)); sp.setOnClickListener(v -> speak(g, p.optString("text"), sp)); acts.addView(sp); }
        card.addView(acts);
        if (likes.length() > 0) {
            StringBuilder sb = new StringBuilder("Le gusta a ");
            for (int i = 0; i < Math.min(3, likes.length()); i++) { if (i > 0) sb.append(", "); sb.append(Engine.name(this, likes.optString(i))); }
            if (likes.length() > 3) sb.append(" y ").append(likes.length() - 3).append(" más");
            card.addView(Ui.text(this, sb.toString(), 13, Ui.DIM, false));
        }
        JSONArray cm = p.optJSONArray("comments");
        for (int i = 0; i < cm.length(); i++) {
            JSONObject c = cm.optJSONObject(i); String cw = c.optString("who");
            LinearLayout cr = Ui.row(this); cr.setGravity(Gravity.TOP); cr.setPadding(0, Ui.dp(this, 8), 0, 0);
            Personas.P cg = Personas.get(this, cw);
            cr.addView(cg != null ? Ui.avatar(this, cg, 30, false) : Ui.meAvatar(this, me, 30));
            TextView ct = Ui.text(this, "", 14.5f, Ui.TXT, false);
            ct.setText(android.text.Html.fromHtml("<b>" + android.text.TextUtils.htmlEncode(Engine.name(this, cw)) + "</b> " + android.text.TextUtils.htmlEncode(c.optString("text")), 0));
            ct.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6)); ct.setBackground(Ui.round(Ui.CARD2, 14, this));
            cr.addView(ct, Ui.m(Ui.weight(), this, 8, 0, 0, 0));
            if (cg != null) { TextView sp = Ui.text(this, "🔊", 15, Ui.TXT, false); sp.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), 0, 0); sp.setOnClickListener(v -> speak(cg, c.optString("text"), sp)); cr.addView(sp); }
            card.addView(cr, Ui.full());
        }
        LinearLayout addc = Ui.row(this); addc.setPadding(0, Ui.dp(this, 8), 0, 0);
        EditText ce = Ui.input(this, "Comenta…"); ce.setTextSize(14); addc.addView(ce, Ui.weight());
        TextView send = Ui.text(this, "➤", 22, Ui.PINK, true); send.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 6), 0); addc.addView(send);
        send.setOnClickListener(v -> myComment(p, ce.getText().toString().trim()));
        card.addView(addc, Ui.full());
        return card;
    }
    void myComment(JSONObject p, String t) {
        if (t.isEmpty()) return;
        String gd = Guard.guard(t); if (gd != null) { Toast.makeText(this, gd, Toast.LENGTH_LONG).show(); return; }
        try { p.optJSONArray("comments").put(new JSONObject().put("who", "me").put("text", t).put("t", System.currentTimeMillis())); Store.save(this); } catch (Exception ignored) { }
        render();
        String who = p.optString("who");
        if (!"me".equals(who)) {
            Personas.P g = Personas.get(this, who);
            new Thread(() -> { try { Engine.comment(this, p, g); } catch (Exception ignored) { } MAIN.post(this::render); }).start();
        }
    }
    void speak(Personas.P g, String text, TextView b) {
        Voz.speak(this, g.voz, text, s -> b.setText(s == Voz.LOADING ? "⏳" : s == Voz.PLAYING ? "⏹" : "🔊"));
    }
    void openProfile(String id) { startActivity(new Intent(this, ProfileActivity.class).putExtra("id", id)); }

    // ---------------- CHATS ----------------
    void renderChats() {
        content.addView(chatRow(null, "👯 Grupo: Las 12", lastOf(Store.group(this))), Ui.m(Ui.full(), this, 10, 8, 10, 4));
        for (Personas.P p : Personas.all(this)) content.addView(chatRow(p, p.nombre + " · " + p.edad, lastOf(Store.chat(this, p.id))), Ui.m(Ui.full(), this, 10, 4, 10, 4));
    }
    String lastOf(JSONArray a) { if (a.length() == 0) return "Toca para platicar"; JSONObject m = a.optJSONObject(a.length() - 1); return Engine.name(this, m.optString("from")) + ": " + m.optString("text"); }
    View chatRow(Personas.P p, String title, String last) {
        LinearLayout r = Ui.row(this); r.setBackground(Ui.round(Ui.CARD, 16, this)); r.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        if (p != null) r.addView(Ui.avatar(this, p, 52, true));
        else { TextView g = Ui.text(this, "👯", 28, Ui.TXT, false); g.setGravity(Gravity.CENTER); g.setBackground(Ui.round(Ui.CARD2, 26, this)); r.addView(g, Ui.lp(Ui.dp(this, 52), Ui.dp(this, 52))); }
        LinearLayout c = Ui.col(this); c.setPadding(Ui.dp(this, 12), 0, 0, 0);
        c.addView(Ui.text(this, title, 16, Ui.TXT, true));
        TextView l = Ui.text(this, last, 13.5f, Ui.DIM, false); l.setMaxLines(1); l.setEllipsize(android.text.TextUtils.TruncateAt.END); c.addView(l);
        r.addView(c, Ui.weight());
        r.setOnClickListener(v -> startActivity(new Intent(this, ChatActivity.class).putExtra("id", p == null ? "grupo" : p.id)));
        return r;
    }

    // ---------------- YO ----------------
    void renderMe() {
        Prefs pr = new Prefs(this); String me = pr.me();
        LinearLayout h = Ui.col(this); h.setGravity(Gravity.CENTER_HORIZONTAL); h.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 8));
        h.addView(Ui.meAvatar(this, me, 96)); h.addView(Ui.text(this, me, 22, Ui.TXT, true));
        int mine = 0, likes = 0; JSONArray a = Store.posts(this);
        for (int i = 0; i < a.length(); i++) { JSONObject p = a.optJSONObject(i); if ("me".equals(p.optString("who"))) { mine++; likes += p.optJSONArray("likes").length(); } }
        h.addView(Ui.text(this, mine + " publicaciones · 12 te siguen · " + likes + " ❤️", 14, Ui.DIM, false));
        content.addView(h, Ui.full());
        for (int i = 0; i < a.length(); i++) { JSONObject p = a.optJSONObject(i); if ("me".equals(p.optString("who"))) content.addView(postView(p), Ui.m(Ui.full(), this, 10, 4, 10, 8)); }
        if (mine == 0) { TextView e = Ui.text(this, "Aún no publicas nada. Ve a 🏠 Inicio y suéltala 😏", 15, Ui.DIM, false); e.setGravity(Gravity.CENTER); content.addView(e, Ui.full()); }
    }
}
