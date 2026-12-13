package com.chicasred.app;

import android.content.Context;

/** v2.5: nombres personalizados por chica (guardados en el cel). El id, foto, voz, especialidad y memoria no cambian. */
final class Names {
    static final int MAX = 20;
    static String custom(Context c, String id) { return new Prefs(c).str("name_" + id, "").trim(); }
    static boolean renamed(Context c, Personas.P p) { String n = custom(c, p.id); return !n.isEmpty() && !n.equals(p.nombre); }
    /** Limpia: sin saltos de línea, máx. 20 caracteres. Devuelve "" si queda vacío. */
    static String clean(String s) { s = s == null ? "" : s.replaceAll("\\s+", " ").trim(); return s.length() > MAX ? s.substring(0, MAX).trim() : s; }
    static void set(Context c, Personas.P p, String n) { n = clean(n); if (n.isEmpty()) return; new Prefs(c).put("name_" + p.id, n.equals(p.nombre) ? "" : n); apply(c); }
    static void reset(Context c, Personas.P p) { new Prefs(c).put("name_" + p.id, ""); apply(c); }
    /** Aplica los nombres guardados a la lista en memoria (se llama al cargar y al cambiar). */
    static synchronized void apply(Context c) {
        for (Personas.P p : Personas.all(c)) {
            if (p.orig == null) p.orig = p.nombre;
            String n = custom(c, p.id); p.nombre = n.isEmpty() ? p.orig : n;
        }
    }
    /** Cambia en un texto del prompt los nombres originales por los nuevos. */
    static String fix(Context c, String text) {
        if (text == null) return "";
        for (Personas.P p : Personas.all(c)) {
            if (p.orig == null || p.orig.equals(p.nombre)) continue;
            text = text.replaceAll("\\b" + java.util.regex.Pattern.quote(p.orig) + "\\b", java.util.regex.Matcher.quoteReplacement(p.nombre));
            if (p.orig.contains(" ")) { String first = p.orig.split(" ")[0]; text = text.replaceAll("\\b" + java.util.regex.Pattern.quote(first) + "\\b", java.util.regex.Matcher.quoteReplacement(p.nombre)); }
        }
        return text;
    }
    /** Nota para el prompt si alguien tiene nombre nuevo. */
    static String note(Context c) {
        StringBuilder s = new StringBuilder();
        for (Personas.P p : Personas.all(c)) if (p.orig != null && !p.orig.equals(p.nombre)) s.append(p.orig).append(" ahora se llama ").append(p.nombre).append("; ");
        return s.length() == 0 ? "" : "\nNOMBRES NUEVOS (los cambió él): " + s + "Usa siempre el nombre nuevo: si eres una de ellas, preséntate con tu nombre nuevo; si hablas de otra, llámala por su nombre nuevo.";
    }
}
