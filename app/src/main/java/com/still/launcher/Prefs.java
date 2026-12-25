package com.still.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.Gravity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 100% local SharedPreferences configuration with offline JSON backup/restore.
 */
final class Prefs {
    static final int MAX_FAVORITES = 8;
    static final int MAX_RECENTS = 4;

    static final int ALIGN_LEFT = 0;
    static final int ALIGN_CENTER = 1;
    static final int ALIGN_RIGHT = 2;

    static final int TEXT_SMALL = 0;
    static final int TEXT_MEDIUM = 1;
    static final int TEXT_LARGE = 2;

    static final int CLOCK_CLASSIC = 0;
    static final int CLOCK_STACKED = 1;
    static final int CLOCK_COMPACT = 2;

    private static final String PREF_NAME = "still_launcher_prefs";
    private static final String KEY_THEME = "theme";
    private static final String KEY_FONT = "font_style";
    private static final String KEY_CLOCK_STYLE = "clock_style";
    private static final String KEY_ALIGNMENT = "alignment";
    private static final String KEY_TEXT_SIZE = "text_size";
    private static final String KEY_ICON_MODE = "icon_mode";
    private static final String KEY_SHOW_BATTERY = "show_battery";
    private static final String KEY_SHOW_DATE = "show_date";
    private static final String KEY_SHOW_USAGE_BADGE = "show_usage_badge";
    private static final String KEY_SHOW_RECENTS = "show_recents";
    private static final String KEY_DOUBLE_TAP_LOCK = "double_tap_lock";
    private static final String KEY_USE_WALLPAPER = "use_wallpaper";
    private static final String KEY_WALLPAPER_DIM = "wallpaper_dim";
    private static final String KEY_AUTO_KEYBOARD = "auto_keyboard";
    private static final String KEY_AUTO_LAUNCH = "auto_launch_single";
    private static final String KEY_SWIPE_SHORTCUTS = "swipe_shortcuts";
    private static final String KEY_SWIPE_LEFT_APP = "swipe_left_app";
    private static final String KEY_SWIPE_RIGHT_APP = "swipe_right_app";
    private static final String KEY_FOCUS_NOTE = "focus_note";
    private static final String KEY_FAVORITES = "favorites_csv";
    private static final String KEY_FAVORITES_INITIALIZED = "favorites_init";
    private static final String KEY_HIDDEN = "hidden_apps";
    private static final String KEY_FROZEN = "frozen_apps";
    private static final String KEY_RECENTS = "recent_apps_csv";
    private static final String KEY_ALIASES = "app_aliases_json";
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

    int getFontId() {
        return FontStyle.clamp(sp.getInt(KEY_FONT, FontStyle.FONT_SANS));
    }

    void setFontId(int fontId) {
        sp.edit().putInt(KEY_FONT, FontStyle.clamp(fontId)).apply();
    }

    int getClockStyle() {
        return sp.getInt(KEY_CLOCK_STYLE, CLOCK_CLASSIC);
    }

    void setClockStyle(int style) {
        sp.edit().putInt(KEY_CLOCK_STYLE, style).apply();
    }

    String getClockStyleName() {
        switch (getClockStyle()) {
            case CLOCK_STACKED:
                return "Stacked";
            case CLOCK_COMPACT:
                return "Compact";
            case CLOCK_CLASSIC:
            default:
                return "Classic";
        }
    }

    int getIconMode() {
        return sp.getInt(KEY_ICON_MODE, IconCache.MODE_COLOR);
    }

    void setIconMode(int mode) {
        sp.edit().putInt(KEY_ICON_MODE, mode).apply();
    }

    String getIconModeName() {
        switch (getIconMode()) {
            case IconCache.MODE_COLOR:
                return "Color";
            case IconCache.MODE_MONO:
                return "Mono";
            case IconCache.MODE_OFF:
            default:
                return "Off";
        }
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
                return 19f;
            case TEXT_LARGE:
                return 26f;
            case TEXT_MEDIUM:
            default:
                return 22f;
        }
    }

    float getDrawerTextSp() {
        switch (getTextSizeMode()) {
            case TEXT_SMALL:
                return 16f;
            case TEXT_LARGE:
                return 21f;
            case TEXT_MEDIUM:
            default:
                return 18f;
        }
    }

    float getClockTextSp() {
        int style = getClockStyle();
        if (style == CLOCK_COMPACT) {
            return getTextSizeMode() == TEXT_LARGE ? 46f : (getTextSizeMode() == TEXT_SMALL ? 34f : 40f);
        }
        if (style == CLOCK_STACKED) {
            return getTextSizeMode() == TEXT_LARGE ? 78f : (getTextSizeMode() == TEXT_SMALL ? 56f : 66f);
        }
        return getTextSizeMode() == TEXT_LARGE ? 70f : (getTextSizeMode() == TEXT_SMALL ? 50f : 60f);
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

    boolean isShowUsageBadge() {
        return sp.getBoolean(KEY_SHOW_USAGE_BADGE, true);
    }

    void setShowUsageBadge(boolean value) {
        sp.edit().putBoolean(KEY_SHOW_USAGE_BADGE, value).apply();
    }

    boolean isShowRecents() {
        return sp.getBoolean(KEY_SHOW_RECENTS, true);
    }

    void setShowRecents(boolean value) {
        sp.edit().putBoolean(KEY_SHOW_RECENTS, value).apply();
    }

    boolean isDoubleTapLock() {
        return sp.getBoolean(KEY_DOUBLE_TAP_LOCK, true);
    }

    void setDoubleTapLock(boolean value) {
        sp.edit().putBoolean(KEY_DOUBLE_TAP_LOCK, value).apply();
    }

    boolean isUseWallpaper() {
        return sp.getBoolean(KEY_USE_WALLPAPER, false);
    }

    void setUseWallpaper(boolean value) {
        sp.edit().putBoolean(KEY_USE_WALLPAPER, value).apply();
    }

    int getWallpaperDim() {
        return sp.getInt(KEY_WALLPAPER_DIM, 45);
    }

    void setWallpaperDim(int percent) {
        int clamped = Math.max(0, Math.min(85, percent));
        sp.edit().putInt(KEY_WALLPAPER_DIM, clamped).apply();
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

    String getSwipeLeftApp() {
        return sp.getString(KEY_SWIPE_LEFT_APP, "");
    }

    void setSwipeLeftApp(String key) {
        sp.edit().putString(KEY_SWIPE_LEFT_APP, key == null ? "" : key).apply();
    }

    String getSwipeRightApp() {
        return sp.getString(KEY_SWIPE_RIGHT_APP, "");
    }

    void setSwipeRightApp(String key) {
        sp.edit().putString(KEY_SWIPE_RIGHT_APP, key == null ? "" : key).apply();
    }

    String getFocusNote() {
        return sp.getString(KEY_FOCUS_NOTE, "");
    }

    void setFocusNote(String note) {
        sp.edit().putString(KEY_FOCUS_NOTE, note == null ? "" : note.trim()).apply();
    }

    boolean isFavoritesInitialized() {
        return sp.getBoolean(KEY_FAVORITES_INITIALIZED, false);
    }

    List<String> getFavorites() {
        return readKeyList(KEY_FAVORITES, MAX_FAVORITES);
    }

    void setFavorites(List<String> keys) {
        writeKeyList(KEY_FAVORITES, keys, MAX_FAVORITES, true);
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

    List<String> getRecentApps() {
        return readKeyList(KEY_RECENTS, MAX_RECENTS);
    }

    void recordRecentLaunch(String key) {
        if (key == null || key.isEmpty()) {
            return;
        }
        List<String> list = getRecentApps();
        list.remove(key);
        list.add(0, key);
        writeKeyList(KEY_RECENTS, list, MAX_RECENTS, false);
    }

    Set<String> getHiddenApps() {
        Set<String> saved = sp.getStringSet(KEY_HIDDEN, null);
        return saved == null ? new LinkedHashSet<>() : new LinkedHashSet<>(saved);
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

    Set<String> getFrozenApps() {
        Set<String> saved = sp.getStringSet(KEY_FROZEN, null);
        return saved == null ? new LinkedHashSet<>() : new LinkedHashSet<>(saved);
    }

    boolean isFrozen(String pkg) {
        return getFrozenApps().contains(pkg);
    }

    void setFrozen(String pkg, boolean frozen) {
        Set<String> current = getFrozenApps();
        if (frozen) {
            current.add(pkg);
        } else {
            current.remove(pkg);
        }
        sp.edit().putStringSet(KEY_FROZEN, current).apply();
    }

    String getDisplayLabel(AppEntry app) {
        if (app == null) {
            return "";
        }
        String alias = getAlias(app.componentKey);
        return (alias != null && !alias.isEmpty()) ? alias : app.label;
    }

    String getAlias(String key) {
        try {
            JSONObject obj = new JSONObject(sp.getString(KEY_ALIASES, "{}"));
            return obj.optString(key, "");
        } catch (Throwable ignored) {
            return "";
        }
    }

    void setAlias(String key, String alias) {
        try {
            JSONObject obj = new JSONObject(sp.getString(KEY_ALIASES, "{}"));
            if (alias == null || alias.trim().isEmpty()) {
                obj.remove(key);
            } else {
                obj.put(key, alias.trim());
            }
            sp.edit().putString(KEY_ALIASES, obj.toString()).apply();
        } catch (Throwable ignored) {
        }
    }

    String exportJson() {
        try {
            JSONObject out = new JSONObject();
            out.put("version", 2);
            out.put(KEY_THEME, getThemeId());
            out.put(KEY_FONT, getFontId());
            out.put(KEY_CLOCK_STYLE, getClockStyle());
            out.put(KEY_ALIGNMENT, getAlignment());
            out.put(KEY_TEXT_SIZE, getTextSizeMode());
            out.put(KEY_ICON_MODE, getIconMode());
            out.put(KEY_SHOW_BATTERY, isShowBattery());
            out.put(KEY_SHOW_DATE, isShowDate());
            out.put(KEY_SHOW_USAGE_BADGE, isShowUsageBadge());
            out.put(KEY_SHOW_RECENTS, isShowRecents());
            out.put(KEY_DOUBLE_TAP_LOCK, isDoubleTapLock());
            out.put(KEY_USE_WALLPAPER, isUseWallpaper());
            out.put(KEY_WALLPAPER_DIM, getWallpaperDim());
            out.put(KEY_AUTO_KEYBOARD, isAutoKeyboard());
            out.put(KEY_AUTO_LAUNCH, isAutoLaunchSingle());
            out.put(KEY_SWIPE_SHORTCUTS, isSwipeShortcutsEnabled());
            out.put(KEY_SWIPE_LEFT_APP, getSwipeLeftApp());
            out.put(KEY_SWIPE_RIGHT_APP, getSwipeRightApp());
            out.put(KEY_FOCUS_NOTE, getFocusNote());
            out.put("favorites", new JSONArray(getFavorites()));
            out.put("hidden", new JSONArray(getHiddenApps()));
            out.put("frozen", new JSONArray(getFrozenApps()));
            out.put("aliases", new JSONObject(sp.getString(KEY_ALIASES, "{}")));
            return out.toString(2);
        } catch (Throwable ignored) {
            return "{}";
        }
    }

    boolean importJson(String json) {
        try {
            JSONObject in = new JSONObject(json);
            SharedPreferences.Editor ed = sp.edit();
            if (in.has(KEY_THEME)) ed.putInt(KEY_THEME, in.getInt(KEY_THEME));
            if (in.has(KEY_FONT)) ed.putInt(KEY_FONT, FontStyle.clamp(in.getInt(KEY_FONT)));
            if (in.has(KEY_CLOCK_STYLE)) ed.putInt(KEY_CLOCK_STYLE, in.getInt(KEY_CLOCK_STYLE));
            if (in.has(KEY_ALIGNMENT)) ed.putInt(KEY_ALIGNMENT, in.getInt(KEY_ALIGNMENT));
            if (in.has(KEY_TEXT_SIZE)) ed.putInt(KEY_TEXT_SIZE, in.getInt(KEY_TEXT_SIZE));
            if (in.has(KEY_ICON_MODE)) ed.putInt(KEY_ICON_MODE, in.getInt(KEY_ICON_MODE));
            if (in.has(KEY_SHOW_BATTERY)) ed.putBoolean(KEY_SHOW_BATTERY, in.getBoolean(KEY_SHOW_BATTERY));
            if (in.has(KEY_SHOW_DATE)) ed.putBoolean(KEY_SHOW_DATE, in.getBoolean(KEY_SHOW_DATE));
            if (in.has(KEY_SHOW_USAGE_BADGE)) ed.putBoolean(KEY_SHOW_USAGE_BADGE, in.getBoolean(KEY_SHOW_USAGE_BADGE));
            if (in.has(KEY_SHOW_RECENTS)) ed.putBoolean(KEY_SHOW_RECENTS, in.getBoolean(KEY_SHOW_RECENTS));
            if (in.has(KEY_DOUBLE_TAP_LOCK)) ed.putBoolean(KEY_DOUBLE_TAP_LOCK, in.getBoolean(KEY_DOUBLE_TAP_LOCK));
            if (in.has(KEY_USE_WALLPAPER)) ed.putBoolean(KEY_USE_WALLPAPER, in.getBoolean(KEY_USE_WALLPAPER));
            if (in.has(KEY_WALLPAPER_DIM)) ed.putInt(KEY_WALLPAPER_DIM, Math.max(0, Math.min(85, in.getInt(KEY_WALLPAPER_DIM))));
            if (in.has(KEY_AUTO_KEYBOARD)) ed.putBoolean(KEY_AUTO_KEYBOARD, in.getBoolean(KEY_AUTO_KEYBOARD));
            if (in.has(KEY_AUTO_LAUNCH)) ed.putBoolean(KEY_AUTO_LAUNCH, in.getBoolean(KEY_AUTO_LAUNCH));
            if (in.has(KEY_SWIPE_SHORTCUTS)) ed.putBoolean(KEY_SWIPE_SHORTCUTS, in.getBoolean(KEY_SWIPE_SHORTCUTS));
            if (in.has(KEY_SWIPE_LEFT_APP)) ed.putString(KEY_SWIPE_LEFT_APP, in.getString(KEY_SWIPE_LEFT_APP));
            if (in.has(KEY_SWIPE_RIGHT_APP)) ed.putString(KEY_SWIPE_RIGHT_APP, in.getString(KEY_SWIPE_RIGHT_APP));
            if (in.has(KEY_FOCUS_NOTE)) ed.putString(KEY_FOCUS_NOTE, in.getString(KEY_FOCUS_NOTE));
            if (in.has("aliases")) ed.putString(KEY_ALIASES, in.getJSONObject("aliases").toString());
            if (in.has("favorites")) {
                JSONArray arr = in.getJSONArray("favorites");
                List<String> favs = new ArrayList<>();
                for (int i = 0; i < arr.length() && i < MAX_FAVORITES; i++) {
                    favs.add(arr.getString(i));
                }
                ed.putString(KEY_FAVORITES, joinKeys(favs));
                ed.putBoolean(KEY_FAVORITES_INITIALIZED, true);
            }
            if (in.has("hidden")) {
                ed.putStringSet(KEY_HIDDEN, jsonArrayToSet(in.getJSONArray("hidden")));
            }
            if (in.has("frozen")) {
                ed.putStringSet(KEY_FROZEN, jsonArrayToSet(in.getJSONArray("frozen")));
            }
            ed.apply();
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private List<String> readKeyList(String prefKey, int max) {
        String raw = sp.getString(prefKey, "");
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
                if (result.size() >= max) {
                    break;
                }
            }
        }
        return result;
    }

    private void writeKeyList(String prefKey, List<String> keys, int max, boolean markFavInit) {
        List<String> trimmed = new ArrayList<>();
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        for (String key : keys) {
            if (key == null || key.trim().isEmpty()) {
                continue;
            }
            if (seen.add(key.trim())) {
                trimmed.add(key.trim());
                if (trimmed.size() >= max) {
                    break;
                }
            }
        }
        SharedPreferences.Editor ed = sp.edit().putString(prefKey, joinKeys(trimmed));
        if (markFavInit) {
            ed.putBoolean(KEY_FAVORITES_INITIALIZED, true);
        }
        ed.apply();
    }

    private static String joinKeys(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(SEP);
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    private static Set<String> jsonArrayToSet(JSONArray arr) {
        Set<String> set = new LinkedHashSet<>();
        for (int i = 0; i < arr.length(); i++) {
            String s = arr.optString(i, "").trim();
            if (!s.isEmpty()) {
                set.add(s);
            }
        }
        return set;
    }
}
