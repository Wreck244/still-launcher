package com.still.launcher;

import android.content.Context;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Fast ViewHolder ListView adapter supporting fonts, custom aliases, lazy Color/Mono icons,
 * frozen-app badges, and A-Z section headers.
 */
final class AppListAdapter extends BaseAdapter {
    private static final int TYPE_HEADER = 0;
    private static final int TYPE_APP = 1;

    private static final class Row {
        final int type;
        final String header;
        final AppEntry app;

        Row(String header) {
            this.type = TYPE_HEADER;
            this.header = header;
            this.app = null;
        }

        Row(AppEntry app) {
            this.type = TYPE_APP;
            this.header = null;
            this.app = app;
        }
    }

    private static final class Holder {
        final LinearLayout container;
        final ImageView icon;
        final TextView text;
        final TextView badge;
        int paletteId = -1;

        Holder(LinearLayout container, ImageView icon, TextView text, TextView badge) {
            this.container = container;
            this.icon = icon;
            this.text = text;
            this.badge = badge;
        }
    }

    private final Context context;
    private final Prefs prefs;
    private final float density;
    private final int iconSizePx;

    private ThemePalette palette;
    private float textSp;
    private int horizontalGravity;
    private int fontId;
    private int iconMode;
    private Typeface typeface;
    private Set<String> frozenPkgs = Collections.emptySet();

    private List<Row> rows = Collections.emptyList();
    private Map<String, Integer> sectionPositions = Collections.emptyMap();

    AppListAdapter(Context context, Prefs prefs, ThemePalette palette) {
        this.context = context;
        this.prefs = prefs;
        this.density = context.getResources().getDisplayMetrics().density;
        this.iconSizePx = dp(34);
        this.palette = palette;
        this.textSp = prefs.getDrawerTextSp();
        this.horizontalGravity = prefs.getHorizontalGravity();
        this.fontId = prefs.getFontId();
        this.iconMode = prefs.getIconMode();
        this.typeface = FontStyle.typefaceOf(this.fontId);
    }

    void updateStyle(ThemePalette palette, Prefs prefs) {
        this.palette = palette;
        this.textSp = prefs.getDrawerTextSp();
        this.horizontalGravity = prefs.getHorizontalGravity();
        this.fontId = prefs.getFontId();
        this.iconMode = prefs.getIconMode();
        this.typeface = FontStyle.typefaceOf(this.fontId);
        this.frozenPkgs = prefs.getFrozenApps();
        notifyDataSetChanged();
    }

    void setApps(List<AppEntry> apps, boolean showHeaders) {
        this.frozenPkgs = prefs.getFrozenApps();
        List<Row> next = new ArrayList<>(apps.size() + 26);
        Map<String, Integer> sections = new HashMap<>(32);
        String lastSection = null;
        for (AppEntry app : apps) {
            String display = prefs.getDisplayLabel(app);
            String section = sectionOf(display);
            if (showHeaders && !section.equals(lastSection)) {
                sections.put(section, next.size());
                next.add(new Row(section));
                lastSection = section;
            } else if (!sections.containsKey(section)) {
                sections.put(section, next.size());
            }
            next.add(new Row(app));
        }
        this.rows = next;
        this.sectionPositions = sections;
        notifyDataSetChanged();
    }

    int getPositionForSection(String section) {
        Integer pos = sectionPositions.get(section);
        return pos == null ? -1 : pos;
    }

    AppEntry getAppAt(int position) {
        if (position < 0 || position >= rows.size()) {
            return null;
        }
        return rows.get(position).app;
    }

    @Override
    public int getCount() {
        return rows.size();
    }

    @Override
    public Object getItem(int position) {
        return rows.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public int getViewTypeCount() {
        return 2;
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).type;
    }

    @Override
    public boolean isEnabled(int position) {
        return rows.get(position).type == TYPE_APP;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        Row row = rows.get(position);
        Holder holder;
        if (convertView == null) {
            if (row.type == TYPE_HEADER) {
                TextView tv = new TextView(context);
                tv.setLayoutParams(new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                ));
                tv.setPadding(dp(24), dp(16), dp(42), dp(4));
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                tv.setLetterSpacing(0.16f);
                tv.setAllCaps(true);
                holder = new Holder(null, null, tv, null);
                tv.setTag(holder);
                convertView = tv;
            } else {
                LinearLayout container = new LinearLayout(context);
                container.setOrientation(LinearLayout.HORIZONTAL);
                container.setGravity(Gravity.CENTER_VERTICAL);
                container.setMinimumHeight(dp(50));
                container.setPadding(dp(22), dp(8), dp(42), dp(8));

                ImageView icon = new ImageView(context);
                LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(iconSizePx, iconSizePx);
                iconLp.rightMargin = dp(14);
                container.addView(icon, iconLp);

                TextView tv = new TextView(context);
                tv.setMaxLines(1);
                tv.setEllipsize(TextUtils.TruncateAt.END);
                container.addView(tv, new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                ));

                TextView badge = new TextView(context);
                badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                badge.setPadding(dp(8), 0, 0, 0);
                container.addView(badge, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                ));

                holder = new Holder(container, icon, tv, badge);
                container.setTag(holder);
                convertView = container;
            }
        } else {
            holder = (Holder) convertView.getTag();
        }

        if (row.type == TYPE_HEADER) {
            holder.text.setText(row.header);
            holder.text.setTypeface(typeface);
            holder.text.setTextColor(palette.textSecondary);
            holder.text.setGravity(Gravity.CENTER_VERTICAL | horizontalGravity);
        } else {
            String display = prefs.getDisplayLabel(row.app);
            holder.text.setText(display);
            holder.text.setTypeface(typeface);
            holder.text.setTextColor(palette.textPrimary);
            holder.text.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
            holder.text.setGravity(Gravity.CENTER_VERTICAL | (iconMode == IconCache.MODE_OFF ? horizontalGravity : Gravity.START));

            if (iconMode == IconCache.MODE_OFF) {
                holder.icon.setVisibility(View.GONE);
                holder.icon.setImageDrawable(null);
            } else {
                holder.icon.setVisibility(View.VISIBLE);
                IconCache.get().bind(context, holder.icon, row.app, iconSizePx, iconMode);
            }

            if (frozenPkgs.contains(row.app.packageName)) {
                holder.badge.setText("❄");
                holder.badge.setTextColor(palette.textSecondary);
                holder.badge.setVisibility(View.VISIBLE);
            } else {
                holder.badge.setVisibility(View.GONE);
            }

            if (holder.paletteId != palette.id) {
                holder.container.setBackground(palette.rowRipple());
                holder.paletteId = palette.id;
            }
        }
        return convertView;
    }

    private static String sectionOf(String label) {
        String norm = AppEntry.normalize(label);
        if (norm.isEmpty()) {
            return "#";
        }
        char first = norm.charAt(0);
        if (first >= 'a' && first <= 'z') {
            return String.valueOf(Character.toUpperCase(first));
        }
        return "#";
    }

    private int dp(int value) {
        return Math.round(value * density);
    }
}
