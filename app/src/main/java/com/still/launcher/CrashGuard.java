package com.still.launcher;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.Toast;

import java.io.PrintWriter;
import java.io.StringWriter;

/**
 * Local-only crash guard. Saves an uncaught exception trace in private SharedPreferences
 * (never sent online) so any device-specific issue can be diagnosed cleanly instead of failing silently.
 */
final class CrashGuard {
    private static final String PREF_NAME = "still_crash_guard";
    private static final String KEY_LAST_TRACE = "last_trace";
    private static volatile boolean installed;

    private CrashGuard() {
    }

    static void install(Context context) {
        if (installed) {
            return;
        }
        final Context appContext = context.getApplicationContext();
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            try {
                StringWriter sw = new StringWriter();
                PrintWriter pw = new PrintWriter(sw);
                pw.println("Thread: " + thread.getName());
                pw.println("SDK: " + android.os.Build.VERSION.SDK_INT
                        + " (" + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL + ")");
                throwable.printStackTrace(pw);
                pw.flush();
                String trace = sw.toString();
                if (trace.length() > 4000) {
                    trace = trace.substring(0, 4000);
                }
                SharedPreferences sp = appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
                sp.edit().putString(KEY_LAST_TRACE, trace).commit();
            } catch (Throwable ignored) {
            }
            if (previous != null) {
                previous.uncaughtException(thread, throwable);
            }
        });
        installed = true;
    }

    static String consumeLastTrace(Context context) {
        try {
            SharedPreferences sp = context.getApplicationContext()
                    .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            String trace = sp.getString(KEY_LAST_TRACE, null);
            if (trace != null && !trace.isEmpty()) {
                sp.edit().remove(KEY_LAST_TRACE).apply();
                return trace;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    static void showIfCrashed(Activity activity, ThemePalette palette) {
        String trace = consumeLastTrace(activity);
        if (trace == null) {
            return;
        }
        UiDialogs.showActionSheet(
                activity,
                palette,
                new Prefs(activity).getFontId(),
                "Previous Error Details",
                trace,
                new UiDialogs.ActionItem("Copy details", "Copy error log to clipboard", () -> {
                    try {
                        ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(ClipData.newPlainText("Still Crash Log", trace));
                            Toast.makeText(activity, "Copied error log", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Throwable ignored) {
                    }
                })
        );
    }
}
