package com.chicasred.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** v2.4: «Lo que recuerdo de ti» — ver, editar o borrar la memoria de una chica (una línea = un recuerdo). */
public class MemoryActivity extends Activity {
    Personas.P g; EditText ed;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); Ui.dark(this); g = Personas.get(this, getIntent().getStringExtra("id")); if (g == null) { finish(); return; }
        ScrollView sc = new ScrollView(this); LinearLayout root = Ui.col(this); root.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 40)); root.setBackgroundColor(Ui.BG); sc.addView(root);
        LinearLayout top = Ui.row(this); TextView back = Ui.text(this, "←", 24, Ui.TXT, true); back.setPadding(0, 0, Ui.dp(this, 14), 0); back.setOnClickListener(v -> finish());
        top.addView(back); top.addView(Ui.face(this, g, 36)); top.addView(Ui.text(this, "  💭 Lo que " + g.nombre + " recuerda de ti", 18, Ui.TXT, true)); root.addView(top);
        root.addView(Ui.text(this, "Una línea por recuerdo: datos tuyos, momentos juntos, chistes internos, tus gustos y lo que " + (Persona.male(this, g.id) ? "él" : "ella") + " siente por ti. Puedes corregir o borrar lo que quieras; " + (Persona.male(this, g.id) ? "él" : "ella") + " lo usa en privado y en el grupo.", 13.5f, Ui.DIM, false), Ui.m(Ui.full(), this, 0, 8, 0, 8));
        ed = Ui.input(this, "Todavía no recuerda nada: platiquen y " + (Persona.male(this, g.id) ? "él" : "ella") + " irá guardando"); ed.setText(Store.mem(this, g.id)); ed.setMinLines(8); ed.setGravity(Gravity.TOP);
        ed.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        root.addView(ed, Ui.full());
        TextView sv = Ui.btn(this, "💾 Guardar", Ui.PINK); sv.setOnClickListener(v -> { Store.setMem(this, g.id, Memory.cap(ed.getText().toString().trim())); Toast.makeText(this, "Guardado ✅", Toast.LENGTH_SHORT).show(); finish(); });
        root.addView(sv, Ui.m(Ui.full(), this, 0, 8, 0, 0));
        TextView up = Ui.btn(this, "🔄 Que lo actualice ahora", 0xFF2E2350); up.setOnClickListener(v -> { up.setText("⏳ Pensando…"); final android.content.Context app = getApplicationContext();
            new Thread(() -> { Memory.maybeUpdate(app, g.id, true); runOnUiThread(() -> { ed.setText(Store.mem(this, g.id)); up.setText("🔄 Que lo actualice ahora"); }); }).start(); });
        root.addView(up, Ui.m(Ui.full(), this, 0, 8, 0, 0));
        TextView del = Ui.btn(this, "🗑 Borrar todo lo que recuerda", 0xFF2E2350); del.setOnClickListener(v -> new android.app.AlertDialog.Builder(this).setMessage("¿Borrar todo lo que " + g.nombre + " recuerda de ti?").setPositiveButton("Borrar", (d, w) -> { Store.setMem(this, g.id, ""); ed.setText(""); }).setNegativeButton("No", null).show());
        root.addView(del, Ui.m(Ui.full(), this, 0, 8, 0, 0));
        setContentView(sc);
    }
    @Override public void finish() { super.finish(); Ui.back(this); }
}
