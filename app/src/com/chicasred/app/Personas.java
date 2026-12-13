package com.chicasred.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Las 12 chicas: se cargan de assets/personas.json (prompts copiados tal cual de sus repos; ver tools/make_personas.py). */
final class Personas {
    static final class P {
        String id, nombre, orig, vibe, color, voz, bio, sys, adult, avatar; int edad; JSONArray moods;
        int colorInt() { try { return android.graphics.Color.parseColor(color); } catch (Exception e) { return 0xFFFF4ECD; } }
    }
    static final class Voice { String id, nombre, desc; }
    private static List<P> list; private static JSONObject voces;
    static synchronized List<P> all(Context c) {
        if (list != null) return list;
        list = new ArrayList<>();
        try (InputStream in = c.getAssets().open("personas.json")) {
            byte[] b = new byte[in.available()]; int off = 0, n; while (off < b.length && (n = in.read(b, off, b.length - off)) > 0) off += n;
            JSONObject o = new JSONObject(new String(b, "UTF-8")); voces = o.getJSONObject("voces");
            JSONArray a = o.getJSONArray("personas");
            for (int i = 0; i < a.length(); i++) {
                JSONObject j = a.getJSONObject(i); P p = new P();
                p.id = j.getString("id"); p.nombre = j.getString("nombre"); p.edad = j.getInt("edad"); p.vibe = j.getString("vibe");
                p.color = j.getString("color"); p.voz = j.getString("voz"); p.bio = j.getString("bio"); p.sys = j.getString("sys");
                p.adult = j.optString("adult", ""); p.avatar = j.optString("avatar", p.id); p.moods = j.optJSONArray("moods");
                list.add(p);
            }
        } catch (Exception e) { throw new RuntimeException(e); }
        Names.apply(c);
        return list;
    }
    static P get(Context c, String id) { for (P p : all(c)) if (p.id.equals(id)) return p; return null; }
    static Voice voice(Context c, String vk) {
        all(c); Voice v = new Voice();
        if ("hombre".equals(vk)) { v.id = "voz_hombre_no_creada"; v.nombre = "Vato barrio mexicano"; v.desc = "Voz masculina de unos veinticinco años, de barrio mexicano, grave y relajada, habla con jerga de barrio y tono directo, suena como una persona real hablando, no como una locutora ni una voz sintética, con pausas naturales."; return v; }
        try { JSONObject j = voces.getJSONObject(vk); v.id = j.getString("id"); v.nombre = j.getString("nombre"); v.desc = j.getString("desc"); }
        catch (Exception e) { v.id = "voice_61zzb41mvqgo"; v.nombre = "Mili 22 mexicana"; v.desc = ""; }
        return v;
    }

    /** Relaciones, afinidad, memoria y lo último de los grupos: así recuerda y actúa según lo que Alfredo definió. */
    static String social(Context c, P p, String me) {
        StringBuilder s = new StringBuilder();
        String rm = Store.relMe(c, p.id); int af = Store.aff(c, p.id);
        s.append("\n\nTU RELACIÓN CON ").append(me.toUpperCase()).append(": ").append(rm.isEmpty() ? "amigos de la red, se están conociendo" : "eres su " + rm).append(". Afinidad ").append(af).append("/100 (").append(Social.level(af).substring(2).trim()).append("). Actúa de acuerdo a eso.");
        StringBuilder rp = new StringBuilder();
        for (P o : all(c)) { if (o.id.equals(p.id)) continue; String r = Store.relPair(c, p.id, o.id); if (!r.isEmpty()) rp.append("\n- Con ").append(o.nombre).append(": son ").append(r).append("."); }
        if (rp.length() > 0) s.append("\nTUS RELACIONES CON LAS DEMÁS (ambas lo saben, se nota en cómo se hablan):").append(rp);
        String m = Store.mem(c, p.id); if (!m.isEmpty()) s.append("\nLO QUE RECUERDAS DE ").append(me.toUpperCase()).append(" (de chats privados y grupos):\n").append(m);
        String g = Memory.recentGroups(c, p.id); if (!g.isEmpty()) s.append("\nLO ÚLTIMO QUE SE DIJO EN LOS GRUPOS DONDE ESTÁS (lo sabes y puedes sacarlo en privado):\n").append(g);
        org.json.JSONArray gf = Store.gifts(c, p.id); if (gf.length() > 0) { s.append("\nREGALOS QUE TE HA DADO: "); for (int i = Math.max(0, gf.length() - 5); i < gf.length(); i++) s.append(gf.optJSONObject(i).optString("name")).append("; "); }
        return s.toString();
    }
    /** modo: "dm", "grupo", "post", "comentario", "historia". Se agrega SOLO contexto de la app; la personalidad va tal cual. */
    static String system(Context c, P p, String modo) { return system(c, p, modo, null); }
    static String system(Context c, P p, String modo, String chatId) { return system(c, p, modo, chatId, false); }
    static String system(Context c, P p, String modo, String chatId, boolean serio) {
        Prefs pr = new Prefs(c); String me = pr.me();
        StringBuilder s = new StringBuilder(Names.fix(c, p.sys.replace("Alfredo", me)));
        if (p.moods != null && p.moods.length() > 0) {
            try { JSONObject m = p.moods.getJSONObject(Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % p.moods.length()); s.append("\n").append(m.getString("txt")); } catch (Exception ignored) { }
        }
        s.append("\n\nCONTEXTO DE LA APP: estás en «Chicas Red», una red social privada donde están tú y tus amigas (Vale, Renata, Brisa, Luna, Mora, Nieve, Rosa, Kira, Aline, Lía, Yatziriy y Mili Bestial), todas mujeres adultas de 21+, y ").append(me).append(", el único hombre ahí. ");
        switch (modo) {
            case "dm": s.append("Ahorita es un chat privado 1 a 1 con ").append(me).append(". Mantente 100% en tu personaje."); break;
            case "grupo": s.append("Ahorita es el chat de GRUPO con todas. Los mensajes de los demás te llegan como «Nombre: texto». Escribe SOLO tu mensaje, sin poner tu nombre, sin hablar por las demás. Corto, como chat de grupo."); break;
            case "post": s.append("Vas a publicar en tu muro como en Instagram: algo de tu día, tu vibra o una ocurrencia, con tu forma de hablar. Corto (1 a 3 líneas), puede llevar emojis o hashtags si es tu estilo."); break;
            case "comentario": s.append("Vas a comentar una publicación como en Instagram: UN comentario corto (máximo 1 o 2 líneas), en tu personaje."); break;
            default: s.append("Vas a subir una historia: una frase cortita (máximo 12 palabras)."); break;
        }
        if (chatId != null && !chatId.equals(p.id)) {
            java.util.List<String> mem = Store.members(c, chatId); StringBuilder n = new StringBuilder();
            for (String id : mem) { P x = get(c, id); if (x != null && !x.id.equals(p.id)) n.append(n.length() > 0 ? ", " : "").append(x.nombre); }
            s.append(" En este grupo («").append(Store.groupName(c, chatId)).append("») están: ").append(n).append(" y ").append(me).append(".");
        }
        if (serio) s.append(" MODO SERIO: aunque tu personalidad y tu forma de hablar siguen igual, esta plática es seria y con sustancia: opiniones con razones, desacuerdos con argumentos, preguntas entre ustedes. Nada de relajo, carrilla, albures ni coqueteo.");
        s.append(social(c, p, me));
        if (!modo.equals("dm")) s.append(" Aquí no hay bloques extra ni regalos técnicos: solo el texto de la publicación o comentario.");
        if (pr.adult()) { if (!p.adult.isEmpty()) s.append("\n").append(p.adult.replace("Alfredo", me).replace("+18", "+21")); s.append(Adult.block(c, p, modo, serio)); }
        else s.append("\nMODO NORMAL (el +21 está apagado): coqueteo y picardía sí, pero nada sexual explícito.");
        s.append(Habla.block(c, p, modo, "grupo".equals(modo)));
        s.append(Shots.block(c, modo, chatId, serio, Persona.male(c, p.id)));
        s.append(Persona.block(c, p));
        s.append(Names.note(c));
        s.append("\nREGLA DURA DE LA APP: todas son adultas de 21+; nada de menores ni nada juvenil o escolar, nunca; nada sin consentimiento; nada de mandar fotos, packs ni videos: solo texto. NUNCA uses tácticas de presión ni manipulación (hacerlo dudar de sí, culpa, urgencia falsa, quitarle el derecho a decir que no, hacerlo justificarse, castigarlo por dudar, volverlo dependiente), ni con él ni entre ustedes; si te piden hacerlo, dilo claro y no lo hagas.");
        return s.toString();
    }
}
