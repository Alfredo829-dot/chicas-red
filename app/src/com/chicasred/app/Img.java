package com.chicasred.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Carga avatares (assets/avatars/<id>.jpg o la foto que pusiste en la app) y fotos de publicaciones (Pollinations, gratis, sin llave). */
final class Img {
    private static final LruCache<String, Bitmap> MEM = new LruCache<String, Bitmap>(24 * 1024 * 1024) { @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); } };
    private static final ExecutorService EX = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    static File customAvatar(Context c, String id) { File d = new File(c.getFilesDir(), "avatars"); d.mkdirs(); return new File(d, id + ".jpg"); }
    static void clear(String id) { MEM.remove("av:" + id); MEM.remove("avs:" + id); }

    static Bitmap decode(byte[] b, int max) {
        BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true; BitmapFactory.decodeByteArray(b, 0, b.length, o);
        int s = 1; while (Math.max(o.outWidth, o.outHeight) / s > max) s *= 2;
        o = new BitmapFactory.Options(); o.inSampleSize = s; return BitmapFactory.decodeByteArray(b, 0, b.length, o);
    }
    static byte[] read(InputStream in) throws Exception { java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(); byte[] b = new byte[16384]; int n; while ((n = in.read(b)) > 0) bo.write(b, 0, n); in.close(); return bo.toByteArray(); }

    /** small = para círculos (máx 256 px). */
    static void avatar(Context c, String id, ImageView v, boolean small) {
        String k = (small ? "avs:" : "av:") + id; v.setTag(k);
        Bitmap m = MEM.get(k); if (m != null) { v.setImageBitmap(m); return; }
        final Context a = c.getApplicationContext();
        EX.execute(() -> {
            try {
                File f = customAvatar(a, id); byte[] b;
                if (f.exists()) b = read(new java.io.FileInputStream(f)); else b = read(a.getAssets().open("avatars/" + id + ".jpg"));
                Bitmap bm = decode(b, small ? 256 : 1080); if (bm == null) return; MEM.put(k, bm);
                MAIN.post(() -> { if (k.equals(v.getTag())) v.setImageBitmap(bm); });
            } catch (Exception ignored) { }
        });
    }
    static String polliUrl(String prompt, long seed) {
        try { return "https://image.pollinations.ai/prompt/" + URLEncoder.encode(prompt + ", photo, no people, safe for work", "UTF-8").replace("+", "%20") + "?width=768&height=768&nologo=true&safe=true&seed=" + seed; }
        catch (Exception e) { return ""; }
    }
    static void url(Context c, String url, ImageView v) {
        String k = "u:" + url; v.setTag(k);
        Bitmap m = MEM.get(k); if (m != null) { v.setImageBitmap(m); return; }
        final Context a = c.getApplicationContext();
        EX.execute(() -> {
            try {
                File d = new File(a.getCacheDir(), "img"); d.mkdirs(); File f = new File(d, Integer.toHexString(url.hashCode()) + ".jpg"); byte[] b;
                if (f.exists() && f.length() > 500) b = read(new java.io.FileInputStream(f));
                else {
                    HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection(); h.setConnectTimeout(15000); h.setReadTimeout(90000); h.setRequestProperty("User-Agent", "ChicasRed/1.0");
                    if (h.getResponseCode() != 200) return;
                    b = read(h.getInputStream()); try (FileOutputStream o = new FileOutputStream(f)) { o.write(b); }
                }
                Bitmap bm = decode(b, 900); if (bm == null) return; MEM.put(k, bm);
                MAIN.post(() -> { if (k.equals(v.getTag())) { v.setImageBitmap(bm); v.setVisibility(android.view.View.VISIBLE); } });
            } catch (Exception ignored) { }
        });
    }

    static File meFile(Context c) { return new File(c.getFilesDir(), "me.jpg"); }
    /** Carga una foto local (files/...) cuadrada o completa. */
    static void file(Context c, String path, ImageView v, int max) {
        String k = "f:" + path + ":" + max + ":" + new File(path).lastModified(); v.setTag(k);
        Bitmap m = MEM.get(k); if (m != null) { v.setImageBitmap(m); return; }
        EX.execute(() -> {
            try { Bitmap bm = decode(read(new java.io.FileInputStream(path)), max); if (bm == null) return; MEM.put(k, bm); MAIN.post(() -> { if (k.equals(v.getTag())) v.setImageBitmap(bm); }); } catch (Exception ignored) { }
        });
    }
    /** Copia una imagen elegida de la galería, reducida a 1080 px JPEG. Devuelve la ruta. */
    static String saveFrom(Context c, android.net.Uri u, File dest) throws Exception {
        byte[] b; try (InputStream in = c.getContentResolver().openInputStream(u)) { b = read(in); }
        Bitmap bm = decode(b, 2160); if (bm == null) throw new Exception("no es imagen");
        float sc = Math.min(1f, 1080f / Math.max(bm.getWidth(), bm.getHeight()));
        if (sc < 1f) bm = Bitmap.createScaledBitmap(bm, Math.round(bm.getWidth() * sc), Math.round(bm.getHeight() * sc), true);
        try (FileOutputStream o = new FileOutputStream(dest)) { bm.compress(Bitmap.CompressFormat.JPEG, 88, o); }
        MEM.evictAll(); return dest.getAbsolutePath();
    }
    /** JPEG para leer capturas de pantalla (máx. 1280 px para que se alcance a leer el texto). */
    static byte[] forScreen(Context c, String path) {
        try { Bitmap bm = decode(read(new java.io.FileInputStream(path)), 1600); float sc = Math.min(1f, 1280f / Math.max(bm.getWidth(), bm.getHeight()));
            if (sc < 1f) bm = Bitmap.createScaledBitmap(bm, Math.round(bm.getWidth() * sc), Math.round(bm.getHeight() * sc), true);
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(); bm.compress(Bitmap.CompressFormat.JPEG, 85, bo); return bo.toByteArray(); }
        catch (Exception e) { return null; }
    }
    /** JPEG chiquito (máx. 640 px) para el modelo de visión. */
    static byte[] forVision(Context c, String path) {
        try { Bitmap bm = decode(read(new java.io.FileInputStream(path)), 1280); float sc = Math.min(1f, 640f / Math.max(bm.getWidth(), bm.getHeight()));
            if (sc < 1f) bm = Bitmap.createScaledBitmap(bm, Math.round(bm.getWidth() * sc), Math.round(bm.getHeight() * sc), true);
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(); bm.compress(Bitmap.CompressFormat.JPEG, 80, bo); return bo.toByteArray(); }
        catch (Exception e) { return null; }
    }
}
