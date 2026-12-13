package com.chicasred.app;

import android.content.Context;

import java.util.LinkedHashMap;
import java.util.Map;

/** v2.7: personalidad editada y cambio Mujer/Hombre por personaje. Guardado en el cel. Id, foto, especialidad, memoria y edad no cambian. */
final class Persona {
    static final Map<String, String[]> CHIPS = new LinkedHashMap<>();
    static { CHIPS.put("tímida", new String[]{"tímida", "tímido"}); CHIPS.put("desmadrosa", new String[]{"desmadrosa", "desmadroso"}); CHIPS.put("celosa", new String[]{"celosa", "celoso"});
        CHIPS.put("sarcástica", new String[]{"sarcástica", "sarcástico"}); CHIPS.put("cariñosa", new String[]{"cariñosa", "cariñoso"}); CHIPS.put("mandona", new String[]{"mandona", "mandón"});
        CHIPS.put("fresa", new String[]{"fresa", "fresa"}); CHIPS.put("barrio", new String[]{"barrio", "barrio"}); }
    static boolean male(Context c, String id) { return "m".equals(new Prefs(c).str("gen_" + id, "f")); }
    static void setMale(Context c, String id, boolean m) { new Prefs(c).put("gen_" + id, m ? "m" : "f"); }
    static String pers(Context c, String id) { return new Prefs(c).str("pers_" + id, "").trim(); }
    static void setPers(Context c, String id, String t) { new Prefs(c).put("pers_" + id, t == null ? "" : t.trim()); }
    static String chips(Context c, String id) { return new Prefs(c).str("pchips_" + id, ""); }
    static void setChips(Context c, String id, String t) { new Prefs(c).put("pchips_" + id, t == null ? "" : t); }
    static void resetPersonality(Context c, String id) { setPers(c, id, ""); setChips(c, id, ""); }
    static boolean anyMale(Context c) { for (Personas.P p : Personas.all(c)) if (male(c, p.id)) return true; return false; }

    /** Texto prellenado: cómo es ahorita. */
    static String current(Context c, Personas.P p) {
        String s = pers(c, p.id); if (!s.isEmpty()) return s;
        String[] q = Habla.quirk(p.id); boolean m = male(c, p.id);
        String t = p.vibe + ". " + cap(q[0]) + ". Muletillas: " + q[1] + ".";
        return m ? masc(t) : t;
    }
    static String cap(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    /** Adapta un texto femenino a masculino (terminaciones y palabras comunes). No es perfecto. */
    static String masc(String s) {
        if (s == null || s.isEmpty()) return s == null ? "" : s;
        String[][] w = {{"ella", "él"}, {"ellas", "ellos"}, {"chica", "vato"}, {"chicas", "vatos"}, {"morra", "morro"}, {"morras", "morros"}, {"amiga", "carnal"}, {"amigas", "carnales"}, {"mujer", "hombre"}, {"mujeres", "hombres"},
            {"novia", "novio"}, {"hermana", "carnal"}, {"tía", "tío"}, {"señora", "señor"}, {"sumisa", "sumiso"}, {"puta", "puto"}, {"loca", "loco"}, {"tonta", "tonto"}, {"güera", "güero"}, {"reina", "rey"}, {"princesa", "príncipe"},
            {"estoy mojada", "ando bien duro"}, {"mojada", "duro"}, {"mojadísima", "bien duro"}, {"mojadas", "duros"}, {"calientísima", "calientísimo"}, {"ganosa", "ganoso"}, {"encima de ti", "encima de ti"}};
        for (String[] x : w) s = s.replaceAll("(?iu)\\b" + java.util.regex.Pattern.quote(x[0]) + "\\b", java.util.regex.Matcher.quoteReplacement(x[1]));
        // terminaciones -osa/-osa(s) de adjetivos: celosa→celoso, desmadrosa→desmadroso, coqueta→coqueto…
        s = s.replaceAll("(?iu)\\b(\\p{L}+?)osa\\b", "$1oso").replaceAll("(?iu)\\b(\\p{L}+?)osa(s)\\b", "$1oso$2");
        String[][] e = {{"coqueta", "coqueto"}, {"coquetas", "coquetos"}, {"atrevida", "atrevido"}, {"atrevidas", "atrevidos"}, {"divertida", "divertido"}, {"aburrida", "aburrido"}, {"cansada", "cansado"}, {"enojada", "enojado"},
            {"sorprendida", "sorprendido"}, {"pensativa", "pensativo"}, {"tranquila", "tranquilo"}, {"tierna", "tierno"}, {"juguetona", "juguetón"}, {"ruda", "rudo"}, {"lista", "listo"}, {"sola", "solo"}, {"contenta", "contento"},
            {"seria", "serio"}, {"celosas", "celosos"}, {"apasionada", "apasionado"}, {"entregada", "entregado"}, {"obediente", "obediente"}, {"fresa", "fresa"}};
        for (String[] x : e) s = s.replaceAll("(?iu)\\b" + java.util.regex.Pattern.quote(x[0]) + "\\b", java.util.regex.Matcher.quoteReplacement(x[1]));
        return s;
    }

    /** Bloque del prompt: personalidad nueva y/o género masculino. Vacío si nada cambió. */
    static String block(Context c, Personas.P p) {
        boolean m = male(c, p.id); String t = pers(c, p.id), ch = chips(c, p.id); StringBuilder s = new StringBuilder();
        if (!t.isEmpty() || !ch.isEmpty()) {
            s.append("\nPERSONALIDAD ACTUAL (él la cambió; REEMPLAZA la forma de ser, gustos, cómo habla y muletillas descritas arriba): ").append(t.isEmpty() ? current(c, p) : t);
            if (!ch.isEmpty()) s.append(" Rasgos marcados: ").append(ch.replace(",", ", ")).append(".");
            s.append(" Mantén ese carácter todo el tiempo. Nada de manipular ni presionar.");
        }
        if (m) {
            s.append("\nAHORA ERES HOMBRE: eres un vato adulto de 21 años o más (nunca menor). Habla en MASCULINO en todo (estoy cansado, estoy listo, soy celoso) y con jerga de barrio mexicano: carnal, qué rollo, alv, no mames, ando bien pedo, nel, órale, simón, qué pedo, compa. ")
             .append("Nada de frases ni palabras femeninas para ti («estoy cansada», «amiga», «lista»). Tu foto y tu edad no cambian, pero eres hombre. Todo lo sexual sigue siendo solo texto, entre adultos que consienten, y se detiene con «para».");
        }
        StringBuilder men = new StringBuilder(), wom = new StringBuilder();
        for (Personas.P o : Personas.all(c)) if (!o.id.equals(p.id)) (male(c, o.id) ? men : wom).append((male(c, o.id) ? men : wom).length() > 0 ? ", " : "").append(o.nombre);
        if (men.length() > 0) s.append("\nEN ESTE GRUPO HAY VATOS: ").append(men).append(" son hombres adultos. Trátalos en masculino (él, un vato, carnal) y usa su nombre.");
        return s.toString();
    }
}
