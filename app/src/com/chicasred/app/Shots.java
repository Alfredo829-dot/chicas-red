package com.chicasred.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * v2.6: banco curado de ejemplos few-shot (sin fine-tune). Patrones cortos reescritos a mano en español mexicano, inspirados en
 * datasets públicos (ver CREDITS.md). Habla: siempre. Hot: solo con +21 prendido y según nivel. Se inyectan 3 a 5 al azar que encajen.
 */
final class Shots {
    private static JSONArray habla, hot;
    private static synchronized void load(Context c) {
        if (habla != null) return;
        habla = read(c, "habla_bank.json"); hot = read(c, "hot_bank.json");
    }
    private static JSONArray read(Context c, String f) {
        try (InputStream in = c.getAssets().open(f)) { java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(); byte[] b = new byte[8192]; int n; while ((n = in.read(b)) > 0) bo.write(b, 0, n); return new JSONArray(bo.toString("UTF-8")); }
        catch (Exception e) { return new JSONArray(); }
    }
    /** Situaciones que parecen en el último mensaje (palabras clave simples). */
    static List<String> sits(String last) {
        List<String> r = new ArrayList<>(); String s = Adult.n(last);
        if (s.isEmpty()) return r;
        String[][] k = {{"saludo", "hola|buenas|buenos dias|buenas noches|que onda|quiubo|ey\\b"}, {"risa", "jaja|jeje|lol|xd|me rei|risa"}, {"despedida", "adios|bye|me voy|nos vemos|hasta luego|buenas noches"},
            {"tristeza", "triste|llorar|mal dia|deprim|solo|extrano|me duele"}, {"enojo", "enojo|coraje|harto|me cae mal|molest"}, {"celos", "celos|celosa|con quien|otra|ella"},
            {"duda", "no se|duda|crees que|deberia|sera"}, {"chisme", "chisme|supiste|te cuento|fijate"}, {"comida", "hambre|comer|tacos|cena|desayuno"}, {"plan", "vamos|plan|salimos|hoy en la noche|este fin"},
            {"cansancio", "cansad|sueno|dormir|flojera"}, {"trabajo", "trabajo|jale|chamba|jefe"}, {"musica", "rola|cancion|rap|beat|musica"}, {"coqueteo", "guapa|bonita|linda|rica|beso|te quiero|me gustas|extrano"},
            {"animo", "animo|puedo|ayuda|consejo|agobi"}, {"aburrimiento", "aburrid|nada que hacer"}};
        for (String[] x : k) if (java.util.regex.Pattern.compile(x[1]).matcher(s).find()) r.add(x[0]);
        return r;
    }
    static List<String> hotSits(String last, String modo) {
        List<String> r = new ArrayList<>(); String s = Adult.n(last);
        if (s.matches(".*(reto|atrevete).*")) r.add("reto");
        if (s.matches(".*(confes).*")) r.add("confesion");
        if (s.matches(".*(roleplay|escenario|fingimos|imagina).*")) r.add("roleplay");
        if (s.matches(".*(dime|cuentame|que me harias|describe).*")) r.add("pedir");
        if (s.matches(".*(mandame|ven|ponte|arrodill|obedece).*")) r.add("mandar");
        if (s.matches(".*(me toco|me quito|me pongo|te lo chupo|te cojo|me vengo|mojada|duro).*")) r.add("reaccion");
        if (s.matches(".*(celos|otra|con quien).*")) r.add("celos");
        if ("grupo".equals(modo)) r.add("grupo");
        return r;
    }
    private static List<JSONObject> pick(JSONArray bank, List<String> sits, String level, int n) {
        List<JSONObject> match = new ArrayList<>(), rest = new ArrayList<>();
        for (int i = 0; i < bank.length(); i++) {
            JSONObject o = bank.optJSONObject(i); if (o == null) continue;
            if (level != null && !level.equals(o.optString("l"))) continue;
            (sits.contains(o.optString("s")) ? match : rest).add(o);
        }
        Collections.shuffle(match); Collections.shuffle(rest);
        List<JSONObject> out = new ArrayList<>();
        for (JSONObject o : match) { if (out.size() >= n) break; out.add(o); }
        for (JSONObject o : rest) { if (out.size() >= n) break; out.add(o); }
        return out;
    }
    static boolean maleNow;
    private static void line(StringBuilder s, JSONObject o) {
        JSONArray t = o.optJSONArray("t"); if (t == null) return; StringBuilder l = new StringBuilder();
        for (int i = 0; i < t.length(); i++) { if (i > 0) l.append(" / "); l.append(t.optString(i)); }
        if (l.length() > 0 && !Guard.badOutput(l.toString())) s.append("• ").append(maleNow ? Persona.masc(l.toString()) : l.toString()).append("\n");
    }
    /** Bloque corto para el prompt: 3 a 5 ejemplos. modo: dm o grupo (otros modos y modo serio: nada). */
    static String block(Context c, String modo, String chatId, boolean serio, boolean male) {
        if (serio || !("dm".equals(modo) || "grupo".equals(modo))) return "";
        load(c); maleNow = male; String last = "";
        try { if (chatId != null) { JSONArray a = Store.chat(c, chatId); for (int i = a.length() - 1; i >= 0; i--) { JSONObject m = a.optJSONObject(i); if (!"topic".equals(m.optString("kind")) && !"coach".equals(m.optString("kind"))) { last = m.optString("text"); break; } } } } catch (Exception ignored) { }
        boolean adult = new Prefs(c).adult(); String lv = Adult.level(c);
        int total = 3 + Engine.R.nextInt(3), nh = adult && !"suave".equals(lv) || adult ? (total >= 4 ? 2 : 1) : 0, ns = total - nh;
        StringBuilder s = new StringBuilder();
        List<JSONObject> a = pick(habla, sits(last), null, ns);
        if (!a.isEmpty()) { s.append("\nEJEMPLOS DE RITMO HUMANO (solo guía de estilo: mensajes cortos, partidos, con humor y muletillas; NO los repitas ni los copies, di lo tuyo con tu voz):\n"); for (JSONObject o : a) line(s, o); }
        if (nh > 0) {
            List<JSONObject> h = pick(hot, hotSits(last, modo), lv, nh);
            if (h.size() < nh) { String low = "brutal".equals(lv) ? "sinfiltro" : "sinfiltro".equals(lv) ? "caliente" : "caliente".equals(lv) ? "suave" : null; if (low != null) h.addAll(pick(hot, hotSits(last, modo), low, nh - h.size())); }
            if (!h.isEmpty()) { s.append("EJEMPLOS +21 NIVEL ").append(Adult.levelName(lv).toUpperCase()).append(" (solo guía del tono sucio, crudo y directo; NO los repitas, inventa lo tuyo, sin cursilería):\n"); for (JSONObject o : h) line(s, o); }
        }
        return s.toString();
    }
}
