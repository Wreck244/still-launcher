package com.still.launcher;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * High-speed ViewHolder ListView adapter with zero per-row allocations and optional A-Z headers.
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
        final TextView text;
        int paletteId = -1;

        Holder(TextView text) {
            this.text = text;
        }
    }

    private final Context context;
    private final float density;
    private ThemePalette palette;
    private float textSp;
    private int horizontalGravity;
    private List<Row> rows = Collections.emptyList();
    private Map<String, Integer> sectionPositions = Collections.emptyMap();

    AppListAdapter(Context context, ThemePalette palette, float textSp, int horizontalGravity) {
        this.context = context;
        this.density = context.getResources().getDisplayMetrics().density;
        this.palette = palette;
        this.textSp = textSp;
        this.horizontalGravity = horizontalGravity;
    }

    void updateStyle(ThemePalette palette, float textSp, int horizontalGravity) {
        this.palette = palette;
        this.textSp = textSp;
        this.horizontalGravity = horizontalGravity;
        notifyDataSetChanged();
    }

    void setApps(List<AppEntry> apps, boolean showHeaders) {
        List<Row> next = new ArrayList<>(apps.size() + 26);
        Map<String, Integer> sections = new HashMap<>(32);
        String lastSection = null;
        for (AppEntry app : apps) {
            if (showHeaders && !app.sectionChar.equals(lastSection)) {
                sections.put(app.sectionChar, next.size());
                next.add(new Row(app.sectionChar));
                lastSection = app.sectionChar;
            } else if (!sections.containsKey(app.sectionChar)) {
                sections.put(app.sectionChar, next.size());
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
            TextView tv = new TextView(context);
            tv.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            tv.setMaxLines(1);
            tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
            if (row.type == TYPE_HEADER) {
                tv.setPadding(dp(24), dp(18), dp(42), dp(4));
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                tv.setLetterSpacing(0.14f);
                tv.setAllCaps(true);
            } else {
                tv.setMinHeight(dp(48));
                tv.setPadding(dp(24), dp(10), dp(42), dp(10));
                tv.setGravity(Gravity.CENTER_VERTICAL | horizontalGravity);
            }
            holder = new Holder(tv);
            tv.setTag(holder);
            convertView = tv;
        } else {
            holder = (Holder) convertView.getTag();
        }

        TextView tv = holder.text;
        if (row.type == TYPE_HEADER) {
            tv.setText(row.header);
            tv.setTextColor(palette.textSecondary);
            tv.setGravity(Gravity.CENTER_VERTICAL | horizontalGravity);
        } else {
            tv.setText(row.app.label);
            tv.setTextColor(palette.textPrimary);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
            tv.setGravity(Gravity.CENTER_VERTICAL | horizontalGravity);
            if (holder.paletteId != palette.id) {
                tv.setBackground(palette.rowRipple());
                holder.paletteId = palette.id;
            }
        }
        return convertView;
    }

    private int dp(int value) {
        return Math.round(value * density);
    }
}
