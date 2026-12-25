package com.still.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Memory-bounded lazy icon loader supporting optional calm monochrome grayscale rendering.
 * Never loads icons unless the user turns icon display ON.
 */
final class IconCache {
    static final int MODE_OFF = 0;
    static final int MODE_COLOR = 1;
    static final int MODE_MONO = 2;

    private static final IconCache INSTANCE = new IconCache();
    private static final int MAX_CACHE_KB = 4 * 1024; // Hard cap: 4 MB max RAM.

    private final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(MAX_CACHE_KB) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return Math.max(1, value.getByteCount() / 1024);
        }
    };
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "still-icon-loader");
        t.setPriority(Thread.NORM_PRIORITY - 2);
        return t;
    });
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ColorMatrixColorFilter monoFilter;

    private IconCache() {
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(0f);
        monoFilter = new ColorMatrixColorFilter(cm);
    }

    static IconCache get() {
        return INSTANCE;
    }

    void clear() {
        cache.evictAll();
    }

    void bind(Context context, ImageView view, AppEntry app, int sizePx, int iconMode) {
        if (iconMode == MODE_OFF || app == null) {
            view.setImageDrawable(null);
            view.setTag(null);
            return;
        }
        final String key = app.componentKey + "@" + sizePx;
        view.setTag(key);
        view.setColorFilter(iconMode == MODE_MONO ? monoFilter : null);

        Bitmap cached = cache.get(key);
        if (cached != null && !cached.isRecycled()) {
            view.setImageBitmap(cached);
            return;
        }

        view.setImageDrawable(null);
        final Context appContext = context.getApplicationContext();
        executor.execute(() -> {
            Bitmap bmp = loadIconBitmap(appContext, app, sizePx);
            if (bmp != null) {
                cache.put(key, bmp);
            }
            mainHandler.post(() -> {
                if (key.equals(view.getTag()) && bmp != null && !bmp.isRecycled()) {
                    view.setImageBitmap(bmp);
                }
            });
        });
    }

    private static Bitmap loadIconBitmap(Context context, AppEntry app, int sizePx) {
        try {
            PackageManager pm = context.getPackageManager();
            Drawable drawable = pm.getActivityIcon(new ComponentName(app.packageName, app.activityName));
            Bitmap bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            drawable.setBounds(0, 0, sizePx, sizePx);
            drawable.draw(canvas);
            return bmp;
        } catch (Throwable ignored) {
            try {
                Drawable fallback = context.getPackageManager().getApplicationIcon(app.packageName);
                Bitmap bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(bmp);
                fallback.setBounds(0, 0, sizePx, sizePx);
                fallback.draw(canvas);
                return bmp;
            } catch (Throwable ignored2) {
                return null;
            }
        }
    }
}
