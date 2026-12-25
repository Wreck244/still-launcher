package com.still.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Loads and caches launchable apps on a single background thread so the UI never stutters.
 * Uses only ACTION_MAIN + CATEGORY_LAUNCHER queries (no QUERY_ALL_PACKAGES permission).
 */
final class AppRepository {
    interface Callback {
        void onAppsLoaded(List<AppEntry> apps);
    }

    private static final AppRepository INSTANCE = new AppRepository();

    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "still-app-loader");
        t.setPriority(Thread.NORM_PRIORITY - 1);
        return t;
    });
    private volatile Handler mainHandler;

    private volatile List<AppEntry> cachedApps = Collections.emptyList();
    private volatile Map<String, AppEntry> cachedByKey = Collections.emptyMap();
    private volatile boolean dirty = true;

    private AppRepository() {
    }

    private Handler handler() {
        Handler h = mainHandler;
        if (h == null) {
            h = new Handler(Looper.getMainLooper());
            mainHandler = h;
        }
        return h;
    }

    static AppRepository get() {
        return INSTANCE;
    }

    void markDirty() {
        dirty = true;
    }

    List<AppEntry> getCachedApps() {
        return cachedApps;
    }

    AppEntry findByKey(String key) {
        return cachedByKey.get(key);
    }

    void loadApps(Context context, boolean forceReload, Callback callback) {
        final Context appContext = context.getApplicationContext();
        if (!forceReload && !dirty && !cachedApps.isEmpty()) {
            handler().post(() -> callback.onAppsLoaded(cachedApps));
            return;
        }
        executor.execute(() -> {
            List<AppEntry> loaded = queryLaunchableApps(appContext);
            Map<String, AppEntry> map = new HashMap<>(loaded.size() * 2);
            for (AppEntry entry : loaded) {
                map.put(entry.componentKey, entry);
            }
            cachedApps = Collections.unmodifiableList(loaded);
            cachedByKey = Collections.unmodifiableMap(map);
            dirty = false;
            handler().post(() -> callback.onAppsLoaded(cachedApps));
        });
    }

    static List<String> pickDefaultFavorites(List<AppEntry> apps) {
        String[] keywords = {"phone", "dialer", "messages", "sms", "camera", "browser", "chrome", "firefox", "notes", "keep", "settings"};
        LinkedHashMap<String, Boolean> chosen = new LinkedHashMap<>();
        int maxDefaults = 5;

        for (String kw : keywords) {
            if (chosen.size() >= maxDefaults) {
                break;
            }
            for (AppEntry app : apps) {
                if (chosen.containsKey(app.componentKey)) {
                    continue;
                }
                if (app.normalizedLabel.equals(kw)
                        || app.normalizedLabel.startsWith(kw + " ")
                        || app.packageName.toLowerCase(Locale.ROOT).contains(kw)) {
                    chosen.put(app.componentKey, Boolean.TRUE);
                    break;
                }
            }
        }
        if (chosen.isEmpty()) {
            for (AppEntry app : apps) {
                chosen.put(app.componentKey, Boolean.TRUE);
                if (chosen.size() >= maxDefaults) {
                    break;
                }
            }
        }
        return new ArrayList<>(chosen.keySet());
    }

    private static List<AppEntry> queryLaunchableApps(Context context) {
        PackageManager pm = context.getPackageManager();
        String selfPkg = context.getPackageName();

        Intent query = new Intent(Intent.ACTION_MAIN);
        query.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> resolved;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                resolved = pm.queryIntentActivities(query, PackageManager.ResolveInfoFlags.of(0L));
            } else {
                resolved = pm.queryIntentActivities(query, 0);
            }
        } catch (Throwable ignored) {
            return Collections.emptyList();
        }
        if (resolved == null) {
            return Collections.emptyList();
        }

        List<AppEntry> apps = new ArrayList<>(resolved.size());
        Map<String, Boolean> seen = new HashMap<>(resolved.size() * 2);
        for (ResolveInfo info : resolved) {
            if (info == null || info.activityInfo == null) {
                continue;
            }
            String pkg = info.activityInfo.packageName;
            String activity = info.activityInfo.name;
            if (pkg == null || activity == null || pkg.equals(selfPkg)) {
                continue;
            }
            String key = pkg + "/" + activity;
            if (seen.put(key, Boolean.TRUE) != null) {
                continue;
            }
            String label = pkg;
            try {
                CharSequence rawLabel = info.loadLabel(pm);
                if (rawLabel != null) {
                    String trimmed = rawLabel.toString().trim();
                    if (!trimmed.isEmpty()) {
                        label = trimmed;
                    }
                }
            } catch (Throwable ignored) {
                label = pkg;
            }
            apps.add(new AppEntry(label, pkg, activity));
        }

        Collator collator = Collator.getInstance(Locale.getDefault());
        collator.setStrength(Collator.PRIMARY);
        apps.sort((a, b) -> {
            int cmp = collator.compare(a.label, b.label);
            return cmp != 0 ? cmp : a.packageName.compareTo(b.packageName);
        });
        return apps;
    }
}
