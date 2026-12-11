package com.morninggate;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class WorkoutActivity extends Activity {
    private Store st;
    private Workouts.Plan plan;
    private int idx = -1;
    private long endAt;
    private long pausedLeft = -1;
    private int lastTick = -1;
    private final Handler h = new Handler(Looper.getMainLooper());
    private LinearLayout root;
    private TextView tProg, tName, tCue, tBig, tNext;
    private Button bMain;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            long left = endAt - SystemClock.elapsedRealtime();
            int secs = (int) Math.ceil(left / 1000.0);
            if (secs <= 0) {
                idx++;
                enter();
                return;
            }
            tBig.setText(clock(secs));
            if (secs <= 3 && secs != lastTick) {
                lastTick = secs;
                Notify.vibrate(WorkoutActivity.this, Notify.TICK);
            }
            h.postDelayed(this, 200);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        st = new Store(this);
        st.startDay();
        plan = Workouts.today(st);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        sv.setFillViewport(true);
        root = Ui.col(this);
        int p = Ui.dp(this, 20);
        root.setPadding(p, Ui.dp(this, 28), p, Ui.dp(this, 40));
        sv.addView(root);
        setContentView(sv);
        overview();
    }

    private void overview() {
        root.removeAllViews();
        Ui.add(root, Ui.text(this, "Today's workout", 14, true, Ui.SUN2), 0);
        Ui.add(root, Ui.text(this, plan.name, 34, true, Ui.INK), 4);
        Ui.add(root, Ui.text(this, plan.summary, 16, false, Ui.MUT), 8);
        if (st.getB("wo_" + Store.today())) {
            Ui.add(root, Ui.text(this, "Already done today. Going again is a bonus, not a requirement.", 15, false, Ui.OK), 10);
        }

        LinearLayout card = Ui.card(this);
        Map<String, String> uniq = new LinkedHashMap<>();
        int total = 0;
        for (Workouts.Step s : plan.steps) {
            total += s.secs > 0 ? s.secs : 40;
            if (s.rest) continue;
            String key = s.name.replaceAll(" \\d+ of \\d+$", "");
            String val = s.reps > 0 ? s.reps + " reps" : clock(s.secs);
            if (!uniq.containsKey(key)) uniq.put(key, val);
        }
        for (Map.Entry<String, String> e : uniq.entrySet()) {
            LinearLayout r = Ui.row(this);
            TextView n = Ui.text(this, e.getKey(), 16, false, Ui.INK);
            Ui.addWeighted(r, n, 0);
            r.addView(Ui.text(this, e.getValue(), 16, true, Ui.SUN2));
            Ui.add(card, r, 6);
        }
        Ui.add(root, card, 16);
        Ui.add(root, Ui.text(this, "About " + Math.round(total / 60.0) + " minutes. The phone buzzes at every change, so you don't need to watch it.", 14, false, Ui.MUT), 10);

        Button start = Ui.button(this, "Start", true);
        start.setOnClickListener(v -> { idx = 0; buildRunner(); enter(); });
        Ui.add(root, start, 18);
        Button back = Ui.button(this, "Back", false);
        back.setOnClickListener(v -> finish());
        Ui.add(root, back, 10);
    }

    private void buildRunner() {
        root.removeAllViews();
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        tProg = Ui.text(this, "", 14, false, Ui.MUT);
        Ui.add(root, tProg, 0);
        tName = Ui.text(this, "", 34, true, Ui.INK);
        Ui.add(root, tName, 16);
        tCue = Ui.text(this, "", 17, false, Ui.MUT);
        Ui.add(root, tCue, 8);
        tBig = Ui.text(this, "", 84, true, Ui.SUN);
        tBig.setGravity(Gravity.CENTER);
        Ui.add(root, tBig, 28);
        tNext = Ui.text(this, "", 15, false, Ui.MUT);
        tNext.setGravity(Gravity.CENTER);
        Ui.add(root, tNext, 12);
        bMain = Ui.button(this, "", true);
        bMain.setOnClickListener(v -> mainPressed());
        Ui.add(root, bMain, 28);
        LinearLayout r = Ui.row(this);
        Button skip = Ui.button(this, "Skip", false);
        skip.setOnClickListener(v -> { h.removeCallbacks(tick); idx++; enter(); });
        Ui.addWeighted(r, skip, 0);
        Button end = Ui.button(this, "End session", false);
        end.setOnClickListener(v -> { h.removeCallbacks(tick); finish(); });
        Ui.addWeighted(r, end, 10);
        Ui.add(root, r, 10);
    }

    private void enter() {
        h.removeCallbacks(tick);
        pausedLeft = -1;
        lastTick = -1;
        if (idx >= plan.steps.size()) {
            finished();
            return;
        }
        Workouts.Step s = plan.steps.get(idx);
        tProg.setText(String.format(Locale.US, "Step %d of %d  ·  %s", idx + 1, plan.steps.size(), plan.name));
        tName.setText(s.name);
        tName.setTextColor(s.rest ? Ui.MUT : Ui.INK);
        tCue.setText(s.cue);
        Workouts.Step nx = nextReal(idx + 1);
        tNext.setText(nx == null ? "Last one." : "Next: " + nx.name + (nx.reps > 0 ? " × " + nx.reps : ""));
        if (s.secs > 0) {
            endAt = SystemClock.elapsedRealtime() + s.secs * 1000L;
            tBig.setText(clock(s.secs));
            bMain.setText("Pause");
            Notify.vibrate(this, s.rest ? Notify.STEP_REST : Notify.STEP_WORK);
            h.post(tick);
        } else {
            tBig.setText("× " + s.reps);
            bMain.setText("Done");
            Notify.vibrate(this, Notify.STEP_WORK);
        }
    }

    private Workouts.Step nextReal(int from) {
        for (int i = from; i < plan.steps.size(); i++) if (!plan.steps.get(i).rest) return plan.steps.get(i);
        return null;
    }

    private void mainPressed() {
        if (idx < 0 || idx >= plan.steps.size()) return;
        Workouts.Step s = plan.steps.get(idx);
        if (s.secs == 0) {
            idx++;
            enter();
            return;
        }
        if (pausedLeft < 0) {
            pausedLeft = Math.max(0, endAt - SystemClock.elapsedRealtime());
            h.removeCallbacks(tick);
            bMain.setText("Resume");
        } else {
            endAt = SystemClock.elapsedRealtime() + pausedLeft;
            pausedLeft = -1;
            bMain.setText("Pause");
            h.post(tick);
        }
    }

    private void finished() {
        st.putB("wo_" + Store.today(), true);
        st.setCheck(Store.today(), "Today's workout", true);
        Notify.vibrate(this, Notify.FINISH);
        root.removeAllViews();
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView t = Ui.text(this, "Session done.", 40, true, Ui.SUN);
        t.setGravity(Gravity.CENTER);
        Ui.add(root, t, 60);
        TextView m = Ui.text(this, "Another vote for the man you're building. Cold shower next.", 18, false, Ui.INK);
        m.setGravity(Gravity.CENTER);
        Ui.add(root, m, 12);
        Button b = Ui.button(this, "Back to my day", true);
        b.setOnClickListener(v -> finish());
        Ui.add(root, b, 32);
    }

    static String clock(int secs) {
        if (secs >= 60) return String.format(Locale.US, "%d:%02d", secs / 60, secs % 60);
        return String.valueOf(secs);
    }

    @Override
    protected void onDestroy() {
        h.removeCallbacks(tick);
        super.onDestroy();
    }
}
