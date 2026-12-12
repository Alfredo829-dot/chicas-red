package com.chicasred.app;

import android.app.Activity;
import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import java.io.File;
import java.io.FileOutputStream;

/** SOLO build de prueba (Cfg.TEST): dibuja la pantalla en un PNG cada 3 s (el emulador sin GPU da screencap negro). */
final class Snap {
    static boolean on;
    static void install(Application app) {
        if (!Cfg.TEST || on) return; on = true;
        Handler h = new Handler(Looper.getMainLooper());
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            Activity cur; final Runnable r = new Runnable() { @Override public void run() { if (cur != null) { File q = new File(cur.getExternalFilesDir(null), "req"); if (q.exists()) { q.delete(); save(cur); } } h.postDelayed(this, 1000); } };
            public void onActivityResumed(Activity a) { cur = a; h.removeCallbacks(r); h.postDelayed(r, 1500); }
            public void onActivityPaused(Activity a) { if (cur == a) { cur = null; h.removeCallbacks(r); } }
            public void onActivityCreated(Activity a, Bundle b) { } public void onActivityStarted(Activity a) { } public void onActivityStopped(Activity a) { }
            public void onActivitySaveInstanceState(Activity a, Bundle b) { } public void onActivityDestroyed(Activity a) { }
        });
    }
    static void save(Activity a) {
        try {
            View v = a.getWindow().getDecorView(); if (v.getWidth() == 0) return;
            Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888); v.draw(new Canvas(b));
            File f = new File(a.getExternalFilesDir(null), "snap.png"), t = new File(a.getExternalFilesDir(null), "snap.tmp");
            new Thread(() -> { try (FileOutputStream o = new FileOutputStream(t)) { b.compress(Bitmap.CompressFormat.PNG, 100, o); } catch (Exception ignored) { } t.renameTo(f); }).start();
        } catch (Throwable ignored) { }
    }
}
