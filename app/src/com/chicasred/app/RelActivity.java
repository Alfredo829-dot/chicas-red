package com.chicasred.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Iterator;
import java.util.List;

/** Relaciones: qué es cada chica para ti, y qué son dos chicas entre ellas (hermanas, rivales, ex amigas…). Ellas actúan según esto. */
public class RelActivity extends Activity {
    LinearLayout root; Personas.P selA;
    @Override protected void onCreate(Bundle b) { super.onCreate(b); Ui.dark(this); render(); }
    void render() {
        ScrollView sc = new ScrollView(this); root = Ui.col(this); root.setBackgroundColor(Ui.BG); root.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 40)); sc.addView(root);
        LinearLayout top = Ui.row(this); TextView back = Ui.text(this, "←", 24, Ui.TXT, true); back.setPadding(0, 0, Ui.dp(this, 14), 0); back.setOnClickListener(v -> finish()); top.addView(back);
        top.addView(Ui.text(this, "Relaciones 🔗", 21, Ui.TXT, true)); root.addView(top);
        root.addView(Ui.text(this, "Lo que pongas aquí lo saben ellas y se nota en el muro, los comentarios, los privados y los grupos.", 13, Ui.DIM, false), Ui.m(Ui.full(), this, 0, 6, 0, 10));
        root.addView(Ui.text(this, "Entre ellas", 17, Ui.PINK, true));
        root.addView(Ui.text(this, selA == null ? "Toca una chica y luego otra" : "Ahora toca con quién (" + selA.nombre + " + …)", 13, Ui.CYAN, false));
        HorizontalScrollView hs = new HorizontalScrollView(this); hs.setHorizontalScrollBarEnabled(false); LinearLayout row = Ui.row(this);
        List<Personas.P> all = Personas.all(this);
        for (Personas.P p : all) {
            LinearLayout c = Ui.col(this); c.setGravity(Gravity.CENTER_HORIZONTAL); c.setPadding(Ui.dp(this, 5), Ui.dp(this, 6), Ui.dp(this, 5), Ui.dp(this, 6));
            c.addView(Ui.ring(this, Ui.face(this, p, 56), 64, p == selA)); TextView n = Ui.text(this, p.nombre, 12, Ui.TXT, false); n.setGravity(Gravity.CENTER); c.addView(n);
            c.setOnClickListener(v -> { if (selA == null) { selA = p; render(); } else if (selA == p) { selA = null; render(); } else pickPair(selA, p); });
            row.addView(c);
        }
        hs.addView(row); root.addView(hs);
        Iterator<String> it = Store.obj(this, "relPair").keys(); boolean any = false;
        while (it.hasNext()) {
            String k = it.next(); String[] ab = k.split("\\|"); Personas.P a = Personas.get(this, ab[0]), b2 = Personas.get(this, ab[1]); if (a == null || b2 == null) continue; any = true;
            LinearLayout r = Ui.row(this); r.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
            r.addView(Ui.face(this, a, 34)); r.addView(Ui.face(this, b2, 34), Ui.m(Ui.lp(Ui.dp(this, 34), Ui.dp(this, 34)), this, -8, 0, 0, 0));
            r.addView(Ui.text(this, "  " + a.nombre + " y " + b2.nombre + ": " + Store.obj(this, "relPair").optString(k), 14, Ui.TXT, false), Ui.weight());
            TextView x = Ui.text(this, "✕", 18, Ui.DIM, false); x.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 4), 0); x.setOnClickListener(v -> { Store.setRelPair(this, a.id, b2.id, ""); render(); }); r.addView(x);
            r.setOnClickListener(v -> pickPair(a, b2)); root.addView(r, Ui.full());
        }
        if (!any) root.addView(Ui.text(this, "Todavía no defines ninguna. Ej.: Vale y Renata hermanas, Kira y Aline rivales…", 13, Ui.DIM, false), Ui.m(Ui.full(), this, 0, 4, 0, 4));
        root.addView(Ui.text(this, "Contigo", 17, Ui.PINK, true), Ui.m(Ui.full(), this, 0, 18, 0, 4));
        for (Personas.P p : all) {
            LinearLayout r = Ui.row(this); r.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6)); r.addView(Ui.face(this, p, 40));
            LinearLayout c = Ui.col(this); c.setPadding(Ui.dp(this, 10), 0, 0, 0); c.addView(Ui.text(this, p.nombre, 15, Ui.TXT, true));
            String rel = Store.relMe(this, p.id); c.addView(Ui.text(this, (rel.isEmpty() ? "amiga de la red" : rel) + " · " + Social.level(Store.aff(this, p.id)), 13, rel.isEmpty() ? Ui.DIM : p.colorInt(), false));
            r.addView(c, Ui.weight()); r.addView(Ui.text(this, "Cambiar ›", 13, Ui.CYAN, false));
            r.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("¿Qué es " + p.nombre + " para ti?").setItems(ProfileActivity.withNone(Social.ME), (d, w) -> { Store.setRelMe(this, p.id, w == 0 ? "" : Social.ME[w - 1]); render(); }).show());
            root.addView(r, Ui.full());
        }
        setContentView(sc);
    }
    void pickPair(Personas.P a, Personas.P b) {
        new AlertDialog.Builder(this).setTitle(a.nombre + " y " + b.nombre + " son…").setItems(ProfileActivity.withNone(Social.PAIR), (d, w) -> { Store.setRelPair(this, a.id, b.id, w == 0 ? "" : Social.PAIR[w - 1]); selA = null; render(); })
            .setOnCancelListener(d -> { selA = null; render(); }).show();
    }
    @Override public void finish() { super.finish(); Ui.back(this); }
}
