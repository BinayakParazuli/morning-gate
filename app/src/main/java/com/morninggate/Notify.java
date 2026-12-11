package com.morninggate;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;

final class Notify {
    static final String CH_ALARM = "alarm";
    static final String CH_REMIND = "remind";

    static final long[] WATER = {0, 200, 150, 200};
    static final long[] MEAL = {0, 400, 200, 400};
    static final long[] WORKOUT = {0, 600, 200, 600, 200, 600};
    static final long[] FOCUS = {0, 300};
    static final long[] WIND = {0, 800, 300, 800};
    static final long[] BED = {0, 1000, 400, 1000, 400, 1000};
    static final long[] STEP_WORK = {0, 600};
    static final long[] STEP_REST = {0, 150, 120, 150};
    static final long[] TICK = {0, 80};
    static final long[] FINISH = {0, 300, 150, 300, 150, 900};

    private Notify() {}

    static void channels(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        NotificationChannel a = new NotificationChannel(CH_ALARM, "Wake alarm", NotificationManager.IMPORTANCE_HIGH);
        a.setSound(null, null);
        a.enableVibration(false);
        a.setBypassDnd(true);
        a.setLockscreenVisibility(android.app.Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(a);
        NotificationChannel r = new NotificationChannel(CH_REMIND, "Daily reminders", NotificationManager.IMPORTANCE_HIGH);
        r.setSound(null, null);
        r.enableVibration(false);
        nm.createNotificationChannel(r);
    }

    static AudioAttributes alarmAttrs() {
        return new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
    }

    static void vibrate(Context c, long[] pattern) {
        Vibrator v = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
        if (v == null || !v.hasVibrator()) return;
        try {
            v.vibrate(VibrationEffect.createWaveform(pattern, -1), alarmAttrs());
        } catch (Exception ignored) {}
    }

    static long[] patternFor(String type) {
        switch (type) {
            case Scheduler.T_WATER: return WATER;
            case Scheduler.T_MEAL: return MEAL;
            case Scheduler.T_WORKOUT: return WORKOUT;
            case Scheduler.T_FOCUS: return FOCUS;
            case Scheduler.T_WIND: return WIND;
            case Scheduler.T_BED: return BED;
            default: return FOCUS;
        }
    }
}
