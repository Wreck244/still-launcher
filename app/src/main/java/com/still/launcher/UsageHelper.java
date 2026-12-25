package com.still.launcher;

import android.app.AppOpsManager;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.os.Build;
import android.os.Process;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 100% offline screen-time reader powered by Android's local UsageStatsManager.
 * No usage data ever leaves the device.
 */
final class UsageHelper {
    static final class AppUsage {
        final String packageName;
        final String label;
        final long durationMs;

        AppUsage(String packageName, String label, long durationMs) {
            this.packageName = packageName;
            this.label = label;
            this.durationMs = durationMs;
        }
    }

    static final class Report {
        final long totalMs;
        final List<AppUsage> entries;

        Report(long totalMs, List<AppUsage> entries) {
            this.totalMs = totalMs;
            this.entries = entries;
        }
    }

    private UsageHelper() {
    }

    static boolean hasUsageAccess(Context context) {
        try {
            AppOpsManager appOps = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
            if (appOps == null) {
                return false;
            }
            int mode;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                mode = appOps.unsafeCheckOpNoThrow(
                        AppOpsManager.OPSTR_GET_USAGE_STATS,
                        Process.myUid(),
                        context.getPackageName()
                );
            } else {
                mode = appOps.checkOpNoThrow(
                        AppOpsManager.OPSTR_GET_USAGE_STATS,
                        Process.myUid(),
                        context.getPackageName()
                );
            }
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Throwable ignored) {
            return false;
        }
    }

    static Report queryUsage(Context context, int daysBack, List<AppEntry> knownApps, Prefs prefs) {
        if (!hasUsageAccess(context)) {
            return new Report(0L, Collections.emptyList());
        }
        try {
            UsageStatsManager usm = (UsageStatsManager) context.getSystemService(Context.USAGE_STATS_SERVICE);
            if (usm == null) {
                return new Report(0L, Collections.emptyList());
            }

            long end = System.currentTimeMillis();
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(end);
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            if (daysBack > 1) {
                cal.add(Calendar.DAY_OF_YEAR, -(daysBack - 1));
            }
            long start = cal.getTimeInMillis();

            int interval = daysBack > 1 ? UsageStatsManager.INTERVAL_WEEKLY : UsageStatsManager.INTERVAL_DAILY;
            List<UsageStats> raw = usm.queryUsageStats(interval, start, end);
            if (raw == null || raw.isEmpty()) {
                return new Report(0L, Collections.emptyList());
            }

            Map<String, String> labelByPkg = new HashMap<>(knownApps.size() * 2);
            for (AppEntry app : knownApps) {
                if (!labelByPkg.containsKey(app.packageName)) {
                    labelByPkg.put(app.packageName, prefs.getDisplayLabel(app));
                }
            }

            String selfPkg = context.getPackageName();
            Map<String, Long> totals = new HashMap<>();
            for (UsageStats stat : raw) {
                if (stat == null) {
                    continue;
                }
                String pkg = stat.getPackageName();
                if (pkg == null || pkg.equals(selfPkg)) {
                    continue;
                }
                long fg = stat.getTotalTimeInForeground();
                if (fg < 30_000L) {
                    continue; // Ignore tiny sub-30s blips.
                }
                Long existing = totals.get(pkg);
                totals.put(pkg, existing == null ? fg : existing + fg);
            }

            List<AppUsage> entries = new ArrayList<>(totals.size());
            long totalMs = 0L;
            for (Map.Entry<String, Long> e : totals.entrySet()) {
                String pkg = e.getKey();
                if (!labelByPkg.containsKey(pkg)) {
                    continue; // Only show launchable user apps.
                }
                long ms = e.getValue();
                totalMs += ms;
                entries.add(new AppUsage(pkg, labelByPkg.get(pkg), ms));
            }

            entries.sort((a, b) -> Long.compare(b.durationMs, a.durationMs));
            return new Report(totalMs, entries);
        } catch (Throwable ignored) {
            return new Report(0L, Collections.emptyList());
        }
    }

    static String formatDuration(long ms) {
        if (ms <= 0L) {
            return "0m";
        }
        long totalMinutes = ms / 60_000L;
        if (totalMinutes < 1L) {
            return "<1m";
        }
        long hours = totalMinutes / 60L;
        long minutes = totalMinutes % 60L;
        if (hours == 0L) {
            return minutes + "m";
        }
        if (minutes == 0L) {
            return hours + "h";
        }
        return String.format(Locale.ROOT, "%dh %dm", hours, minutes);
    }
}
