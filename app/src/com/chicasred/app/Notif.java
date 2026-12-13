package com.chicasred.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Notificaciones locales cuando te escriben primero + job ligero (JobScheduler del sistema, cada ~3 h con internet). */
final class Notif {
    static final String CH = "dms";
    static void channel(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm.getNotificationChannel(CH) == null) nm.createNotificationChannel(new NotificationChannel(CH, "Mensajes de las chicas", NotificationManager.IMPORTANCE_DEFAULT));
    }
    static void dm(Context c, Personas.P g, String text) {
        if (!new Prefs(c).flag("notif", true)) return;
        try {
            channel(c);
            if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) return;
            Intent i = new Intent(c, ChatActivity.class).putExtra("id", g.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent pi = PendingIntent.getActivity(c, g.id.hashCode(), i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification n = new Notification.Builder(c, CH).setSmallIcon(android.R.drawable.stat_notify_chat).setContentTitle(g.nombre + " 💬")
                    .setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text)).setAutoCancel(true).setContentIntent(pi).build();
            c.getSystemService(NotificationManager.class).notify(g.id.hashCode(), n);
        } catch (Exception ignored) { }
    }
    static void schedule(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (!new Prefs(c).flag("notif", true)) { js.cancel(7); return; }
        JobInfo prev = js.getPendingJob(7); if (prev != null && prev.getIntervalMillis() <= 3600_000L) return;
        js.schedule(new JobInfo.Builder(7, new ComponentName(c, DmJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(3600_000L, 15 * 60_000L).setPersisted(false).build());
    }
    public static class DmJob extends JobService {
        @Override public boolean onStartJob(JobParameters p) {
            new Thread(() -> { try { if (new Prefs(this).anyKey()) { int hr = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY); boolean quiet = hr >= 1 && hr < 8;
                    if (!quiet && System.currentTimeMillis() - Store.get(this).optLong("lastRound", 0) > 3 * 3600_000L) { Store.get(this).put("lastRound", System.currentTimeMillis()); Store.save(this); int n = Research.backgroundRound(this); Research.notifTips(this, n); }
                    if (!quiet && Store.spend(this, 1)) Engine.dmFirst(this); } } catch (Exception ignored) { } jobFinished(p, false); }).start();
            return true;
        }
        @Override public boolean onStopJob(JobParameters p) { return false; }
    }
}
