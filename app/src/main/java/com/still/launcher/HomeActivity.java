package com.still.launcher;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Still Launcher v2.0.0 HomeActivity.
 * Calm minimal home screen with custom fonts, icons, wallpaper scrim, double-tap lock,
 * offline screen time, background freeze manager, quick tools, and local JSON backup.
 */
public final class HomeActivity extends Activity {
    private static final int SWIPE_MIN_VELOCITY = 620;

    private Prefs prefs;
    private ThemePalette palette;
    private float density;
    private int touchSlop;
    private int swipeMinDistance;
    private final ExecutorService bgExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "still-usage-loader");
        t.setPriority(Thread.NORM_PRIORITY - 2);
        return t;
    });

    private LinearLayout root;
    private LinearLayout batteryGroup;
    private TextView batteryView;
    private View batteryBarFill;
    private View batteryBarRest;
    private LinearLayout batteryTrack;
    private TextView toolsButton;
    private TextView settingsButton;

    private LinearLayout clockBlock;
    private TextClock clockView;
    private TextClock dateView;
    private TextView usageBadge;
    private TextView focusNoteView;
    private LinearLayout favoritesContainer;
    private TextView drawerPill;

    private GestureDetector gestureDetector;
    private boolean receiversRegistered;
    private int lastBatteryPct = -1;
    private boolean lastCharging;

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateBatteryText(intent);
        }
    };

    private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            AppRepository.get().markDirty();
            IconCache.get().clear();
            reloadApps(true);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CrashGuard.install(this);
        prefs = new Prefs(this);
        density = getResources().getDisplayMetrics().density;
        touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        swipeMinDistance = dp(64);

        palette = ThemePalette.of(prefs.getThemeId());
        buildUi();
        palette.applyToWindow(this, prefs.isUseWallpaper());
        setupGestures();
        applyInsets();
        applyThemeAndPrefs();
        root.post(() -> CrashGuard.showIfCrashed(this, palette));
    }

    @Override
    protected void onStart() {
        super.onStart();
        registerDynamicReceivers();
    }

    @Override
    protected void onResume() {
        super.onResume();
        palette = ThemePalette.of(prefs.getThemeId());
        palette.applyToWindow(this, prefs.isUseWallpaper());
        applyThemeAndPrefs();
        reloadApps(false);
    }

    @Override
    protected void onStop() {
        unregisterDynamicReceivers();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        bgExecutor.shutdownNow();
        super.onDestroy();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        // Intentional no-op on Home screen.
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (gestureDetector != null && gestureDetector.onTouchEvent(ev)) {
            MotionEvent cancel = MotionEvent.obtain(ev);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(cancel);
            cancel.recycle();
            return true;
        }
        return super.dispatchTouchEvent(ev);
    }

    private void buildUi() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFocusableInTouchMode(true);
        root.setOnLongClickListener(v -> {
            showSettingsSheet();
            return true;
        });

        // Top bar: battery pill on left, quick tools + settings on right
        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        batteryGroup = new LinearLayout(this);
        batteryGroup.setOrientation(LinearLayout.HORIZONTAL);
        batteryGroup.setGravity(Gravity.CENTER_VERTICAL);
        batteryGroup.setPadding(dp(12), dp(6), dp(12), dp(6));
        batteryGroup.setOnClickListener(v -> SystemIntents.openBatterySaverSettings(this));

        batteryTrack = new LinearLayout(this);
        batteryTrack.setOrientation(LinearLayout.HORIZONTAL);
        batteryBarFill = new View(this);
        batteryBarRest = new View(this);
        batteryTrack.addView(batteryBarFill, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.5f));
        batteryTrack.addView(batteryBarRest, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.5f));
        LinearLayout.LayoutParams trackLp = new LinearLayout.LayoutParams(dp(22), dp(5));
        trackLp.rightMargin = dp(8);
        batteryGroup.addView(batteryTrack, trackLp);

        batteryView = new TextView(this);
        batteryView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        batteryView.setLetterSpacing(0.04f);
        batteryGroup.addView(batteryView);

        headerRow.addView(batteryGroup, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        View headerSpacer = new View(this);
        headerRow.addView(headerSpacer, new LinearLayout.LayoutParams(0, 1, 1f));

        toolsButton = new TextView(this);
        toolsButton.setText("⊞");
        toolsButton.setContentDescription(getString(R.string.quick_tools));
        toolsButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
        toolsButton.setGravity(Gravity.CENTER);
        toolsButton.setOnClickListener(v -> showQuickToolsSheet());
        LinearLayout.LayoutParams toolsLp = new LinearLayout.LayoutParams(dp(44), dp(44));
        toolsLp.rightMargin = dp(6);
        headerRow.addView(toolsButton, toolsLp);

        settingsButton = new TextView(this);
        settingsButton.setText("⋯");
        settingsButton.setContentDescription(getString(R.string.open_settings));
        settingsButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f);
        settingsButton.setGravity(Gravity.CENTER);
        settingsButton.setOnClickListener(v -> showSettingsSheet());
        headerRow.addView(settingsButton, new LinearLayout.LayoutParams(dp(44), dp(44)));

        root.addView(headerRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        // Clock block
        clockBlock = new LinearLayout(this);
        clockBlock.setOrientation(LinearLayout.VERTICAL);
        clockBlock.setPadding(0, dp(20), 0, dp(6));

        clockView = new TextClock(this);
        clockView.setIncludeFontPadding(false);
        clockView.setLetterSpacing(-0.02f);
        clockView.setOnClickListener(v -> SystemIntents.openClock(this));
        clockView.setOnLongClickListener(v -> {
            showSettingsSheet();
            return true;
        });
        clockBlock.addView(clockView);

        dateView = new TextClock(this);
        dateView.setFormat12Hour("EEEE, MMM d");
        dateView.setFormat24Hour("EEEE, MMM d");
        dateView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        dateView.setLetterSpacing(0.03f);
        dateView.setPadding(dp(2), dp(6), dp(2), dp(4));
        dateView.setOnClickListener(v -> SystemIntents.openCalendar(this));
        dateView.setOnLongClickListener(v -> {
            showSettingsSheet();
            return true;
        });
        clockBlock.addView(dateView);

        // Optional daily screen-time pill right below date
        usageBadge = new TextView(this);
        usageBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        usageBadge.setLetterSpacing(0.03f);
        usageBadge.setPadding(dp(12), dp(5), dp(12), dp(5));
        usageBadge.setOnClickListener(v -> showScreenTimeSheet(1));
        LinearLayout.LayoutParams usageLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        usageLp.topMargin = dp(8);
        clockBlock.addView(usageBadge, usageLp);

        // Optional Focus / Daily Note card
        focusNoteView = new TextView(this);
        focusNoteView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        focusNoteView.setMaxLines(2);
        focusNoteView.setEllipsize(TextUtils.TruncateAt.END);
        focusNoteView.setPadding(dp(14), dp(8), dp(14), dp(8));
        focusNoteView.setOnClickListener(v -> editFocusNote());
        LinearLayout.LayoutParams noteLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        noteLp.topMargin = dp(10);
        clockBlock.addView(focusNoteView, noteLp);

        root.addView(clockBlock, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        View spacerTop = new View(this);
        spacerTop.setOnLongClickListener(v -> {
            showSettingsSheet();
            return true;
        });
        root.addView(spacerTop, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
        ));

        // Pinned favorites list
        favoritesContainer = new LinearLayout(this);
        favoritesContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(favoritesContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        View spacerBottom = new View(this);
        spacerBottom.setOnLongClickListener(v -> {
            showSettingsSheet();
            return true;
        });
        root.addView(spacerBottom, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                0.28f
        ));

        // Bottom sleek pill button to open drawer
        drawerPill = new TextView(this);
        drawerPill.setText("↑  " + getString(R.string.apps_hint));
        drawerPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        drawerPill.setLetterSpacing(0.10f);
        drawerPill.setAllCaps(true);
        drawerPill.setGravity(Gravity.CENTER);
        drawerPill.setMinimumHeight(dp(46));
        drawerPill.setOnClickListener(v -> openDrawer(prefs.isAutoKeyboard()));
        drawerPill.setOnLongClickListener(v -> {
            showSettingsSheet();
            return true;
        });
        LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(46)
        );
        pillLp.topMargin = dp(8);
        root.addView(drawerPill, pillLp);

        setContentView(root);
    }

    private void applyInsets() {
        final int sidePad = dp(24);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top;
            int bottom;
            int left;
            int right;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout()
                );
                top = bars.top;
                bottom = bars.bottom;
                left = bars.left;
                right = bars.right;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
                left = insets.getSystemWindowInsetLeft();
                right = insets.getSystemWindowInsetRight();
            }
            v.setPadding(left + sidePad, top + dp(10), right + sidePad, bottom + dp(14));
            return insets;
        });
    }

    private void applyThemeAndPrefs() {
        boolean wallpaperMode = prefs.isUseWallpaper();
        int fontId = prefs.getFontId();
        Typeface tf = FontStyle.typefaceOf(fontId);
        Typeface tfBold = FontStyle.boldTypefaceOf(fontId);

        if (wallpaperMode) {
            root.setBackgroundColor(palette.scrimColor(prefs.getWallpaperDim()));
        } else {
            root.setBackgroundColor(palette.background);
        }

        int hGravity = prefs.getHorizontalGravity();
        clockBlock.setGravity(hGravity);
        clockView.setGravity(hGravity);
        dateView.setGravity(hGravity);
        favoritesContainer.setGravity(hGravity);

        // Clock style
        int style = prefs.getClockStyle();
        if (style == Prefs.CLOCK_STACKED) {
            clockView.setFormat12Hour("hh\nmm");
            clockView.setFormat24Hour("HH\nmm");
            clockView.setLineSpacing(0f, 0.86f);
        } else if (style == Prefs.CLOCK_COMPACT) {
            clockView.setFormat12Hour("h:mm a");
            clockView.setFormat24Hour("HH:mm");
            clockView.setLineSpacing(0f, 1f);
        } else {
            clockView.setFormat12Hour("h:mm");
            clockView.setFormat24Hour("HH:mm");
            clockView.setLineSpacing(0f, 1f);
        }
        clockView.setTypeface(tfBold);
        clockView.setTextColor(palette.textPrimary);
        clockView.setTextSize(TypedValue.COMPLEX_UNIT_SP, prefs.getClockTextSp());

        dateView.setTypeface(tf);
        dateView.setTextColor(palette.textSecondary);
        dateView.setVisibility(prefs.isShowDate() ? View.VISIBLE : View.GONE);

        batteryGroup.setVisibility(prefs.isShowBattery() ? View.VISIBLE : View.INVISIBLE);
        batteryGroup.setBackground(palette.pillRipple(dp(18), wallpaperMode));
        batteryView.setTypeface(tf);
        batteryView.setTextColor(palette.textSecondary);
        styleBatteryBar();

        toolsButton.setTypeface(tf);
        toolsButton.setTextColor(palette.textSecondary);
        toolsButton.setBackground(palette.pillRipple(dp(22), wallpaperMode));

        settingsButton.setTypeface(tf);
        settingsButton.setTextColor(palette.textSecondary);
        settingsButton.setBackground(palette.pillRipple(dp(22), wallpaperMode));

        usageBadge.setTypeface(tf);
        usageBadge.setTextColor(palette.textSecondary);
        usageBadge.setBackground(palette.pillRipple(dp(14), wallpaperMode));

        String note = prefs.getFocusNote();
        if (note.isEmpty()) {
            focusNoteView.setVisibility(View.GONE);
        } else {
            focusNoteView.setText("◎  " + note);
            focusNoteView.setTypeface(tf);
            focusNoteView.setTextColor(palette.textPrimary);
            focusNoteView.setBackground(palette.pillRipple(dp(14), wallpaperMode));
            focusNoteView.setVisibility(View.VISIBLE);
        }

        drawerPill.setTypeface(tfBold);
        drawerPill.setTextColor(palette.textPrimary);
        drawerPill.setBackground(palette.pillRipple(dp(23), wallpaperMode));

        renderFavorites(AppRepository.get().getCachedApps());
        refreshUsageBadge(AppRepository.get().getCachedApps());
    }

    private void styleBatteryBar() {
        GradientDrawable trackBg = new GradientDrawable();
        trackBg.setColor(palette.divider);
        trackBg.setCornerRadius(dp(3));
        batteryTrack.setBackground(trackBg);

        GradientDrawable fillBg = new GradientDrawable();
        fillBg.setColor(palette.accent);
        fillBg.setCornerRadius(dp(3));
        batteryBarFill.setBackground(fillBg);

        float frac = lastBatteryPct >= 0 ? Math.max(0.05f, Math.min(1f, lastBatteryPct / 100f)) : 0.5f;
        batteryBarFill.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, frac));
        batteryBarRest.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f - frac));
    }

    private void refreshUsageBadge(List<AppEntry> apps) {
        if (!prefs.isShowUsageBadge()) {
            usageBadge.setVisibility(View.GONE);
            return;
        }
        if (!UsageHelper.hasUsageAccess(this)) {
            usageBadge.setText("Screen time · Tap to enable");
            usageBadge.setVisibility(View.VISIBLE);
            return;
        }
        if (apps.isEmpty()) {
            usageBadge.setVisibility(View.GONE);
            return;
        }
        usageBadge.setVisibility(View.VISIBLE);
        bgExecutor.execute(() -> {
            UsageHelper.Report report = UsageHelper.queryUsage(getApplicationContext(), 1, apps, prefs);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                usageBadge.setText("Today · " + UsageHelper.formatDuration(report.totalMs));
            });
        });
    }

    private void reloadApps(boolean force) {
        AppRepository.get().loadApps(this, force, apps -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (!prefs.isFavoritesInitialized() && !apps.isEmpty()) {
                prefs.setFavorites(AppRepository.pickDefaultFavorites(apps));
            }
            renderFavorites(apps);
            refreshUsageBadge(apps);
        });
    }

    private void renderFavorites(List<AppEntry> apps) {
        favoritesContainer.removeAllViews();
        if (apps.isEmpty()) {
            return;
        }
        int hGravity = prefs.getHorizontalGravity();
        float textSp = prefs.getFavoriteTextSp();
        int fontId = prefs.getFontId();
        Typeface tf = FontStyle.typefaceOf(fontId);
        int iconMode = prefs.getIconMode();
        int iconSize = dp(32);

        Set<String> hidden = prefs.getHiddenApps();
        Set<String> frozen = prefs.getFrozenApps();
        List<String> favoriteKeys = prefs.getFavorites();

        List<AppEntry> resolved = new ArrayList<>(favoriteKeys.size());
        for (String key : favoriteKeys) {
            if (hidden.contains(key)) {
                continue;
            }
            AppEntry entry = AppRepository.get().findByKey(key);
            if (entry != null) {
                resolved.add(entry);
            }
        }

        if (resolved.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Long-press any app in drawer to pin");
            empty.setTypeface(tf);
            empty.setTextColor(palette.textSecondary);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            empty.setGravity(Gravity.CENTER_VERTICAL | hGravity);
            empty.setMinimumHeight(dp(48));
            empty.setPadding(dp(8), dp(8), dp(8), dp(8));
            empty.setBackground(palette.roundedRowRipple(dp(12)));
            empty.setOnClickListener(v -> openDrawer(false));
            favoritesContainer.addView(empty);
            return;
        }

        for (int i = 0; i < resolved.size(); i++) {
            final AppEntry app = resolved.get(i);
            final int index = i;
            final int count = resolved.size();
            final String display = prefs.getDisplayLabel(app);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL | (iconMode == IconCache.MODE_OFF ? hGravity : Gravity.START));
            row.setMinimumHeight(dp(50));
            row.setPadding(dp(10), dp(7), dp(10), dp(7));
            row.setBackground(palette.roundedRowRipple(dp(14)));
            row.setOnClickListener(v -> SystemIntents.launchApp(this, app, prefs));
            row.setOnLongClickListener(v -> {
                showFavoriteOptions(app, index, count);
                return true;
            });

            if (iconMode != IconCache.MODE_OFF) {
                ImageView icon = new ImageView(this);
                LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(iconSize, iconSize);
                iconLp.rightMargin = dp(14);
                row.addView(icon, iconLp);
                IconCache.get().bind(this, icon, app, iconSize, iconMode);
            }

            TextView tv = new TextView(this);
            tv.setText(display);
            tv.setTypeface(tf);
            tv.setTextColor(palette.textPrimary);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
            tv.setMaxLines(1);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            if (iconMode == IconCache.MODE_OFF) {
                tv.setGravity(Gravity.CENTER_VERTICAL | hGravity);
                row.addView(tv, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                ));
            } else {
                row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }

            if (frozen.contains(app.packageName)) {
                TextView badge = new TextView(this);
                badge.setText("❄");
                badge.setTextColor(palette.textSecondary);
                badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                badge.setPadding(dp(8), 0, 0, 0);
                row.addView(badge);
            }

            favoritesContainer.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
        }
    }

    private void showFavoriteOptions(AppEntry app, int index, int total) {
        String display = prefs.getDisplayLabel(app);
        boolean isFrozen = prefs.isFrozen(app.packageName);
        UiDialogs.showActionSheet(
                this,
                palette,
                prefs.getFontId(),
                display,
                app.packageName,
                index > 0 ? new UiDialogs.ActionItem("Move up", null, () -> {
                    prefs.moveFavorite(app.componentKey, -1);
                    renderFavorites(AppRepository.get().getCachedApps());
                }) : null,
                index < total - 1 ? new UiDialogs.ActionItem("Move down", null, () -> {
                    prefs.moveFavorite(app.componentKey, 1);
                    renderFavorites(AppRepository.get().getCachedApps());
                }) : null,
                new UiDialogs.ActionItem("Rename app", "Set a custom label on home & drawer", () ->
                        UiDialogs.showTextPrompt(
                                this,
                                palette,
                                prefs.getFontId(),
                                "Rename " + app.label,
                                "Leave empty to restore the original name.",
                                prefs.getAlias(app.componentKey),
                                app.label,
                                false,
                                value -> {
                                    prefs.setAlias(app.componentKey, value);
                                    renderFavorites(AppRepository.get().getCachedApps());
                                }
                        )
                ),
                new UiDialogs.ActionItem(
                        isFrozen ? "Unmark frozen / open App Info" : "Freeze background / Force stop",
                        "Opens system Battery & Force Stop settings",
                        () -> {
                            prefs.setFrozen(app.packageName, !isFrozen);
                            SystemIntents.openAppInfo(this, app.packageName);
                        }
                ),
                new UiDialogs.ActionItem("Unpin from home", "Keep available in app drawer", () -> {
                    prefs.removeFavorite(app.componentKey);
                    renderFavorites(AppRepository.get().getCachedApps());
                }),
                new UiDialogs.ActionItem("Hide app", "Remove from home and drawer", () -> {
                    prefs.setHidden(app.componentKey, true);
                    renderFavorites(AppRepository.get().getCachedApps());
                })
        );
    }

    private void showQuickToolsSheet() {
        UiDialogs.showActionSheet(
                this,
                palette,
                prefs.getFontId(),
                "Quick Tools",
                "Offline utilities · zero tracking",
                new UiDialogs.ActionItem(
                        "Flashlight: " + (SystemIntents.isTorchOn() ? "On" : "Off"),
                        "Toggle rear LED torch (no camera permission)",
                        () -> SystemIntents.toggleFlashlight(this)
                ),
                new UiDialogs.ActionItem(
                        "Lock screen",
                        LockService.isEnabled() ? "Lock immediately" : "Enable Still Double-Tap Lock in Accessibility",
                        this::triggerScreenLock
                ),
                new UiDialogs.ActionItem(
                        "Screen time & app usage",
                        "View Today and 7-day usage offline",
                        () -> showScreenTimeSheet(1)
                ),
                new UiDialogs.ActionItem(
                        "Freeze & battery saver",
                        "Restrict heavy background apps",
                        this::showFreezeManagerSheet
                ),
                new UiDialogs.ActionItem(
                        "Set wallpaper",
                        "Pick a wallpaper from your device",
                        () -> SystemIntents.openWallpaperPicker(this)
                ),
                new UiDialogs.ActionItem(
                        "Daily focus note",
                        prefs.getFocusNote().isEmpty() ? "Pin a quiet reminder on home" : prefs.getFocusNote(),
                        this::editFocusNote
                ),
                new UiDialogs.ActionItem("Battery saver settings", "System power & adaptive battery", () ->
                        SystemIntents.openBatterySaverSettings(this)),
                new UiDialogs.ActionItem("Wi-Fi settings", null, () -> SystemIntents.openWifiSettings(this)),
                new UiDialogs.ActionItem("Bluetooth settings", null, () -> SystemIntents.openBluetoothSettings(this)),
                new UiDialogs.ActionItem("Display & brightness", null, () -> SystemIntents.openDisplaySettings(this))
        );
    }

    private void showScreenTimeSheet(int daysBack) {
        if (!UsageHelper.hasUsageAccess(this)) {
            UiDialogs.showActionSheet(
                    this,
                    palette,
                    prefs.getFontId(),
                    "Enable Screen Time",
                    "To view app usage offline, grant 'Usage access' to Still in Android Settings. Your usage data stays 100% on your phone.",
                    new UiDialogs.ActionItem(
                            "Open Usage Access settings",
                            "Find Still → Allow usage tracking",
                            () -> SystemIntents.openUsageAccessSettings(this)
                    )
            );
            return;
        }
        List<AppEntry> apps = AppRepository.get().getCachedApps();
        bgExecutor.execute(() -> {
            UsageHelper.Report report = UsageHelper.queryUsage(getApplicationContext(), daysBack, apps, prefs);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                List<UiDialogs.BarItem> bars = new ArrayList<>();
                long max = report.entries.isEmpty() ? 1L : report.entries.get(0).durationMs;
                int limit = Math.min(report.entries.size(), 18);
                for (int i = 0; i < limit; i++) {
                    UsageHelper.AppUsage u = report.entries.get(i);
                    float frac = max > 0 ? (float) u.durationMs / (float) max : 0.05f;
                    bars.add(new UiDialogs.BarItem(
                            u.label,
                            UsageHelper.formatDuration(u.durationMs),
                            frac,
                            () -> showUsageAppOptions(u)
                    ));
                }
                String title = daysBack > 1 ? "Screen Time · 7 Days" : "Screen Time · Today";
                String subtitle = report.entries.isEmpty()
                        ? "No app usage recorded yet for this period."
                        : "Total: " + UsageHelper.formatDuration(report.totalMs) + "  (tap an app to restrict or open)";

                UiDialogs.showBarSheet(
                        this,
                        palette,
                        prefs.getFontId(),
                        title,
                        subtitle,
                        bars,
                        new UiDialogs.ActionItem(
                                daysBack > 1 ? "Switch to Today" : "Switch to Last 7 Days",
                                null,
                                () -> showScreenTimeSheet(daysBack > 1 ? 1 : 7)
                        )
                );
            });
        });
    }

    private void showUsageAppOptions(UsageHelper.AppUsage usage) {
        boolean isFrozen = prefs.isFrozen(usage.packageName);
        UiDialogs.showActionSheet(
                this,
                palette,
                prefs.getFontId(),
                usage.label,
                "Used " + UsageHelper.formatDuration(usage.durationMs) + " · " + usage.packageName,
                new UiDialogs.ActionItem(
                        "Freeze background / Force stop",
                        "Opens App Info → Force stop & Battery → Restricted",
                        () -> {
                            prefs.setFrozen(usage.packageName, true);
                            SystemIntents.openAppInfo(this, usage.packageName);
                        }
                ),
                isFrozen ? new UiDialogs.ActionItem(
                        "Remove frozen marker",
                        "Clear ❄ indicator inside Still",
                        () -> prefs.setFrozen(usage.packageName, false)
                ) : null,
                new UiDialogs.ActionItem(
                        "App info",
                        "Storage, permissions, or uninstall",
                        () -> SystemIntents.openAppInfo(this, usage.packageName)
                )
        );
    }

    private void showFreezeManagerSheet() {
        List<AppEntry> apps = AppRepository.get().getCachedApps();
        Set<String> frozen = prefs.getFrozenApps();
        List<UiDialogs.ActionItem> items = new ArrayList<>();

        items.add(new UiDialogs.ActionItem(
                "System Battery Saver & Restrictions",
                "Enable Adaptive Battery & background limits",
                () -> SystemIntents.openBatterySaverSettings(this)
        ));

        for (String pkg : frozen) {
            AppEntry match = findFirstByPackage(apps, pkg);
            String label = match != null ? prefs.getDisplayLabel(match) : pkg;
            items.add(new UiDialogs.ActionItem(
                    "❄  " + label,
                    "Marked restricted · tap to manage or unmark",
                    () -> UiDialogs.showActionSheet(
                            this,
                            palette,
                            prefs.getFontId(),
                            label,
                            pkg,
                            new UiDialogs.ActionItem("Open App Info (Force stop / Battery)", null, () ->
                                    SystemIntents.openAppInfo(this, pkg)),
                            new UiDialogs.ActionItem("Remove frozen marker", null, () -> {
                                prefs.setFrozen(pkg, false);
                                renderFavorites(AppRepository.get().getCachedApps());
                            })
                    )
            ));
        }

        items.add(new UiDialogs.ActionItem(
                "Pick an app to freeze / restrict",
                "Jump straight to Force stop & Battery settings",
                this::showFreezePicker
        ));

        UiDialogs.showActionSheet(
                this,
                palette,
                prefs.getFontId(),
                "Freeze & Battery Manager",
                "Without root, Android requires confirming 'Force stop' and 'Battery → Restricted' inside System App Info. Still tracks your frozen apps (" + frozen.size() + ") locally.",
                items.toArray(new UiDialogs.ActionItem[0])
        );
    }

    private void showFreezePicker() {
        List<AppEntry> apps = AppRepository.get().getCachedApps();
        List<UiDialogs.ActionItem> items = new ArrayList<>();
        for (AppEntry app : apps) {
            String label = prefs.getDisplayLabel(app);
            boolean isFrozen = prefs.isFrozen(app.packageName);
            items.add(new UiDialogs.ActionItem(
                    (isFrozen ? "❄  " : "") + label,
                    app.packageName,
                    () -> {
                        prefs.setFrozen(app.packageName, true);
                        renderFavorites(AppRepository.get().getCachedApps());
                        SystemIntents.openAppInfo(this, app.packageName);
                    }
            ));
        }
        UiDialogs.showActionSheet(
                this,
                palette,
                prefs.getFontId(),
                "Select app to restrict",
                "Tap any app to bookmark it as frozen and open its Battery / Force stop page.",
                items.toArray(new UiDialogs.ActionItem[0])
        );
    }

    private void showSettingsSheet() {
        int fontId = prefs.getFontId();
        String alignLabel = prefs.getAlignment() == Prefs.ALIGN_CENTER
                ? "Center"
                : prefs.getAlignment() == Prefs.ALIGN_RIGHT ? "Right" : "Left";
        String sizeLabel = prefs.getTextSizeMode() == Prefs.TEXT_SMALL
                ? "Compact"
                : prefs.getTextSizeMode() == Prefs.TEXT_LARGE ? "Large" : "Medium";

        UiDialogs.showActionSheet(
                this,
                palette,
                fontId,
                "Still Settings",
                "v2.0.0 · 100% offline · zero tracking",
                new UiDialogs.ActionItem(
                        "Set as default launcher",
                        "Make Still your phone's Home screen",
                        () -> SystemIntents.openDefaultLauncherPicker(this)
                ),
                new UiDialogs.ActionItem(
                        "Font: " + FontStyle.nameOf(fontId),
                        "Choose from 6 clean built-in fonts",
                        this::showFontPicker
                ),
                new UiDialogs.ActionItem(
                        "Theme: " + palette.name,
                        "5 palettes (OLED, Slate, Paper, Midnight, Forest)",
                        this::showThemePicker
                ),
                new UiDialogs.ActionItem(
                        "App icons: " + prefs.getIconModeName(),
                        "Cycle Off (text-only) / Color / Minimal Mono",
                        () -> {
                            prefs.setIconMode((prefs.getIconMode() + 1) % 3);
                            applyThemeAndPrefs();
                        }
                ),
                new UiDialogs.ActionItem(
                        "Wallpaper mode: " + (prefs.isUseWallpaper() ? "On (dim " + prefs.getWallpaperDim() + "%)" : "Off"),
                        "Show your phone wallpaper behind Home",
                        this::showWallpaperSettings
                ),
                new UiDialogs.ActionItem(
                        "Clock style: " + prefs.getClockStyleName(),
                        "Classic / Stacked / Compact",
                        () -> {
                            prefs.setClockStyle((prefs.getClockStyle() + 1) % 3);
                            applyThemeAndPrefs();
                        }
                ),
                new UiDialogs.ActionItem(
                        "Alignment: " + alignLabel,
                        "Left, center, or right",
                        () -> {
                            prefs.setAlignment((prefs.getAlignment() + 1) % 3);
                            applyThemeAndPrefs();
                        }
                ),
                new UiDialogs.ActionItem(
                        "Text size: " + sizeLabel,
                        "Compact, medium, or large",
                        () -> {
                            prefs.setTextSizeMode((prefs.getTextSizeMode() + 1) % 3);
                            applyThemeAndPrefs();
                        }
                ),
                new UiDialogs.ActionItem(
                        "Double-tap to lock: " + (prefs.isDoubleTapLock() ? (LockService.isEnabled() ? "Active" : "Needs setup") : "Off"),
                        "Double-tap empty home space to turn screen off",
                        this::showDoubleTapLockSheet
                ),
                new UiDialogs.ActionItem(
                        "Screen time & app usage",
                        UsageHelper.hasUsageAccess(this) ? "View Today / 7 days" : "Tap to enable optional Usage Access",
                        () -> showScreenTimeSheet(1)
                ),
                new UiDialogs.ActionItem(
                        "Freeze & battery manager",
                        prefs.getFrozenApps().size() + " restricted app bookmarks",
                        this::showFreezeManagerSheet
                ),
                new UiDialogs.ActionItem(
                        "Daily focus note",
                        prefs.getFocusNote().isEmpty() ? "Add a quiet reminder on home" : prefs.getFocusNote(),
                        this::editFocusNote
                ),
                new UiDialogs.ActionItem(
                        "Swipe shortcuts: " + (prefs.isSwipeShortcutsEnabled() ? "On" : "Off"),
                        "Customize left & right swipe apps",
                        this::showSwipeSettings
                ),
                new UiDialogs.ActionItem(
                        "Display toggles",
                        "Battery, date, usage badge, drawer recents, keyboard",
                        this::showDisplayToggles
                ),
                new UiDialogs.ActionItem(
                        "Hidden apps (" + prefs.getHiddenApps().size() + ")",
                        "View and restore hidden apps",
                        this::showHiddenAppsSheet
                ),
                new UiDialogs.ActionItem(
                        "Backup / Restore settings",
                        "Offline JSON export & import via clipboard",
                        this::showBackupSheet
                ),
                new UiDialogs.ActionItem(
                        getString(R.string.privacy_title),
                        "Inspect exact permissions & offline guarantee",
                        this::showPrivacySheet
                )
        );
    }

    private void showFontPicker() {
        UiDialogs.ActionItem[] items = new UiDialogs.ActionItem[FontStyle.COUNT];
        int current = prefs.getFontId();
        for (int i = 0; i < FontStyle.COUNT; i++) {
            final int id = i;
            items[i] = new UiDialogs.ActionItem(
                    (id == current ? "●  " : "    ") + FontStyle.nameOf(id),
                    "Aa Bb 12:34",
                    () -> {
                        prefs.setFontId(id);
                        applyThemeAndPrefs();
                    }
            );
        }
        UiDialogs.showActionSheet(this, palette, current, "Choose Font", "Built-in offline Android fonts.", items);
    }

    private void showThemePicker() {
        UiDialogs.ActionItem[] items = new UiDialogs.ActionItem[ThemePalette.COUNT];
        int current = prefs.getThemeId();
        for (int i = 0; i < ThemePalette.COUNT; i++) {
            final int id = i;
            ThemePalette p = ThemePalette.of(id);
            items[i] = new UiDialogs.ActionItem(
                    (id == current ? "●  " : "    ") + p.name,
                    p.lightSystemBars ? "Light theme" : "Dark theme",
                    () -> {
                        prefs.setThemeId(id);
                        palette = ThemePalette.of(id);
                        palette.applyToWindow(this, prefs.isUseWallpaper());
                        applyThemeAndPrefs();
                    }
            );
        }
        UiDialogs.showActionSheet(this, palette, prefs.getFontId(), "Choose Theme", null, items);
    }

    private void showWallpaperSettings() {
        UiDialogs.showActionSheet(
                this,
                palette,
                prefs.getFontId(),
                "Wallpaper",
                "Show your phone's wallpaper behind the minimal home screen with an optional readability tint.",
                new UiDialogs.ActionItem(
                        "Show system wallpaper: " + (prefs.isUseWallpaper() ? "On" : "Off"),
                        "Toggle transparent home background",
                        () -> {
                            boolean next = !prefs.isUseWallpaper();
                            prefs.setUseWallpaper(next);
                            palette.applyToWindow(this, next);
                            applyThemeAndPrefs();
                        }
                ),
                new UiDialogs.ActionItem(
                        "Set new wallpaper",
                        "Open Android's wallpaper picker",
                        () -> SystemIntents.openWallpaperPicker(this)
                ),
                new UiDialogs.ActionItem("Dim tint: 20% (Bright)", null, () -> setWallpaperDimAndApply(20)),
                new UiDialogs.ActionItem("Dim tint: 45% (Balanced)", null, () -> setWallpaperDimAndApply(45)),
                new UiDialogs.ActionItem("Dim tint: 65% (Calm Dark)", null, () -> setWallpaperDimAndApply(65)),
                new UiDialogs.ActionItem("Dim tint: 80% (Deep Focus)", null, () -> setWallpaperDimAndApply(80))
        );
    }

    private void setWallpaperDimAndApply(int dim) {
        prefs.setUseWallpaper(true);
        prefs.setWallpaperDim(dim);
        palette.applyToWindow(this, true);
        applyThemeAndPrefs();
    }

    private void showDoubleTapLockSheet() {
        boolean serviceOn = LockService.isEnabled();
        UiDialogs.showActionSheet(
                this,
                palette,
                prefs.getFontId(),
                "Double-Tap to Lock",
                serviceOn
                        ? "Active. Double-tap empty space on Home to lock your screen immediately."
                        : "Uses a minimal zero-content Accessibility service ('Still Double-Tap Lock') that only calls lockScreen(). It cannot read your screen, passwords, or notifications.",
                new UiDialogs.ActionItem(
                        "Double-tap gesture: " + (prefs.isDoubleTapLock() ? "On" : "Off"),
                        null,
                        () -> prefs.setDoubleTapLock(!prefs.isDoubleTapLock())
                ),
                new UiDialogs.ActionItem(
                        serviceOn ? "Accessibility settings (Enabled)" : "Enable 'Still Double-Tap Lock'",
                        "Settings → Accessibility → Still Double-Tap Lock",
                        () -> SystemIntents.openAccessibilitySettings(this)
                ),
                serviceOn ? new UiDialogs.ActionItem("Test lock now", null, this::triggerScreenLock) : null
        );
    }

    private void showSwipeSettings() {
        String leftKey = prefs.getSwipeLeftApp();
        String rightKey = prefs.getSwipeRightApp();
        AppEntry leftApp = leftKey.isEmpty() ? null : AppRepository.get().findByKey(leftKey);
        AppEntry rightApp = rightKey.isEmpty() ? null : AppRepository.get().findByKey(rightKey);

        UiDialogs.showActionSheet(
                this,
                palette,
                prefs.getFontId(),
                "Swipe Shortcuts",
                "Swipe left or right on the home screen to launch apps quickly.",
                new UiDialogs.ActionItem(
                        "Swipe shortcuts: " + (prefs.isSwipeShortcutsEnabled() ? "On" : "Off"),
                        null,
                        () -> prefs.setSwipeShortcutsEnabled(!prefs.isSwipeShortcutsEnabled())
                ),
                new UiDialogs.ActionItem(
                        "Swipe left: " + (leftApp != null ? prefs.getDisplayLabel(leftApp) : "Camera (default)"),
                        "Tap to pick any app",
                        () -> showSwipeAppPicker(true)
                ),
                new UiDialogs.ActionItem(
                        "Swipe right: " + (rightApp != null ? prefs.getDisplayLabel(rightApp) : "Phone (default)"),
                        "Tap to pick any app",
                        () -> showSwipeAppPicker(false)
                )
        );
    }

    private void showSwipeAppPicker(boolean isLeft) {
        List<AppEntry> apps = AppRepository.get().getCachedApps();
        List<UiDialogs.ActionItem> items = new ArrayList<>();
        items.add(new UiDialogs.ActionItem(
                isLeft ? "Default (Camera)" : "Default (Phone)",
                null,
                () -> {
                    if (isLeft) prefs.setSwipeLeftApp("");
                    else prefs.setSwipeRightApp("");
                }
        ));
        for (AppEntry app : apps) {
            items.add(new UiDialogs.ActionItem(
                    prefs.getDisplayLabel(app),
                    null,
                    () -> {
                        if (isLeft) prefs.setSwipeLeftApp(app.componentKey);
                        else prefs.setSwipeRightApp(app.componentKey);
                    }
            ));
        }
        UiDialogs.showActionSheet(
                this,
                palette,
                prefs.getFontId(),
                isLeft ? "Swipe Left App" : "Swipe Right App",
                null,
                items.toArray(new UiDialogs.ActionItem[0])
        );
    }

    private void showDisplayToggles() {
        UiDialogs.showActionSheet(
                this,
                palette,
                prefs.getFontId(),
                "Display & Drawer Options",
                null,
                new UiDialogs.ActionItem("Battery pill: " + (prefs.isShowBattery() ? "On" : "Off"), null, () -> {
                    prefs.setShowBattery(!prefs.isShowBattery());
                    applyThemeAndPrefs();
                }),
                new UiDialogs.ActionItem("Date display: " + (prefs.isShowDate() ? "On" : "Off"), null, () -> {
                    prefs.setShowDate(!prefs.isShowDate());
                    applyThemeAndPrefs();
                }),
                new UiDialogs.ActionItem("Screen time badge: " + (prefs.isShowUsageBadge() ? "On" : "Off"), null, () -> {
                    prefs.setShowUsageBadge(!prefs.isShowUsageBadge());
                    applyThemeAndPrefs();
                }),
                new UiDialogs.ActionItem("Recent apps in drawer: " + (prefs.isShowRecents() ? "On" : "Off"), null, () ->
                        prefs.setShowRecents(!prefs.isShowRecents())),
                new UiDialogs.ActionItem("Auto-open keyboard in drawer: " + (prefs.isAutoKeyboard() ? "On" : "Off"), null, () ->
                        prefs.setAutoKeyboard(!prefs.isAutoKeyboard())),
                new UiDialogs.ActionItem("Auto-launch single search match: " + (prefs.isAutoLaunchSingle() ? "On" : "Off"), null, () ->
                        prefs.setAutoLaunchSingle(!prefs.isAutoLaunchSingle()))
        );
    }

    private void showBackupSheet() {
        UiDialogs.showActionSheet(
                this,
                palette,
                prefs.getFontId(),
                "Backup & Restore",
                "100% offline JSON backup via clipboard. No storage permission or cloud needed.",
                new UiDialogs.ActionItem(
                        "Copy backup JSON",
                        "Saves theme, font, favorites, aliases & preferences",
                        () -> {
                            String json = prefs.exportJson();
                            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                            if (cm != null) {
                                cm.setPrimaryClip(ClipData.newPlainText("Still Launcher Backup", json));
                                Toast.makeText(this, "Backup copied to clipboard", Toast.LENGTH_SHORT).show();
                            }
                        }
                ),
                new UiDialogs.ActionItem(
                        "Restore from JSON",
                        "Paste a previously copied backup",
                        () -> UiDialogs.showTextPrompt(
                                this,
                                palette,
                                prefs.getFontId(),
                                "Restore Backup",
                                "Paste your Still Launcher JSON backup below.",
                                "",
                                "{ ... }",
                                true,
                                json -> {
                                    boolean ok = prefs.importJson(json);
                                    if (ok) {
                                        palette = ThemePalette.of(prefs.getThemeId());
                                        palette.applyToWindow(this, prefs.isUseWallpaper());
                                        applyThemeAndPrefs();
                                        Toast.makeText(this, "Settings restored", Toast.LENGTH_SHORT).show();
                                    } else {
                                        Toast.makeText(this, "Invalid backup JSON", Toast.LENGTH_SHORT).show();
                                    }
                                }
                        )
                ),
                new UiDialogs.ActionItem(
                        "Reset home favorites",
                        "Re-pick default apps automatically",
                        () -> {
                            prefs.resetFavorites();
                            List<AppEntry> apps = AppRepository.get().getCachedApps();
                            if (!apps.isEmpty()) {
                                prefs.setFavorites(AppRepository.pickDefaultFavorites(apps));
                            }
                            renderFavorites(apps);
                            Toast.makeText(this, "Favorites reset", Toast.LENGTH_SHORT).show();
                        }
                )
        );
    }

    private void editFocusNote() {
        UiDialogs.showTextPrompt(
                this,
                palette,
                prefs.getFontId(),
                "Daily Focus Note",
                "Leave empty to hide the note from Home.",
                prefs.getFocusNote(),
                "Stay focused on what matters…",
                false,
                value -> {
                    prefs.setFocusNote(value);
                    applyThemeAndPrefs();
                }
        );
    }

    private void showHiddenAppsSheet() {
        Set<String> hidden = prefs.getHiddenApps();
        if (hidden.isEmpty()) {
            UiDialogs.showActionSheet(
                    this,
                    palette,
                    prefs.getFontId(),
                    "Hidden apps",
                    "No apps are hidden. Long-press any app in the drawer to hide it."
            );
            return;
        }
        List<UiDialogs.ActionItem> items = new ArrayList<>();
        for (String key : hidden) {
            AppEntry entry = AppRepository.get().findByKey(key);
            String label = entry != null ? prefs.getDisplayLabel(entry) : key.split("/")[0];
            items.add(new UiDialogs.ActionItem(label, "Tap to unhide", () -> {
                prefs.setHidden(key, false);
                Toast.makeText(this, "Unhidden " + label, Toast.LENGTH_SHORT).show();
            }));
        }
        UiDialogs.showActionSheet(
                this,
                palette,
                prefs.getFontId(),
                "Hidden apps",
                "Tap an app to restore it in the drawer.",
                items.toArray(new UiDialogs.ActionItem[0])
        );
    }

    private void showPrivacySheet() {
        String body = "• NO INTERNET permission (cannot go online)\n"
                + "• NO location, contacts, SMS, camera, mic, or storage\n"
                + "• NO analytics, ads, trackers, or third-party SDKs\n"
                + "• NO cloud backup (allowBackup=false)\n"
                + "• Optional: Usage Access (strictly local Screen Time)\n"
                + "• Optional: LockService (zero screen content, lock only)";
        UiDialogs.showActionSheet(this, palette, prefs.getFontId(), getString(R.string.privacy_title), body);
    }

    private void triggerScreenLock() {
        if (!LockService.lockNow()) {
            Toast.makeText(this, "Enable 'Still Double-Tap Lock' in Accessibility", Toast.LENGTH_SHORT).show();
            SystemIntents.openAccessibilitySettings(this);
        }
    }

    private void setupGestures() {
        gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return false;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                if (prefs.isDoubleTapLock()) {
                    triggerScreenLock();
                    return true;
                }
                return false;
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (e1 == null || e2 == null) {
                    return false;
                }
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                float absX = Math.abs(dx);
                float absY = Math.abs(dy);

                if (absY > absX && absY > swipeMinDistance && Math.abs(velocityY) > SWIPE_MIN_VELOCITY) {
                    if (dy < 0) {
                        openDrawer(prefs.isAutoKeyboard());
                    } else if (!SystemIntents.expandNotificationShade(HomeActivity.this)) {
                        openDrawer(true);
                    }
                    return true;
                }
                if (prefs.isSwipeShortcutsEnabled()
                        && absX > absY
                        && absX > swipeMinDistance
                        && absX > touchSlop * 3
                        && Math.abs(velocityX) > SWIPE_MIN_VELOCITY) {
                    if (dx < 0) {
                        launchSwipeTarget(prefs.getSwipeLeftApp(), true);
                    } else {
                        launchSwipeTarget(prefs.getSwipeRightApp(), false);
                    }
                    return true;
                }
                return false;
            }
        });
    }

    private void launchSwipeTarget(String key, boolean isLeftDefaultCamera) {
        if (key != null && !key.isEmpty()) {
            AppEntry app = AppRepository.get().findByKey(key);
            if (app != null && SystemIntents.launchApp(this, app, prefs)) {
                return;
            }
        }
        if (isLeftDefaultCamera) {
            SystemIntents.openCamera(this);
        } else {
            SystemIntents.openDialer(this);
        }
    }

    private void openDrawer(boolean focusSearch) {
        Intent intent = new Intent(this, DrawerActivity.class);
        intent.putExtra(DrawerActivity.EXTRA_FOCUS_SEARCH, focusSearch);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    private void registerDynamicReceivers() {
        if (receiversRegistered) {
            return;
        }
        try {
            IntentFilter batteryFilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            Intent sticky;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                try {
                    sticky = registerReceiver(batteryReceiver, batteryFilter, Context.RECEIVER_NOT_EXPORTED);
                } catch (SecurityException e) {
                    sticky = registerReceiver(batteryReceiver, batteryFilter, Context.RECEIVER_EXPORTED);
                }
            } else {
                sticky = registerReceiver(batteryReceiver, batteryFilter);
            }
            if (sticky != null) {
                updateBatteryText(sticky);
            }
        } catch (Throwable ignored) {
        }

        try {
            IntentFilter pkgFilter = new IntentFilter();
            pkgFilter.addAction(Intent.ACTION_PACKAGE_ADDED);
            pkgFilter.addAction(Intent.ACTION_PACKAGE_REMOVED);
            pkgFilter.addAction(Intent.ACTION_PACKAGE_CHANGED);
            pkgFilter.addDataScheme("package");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                try {
                    registerReceiver(packageReceiver, pkgFilter, Context.RECEIVER_NOT_EXPORTED);
                } catch (SecurityException e) {
                    registerReceiver(packageReceiver, pkgFilter, Context.RECEIVER_EXPORTED);
                }
            } else {
                registerReceiver(packageReceiver, pkgFilter);
            }
        } catch (Throwable ignored) {
        }
        receiversRegistered = true;
    }

    private void unregisterDynamicReceivers() {
        if (!receiversRegistered) {
            return;
        }
        try {
            unregisterReceiver(batteryReceiver);
        } catch (Throwable ignored) {
        }
        try {
            unregisterReceiver(packageReceiver);
        } catch (Throwable ignored) {
        }
        receiversRegistered = false;
    }

    private void updateBatteryText(Intent intent) {
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        if (level < 0 || scale <= 0) {
            batteryView.setText("");
            return;
        }
        lastBatteryPct = Math.round((level * 100f) / scale);
        lastCharging = status == BatteryManager.BATTERY_STATUS_CHARGING
                || status == BatteryManager.BATTERY_STATUS_FULL;
        batteryView.setText(lastCharging ? lastBatteryPct + "%  ⚡" : lastBatteryPct + "%");
        styleBatteryBar();
    }

    private static AppEntry findFirstByPackage(List<AppEntry> apps, String pkg) {
        for (AppEntry app : apps) {
            if (app.packageName.equals(pkg)) {
                return app;
            }
        }
        return null;
    }

    private int dp(int value) {
        return Math.round(value * density);
    }
}
