package com.morninggate;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class MainActivity extends Activity {
    private Store st;
    private ScrollView scroll;
    private LinearLayout root;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();
    private String tab = "apps";

    // gate state
    private String gateDate = "";
    private int gateStep = 0;
    private int readingIdx = 0;
    private JSONObject reading;
    private final List<JSONObject> quiz = new ArrayList<>();
    private final List<String> quizFrom = new ArrayList<>();
    private int qi = 0, miss = 0;
    private List<Integer> optOrder = new ArrayList<>();
    private final List<Integer> wrong = new ArrayList<>();
    private boolean answered = false;

    // apps
    private List<ResolveInfo> apps;
    private long appsAt = 0;
    private final Map<String, Drawable> icons = new HashMap<>();
    private String filter = "";

    // night pass
    private final Runnable passDone = this::passGranted;
    private final Runnable refresh = this::render;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        st = new Store(this);
        st.startDay();
        Notify.channels(this);
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.BG);
        scroll.setFillViewport(true);
        root = Ui.col(this);
        int p = Ui.dp(this, 18);
        root.setPadding(p, Ui.dp(this, 28), p, Ui.dp(this, 40));
        scroll.addView(root);
        setContentView(scroll);
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        Scheduler.scheduleNext(this);
        render();
    }

    @Override
    protected void onPause() {
        h.removeCallbacks(refresh);
        h.removeCallbacks(passDone);
        super.onPause();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (!"apps".equals(tab)) { tab = "apps"; }
        filter = "";
    }

    @Override
    public void onBackPressed() {
        // This is the home screen: back goes to the Apps tab, never out.
        if (!"apps".equals(tab)) { tab = "apps"; render(); }
    }

    // ------------------------------------------------------------ routing
    private void render() {
        h.removeCallbacks(refresh);
        root.removeAllViews();
        root.setGravity(Gravity.NO_GRAVITY);
        String today = Store.today();
        int m = Store.nowMin();
        if (st.isNight(m) && System.currentTimeMillis() > st.getL("nightPass")) {
            renderNight();
            h.postDelayed(refresh, 60_000L);
            return;
        }
        if (!st.isDone(today)) {
            if (!today.equals(gateDate)) prepareGate(today);
            if (st.isDone(today) || reading == null || quiz.isEmpty()) {
                if (!st.isDone(today)) st.markDone(today, readingIdx);
                renderHome();
            } else {
                renderGate();
            }
        } else {
            renderHome();
        }
        long pass = st.getL("nightPass");
        if (pass > System.currentTimeMillis()) h.postDelayed(refresh, pass - System.currentTimeMillis() + 500);
        else h.postDelayed(refresh, 5 * 60_000L);
    }

    private void scrollTop() { scroll.post(() -> scroll.scrollTo(0, 0)); }

    // ------------------------------------------------------------ gate
    private void prepareGate(String today) {
        gateDate = today;
        gateStep = 0;
        qi = 0;
        miss = 0;
        quiz.clear();
        quizFrom.clear();
        JSONArray all = Content.all(this);
        if (all.length() == 0) {
            st.markDone(today, 0);
            return;
        }
        List<Integer> past = st.doneIndices();
        readingIdx = past.size() % all.length();
        reading = all.optJSONObject(readingIdx);
        JSONArray q = reading.optJSONArray("quiz");
        if (q != null) for (int i = 0; i < q.length(); i++) { quiz.add(q.optJSONObject(i)); quizFrom.add(null); }
        // spaced review: one question from the reading passed 1, 3 or 7 gates ago
        List<Integer> cands = new ArrayList<>();
        for (int g : new int[]{1, 3, 7}) {
            if (past.size() >= g) {
                int pi = past.get(past.size() - g);
                if (pi != readingIdx && pi < all.length()) cands.add(pi);
            }
        }
        if (!cands.isEmpty()) {
            JSONObject pr = all.optJSONObject(cands.get(rnd.nextInt(cands.size())));
            JSONArray pq = pr.optJSONArray("quiz");
            if (pq != null && pq.length() > 0) {
                quiz.add(pq.optJSONObject(rnd.nextInt(pq.length())));
                quizFrom.add(pr.optString("title"));
            }
        }
        newQuestion();
    }

    private void header(String title, String sub) {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()));
        Ui.add(root, Ui.text(this, date, 14, false, Ui.MUT), 0);
        Ui.add(root, Ui.text(this, title, 36, true, Ui.INK), 4);
        if (sub != null) Ui.add(root, Ui.text(this, sub, 16, false, Ui.MUT), 6);
    }

    private String greeting() {
        int hr = LocalTime.now().getHour();
        if (hr < 5) return "Up before the sun.";
        if (hr < 12) return "Good morning.";
        if (hr < 18) return "Good afternoon.";
        return "Good evening.";
    }

    private void renderGate() {
        header(greeting(), "Your phone opens after your mind does.  Step " + (gateStep + 1) + " of 3.");
        if (gateStep == 0) {
            LinearLayout c = Ui.card(this);
            c.addView(Ui.text(this, reading.optString("theme"), 14, true, Ui.SUN2));
            Ui.add(c, Ui.text(this, reading.optString("title"), 30, true, Ui.INK), 6);
            JSONArray body = reading.optJSONArray("body");
            if (body != null) for (int i = 0; i < body.length(); i++) Ui.add(c, Ui.serif(this, body.optString(i), 19), 14);
            Button next = Ui.button(this, "I've read it", true);
            next.setOnClickListener(v -> { gateStep = 1; render(); scrollTop(); });
            Ui.add(c, next, 20);
            Ui.add(root, c, 18);
        } else if (gateStep == 1) {
            LinearLayout c = Ui.card(this);
            c.addView(Ui.text(this, "Your one action today", 14, true, Ui.SUN2));
            Ui.add(c, Ui.text(this, reading.optString("actionTitle"), 28, true, Ui.INK), 8);
            Ui.add(c, Ui.text(this, reading.optString("action"), 19, false, Ui.INK), 8);
            Button next = Ui.button(this, "Got it. Test me", true);
            next.setOnClickListener(v -> { gateStep = 2; render(); scrollTop(); });
            Ui.add(c, next, 22);
            Ui.add(root, c, 18);
        } else {
            renderQuestion();
        }
        emergencyRow();
    }

    private void newQuestion() {
        wrong.clear();
        answered = false;
        optOrder = new ArrayList<>();
        if (qi < quiz.size()) {
            JSONArray o = quiz.get(qi).optJSONArray("options");
            int n = o == null ? 0 : o.length();
            for (int i = 0; i < n; i++) optOrder.add(i);
            Collections.shuffle(optOrder, rnd);
        }
    }

    private void renderQuestion() {
        JSONObject q = quiz.get(qi);
        LinearLayout c = Ui.card(this);
        LinearLayout top = Ui.row(this);
        String label = "Question " + (qi + 1) + " of " + quiz.size();
        if (quizFrom.get(qi) != null) label += "  ·  Review: " + quizFrom.get(qi);
        TextView l = Ui.text(this, label, 14, false, quizFrom.get(qi) != null ? Ui.SUN2 : Ui.MUT);
        Ui.addWeighted(top, l, 0);
        if (miss > 0) top.addView(Ui.text(this, miss + (miss == 1 ? " retry" : " retries"), 14, false, Ui.MUT));
        c.addView(top);
        Ui.add(c, Ui.text(this, q.optString("q"), 22, true, Ui.INK), 12);
        JSONArray opts = q.optJSONArray("options");
        int ans = q.optInt("answer");
        for (int oi : optOrder) {
            Button b = Ui.button(this, opts.optString(oi), false);
            b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            if (wrong.contains(oi)) {
                b.setBackground(Ui.round(this, 0x22F87171, Ui.BAD, 14));
                b.setEnabled(false);
                b.setTextColor(Ui.MUT);
            } else if (answered && oi == ans) {
                b.setBackground(Ui.round(this, 0x224ADE80, Ui.OK, 14));
            }
            final int pick = oi;
            b.setOnClickListener(v -> {
                if (answered) return;
                if (pick == ans) {
                    answered = true;
                } else {
                    miss++;
                    wrong.add(pick);
                    Notify.vibrate(this, Notify.TICK);
                }
                render();
            });
            Ui.add(c, b, 10);
        }
        if (answered || !wrong.isEmpty()) {
            String why = answered ? q.optString("why") : "Not that one. Think back to the reading and try again.";
            TextView w = Ui.text(this, why, 16, false, Ui.INK);
            w.setBackground(Ui.round(this, 0x22FF6B2C, 0, 12));
            int p = Ui.dp(this, 12);
            w.setPadding(p, p, p, p);
            Ui.add(c, w, 14);
        }
        if (answered) {
            boolean last = qi == quiz.size() - 1;
            Button next = Ui.button(this, last ? "Unlock my day" : "Next", true);
            next.setOnClickListener(v -> {
                if (last) {
                    st.markDone(Store.today(), readingIdx);
                    st.setCheck(Store.today(), "Morning gate: read, act, quiz", true);
                    Notify.vibrate(this, Notify.FINISH);
                    tab = "workout";
                } else {
                    qi++;
                    newQuestion();
                }
                render();
                scrollTop();
            });
            Ui.add(c, next, 16);
        }
        Ui.add(root, c, 18);
    }

    private void emergencyRow() {
        Ui.add(root, Ui.text(this, "Emergency", 13, false, Ui.MUT), 36);
        LinearLayout r = Ui.row(this);
        Button call = Ui.button(this, "Phone", false);
        call.setOnClickListener(v -> openDialer());
        Ui.addWeighted(r, call, 0);
        Button set = Ui.button(this, "Settings", false);
        set.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        Ui.addWeighted(r, set, 10);
        Ui.add(root, r, 6);
    }

    private void openDialer() {
        try {
            startActivity(new Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            Toast.makeText(this, "Couldn't open the dialer", Toast.LENGTH_SHORT).show();
        }
    }

    // ------------------------------------------------------------ night
    private void renderNight() {
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView clock = Ui.text(this, Store.fmt(Store.nowMin()), 72, true, Ui.INK);
        clock.setGravity(Gravity.CENTER);
        Ui.add(root, clock, 40);
        TextView t = Ui.text(this, "Lights out.", 34, true, Ui.SUN);
        t.setGravity(Gravity.CENTER);
        Ui.add(root, t, 4);
        TextView m = Ui.text(this, "Phone down. Sleep is the first discipline.\nAlarm at " + Store.fmt(st.wake()) + ".", 17, false, Ui.MUT);
        m.setGravity(Gravity.CENTER);
        Ui.add(root, m, 10);

        Button call = Ui.button(this, "Phone (calls)", false);
        call.setOnClickListener(v -> openDialer());
        Ui.add(root, call, 40);

        Button hold = Ui.button(this, "Hold 5 seconds for 5 minutes of phone", false);
        hold.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                hold.setText("Keep holding…");
                h.postDelayed(passDone, 5000);
            } else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                h.removeCallbacks(passDone);
                hold.setText("Hold 5 seconds for 5 minutes of phone");
            }
            return true;
        });
        Ui.add(root, hold, 10);
        int used = st.getI("passes_" + nightKey(), 0);
        TextView u = Ui.text(this, used == 0 ? "No passes used tonight." : "Passes used tonight: " + used + ". Each one is a vote.", 14, false, Ui.MUT);
        u.setGravity(Gravity.CENTER);
        Ui.add(root, u, 10);
    }

    private String nightKey() {
        // nights are keyed by the date they started
        LocalDate d = LocalDate.now();
        if (Store.nowMin() < st.wake()) d = d.minusDays(1);
        return d.toString();
    }

    private void passGranted() {
        String k = "passes_" + nightKey();
        st.putI(k, st.getI(k, 0) + 1);
        st.putL("nightPass", System.currentTimeMillis() + 5 * 60_000L);
        Notify.vibrate(this, Notify.TICK);
        Toast.makeText(this, "5 minutes. Then back to sleep.", Toast.LENGTH_LONG).show();
        render();
    }

    // ------------------------------------------------------------ home
    private void renderHome() {
        String sub = st.getL("nightPass") > System.currentTimeMillis() ? "Night pass active. Make it quick." : "Gate passed. Go earn the day.";
        header(greeting(), sub);

        LinearLayout stats = Ui.row(this);
        stats.addView(stat(String.valueOf(st.streak()), "day streak"));
        Ui.addWeighted(stats, new View(this), 0);
        LinearLayout s2 = stat(String.valueOf(st.doneDates().size()), "gates passed");
        stats.addView(s2);
        Ui.addWeighted(stats, new View(this), 0);
        stats.addView(stat(st.getB("wo_" + Store.today()) ? "Done" : "To do", "workout"));
        Ui.add(root, stats, 14);

        if (!isDefaultHome()) {
            LinearLayout warn = Ui.card(this);
            warn.addView(Ui.text(this, "Make Morning Gate your home screen", 18, true, Ui.SUN));
            Ui.add(warn, Ui.text(this, "Without this, the gate can't greet you when you unlock your phone.", 15, false, Ui.MUT), 6);
            Button b = Ui.button(this, "Set as home screen", true);
            b.setOnClickListener(v -> openHomeSettings(this));
            Ui.add(warn, b, 12);
            Ui.add(root, warn, 14);
        }

        JSONArray all = Content.all(this);
        int ti = st.done().optInt(Store.today(), 0);
        JSONObject r = all.length() > 0 ? all.optJSONObject(Math.min(ti, all.length() - 1)) : null;
        if (r != null) {
            LinearLayout act = Ui.card(this);
            act.addView(Ui.text(this, "Today's action", 14, true, Ui.SUN2));
            Ui.add(act, Ui.text(this, r.optString("action"), 17, false, Ui.INK), 6);
            Ui.add(root, act, 14);
        }

        // tabs
        LinearLayout tabs = Ui.row(this);
        String[][] T = {{"apps", "Apps"}, {"plan", "Plan"}, {"workout", "Workout"}, {"journal", "Journal"}};
        for (int i = 0; i < T.length; i++) {
            final String key = T[i][0];
            Button b = Ui.button(this, T[i][1], key.equals(tab));
            b.setTextSize(15);
            int p = Ui.dp(this, 6);
            b.setPadding(p, p, p, p);
            b.setOnClickListener(v -> { tab = key; render(); });
            Ui.addWeighted(tabs, b, i == 0 ? 0 : 6);
        }
        Ui.add(root, tabs, 20);

        switch (tab) {
            case "plan": renderPlan(); break;
            case "workout": renderWorkoutTab(); break;
            case "journal": renderJournal(); break;
            default: renderApps(); break;
        }

        Button settings = Ui.button(this, "Settings", false);
        settings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        Ui.add(root, settings, 28);
        Ui.add(root, Ui.text(this, "Next: " + st.get("nextInfo", "nothing scheduled"), 13, false, Ui.MUT), 8);
    }

    private LinearLayout stat(String big, String small) {
        LinearLayout c = Ui.col(this);
        c.addView(Ui.text(this, big, 24, true, Ui.INK));
        c.addView(Ui.text(this, small, 13, false, Ui.MUT));
        return c;
    }

    // apps tab
    private void renderApps() {
        EditText search = new EditText(this);
        search.setHint("Search apps");
        search.setHintTextColor(Ui.MUT);
        search.setTextColor(Ui.INK);
        search.setTextSize(17);
        search.setSingleLine(true);
        search.setInputType(InputType.TYPE_CLASS_TEXT);
        search.setBackground(Ui.round(this, Ui.CARD, Ui.LINE, 14));
        int p = Ui.dp(this, 12);
        search.setPadding(p, p, p, p);
        search.setText(filter);
        Ui.add(root, search, 14);
        LinearLayout list = Ui.col(this);
        Ui.add(root, list, 8);
        fillApps(list);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) { filter = s.toString(); fillApps(list); }
        });
    }

    private void loadApps() {
        if (apps != null && System.currentTimeMillis() - appsAt < 5 * 60_000L) return;
        PackageManager pm = getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> l = pm.queryIntentActivities(i, 0);
        List<ResolveInfo> out = new ArrayList<>();
        for (ResolveInfo ri : l) if (!getPackageName().equals(ri.activityInfo.packageName)) out.add(ri);
        Collections.sort(out, (a, b) -> a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString()));
        apps = out;
        appsAt = System.currentTimeMillis();
    }

    private void fillApps(LinearLayout list) {
        list.removeAllViews();
        loadApps();
        PackageManager pm = getPackageManager();
        String f = filter.trim().toLowerCase(Locale.ROOT);
        int shown = 0;
        for (ResolveInfo ri : apps) {
            String label = ri.loadLabel(pm).toString();
            if (!f.isEmpty() && !label.toLowerCase(Locale.ROOT).contains(f)) continue;
            LinearLayout row = Ui.row(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int p = Ui.dp(this, 10);
            row.setPadding(p, p, p, p);
            row.setBackground(Ui.round(this, Ui.CARD, 0, 12));
            String key = ri.activityInfo.packageName + "/" + ri.activityInfo.name;
            Drawable d = icons.get(key);
            if (d == null) { d = ri.loadIcon(pm); icons.put(key, d); }
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(d);
            int s = Ui.dp(this, 36);
            row.addView(iv, new LinearLayout.LayoutParams(s, s));
            TextView t = Ui.text(this, label, 17, false, Ui.INK);
            t.setPadding(Ui.dp(this, 14), 0, 0, 0);
            Ui.addWeighted(row, t, 0);
            final String pkg = ri.activityInfo.packageName, cls = ri.activityInfo.name;
            row.setOnClickListener(v -> {
                try {
                    startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                            .setComponent(new ComponentName(pkg, cls))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
                } catch (Exception e) {
                    Toast.makeText(this, "Couldn't open " + label, Toast.LENGTH_SHORT).show();
                }
            });
            row.setOnLongClickListener(v -> {
                try {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg)));
                } catch (Exception ignored) {}
                return true;
            });
            Ui.add(list, row, 6);
            shown++;
        }
        if (shown == 0) Ui.add(list, Ui.text(this, "No apps match.", 15, false, Ui.MUT), 8);
    }

    // plan tab
    private void renderPlan() {
        JSONArray plan = st.plan();
        JSONObject chk = st.checks(Store.today());
        int done = 0;
        for (int i = 0; i < plan.length(); i++) if (chk.has(plan.optString(i))) done++;
        Ui.add(root, Ui.text(this, done + " of " + plan.length() + " done today", 18, true, Ui.INK), 16);
        Ui.add(root, Ui.text(this, "Long-press an item to remove it.", 13, false, Ui.MUT), 2);
        for (int i = 0; i < plan.length(); i++) {
            final String item = plan.optString(i);
            final int pos = i;
            CheckBox cb = new CheckBox(this);
            cb.setText(item);
            cb.setTextSize(16);
            cb.setTextColor(chk.has(item) ? Ui.MUT : Ui.INK);
            cb.setChecked(chk.has(item));
            cb.setButtonTintList(ColorStateList.valueOf(Ui.SUN));
            int p = Ui.dp(this, 10);
            cb.setPadding(p, p, p, p);
            cb.setMinHeight(Ui.dp(this, 52));
            cb.setBackground(Ui.round(this, Ui.CARD, Ui.LINE, 14));
            cb.setOnCheckedChangeListener((v, on) -> { st.setCheck(Store.today(), item, on); render(); });
            cb.setOnLongClickListener(v -> {
                JSONArray np = new JSONArray();
                JSONArray cur = st.plan();
                for (int j = 0; j < cur.length(); j++) if (j != pos) np.put(cur.optString(j));
                st.savePlan(np);
                Toast.makeText(this, "Removed", Toast.LENGTH_SHORT).show();
                render();
                return true;
            });
            Ui.add(root, cb, 8);
        }
        LinearLayout add = Ui.row(this);
        EditText in = new EditText(this);
        in.setHint("Add something");
        in.setHintTextColor(Ui.MUT);
        in.setTextColor(Ui.INK);
        in.setSingleLine(true);
        in.setBackground(Ui.round(this, Ui.CARD, Ui.LINE, 14));
        int p = Ui.dp(this, 12);
        in.setPadding(p, p, p, p);
        Ui.addWeighted(add, in, 0);
        Button b = Ui.button(this, "Add", false);
        b.setOnClickListener(v -> {
            String t = in.getText().toString().trim();
            if (t.isEmpty()) return;
            JSONArray cur = st.plan();
            cur.put(t);
            st.savePlan(cur);
            render();
        });
        add.addView(b);
        Ui.add(root, add, 12);
    }

    // workout tab
    private void renderWorkoutTab() {
        Workouts.Plan p = Workouts.today(st);
        LinearLayout c = Ui.card(this);
        c.addView(Ui.text(this, "Today's workout", 14, true, Ui.SUN2));
        Ui.add(c, Ui.text(this, p.name, 28, true, Ui.INK), 6);
        Ui.add(c, Ui.text(this, p.summary, 16, false, Ui.MUT), 6);
        boolean done = st.getB("wo_" + Store.today());
        if (done) Ui.add(c, Ui.text(this, "Done today. Well earned.", 16, true, Ui.OK), 10);
        Button go = Ui.button(this, done ? "Do it again" : "Start workout", !done);
        go.setOnClickListener(v -> startActivity(new Intent(this, WorkoutActivity.class)));
        Ui.add(c, go, 16);
        Ui.add(root, c, 16);
        Ui.add(root, Ui.text(this,
                "This week: Mon push · Tue easy run · Wed legs · Thu back and core · Fri full-body circuit · Sat run intervals · Sun mobility. Reps go up a little every week.",
                14, false, Ui.MUT), 12);
    }

    // journal tab
    private void renderJournal() {
        String[] prompts = {
                "What did I do today that the best version of me would do?",
                "Where did I react instead of think?",
                "What would he have done instead?"
        };
        Ui.add(root, Ui.text(this, "Ten minutes of honest review. This is how the third-person view gets trained.", 15, false, Ui.MUT), 16);
        String today = Store.today();
        for (int i = 0; i < prompts.length; i++) {
            Ui.add(root, Ui.text(this, prompts[i], 16, true, Ui.INK), 16);
            EditText e = new EditText(this);
            final String key = "j_" + today + "_" + i;
            e.setText(st.get(key, ""));
            e.setTextColor(Ui.INK);
            e.setTextSize(16);
            e.setMinLines(3);
            e.setGravity(Gravity.TOP | Gravity.START);
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setBackground(Ui.round(this, Ui.CARD, Ui.LINE, 14));
            int p = Ui.dp(this, 12);
            e.setPadding(p, p, p, p);
            e.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                public void onTextChanged(CharSequence s, int a, int b, int c) {}
                public void afterTextChanged(Editable s) { st.put(key, s.toString()); }
            });
            Ui.add(root, e, 6);
        }
        Ui.add(root, Ui.text(this, "Saves on this phone as you type.", 13, false, Ui.MUT), 8);
    }

    // ------------------------------------------------------------ helpers
    private boolean isDefaultHome() {
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        ResolveInfo ri = getPackageManager().resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY);
        return ri != null && ri.activityInfo != null && getPackageName().equals(ri.activityInfo.packageName);
    }

    static void openHomeSettings(Context c) {
        try {
            c.startActivity(new Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            try {
                c.startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception ignored) {}
        }
    }
}
