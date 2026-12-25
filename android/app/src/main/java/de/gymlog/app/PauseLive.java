package de.gymlog.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

/**
 * Pausentimer außerhalb der App: ein Countdown in den Mitteilungen und auf dem Sperrbildschirm, danach „Pause vorbei“.
 * Android zählt selbst herunter und weckt am Ende den PauseReceiver. Die App muss dafür nicht laufen.
 */
final class PauseLive {

    static final int ID_ENDE = 4711;
    static final int ID_LIVE = 4712;
    static final String ALARM = "de.gymlog.app.PAUSE_ENDE";
    static final String PLUS = "de.gymlog.app.PAUSE_PLUS";
    static final String STOP = "de.gymlog.app.PAUSE_STOP";
    /** Die Meldung kommt etwas nach dem Ende. Ist die App offen, meldet sie sich vorher selbst und sagt hier ab. */
    static final long NACHLAUF = 1500;

    private PauseLive() {}

    static SharedPreferences daten(Context c) {
        return c.getSharedPreferences("gymlog-pause", Context.MODE_PRIVATE);
    }

    private static NotificationManager nm(Context c) {
        return (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    static void start(Context c, long ende, String satz, String danach, String schluessel, boolean ton) {
        daten(c)
            .edit()
            .putLong("ende", ende)
            .putString("satz", satz)
            .putString("danach", danach)
            .putString("k", schluessel)
            .putBoolean("ton", ton)
            .putString("grund", "")
            .apply();
        nm(c).cancel(ID_ENDE);
        zeige(c);
        wecker(c, ende + NACHLAUF);
    }

    static void plus(Context c, long now) {
        long ende = daten(c).getLong("ende", 0);
        if (ende <= 0) return;
        ende = Math.max(ende, now) + 30000;
        daten(c).edit().putLong("ende", ende).putString("grund", "plus").apply();
        zeige(c);
        wecker(c, ende + NACHLAUF);
    }

    static void stop(Context c, String grund) {
        daten(c).edit().putLong("ende", 0).putString("grund", grund).apply();
        nm(c).cancel(ID_LIVE);
        nm(c).cancel(ID_ENDE);
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(tipp(c, ALARM));
    }

    static void vorbei(Context c) {
        SharedPreferences d = daten(c);
        if (d.getLong("ende", 0) <= 0) return;
        d.edit().putLong("ende", 0).putString("grund", "ende").apply();
        nm(c).cancel(ID_LIVE);
        boolean ton = d.getBoolean("ton", false);
        Notification.Builder b = bau(c, ton ? "pauseton" : "pause");
        b.setContentTitle("Pause vorbei").setContentText(d.getString("danach", "")).setCategory(Notification.CATEGORY_ALARM);
        nm(c).notify(ID_ENDE, b.build());
    }

    private static void zeige(Context c) {
        SharedPreferences d = daten(c);
        long ende = d.getLong("ende", 0);
        long rest = ende - System.currentTimeMillis();
        if (rest <= 0) return;
        Notification.Builder b = bau(c, "pauselauf");
        b
            .setContentTitle("Pause läuft")
            .setContentText(d.getString("satz", ""))
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setWhen(ende)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(new Notification.Action.Builder(null, "+30 Sek.", tipp(c, PLUS)).build())
            .addAction(new Notification.Action.Builder(null, "Beenden", tipp(c, STOP)).build());
        if (Build.VERSION.SDK_INT >= 26) b.setTimeoutAfter(rest + NACHLAUF);
        if (Build.VERSION.SDK_INT >= 36) {
            // Als laufendes Ereignis hervorheben. Ältere Geräte und Hersteller ohne diese Anzeige zeigen eine normale Mitteilung.
            Bundle x = new Bundle();
            x.putBoolean("android.requestPromotedOngoing", true);
            b.addExtras(x);
        }
        nm(c).notify(ID_LIVE, b.build());
    }

    private static Notification.Builder bau(Context c, String kanal) {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            kanaele(c);
            b = new Notification.Builder(c, kanal);
        } else {
            b = new Notification.Builder(c);
        }
        Intent auf = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return b
            .setSmallIcon(R.drawable.ic_stat_pause)
            .setColor(0xFF1B5FC1)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(c, 0, auf, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
    }

    /** Vorhandene Kanäle lässt Android unverändert, auch wenn der Nutzer sie selbst eingestellt hat. */
    private static void kanaele(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationChannel l = new NotificationChannel("pauselauf", "Laufende Pause", NotificationManager.IMPORTANCE_DEFAULT);
        l.setDescription("Countdown in den Mitteilungen und auf dem Sperrbildschirm");
        l.setSound(null, null);
        l.enableVibration(false);
        l.setShowBadge(false);
        l.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm(c).createNotificationChannel(l);
        AudioAttributes a = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build();
        for (boolean ton : new boolean[] { false, true }) {
            NotificationChannel e = new NotificationChannel(
                ton ? "pauseton" : "pause",
                ton ? "Pausentimer mit Ton" : "Pausentimer",
                NotificationManager.IMPORTANCE_HIGH
            );
            e.setDescription("Meldet, wenn deine Pause vorbei ist");
            e.enableVibration(true);
            e.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            if (!ton) e.setSound(Uri.parse("android.resource://" + c.getPackageName() + "/raw/stille"), a);
            nm(c).createNotificationChannel(e);
        }
    }

    private static PendingIntent tipp(Context c, String aktion) {
        Intent i = new Intent(c, PauseReceiver.class).setAction(aktion);
        return PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void wecker(Context c, long wann) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent p = tipp(c, ALARM);
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, wann, p);
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, wann, p);
        }
    }
}
