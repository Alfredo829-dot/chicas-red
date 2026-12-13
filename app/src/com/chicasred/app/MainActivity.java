package com.chicasred.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Pantalla principal estilo Instagram: Inicio, Explorar, ➕, Mensajes, Perfil. */
public class MainActivity extends Activity {
    static final Handler MAIN = new Handler(Looper.getMainLooper());
    static final int PICK_ME = 51;
    LinearLayout content, topBar, nav; ScrollView scroll; String tab = "tips"; TextView status; String query = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); Ui.dark(this); Snap.install(getApplication());
        LinearLayout root = Ui.col(this); root.setBackgroundColor(Ui.BG);
        topBar = Ui.row(this); topBar.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 6)); root.addView(topBar, Ui.full());
        status = Ui.text(this, "", 13, Ui.CYAN, false); status.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 4)); status.setVisibility(View.GONE); root.addView(status, Ui.full());
        scroll = new ScrollView(this); content = Ui.col(this); content.setPadding(0, 0, 0, Ui.dp(this, 16)); scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        View line = new View(this); line.setBackgroundColor(0xFF261C3D); root.addView(line, Ui.lp(-1, Ui.dp(this, 1)));
        nav = Ui.row(this); nav.setBackgroundColor(Ui.BG); nav.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 6)); root.addView(nav, Ui.full());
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
        Research.migrate(this);
        if (getIntent().hasExtra("tab")) tab = getIntent().getStringExtra("tab");
        render();
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED && !new Prefs(this).flag("asked_notif", false)) {
            new Prefs(this).put("asked_notif", true); requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 3);
        }
        try { Notif.channel(this); Notif.schedule(this); } catch (Exception ignored) { }
        if (!new Prefs(this).anyKey()) showStatus("Sin llaves: platican con Pollinations (lento). Pon tus llaves gratis en ⚙ Ajustes 🔑");
        refresh(false);
    }
    @Override protected void onStop() { super.onStop(); TipsActivity.endVisit(this); }
    @Override protected void onResume() { super.onResume(); if (content != null && new Prefs(this).flag("gate_ok", false)) render(); }
    void showStatus(String s) { status.setText(s); status.setVisibility(s == null || s.isEmpty() ? View.GONE : View.VISIBLE); }
    void refresh(boolean manual) {
        if (Engine.running) { if (manual) Toast.makeText(this, "Ya están en eso ⏳", Toast.LENGTH_SHORT).show(); return; }
        showStatus(Persona.anyMale(this) ? "Andan activos por aquí… ✨" : "Las chicas andan activas… ✨");
        new Thread(() -> {
            String r = Engine.maybeRun(this, manual, () -> MAIN.post(this::render));
            MAIN.post(() -> { showStatus(null); if (r != null) Toast.makeText(this, r, Toast.LENGTH_LONG).show(); render(); });
        }).start();
    }
    void tab(String t) { tab = t; render(); scroll.scrollTo(0, 0); }

    TextView icon(String s, String desc, View.OnClickListener l) { TextView t = Ui.text(this, s, 23, Ui.TXT, false); t.setPadding(Ui.dp(this, 9), Ui.dp(this, 2), Ui.dp(this, 9), Ui.dp(this, 2)); t.setContentDescription(desc); t.setOnClickListener(l); return t; }
    void render() {
        int sy = scroll.getScrollY();
        renderNav(); topBar.removeAllViews(); content.removeAllViews();
        switch (tab) {
            case "tips": top("Tips / Hallazgos 💡"); topBar.addView(icon("⚙️", "Ajustes", v -> Ui.go(this, new Intent(this, SettingsActivity.class)))); TipsActivity.render(this, content); break;
            case "explorar": top("Explorar"); renderExplore(); break;
            case "mensajes": top("Mensajes"); topBar.addView(icon("👥+", "Nuevo grupo", v -> newGroup())); renderChats(); break;
            case "perfil": top(new Prefs(this).me()); topBar.addView(icon("🔗", "Relaciones", v -> Ui.go(this, new Intent(this, RelActivity.class)))); topBar.addView(icon("⚙️", "Ajustes", v -> Ui.go(this, new Intent(this, SettingsActivity.class)))); renderMe(); break;
            case "actividad": top("Actividad"); renderActivity(); break;
            default:
                TextView logo = Ui.text(this, "Chicas Red", 25, Ui.PINK, true); logo.setTypeface(android.graphics.Typeface.create("cursive", android.graphics.Typeface.BOLD));
                logo.setShadowLayer(16, 0, 0, Ui.PINK); topBar.addView(logo, Ui.weight());
                topBar.addView(icon("🔗", "Relaciones", v -> Ui.go(this, new Intent(this, RelActivity.class))));
                int au = Store.get(this).optInt("actUnread", 0);
                FrameLayout hf = new FrameLayout(this); hf.addView(icon("🤍", "Actividad", v -> tab("actividad")));
                if (au > 0) { TextView d = Ui.badge(this, au); hf.addView(d, new FrameLayout.LayoutParams(-2, Ui.dp(this, 18), Gravity.END | Gravity.TOP)); }
                topBar.addView(hf);
                topBar.addView(icon("🔄", "Actualizar", v -> refresh(true)));
                renderFeed();
        }
        if (tab.equals("inicio")) scroll.post(() -> scroll.scrollTo(0, sy));
    }
    void top(String t) { topBar.addView(Ui.text(this, t, 22, Ui.TXT, true), Ui.weight()); }
    void renderNav() {
        nav.removeAllViews();
        String[][] items = {{"tips", "💡", "Tips"}, {"inicio", "🏠", "Muro"}, {"explorar", "🔍", "Explorar"}, {"mensajes", "💬", "Mensajes"}, {"perfil", "👤", "Perfil"}};
        for (String[] t : items) {
            FrameLayout f = new FrameLayout(this);
            View ic;
            if (t[0].equals("perfil")) { View m = Ui.me(this, 28); FrameLayout ring = new FrameLayout(this); if (tab.equals("perfil")) { ring.setBackground(Ui.stroke(0, Ui.TXT, 20, this)); ring.setPadding(Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2)); } ring.addView(m); ic = ring; }
            else if (t[0].equals("nuevo")) { TextView x = Ui.text(this, "＋", 22, 0xFFFFFFFF, true); x.setGravity(Gravity.CENTER); GradientDrawableHelper.grad(x, this); ic = x; x.setLayoutParams(Ui.lp(Ui.dp(this, 44), Ui.dp(this, 30))); }
            else { TextView x = Ui.text(this, t[1], 24, Ui.TXT, false); x.setAlpha(tab.equals(t[0]) ? 1f : 0.55f); ic = x; }
            f.addView(ic, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
            if (t[0].equals("mensajes")) { int u = Store.totalUnread(this); if (u > 0) f.addView(Ui.badge(this, u), new FrameLayout.LayoutParams(-2, Ui.dp(this, 18), Gravity.CENTER_HORIZONTAL | Gravity.TOP)); }
            f.setContentDescription(t[2]); f.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 4));
            f.setOnClickListener(v -> { if (t[0].equals("nuevo")) Ui.go(this, new Intent(this, ComposeActivity.class)); else tab(t[0]); });
            nav.addView(f, new LinearLayout.LayoutParams(0, Ui.dp(this, 50), 1f));
        }
    }

    // ---------------- INICIO ----------------
    void renderFeed() {
        List<Personas.P> all = Personas.all(this);
        HorizontalScrollView hs = new HorizontalScrollView(this); hs.setHorizontalScrollBarEnabled(false);
        LinearLayout st = Ui.row(this); st.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 8));
        LinearLayout mine = Ui.col(this); mine.setGravity(Gravity.CENTER_HORIZONTAL); mine.setPadding(Ui.dp(this, 5), 0, Ui.dp(this, 5), 0);
        FrameLayout mf = new FrameLayout(this); mf.addView(Ui.ring(this, Ui.me(this, 60), 70, false));
        TextView plus = Ui.text(this, "+", 15, 0xFFFFFFFF, true); plus.setGravity(Gravity.CENTER); plus.setBackground(Ui.stroke(Ui.PINK, Ui.BG, 12, this)); mf.addView(plus, new FrameLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22), Gravity.END | Gravity.BOTTOM));
        mine.addView(mf); TextView mn = Ui.text(this, "Tu historia", 12, Ui.DIM, false); mn.setGravity(Gravity.CENTER); mine.addView(mn);
        mine.setOnClickListener(v -> Ui.go(this, new Intent(this, ComposeActivity.class).putExtra("story", true))); st.addView(mine);
        JSONArray stories = Store.stories(this);
        List<Personas.P> with = new ArrayList<>(), without = new ArrayList<>();
        for (Personas.P p : all) { boolean has = false; for (int i = 0; i < stories.length(); i++) if (p.id.equals(stories.optJSONObject(i).optString("who"))) has = true; (has ? with : without).add(p); }
        with.addAll(without);
        for (Personas.P p : with) {
            boolean has = !without.contains(p);
            LinearLayout c = Ui.col(this); c.setGravity(Gravity.CENTER_HORIZONTAL); c.setPadding(Ui.dp(this, 5), 0, Ui.dp(this, 5), 0);
            ImageView av = Ui.circle(this); Img.avatar(this, p.id, av, true); c.addView(Ui.ring(this, av, 70, has));
            TextView n = Ui.text(this, p.nombre, 12, has ? Ui.TXT : Ui.DIM, false); n.setGravity(Gravity.CENTER); n.setMaxLines(1); c.addView(n, Ui.lp(Ui.dp(this, 72), -2));
            c.setOnClickListener(v -> { if (has) Ui.go(this, new Intent(this, StoryActivity.class).putExtra("who", p.id)); else Ui.go(this, new Intent(this, ProfileActivity.class).putExtra("id", p.id)); });
            st.addView(c);
        }
        hs.addView(st); content.addView(hs);
        View sep = new View(this); sep.setBackgroundColor(0xFF1C1430); content.addView(sep, Ui.lp(-1, Ui.dp(this, 1)));
        JSONArray posts = Store.posts(this);
        if (posts.length() == 0) { TextView e = Ui.text(this, "Todavía nadie publica. Dale 🔄 arriba o publica tú primero con ➕ 😏", 15, Ui.DIM, false); e.setPadding(Ui.dp(this, 20), Ui.dp(this, 30), Ui.dp(this, 20), 0); e.setGravity(Gravity.CENTER); content.addView(e); }
        for (int i = 0; i < posts.length(); i++) content.addView(Cards.post(this, posts.optJSONObject(i), false, this::render), Ui.full());
    }

    // ---------------- EXPLORAR ----------------
    void renderExplore() {
        EditText q = Ui.input(this, Persona.anyMale(this) ? "🔍 Buscar personaje…" : "🔍 Buscar chica…"); q.setText(query); q.setSingleLine(true);
        content.addView(q, Ui.m(Ui.full(), this, 12, 4, 12, 10));
        LinearLayout res = Ui.col(this); content.addView(res, Ui.full());
        q.addTextChangedListener(new TextWatcher() { public void beforeTextChanged(CharSequence s, int a, int b, int c) { } public void onTextChanged(CharSequence s, int a, int b, int c) { } public void afterTextChanged(Editable s) { query = s.toString(); explore(res); } });
        explore(res);
    }
    void explore(LinearLayout res) {
        res.removeAllViews(); String ql = query.trim().toLowerCase();
        GridLayout g = new GridLayout(this); g.setColumnCount(2); g.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
        int w = (getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 12)) / 2;
        for (Personas.P p : Personas.all(this)) {
            if (!ql.isEmpty() && !(p.nombre.toLowerCase().contains(ql) || p.vibe.toLowerCase().contains(ql))) continue;
            FrameLayout card = new FrameLayout(this); card.setBackground(Ui.round(Ui.CARD, 16, this)); card.setClipToOutline(true);
            ImageView iv = new ImageView(this); iv.setScaleType(ImageView.ScaleType.CENTER_CROP); card.addView(iv, new FrameLayout.LayoutParams(-1, -1)); Img.avatar(this, p.id, iv, false);
            LinearLayout info = Ui.col(this); info.setPadding(Ui.dp(this, 10), Ui.dp(this, 24), Ui.dp(this, 10), Ui.dp(this, 8));
            info.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.BOTTOM_TOP, new int[]{0xEE000000, 0x00000000}));
            info.addView(Ui.text(this, p.nombre + ", " + p.edad, 16, 0xFFFFFFFF, true));
            String rel = Store.relMe(this, p.id); TextView vb = Ui.text(this, rel.isEmpty() ? p.vibe : "💞 " + rel, 12, p.colorInt(), true); vb.setMaxLines(1); vb.setEllipsize(android.text.TextUtils.TruncateAt.END); info.addView(vb);
            card.addView(info, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(); lp.width = w - Ui.dp(this, 8); lp.height = (int) ((w - Ui.dp(this, 8)) * 1.3); lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
            card.setOnClickListener(v -> Ui.go(this, new Intent(this, ProfileActivity.class).putExtra("id", p.id)));
            g.addView(card, lp);
        }
        res.addView(g);
        if (!ql.isEmpty()) return;
        res.addView(Ui.text(this, "  Publicaciones", 17, Ui.TXT, true), Ui.m(Ui.full(), this, 8, 16, 8, 6));
        res.addView(grid(Store.posts(this), null));
    }
    /** Cuadrícula 3×N de publicaciones (filtro por autora o null). */
    View grid(JSONArray a, String who) {
        GridLayout grid = new GridLayout(this); grid.setColumnCount(3);
        int w = getResources().getDisplayMetrics().widthPixels / 3;
        for (int i = 0; i < a.length(); i++) {
            JSONObject p = a.optJSONObject(i); if (who != null && !who.equals(p.optString("who"))) continue;
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(); lp.width = w - Ui.dp(this, 2); lp.height = w - Ui.dp(this, 2); lp.setMargins(Ui.dp(this, 1), Ui.dp(this, 1), Ui.dp(this, 1), Ui.dp(this, 1));
            View v = tile(this, p); v.setOnClickListener(x -> Cards.openPost(this, p)); grid.addView(v, lp);
        }
        return grid;
    }
    static View tile(Activity a, JSONObject p) {
        if (!p.optString("photo").isEmpty()) { ImageView iv = new ImageView(a); iv.setScaleType(ImageView.ScaleType.CENTER_CROP); iv.setBackgroundColor(Ui.CARD2); Img.file(a, p.optString("photo"), iv, 400); return iv; }
        if (!p.optString("img").isEmpty()) { ImageView iv = new ImageView(a); iv.setScaleType(ImageView.ScaleType.CENTER_CROP); iv.setBackgroundColor(Ui.CARD2); Img.url(a, p.optString("img"), iv); return iv; }
        Personas.P g = Personas.get(a, p.optString("who")); int col = g == null ? Ui.CYAN : g.colorInt();
        TextView t = Ui.text(a, p.optString("text"), 11.5f, 0xFFFFFFFF, true); t.setPadding(Ui.dp(a, 8), Ui.dp(a, 8), Ui.dp(a, 8), Ui.dp(a, 8)); t.setGravity(Gravity.CENTER);
        t.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[]{col, 0xFF120B22})); t.setMaxLines(6); t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return t;
    }

    // ---------------- MENSAJES ----------------
    void renderChats() {
        List<String> ids = new ArrayList<>(); ids.add("grupo");
        for (Iterator<String> it = Store.obj(this, "groups").keys(); it.hasNext(); ) ids.add(it.next());
        for (Personas.P p : Personas.all(this)) ids.add(p.id);
        ids.sort((x, y) -> Long.compare(Store.lastAt(this, y), Store.lastAt(this, x)));
        // fila de "activas" arriba
        HorizontalScrollView hs = new HorizontalScrollView(this); hs.setHorizontalScrollBarEnabled(false); LinearLayout on = Ui.row(this); on.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), Ui.dp(this, 8));
        for (Personas.P p : Personas.all(this)) {
            LinearLayout c = Ui.col(this); c.setGravity(Gravity.CENTER_HORIZONTAL); c.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
            FrameLayout f = new FrameLayout(this); f.addView(Ui.face(this, p, 58)); View dot = new View(this); dot.setBackground(Ui.stroke(0xFF22C55E, Ui.BG, 8, this)); f.addView(dot, new FrameLayout.LayoutParams(Ui.dp(this, 16), Ui.dp(this, 16), Gravity.END | Gravity.BOTTOM));
            c.addView(f); TextView n = Ui.text(this, p.nombre, 12, Ui.DIM, false); n.setGravity(Gravity.CENTER); c.addView(n);
            c.setOnClickListener(v -> Ui.go(this, new Intent(this, ChatActivity.class).putExtra("id", p.id))); on.addView(c);
        }
        hs.addView(on); content.addView(hs);
        for (String id : ids) content.addView(chatRow(id), Ui.full());
    }
    View chatRow(String id) {
        boolean grp = id.equals("grupo") || id.startsWith("g_"); Personas.P p = grp ? null : Personas.get(this, id);
        LinearLayout r = Ui.row(this); r.setPadding(Ui.dp(this, 14), Ui.dp(this, 9), Ui.dp(this, 14), Ui.dp(this, 9));
        if (!grp) r.addView(Ui.face(this, p, 54));
        else {
            FrameLayout f = new FrameLayout(this); List<String> m = Store.members(this, id);
            for (int i = 0; i < Math.min(2, m.size()); i++) { View a = Ui.face(this, Personas.get(this, m.get(i)), 38); FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Ui.dp(this, 38), Ui.dp(this, 38), i == 0 ? Gravity.TOP | Gravity.START : Gravity.BOTTOM | Gravity.END); f.addView(a, lp); }
            r.addView(f, Ui.lp(Ui.dp(this, 54), Ui.dp(this, 54)));
        }
        LinearLayout c = Ui.col(this); c.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 8), 0);
        int u = Store.unread(this, id);
        c.addView(Ui.text(this, grp ? Store.groupName(this, id) : p.nombre, 15.5f, Ui.TXT, true));
        JSONArray a = Store.chat(this, id); String last = a.length() == 0 ? (grp ? Store.members(this, id).size() + " integrantes" : p.vibe) : (("me".equals(a.optJSONObject(a.length() - 1).optString("from")) ? "Tú: " : "") + a.optJSONObject(a.length() - 1).optString("text"));
        TextView l = Ui.text(this, last + (a.length() > 0 ? " · " + Ui.ago(Store.lastAt(this, id)) : ""), 13.5f, u > 0 ? Ui.TXT : Ui.DIM, u > 0); l.setMaxLines(1); l.setEllipsize(android.text.TextUtils.TruncateAt.END); c.addView(l);
        r.addView(c, Ui.weight());
        if (u > 0) { View d = new View(this); d.setBackground(Ui.round(Ui.PINK, 6, this)); r.addView(d, Ui.lp(Ui.dp(this, 10), Ui.dp(this, 10))); }
        r.setOnClickListener(v -> Ui.go(this, new Intent(this, ChatActivity.class).putExtra("id", id)));
        if (id.startsWith("g_")) r.setOnLongClickListener(v -> { new AlertDialog.Builder(this).setMessage("¿Borrar el grupo «" + Store.groupName(this, id) + "»?").setPositiveButton("Borrar", (d, w) -> { Store.obj(this, "groups").remove(id); Store.save(this); render(); }).setNegativeButton("No", null).show(); return true; });
        return r;
    }
    void newGroup() {
        List<Personas.P> all = Personas.all(this); String[] n = new String[all.size()]; boolean[] ch = new boolean[n.length];
        for (int i = 0; i < n.length; i++) n[i] = all.get(i).nombre;
        new AlertDialog.Builder(this).setTitle("Elige 2 o 3 (o todas: usa «Las 12»)").setMultiChoiceItems(n, ch, (d, w, on) -> ch[w] = on)
            .setPositiveButton("Crear", (d, w) -> {
                List<String> m = new ArrayList<>(); StringBuilder nm = new StringBuilder();
                for (int i = 0; i < n.length; i++) if (ch[i]) { m.add(all.get(i).id); nm.append(nm.length() > 0 ? ", " : "").append(n[i]); }
                if (m.size() < 2) { Toast.makeText(this, "Elige mínimo 2", Toast.LENGTH_SHORT).show(); return; }
                if (m.size() > 3) { Toast.makeText(this, "Máximo 3 (para todas usa «Las 12»)", Toast.LENGTH_LONG).show(); return; }
                String id = Store.newGroup(this, nm.toString(), m); Ui.go(this, new Intent(this, ChatActivity.class).putExtra("id", id));
            }).setNeutralButton("Las 12", (d, w) -> Ui.go(this, new Intent(this, ChatActivity.class).putExtra("id", "grupo"))).setNegativeButton("Cancelar", null).show();
    }

    // ---------------- ACTIVIDAD ----------------
    void renderActivity() {
        try { Store.get(this).put("actUnread", 0); Store.save(this); } catch (Exception ignored) { }
        JSONArray a = Store.get(this).optJSONArray("activity");
        if (a.length() == 0) { TextView e = Ui.text(this, "Aquí verás likes, comentarios, seguidores y tus stats 📊", 15, Ui.DIM, false); e.setPadding(Ui.dp(this, 20), Ui.dp(this, 30), Ui.dp(this, 20), 0); content.addView(e); }
        for (int i = 0; i < a.length(); i++) {
            JSONObject x = a.optJSONObject(i); LinearLayout r = Ui.row(this); r.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
            r.addView(Ui.who(this, x.optString("who"), 44));
            TextView t = Ui.text(this, ("me".equals(x.optString("who")) ? "" : Engine.name(this, x.optString("who")) + " ") + x.optString("text") + "  · " + Ui.ago(x.optLong("t")), 14, Ui.TXT, false); t.setPadding(Ui.dp(this, 12), 0, 0, 0);
            r.addView(t, Ui.weight());
            String pid = x.optString("post", ""); if (!pid.isEmpty()) r.setOnClickListener(v -> Ui.go(this, new Intent(this, PostActivity.class).putExtra("id", pid)));
            else if (!"me".equals(x.optString("who"))) r.setOnClickListener(v -> Ui.go(this, new Intent(this, ProfileActivity.class).putExtra("id", x.optString("who"))));
            content.addView(r, Ui.full());
        }
    }

    // ---------------- PERFIL (Alfredo) ----------------
    void renderMe() {
        Prefs pr = new Prefs(this); String me = pr.me();
        LinearLayout h = Ui.row(this); h.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
        View av = Ui.me(this, 86); h.addView(Ui.ring(this, av, 96, Store.stories(this).length() > 0 && "me".equals(Store.stories(this).optJSONObject(0).optString("who"))));
        int mine = 0; JSONArray a = Store.posts(this); for (int i = 0; i < a.length(); i++) if ("me".equals(a.optJSONObject(i).optString("who"))) mine++;
        h.addView(stat(String.valueOf(mine), "publicaciones"), Ui.weight()); h.addView(stat(Ui.k(Store.followers(this)), "seguidores"), Ui.weight()); h.addView(stat("12", "seguidos"), Ui.weight());
        content.addView(h, Ui.full());
        LinearLayout b = Ui.col(this); b.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 8));
        b.addView(Ui.text(this, me, 15, Ui.TXT, true));
        String bio = pr.str("me_bio", ""); b.addView(Ui.text(this, bio.isEmpty() ? "Toca «Editar perfil» y pon tu bio. Lo que pongas es lo que todas creen de ti 😏" : bio, 14, bio.isEmpty() ? Ui.DIM : Ui.TXT, false));
        int f = Store.get(this).optJSONArray("follows").length(); b.addView(Ui.text(this, "Te siguen " + f + " de las 12" + (Store.get(this).optInt("crowd") > 0 ? " y " + Ui.k(Store.get(this).optInt("crowd")) + " personas más" : ""), 12.5f, Ui.DIM, false));
        content.addView(b, Ui.full());
        LinearLayout btns = Ui.row(this); btns.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), Ui.dp(this, 10));
        TextView ed = Ui.btn(this, "Editar perfil", 0xFF2E2350); ed.setOnClickListener(v -> editMe()); btns.addView(ed, Ui.m(Ui.weight(), this, 0, 0, 6, 0));
        TextView rel = Ui.btn(this, "🔗 Relaciones", 0xFF2E2350); rel.setOnClickListener(v -> Ui.go(this, new Intent(this, RelActivity.class))); btns.addView(rel, Ui.weight());
        content.addView(btns, Ui.full());
        if (mine == 0) { TextView e = Ui.text(this, "📷\nComparte tu primera foto con ➕", 16, Ui.DIM, false); e.setGravity(Gravity.CENTER); e.setPadding(0, Ui.dp(this, 30), 0, 0); content.addView(e, Ui.full()); }
        else content.addView(grid(a, "me"));
    }
    View stat(String n, String l) { LinearLayout c = Ui.col(this); c.setGravity(Gravity.CENTER); c.addView(Ui.text(this, n, 18, Ui.TXT, true)); c.addView(Ui.text(this, l, 12.5f, Ui.DIM, false)); return c; }
    void editMe() {
        Prefs pr = new Prefs(this); LinearLayout l = Ui.col(this); l.setPadding(Ui.dp(this, 20), Ui.dp(this, 10), Ui.dp(this, 20), 0);
        EditText n = Ui.input(this, "Tu nombre"); n.setText(pr.me()); l.addView(n, Ui.full());
        EditText b = Ui.input(this, "Tu bio (lo que todas creen de ti)"); b.setText(pr.str("me_bio", "")); b.setMaxLines(4); l.addView(b, Ui.m(Ui.full(), this, 0, 8, 0, 0));
        new AlertDialog.Builder(this).setTitle("Editar perfil").setView(l)
            .setPositiveButton("Guardar", (d, w) -> { pr.put("me_name", n.getText().toString().trim()); pr.put("me_bio", b.getText().toString().trim()); render(); })
            .setNeutralButton("📷 Cambiar foto", (d, w) -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), PICK_ME))
            .setNegativeButton("Cancelar", null).show();
    }
    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req != PICK_ME || res != RESULT_OK || data == null) return;
        try { Img.saveFrom(this, data.getData(), Img.meFile(this)); Toast.makeText(this, "Foto de perfil lista ✅", Toast.LENGTH_SHORT).show(); render(); }
        catch (Exception e) { Toast.makeText(this, "No pude usar esa foto", Toast.LENGTH_SHORT).show(); }
    }
}

final class GradientDrawableHelper {
    static void grad(View v, android.content.Context c) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT, new int[]{Ui.PINK, Ui.PURPLE, Ui.CYAN});
        g.setCornerRadius(Ui.dp(c, 10)); v.setBackground(g);
    }
}
