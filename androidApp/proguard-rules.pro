# Hidden-API stubs (IPackageManager, IPackageInstaller, ...) are resolved at
# runtime against the framework through Shizuku binders; keep them intact.
-keep public class android.content.pm.** { *; }

# DevicePolicyManager reflection used by Dhizuku restore path.
-keep public class android.app.admin.** { *; }

# Dhizuku instantiates CantaDhizukuService by class name inside its own process.
-keep class io.github.samolego.canta.core.dhizuku.CantaDhizukuService { *; }

# Dhizuku client API references hidden framework internals (e.g. ActivityThread).
-dontwarn android.app.ActivityThread
-dontwarn com.rosan.dhizuku.**

# Strip verbose/debug/info Android logs from third-party libraries in release builds.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Strip Kotlin null-check parameter name strings in release builds for smaller DEX.
-assumenosideeffects class kotlin.jvm.internal.Intrinsics {
    public static void checkNotNullParameter(java.lang.Object, java.lang.String);
    public static void checkNotNullExpressionValue(java.lang.Object, java.lang.String);
}
