package com.lynkco.npatch.cred;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.Iterator;

/**
 * Local store owned by the module app. The Xposed module running inside the
 * target app talks to it through {@link CredentialProvider}.
 */
final class CredStore {
    private static final String PREFS = "lynkco_cred_store";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_SESSION = "session_json";
    private static final String KEY_STATUS = "status_json";
    private static final String KEY_UPDATED_AT = "updated_at";
    private static final String KEY_STATUS_AT = "status_at";
    private static final String KEY_GUARD_ENABLED = "kiwi_guard_enabled";
    private static final String KEY_GUARD_SCRIPT = "kiwi_guard_script";

    private CredStore() {
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static boolean isEnabled(Context ctx) {
        return prefs(ctx).getBoolean(KEY_ENABLED, true);
    }

    static void setEnabled(Context ctx, boolean enabled) {
        prefs(ctx).edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    static String getSessionJson(Context ctx) {
        return prefs(ctx).getString(KEY_SESSION, "");
    }

    static long getUpdatedAt(Context ctx) {
        return prefs(ctx).getLong(KEY_UPDATED_AT, 0L);
    }

    static String getStatusJson(Context ctx) {
        return prefs(ctx).getString(KEY_STATUS, "");
    }

    static long getStatusAt(Context ctx) {
        return prefs(ctx).getLong(KEY_STATUS_AT, 0L);
    }

    static boolean mergeSession(Context ctx, String incoming) {
        if (incoming == null || incoming.trim().isEmpty()) {
            return false;
        }
        try {
            JSONObject in = new JSONObject(incoming);
            JSONObject merged = new JSONObject();
            String existing = getSessionJson(ctx);
            if (!existing.trim().isEmpty()) {
                try {
                    JSONObject old = new JSONObject(existing);
                    Iterator<String> oit = old.keys();
                    while (oit.hasNext()) {
                        String k = oit.next();
                        merged.put(k, old.opt(k));
                    }
                } catch (Throwable ignored) {
                }
            }
            Iterator<String> it = in.keys();
            while (it.hasNext()) {
                String k = it.next();
                Object v = in.opt(k);
                if (v == null) {
                    continue;
                }
                if (v instanceof String) {
                    String s = ((String) v).trim();
                    if (s.isEmpty() || "null".equalsIgnoreCase(s)) {
                        continue;
                    }
                }
                merged.put(k, v);
            }
            prefs(ctx).edit()
                    .putString(KEY_SESSION, merged.toString())
                    .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
                    .apply();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    static void setStatus(Context ctx, String json) {
        if (json == null) {
            return;
        }
        prefs(ctx).edit()
                .putString(KEY_STATUS, json)
                .putLong(KEY_STATUS_AT, System.currentTimeMillis())
                .apply();
    }

    static void clearSession(Context ctx) {
        prefs(ctx).edit()
                .remove(KEY_SESSION)
                .remove(KEY_UPDATED_AT)
                .apply();
    }

    static boolean isGuardEnabled(Context ctx) {
        return prefs(ctx).getBoolean(KEY_GUARD_ENABLED, true);
    }

    static void setGuardEnabled(Context ctx, boolean enabled) {
        prefs(ctx).edit().putBoolean(KEY_GUARD_ENABLED, enabled).apply();
    }

    /** Custom kiwi_guard.js text; empty string means "use bundled asset". */
    static String getGuardScript(Context ctx) {
        return prefs(ctx).getString(KEY_GUARD_SCRIPT, "");
    }

    static void setGuardScript(Context ctx, String script) {
        if (script == null || script.trim().isEmpty()) {
            prefs(ctx).edit().remove(KEY_GUARD_SCRIPT).apply();
        } else {
            prefs(ctx).edit().putString(KEY_GUARD_SCRIPT, script).apply();
        }
    }

    static void clearGuardScript(Context ctx) {
        prefs(ctx).edit().remove(KEY_GUARD_SCRIPT).apply();
    }
}
