package com.still.launcher;

import android.app.Activity;
import android.app.role.RoleManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.AlarmClock;
import android.provider.MediaStore;
import android.provider.Settings;
import android.widget.Toast;

import java.lang.reflect.Method;

/**
 * Safe wrappers for Android system intents without requiring dangerous permissions.
 */
final class SystemIntents {
    static final int REQ_HOME_ROLE = 1001;

    private SystemIntents() {
    }

    static boolean launchApp(Context context, AppEntry app) {
        if (app == null) {
            return false;
        }
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        intent.setComponent(new ComponentName(app.packageName, app.activityName));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        return safeStart(context, intent, "Unable to open " + app.label);
    }

    static void openDialer(Context context) {
        Intent intent = new Intent(Intent.ACTION_DIAL);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        safeStart(context, intent, "No phone app found");
    }

    static void openCamera(Context context) {
        Intent intent = new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (!tryStart(context, intent)) {
            Intent fallback = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            safeStart(context, fallback, "No camera app found");
        }
    }

    static void openClock(Context context) {
        Intent intent = new Intent(AlarmClock.ACTION_SHOW_ALARMS);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        safeStart(context, intent, "No clock app found");
    }

    static void openCalendar(Context context) {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_APP_CALENDAR);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (!tryStart(context, intent)) {
            Intent fallback = new Intent(Intent.ACTION_VIEW);
            fallback.setData(Uri.parse("content://com.android.calendar/time/" + System.currentTimeMillis()));
            fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            safeStart(context, fallback, "No calendar app found");
        }
    }

    static void openAppInfo(Context context, String packageName) {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", packageName, null));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        safeStart(context, intent, "Unable to open app info");
    }

    static void openDefaultLauncherPicker(Activity activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                RoleManager roleManager = activity.getSystemService(RoleManager.class);
                if (roleManager != null
                        && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)
                        && !roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                    Intent roleIntent = roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME);
                    activity.startActivityForResult(roleIntent, REQ_HOME_ROLE);
                    return;
                }
            } catch (Exception ignored) {
                // Fall through to system Home Settings screen.
            }
        }
        Intent settings = new Intent(Settings.ACTION_HOME_SETTINGS);
        settings.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (!tryStart(activity, settings)) {
            Intent fallback = new Intent(Settings.ACTION_SETTINGS);
            fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            safeStart(activity, fallback, "Open Settings → Apps → Default apps → Home app");
        }
    }

    @android.annotation.SuppressLint("WrongConstant")
    static boolean expandNotificationShade(Context context) {
        try {
            Object statusBarService = context.getSystemService("statusbar");
            if (statusBarService == null) {
                return false;
            }
            Class<?> statusBarManager = Class.forName("android.app.StatusBarManager");
            Method expand = statusBarManager.getMethod("expandNotificationsPanel");
            expand.invoke(statusBarService);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean tryStart(Context context, Intent intent) {
        try {
            context.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }

    private static boolean safeStart(Context context, Intent intent, String errorMessage) {
        if (tryStart(context, intent)) {
            return true;
        }
        Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show();
        return false;
    }
}
