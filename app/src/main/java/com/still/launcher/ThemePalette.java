package com.still.launcher;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsetsController;

/**
 * Five curated high-contrast themes plus optional dimmed overlay for system wallpapers.
 */
final class ThemePalette {
    static final int THEME_OLED = 0;
    static final int THEME_SLATE = 1;
    static final int THEME_PAPER = 2;
    static final int THEME_MIDNIGHT = 3;
    static final int THEME_FOREST = 4;
    static final int COUNT = 5;

    final int id;
    final String name;
    final int background;
    final int surface;
    final int textPrimary;
    final int textSecondary;
    final int divider;
    final int accent;
    final int ripple;
    final boolean lightSystemBars;

    private ThemePalette(
            int id,
            String name,
            int background,
            int surface,
            int textPrimary,
            int textSecondary,
            int divider,
            int accent,
            int ripple,
            boolean lightSystemBars
    ) {
        this.id = id;
        this.name = name;
        this.background = background;
        this.surface = surface;
        this.textPrimary = textPrimary;
        this.textSecondary = textSecondary;
        this.divider = divider;
        this.accent = accent;
        this.ripple = ripple;
        this.lightSystemBars = lightSystemBars;
    }

    static ThemePalette of(int id) {
        switch (id) {
            case THEME_SLATE:
                return new ThemePalette(
                        THEME_SLATE,
                        "Soft Slate",
                        Color.parseColor("#111214"),
                        Color.parseColor("#1C1E23"),
                        Color.parseColor("#F0F1F4"),
                        Color.parseColor("#9DA1AA"),
                        Color.parseColor("#2B2F37"),
                        Color.parseColor("#D4D8E2"),
                        Color.parseColor("#24FFFFFF"),
                        false
                );
            case THEME_PAPER:
                return new ThemePalette(
                        THEME_PAPER,
                        "Warm Paper",
                        Color.parseColor("#F5F2EC"),
                        Color.parseColor("#E9E4DA"),
                        Color.parseColor("#1B1A17"),
                        Color.parseColor("#656058"),
                        Color.parseColor("#D4CEC2"),
                        Color.parseColor("#2F2C27"),
                        Color.parseColor("#1C000000"),
                        true
                );
            case THEME_MIDNIGHT:
                return new ThemePalette(
                        THEME_MIDNIGHT,
                        "Midnight Navy",
                        Color.parseColor("#080D18"),
                        Color.parseColor("#121A2B"),
                        Color.parseColor("#EDF2FF"),
                        Color.parseColor("#8E9CB8"),
                        Color.parseColor("#222F4A"),
                        Color.parseColor("#8AB4F8"),
                        Color.parseColor("#24FFFFFF"),
                        false
                );
            case THEME_FOREST:
                return new ThemePalette(
                        THEME_FOREST,
                        "Forest Dark",
                        Color.parseColor("#0A120E"),
                        Color.parseColor("#14211A"),
                        Color.parseColor("#ECF3EE"),
                        Color.parseColor("#8FA696"),
                        Color.parseColor("#23362C"),
                        Color.parseColor("#86C99E"),
                        Color.parseColor("#24FFFFFF"),
                        false
                );
            case THEME_OLED:
            default:
                return new ThemePalette(
                        THEME_OLED,
                        "OLED Black",
                        Color.parseColor("#000000"),
                        Color.parseColor("#131315"),
                        Color.parseColor("#F4F4F6"),
                        Color.parseColor("#919198"),
                        Color.parseColor("#26262A"),
                        Color.parseColor("#FFFFFF"),
                        Color.parseColor("#28FFFFFF"),
                        false
                );
        }
    }

    int scrimColor(int dimPercent) {
        int clamped = Math.max(0, Math.min(90, dimPercent));
        int alpha = Math.round((clamped / 100f) * 255f);
        return Color.argb(alpha, Color.red(background), Color.green(background), Color.blue(background));
    }

    int cardSurface(boolean wallpaperMode) {
        if (!wallpaperMode) {
            return surface;
        }
        int alpha = lightSystemBars ? 210 : 185;
        return Color.argb(alpha, Color.red(surface), Color.green(surface), Color.blue(surface));
    }

    void applyToWindow(Activity activity, boolean transparentWallpaper) {
        try {
            Window window = activity.getWindow();
            if (window == null) {
                return;
            }
            window.setBackgroundDrawable(new ColorDrawable(transparentWallpaper ? Color.TRANSPARENT : background));
            window.setStatusBarColor(Color.TRANSPARENT);
            window.setNavigationBarColor(Color.TRANSPARENT);

            View decor = window.peekDecorView();
            if (decor == null) {
                return;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowInsetsController controller = window.getInsetsController();
                if (controller != null) {
                    int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    int value = lightSystemBars ? mask : 0;
                    controller.setSystemBarsAppearance(value, mask);
                }
            } else {
                int flags = decor.getSystemUiVisibility();
                if (lightSystemBars) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                } else {
                    flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                    flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
                decor.setSystemUiVisibility(flags);
            }
        } catch (Throwable ignored) {
            // Avoid OEM window-decor crashes during Activity startup.
        }
    }

    RippleDrawable rowRipple() {
        ColorDrawable mask = new ColorDrawable(Color.WHITE);
        return new RippleDrawable(ColorStateList.valueOf(ripple), null, mask);
    }

    RippleDrawable roundedRowRipple(float radiusPx) {
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(radiusPx);
        return new RippleDrawable(ColorStateList.valueOf(ripple), null, mask);
    }

    GradientDrawable roundedSurface(float radiusPx) {
        return roundedSurface(radiusPx, surface);
    }

    GradientDrawable roundedSurface(float radiusPx, int fillColor) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(radiusPx);
        gd.setStroke(1, divider);
        return gd;
    }

    RippleDrawable pillRipple(float radiusPx, boolean wallpaperMode) {
        GradientDrawable content = roundedSurface(radiusPx, cardSurface(wallpaperMode));
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(radiusPx);
        return new RippleDrawable(ColorStateList.valueOf(ripple), content, mask);
    }
}
