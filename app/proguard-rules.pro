# Safe R8 rules for Still Launcher (zero reflection issues on OEM Android builds)
-dontusemixedcaseclassnames
-keepattributes *Annotation*,SourceFile,LineNumberTable

# Keep Activity entry points and their default constructors
-keep public class com.still.launcher.HomeActivity {
    public <init>();
}
-keep public class com.still.launcher.DrawerActivity {
    public <init>();
}
-keepclassmembers class * extends android.app.Activity {
    public <init>();
}
