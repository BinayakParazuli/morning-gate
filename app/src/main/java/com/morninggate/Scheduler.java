package com.morninggate;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

final class Scheduler {
    static final String T_ALARM = "alarm";
    static final String T_WORKOUT = "workout";
    static final String T_MEAL = "meal";
    static final String T_WATER = "water";
    static final String T_FOCUS = "focus";
    static final String T_WIND = "wind";
    static final String T_BED = "bed";

    static final int RC_NEXT = 1;
    static final int RC_SHOW = 2;
    static final int RC_TEST = 9;

    static final class Ev {
        final int min;
        final String type, title, msg;

        Ev(int min, String type, String title, String msg) {
            this.min = ((min % 1440) + 1440) % 1440;
            this.type = type;
            this.title = title;
            this.msg = msg;
        }
    }

    static final String[][] MEALS = {
            {"breakfast", "08:00", "Breakfast", "Eat a real breakfast. Protein first: eggs, curd, chana, milk."},
            {"lunch", "13:00", "Lunch", "Time to eat. Step away from the screen while you do."},
            {"snack", "16:30", "Snack", "Small snack: fruit, nuts, eggs or curd. Not chips."},
            {"dinner", "19:30", "Dinner", "Dinner now, light enough to sleep well at lights out."}
    };

    private Scheduler() {}

    static List<Ev> events(Store s) {
        List<Ev> l = new ArrayList<>();
        int w = s.wake(), b = s.bed();
        l.add(new Ev(w, T_ALARM, "Wake up", "The gate is waiting."));
        l.add(new Ev(w + 40, T_WORKOUT, "Workout time", "Today's session is ready. Shoes on, open the app."));
        for (String[] m : MEALS) l.add(new Ev(s.minutes(m[0], m[1]), T_MEAL, m[2], m[3]));
        l.add(new Ev(s.minutes("focus", "09:30"), T_FOCUS, "Deep work", "Phone in another room. One task. Go."));
        int iv = Math.max(1, s.getI("waterHours", 2)) * 60;
        int dayLen = ((b - w) + 1440) % 1440;
        for (int t = 60; t < dayLen - 60; t += iv) l.add(new Ev(w + t, T_WATER, "Drink water", "One full glass. Right now."));
        l.add(new Ev(b - 30, T_WIND, "Wind down", "30 minutes to lights out. Screens off, journal, lay out tomorrow."));
        l.add(new Ev(b, T_BED, "Lights out", "Phone down. Sleep is the first discipline."));
        return l;
    }

    static void scheduleNext(Context c) {
        Store s = new Store(c);
        long now = System.currentTimeMillis();
        Ev best = null;
        long bestAt = Long.MAX_VALUE;
        LocalDate today = LocalDate.now();
        ZoneId z = ZoneId.systemDefault();
        List<Ev> evs = events(s);
        for (int d = 0; d < 2; d++) {
            long dayStart = today.plusDays(d).atStartOfDay(z).toInstant().toEpochMilli();
            for (Ev e : evs) {
                long at = dayStart + e.min * 60_000L;
                if (at > now + 5_000L && at < bestAt) {
                    bestAt = at;
                    best = e;
                }
            }
        }
        if (best == null) return;
        Intent i = new Intent(c, AlarmReceiver.class)
                .putExtra("type", best.type)
                .putExtra("title", best.title)
                .putExtra("msg", best.msg);
        setAlarm(c, RC_NEXT, bestAt, i);
        s.put("nextInfo", best.title + " at " + Store.fmt(best.min));
    }

    static void scheduleTestAlarm(Context c, long at) {
        Intent i = new Intent(c, AlarmReceiver.class)
                .putExtra("type", T_ALARM)
                .putExtra("title", "Test alarm")
                .putExtra("msg", "If you can see this, your wake alarm works.");
        setAlarm(c, RC_TEST, at, i);
    }

    private static void setAlarm(Context c, int rc, long at, Intent i) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getBroadcast(c, rc, i, flags);
        PendingIntent show = PendingIntent.getActivity(c, RC_SHOW, new Intent(c, MainActivity.class), flags);
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, show), pi);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }
}
