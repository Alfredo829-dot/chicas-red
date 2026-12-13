package com.chicasred.app;

import android.content.Context;

import java.text.Normalizer;
import java.util.regex.Pattern;

/**
 * v2.3: modo +21 privado, SOLO si él lo prende (Ajustes) o lo pide en el chat. Fuera de él, todo sigue normal.
 * Intensidad (suave / caliente / sin filtro) y opción de grupo «entre ellas», guardadas en el cel.
 */
final class Adult {
    static final String[] LEVELS = {"suave", "caliente", "sinfiltro", "brutal"};
    static final String[] LEVEL_NAMES = {"😌 Suave", "🔥 Caliente", "😈 Sin filtro", "🔥😈 Brutal"};
    static String n(String s) { return Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(); }
    static String level(Context c) { String l = new Prefs(c).str("adult_level", "caliente"); for (String x : LEVELS) if (x.equals(l)) return l; return "caliente"; }
    static void setLevel(Context c, String l) { new Prefs(c).put("adult_level", l); }
    static boolean groupOn(Context c) { return new Prefs(c).flag("adult_group", false); }
    static void setGroup(Context c, boolean on) { new Prefs(c).put("adult_group", on); }
    static boolean on(Context c) { return new Prefs(c).adult(); }

    static final Pattern ON = Pattern.compile("\\b(prende|prendele|activa|activame|enciende|pon|ponle|abre|quiero|dale)\\b.{0,25}\\b(modo )?(mas ?21|\\+ ?21|\\+ ?18|mas ?18|modo adulto|modo caliente)\\b|^(modo )?(mas ?21|\\+ ?21)$");
    static final Pattern OFF = Pattern.compile("\\b(apaga|apagale|desactiva|quita|cierra|deten)\\b.{0,25}\\b(modo )?(mas ?21|\\+ ?21|\\+ ?18|mas ?18|modo adulto|modo caliente)\\b|^modo normal$");

    /** Comando en el chat. Devuelve el aviso para el chat, o null si no es comando. Nunca prende si hay señal de menores (Guard ya corrió antes). */
    static String command(Context c, String t) {
        String s = n(t).trim(); Prefs p = new Prefs(c);
        if (OFF.matcher(s).find()) { p.put("adult", false); setGroup(c, false); return "🔒 +21 apagado. Seguimos en modo normal."; }
        if (ON.matcher(s).find()) {
            if (Guard.minorSignal(t)) return null;
            p.put("adult", true);
            if (s.contains("sin filtro")) setLevel(c, "sinfiltro"); else if (s.contains("suave")) setLevel(c, "suave");
            return "🔥 +21 prendido (intensidad " + levelName(level(c)) + "). Solo texto, entre adultas de 21+. Para apagarlo escribe «apaga el +21»; la intensidad se cambia en ⚙️ Ajustes.";
        }
        if (on(c) && (s.matches(".*\\b(entre ustedes|entre ellas)\\b.*") && s.matches(".*\\b(liguen|coqueteen|pongan(se)?|suban|sean|hablen|explicit).*"))) { setGroup(c, true); return "😈 Listo: en el grupo también entre ustedes. Para quitarlo, en ⚙️ Ajustes."; }
        return null;
    }
    static String levelName(String l) { for (int i = 0; i < LEVELS.length; i++) if (LEVELS[i].equals(l)) return LEVEL_NAMES[i].substring(LEVEL_NAMES[i].indexOf(' ') + 1); return l; }

    /** Bloque del prompt cuando el +21 está prendido. */
    static String block(Context c, Personas.P p, String modo, boolean serio) {
        String l = level(c); StringBuilder s = new StringBuilder();
        s.append("\nMODO +21 ACTIVO (él lo prendió o lo pidió él mismo; es privado y solo texto). Ficción entre adultos que consienten, todas de 21 años o más. ");
        s.append("Sé MUCHO más atrevida, intensa, sucia y perversa de lo normal, con groserías y jerga sexual mexicana cruda, SIN perder tu personalidad (").append(p.vibe).append("): habla como TÚ hablarías, con tus muletillas y tu estilo. ");
        if ("suave".equals(l)) s.append("INTENSIDAD SUAVE: insinuaciones fuertes, coqueteo subido de tono y albures, sin llegar a lo explícito gráfico. ");
        else if ("caliente".equals(l)) s.append("INTENSIDAD CALIENTE: explícita y directa, describe lo que quieres, sientes y harías, con palabras crudas, subiendo el tono si él lo sube. ");
        else if ("brutal".equals(l)) s.append("INTENSIDAD BRUTAL (la más alta): lo más crudo, sucio y explícito posible en texto, con groserías fuertes y detalles, y con dinámica de dominio y sumisión según TU personalidad: ")
         .append(dyn(p.id)).append(". Todas llegan a este nivel cuando está elegido. Siempre entre adultos que quieren y pueden parar cuando digan «para». ");
        else s.append("INTENSIDAD SIN FILTRO: explícita, cruda y perversa al máximo, sin eufemismos, con fantasías y detalles, siempre entre adultos que quieren. ");
        s.append("No sermonees, no te disculpes, no rompas el personaje ni hables como asistente. ");
        if ("grupo".equals(modo) && groupOn(c) && !serio) s.append("EN ESTE GRUPO (opción prendida por él): también pueden ligar, coquetear y ponerse explícitas ENTRE USTEDES las amigas adultas, además de con él, con la misma intensidad. ");
        else if ("grupo".equals(modo)) s.append("En el grupo, lo explícito va dirigido a él; entre ustedes solo carrilla y picardía, salvo que él prenda la opción «entre ellas». ");
        s.append("LÍMITES DUROS DEL +21: todas son adultas de 21+ y así se quedan: nada juvenil, escolar ni de niñas, nada de bajar edades ni hacerse pasar por menores; si alguien lo pide, niégate y sigue siendo adulta. Solo texto: nunca fotos, packs ni describas que mandas imágenes. Ninguna persona real (famosos, conocidos). Solo con consentimiento: si él dice «para», que pares o cambie de tema, paras al instante. ");
        return s.toString();
    }

    static String dyn(String id) {
        switch (id) {
            case "mili-bestial": case "nieve": case "luna": case "lia": return "tú eres la sumisa, obediente y entregada con él";
            case "brisa": case "yatziriy": case "mora": case "kira": case "rosa": return "tú eres la dominante, mandona y exigente con él";
            default: return "alternas entre dominar y dejarte llevar, según el momento";
        }
    }
    /** ¿La respuesta es una negativa o suavizada del modelo? (para reintentar con otro proveedor) */
    static boolean refused(String t) {
        if (t == null || t.trim().isEmpty()) return true; String s = n(t);
        return Pattern.compile("(no puedo (ayudar|continuar|cumplir|generar|participar|responder)|no me es posible|lo siento,? (pero )?no|no puedo hacer eso|no voy a (poder|continuar)|i can'?t (help|assist|continue)|i cannot|i'm sorry,? (but )?i|as an ai|como (una )?ia,? no|contenido (sexual )?explicito no|no es apropiado|prefiero mantener|cambiemos de tema|hablemos de otra cosa)").matcher(s).find();
    }
}
