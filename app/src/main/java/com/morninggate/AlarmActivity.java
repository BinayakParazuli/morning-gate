package com.morninggate;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class AlarmActivity extends Activity {
    private MediaPlayer mp;
    private Vibrator vib;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable autoStop = this::stopAll;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);

        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        root.setGravity(Gravity.CENTER);
        int p = Ui.dp(this, 28);
        root.setPadding(p, p, p, p);

        TextView time = Ui.text(this, Store.fmt(Store.nowMin()), 72, true, Ui.INK);
        time.setGravity(Gravity.CENTER);
        Ui.add(root, time, 0);
        TextView t = Ui.text(this, "Get up.", 34, true, Ui.SUN);
        t.setGravity(Gravity.CENTER);
        Ui.add(root, t, 8);
        String msg = getIntent().getStringExtra("msg");
        TextView m = Ui.text(this, msg != null ? msg : "The gate is waiting.", 18, false, Ui.MUT);
        m.setGravity(Gravity.CENTER);
        Ui.add(root, m, 8);
        TextView q = Ui.text(this, "Feet on the floor before you think about it.", 16, false, Ui.MUT);
        q.setGravity(Gravity.CENTER);
        Ui.add(root, q, 28);

        Button up = Ui.button(this, "I'm up. Open the gate", true);
        up.setOnClickListener(v -> {
            stopAll();
            startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            finish();
        });
        Ui.add(root, up, 32);
        setContentView(root);

        startRinging();
        h.postDelayed(autoStop, 10 * 60 * 1000L);
    }

    private void startRinging() {
        try {
            Uri u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (u == null) u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            mp = new MediaPlayer();
            mp.setAudioAttributes(Notify.alarmAttrs());
            mp.setDataSource(this, u);
            mp.setLooping(true);
            mp.prepare();
            mp.start();
        } catch (Exception e) {
            mp = null;
        }
        vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vib != null && vib.hasVibrator()) {
            try {
                vib.vibrate(VibrationEffect.createWaveform(new long[]{0, 800, 600}, 0), Notify.alarmAttrs());
            } catch (Exception ignored) {}
        }
    }

    private void stopAll() {
        h.removeCallbacks(autoStop);
        if (mp != null) {
            try { mp.stop(); } catch (Exception ignored) {}
            mp.release();
            mp = null;
        }
        if (vib != null) vib.cancel();
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) nm.cancel(AlarmReceiver.N_ALARM);
    }

    @Override
    public void onBackPressed() {
        // No escape by back button. Tap "I'm up".
    }

    @Override
    protected void onDestroy() {
        stopAll();
        super.onDestroy();
    }
}
