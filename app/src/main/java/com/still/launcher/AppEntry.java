package com.still.launcher;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Immutable lightweight representation of a launchable installed app.
 * No icons or bitmaps are retained in memory to keep RAM usage minimal.
 */
final class AppEntry {
    final String label;
    final String packageName;
    final String activityName;
    final String componentKey;
    final String normalizedLabel;
    final String sectionChar;

    AppEntry(String label, String packageName, String activityName) {
        this.label = label;
        this.packageName = packageName;
        this.activityName = activityName;
        this.componentKey = packageName + "/" + activityName;
        this.normalizedLabel = normalize(label);
        this.sectionChar = computeSection(this.normalizedLabel);
    }

    static String normalize(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        String decomposed = Normalizer.normalize(input, Normalizer.Form.NFD);
        StringBuilder sb = new StringBuilder(decomposed.length());
        for (int i = 0; i < decomposed.length(); i++) {
            char c = decomposed.charAt(i);
            int type = Character.getType(c);
            if (type != Character.NON_SPACING_MARK) {
                sb.append(Character.toLowerCase(c));
            }
        }
        return sb.toString().trim();
    }

    private static String computeSection(String normalized) {
        if (normalized.isEmpty()) {
            return "#";
        }
        char first = normalized.charAt(0);
        if (first >= 'a' && first <= 'z') {
            return String.valueOf(first).toUpperCase(Locale.ROOT);
        }
        return "#";
    }
}
