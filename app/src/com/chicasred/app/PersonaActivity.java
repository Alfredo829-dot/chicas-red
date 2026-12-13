package com.chicasred.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** v2.7: 🎭 Personalidad — editar forma de ser y cambiar Mujer / Hombre. */
public class PersonaActivity extends Activity {
    Personas.P g; EditText ed; LinearLayout chips; java.util.LinkedHashSet<String> sel = new java.util.LinkedHashSet<>(); boolean male;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); Ui.dark(this); g = Personas.get(this, getIntent().getStringExtra("id")); if (g == null) { finish(); return; }
        male = Persona.male(this, g.id);
        for (String x : Persona.chips(this, g.id).split(",")) if (!x.trim().isEmpty()) sel.add(x.trim());
        ScrollView sc = new ScrollView(this); LinearLayout root = Ui.col(this); root.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 40)); root.setBackgroundColor(Ui.BG); sc.addView(root);
        LinearLayout top = Ui.row(this); TextView back = Ui.text(this, "←", 24, Ui.TXT, true); back.setPadding(0, 0, Ui.dp(this, 14), 0); back.setOnClickListener(v -> finish());
        top.addView(back); top.addView(Ui.face(this, g, 36)); top.addView(Ui.text(this, "  🎭 Personalidad de " + g.nombre, 18, Ui.TXT, true)); root.addView(top);
        root.addView(Ui.text(this, "Cómo es: carácter, gustos, cómo habla y muletillas. Reescribe lo que quieras. Su especialidad, memoria, foto, id y edad (21+) no cambian.", 13.5f, Ui.DIM, false), Ui.m(Ui.full(), this, 0, 8, 0, 8));
        ed = Ui.input(this, "Cómo es…"); ed.setText(Persona.pers(this, g.id).isEmpty() ? Persona.current(this, g) : Persona.pers(this, g.id)); ed.setMinLines(6); ed.setGravity(Gravity.TOP);
        ed.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        root.addView(ed, Ui.full());
        root.addView(Ui.text(this, "Toques rápidos (opcional):", 13.5f, Ui.DIM, true), Ui.m(Ui.full(), this, 0, 10, 0, 4));
        chips = Ui.col(this); root.addView(chips, Ui.full()); drawChips();
        root.addView(Ui.text(this, "Género:", 13.5f, Ui.DIM, true), Ui.m(Ui.full(), this, 0, 10, 0, 4));
        LinearLayout gr = Ui.row(this); root.addView(gr, Ui.full()); genderRow = gr; drawGender();
        root.addView(Ui.text(this, "Con Hombre habla como vato de barrio, en masculino, y los demás lo tratan como vato. La foto se queda igual. La voz intenta ser masculina; si no se puede, se queda la de siempre.", 12.5f, Ui.DIM, false), Ui.m(Ui.full(), this, 0, 4, 0, 8));
        TextView sv = Ui.btn(this, "💾 Guardar", Ui.PINK); sv.setOnClickListener(v -> save()); root.addView(sv, Ui.m(Ui.full(), this, 0, 8, 0, 0));
        TextView or = Ui.btn(this, "↩ Original (personalidad y mujer)", 0xFF2E2350); or.setOnClickListener(v -> { Persona.resetPersonality(this, g.id); Persona.setMale(this, g.id, false); sel.clear(); male = false; ed.setText(Persona.current(this, g)); drawChips(); drawGender(); Toast.makeText(this, "Volvió a lo original ✅", Toast.LENGTH_SHORT).show(); });
        root.addView(or, Ui.m(Ui.full(), this, 0, 8, 0, 0));
        setContentView(sc);
    }
    LinearLayout genderRow;
    void drawChips() {
        chips.removeAllViews(); LinearLayout row = null; int i = 0;
        for (java.util.Map.Entry<String, String[]> e : Persona.CHIPS.entrySet()) {
            if (i % 4 == 0) { row = Ui.row(this); chips.addView(row, Ui.m(Ui.full(), this, 0, 0, 0, 6)); } i++;
            final String key = e.getKey(); boolean on = sel.contains(key);
            TextView t = Ui.text(this, male ? e.getValue()[1] : e.getValue()[0], 13, on ? 0xFFFFFFFF : Ui.DIM, true); t.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
            t.setBackground(Ui.round(on ? Ui.PINK : Ui.CARD2, 14, this)); t.setOnClickListener(v -> { if (!sel.remove(key)) sel.add(key); drawChips(); });
            row.addView(t, Ui.m(Ui.wrap(), this, 0, 0, 6, 0));
        }
    }
    void drawGender() {
        genderRow.removeAllViews();
        for (String[] x : new String[][]{{"f", "👩 Mujer"}, {"m", "🧔 Hombre"}}) {
            final boolean m = x[0].equals("m"); TextView t = Ui.text(this, x[1], 14, Ui.TXT, true); t.setPadding(Ui.dp(this, 14), Ui.dp(this, 7), Ui.dp(this, 14), Ui.dp(this, 7));
            t.setBackground(Ui.round(male == m ? Ui.PINK : Ui.CARD2, 14, this)); t.setOnClickListener(v -> { male = m; drawGender(); drawChips(); });
            genderRow.addView(t, Ui.m(Ui.wrap(), this, 0, 0, 8, 0));
        }
    }
    void save() {
        String t = ed.getText().toString().trim(); String gd = Guard.guard(t); if (gd != null) { Toast.makeText(this, gd, Toast.LENGTH_LONG).show(); return; }
        Persona.setPers(this, g.id, t.equals(Persona.current(this, g)) && Persona.pers(this, g.id).isEmpty() ? "" : t);
        StringBuilder sb = new StringBuilder(); for (String x : sel) { if (sb.length() > 0) sb.append(","); sb.append(x); } Persona.setChips(this, g.id, sb.toString());
        Persona.setMale(this, g.id, male);
        Toast.makeText(this, "Guardado ✅", Toast.LENGTH_SHORT).show(); finish();
    }
    @Override public void finish() { super.finish(); Ui.back(this); }
}
