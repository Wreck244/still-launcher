# Still Launcher ProGuard/R8 rules
# Pure Android SDK app with no reflection-based serialization.
-optimizationpasses 5
-dontusemixedcaseclassnames
-repackageclasses ''
-allowaccessmodification

# Keep Activity entry points referenced by AndroidManifest.xml
-keep public class com.still.launcher.HomeActivity
-keep public class com.still.launcher.DrawerActivity
