package com.morninggate;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.LinkedHashMap;
import java.util.Map;

public class SettingsActivity extends Activity {
    private Store st;
    private final Map<String, EditText> fields = new LinkedHashMap<>();
    private EditText water;

    static final String[][] TIMES = {
            {"wake", "04:45", "Wake-up alarm"},
            {"breakfast", "08:00", "Breakfast"},
            {"focus", "09:30", "Deep work reminder"},
            {"lunch", "13:00", "Lunch"},
            {"snack", "16:30", "Snack"},
            {"dinner", "19:30", "Dinner"},
            {"bed", "22:00", "Lights out (night lock starts)"}
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        st = new Store(this);
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        LinearLayout root = Ui.col(this);
        int p = Ui.dp(this, 20);
        root.setPadding(p, Ui.dp(this, 28), p, Ui.dp(this, 40));
        sv.addView(root);
        setContentView(sv);

        Ui.add(root, Ui.text(this, "Settings", 34, true, Ui.INK), 0);
        Ui.add(root, Ui.text(this, "Times use 24-hour format, like 04:45 or 22:00.", 15, false, Ui.MUT), 6);

        for (String[] t : TIMES) {
            Ui.add(root, Ui.text(this, t[2], 15, true, Ui.INK), 16);
            EditText e = input(st.get(t[0], t[1]), InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_TIME);
            fields.put(t[0], e);
            Ui.add(root, e, 6);
        }
        Ui.add(root, Ui.text(this, "Water reminder every N hours", 15, true, Ui.INK), 16);
        water = input(String.valueOf(st.getI("waterHours", 2)), InputType.TYPE_CLASS_NUMBER);
        Ui.add(root, water, 6);

        Button save = Ui.button(this, "Save", true);
        save.setOnClickListener(v -> save());
        Ui.add(root, save, 20);

        TextView next = Ui.text(this, "Next scheduled: " + st.get("nextInfo", "nothing yet"), 14, false, Ui.MUT);
        Ui.add(root, next, 12);

        Ui.add(root, Ui.text(this, "Test it", 24, true, Ui.INK), 32);
        Button testAlarm = Ui.button(this, "Test the wake alarm in 1 minute", false);
        testAlarm.setOnClickListener(v -> {
            Scheduler.scheduleTestAlarm(this, System.currentTimeMillis() + 60_000L);
            Toast.makeText(this, "Alarm in 1 minute. Lock your phone and wait.", Toast.LENGTH_LONG).show();
        });
        Ui.add(root, testAlarm, 10);
        Button testVib = Ui.button(this, "Feel the reminder vibrations", false);
        testVib.setOnClickListener(v -> Notify.vibrate(this, Notify.WORKOUT));
        Ui.add(root, testVib, 10);

        Ui.add(root, Ui.text(this, "Redmi / MIUI setup", 24, true, Ui.INK), 32);
        Ui.add(root, Ui.text(this,
                "MIUI kills apps in the background, which breaks alarms. Open app settings below and set:\n\n"
                        + "1. Autostart: ON\n"
                        + "2. Battery saver: No restrictions\n"
                        + "3. Other permissions: Show on Lock screen, Display pop-up windows while running in background, Display pop-up window: all ON\n"
                        + "4. Notifications: allowed, with Lock screen notifications shown\n\n"
                        + "Then open Recent apps, pull Morning Gate down and tap the lock icon so MIUI won't clear it.",
                15, false, Ui.MUT), 8);
        Button appSettings = Ui.button(this, "Open app settings", false);
        appSettings.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            }
        });
        Ui.add(root, appSettings, 10);
        Button home = Ui.button(this, "Choose home screen app", false);
        home.setOnClickListener(v -> MainActivity.openHomeSettings(this));
        Ui.add(root, home, 10);
        Ui.add(root, Ui.text(this, "To stop using Morning Gate as your home screen, pick your old launcher (usually System launcher) here.", 14, false, Ui.MUT), 8);

        Button back = Ui.button(this, "Back", false);
        back.setOnClickListener(v -> finish());
        Ui.add(root, back, 28);
    }

    private EditText input(String value, int type) {
        EditText e = new EditText(this);
        e.setText(value);
        e.setInputType(type);
        e.setTextColor(Ui.INK);
        e.setTextSize(17);
        e.setSingleLine(true);
        e.setBackground(Ui.round(this, Ui.CARD, Ui.LINE, 12));
        int p = Ui.dp(this, 12);
        e.setPadding(p, p, p, p);
        return e;
    }

    private void save() {
        for (Map.Entry<String, EditText> en : fields.entrySet()) {
            String v = en.getValue().getText().toString().trim();
            int m = Store.parse(v);
            if (m < 0) {
                Toast.makeText(this, "Check the time format: " + v + " (use HH:MM)", Toast.LENGTH_LONG).show();
                return;
            }
        }
        for (Map.Entry<String, EditText> en : fields.entrySet()) {
            st.put(en.getKey(), Store.fmt(Store.parse(en.getValue().getText().toString())));
        }
        int wh = 2;
        try { wh = Math.max(1, Math.min(6, Integer.parseInt(water.getText().toString().trim()))); } catch (Exception ignored) {}
        st.putI("waterHours", wh);
        Scheduler.scheduleNext(this);
        Toast.makeText(this, "Saved. Next: " + st.get("nextInfo", ""), Toast.LENGTH_LONG).show();
    }
}
