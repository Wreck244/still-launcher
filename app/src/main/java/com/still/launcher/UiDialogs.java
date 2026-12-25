package com.still.launcher;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Minimal monochrome dialog builder so every sheet matches the active launcher theme.
 */
final class UiDialogs {
    static final class ActionItem {
        final String title;
        final String subtitle;
        final Runnable onClick;

        ActionItem(String title, String subtitle, Runnable onClick) {
            this.title = title;
            this.subtitle = subtitle;
            this.onClick = onClick;
        }
    }

    private UiDialogs() {
    }

    static Dialog showActionSheet(
            Activity activity,
            ThemePalette palette,
            String title,
            String message,
            ActionItem... items
    ) {
        final float d = activity.getResources().getDisplayMetrics().density;
        Dialog dialog = new Dialog(activity, R.style.Theme_StillDialog);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(palette.roundedSurface(dp(d, 20)));
        card.setPadding(dp(d, 20), dp(d, 20), dp(d, 20), dp(d, 14));

        if (title != null && !title.isEmpty()) {
            TextView titleView = new TextView(activity);
            titleView.setText(title);
            titleView.setTextColor(palette.textPrimary);
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
            titleView.setPadding(dp(d, 6), 0, dp(d, 6), dp(d, 6));
            card.addView(titleView);
        }

        if (message != null && !message.isEmpty()) {
            TextView msgView = new TextView(activity);
            msgView.setText(message);
            msgView.setTextColor(palette.textSecondary);
            msgView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            msgView.setLineSpacing(dp(d, 3), 1f);
            msgView.setPadding(dp(d, 6), 0, dp(d, 6), dp(d, 12));
            card.addView(msgView);
        }

        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);

        for (ActionItem item : items) {
            if (item == null) {
                continue;
            }
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setMinimumHeight(dp(d, 48));
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(d, 10), dp(d, 10), dp(d, 10), dp(d, 10));
            row.setBackground(palette.rowRipple());
            row.setClickable(true);
            row.setFocusable(true);

            TextView t = new TextView(activity);
            t.setText(item.title);
            t.setTextColor(palette.textPrimary);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
            row.addView(t);

            if (item.subtitle != null && !item.subtitle.isEmpty()) {
                TextView s = new TextView(activity);
                s.setText(item.subtitle);
                s.setTextColor(palette.textSecondary);
                s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                s.setPadding(0, dp(d, 2), 0, 0);
                row.addView(s);
            }

            row.setOnClickListener(v -> {
                dialog.dismiss();
                if (item.onClick != null) {
                    item.onClick.run();
                }
            });
            list.addView(row);
        }

        scroll.addView(list);
        card.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
        ));

        View divider = new View(activity);
        divider.setBackgroundColor(palette.divider);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                Math.max(1, dp(d, 1))
        );
        divLp.topMargin = dp(d, 6);
        card.addView(divider, divLp);

        TextView close = new TextView(activity);
        close.setText("Close");
        close.setTextColor(palette.textSecondary);
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        close.setGravity(Gravity.CENTER);
        close.setMinimumHeight(dp(d, 46));
        close.setBackground(palette.rowRipple());
        close.setOnClickListener(v -> dialog.dismiss());
        card.addView(close, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        dialog.setContentView(card);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int screenWidth = activity.getResources().getDisplayMetrics().widthPixels;
            int maxWidth = Math.min(screenWidth - dp(d, 32), dp(d, 420));
            window.setLayout(maxWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setGravity(Gravity.CENTER);
        }
        dialog.show();
        return dialog;
    }

    private static int dp(float density, int value) {
        return Math.round(value * density);
    }
}
