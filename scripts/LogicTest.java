package com.still.launcher;

import java.util.Arrays;
import java.util.List;

/**
 * Pure JVM unit checks for Still Launcher core logic (no external test dependencies).
 */
final class LogicTest {
    private static int passed = 0;

    private static void check(boolean condition, String msg) {
        if (!condition) {
            throw new AssertionError("FAILED: " + msg);
        }
        passed++;
    }

    public static void main(String[] args) {
        // 1. AppEntry accent-insensitive normalization & sections
        AppEntry cafe = new AppEntry("Café Notes", "com.example.cafe", ".Main");
        check(cafe.normalizedLabel.equals("cafe notes"), "Diacritic normalization");
        check(cafe.sectionChar.equals("C"), "Section header C");
        check(cafe.componentKey.equals("com.example.cafe/.Main"), "Component key");

        AppEntry numApp = new AppEntry("7-Zip", "com.example.zip", ".Zip");
        check(numApp.sectionChar.equals("#"), "Numeric section header #");

        AppEntry empty = new AppEntry("", "com.empty", ".Main");
        check(empty.sectionChar.equals("#"), "Empty label section header #");
        check(AppEntry.normalize(null).equals(""), "Null normalization safe");

        // 2. FontStyle clamping & names
        check(FontStyle.clamp(-5) == FontStyle.FONT_SANS, "Font clamp negative");
        check(FontStyle.clamp(999) == FontStyle.FONT_SANS, "Font clamp overflow");
        check(FontStyle.clamp(FontStyle.FONT_MONO) == FontStyle.FONT_MONO, "Font clamp valid");
        for (int i = 0; i < FontStyle.COUNT; i++) {
            check(FontStyle.nameOf(i) != null && !FontStyle.nameOf(i).isEmpty(), "Font name " + i);
        }

        // 3. UsageHelper duration formatting
        check(UsageHelper.formatDuration(0).equals("0m"), "0ms -> 0m");
        check(UsageHelper.formatDuration(-1000).equals("0m"), "negative -> 0m");
        check(UsageHelper.formatDuration(15_000).equals("<1m"), "15s -> <1m");
        check(UsageHelper.formatDuration(60_000).equals("1m"), "1m -> 1m");
        check(UsageHelper.formatDuration(45 * 60_000L).equals("45m"), "45m -> 45m");
        check(UsageHelper.formatDuration(60 * 60_000L).equals("1h"), "60m -> 1h");
        check(UsageHelper.formatDuration(134 * 60_000L).equals("2h 14m"), "134m -> 2h 14m");

        // 4. Default favorites selection
        List<AppEntry> sample = Arrays.asList(
                new AppEntry("Calculator", "com.android.calc", ".Calc"),
                new AppEntry("Phone", "com.google.android.dialer", ".Dialer"),
                new AppEntry("Messages", "com.google.android.apps.messaging", ".Msg"),
                new AppEntry("Camera", "com.lava.camera", ".Cam"),
                new AppEntry("Chrome", "com.android.chrome", ".Main"),
                new AppEntry("Settings", "com.android.settings", ".Settings")
        );
        List<String> defaults = AppRepository.pickDefaultFavorites(sample);
        check(defaults.size() == 5, "Picks 5 default favorites");
        check(defaults.contains("com.google.android.dialer/.Dialer"), "Includes Phone");
        check(defaults.contains("com.lava.camera/.Cam"), "Includes Camera");
        check(defaults.contains("com.android.chrome/.Main"), "Includes Chrome");

        // 5. Fallback when no keyword matches
        List<AppEntry> obscure = Arrays.asList(
                new AppEntry("Alpha", "com.a", ".A"),
                new AppEntry("Beta", "com.b", ".B")
        );
        check(AppRepository.pickDefaultFavorites(obscure).size() == 2, "Fallback picks available apps");

        System.out.println("ALL " + passed + " LOGIC CHECKS PASSED.");
    }
}
