package com.chicasred.app;

import android.content.Context;

/** v2.4: fantasías y gustos +21 por chica (texto, adultas 21+). Se generan una vez con IA gratis y se guardan; si no hay IA, lista base. */
final class Plus {
    static String fantasy(Context c, Personas.P g) {
        String k = "fant_" + g.id + "_" + Adult.level(c); String v = new Prefs(c).str(k, "");
        if (!v.isEmpty()) return v;
        try {
            java.util.List<Ai.Msg> m = new java.util.ArrayList<>();
            m.add(new Ai.Msg("user", "Escribe, en primera persona y con tu estilo (" + g.vibe + "), 3 fantasías y 3 gustos tuyos en lo +21, en viñetas cortas, nivel de intensidad «" + Adult.levelName(Adult.level(c)) + "». Todas adultas de 21+, solo texto, nada de personas reales. Solo las viñetas."));
            String r = Ai.complete(c, Personas.system(c, g, "dm"), m, 300, false);
            if (!r.trim().isEmpty() && !Guard.badOutput(r)) { String t = Persona.male(c, g.id) ? Persona.masc(r.trim()) : r.trim(); new Prefs(c).put(k, t); return t; }
        } catch (Exception ignored) { }
        return "• Todavía no me animo a contarte… pregúntame por privado 😏";
    }
}
