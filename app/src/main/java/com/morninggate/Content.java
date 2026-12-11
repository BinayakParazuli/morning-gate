package com.morninggate;

import android.content.Context;

import org.json.JSONArray;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

final class Content {
    private static JSONArray cache;

    private Content() {}

    static JSONArray all(Context c) {
        if (cache == null) {
            try (InputStream in = c.getAssets().open("readings.json")) {
                ByteArrayOutputStream o = new ByteArrayOutputStream();
                byte[] b = new byte[8192];
                int n;
                while ((n = in.read(b)) > 0) o.write(b, 0, n);
                cache = new JSONArray(new String(o.toByteArray(), StandardCharsets.UTF_8));
            } catch (Exception e) {
                cache = new JSONArray();
            }
        }
        return cache;
    }
}
