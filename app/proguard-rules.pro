# Safe R8 rules for Still Launcher v2.0.0
-dontusemixedcaseclassnames
-keepattributes *Annotation*,SourceFile,LineNumberTable

-keep public class com.still.launcher.HomeActivity {
    public <init>();
}
-keep public class com.still.launcher.DrawerActivity {
    public <init>();
}
-keep public class com.still.launcher.LockService {
    public <init>();
}
-keepclassmembers class * extends android.app.Activity {
    public <init>();
}
-keepclassmembers class * extends android.accessibilityservice.AccessibilityService {
    public <init>();
}
