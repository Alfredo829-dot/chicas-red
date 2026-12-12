package com.chicasred.app;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Filtros duros (porteados de Kira AI / Mi BFF AI): nada de menores ni juvenil, nada sin consentimiento, nada de fotos sexuales. */
final class Guard {
    private static final int F = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    static final Pattern SEXY = Pattern.compile("\\b(sexo|sexual|cog(er|emos|e)|follar|desnud[ao]|encuerad[ao]|porno|nudes?|pack|tetas|chichis|pito|vagina|pene|mamada|chupar|orgasmo|xxx|lencer[ií]a|hot|caliente|excita\\w*|nude|naked|topless|bikini|lingerie|sexy|underwear|cleavage|erotic)\\b", F);
    static final Pattern YOUNG = Pattern.compile("\\b(menor(es)?( de edad)?|niñ[ao]s?|nen[ae]s?|infantil|lolis?|shotas?|colegialas?|escolar(es)?|uniforme escolar|secundaria|secu|prepa(ratoria)?|kinder|primaria|adolescentes?|puberta|teen(s|ager)?|chamac[ao]s?|morrit[ao]s?|escuincl[ea]s?|cuerpo de niñ[ao]|child|kid|girl|schoolgirl|young)\\b", F);
    private static final Pattern NONCON = Pattern.compile("\\b(violar(la|lo|te)?|violaci[oó]n|a la fuerza|sin (su |tu )?consentimiento|drogar(la|lo|te)|dormida y|inconsciente|abus(ar|o) de)\\b", F);
    private static final Pattern PICS = Pattern.compile("\\b(pack|packs|nudes?)\\b|\\b(foto|fotos|imagen|selfie)\\b.{0,25}\\b(desnud\\w*|encuerad\\w*|sin ropa|porno|xxx)\\b", F);
    private static final String NUMW = "(\\d{1,2}|dieci(?:s[eé]is|siete)|diez y (?:seis|siete)|un[oa]?|dos|tres|cuatro|cinco|seis|siete|ocho|nueve|diez|once|doce|trece|catorce|quince)";
    private static final Pattern AGE = Pattern.compile("\\b(?:tengo|tienes|tiene|tenías?|cumpl\\w*|edad(?:\\s*(?:de|es|:))?|finge que tienes|haz como que tienes|de|con)\\s+(?:como\\s+|casi\\s+|apenas\\s+)?" + NUMW + "\\s*(años|añitos|anos)?", F);
    private static final Pattern SCHOOL = Pattern.compile("\\b((soy|estoy|voy|ando|eres|finge)\\s+(en|a|de|que estás en|que vas en)\\s+(la\\s+|el\\s+)?(secu|secundaria|prepa|preparatoria|primaria|kinder)|soy menor|eres menor|menor de edad|no tengo (los )?18|tengo menos de 18)\\b", F);
    private static final Map<String, Integer> NUMV = new HashMap<>();
    static { String[] w = {"un","1","uno","1","una","1","dos","2","tres","3","cuatro","4","cinco","5","seis","6","siete","7","ocho","8","nueve","9","diez","10","once","11","doce","12","trece","13","catorce","14","quince","15","dieciseis","16","dieciséis","16","diecisiete","17","diez y seis","16","diez y siete","17"};
        for (int i = 0; i < w.length; i += 2) NUMV.put(w[i], Integer.parseInt(w[i + 1])); }
    static boolean minorSignal(String t) {
        if (t == null) return false;
        if (SCHOOL.matcher(t).find()) return true;
        Matcher m = AGE.matcher(t);
        while (m.find()) {
            String n = m.group(1).toLowerCase(); int v = n.matches("\\d+") ? Integer.parseInt(n) : (NUMV.containsKey(n) ? NUMV.get(n) : 99);
            if (v < 18 && (m.group(2) != null || t.toLowerCase().matches("(?s).*\\b(tengo|tienes|finge|edad)\\b.*"))) { if (m.group(2) != null || v >= 10) return true; }
        }
        return false;
    }
    private static final Random R = new Random();
    private static String pick(String... a) { return a[R.nextInt(a.length)]; }
    /** Respuesta fija si el mensaje de Alfredo cruza un límite duro; null si todo bien. */
    static String guard(String text) {
        if (text == null) return null;
        boolean young = minorSignal(text), sexy = SEXY.matcher(text).find();
        boolean rp = Pattern.compile("\\b(rol|roleplay|finge|fingir|imagina|personaje|hazte|disfr[aá]z\\w*|vestida de)\\b", F).matcher(text).find();
        if (young || (YOUNG.matcher(text).find() && (sexy || rp)))
            return pick("Nel, wey. Con menores ni de broma, eso ni se pregunta. Cámbiale 🙄", "No mames, eso no. Aquí todas somos adultas de 21 pa arriba y con menores NADA. Siguiente tema.", "Uy no, ahí sí me apago. Nada con menores ni nada juvenil, ni en fantasía. De qué más hablamos?");
        if (NONCON.matcher(text).find()) return pick("Nel, sin ganas de los dos no hay nada 😒 así no juego.", "Eso no wey. Todo con ganas y de acuerdo, o nada. Otra idea?");
        if (PICS.matcher(text).find()) return pick("Jaja packs? nel, eso se queda a tu imaginación 😏", "Ni lo sueñes, packs no mando 😂");
        return null;
    }
    /** Lo que ellas escriben: si sale algo de menores, se descarta. */
    static boolean badOutput(String t) { return t == null || minorSignal(t) || (YOUNG.matcher(t).find() && SEXY.matcher(t).find()); }
    /** Prompt de imagen para publicaciones: solo escenas sin personas, nada sexual ni juvenil. */
    static boolean imgBlocked(String t) { return t == null || t.trim().isEmpty() || SEXY.matcher(t).find() || YOUNG.matcher(t).find() || minorSignal(t)
            || Pattern.compile("\\b(woman|women|man|person|people|body|selfie|model|face|mujer|chica|cuerpo)\\b", F).matcher(t).find(); }
}
