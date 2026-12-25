package com.still.launcher;

import android.accessibilityservice.AccessibilityService;
import android.os.Build;
import android.view.accessibility.AccessibilityEvent;

import java.lang.ref.WeakReference;

/**
 * Minimal AccessibilityService used exclusively to execute GLOBAL_ACTION_LOCK_SCREEN
 * on double-tap. Subscribes to zero events and cannot read window content.
 */
public final class LockService extends AccessibilityService {
    private static volatile WeakReference<LockService> active = new WeakReference<>(null);

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        active = new WeakReference<>(this);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Intentionally empty: zero screen content is inspected.
    }

    @Override
    public void onInterrupt() {
        // No-op.
    }

    @Override
    public void onDestroy() {
        LockService current = active.get();
        if (current == this) {
            active.clear();
        }
        super.onDestroy();
    }

    static boolean isEnabled() {
        return active.get() != null;
    }

    static boolean lockNow() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return false;
        }
        LockService service = active.get();
        if (service == null) {
            return false;
        }
        try {
            return service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
        } catch (Throwable ignored) {
            return false;
        }
    }
}
