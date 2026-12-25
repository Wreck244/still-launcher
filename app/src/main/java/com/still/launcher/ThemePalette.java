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
 * Curated high-contrast monochrome palettes for calm readability and OLED battery savings.
 */
final class ThemePalette {
    static final int THEME_OLED = 0;
    static final int THEME_SLATE = 1;
    static final int THEME_PAPER = 2;

    final int id;
    final String name;
    final int background;
    final int surface;
    final int textPrimary;
    final int textSecondary;
    final int divider;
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
                        Color.parseColor("#1B1D21"),
                        Color.parseColor("#EDEDEF"),
                        Color.parseColor("#9A9CA3"),
                        Color.parseColor("#2A2D33"),
                        Color.parseColor("#22FFFFFF"),
                        false
                );
            case THEME_PAPER:
                return new ThemePalette(
                        THEME_PAPER,
                        "Warm Paper",
                        Color.parseColor("#F5F2EC"),
                        Color.parseColor("#EAE5DC"),
                        Color.parseColor("#1C1B19"),
                        Color.parseColor("#66625B"),
                        Color.parseColor("#D5CFC4"),
                        Color.parseColor("#1A000000"),
                        true
                );
            case THEME_OLED:
            default:
                return new ThemePalette(
                        THEME_OLED,
                        "OLED Black",
                        Color.parseColor("#000000"),
                        Color.parseColor("#121212"),
                        Color.parseColor("#F2F2F2"),
                        Color.parseColor("#8E8E93"),
                        Color.parseColor("#242426"),
                        Color.parseColor("#26FFFFFF"),
                        false
                );
        }
    }

    void applyToWindow(Activity activity) {
        try {
            Window window = activity.getWindow();
            if (window == null) {
                return;
            }
            window.setBackgroundDrawable(new ColorDrawable(background));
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

    GradientDrawable roundedSurface(float radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(surface);
        gd.setCornerRadius(radiusPx);
        gd.setStroke(1, divider);
        return gd;
    }

    RippleDrawable roundedRippleSurface(float radiusPx) {
        GradientDrawable content = roundedSurface(radiusPx);
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(radiusPx);
        return new RippleDrawable(ColorStateList.valueOf(ripple), content, mask);
    }
}
