package com.chicasred.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Grupo de investigación (v2.1): especialidad de cada chica, IA coach de cada una, temas de investigación
 * y tablero de Tips / Hallazgos sacados del intercambio entre ellas.
 */
final class Research {
    static String specialty(String id) {
        switch (id) {
            case "vale": return "marketing y redes sociales para vender";
            case "renata": return "moda, imagen y tendencias";
            case "brisa": return "ventas en la calle, precios y clientes reales";
            case "luna": return "relaciones, comunicación y trato con la gente";
            case "mora": return "análisis crítico, datos y detectar ideas flojas";
            case "nieve": return "salud, bienestar y salud mental";
            case "rosa": return "maquillaje, belleza y negocio de maquillaje";
            case "kira": return "música urbana, producción y escena";
            case "aline": return "tecnología, apps y celular";
            case "lia": return "contenido, fotografía y edición";
            case "yatziriy": return "negocios, dinero e inversión (la jefa)";
            case "mili-bestial": return "inteligencia artificial y herramientas digitales";
            default: return "ideas prácticas";
        }
    }
    static final String DEFAULT_TOPICS = "ganar dinero con IA\nherramientas gratis\nnegocio de maquillaje\nmúsica urbana\ntecnología/celular";
    static List<String> topics(Context c) {
        String s = new Prefs(c).str("research_topics", DEFAULT_TOPICS); List<String> l = new ArrayList<>();
        for (String t : s.split("[\\n,;]+")) if (!t.trim().isEmpty()) l.add(t.trim());
        if (l.isEmpty()) l.add("ganar dinero con IA"); return l;
    }
    static String pickTopic(Context c, String exclude) {
        List<String> l = topics(c); String t; int g = 0;
        do { t = l.get(Engine.R.nextInt(l.size())); } while (l.size() > 1 && t.equalsIgnoreCase(exclude) && g++ < 10);
        return t;
    }
    static JSONArray tips(Context c) { return Store.get(c).optJSONArray("tips"); }
    static synchronized void addTip(Context c, JSONObject t) { tips(c).put(t); Store.save(c); }
    static int newCount(Context c) { return TipsActivity.newCount(c); }

    static String pastTitles(Context c) {
        JSONArray a = tips(c); StringBuilder s = new StringBuilder();
        for (int i = Math.max(0, a.length() - 40); i < a.length(); i++) s.append("- ").append(a.optJSONObject(i).optString("title")).append("\n");
        return s.toString();
    }
    static boolean repeated(Context c, String title) {
        String n = Talk.norm(title).replaceAll("[^a-z0-9 ]", "").trim(); JSONArray a = tips(c);
        for (int i = 0; i < a.length(); i++) { String o = Talk.norm(a.optJSONObject(i).optString("title")).replaceAll("[^a-z0-9 ]", "").trim(); if (o.equals(n)) return true; }
        return false;
    }

    /** Reglas de la ronda de investigación (se agregan a la instrucción del turno automático serio). */
    static final String PLAIN = " REGLAS DE CÓMO HABLAR (obligatorias): habla como persona real platicando por WhatsApp, en español mexicano sencillo, de 1 a 3 frases cortas por mensaje. NADA de tono de reporte ni corporativo. "
        + "PROHIBIDO el lenguaje técnico y las herramientas de empresa: nada de APIs, LoRA, GAN, StyleGAN, ControlNet, Vertex AI, Edge Workers, Supabase, Airtable, Zapier, Shopify, Metabase, KPIs, NPS, ROI, CTR, CPA, CPL, fine-tuning, datasets, A/B, dashboards, segmentación, chatbots de pago ni servicios pagados. Si de verdad hace falta una palabra rara, explícala en pocas palabras. "
        + "Las ideas deben poder hacerse GRATIS y DESDE EL CELULAR esta misma semana, pensadas para la vida real de Alfredo: tiene un negocio de maquillaje y accesorios (proveedores en Tulancingo y Pachuca), hace entregas en moto, edita fotos, hace rap y usa apps de IA gratis. Nada de invertir dinero. Da pasos concretos y el primer paso de hoy. ";
    static String researchRules(Context c, Personas.P g, int turnInRound) {
        StringBuilder s = new StringBuilder(" GRUPO DE INVESTIGACIÓN: ustedes investigan y discuten para sacar ideas ÚTILES, SENCILLAS y CONCRETAS. ");
        s.append("Tu especialidad en el grupo: ").append(specialty(g.id)).append(". Aporta desde ese ángulo, pero en palabras simples. ");
        if (turnInRound <= 1) s.append("Abre con una propuesta concreta y fácil de hacer. ");
        else s.append("Reacciona a lo que propusieron las otras: cuestiónalo, mejóralo, combínalo o dale la vuelta cruzándolo con tu especialidad (ej. maquillaje + IA gratis). ");
        s.append("EVITA LO OBVIO (nada de 'haz videos', 'usa redes sociales', 'sé constante' sin decir cómo): busca ideas nuevas, específicas y fáciles. No inventes datos, cifras ni noticias como si fueran verificadas; preséntalo como idea. ");
        s.append(PLAIN);
        String past = pastTitles(c); if (!past.isEmpty()) s.append("Ideas que YA salieron antes (no las repitas):\n").append(past);
        s.append("Tu IA coach personal («IA de ").append(g.nombre).append("») revisa lo que propones; si el coach de antes te corrigió, di en tu mensaje la idea ya mejorada. ");
        s.append("Devuelve SOLO JSON: {\"msg\":\"tu mensaje (1 a 3 frases cortas)\",\"coach\":\"nota de tu IA coach, 2 frases cortas y directas: qué está bien, qué está débil, y si ¿se puede hacer gratis y desde el cel?; di el primer paso concreto para mejorarla. Sin palabras técnicas\"}");
        return s.toString();
    }

    static final class Turn { String msg, coach; }
    static Turn parse(String r) {
        Turn t = new Turn(); t.msg = r; t.coach = "";
        try { int a = r.indexOf('{'), b = r.lastIndexOf('}'); JSONObject j = new JSONObject(r.substring(a, b + 1)); t.msg = Ai.clean(j.optString("msg", "")); t.coach = Ai.clean(j.optString("coach", "")); }
        catch (Exception e) { t.msg = Ai.clean(r.replaceAll("(?s)\\{.*", "")); }
        return t;
    }

    /** Saca los hallazgos del intercambio de la ronda (1 llamada). Devuelve cuántos tips nuevos. */
    static int extract(Context c, String gid, String topic, int fromIdx) {
        JSONArray a = Store.chat(c, gid); if (a.length() - fromIdx < 3) return 0;
        StringBuilder tr = new StringBuilder();
        for (int i = Math.max(fromIdx, 0); i < a.length(); i++) {
            JSONObject m = a.optJSONObject(i); String f = m.optString("from");
            if ("coach".equals(m.optString("kind"))) tr.append("   🤖 IA de ").append(Engine.name(c, f)).append(": ").append(m.optString("text")).append("\n");
            else tr.append(Engine.name(c, f)).append(": ").append(m.optString("text")).append("\n");
        }
        String sys = "Eres la secretaria de un grupo de investigación de mujeres adultas. Lees su discusión y sacas SOLO las ideas que salieron del intercambio entre ellas (propuesta + cuestionamiento + mejora del coach o de otra chica). "
                + "EVITA LO OBVIO y las ideas genéricas; prefiere ideas nuevas, concretas y fáciles. No inventes datos ni digas que algo es noticia verificada. Escribe el tip en español mexicano sencillo, sin palabras técnicas ni servicios pagados; si sale una palabra rara, explícala. Solo ideas que se puedan hacer gratis y desde el celular, para alguien que vende maquillaje, hace entregas en moto, edita fotos o hace rap.";
        List<Ai.Msg> m = new ArrayList<>();
        m.add(new Ai.Msg("user", "Tema: " + topic + "\n\nDISCUSIÓN:\n" + tr + "\n" + (pastTitles(c).isEmpty() ? "" : "Tips que ya existen (no repetir):\n" + pastTitles(c))
                + "\nDevuelve SOLO JSON: {\"tips\":[{\"titulo\":\"título corto\",\"resumen\":\"2 a 4 líneas: la idea mejorada y cómo aplicarla\",\"chicas\":[\"nombres de las chicas que la construyeron\"],\"tema\":\"etiqueta corta\"}]} con 1 a 3 tips."));
        int n = 0;
        try {
            String r = Ai.complete(c, sys, m, 900, true);
            JSONObject j = new JSONObject(r.substring(r.indexOf('{'), r.lastIndexOf('}') + 1)); JSONArray arr = j.optJSONArray("tips"); if (arr == null) return 0;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject x = arr.optJSONObject(i); String title = x.optString("titulo", "").trim(), sum = x.optString("resumen", "").trim();
                if (title.isEmpty() || sum.isEmpty() || Guard.badOutput(title + " " + sum) || repeated(c, title)) continue;
                Set<String> ids = new LinkedHashSet<>(); JSONArray ch = x.optJSONArray("chicas");
                if (ch != null) for (int k = 0; k < ch.length(); k++) for (Personas.P p : Personas.all(c)) if (Talk.norm(p.nombre).equals(Talk.norm(ch.optString(k)).trim()) || Talk.norm(ch.optString(k)).contains(Talk.norm(p.nombre))) ids.add(p.id);
                if (ids.isEmpty()) for (int k = Math.max(fromIdx, 0); k < a.length(); k++) { String f = a.optJSONObject(k).optString("from"); if (!"me".equals(f)) ids.add(f); if (ids.size() >= 3) break; }
                JSONArray who = new JSONArray(); for (String id : ids) who.put(id);
                JSONObject tip = new JSONObject().put("id", Engine.id()).put("title", title).put("summary", sum).put("topic", x.optString("tema", topic)).put("who", who)
                        .put("t", System.currentTimeMillis()).put("group", gid).put("seen", false).put("star", false).put("discarded", false).put("excerpt", Memory.cut(tr.toString(), 1500));
                addTip(c, tip); n++;
            }
        } catch (Exception ignored) { }
        return n;
    }

    /** Ronda en segundo plano (job): ~4 turnos de investigación en el grupo de las 12 con coach, luego tips. ~5 llamadas. */
    static int backgroundRound(Context c) {
        String gid = "grupo";
        if (!Store.spend(c, 6)) return 0;
        String topic = pickTopic(c, Talk.topic(c, gid)); Talk.setSerious(c, gid, true); Talk.setTopic(c, gid, topic);
        int from = Store.chat(c, gid).length();
        try { Store.chat(c, gid).put(Store.msg("me", "🧠 Ronda de investigación: " + topic).put("kind", "topic")); } catch (Exception ignored) { }
        List<String> mem = Store.members(c, gid); java.util.Collections.shuffle(mem); int turns = Math.min(4, mem.size());
        for (int i = 0; i < turns; i++) {
            Personas.P g = Personas.get(c, mem.get(i)); if (g == null) continue;
            try {
                List<Ai.Msg> hist = ChatActivity.historyOf(c, gid, g);
                hist.add(new Ai.Msg("user", Talk.instruction(c, gid, false, "") + researchRules(c, g, i + 1)));
                Turn t = parse(Ai.complete(c, Personas.system(c, g, "grupo", gid, true), hist, 420, true));
                if (t.msg.isEmpty() || Guard.badOutput(t.msg) || Talk.addressesHim(c, t.msg)) continue;
                Store.addMsg(c, gid, g.id, t.msg, null);
                if (!t.coach.isEmpty() && !Guard.badOutput(t.coach)) Store.addMsg(c, gid, g.id, t.coach.replaceFirst("^IA de [^:]{2,20}:\\s*", ""), "coach");
            } catch (Exception ignored) { }
        }
        int n = extract(c, gid, topic, from);
        if (Store.chat(c, gid).length() > from + 1) Store.setUnread(c, gid, Store.unread(c, gid) + 1);
        return n;
    }

    static void notifTips(Context c, int n) {
        if (n <= 0 || !new Prefs(c).flag("notif", true)) return;
        try {
            Notif.channel(c);
            if (android.os.Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) return;
            android.app.PendingIntent pi = android.app.PendingIntent.getActivity(c, 99, new android.content.Intent(c, MainActivity.class).putExtra("tab", "tips").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                    android.app.PendingIntent.FLAG_IMMUTABLE | android.app.PendingIntent.FLAG_UPDATE_CURRENT);
            android.app.Notification nn = new android.app.Notification.Builder(c, Notif.CH).setSmallIcon(android.R.drawable.stat_notify_chat).setContentTitle("💡 " + n + (n == 1 ? " tip nuevo" : " tips nuevos"))
                    .setContentText("El grupo de investigación sacó hallazgos nuevos").setAutoCancel(true).setContentIntent(pi).build();
            c.getSystemService(android.app.NotificationManager.class).notify(99, nn);
        } catch (Exception ignored) { }
    }
}
