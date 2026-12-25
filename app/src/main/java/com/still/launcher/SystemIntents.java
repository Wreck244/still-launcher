package com.still.launcher;

import android.app.Activity;
import android.app.role.RoleManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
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
    private static boolean torchOn;

    private SystemIntents() {
    }

    static boolean launchApp(Context context, AppEntry app, Prefs prefs) {
        if (app == null) {
            return false;
        }
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        intent.setComponent(new ComponentName(app.packageName, app.activityName));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        boolean ok = safeStart(context, intent, "Unable to open " + app.label);
        if (ok && prefs != null) {
            prefs.recordRecentLaunch(app.componentKey);
        }
        return ok;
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

    static void openWallpaperPicker(Context context) {
        Intent chooser = Intent.createChooser(new Intent(Intent.ACTION_SET_WALLPAPER), "Set wallpaper");
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        safeStart(context, chooser, "No wallpaper picker found");
    }

    static void openUsageAccessSettings(Context context) {
        Intent intent = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (!tryStart(context, intent)) {
            openSettingsAction(context, Settings.ACTION_SETTINGS, "Open Settings → Apps → Special access → Usage access");
        }
    }

    static void openAccessibilitySettings(Context context) {
        openSettingsAction(
                context,
                Settings.ACTION_ACCESSIBILITY_SETTINGS,
                "Open Settings → Accessibility → Still Double-Tap Lock"
        );
    }

    static void openBatterySaverSettings(Context context) {
        Intent intent = new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (!tryStart(context, intent)) {
            openSettingsAction(context, Intent.ACTION_POWER_USAGE_SUMMARY, "Open Settings → Battery");
        }
    }

    static void openWifiSettings(Context context) {
        openSettingsAction(context, Settings.ACTION_WIFI_SETTINGS, "Open Settings → Wi-Fi");
    }

    static void openBluetoothSettings(Context context) {
        openSettingsAction(context, Settings.ACTION_BLUETOOTH_SETTINGS, "Open Settings → Bluetooth");
    }

    static void openDisplaySettings(Context context) {
        openSettingsAction(context, Settings.ACTION_DISPLAY_SETTINGS, "Open Settings → Display");
    }

    static boolean toggleFlashlight(Context context) {
        try {
            CameraManager cm = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) {
                return false;
            }
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics chars = cm.getCameraCharacteristics(id);
                Boolean hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer facing = chars.get(CameraCharacteristics.LENS_FACING);
                if (Boolean.TRUE.equals(hasFlash)
                        && (facing == null || facing == CameraCharacteristics.LENS_FACING_BACK)) {
                    torchOn = !torchOn;
                    cm.setTorchMode(id, torchOn);
                    return torchOn;
                }
            }
        } catch (Throwable ignored) {
            Toast.makeText(context, "Flashlight unavailable", Toast.LENGTH_SHORT).show();
        }
        return false;
    }

    static boolean isTorchOn() {
        return torchOn;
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
            }
        }
        openSettingsAction(
                activity,
                Settings.ACTION_HOME_SETTINGS,
                "Open Settings → Apps → Default apps → Home app"
        );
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

    private static void openSettingsAction(Context context, String action, String fallbackMsg) {
        Intent intent = new Intent(action);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (!tryStart(context, intent)) {
            Intent settings = new Intent(Settings.ACTION_SETTINGS);
            settings.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            safeStart(context, settings, fallbackMsg);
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
