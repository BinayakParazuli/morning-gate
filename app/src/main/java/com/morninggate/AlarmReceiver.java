package com.morninggate;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    static final int N_ALARM = 100;

    @Override
    public void onReceive(Context c, Intent i) {
        String type = i.getStringExtra("type");
        if (type == null) type = "";
        String title = i.getStringExtra("title");
        if (title == null) title = "Morning Gate";
        String msg = i.getStringExtra("msg");
        if (msg == null) msg = "";

        Notify.channels(c);
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

        if (Scheduler.T_ALARM.equals(type)) {
            Intent a = new Intent(c, AlarmActivity.class)
                    .putExtra("msg", msg)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_USER_ACTION);
            PendingIntent full = PendingIntent.getActivity(c, 3, a, flags);
            Notification n = new Notification.Builder(c, Notify.CH_ALARM)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setContentTitle(title)
                    .setContentText(msg)
                    .setCategory(Notification.CATEGORY_ALARM)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setFullScreenIntent(full, true)
                    .setContentIntent(full)
                    .setOngoing(true)
                    .build();
            if (nm != null) nm.notify(N_ALARM, n);
            try { c.startActivity(a); } catch (Exception ignored) {}
        } else {
            Class<?> target = Scheduler.T_WORKOUT.equals(type) ? WorkoutActivity.class : MainActivity.class;
            PendingIntent open = PendingIntent.getActivity(c, 4, new Intent(c, target), flags);
            Notification n = new Notification.Builder(c, Notify.CH_REMIND)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setContentTitle(title)
                    .setContentText(msg)
                    .setStyle(new Notification.BigTextStyle().bigText(msg))
                    .setAutoCancel(true)
                    .setContentIntent(open)
                    .build();
            if (nm != null) nm.notify(200 + Math.abs(type.hashCode() % 50), n);
            Notify.vibrate(c, Notify.patternFor(type));
        }
        Scheduler.scheduleNext(c);
    }
}
