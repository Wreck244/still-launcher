package com.still.launcher;

import android.graphics.Typeface;

/**
 * Six built-in system fonts (zero bundled font bloat, zero network downloads).
 */
final class FontStyle {
    static final int FONT_SANS = 0;
    static final int FONT_LIGHT = 1;
    static final int FONT_MEDIUM = 2;
    static final int FONT_CONDENSED = 3;
    static final int FONT_SERIF = 4;
    static final int FONT_MONO = 5;
    static final int COUNT = 6;

    private static final String[] NAMES = {
            "Clean Sans",
            "Light Thin",
            "Bold Medium",
            "Condensed",
            "Classic Serif",
            "Minimal Mono"
    };

    private static final String[] FAMILIES = {
            "sans-serif",
            "sans-serif-light",
            "sans-serif-medium",
            "sans-serif-condensed",
            "serif",
            "monospace"
    };

    private FontStyle() {
    }

    static String nameOf(int id) {
        int safe = clamp(id);
        return NAMES[safe];
    }

    static Typeface typefaceOf(int id) {
        int safe = clamp(id);
        try {
            return Typeface.create(FAMILIES[safe], Typeface.NORMAL);
        } catch (Throwable ignored) {
            return Typeface.DEFAULT;
        }
    }

    static Typeface boldTypefaceOf(int id) {
        int safe = clamp(id);
        try {
            return Typeface.create(FAMILIES[safe], Typeface.BOLD);
        } catch (Throwable ignored) {
            return Typeface.DEFAULT_BOLD;
        }
    }

    static int clamp(int id) {
        if (id < 0 || id >= COUNT) {
            return FONT_SANS;
        }
        return id;
    }
}
