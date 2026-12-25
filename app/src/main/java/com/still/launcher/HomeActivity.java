package com.still.launcher;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Insets;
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
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Calm, zero-distraction home screen:
 * clock, date, optional battery %, pinned favorite apps, and quick gestures.
 */
public final class HomeActivity extends Activity {
    private static final int SWIPE_MIN_VELOCITY = 650;

    private Prefs prefs;
    private ThemePalette palette;
    private float density;
    private int touchSlop;
    private int swipeMinDistance;

    private LinearLayout root;
    private LinearLayout headerRow;
    private LinearLayout clockBlock;
    private TextClock clockView;
    private TextClock dateView;
    private TextView batteryView;
    private TextView settingsButton;
    private LinearLayout favoritesContainer;
    private TextView drawerHint;

    private GestureDetector gestureDetector;
    private boolean receiversRegistered;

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
        palette.applyToWindow(this);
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
        palette.applyToWindow(this);
        applyThemeAndPrefs();
        reloadApps(false);
    }

    @Override
    protected void onStop() {
        unregisterDynamicReceivers();
        super.onStop();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        // Pressing Home returns cleanly to this singleTask screen.
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        // Intentional no-op: pressing Back on the home screen should not close the launcher.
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

        // Top subtle metadata bar (battery + settings dot)
        headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        batteryView = new TextView(this);
        batteryView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        batteryView.setLetterSpacing(0.06f);
        headerRow.addView(batteryView, new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
        ));

        settingsButton = new TextView(this);
        settingsButton.setText("⋯");
        settingsButton.setContentDescription(getString(R.string.open_settings));
        settingsButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
        settingsButton.setGravity(Gravity.CENTER);
        settingsButton.setMinimumWidth(dp(48));
        settingsButton.setMinimumHeight(dp(48));
        settingsButton.setOnClickListener(v -> showSettingsSheet());
        headerRow.addView(settingsButton, new LinearLayout.LayoutParams(
                dp(48),
                dp(48)
        ));

        root.addView(headerRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        // Clock & date block
        clockBlock = new LinearLayout(this);
        clockBlock.setOrientation(LinearLayout.VERTICAL);
        clockBlock.setPadding(0, dp(22), 0, dp(8));

        clockView = new TextClock(this);
        clockView.setFormat12Hour("h:mm");
        clockView.setFormat24Hour("HH:mm");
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
        dateView.setPadding(dp(2), dp(6), dp(2), dp(8));
        dateView.setOnClickListener(v -> SystemIntents.openCalendar(this));
        dateView.setOnLongClickListener(v -> {
            showSettingsSheet();
            return true;
        });
        clockBlock.addView(dateView);

        root.addView(clockBlock, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        // Flexible breathing space pushing favorites into the thumb zone.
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

        // Pinned favorite apps
        favoritesContainer = new LinearLayout(this);
        favoritesContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(favoritesContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        // Small lower spacing
        View spacerBottom = new View(this);
        spacerBottom.setOnLongClickListener(v -> {
            showSettingsSheet();
            return true;
        });
        root.addView(spacerBottom, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                0.35f
        ));

        // Quiet bottom app drawer trigger
        drawerHint = new TextView(this);
        drawerHint.setText("↑  " + getString(R.string.apps_hint));
        drawerHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        drawerHint.setLetterSpacing(0.08f);
        drawerHint.setAllCaps(true);
        drawerHint.setGravity(Gravity.CENTER);
        drawerHint.setMinimumHeight(dp(48));
        drawerHint.setOnClickListener(v -> openDrawer(prefs.isAutoKeyboard()));
        drawerHint.setOnLongClickListener(v -> {
            showSettingsSheet();
            return true;
        });
        root.addView(drawerHint, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        setContentView(root);
    }

    private void applyInsets() {
        final int sidePad = dp(28);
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
            v.setPadding(left + sidePad, top + dp(12), right + sidePad, bottom + dp(12));
            return insets;
        });
    }

    private void applyThemeAndPrefs() {
        root.setBackgroundColor(palette.background);

        int hGravity = prefs.getHorizontalGravity();
        clockBlock.setGravity(hGravity);
        clockView.setGravity(hGravity);
        dateView.setGravity(hGravity);
        favoritesContainer.setGravity(hGravity);

        clockView.setTextColor(palette.textPrimary);
        clockView.setTextSize(TypedValue.COMPLEX_UNIT_SP, prefs.getClockTextSp());
        dateView.setTextColor(palette.textSecondary);
        dateView.setVisibility(prefs.isShowDate() ? View.VISIBLE : View.GONE);

        batteryView.setTextColor(palette.textSecondary);
        batteryView.setVisibility(prefs.isShowBattery() ? View.VISIBLE : View.INVISIBLE);

        settingsButton.setTextColor(palette.textSecondary);
        settingsButton.setBackground(palette.rowRipple());

        drawerHint.setTextColor(palette.textSecondary);
        drawerHint.setBackground(palette.rowRipple());

        renderFavorites(AppRepository.get().getCachedApps());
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
        });
    }

    private void renderFavorites(List<AppEntry> apps) {
        favoritesContainer.removeAllViews();
        if (apps.isEmpty()) {
            return;
        }
        int hGravity = prefs.getHorizontalGravity();
        float textSp = prefs.getFavoriteTextSp();
        Set<String> hidden = prefs.getHiddenApps();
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
            empty.setTextColor(palette.textSecondary);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            empty.setGravity(Gravity.CENTER_VERTICAL | hGravity);
            empty.setMinimumHeight(dp(48));
            empty.setPadding(dp(4), dp(8), dp(4), dp(8));
            empty.setBackground(palette.rowRipple());
            empty.setOnClickListener(v -> openDrawer(false));
            favoritesContainer.addView(empty);
            return;
        }

        for (int i = 0; i < resolved.size(); i++) {
            final AppEntry app = resolved.get(i);
            final int index = i;
            final int count = resolved.size();

            TextView tv = new TextView(this);
            tv.setText(app.label);
            tv.setTextColor(palette.textPrimary);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
            tv.setMaxLines(1);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            tv.setGravity(Gravity.CENTER_VERTICAL | hGravity);
            tv.setMinimumHeight(dp(50));
            tv.setPadding(dp(4), dp(8), dp(4), dp(8));
            tv.setBackground(palette.rowRipple());
            tv.setOnClickListener(v -> SystemIntents.launchApp(this, app));
            tv.setOnLongClickListener(v -> {
                showFavoriteOptions(app, index, count);
                return true;
            });

            favoritesContainer.addView(tv, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
        }
    }

    private void showFavoriteOptions(AppEntry app, int index, int total) {
        UiDialogs.showActionSheet(
                this,
                palette,
                app.label,
                app.packageName,
                index > 0 ? new UiDialogs.ActionItem("Move up", null, () -> {
                    prefs.moveFavorite(app.componentKey, -1);
                    renderFavorites(AppRepository.get().getCachedApps());
                }) : null,
                index < total - 1 ? new UiDialogs.ActionItem("Move down", null, () -> {
                    prefs.moveFavorite(app.componentKey, 1);
                    renderFavorites(AppRepository.get().getCachedApps());
                }) : null,
                new UiDialogs.ActionItem("Unpin from home", "Keep available in app drawer", () -> {
                    prefs.removeFavorite(app.componentKey);
                    renderFavorites(AppRepository.get().getCachedApps());
                }),
                new UiDialogs.ActionItem("Hide app", "Remove from home and drawer", () -> {
                    prefs.setHidden(app.componentKey, true);
                    renderFavorites(AppRepository.get().getCachedApps());
                }),
                new UiDialogs.ActionItem("App info", "Permissions, storage, or uninstall", () ->
                        SystemIntents.openAppInfo(this, app.packageName)
                )
        );
    }

    private void showSettingsSheet() {
        String alignLabel = prefs.getAlignment() == Prefs.ALIGN_CENTER
                ? "Center"
                : prefs.getAlignment() == Prefs.ALIGN_RIGHT ? "Right" : "Left";
        String sizeLabel = prefs.getTextSizeMode() == Prefs.TEXT_SMALL
                ? "Compact"
                : prefs.getTextSizeMode() == Prefs.TEXT_LARGE ? "Large" : "Medium";
        int hiddenCount = prefs.getHiddenApps().size();

        UiDialogs.showActionSheet(
                this,
                palette,
                "Still Settings",
                "100% offline · 0 permissions · no tracking",
                new UiDialogs.ActionItem(
                        "Set as default launcher",
                        "Make Still your phone's Home screen",
                        () -> SystemIntents.openDefaultLauncherPicker(this)
                ),
                new UiDialogs.ActionItem(
                        "Theme: " + palette.name,
                        "Tap to cycle OLED Black / Soft Slate / Warm Paper",
                        () -> {
                            int next = (prefs.getThemeId() + 1) % 3;
                            prefs.setThemeId(next);
                            palette = ThemePalette.of(next);
                            palette.applyToWindow(this);
                            applyThemeAndPrefs();
                        }
                ),
                new UiDialogs.ActionItem(
                        "Alignment: " + alignLabel,
                        "Left, center, or right layout",
                        () -> {
                            prefs.setAlignment((prefs.getAlignment() + 1) % 3);
                            applyThemeAndPrefs();
                        }
                ),
                new UiDialogs.ActionItem(
                        "Text size: " + sizeLabel,
                        "Compact, medium, or large typography",
                        () -> {
                            prefs.setTextSizeMode((prefs.getTextSizeMode() + 1) % 3);
                            applyThemeAndPrefs();
                        }
                ),
                new UiDialogs.ActionItem(
                        "Battery indicator: " + (prefs.isShowBattery() ? "On" : "Off"),
                        "Shown only while screen is visible",
                        () -> {
                            prefs.setShowBattery(!prefs.isShowBattery());
                            applyThemeAndPrefs();
                        }
                ),
                new UiDialogs.ActionItem(
                        "Date display: " + (prefs.isShowDate() ? "On" : "Off"),
                        "Tap date to open calendar",
                        () -> {
                            prefs.setShowDate(!prefs.isShowDate());
                            applyThemeAndPrefs();
                        }
                ),
                new UiDialogs.ActionItem(
                        "Auto-open keyboard in drawer: " + (prefs.isAutoKeyboard() ? "On" : "Off"),
                        "Ready to type when swiping up",
                        () -> prefs.setAutoKeyboard(!prefs.isAutoKeyboard())
                ),
                new UiDialogs.ActionItem(
                        "Auto-launch single search match: " + (prefs.isAutoLaunchSingle() ? "On" : "Off"),
                        "Opens app automatically when 1 result remains",
                        () -> prefs.setAutoLaunchSingle(!prefs.isAutoLaunchSingle())
                ),
                new UiDialogs.ActionItem(
                        "Swipe shortcuts: " + (prefs.isSwipeShortcutsEnabled() ? "On" : "Off"),
                        "Left: Camera · Right: Phone",
                        () -> prefs.setSwipeShortcutsEnabled(!prefs.isSwipeShortcutsEnabled())
                ),
                new UiDialogs.ActionItem(
                        "Hidden apps (" + hiddenCount + ")",
                        "View and restore hidden apps",
                        this::showHiddenAppsSheet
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
                ),
                new UiDialogs.ActionItem(
                        getString(R.string.privacy_title),
                        "Verify zero-permission offline guarantee",
                        this::showPrivacySheet
                )
        );
    }

    private void showHiddenAppsSheet() {
        Set<String> hidden = prefs.getHiddenApps();
        if (hidden.isEmpty()) {
            UiDialogs.showActionSheet(
                    this,
                    palette,
                    "Hidden apps",
                    "No apps are currently hidden. Long-press any app in the drawer to hide it."
            );
            return;
        }
        List<UiDialogs.ActionItem> items = new ArrayList<>();
        for (String key : hidden) {
            AppEntry entry = AppRepository.get().findByKey(key);
            String label = entry != null ? entry.label : key.split("/")[0];
            items.add(new UiDialogs.ActionItem(label, "Tap to unhide", () -> {
                prefs.setHidden(key, false);
                Toast.makeText(this, "Unhidden " + label, Toast.LENGTH_SHORT).show();
            }));
        }
        UiDialogs.showActionSheet(
                this,
                palette,
                "Hidden apps",
                "Tap an app to show it again in the drawer.",
                items.toArray(new UiDialogs.ActionItem[0])
        );
    }

    private void showPrivacySheet() {
        String body = "• Zero Android permissions requested\n"
                + "• No INTERNET permission (cannot send data online)\n"
                + "• No analytics, ads, trackers, or third-party SDKs\n"
                + "• No cloud backup (allowBackup=false)\n"
                + "• No background services or wake locks\n"
                + "• Settings stored only in private local storage";
        UiDialogs.showActionSheet(
                this,
                palette,
                getString(R.string.privacy_title),
                body
        );
    }

    private void setupGestures() {
        gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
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
                        return true;
                    } else {
                        if (!SystemIntents.expandNotificationShade(HomeActivity.this)) {
                            openDrawer(true);
                        }
                        return true;
                    }
                }
                if (prefs.isSwipeShortcutsEnabled()
                        && absX > absY
                        && absX > swipeMinDistance
                        && absX > touchSlop * 3
                        && Math.abs(velocityX) > SWIPE_MIN_VELOCITY) {
                    if (dx < 0) {
                        SystemIntents.openCamera(HomeActivity.this);
                    } else {
                        SystemIntents.openDialer(HomeActivity.this);
                    }
                    return true;
                }
                return false;
            }
        });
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
        } catch (IllegalArgumentException ignored) {
        }
        try {
            unregisterReceiver(packageReceiver);
        } catch (IllegalArgumentException ignored) {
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
        int pct = Math.round((level * 100f) / scale);
        boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                || status == BatteryManager.BATTERY_STATUS_FULL;
        batteryView.setText(charging ? pct + "%  ⚡" : pct + "%");
    }

    private int dp(int value) {
        return Math.round(value * density);
    }
}
