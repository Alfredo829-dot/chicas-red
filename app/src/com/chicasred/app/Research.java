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
    /** v2.2: una especialidad por chica (id, emoji, nombre, cómo aporta). Vive en código para no tocar personas.json. */
    static final String[][] SPEC = {
        {"mora", "🎯", "Clarificadora de decisión propia", "separas lo que él de verdad quiere de lo que es ruido o costumbre, y de lo que solo «debería» hacer"},
        {"brisa", "✂️", "Reductora de carga innecesaria", "señalas qué cuesta energía, tiempo o lana sin darle nada a cambio, y propones soltarlo"},
        {"kira", "📣", "Amplificadora de señal interna", "le devuelves concentrado lo que él ya sabe y ya ha dicho o probado"},
        {"nieve", "🛡️", "Protectora de margen personal", "marcas dónde él regala tiempo o posición sin necesidad"},
        {"yatziriy", "📊", "Ordenadora de prioridad real", "ordenas las cosas por lo que de verdad lo mueve a él, no por lo que suena bonito"},
        {"aline", "🔇", "Eliminadora de ruido decisional", "quitas las opciones que no cambian el resultado para que queden pocas"},
        {"renata", "📌", "Fijadora de criterio propio", "dejas un criterio sencillo que él pueda volver a usar en otras decisiones"},
        {"vale", "🔑", "Convertidora de duda en acción mínima", "das el paso más chiquito que lo destraba, algo que haga hoy"},
        {"luna", "🎧", "Recuperadora de atención", "muestras qué se come su atención y cómo recuperarla sin pelearse con nada"},
        {"lia", "🧩", "Sintetizadora de resultado personal", "cuidas que él termine con más claridad y menos fricción que al empezar"},
        {"rosa", "🧱", "Bloqueadora de dilución", "detectas cuándo la intención original de él se va aguando por el camino"},
        {"mili-bestial", "🔒", "Cerradora de ciclo personal", "cierras todo en una sola instrucción o un criterio que él pueda llevarse"},
    };
    static String[] spec(String id) { for (String[] s : SPEC) if (s[0].equals(id)) return s; return null; }
    static String specName(String id) { String[] s = spec(id); return s == null ? "" : s[2]; }
    static String specBadge(String id) { String[] s = spec(id); return s == null ? "" : s[1] + " " + s[2]; }

    // ---------- v2.2: textos cortos, sin "primer paso" ----------
    static String squash(String s) { return s == null ? "" : s.replaceAll("[ \\t]+", " ").replaceAll("\\s*\\n\\s*", "\n").trim(); }
    static boolean hasPrimerPaso(String s) { return Talk.norm(s).contains("primer paso") || Talk.norm(s).contains("1er paso"); }
    /** Máx. N frases y M caracteres; quita las frases con «primer paso». */
    static String tight(String s, int maxSent, int maxChars) {
        s = squash(s).replace("\n", " "); if (s.isEmpty()) return s;
        String[] parts = s.split("(?<=[.!?…])\\s+"); StringBuilder o = new StringBuilder(); int n = 0;
        for (String p : parts) { if (hasPrimerPaso(p)) continue; if (o.length() > 0) o.append(' '); o.append(p); if (++n >= maxSent) break; }
        String r = o.toString().trim();
        if (r.isEmpty()) r = s.replaceAll("(?i)(el )?primer paso( de hoy| hoy)?( es| sería| sería)?:?\\s*", "").trim();
        return cutWords(r, maxChars);
    }
    static String cutWords(String r, int max) {
        if (r.length() <= max) return r;
        int k = r.lastIndexOf(' ', max); if (k < max / 2) k = max;
        String t = r.substring(0, k).replaceAll("[,;:\\s]+$", ""); return t + (t.matches(".*[.!?…]$") ? "" : "…");
    }
    /** Nota del coach: máx. ~3 renglones (4 si trae escenarios de dinero). */
    static String tightCoach(String s) {
        s = squash(s.replaceAll("(?i)^IA de [^:]{2,20}:\\s*", "")); if (s.isEmpty()) return s;
        StringBuilder o = new StringBuilder();
        for (String ln : s.split("\n")) { ln = ln.trim(); if (ln.isEmpty() || hasPrimerPaso(ln)) continue; if (o.length() > 0) o.append('\n'); o.append(ln); }
        String r = o.toString(); if (r.isEmpty()) r = s.replaceAll("(?i)(el )?primer paso( de hoy| hoy)?:?\\s*", "");
        boolean money = Talk.norm(r).contains("escenario");
        String[] ls = r.split("\n"); int maxL = money ? 4 : 3;
        if (ls.length > maxL) { StringBuilder q = new StringBuilder(); for (int i = 0; i < maxL; i++) { if (i > 0) q.append('\n'); q.append(ls[i]); } r = q.toString(); }
        return cutWords(r, money ? 520 : 400);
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
    static final String PLAIN = " REGLAS DE CÓMO HABLAR (obligatorias): habla como persona real en WhatsApp, español mexicano sencillo. CONCENTRADO: máximo 2 frases cortas (unas 30 palabras en total), directo al grano, sin saludo, sin relleno y sin elogios vacíos («qué buena idea», «me late», «excelente»). NUNCA uses la frase «primer paso». NADA de tono de reporte ni corporativo. "
        + "PROHIBIDO el lenguaje técnico y las herramientas de empresa: nada de APIs, LoRA, GAN, StyleGAN, ControlNet, Vertex AI, Edge Workers, Supabase, Airtable, Zapier, Shopify, Metabase, KPIs, NPS, ROI, CTR, CPA, CPL, fine-tuning, datasets, A/B, dashboards, segmentación, chatbots de pago ni servicios pagados. Si de verdad hace falta una palabra rara, explícala en pocas palabras. "
        + "Las ideas deben poder hacerse GRATIS y DESDE EL CELULAR, pensadas para la vida real de él: tiene un negocio de maquillaje y accesorios (proveedores en Tulancingo y Pachuca), hace entregas en moto, edita fotos, hace rap y usa apps de IA gratis. Nada de invertir dinero. ";
    static String coachBlock(Personas.P g) {
        return new StringBuilder("Tu IA coach («IA de ").append(g.nombre).append("») revisa TU plan con 4 filtros y escribe una nota CORTA, máximo 3 renglones, cada renglón una frase corta: ")
         .append("Renglón 1 = «Quiere:» ¿es lo que él QUIERE o lo que «debería»? (usa sus propias palabras que recuerdes, entre «»; si no las sabes, di «no lo sé aún») + «Carga:» qué cuesta tiempo, lana o energía y si pierde algo al soltarlo. ")
         .append("Renglón 2 = «Control:» ¿lo mueve él hoy o depende de otros? ")
         .append("Renglón 3 = «Cierre:» UNA acción de menos de 15 min, gratis y desde el cel + «Criterio:» una frase que él pueda reusar. ")
         .append("Solo si hay dinero de por medio, agrega un renglón 4: «Escenarios:» malo / normal / bueno + 3 formas de que falle (todo en una línea). ")
         .append("La nota habla de él en tercera persona, sin palabras técnicas, sin «primer paso». ")
         .toString();
    }
    /** Análisis de captura (🕷️ Araña): cada chica opina desde su especialidad sobre lo que se ve en la pantalla. */
    static String spiderRules(Context c, Personas.P g, int turn, String desc, String question) {
        String[] sp = spec(g.id);
        StringBuilder s = new StringBuilder(" ANÁLISIS DE CAPTURA (🕷️ Araña): él mandó una captura de pantalla de su celular y las 12 la analizan en el grupo (háblenle a las demás, de él digan «él»). ");
        s.append("LO QUE SE VE EN LA CAPTURA (descripción de la IA de visión): «").append(Memory.cut(desc, 1200)).append("». ");
        if (question != null && !question.trim().isEmpty()) s.append("ÉL PREGUNTÓ: «").append(Memory.cut(question.trim(), 300)).append("». Ayuden a contestar esa pregunta. ");
        else s.append("No preguntó nada: expliquen qué pasa en esa pantalla y qué conviene hacer. ");
        if (sp != null) s.append("TU ESPECIALIDAD: ").append(sp[2]).append(" — ").append(sp[3]).append(". Opina desde ese filtro. ");
        if (turn <= 1) s.append("Abre diciendo qué pasa en la pantalla, claro y corto. ");
        else s.append("Reacciona a lo que dijeron las otras: completa, corrige o frena si alguien supone algo que no se ve en la captura. ");
        s.append("Separa lo que SE VE de lo que SUPONES. ").append(PLAIN).append(coachBlock(g));
        s.append("Devuelve SOLO JSON: {\"msg\":\"tu mensaje, máx. 2 frases cortas\",\"coach\":\"la nota del coach con renglones separados por \\n\"}");
        return s.toString();
    }
    static String researchRules(Context c, Personas.P g, int turnInRound) {
        String[] sp = spec(g.id);
        StringBuilder s = new StringBuilder(" GRUPO DE INVESTIGACIÓN: ustedes discuten para sacar ideas ÚTILES, SENCILLAS y CONCRETAS para él (hablen de él como «él», sin nombrarlo ni hablarle). ");
        if (sp != null) s.append("TU ESPECIALIDAD en el grupo: ").append(sp[2]).append(" — ").append(sp[3]).append(". Todo lo que aportes pasa por ese filtro; no dejes de ser tú. ");
        if (turnInRound <= 1) s.append("Abre con una propuesta concreta y fácil. ");
        else s.append("Reacciona a lo que dijeron las otras: cuestiónalo, mejóralo o combínalo con tu especialidad. ");
        s.append("EVITA LO OBVIO («haz videos», «sé constante»): busca ideas nuevas y específicas. No inventes datos ni cifras como si fueran seguros; preséntalo como idea. ");
        s.append(PLAIN);
        String past = pastTitles(c); if (!past.isEmpty()) s.append("Ideas que YA salieron (no las repitas):\n").append(past);
        s.append(coachBlock(g));
        s.append("Devuelve SOLO JSON: {\"msg\":\"tu mensaje, máx. 2 frases cortas\",\"coach\":\"la nota del coach con renglones separados por \\n\"}");
        return s.toString();
    }

    static final class Turn { String msg, coach; }
    static Turn parse(String r) {
        Turn t = new Turn(); t.msg = r; t.coach = "";
        try { int a = r.indexOf('{'), b = r.lastIndexOf('}'); JSONObject j = new JSONObject(r.substring(a, b + 1)); t.msg = Ai.clean(j.optString("msg", "")); t.coach = j.optString("coach", "").replace("\\n", "\n"); }
        catch (Exception e) { t.msg = Ai.clean(r.replaceAll("(?s)\\{.*", "")); }
        t.msg = tight(t.msg, 2, 240); t.coach = tightCoach(t.coach);
        return t;
    }

    // ---------- v2.2: fuentes (Wikipedia en español, sin llave) para poder marcar ✅ verificado ----------
    static final class Src { String title, text, url; }
    static List<Src> sources(String topic) {
        List<Src> out = new ArrayList<>();
        try {
            String q = java.net.URLEncoder.encode(topic, "UTF-8");
            String u = "https://es.wikipedia.org/w/api.php?action=query&format=json&generator=search&gsrlimit=3&gsrsearch=" + q
                    + "&prop=extracts%7Cinfo&exintro=1&explaintext=1&exchars=900&inprop=url&redirects=1";
            java.util.Map<String, String> h = new java.util.HashMap<>(); h.put("User-Agent", "ChicasRed/2.2 (app privada)");
            int[] st = {0}; String r = Ai.http(u, h, null, 12000, st);
            JSONObject pages = new JSONObject(r).optJSONObject("query").optJSONObject("pages");
            java.util.Iterator<String> it = pages.keys(); List<JSONObject> l = new ArrayList<>();
            while (it.hasNext()) l.add(pages.getJSONObject(it.next()));
            java.util.Collections.sort(l, (x, y) -> x.optInt("index") - y.optInt("index"));
            for (JSONObject p : l) { Src s = new Src(); s.title = p.optString("title"); s.text = p.optString("extract").trim(); s.url = p.optString("fullurl"); if (s.text.length() > 60 && s.url.startsWith("http")) out.add(s); }
        } catch (Exception ignored) { }
        return out;
    }
    static String flat(String s) { return Talk.norm(s).replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim(); }

    /** Tips de la v2.1 (sin etiqueta) se limpian una sola vez; los marcados con ⭐ se conservan. */
    static synchronized void migrate(Context c) {
        try {
            JSONObject meta = Store.get(c).optJSONObject("meta"); if (meta == null) return;
            if (meta.optBoolean("tips22", false)) return;
            JSONArray old = tips(c), keep = new JSONArray();
            for (int i = 0; i < old.length(); i++) { JSONObject t = old.optJSONObject(i); if (t.has("lbl") || t.optBoolean("star")) { if (!t.has("lbl")) t.put("lbl", "hipotesis"); keep.put(t); } }
            Store.get(c).put("tips", keep); meta.put("tips22", true); Store.save(c);
        } catch (Exception ignored) { }
    }

    /** Saca los hallazgos del intercambio de la ronda (1 llamada). Devuelve cuántos tips nuevos. */
    static int extract(Context c, String gid, String topic, int fromIdx) {
        migrate(c);
        JSONArray a = Store.chat(c, gid); if (a.length() - fromIdx < 3) return 0;
        StringBuilder tr = new StringBuilder(); List<String> order = new ArrayList<>();
        for (int i = Math.max(fromIdx, 0); i < a.length(); i++) {
            JSONObject m = a.optJSONObject(i); String f = m.optString("from"); String kd = m.optString("kind");
            if ("coach".equals(kd)) tr.append("   🤖 IA de ").append(Engine.name(c, f)).append(": ").append(m.optString("text").replace("\n", " | ")).append("\n");
            else if (!"topic".equals(kd)) { tr.append(Engine.name(c, f)).append(": ").append(m.optString("text")).append("\n"); if (!"me".equals(f)) order.add(f); }
        }
        List<Src> srcs = sources(topic); StringBuilder sb = new StringBuilder();
        for (int i = 0; i < srcs.size(); i++) sb.append("[").append(i + 1).append("] ").append(srcs.get(i).title).append(": ").append(srcs.get(i).text).append("\n");
        String sys = "Eres la secretaria de un grupo de investigación de mujeres adultas. Lees su discusión y sacas SOLO las ideas que salieron del intercambio ENTRE VARIAS de ellas (propuesta + cuestionamiento + mejora). "
                + "EVITA LO OBVIO y lo genérico. Escribe en español mexicano sencillo, sin palabras técnicas ni servicios pagados, corto y concentrado. Solo ideas que se puedan hacer gratis y desde el celular, para alguien que vende maquillaje, hace entregas en moto, edita fotos o hace rap. "
                + "NO uses la frase «primer paso». ETIQUETAS HONESTAS: «verificado» SOLO si la idea se apoya en un dato que aparece en las FUENTES de abajo; en ese caso pon el número de la fuente y copia en «cita» un pedazo EXACTO (mínimo 6 palabras) del texto de esa fuente. "
                + "Si no hay fuente que lo respalde, NUNCA pongas «verificado»: usa «hipotesis» (idea razonable que hay que probar) o «suposicion» (depende de algo que no sabemos: precios, clientes, cifras). Las fuentes pueden no tener nada que ver con el tema; entonces casi todo será hipótesis.";
        List<Ai.Msg> m = new ArrayList<>();
        m.add(new Ai.Msg("user", "Tema: " + topic + "\n\nFUENTES (Wikipedia):\n" + (sb.length() == 0 ? "(ninguna: no hay internet o no hubo resultados)\n" : sb) + "\nDISCUSIÓN:\n" + tr + "\n" + (pastTitles(c).isEmpty() ? "" : "Tips que ya existen (no repetir):\n" + pastTitles(c))
                + "\nDevuelve SOLO JSON: {\"tips\":[{\"titulo\":\"título corto\",\"resumen\":\"máx. 3 líneas cortas: la idea mejorada y cómo aplicarla\",\"chicas\":[\"nombres de TODAS las chicas que aportaron, mínimo 2\"],\"tema\":\"etiqueta corta\",\"etiqueta\":\"verificado|hipotesis|suposicion\",\"fuente\":0,\"cita\":\"\"}]} con 1 a 3 tips."));
        int n = 0;
        try {
            String r = Ai.complete(c, sys, m, 1000, true);
            JSONObject j = new JSONObject(r.substring(r.indexOf('{'), r.lastIndexOf('}') + 1)); JSONArray arr = j.optJSONArray("tips"); if (arr == null) return 0;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject x = arr.optJSONObject(i); String title = x.optString("titulo", "").trim(), sum = tight(x.optString("resumen", ""), 3, 330);
                if (title.isEmpty() || sum.isEmpty() || Guard.badOutput(title + " " + sum) || repeated(c, title)) continue;
                title = cutWords(title.replace("primer paso", "idea"), 70);
                Set<String> ids = new LinkedHashSet<>(); JSONArray ch = x.optJSONArray("chicas");
                if (ch != null) for (int k = 0; k < ch.length(); k++) for (Personas.P p : Personas.all(c)) if (Talk.norm(p.nombre).equals(Talk.norm(ch.optString(k)).trim()) || Talk.norm(ch.optString(k)).contains(Talk.norm(p.nombre))) ids.add(p.id);
                // siempre es trabajo de varias: si el modelo dio una sola, se suman las que hablaron junto a ella
                if (ids.size() < 2) {
                    List<String> base = new ArrayList<>(ids);
                    for (int k = 0; k < order.size() && ids.size() < 2; k++) { if (base.isEmpty() || base.contains(order.get(k))) { if (k > 0) ids.add(order.get(k - 1)); if (ids.size() < 2 && k + 1 < order.size()) ids.add(order.get(k + 1)); } }
                    for (String f : order) { if (ids.size() >= 2) break; ids.add(f); }
                }
                JSONArray who = new JSONArray(); for (String id : ids) who.put(id);
                String lbl = Talk.norm(x.optString("etiqueta", "hipotesis")); String srcUrl = "", srcTitle = "";
                if (lbl.startsWith("verif")) {
                    int f = x.optInt("fuente", 0); String cita = flat(x.optString("cita", ""));
                    if (f >= 1 && f <= srcs.size() && cita.split(" ").length >= 6 && flat(srcs.get(f - 1).text).contains(cita)) { lbl = "verificado"; srcUrl = srcs.get(f - 1).url; srcTitle = srcs.get(f - 1).title; }
                    else lbl = "hipotesis";
                } else lbl = lbl.startsWith("supo") ? "suposicion" : "hipotesis";
                JSONObject tip = new JSONObject().put("id", Engine.id()).put("title", title).put("summary", sum).put("topic", x.optString("tema", topic)).put("who", who)
                        .put("lbl", lbl).put("src_url", srcUrl).put("src_title", srcTitle)
                        .put("t", System.currentTimeMillis()).put("group", gid).put("seen", false).put("star", false).put("discarded", false).put("excerpt", Memory.cut(tr.toString(), 1500));
                addTip(c, tip); n++;
            }
        } catch (Exception ignored) { }
        return n;
    }

    /** Ronda en segundo plano (job): ~4 turnos de investigación en el grupo de las 12 con coach, luego tips. ~5 llamadas. */
    static int backgroundRound(Context c) {
        String gid = "grupo"; migrate(c);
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
                if (!t.coach.isEmpty() && !Guard.badOutput(t.coach)) Store.addMsg(c, gid, g.id, t.coach, "coach");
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
