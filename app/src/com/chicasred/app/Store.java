package com.chicasred.app;

import android.content.Context;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Todo el estado en files/estado.json: publicaciones, historias, chats, grupos, memoria por chica,
 * relaciones, afinidad, regalos, seguidores y actividad. Las fotos de Alfredo van en files/photos/.
 * v2.7.1: el estado se guarda CIFRADO (prefijo CR1:, AES-GCM con clave del Android Keystore, igual
 * que las llaves), con respaldo estado.json.bak y escritura atómica verificada. Un estado.json en
 * texto plano de v2.7.0 o anterior se migra solo al primer arranque. Si el archivo principal se
 * corrompe, se restaura el .bak; si ambos fallan, se apartan como estado-corrupto-*.json en vez de
 * sobrescribirlos. OJO: exportar respaldo sigue saliendo en JSON legible (es para el usuario) y las
 * fotos de files/photos/ siguen como archivos normales dentro del almacenamiento privado de la app.
 */
final class Store {
    private static JSONObject st; private static File file;
    private static final String MAGIC = "CR1:";

    private static byte[] readAll(File f) throws Exception {
        byte[] b = new byte[(int) f.length()];
        try (FileInputStream in = new FileInputStream(f)) { int o = 0, n; while (o < b.length && (n = in.read(b, o, b.length - o)) > 0) o += n; if (o != b.length) throw new java.io.IOException("lectura corta"); }
        return b;
    }
    private static JSONObject readState(File f) throws Exception {
        String s = new String(readAll(f), StandardCharsets.UTF_8);
        if (s.startsWith(MAGIC)) {
            byte[] enc = Base64.decode(s.substring(MAGIC.length()).trim(), Base64.NO_WRAP);
            return new JSONObject(new String(Prefs.decBytes(enc), StandardCharsets.UTF_8));
        }
        return new JSONObject(s); // legado v2.7.0: texto plano, se migra al guardar
    }
    private static boolean isEncrypted(File f) {
        try { byte[] b = readAll(f); return b.length > MAGIC.length() && MAGIC.equals(new String(b, 0, MAGIC.length(), StandardCharsets.UTF_8)); }
        catch (Exception e) { return false; }
    }
    private static void writeSync(File f, byte[] b) throws Exception {
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(b); o.flush(); o.getFD().sync(); }
    }
    private static void copySync(File src, File dst) throws Exception { writeSync(dst, readAll(src)); }
    /** renameTo verificado; si el sistema de archivos lo rechaza, copia y borra el origen. */
    private static void replaceFile(File src, File dst) throws Exception {
        if (src.renameTo(dst)) return;
        copySync(src, dst);
        if (!src.delete()) src.deleteOnExit();
    }
    private static void quarantine(File f) {
        if (f == null || !f.exists()) return;
        File q = new File(f.getParentFile(), "estado-corrupto-" + System.currentTimeMillis() + ".json");
        try { replaceFile(f, q); } catch (Exception ignored) { }
    }

    static synchronized JSONObject get(Context c) {
        if (st != null) return st;
        file = new File(c.getFilesDir(), "estado.json");
        File bak = new File(file.getPath() + ".bak");
        boolean migrate = false, recovered = false;
        if (file.exists()) {
            try { st = readState(file); migrate = !isEncrypted(file); }
            catch (Exception mainErr) {
                try { st = readState(bak); recovered = true; quarantine(file); }
                catch (Exception bakErr) { quarantine(file); quarantine(bak); }
            }
        } else if (bak.exists()) {
            try { st = readState(bak); recovered = true; } catch (Exception ignored) { quarantine(bak); }
        }
        if (st == null) st = new JSONObject();
        ensure();
        // Sin respaldar el archivo anterior: en migración es texto plano y en recuperación ya se apartó el corrupto.
        if (migrate || recovered) saveInternal(false);
        return st;
    }
    private static void ensure() {
        try {
            for (String k : new String[]{"posts", "stories", "group", "activity", "follows", "tips"}) if (!st.has(k)) st.put(k, new JSONArray());
            for (String k : new String[]{"chats", "groups", "mem", "memN", "relPair", "relMe", "aff", "gifts", "unread", "budget", "meta"}) if (!st.has(k)) st.put(k, new JSONObject());
            if (!st.has("lastGen")) st.put("lastGen", 0L);
            if (!st.has("crowd")) st.put("crowd", 0);
        } catch (Exception ignored) { }
    }
    static synchronized void save(Context c) { get(c); saveInternal(true); }
    private static synchronized void saveInternal(boolean backupCurrent) {
        if (file == null || st == null) return;
        try {
            byte[] plain = st.toString().getBytes(StandardCharsets.UTF_8);
            String payload = MAGIC + Base64.encodeToString(Prefs.encBytes(plain), Base64.NO_WRAP);
            File tmp = new File(file.getPath() + ".tmp");
            writeSync(tmp, payload.getBytes(StandardCharsets.UTF_8));
            if (backupCurrent && file.exists()) {
                File bakTmp = new File(file.getPath() + ".bak.tmp");
                copySync(file, bakTmp);
                replaceFile(bakTmp, new File(file.getPath() + ".bak"));
            }
            replaceFile(tmp, file);
        } catch (Exception ignored) {
            // Si cifrar o escribir falla, se conserva el estado anterior: nunca se degrada a texto plano.
        }
    }
    static synchronized void replace(Context c, JSONObject n) { get(c); st = n; ensure(); save(c); }
    static JSONArray posts(Context c) { return get(c).optJSONArray("posts"); }
    static JSONArray stories(Context c) { return get(c).optJSONArray("stories"); }
    static JSONArray group(Context c) { return get(c).optJSONArray("group"); }
    static JSONArray tips(Context c) { return get(c).optJSONArray("tips"); }
    static JSONObject obj(Context c, String k) { return get(c).optJSONObject(k); }

    // ---------- chats (1:1 por id de chica, grupos por id "grupo" o "g_xxx") ----------
    static synchronized JSONArray chat(Context c, String id) {
        if ("grupo".equals(id)) return group(c);
        if (id.startsWith("g_")) { JSONObject g = obj(c, "groups").optJSONObject(id); return g == null ? new JSONArray() : g.optJSONArray("msgs"); }
        JSONObject ch = obj(c, "chats");
        JSONArray a = ch.optJSONArray(id); if (a == null) { a = new JSONArray(); try { ch.put(id, a); } catch (Exception ignored) { } }
        return a;
    }
    static JSONObject msg(String from, String text) {
        JSONObject m = new JSONObject(); try { m.put("from", from).put("text", text).put("t", System.currentTimeMillis()); } catch (Exception ignored) { } return m;
    }
    /** Miembros del chat: 1:1 → [id]; "grupo" → las 12; g_ → los elegidos. */
    static List<String> members(Context c, String id) {
        List<String> l = new ArrayList<>();
        if ("grupo".equals(id)) { for (Personas.P p : Personas.all(c)) l.add(p.id); return l; }
        if (id.startsWith("g_")) { JSONObject g = obj(c, "groups").optJSONObject(id); JSONArray m = g == null ? null : g.optJSONArray("members"); if (m != null) for (int i = 0; i < m.length(); i++) l.add(m.optString(i)); return l; }
        l.add(id); return l;
    }
    static String groupName(Context c, String id) {
        if ("grupo".equals(id)) return "Las 12 💜";
        JSONObject g = obj(c, "groups").optJSONObject(id); return g == null ? "Grupo" : g.optString("name", "Grupo");
    }
    static synchronized String newGroup(Context c, String name, List<String> members) {
        String id = "g_" + Engine.id();
        try { JSONArray m = new JSONArray(); for (String s : members) m.put(s); obj(c, "groups").put(id, new JSONObject().put("name", name).put("members", m).put("msgs", new JSONArray()).put("t", System.currentTimeMillis())); } catch (Exception ignored) { }
        save(c); return id;
    }
    static synchronized void addMsg(Context c, String chatId, String from, String text, String kind) {
        JSONObject m = msg(from, text); try { if (kind != null) m.put("kind", kind); } catch (Exception ignored) { }
        chat(c, chatId).put(m);
        try { obj(c, "meta").put("last_" + chatId, System.currentTimeMillis()); } catch (Exception ignored) { }
        if (!"me".equals(from)) memTick(c, chatId, from);
        save(c);
    }
    static long lastAt(Context c, String chatId) { JSONArray a = chat(c, chatId); return a.length() == 0 ? 0 : a.optJSONObject(a.length() - 1).optLong("t"); }
    static int unread(Context c, String chatId) { return obj(c, "unread").optInt(chatId, 0); }
    static synchronized void setUnread(Context c, String chatId, int n) { try { obj(c, "unread").put(chatId, n); } catch (Exception ignored) { } save(c); }
    static int totalUnread(Context c) { JSONObject u = obj(c, "unread"); int n = 0; for (java.util.Iterator<String> it = u.keys(); it.hasNext(); ) n += u.optInt(it.next()); return n; }

    // ---------- memoria compacta por chica ----------
    static String mem(Context c, String girl) { return obj(c, "mem").optString(girl, ""); }
    static synchronized void setMem(Context c, String girl, String text) { try { obj(c, "mem").put(girl, text); obj(c, "memN").put(girl, 0); } catch (Exception ignored) { } save(c); }
    static int memPending(Context c, String girl) { return obj(c, "memN").optInt(girl, 0); }
    private static void memTick(Context c, String chatId, String from) {
        try { for (String g : members(c, chatId)) obj(c, "memN").put(g, obj(c, "memN").optInt(g, 0) + 1); } catch (Exception ignored) { }
    }

    // ---------- relaciones, afinidad, regalos, seguidores ----------
    static String pairKey(String a, String b) { return a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a; }
    static String relPair(Context c, String a, String b) { return obj(c, "relPair").optString(pairKey(a, b), ""); }
    static synchronized void setRelPair(Context c, String a, String b, String r) { try { if (r == null || r.isEmpty()) obj(c, "relPair").remove(pairKey(a, b)); else obj(c, "relPair").put(pairKey(a, b), r); } catch (Exception ignored) { } save(c); }
    static String relMe(Context c, String g) { return obj(c, "relMe").optString(g, ""); }
    static synchronized void setRelMe(Context c, String g, String r) { try { if (r == null || r.isEmpty()) obj(c, "relMe").remove(g); else obj(c, "relMe").put(g, r); } catch (Exception ignored) { } save(c); }
    static int aff(Context c, String g) { return obj(c, "aff").optInt(g, 10); }
    static synchronized void addAff(Context c, String g, int n) { try { obj(c, "aff").put(g, Math.max(0, Math.min(100, aff(c, g) + n))); } catch (Exception ignored) { } save(c); }
    static JSONArray gifts(Context c, String g) { JSONArray a = obj(c, "gifts").optJSONArray(g); if (a == null) { a = new JSONArray(); try { obj(c, "gifts").put(g, a); } catch (Exception ignored) { } } return a; }
    static boolean follows(Context c, String g) { JSONArray f = get(c).optJSONArray("follows"); for (int i = 0; i < f.length(); i++) if (g.equals(f.optString(i))) return true; return false; }
    static synchronized boolean follow(Context c, String g) { if (follows(c, g)) return false; get(c).optJSONArray("follows").put(g); activity(c, "follow", g, "empezó a seguirte", null); return true; }
    static int followers(Context c) { return get(c).optJSONArray("follows").length() + get(c).optInt("crowd", 0); }
    static synchronized void addCrowd(Context c, int n) { try { get(c).put("crowd", Math.max(0, get(c).optInt("crowd", 0) + n)); } catch (Exception ignored) { } }

    // ---------- actividad (❤️) ----------
    static synchronized void activity(Context c, String type, String who, String text, String postId) {
        JSONArray a = get(c).optJSONArray("activity"); JSONArray n = new JSONArray();
        try { JSONObject x = new JSONObject().put("type", type).put("who", who).put("text", text).put("t", System.currentTimeMillis()); if (postId != null) x.put("post", postId); n.put(x); } catch (Exception ignored) { }
        for (int i = 0; i < a.length() && n.length() < 80; i++) n.put(a.opt(i));
        try { get(c).put("activity", n); get(c).put("actUnread", get(c).optInt("actUnread", 0) + 1); } catch (Exception ignored) { }
    }

    // ---------- presupuesto diario de llamadas automáticas (cuida la cuota gratis) ----------
    static synchronized boolean spend(Context c, int n) {
        JSONObject b = obj(c, "budget"); int day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
        try { if (b.optInt("day") != day) { b.put("day", day); b.put("n", 0); b.put("dm", 0); }
            if (b.optInt("n") + n > Cfg.DAILY_AUTO_CALLS) return false; b.put("n", b.optInt("n") + n); } catch (Exception ignored) { }
        return true;
    }
    static synchronized int dmFirstToday(Context c) { JSONObject b = obj(c, "budget"); return b.optInt("day") == Calendar.getInstance().get(Calendar.DAY_OF_YEAR) ? b.optInt("dm") : 0; }
    static synchronized void dmFirstInc(Context c) { try { spend(c, 0); JSONObject b = obj(c, "budget"); b.put("dm", b.optInt("dm") + 1); } catch (Exception ignored) { } }

    // ---------- posts ----------
    static synchronized JSONObject findPost(Context c, String id) {
        JSONArray a = posts(c); for (int i = 0; i < a.length(); i++) { JSONObject p = a.optJSONObject(i); if (p != null && id.equals(p.optString("id"))) return p; } return null;
    }
    static synchronized void addPost(Context c, JSONObject p) {
        JSONArray a = posts(c); JSONArray n = new JSONArray(); n.put(p);
        for (int i = 0; i < a.length() && n.length() < Cfg.MAX_POSTS; i++) n.put(a.opt(i));
        try { get(c).put("posts", n); } catch (Exception ignored) { }
        save(c);
    }
    static boolean liked(JSONObject post, String who) { JSONArray l = post.optJSONArray("likes"); if (l == null) return false; for (int i = 0; i < l.length(); i++) if (who.equals(l.optString(i))) return true; return false; }
    static synchronized void like(JSONObject post, String who, boolean on) {
        JSONArray l = post.optJSONArray("likes"); if (l == null) return; boolean has = liked(post, who);
        if (on && !has) l.put(who);
        if (!on && has) for (int i = 0; i < l.length(); i++) if (who.equals(l.optString(i))) { l.remove(i); break; }
    }
    static int likeCount(JSONObject p) { return p.optJSONArray("likes").length() + p.optInt("crowdLikes", 0); }
    static synchronized void addStory(Context c, String who, String text) {
        JSONArray a = stories(c); JSONArray n = new JSONArray();
        long now = System.currentTimeMillis();
        try { n.put(new JSONObject().put("who", who).put("text", text).put("t", now)); } catch (Exception ignored) { }
        for (int i = 0; i < a.length() && n.length() < 24; i++) { JSONObject s = a.optJSONObject(i); if (s != null && now - s.optLong("t") < 24 * 3600_000L) n.put(s); }
        try { get(c).put("stories", n); } catch (Exception ignored) { }
        save(c);
    }
    static File photoDir(Context c) { File d = new File(c.getFilesDir(), "photos"); d.mkdirs(); return d; }
}
