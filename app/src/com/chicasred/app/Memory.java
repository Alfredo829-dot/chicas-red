package com.chicasred.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Memoria compacta por chica (en el cel): resumen de lo que sabe de Alfredo, de DMs y grupos. 1 llamada cada ~8 mensajes nuevos. */
final class Memory {
    /** Últimas líneas de los grupos donde está la chica (máx. 8), para que lo del grupo pase al privado. */
    static String recentGroups(Context c, String girl) {
        List<String> ids = new ArrayList<>(); ids.add("grupo");
        JSONObject gs = Store.obj(c, "groups"); for (Iterator<String> it = gs.keys(); it.hasNext(); ) { String id = it.next(); if (Store.members(c, id).contains(girl)) ids.add(id); }
        List<JSONObject> all = new ArrayList<>();
        for (String id : ids) { JSONArray a = Store.chat(c, id); for (int i = Math.max(0, a.length() - 6); i < a.length(); i++) { JSONObject m = a.optJSONObject(i); try { all.add(new JSONObject(m.toString()).put("g", Store.groupName(c, id))); } catch (Exception ignored) { } } }
        all.sort((x, y) -> Long.compare(x.optLong("t"), y.optLong("t")));
        StringBuilder s = new StringBuilder();
        for (int i = Math.max(0, all.size() - 8); i < all.size(); i++) { JSONObject m = all.get(i); s.append("[").append(m.optString("g")).append("] ").append(Engine.name(c, m.optString("from"))).append(": ").append(cut(m.optString("text"), 160)).append("\n"); }
        return s.toString().trim();
    }
    static String cut(String s, int n) { return s.length() > n ? s.substring(0, n) + "…" : s; }

    /** Actualiza la memoria de una chica si ya juntó suficientes mensajes nuevos. Llamar en hilo. */
    static void maybeUpdate(Context c, String girl, boolean force) {
        int pend = Store.memPending(c, girl); if (pend < (force ? 3 : Cfg.MEM_EVERY)) return;
        Personas.P g = Personas.get(c, girl); if (g == null) return;
        String me = new Prefs(c).me();
        StringBuilder ctx = new StringBuilder("MEMORIA ACTUAL:\n").append(Store.mem(c, girl).isEmpty() ? "(vacía)" : Store.mem(c, girl));
        ctx.append("\n\nCHAT PRIVADO RECIENTE:\n"); JSONArray a = Store.chat(c, girl);
        for (int i = Math.max(0, a.length() - 14); i < a.length(); i++) { JSONObject m = a.optJSONObject(i); ctx.append(Engine.name(c, m.optString("from"))).append(": ").append(cut(m.optString("text"), 220)).append("\n"); }
        String gr = recentGroups(c, girl); if (!gr.isEmpty()) ctx.append("\nGRUPOS RECIENTES:\n").append(gr);
        ctx.append("\n\nReescribe la MEMORIA de ").append(g.nombre).append(" sobre ").append(me).append(" en máximo 8 viñetas cortas (máx. 600 caracteres en total): datos de él, gustos, planes, lo que prometió, chismes del grupo, cómo se siente ella con él. Primera persona de ella (\"me dijo que…\"). Solo las viñetas.");
        List<Ai.Msg> m = new ArrayList<>(); m.add(new Ai.Msg("user", ctx.toString()));
        try {
            String r = Ai.complete(c, "Eres el cuaderno de memoria privado de " + g.nombre + ", una mujer adulta de " + g.edad + ". Resumes en español, compacto, sin inventar. Nada de menores.", m, 350, false);
            if (!Guard.badOutput(r)) Store.setMem(c, girl, cut(r.trim(), 700));
        } catch (Exception ignored) { }
    }
}
