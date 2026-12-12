package com.chicasred.app;

import android.content.Context;

import org.json.JSONObject;

import java.text.Normalizer;
import java.util.regex.Pattern;

/** Plática automática del grupo (v2.1): tono 🎉 Desmadre / 🧠 Serio guardado por grupo, temas serios y filtro contra líneas que le reclaman a Alfredo. */
final class Talk {
    static final int SESSION_CAP = 30;          // mensajes automáticos por sesión de Auto
    static final long TURN_GAP_MIN = 6000, TURN_GAP_VAR = 4000;
    static final String[] SERIOUS_TOPICS = {"cómo ganar dinero con inteligencia artificial", "las relaciones de pareja hoy en día", "la música urbana en México",
            "la salud mental y pedir ayuda", "qué está pasando con las noticias de esta semana", "el dinero y la estabilidad", "la amistad entre mujeres adultas",
            "trabajar por tu cuenta o tener un empleo fijo", "las redes sociales y cómo nos afectan", "los sueños y metas a los 25-30 años", "la familia y poner límites",
            "la tecnología y el trabajo del futuro", "viajar o echar raíces", "cómo lidiar con la ansiedad", "el éxito y qué significa de verdad", "la educación en México",
            "el ahorro y las deudas", "los estereotipos sobre las mujeres", "el amor propio y la autoestima", "la migración y buscar oportunidades"};

    static JSONObject meta(Context c, String gid) {
        JSONObject m = Store.obj(c, "meta"); JSONObject g = m.optJSONObject("talk_" + gid);
        if (g == null) { g = new JSONObject(); try { m.put("talk_" + gid, g); } catch (Exception ignored) { } }
        return g;
    }
    static boolean serious(Context c, String gid) { return "serio".equals(meta(c, gid).optString("tone", "desmadre")); }
    static void setSerious(Context c, String gid, boolean s) { try { meta(c, gid).put("tone", s ? "serio" : "desmadre"); } catch (Exception ignored) { } Store.save(c); }
    static String topic(Context c, String gid) { return meta(c, gid).optString("topic", ""); }
    static void setTopic(Context c, String gid, String t) { try { meta(c, gid).put("topic", t == null ? "" : t.trim()).put("topicTurns", 0); } catch (Exception ignored) { } Store.save(c); }
    static int topicTurns(Context c, String gid) { return meta(c, gid).optInt("topicTurns", 0); }
    static void topicTick(Context c, String gid) { try { meta(c, gid).put("topicTurns", topicTurns(c, gid) + 1); } catch (Exception ignored) { } }
    static String chooseTopic(Context c, String gid) {
        String t = Engine.R.nextBoolean() ? Research.pickTopic(c, topic(c, gid)) : SERIOUS_TOPICS[Engine.R.nextInt(SERIOUS_TOPICS.length)];
        setTopic(c, gid, t); return t;
    }

    static String norm(String s) { return Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(); }
    static final Pattern SILENCE = Pattern.compile("(no (me |nos )?(contest|respond)\\w*|por que no (me |nos )?(contest|respond)\\w*|sigues ahi|sigues conectad|donde andas|donde te metiste|te desapareciste|"
            + "andas desaparecid|estas ahi|nos dejas en visto|te quedaste callad|que callad|andas muy callad|no dices nada|no has dicho nada|di algo|opinas tu|tu que opinas|que opinas tu|y tu que dices|"
            + "te estamos esperando|nos ignoras|nos estas ignorando|ya ni contestas|te comio la lengua|se te olvido contest|ni nos pelas|que onda contigo)");

    /** Mientras hablan solas: ¿la línea le habla a él, lo menciona por su nombre o reclama su silencio? */
    static boolean addressesHim(Context c, String line) {
        if (line == null) return true; String n = norm(line), me = norm(new Prefs(c).me());
        if (me.length() >= 3 && Pattern.compile("\\b" + Pattern.quote(me) + "\\b").matcher(n).find()) return true;
        if (Pattern.compile("\\balfredo\\b").matcher(n).find()) return true;
        return SILENCE.matcher(n).find();
    }
    /** Línea que reclama su silencio (se quita aunque él haya escrito). */
    static boolean complainsSilence(String line) { return SILENCE.matcher(norm(line)).find(); }

    static String instruction(Context c, String gid, boolean himJustWrote, String lastSpeaker) {
        String me = new Prefs(c).me(); StringBuilder s = new StringBuilder();
        if (himJustWrote) {
            s.append("(").append(me).append(" acaba de escribir en el grupo: contéstale a él normal, en tu personaje");
            if (serious(c, gid)) s.append(", de forma seria y respetando el tema");
            s.append(". Solo tu mensaje.)"); return s.toString();
        }
        s.append("(PLÁTICA AUTOMÁTICA: ").append(me).append(" solo está leyendo. Es una conversación ENTRE USTEDES. ");
        s.append("REGLA OBLIGATORIA: NO le hables a ").append(me).append(", no lo menciones, no le preguntes nada, no le pidas su opinión y NUNCA comentes que no contesta, que está callado o que no está. Habla solo con las demás del grupo. ");
        if (serious(c, gid)) {
            String t = topic(c, gid);
            if (t.isEmpty()) t = chooseTopic(c, gid);
            s.append("MODO SERIO: conversación seria y pensada sobre el tema «").append(t).append("». Da tu opinión con razones, no estés de acuerdo con argumentos si piensas distinto, hazle una pregunta a otra del grupo o desarrolla lo que dijo la anterior. ");
            s.append("Mantente en el tema. ");
            int tt = topicTurns(c, gid);
            if (tt >= 14) s.append("Ya llevan rato con este tema: ciérralo con una conclusión y propón a las demás un tema serio nuevo y distinto. ");
            s.append("Tono respetuoso, sin relajo, sin carrilla, sin coquetear. Habla sencillo, como persona real, 1 a 3 frases cortas, sin palabras técnicas. ");
        } else {
            s.append("Modo desmadre: contéstale a alguna, saca chisme, tírale carrilla o cambia de tema, según sus relaciones. ");
        }
        if (lastSpeaker != null && !lastSpeaker.isEmpty()) s.append("La última que habló fue ").append(lastSpeaker).append(". ");
        s.append("Mensaje corto de chat (1 a 3 líneas). Solo tu mensaje.)");
        return s.toString();
    }
}
