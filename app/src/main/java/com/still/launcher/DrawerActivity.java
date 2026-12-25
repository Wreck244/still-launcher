package com.still.launcher;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Upgraded v2.0.0 offline A-Z app drawer with fonts, lazy icons, recent apps strip,
 * custom app renaming, frozen-app controls, thumb search, and A-Z quick index.
 */
public final class DrawerActivity extends Activity {
    static final String EXTRA_FOCUS_SEARCH = "focus_search";
    private static final String[] ALPHABET = {
            "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M",
            "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z", "#"
    };

    private Prefs prefs;
    private ThemePalette palette;
    private float density;

    private LinearLayout root;
    private TextView countView;
    private TextView closeButton;
    private LinearLayout recentsRow;
    private ListView listView;
    private TextView emptyView;
    private LinearLayout indexStrip;
    private LinearLayout searchBar;
    private EditText searchInput;
    private TextView clearButton;

    private AppListAdapter adapter;
    private List<AppEntry> allVisibleApps = new ArrayList<>();
    private List<AppEntry> filteredApps = new ArrayList<>();
    private int lastQueryLength = 0;
    private boolean receiversRegistered;

    private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            AppRepository.get().markDirty();
            IconCache.get().clear();
            loadApps(true);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CrashGuard.install(this);
        prefs = new Prefs(this);
        density = getResources().getDisplayMetrics().density;
        palette = ThemePalette.of(prefs.getThemeId());

        buildUi();
        palette.applyToWindow(this, false);
        applyInsets();
        applyTheme();
        loadApps(false);

        boolean focusSearch = getIntent().getBooleanExtra(EXTRA_FOCUS_SEARCH, false);
        if (focusSearch) {
            searchInput.postDelayed(this::showKeyboard, 120);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!receiversRegistered) {
            try {
                IntentFilter filter = new IntentFilter();
                filter.addAction(Intent.ACTION_PACKAGE_ADDED);
                filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
                filter.addAction(Intent.ACTION_PACKAGE_CHANGED);
                filter.addDataScheme("package");
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    try {
                        registerReceiver(packageReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
                    } catch (SecurityException e) {
                        registerReceiver(packageReceiver, filter, Context.RECEIVER_EXPORTED);
                    }
                } else {
                    registerReceiver(packageReceiver, filter);
                }
            } catch (Throwable ignored) {
            }
            receiversRegistered = true;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        palette = ThemePalette.of(prefs.getThemeId());
        palette.applyToWindow(this, false);
        applyTheme();
        loadApps(false);
    }

    @Override
    protected void onStop() {
        if (receiversRegistered) {
            try {
                unregisterReceiver(packageReceiver);
            } catch (Throwable ignored) {
            }
            receiversRegistered = false;
        }
        super.onStop();
    }

    @Override
    public void finish() {
        hideKeyboard();
        super.finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    private void buildUi() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        // Top subtle bar
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(24), dp(4), dp(12), dp(2));

        countView = new TextView(this);
        countView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        countView.setLetterSpacing(0.10f);
        countView.setAllCaps(true);
        topBar.addView(countView, new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
        ));

        closeButton = new TextView(this);
        closeButton.setText("↓");
        closeButton.setContentDescription(getString(R.string.close_drawer));
        closeButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
        closeButton.setGravity(Gravity.CENTER);
        closeButton.setMinimumWidth(dp(48));
        closeButton.setMinimumHeight(dp(48));
        closeButton.setOnClickListener(v -> finish());
        topBar.addView(closeButton, new LinearLayout.LayoutParams(dp(48), dp(48)));

        root.addView(topBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        // Optional recent apps chips strip
        recentsRow = new LinearLayout(this);
        recentsRow.setOrientation(LinearLayout.HORIZONTAL);
        recentsRow.setPadding(dp(18), dp(2), dp(18), dp(6));
        root.addView(recentsRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        // Main list + right A-Z quick index overlay
        FrameLayout listFrame = new FrameLayout(this);

        listView = new ListView(this);
        listView.setDivider(null);
        listView.setDividerHeight(0);
        listView.setVerticalScrollBarEnabled(false);
        listView.setClipToPadding(false);
        listView.setPadding(0, dp(2), 0, dp(12));

        adapter = new AppListAdapter(this, prefs, palette);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((parent, view, position, id) -> {
            AppEntry app = adapter.getAppAt(position);
            if (app != null) {
                launchAndReturn(app);
            }
        });
        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            AppEntry app = adapter.getAppAt(position);
            if (app != null) {
                showAppOptions(app);
                return true;
            }
            return false;
        });

        listFrame.addView(listView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        emptyView = new TextView(this);
        emptyView.setText("No matching apps");
        emptyView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setVisibility(View.GONE);
        listFrame.addView(emptyView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        indexStrip = buildQuickIndexStrip();
        FrameLayout.LayoutParams stripLp = new FrameLayout.LayoutParams(
                dp(26),
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.END | Gravity.CENTER_VERTICAL
        );
        stripLp.rightMargin = dp(4);
        stripLp.topMargin = dp(6);
        stripLp.bottomMargin = dp(6);
        listFrame.addView(indexStrip, stripLp);

        root.addView(listFrame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
        ));

        // Ergonomic bottom search bar
        searchBar = new LinearLayout(this);
        searchBar.setOrientation(LinearLayout.HORIZONTAL);
        searchBar.setGravity(Gravity.CENTER_VERTICAL);
        searchBar.setPadding(dp(16), dp(2), dp(6), dp(2));

        searchInput = new EditText(this);
        searchInput.setHint(getString(R.string.search_hint));
        searchInput.setSingleLine(true);
        searchInput.setBackground(null);
        searchInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        searchInput.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        searchInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        searchInput.setMinHeight(dp(48));
        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if ((actionId == EditorInfo.IME_ACTION_GO
                    || actionId == EditorInfo.IME_ACTION_SEARCH
                    || actionId == EditorInfo.IME_ACTION_DONE)
                    && !filteredApps.isEmpty()) {
                launchAndReturn(filteredApps.get(0));
                return true;
            }
            return false;
        });
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                String query = s == null ? "" : s.toString();
                boolean growing = query.length() > lastQueryLength;
                lastQueryLength = query.length();
                clearButton.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
                applyFilter(query, growing);
            }
        });
        searchBar.addView(searchInput, new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
        ));

        clearButton = new TextView(this);
        clearButton.setText("×");
        clearButton.setContentDescription(getString(R.string.clear_search));
        clearButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
        clearButton.setGravity(Gravity.CENTER);
        clearButton.setMinimumWidth(dp(44));
        clearButton.setMinimumHeight(dp(44));
        clearButton.setVisibility(View.GONE);
        clearButton.setOnClickListener(v -> searchInput.setText(""));
        searchBar.addView(clearButton, new LinearLayout.LayoutParams(dp(44), dp(44)));

        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        searchLp.setMargins(dp(16), dp(8), dp(16), dp(8));
        root.addView(searchBar, searchLp);

        setContentView(root);
    }

    private LinearLayout buildQuickIndexStrip() {
        LinearLayout strip = new LinearLayout(this);
        strip.setOrientation(LinearLayout.VERTICAL);
        strip.setGravity(Gravity.CENTER);

        for (String letter : ALPHABET) {
            TextView tv = new TextView(this);
            tv.setText(letter);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
            tv.setGravity(Gravity.CENTER);
            strip.addView(tv, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    0,
                    1f
            ));
        }

        strip.setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                int h = v.getHeight();
                if (h > 0) {
                    int idx = (int) Math.floor((event.getY() / h) * ALPHABET.length);
                    if (idx < 0) idx = 0;
                    if (idx >= ALPHABET.length) idx = ALPHABET.length - 1;
                    int pos = adapter.getPositionForSection(ALPHABET[idx]);
                    if (pos >= 0) {
                        listView.setSelection(pos);
                    }
                }
                return true;
            }
            return false;
        });
        return strip;
    }

    private void applyInsets() {
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top;
            int bottom;
            int left;
            int right;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars()
                                | WindowInsets.Type.displayCutout()
                                | WindowInsets.Type.ime()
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
            v.setPadding(left, top + dp(4), right, bottom + dp(6));
            return insets;
        });
    }

    private void applyTheme() {
        Typeface tf = FontStyle.typefaceOf(prefs.getFontId());
        root.setBackgroundColor(palette.background);
        countView.setTypeface(tf);
        countView.setTextColor(palette.textSecondary);
        closeButton.setTypeface(tf);
        closeButton.setTextColor(palette.textSecondary);
        closeButton.setBackground(palette.roundedRowRipple(dp(24)));
        emptyView.setTypeface(tf);
        emptyView.setTextColor(palette.textSecondary);

        searchBar.setBackground(palette.roundedSurface(dp(18)));
        searchInput.setTypeface(tf);
        searchInput.setTextColor(palette.textPrimary);
        searchInput.setHintTextColor(palette.textSecondary);
        clearButton.setTypeface(tf);
        clearButton.setTextColor(palette.textSecondary);
        clearButton.setBackground(palette.roundedRowRipple(dp(22)));

        for (int i = 0; i < indexStrip.getChildCount(); i++) {
            View child = indexStrip.getChildAt(i);
            if (child instanceof TextView) {
                ((TextView) child).setTypeface(tf);
                ((TextView) child).setTextColor(palette.textSecondary);
            }
        }
        adapter.updateStyle(palette, prefs);
        renderRecents();
    }

    private void renderRecents() {
        recentsRow.removeAllViews();
        if (!prefs.isShowRecents()) {
            recentsRow.setVisibility(View.GONE);
            return;
        }
        String query = searchInput.getText() == null ? "" : searchInput.getText().toString().trim();
        if (!query.isEmpty()) {
            recentsRow.setVisibility(View.GONE);
            return;
        }
        List<String> keys = prefs.getRecentApps();
        Set<String> hidden = prefs.getHiddenApps();
        List<AppEntry> resolved = new ArrayList<>();
        for (String key : keys) {
            if (hidden.contains(key)) continue;
            AppEntry app = AppRepository.get().findByKey(key);
            if (app != null) resolved.add(app);
        }
        if (resolved.isEmpty()) {
            recentsRow.setVisibility(View.GONE);
            return;
        }
        recentsRow.setVisibility(View.VISIBLE);
        Typeface tf = FontStyle.typefaceOf(prefs.getFontId());
        for (int i = 0; i < resolved.size(); i++) {
            final AppEntry app = resolved.get(i);
            TextView chip = new TextView(this);
            chip.setText(prefs.getDisplayLabel(app));
            chip.setTypeface(tf);
            chip.setTextColor(palette.textPrimary);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            chip.setSingleLine(true);
            chip.setEllipsize(android.text.TextUtils.TruncateAt.END);
            chip.setPadding(dp(12), dp(7), dp(12), dp(7));
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(palette.pillRipple(dp(14), false));
            chip.setOnClickListener(v -> launchAndReturn(app));
            chip.setOnLongClickListener(v -> {
                showAppOptions(app);
                return true;
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
            );
            if (i < resolved.size() - 1) {
                lp.rightMargin = dp(6);
            }
            recentsRow.addView(chip, lp);
        }
    }

    private void loadApps(boolean force) {
        AppRepository.get().loadApps(this, force, apps -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            Set<String> hidden = prefs.getHiddenApps();
            allVisibleApps = new ArrayList<>(apps.size());
            for (AppEntry app : apps) {
                if (!hidden.contains(app.componentKey)) {
                    allVisibleApps.add(app);
                }
            }
            Collator collator = Collator.getInstance(Locale.getDefault());
            collator.setStrength(Collator.PRIMARY);
            allVisibleApps.sort((a, b) -> {
                int cmp = collator.compare(prefs.getDisplayLabel(a), prefs.getDisplayLabel(b));
                return cmp != 0 ? cmp : a.packageName.compareTo(b.packageName);
            });
            renderRecents();
            applyFilter(searchInput.getText() == null ? "" : searchInput.getText().toString(), false);
        });
    }

    private void applyFilter(String rawQuery, boolean allowAutoLaunch) {
        String query = AppEntry.normalize(rawQuery);
        boolean filtering = !query.isEmpty();

        if (!filtering) {
            filteredApps = new ArrayList<>(allVisibleApps);
        } else {
            List<AppEntry> prefixMatches = new ArrayList<>();
            List<AppEntry> containsMatches = new ArrayList<>();
            for (AppEntry app : allVisibleApps) {
                String norm = AppEntry.normalize(prefs.getDisplayLabel(app));
                if (norm.startsWith(query) || app.normalizedLabel.startsWith(query)) {
                    prefixMatches.add(app);
                } else if (norm.contains(query) || app.normalizedLabel.contains(query)) {
                    containsMatches.add(app);
                }
            }
            filteredApps = new ArrayList<>(prefixMatches.size() + containsMatches.size());
            filteredApps.addAll(prefixMatches);
            filteredApps.addAll(containsMatches);
        }

        renderRecents();
        adapter.setApps(filteredApps, !filtering);
        indexStrip.setVisibility(filtering || filteredApps.size() < 12 ? View.GONE : View.VISIBLE);
        emptyView.setVisibility(filteredApps.isEmpty() ? View.VISIBLE : View.GONE);
        countView.setText(filteredApps.size() + (filteredApps.size() == 1 ? " app" : " apps"));

        if (allowAutoLaunch && filtering && prefs.isAutoLaunchSingle() && filteredApps.size() == 1) {
            launchAndReturn(filteredApps.get(0));
        }
    }

    private void showAppOptions(AppEntry app) {
        String display = prefs.getDisplayLabel(app);
        boolean isFav = prefs.getFavorites().contains(app.componentKey);
        boolean isFrozen = prefs.isFrozen(app.packageName);

        UiDialogs.showActionSheet(
                this,
                palette,
                prefs.getFontId(),
                display,
                app.packageName,
                new UiDialogs.ActionItem(
                        isFav ? "Unpin from home" : "Pin to home",
                        isFav
                                ? "Remove from home screen favorites"
                                : "Max " + Prefs.MAX_FAVORITES + " favorites on home screen",
                        () -> {
                            if (isFav) {
                                prefs.removeFavorite(app.componentKey);
                                Toast.makeText(this, "Unpinned " + display, Toast.LENGTH_SHORT).show();
                            } else {
                                boolean added = prefs.addFavorite(app.componentKey);
                                Toast.makeText(
                                        this,
                                        added ? "Pinned " + display : "Home limit reached (" + Prefs.MAX_FAVORITES + ")",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        }
                ),
                new UiDialogs.ActionItem("Rename app", "Set a custom label on home & drawer", () ->
                        UiDialogs.showTextPrompt(
                                this,
                                palette,
                                prefs.getFontId(),
                                "Rename " + app.label,
                                "Leave empty to restore original name.",
                                prefs.getAlias(app.componentKey),
                                app.label,
                                false,
                                value -> {
                                    prefs.setAlias(app.componentKey, value);
                                    loadApps(false);
                                }
                        )
                ),
                new UiDialogs.ActionItem(
                        isFrozen ? "Manage frozen app / App Info" : "Freeze background / Force stop",
                        "Opens system Force stop & Battery settings",
                        () -> {
                            prefs.setFrozen(app.packageName, true);
                            adapter.notifyDataSetChanged();
                            SystemIntents.openAppInfo(this, app.packageName);
                        }
                ),
                new UiDialogs.ActionItem("Hide app", "Restore anytime from Settings → Hidden apps", () -> {
                    prefs.setHidden(app.componentKey, true);
                    loadApps(false);
                }),
                new UiDialogs.ActionItem("App info", "Permissions, storage, or uninstall", () ->
                        SystemIntents.openAppInfo(this, app.packageName)
                )
        );
    }

    private void launchAndReturn(AppEntry app) {
        if (SystemIntents.launchApp(this, app, prefs)) {
            finish();
        }
    }

    private void showKeyboard() {
        searchInput.requestFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.showSoftInput(searchInput, InputMethodManager.SHOW_IMPLICIT);
        }
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
        }
    }

    private int dp(int value) {
        return Math.round(value * density);
    }
}
