package com.chicasred.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/** Todo el estado en files/estado.json: publicaciones, historias, chats privados y grupo. */
final class Store {
    private static JSONObject st; private static File file;
    static synchronized JSONObject get(Context c) {
        if (st != null) return st;
        file = new File(c.getFilesDir(), "estado.json");
        try { if (file.exists()) { byte[] b = new byte[(int) file.length()]; try (FileInputStream in = new FileInputStream(file)) { int o = 0, n; while (o < b.length && (n = in.read(b, o, b.length - o)) > 0) o += n; } st = new JSONObject(new String(b, StandardCharsets.UTF_8)); } } catch (Exception ignored) { }
        if (st == null) st = new JSONObject();
        try { for (String k : new String[]{"posts", "stories", "group"}) if (!st.has(k)) st.put(k, new JSONArray()); if (!st.has("chats")) st.put("chats", new JSONObject()); if (!st.has("lastGen")) st.put("lastGen", 0L); } catch (Exception ignored) { }
        return st;
    }
    static synchronized void save(Context c) {
        get(c);
        try { File tmp = new File(file.getPath() + ".tmp"); try (FileOutputStream o = new FileOutputStream(tmp)) { o.write(st.toString().getBytes(StandardCharsets.UTF_8)); } tmp.renameTo(file); } catch (Exception ignored) { }
    }
    static synchronized void replace(Context c, JSONObject n) { st = n; get(c); save(c); }
    static JSONArray posts(Context c) { return get(c).optJSONArray("posts"); }
    static JSONArray stories(Context c) { return get(c).optJSONArray("stories"); }
    static JSONArray group(Context c) { return get(c).optJSONArray("group"); }
    static synchronized JSONArray chat(Context c, String id) {
        JSONObject ch = get(c).optJSONObject("chats");
        JSONArray a = ch.optJSONArray(id); if (a == null) { a = new JSONArray(); try { ch.put(id, a); } catch (Exception ignored) { } }
        return a;
    }
    static JSONObject msg(String from, String text) {
        JSONObject m = new JSONObject(); try { m.put("from", from).put("text", text).put("t", System.currentTimeMillis()); } catch (Exception ignored) { } return m;
    }
    static synchronized JSONObject findPost(Context c, String id) {
        JSONArray a = posts(c); for (int i = 0; i < a.length(); i++) { JSONObject p = a.optJSONObject(i); if (p != null && id.equals(p.optString("id"))) return p; } return null;
    }
    static synchronized void addPost(Context c, JSONObject p) {
        JSONArray a = posts(c); JSONArray n = new JSONArray(); n.put(p);
        for (int i = 0; i < a.length() && n.length() < Cfg.MAX_POSTS; i++) n.put(a.opt(i));
        try { get(c).put("posts", n); } catch (Exception ignored) { }
        save(c);
    }
    static synchronized void addStory(Context c, String who, String text) {
        JSONArray a = stories(c); JSONArray n = new JSONArray();
        long now = System.currentTimeMillis();
        try { n.put(new JSONObject().put("who", who).put("text", text).put("t", now)); } catch (Exception ignored) { }
        for (int i = 0; i < a.length() && n.length() < 24; i++) { JSONObject s = a.optJSONObject(i); if (s != null && now - s.optLong("t") < 24 * 3600_000L) n.put(s); }
        try { get(c).put("stories", n); } catch (Exception ignored) { }
        save(c);
    }
}
