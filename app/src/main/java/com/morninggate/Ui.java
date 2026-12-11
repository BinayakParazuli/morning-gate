package com.morninggate;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
    static final int BG = 0xFF11121B;
    static final int CARD = 0xFF1A1C29;
    static final int INK = 0xFFECEAF2;
    static final int MUT = 0xFF9A9CB0;
    static final int SUN = 0xFFFF6B2C;
    static final int SUN2 = 0xFFFFB07A;
    static final int OK = 0xFF4ADE80;
    static final int BAD = 0xFFF87171;
    static final int LINE = 0xFF2A2D3E;
    static final int DARK_ON_SUN = 0xFF1A0D05;

    private Ui() {}

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static TextView text(Context c, String s, float sp, boolean bold, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLineSpacing(0f, 1.25f);
        return t;
    }

    static TextView serif(Context c, String s, float sp) {
        TextView t = text(c, s, sp, false, INK);
        t.setTypeface(Typeface.SERIF);
        t.setLineSpacing(0f, 1.4f);
        return t;
    }

    static GradientDrawable round(Context c, int fill, int stroke, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        if (stroke != 0) g.setStroke(dp(c, 1.5f), stroke);
        return g;
    }

    static Button button(Context c, String s, boolean primary) {
        Button b = new Button(c);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        b.setTextColor(primary ? DARK_ON_SUN : INK);
        if (primary) b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(round(c, primary ? SUN : 0x00000000, primary ? 0 : LINE, 14));
        b.setStateListAnimator(null);
        int p = dp(c, 14);
        b.setPadding(p, p, p, p);
        b.setMinHeight(dp(c, 52));
        return b;
    }

    static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        return l;
    }

    static LinearLayout card(Context c) {
        LinearLayout l = col(c);
        l.setBackground(round(c, CARD, LINE, 20));
        int p = dp(c, 18);
        l.setPadding(p, p, p, p);
        return l;
    }

    static void add(LinearLayout parent, View v, int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(parent.getContext(), topDp);
        parent.addView(v, lp);
    }

    static void addWeighted(LinearLayout parent, View v, int leftDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = dp(parent.getContext(), leftDp);
        parent.addView(v, lp);
    }
}
