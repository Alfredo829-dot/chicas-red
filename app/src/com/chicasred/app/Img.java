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
}
