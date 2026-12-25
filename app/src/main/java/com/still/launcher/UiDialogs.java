package com.still.launcher;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * Minimal themed dialog builders for action sheets, text prompts, and Screen Time bar charts.
 */
final class UiDialogs {
    interface TextCallback {
        void onSubmit(String value);
    }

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

    static final class BarItem {
        final String title;
        final String valueLabel;
        final float fraction; // 0..1
        final Runnable onClick;

        BarItem(String title, String valueLabel, float fraction, Runnable onClick) {
            this.title = title;
            this.valueLabel = valueLabel;
            this.fraction = Math.max(0.03f, Math.min(1f, fraction));
            this.onClick = onClick;
        }
    }

    private UiDialogs() {
    }

    static Dialog showActionSheet(
            Activity activity,
            ThemePalette palette,
            int fontId,
            String title,
            String message,
            ActionItem... items
    ) {
        final float d = activity.getResources().getDisplayMetrics().density;
        final Typeface tf = FontStyle.typefaceOf(fontId);
        final Typeface tfBold = FontStyle.boldTypefaceOf(fontId);

        Dialog dialog = createBaseDialog(activity);
        LinearLayout card = buildCard(activity, palette, d, tfBold, tf, title, message);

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
            row.setBackground(palette.roundedRowRipple(dp(d, 12)));
            row.setClickable(true);
            row.setFocusable(true);

            TextView t = new TextView(activity);
            t.setText(item.title);
            t.setTypeface(tf);
            t.setTextColor(palette.textPrimary);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
            row.addView(t);

            if (item.subtitle != null && !item.subtitle.isEmpty()) {
                TextView s = new TextView(activity);
                s.setText(item.subtitle);
                s.setTypeface(tf);
                s.setTextColor(palette.textSecondary);
                s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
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

        addCloseFooter(activity, dialog, card, palette, d, tf);
        presentDialog(activity, dialog, card, d);
        return dialog;
    }

    static Dialog showBarSheet(
            Activity activity,
            ThemePalette palette,
            int fontId,
            String title,
            String subtitle,
            List<BarItem> bars,
            ActionItem... footerActions
    ) {
        final float d = activity.getResources().getDisplayMetrics().density;
        final Typeface tf = FontStyle.typefaceOf(fontId);
        final Typeface tfBold = FontStyle.boldTypefaceOf(fontId);

        Dialog dialog = createBaseDialog(activity);
        LinearLayout card = buildCard(activity, palette, d, tfBold, tf, title, subtitle);

        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);

        for (BarItem bar : bars) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(d, 10), dp(d, 9), dp(d, 10), dp(d, 9));
            row.setBackground(palette.roundedRowRipple(dp(d, 12)));
            row.setOnClickListener(v -> {
                dialog.dismiss();
                if (bar.onClick != null) {
                    bar.onClick.run();
                }
            });

            LinearLayout labelRow = new LinearLayout(activity);
            labelRow.setOrientation(LinearLayout.HORIZONTAL);
            labelRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView name = new TextView(activity);
            name.setText(bar.title);
            name.setTypeface(tf);
            name.setTextColor(palette.textPrimary);
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
            name.setSingleLine(true);
            labelRow.addView(name, new LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
            ));

            TextView val = new TextView(activity);
            val.setText(bar.valueLabel);
            val.setTypeface(tfBold);
            val.setTextColor(palette.textSecondary);
            val.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            val.setPadding(dp(d, 10), 0, 0, 0);
            labelRow.addView(val);
            row.addView(labelRow);

            // Minimal progress track + fill bar
            LinearLayout track = new LinearLayout(activity);
            track.setOrientation(LinearLayout.HORIZONTAL);
            GradientDrawable trackBg = new GradientDrawable();
            trackBg.setColor(palette.divider);
            trackBg.setCornerRadius(dp(d, 4));
            track.setBackground(trackBg);
            LinearLayout.LayoutParams trackLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(d, 5)
            );
            trackLp.topMargin = dp(d, 6);

            View fill = new View(activity);
            GradientDrawable fillBg = new GradientDrawable();
            fillBg.setColor(palette.accent);
            fillBg.setCornerRadius(dp(d, 4));
            fill.setBackground(fillBg);
            track.addView(fill, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, bar.fraction));
            View remainder = new View(activity);
            track.addView(remainder, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f - bar.fraction));
            row.addView(track, trackLp);

            list.addView(row);
        }

        for (ActionItem item : footerActions) {
            if (item == null) continue;
            TextView action = new TextView(activity);
            action.setText(item.title);
            action.setTypeface(tfBold);
            action.setTextColor(palette.accent);
            action.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            action.setGravity(Gravity.CENTER);
            action.setMinimumHeight(dp(d, 44));
            action.setBackground(palette.roundedRowRipple(dp(d, 12)));
            action.setOnClickListener(v -> {
                dialog.dismiss();
                if (item.onClick != null) {
                    item.onClick.run();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.topMargin = dp(d, 6);
            list.addView(action, lp);
        }

        scroll.addView(list);
        card.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
        ));

        addCloseFooter(activity, dialog, card, palette, d, tf);
        presentDialog(activity, dialog, card, d);
        return dialog;
    }

    static Dialog showTextPrompt(
            Activity activity,
            ThemePalette palette,
            int fontId,
            String title,
            String message,
            String initialValue,
            String hint,
            boolean multiline,
            TextCallback callback
    ) {
        final float d = activity.getResources().getDisplayMetrics().density;
        final Typeface tf = FontStyle.typefaceOf(fontId);
        final Typeface tfBold = FontStyle.boldTypefaceOf(fontId);

        Dialog dialog = createBaseDialog(activity);
        LinearLayout card = buildCard(activity, palette, d, tfBold, tf, title, message);

        EditText input = new EditText(activity);
        input.setText(initialValue == null ? "" : initialValue);
        input.setSelection(input.getText().length());
        input.setHint(hint);
        input.setTypeface(tf);
        input.setTextColor(palette.textPrimary);
        input.setHintTextColor(palette.textSecondary);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        input.setBackground(palette.roundedSurface(dp(d, 12), palette.background));
        input.setPadding(dp(d, 14), dp(d, 12), dp(d, 14), dp(d, 12));
        if (multiline) {
            input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            input.setMinLines(4);
            input.setMaxLines(8);
            input.setGravity(Gravity.TOP | Gravity.START);
        } else {
            input.setSingleLine(true);
        }
        LinearLayout.LayoutParams inputLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        inputLp.bottomMargin = dp(d, 10);
        card.addView(input, inputLp);

        LinearLayout btnRow = new LinearLayout(activity);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        TextView cancel = new TextView(activity);
        cancel.setText("Cancel");
        cancel.setTypeface(tf);
        cancel.setTextColor(palette.textSecondary);
        cancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        cancel.setGravity(Gravity.CENTER);
        cancel.setMinimumHeight(dp(d, 46));
        cancel.setBackground(palette.roundedRowRipple(dp(d, 12)));
        cancel.setOnClickListener(v -> dialog.dismiss());
        btnRow.addView(cancel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView save = new TextView(activity);
        save.setText("Save");
        save.setTypeface(tfBold);
        save.setTextColor(palette.accent);
        save.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        save.setGravity(Gravity.CENTER);
        save.setMinimumHeight(dp(d, 46));
        save.setBackground(palette.roundedRowRipple(dp(d, 12)));
        save.setOnClickListener(v -> {
            String value = input.getText() == null ? "" : input.getText().toString();
            dialog.dismiss();
            if (callback != null) {
                callback.onSubmit(value);
            }
        });
        btnRow.addView(save, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        card.addView(btnRow);
        presentDialog(activity, dialog, card, d);
        return dialog;
    }

    private static Dialog createBaseDialog(Activity activity) {
        Dialog dialog = new Dialog(activity, R.style.Theme_StillDialog);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        return dialog;
    }

    private static LinearLayout buildCard(
            Activity activity,
            ThemePalette palette,
            float d,
            Typeface tfBold,
            Typeface tf,
            String title,
            String message
    ) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(palette.roundedSurface(dp(d, 22)));
        card.setPadding(dp(d, 20), dp(d, 20), dp(d, 20), dp(d, 12));

        if (title != null && !title.isEmpty()) {
            TextView titleView = new TextView(activity);
            titleView.setText(title);
            titleView.setTypeface(tfBold);
            titleView.setTextColor(palette.textPrimary);
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18.5f);
            titleView.setPadding(dp(d, 6), 0, dp(d, 6), dp(d, 4));
            card.addView(titleView);
        }

        if (message != null && !message.isEmpty()) {
            TextView msgView = new TextView(activity);
            msgView.setText(message);
            msgView.setTypeface(tf);
            msgView.setTextColor(palette.textSecondary);
            msgView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            msgView.setLineSpacing(dp(d, 3), 1f);
            msgView.setPadding(dp(d, 6), 0, dp(d, 6), dp(d, 12));
            card.addView(msgView);
        }
        return card;
    }

    private static void addCloseFooter(
            Activity activity,
            Dialog dialog,
            LinearLayout card,
            ThemePalette palette,
            float d,
            Typeface tf
    ) {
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
        close.setTypeface(tf);
        close.setTextColor(palette.textSecondary);
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        close.setGravity(Gravity.CENTER);
        close.setMinimumHeight(dp(d, 46));
        close.setBackground(palette.roundedRowRipple(dp(d, 12)));
        close.setOnClickListener(v -> dialog.dismiss());
        card.addView(close, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
    }

    private static void presentDialog(Activity activity, Dialog dialog, LinearLayout card, float d) {
        dialog.setContentView(card);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int screenWidth = activity.getResources().getDisplayMetrics().widthPixels;
            int maxWidth = Math.min(screenWidth - dp(d, 28), dp(d, 430));
            window.setLayout(maxWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setGravity(Gravity.CENTER);
        }
        dialog.show();
    }

    private static int dp(float density, int value) {
        return Math.round(value * density);
    }
}
