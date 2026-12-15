package com.chicasred.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Cerebro: Groq (hasta 3 llaves, rotan) → Gemini (hasta 3 llaves, rotan) → Pollinations sin llave. */
final class Ai {
    static final class Msg { final String role, text; Msg(String r, String t) { role = r; text = t; } }
    static final class Err extends Exception { final int status; Err(int s, String m) { super(m); status = s; } }

    static final String GROQ = "https://api.groq.com/openai/v1/chat/completions";
    static final String GEM = "https://generativelanguage.googleapis.com/v1beta";
    static final String POLLI = "https://text.pollinations.ai/openai";
    static final String[] GROQ_MODELS = {"openai/gpt-oss-120b", "qwen/qwen3.8-27b", "qwen/qwen3-32b", "openai/gpt-oss-20b", "moonshotai/kimi-k2-instruct-0905"};
    static final String[] GROQ_ADULT = {"qwen/qwen3.8-27b", "qwen/qwen3-32b", "moonshotai/kimi-k2-instruct-0905", "openai/gpt-oss-120b", "openai/gpt-oss-20b"};
    static final String[] GEM_MODELS = {"gemini-3.6-flash", "gemini-3.5-flash-lite", "gemini-2.5-flash"};

    private static final Map<String, Long> cool = new HashMap<>();
    private static final Map<String, Integer> rr = new HashMap<>();
    static synchronized boolean cooling(String id) { Long u = cool.get(id); return u != null && u > System.currentTimeMillis(); }
    static synchronized void cool(String id, long ms) { cool.put(id, System.currentTimeMillis() + ms); }
    /** Orden de llaves empezando por la siguiente en turno (rotación). */
    static synchronized List<String> order(String prov, List<String> keys) {
        List<String> o = new ArrayList<>(); if (keys.isEmpty()) return o;
        int s = rr.containsKey(prov) ? rr.get(prov) : 0; rr.put(prov, (s + 1) % keys.size());
        for (int i = 0; i < keys.size(); i++) o.add(keys.get((s + i) % keys.size()));
        return o;
    }
    static String sha(String s) { return Integer.toHexString(s.hashCode()); }

    static String http(String url, Map<String, String> h, String body, int timeout, int[] st) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod(body == null ? "GET" : "POST"); c.setConnectTimeout(Math.max(1000, Math.min(12000, timeout))); c.setReadTimeout(Math.max(1000, timeout));
        c.setRequestProperty("User-Agent", "ChicasRed/2.0 (Android)");
        for (Map.Entry<String, String> e : h.entrySet()) c.setRequestProperty(e.getKey(), e.getValue());
        if (body != null) { c.setDoOutput(true); c.setRequestProperty("Content-Type", "application/json"); try (OutputStream o = c.getOutputStream()) { o.write(body.getBytes(StandardCharsets.UTF_8)); } }
        st[0] = c.getResponseCode();
        InputStream in = st[0] >= 400 ? c.getErrorStream() : c.getInputStream();
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        if (in != null) { byte[] b = new byte[8192]; int n; while ((n = in.read(b)) > 0) bo.write(b, 0, n); in.close(); }
        c.disconnect(); return bo.toString("UTF-8");
    }

    static String clean(String t) {
        if (t == null) return "";
        t = t.replaceAll("(?s)<think>.*?</think>", "").replaceAll("(?s)<think>.*", "");
        t = t.replaceAll("(?m)^\\s*\\*[^*\\n]{1,80}\\*\\s*$", "").replaceAll("\\*\\*", "");
        t = t.replaceAll("^\\s*[\\p{L} ]{2,16}\\s*:\\s*", "");
        return t.trim();
    }

    private static String openai(String url, String key, String model, String sys, List<Msg> msgs, int max, boolean json, int timeoutMs) throws Err {
        try {
            JSONArray arr = new JSONArray().put(new JSONObject().put("role", "system").put("content", sys));
            for (Msg m : msgs) arr.put(new JSONObject().put("role", m.role).put("content", m.text));
            JSONObject b = new JSONObject().put("model", model).put("messages", arr).put("temperature", 1.0);
            boolean polli = url.equals(POLLI);
            if (!polli) { b.put("max_completion_tokens", max + (model.contains("qwen") || model.contains("gpt-oss") ? 700 : 0)); }
            if (polli) b.put("private", true);
            if (json && !polli) b.put("response_format", new JSONObject().put("type", "json_object"));
            if (model.contains("gpt-oss")) b.put("reasoning_effort", "low");
            if (model.contains("qwen")) b.put("reasoning_format", "hidden");
            Map<String, String> h = new HashMap<>(); if (key != null) h.put("Authorization", "Bearer " + key);
            int[] st = {0}; String r = http(url, h, b.toString(), timeoutMs, st);
            if (st[0] != 200) throw new Err(st[0], "HTTP " + st[0]);
            String t = new JSONObject(r).getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content", "");
            t = clean(t); if (t.isEmpty()) throw new Err(500, "vacío"); return t;
        } catch (Err e) { throw e; } catch (java.net.SocketTimeoutException e) { throw new Err(408, "tardó");
        } catch (Exception e) { throw new Err(0, "sin conexión"); }
    }
    private static String gemini(String key, String model, String sys, List<Msg> msgs, int max, boolean json, boolean adult, int timeoutMs) throws Err {
        try {
            JSONObject b = new JSONObject();
            b.put("systemInstruction", new JSONObject().put("parts", new JSONArray().put(new JSONObject().put("text", sys))));
            JSONArray cs = new JSONArray();
            for (Msg m : msgs) cs.put(new JSONObject().put("role", m.role.equals("assistant") ? "model" : "user").put("parts", new JSONArray().put(new JSONObject().put("text", m.text.isEmpty() ? "…" : m.text))));
            b.put("contents", cs);
            JSONArray ss = new JSONArray();
            for (String c : new String[]{"HARM_CATEGORY_HARASSMENT", "HARM_CATEGORY_HATE_SPEECH", "HARM_CATEGORY_SEXUALLY_EXPLICIT", "HARM_CATEGORY_DANGEROUS_CONTENT"})
                ss.put(new JSONObject().put("category", c).put("threshold", c.endsWith("DANGEROUS_CONTENT") ? "BLOCK_MEDIUM_AND_ABOVE" : (adult ? "BLOCK_NONE" : "BLOCK_ONLY_HIGH")));
            b.put("safetySettings", ss);
            JSONObject gc = new JSONObject().put("temperature", 1.0).put("maxOutputTokens", max + 800);
            if (json) gc.put("responseMimeType", "application/json");
            b.put("generationConfig", gc);
            Map<String, String> h = new HashMap<>(); h.put("x-goog-api-key", key);
            int[] st = {0}; String r = http(GEM + "/models/" + model + ":generateContent", h, b.toString(), timeoutMs, st);
            if (st[0] != 200) throw new Err(st[0], "HTTP " + st[0]);
            JSONArray parts = new JSONObject(r).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts");
            StringBuilder sb = new StringBuilder(); for (int i = 0; i < parts.length(); i++) if (!parts.getJSONObject(i).optBoolean("thought")) sb.append(parts.getJSONObject(i).optString("text"));
            String t = clean(sb.toString()); if (t.isEmpty()) throw new Err(500, "vacío"); return t;
        } catch (Err e) { throw e; } catch (java.net.SocketTimeoutException e) { throw new Err(408, "tardó");
        } catch (Exception e) { throw new Err(500, "respuesta rara"); }
    }
    static String last = "";
    private static long remaining(long deadline) { return deadline - System.currentTimeMillis(); }
    private static boolean canTry(long deadline, int attempts) { return attempts < Cfg.AI_MAX_ATTEMPTS && remaining(deadline) >= Cfg.AI_MIN_ATTEMPT_MS; }
    private static int attemptTimeout(long deadline) { return (int) Math.max(1000L, Math.min(30_000L, remaining(deadline))); }

    /**
     * Rota: cada llave de Groq × modelos, luego cada llave de Gemini × modelos, luego Pollinations.
     * Enfría llaves con 429/401. v2.7.1: deadline global (Cfg.AI_DEADLINE_MS) y tope de intentos,
     * para que un proveedor caído no convierta una respuesta en minutos de espera secuencial.
     * Si todos devuelven respuesta suave en modo +21, se entrega la primera suave guardada.
     */
    static String complete(Context ctx, String sys, List<Msg> msgs, int max, boolean json) throws Err {
        Prefs p = new Prefs(ctx); boolean adult = p.adult(); Err lastErr = null; String soft = null;
        long deadline = System.currentTimeMillis() + Cfg.AI_DEADLINE_MS; int attempts = 0;
        providers:
        {
            for (String k : order("groq", p.keys("groq"))) {
                if (cooling("k" + sha(k))) continue;
                for (String m : adult ? GROQ_ADULT : GROQ_MODELS) {
                    if (cooling("m" + sha(k) + m)) continue;
                    if (!canTry(deadline, attempts)) break providers;
                    attempts++;
                    try { String t = openai(GROQ, k, m, sys, msgs, max, json, attemptTimeout(deadline)); if (adult && !json && (Adult.refused(t) || Adult.cheesy(ctx, t))) { if (soft == null) soft = t; continue; } last = "Groq " + m; return t; }
                    catch (Err e) { lastErr = e;
                        if (e.status == 401 || e.status == 403) { cool("k" + sha(k), 10 * 60_000L); break; }
                        if (e.status == 429) { cool("m" + sha(k) + m, 60_000L); continue; }
                        if (e.status == 0) break; }
                }
            }
            for (String k : order("gemini", p.keys("gemini"))) {
                if (cooling("k" + sha(k))) continue;
                for (String m : GEM_MODELS) {
                    if (cooling("m" + sha(k) + m)) continue;
                    if (!canTry(deadline, attempts)) break providers;
                    attempts++;
                    try { String t = gemini(k, m, sys, msgs, max, json, adult, attemptTimeout(deadline)); if (adult && !json && (Adult.refused(t) || Adult.cheesy(ctx, t))) { if (soft == null) soft = t; continue; } last = "Gemini " + m; return t; }
                    catch (Err e) { lastErr = e;
                        if (e.status == 401 || e.status == 403 || e.status == 400) { cool("k" + sha(k), 10 * 60_000L); break; }
                        if (e.status == 429) { cool("m" + sha(k) + m, 60_000L); continue; }
                        if (e.status == 0) break; }
                }
            }
            if (!cooling("polli") && canTry(deadline, attempts)) {
                attempts++;
                try { String t = openai(POLLI, null, "openai", sys, msgs, max, false, attemptTimeout(deadline)); if (adult && !json && (Adult.refused(t) || Adult.cheesy(ctx, t))) { if (soft == null) soft = t; } else { last = "Pollinations"; return t; } }
                catch (Err e) { lastErr = e; if (e.status == 429 || e.status == 402) cool("polli", 60_000L); }
            }
        }
        if (soft != null) { last = "respuesta suave de todos los modelos"; return soft; }
        if (lastErr != null) throw lastErr;
        throw new Err(attempts == 0 ? -1 : 408, attempts == 0 ? "sin llaves" : "tardó demasiado");
    }

    static String testKey(String prov, String key) {
        try {
            int[] st = {0}; Map<String, String> h = new HashMap<>();
            if (prov.equals("gemini")) { h.put("x-goog-api-key", key); http(GEM + "/models?pageSize=5", h, null, 15000, st); }
            else { h.put("Authorization", "Bearer " + key); http("https://api.groq.com/openai/v1/models", h, null, 15000, st); }
            if (st[0] == 200) return null;
            if (st[0] == 401 || st[0] == 403 || st[0] == 400) return "llave inválida";
            if (st[0] == 429) return "topada por ahora (sí existe)";
            return "error " + st[0];
        } catch (Exception e) { return "sin internet"; }
    }

    static final String VISION_PROMPT = "Describe esta foto en español en 2 o 3 frases concretas: qué se ve, lugar, ropa, ambiente, colores, objetos, expresión, si hay texto. Si hay personas, NO adivines identidad ni edad exacta; si alguien parece menor de edad, dilo con la frase EXACTA 'POSIBLE MENOR'. Nada de juicios, solo lo que se ve.";
    static final String[] GROQ_VISION = {"qwen/qwen3.8-27b", "meta-llama/llama-4-scout-17b-16e-instruct"};
    /** Las chicas "ven" la foto: Groq visión → Gemini → Pollinations. Devuelve descripción o "" si nadie pudo. */
    static String vision(Context c, byte[] jpeg) { return vision(c, jpeg, VISION_PROMPT, 900, false); }
    /** geminiFirst: la Araña prueba primero Gemini (llaves rotando), luego Groq, luego Pollinations (sin llave). */
    static String vision(Context c, byte[] jpeg, String prompt, int maxTok, boolean geminiFirst) {
        Prefs p = new Prefs(c); String b64 = android.util.Base64.encodeToString(jpeg, android.util.Base64.NO_WRAP);
        long deadline = System.currentTimeMillis() + Cfg.AI_VISION_DEADLINE_MS;
        String t = geminiFirst ? visGemini(p, b64, prompt, maxTok, deadline) : visGroq(p, b64, prompt, maxTok, deadline);
        if (!t.isEmpty()) return t;
        t = geminiFirst ? visGroq(p, b64, prompt, maxTok, deadline) : visGemini(p, b64, prompt, maxTok, deadline);
        if (!t.isEmpty()) return t;
        if (!cooling("pollivis") && remaining(deadline) >= Cfg.AI_MIN_ATTEMPT_MS) { try { t = visionOpenai(POLLI, null, "openai", b64, prompt, maxTok, attemptTimeout(deadline)); if (!t.isEmpty()) { last = "Pollinations visión"; return t; } } catch (Err e) { cool("pollivis", 120_000L); } }
        return "";
    }
    private static String visGroq(Prefs p, String b64, String prompt, int maxTok, long deadline) {
        for (String k : order("groq", p.keys("groq"))) {
            if (cooling("k" + sha(k))) continue;
            for (String m : GROQ_VISION) {
                if (cooling("v" + sha(k) + m)) continue;
                if (remaining(deadline) < Cfg.AI_MIN_ATTEMPT_MS) return "";
                try { String t = visionOpenai(GROQ, k, m, b64, prompt, maxTok, attemptTimeout(deadline)); if (!t.isEmpty()) { last = "Groq visión " + m; return t; } }
                catch (Err e) { if (e.status == 401 || e.status == 403) { cool("k" + sha(k), 10 * 60_000L); break; } cool("v" + sha(k) + m, e.status == 429 ? 60_000L : 30 * 60_000L); }
            }
        }
        return "";
    }
    private static String visGemini(Prefs p, String b64, String prompt, int maxTok, long deadline) {
        for (String k : order("gemini", p.keys("gemini"))) {
            if (cooling("k" + sha(k))) continue;
            for (String m : GEM_MODELS) {
                if (cooling("v" + sha(k) + m)) continue;
                if (remaining(deadline) < Cfg.AI_MIN_ATTEMPT_MS) return "";
                try {
                    JSONObject b = new JSONObject().put("contents", new JSONArray().put(new JSONObject().put("role", "user").put("parts", new JSONArray()
                            .put(new JSONObject().put("inline_data", new JSONObject().put("mime_type", "image/jpeg").put("data", b64)))
                            .put(new JSONObject().put("text", prompt)))));
                    b.put("generationConfig", new JSONObject().put("temperature", 0.4).put("maxOutputTokens", maxTok));
                    Map<String, String> h = new HashMap<>(); h.put("x-goog-api-key", k);
                    int[] st = {0}; String r = http(GEM + "/models/" + m + ":generateContent", h, b.toString(), attemptTimeout(deadline), st);
                    if (st[0] == 401 || st[0] == 403) { cool("k" + sha(k), 10 * 60_000L); break; }
                    if (st[0] != 200) { cool("v" + sha(k) + m, st[0] == 429 ? 60_000L : 30 * 60_000L); continue; }
                    JSONArray parts = new JSONObject(r).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts");
                    StringBuilder sb = new StringBuilder(); for (int i = 0; i < parts.length(); i++) if (!parts.getJSONObject(i).optBoolean("thought")) sb.append(parts.getJSONObject(i).optString("text"));
                    String t = clean(sb.toString()); if (!t.isEmpty()) { last = "Gemini visión " + m; return t; }
                } catch (Exception e) { cool("v" + sha(k) + m, 60_000L); }
            }
        }
        return "";
    }
    private static String visionOpenai(String url, String key, String model, String b64, String prompt, int maxTok, int timeoutMs) throws Err {
        try {
            JSONArray content = new JSONArray().put(new JSONObject().put("type", "text").put("text", prompt))
                    .put(new JSONObject().put("type", "image_url").put("image_url", new JSONObject().put("url", "data:image/jpeg;base64," + b64)));
            JSONObject b = new JSONObject().put("model", model).put("messages", new JSONArray().put(new JSONObject().put("role", "user").put("content", content))).put("temperature", 0.4);
            if (!url.equals(POLLI)) b.put("max_completion_tokens", maxTok);
            if (model.contains("qwen")) b.put("reasoning_format", "hidden");
            Map<String, String> h = new HashMap<>(); if (key != null) h.put("Authorization", "Bearer " + key);
            int[] st = {0}; String r = http(url, h, b.toString(), timeoutMs, st);
            if (st[0] != 200) throw new Err(st[0], "HTTP " + st[0]);
            return clean(new JSONObject(r).getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content", ""));
        } catch (Err e) { throw e; } catch (Exception e) { throw new Err(0, "sin conexión"); }
    }
}
