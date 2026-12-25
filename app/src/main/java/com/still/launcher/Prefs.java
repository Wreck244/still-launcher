package com.still.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.Gravity;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 100% local SharedPreferences storage. No cloud backup, no network sync, no telemetry.
 */
final class Prefs {
    static final int MAX_FAVORITES = 8;

    static final int ALIGN_LEFT = 0;
    static final int ALIGN_CENTER = 1;
    static final int ALIGN_RIGHT = 2;

    static final int TEXT_SMALL = 0;
    static final int TEXT_MEDIUM = 1;
    static final int TEXT_LARGE = 2;

    private static final String PREF_NAME = "still_launcher_prefs";
    private static final String KEY_THEME = "theme";
    private static final String KEY_ALIGNMENT = "alignment";
    private static final String KEY_TEXT_SIZE = "text_size";
    private static final String KEY_SHOW_BATTERY = "show_battery";
    private static final String KEY_SHOW_DATE = "show_date";
    private static final String KEY_AUTO_KEYBOARD = "auto_keyboard";
    private static final String KEY_AUTO_LAUNCH = "auto_launch_single";
    private static final String KEY_SWIPE_SHORTCUTS = "swipe_shortcuts";
    private static final String KEY_FAVORITES = "favorites_csv";
    private static final String KEY_FAVORITES_INITIALIZED = "favorites_init";
    private static final String KEY_HIDDEN = "hidden_apps";
    private static final String SEP = "\n";

    private final SharedPreferences sp;

    Prefs(Context context) {
        this.sp = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    int getThemeId() {
        return sp.getInt(KEY_THEME, ThemePalette.THEME_OLED);
    }

    void setThemeId(int themeId) {
        sp.edit().putInt(KEY_THEME, themeId).apply();
    }

    int getAlignment() {
        return sp.getInt(KEY_ALIGNMENT, ALIGN_LEFT);
    }

    void setAlignment(int alignment) {
        sp.edit().putInt(KEY_ALIGNMENT, alignment).apply();
    }

    int getHorizontalGravity() {
        switch (getAlignment()) {
            case ALIGN_CENTER:
                return Gravity.CENTER_HORIZONTAL;
            case ALIGN_RIGHT:
                return Gravity.END;
            case ALIGN_LEFT:
            default:
                return Gravity.START;
        }
    }

    int getTextSizeMode() {
        return sp.getInt(KEY_TEXT_SIZE, TEXT_MEDIUM);
    }

    void setTextSizeMode(int mode) {
        sp.edit().putInt(KEY_TEXT_SIZE, mode).apply();
    }

    float getFavoriteTextSp() {
        switch (getTextSizeMode()) {
            case TEXT_SMALL:
                return 20f;
            case TEXT_LARGE:
                return 28f;
            case TEXT_MEDIUM:
            default:
                return 24f;
        }
    }

    float getDrawerTextSp() {
        switch (getTextSizeMode()) {
            case TEXT_SMALL:
                return 17f;
            case TEXT_LARGE:
                return 22f;
            case TEXT_MEDIUM:
            default:
                return 19f;
        }
    }

    float getClockTextSp() {
        switch (getTextSizeMode()) {
            case TEXT_SMALL:
                return 52f;
            case TEXT_LARGE:
                return 72f;
            case TEXT_MEDIUM:
            default:
                return 62f;
        }
    }

    boolean isShowBattery() {
        return sp.getBoolean(KEY_SHOW_BATTERY, true);
    }

    void setShowBattery(boolean value) {
        sp.edit().putBoolean(KEY_SHOW_BATTERY, value).apply();
    }

    boolean isShowDate() {
        return sp.getBoolean(KEY_SHOW_DATE, true);
    }

    void setShowDate(boolean value) {
        sp.edit().putBoolean(KEY_SHOW_DATE, value).apply();
    }

    boolean isAutoKeyboard() {
        return sp.getBoolean(KEY_AUTO_KEYBOARD, false);
    }

    void setAutoKeyboard(boolean value) {
        sp.edit().putBoolean(KEY_AUTO_KEYBOARD, value).apply();
    }

    boolean isAutoLaunchSingle() {
        return sp.getBoolean(KEY_AUTO_LAUNCH, true);
    }

    void setAutoLaunchSingle(boolean value) {
        sp.edit().putBoolean(KEY_AUTO_LAUNCH, value).apply();
    }

    boolean isSwipeShortcutsEnabled() {
        return sp.getBoolean(KEY_SWIPE_SHORTCUTS, true);
    }

    void setSwipeShortcutsEnabled(boolean value) {
        sp.edit().putBoolean(KEY_SWIPE_SHORTCUTS, value).apply();
    }

    boolean isFavoritesInitialized() {
        return sp.getBoolean(KEY_FAVORITES_INITIALIZED, false);
    }

    List<String> getFavorites() {
        String raw = sp.getString(KEY_FAVORITES, "");
        List<String> result = new ArrayList<>();
        if (raw == null || raw.isEmpty()) {
            return result;
        }
        String[] parts = raw.split(SEP);
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        for (String p : parts) {
            String trimmed = p.trim();
            if (!trimmed.isEmpty() && seen.add(trimmed)) {
                result.add(trimmed);
                if (result.size() >= MAX_FAVORITES) {
                    break;
                }
            }
        }
        return result;
    }

    void setFavorites(List<String> keys) {
        StringBuilder sb = new StringBuilder();
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        int count = 0;
        for (String key : keys) {
            if (key == null || key.trim().isEmpty()) {
                continue;
            }
            if (seen.add(key.trim())) {
                if (count > 0) {
                    sb.append(SEP);
                }
                sb.append(key.trim());
                count++;
                if (count >= MAX_FAVORITES) {
                    break;
                }
            }
        }
        sp.edit()
                .putString(KEY_FAVORITES, sb.toString())
                .putBoolean(KEY_FAVORITES_INITIALIZED, true)
                .apply();
    }

    boolean addFavorite(String key) {
        List<String> favs = getFavorites();
        if (favs.contains(key)) {
            return true;
        }
        if (favs.size() >= MAX_FAVORITES) {
            return false;
        }
        favs.add(key);
        setFavorites(favs);
        return true;
    }

    void removeFavorite(String key) {
        List<String> favs = getFavorites();
        if (favs.remove(key)) {
            setFavorites(favs);
        }
    }

    void moveFavorite(String key, int delta) {
        List<String> favs = getFavorites();
        int idx = favs.indexOf(key);
        int target = idx + delta;
        if (idx < 0 || target < 0 || target >= favs.size()) {
            return;
        }
        String item = favs.remove(idx);
        favs.add(target, item);
        setFavorites(favs);
    }

    void resetFavorites() {
        sp.edit()
                .remove(KEY_FAVORITES)
                .putBoolean(KEY_FAVORITES_INITIALIZED, false)
                .apply();
    }

    Set<String> getHiddenApps() {
        Set<String> saved = sp.getStringSet(KEY_HIDDEN, null);
        return saved == null ? new LinkedHashSet<>() : new LinkedHashSet<>(saved);
    }

    boolean isHidden(String key) {
        return getHiddenApps().contains(key);
    }

    void setHidden(String key, boolean hidden) {
        Set<String> current = getHiddenApps();
        if (hidden) {
            current.add(key);
            removeFavorite(key);
        } else {
            current.remove(key);
        }
        sp.edit().putStringSet(KEY_HIDDEN, current).apply();
    }
}
