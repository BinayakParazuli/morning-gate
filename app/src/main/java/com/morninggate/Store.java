package com.morninggate;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

final class Store {
    static final String[] DEFAULT_PLAN = {
            "Wake at the same time every day",
            "Morning gate: read, act, quiz",
            "Today's workout",
            "Cold shower",
            "Deep work: phone in another room",
            "Urge to check her profile? Name it, wait 10 min",
            "One act of courage",
            "Smoke less than yesterday",
            "Drink 8 glasses of water",
            "10-minute journal",
            "Lights out on time"
    };

    final SharedPreferences p;

    Store(Context c) {
        p = c.getSharedPreferences("mg", Context.MODE_PRIVATE);
    }

    static String today() {
        return LocalDate.now().toString();
    }

    static int nowMin() {
        LocalTime t = LocalTime.now();
        return t.getHour() * 60 + t.getMinute();
    }

    String get(String k, String d) { return p.getString(k, d); }
    void put(String k, String v) { p.edit().putString(k, v).apply(); }
    long getL(String k) { return p.getLong(k, 0L); }
    void putL(String k, long v) { p.edit().putLong(k, v).apply(); }
    boolean getB(String k) { return p.getBoolean(k, false); }
    void putB(String k, boolean v) { p.edit().putBoolean(k, v).apply(); }
    int getI(String k, int d) { return p.getInt(k, d); }
    void putI(String k, int v) { p.edit().putInt(k, v).apply(); }

    // ---- gate history ----
    JSONObject done() {
        try { return new JSONObject(get("done", "{}")); } catch (JSONException e) { return new JSONObject(); }
    }

    void markDone(String date, int idx) {
        JSONObject d = done();
        try { d.put(date, idx); } catch (JSONException ignored) {}
        put("done", d.toString());
    }

    boolean isDone(String date) { return done().has(date); }

    List<String> doneDates() {
        JSONObject d = done();
        List<String> l = new ArrayList<>();
        Iterator<String> it = d.keys();
        while (it.hasNext()) l.add(it.next());
        Collections.sort(l);
        return l;
    }

    List<Integer> doneIndices() {
        JSONObject d = done();
        List<Integer> out = new ArrayList<>();
        for (String k : doneDates()) out.add(d.optInt(k));
        return out;
    }

    int streak() {
        JSONObject d = done();
        LocalDate x = LocalDate.now();
        if (!d.has(x.toString())) x = x.minusDays(1);
        int n = 0;
        while (d.has(x.toString())) { n++; x = x.minusDays(1); }
        return n;
    }

    // ---- times ----
    static int parse(String s) {
        try {
            String[] a = s.trim().split(":");
            int h = Integer.parseInt(a[0].trim()), m = Integer.parseInt(a[1].trim());
            if (h < 0 || h > 23 || m < 0 || m > 59) return -1;
            return h * 60 + m;
        } catch (Exception e) {
            return -1;
        }
    }

    static String fmt(int m) {
        m = ((m % 1440) + 1440) % 1440;
        return String.format(Locale.US, "%02d:%02d", m / 60, m % 60);
    }

    int minutes(String key, String def) {
        int m = parse(get(key, def));
        return m < 0 ? parse(def) : m;
    }

    int wake() { return minutes("wake", "04:45"); }
    int bed() { return minutes("bed", "22:00"); }

    boolean isNight(int m) {
        int w = wake(), b = bed();
        if (b == w) return false;
        return b > w ? (m >= b || m < w) : (m >= b && m < w);
    }

    long startDay() {
        long s = getL("startDay");
        if (s == 0) {
            s = LocalDate.now().toEpochDay();
            putL("startDay", s);
        }
        return s;
    }

    // ---- plan ----
    JSONArray plan() {
        String raw = get("plan", null);
        if (raw != null) {
            try { return new JSONArray(raw); } catch (JSONException ignored) {}
        }
        JSONArray a = new JSONArray();
        for (String s : DEFAULT_PLAN) a.put(s);
        put("plan", a.toString());
        return a;
    }

    void savePlan(JSONArray a) { put("plan", a.toString()); }

    JSONObject checks(String date) {
        try { return new JSONObject(get("chk_" + date, "{}")); } catch (JSONException e) { return new JSONObject(); }
    }

    void setCheck(String date, String item, boolean on) {
        JSONObject o = checks(date);
        try { if (on) o.put(item, true); else o.remove(item); } catch (JSONException ignored) {}
        put("chk_" + date, o.toString());
    }
}
