# ProGuard rules for IBRA-DOWNLOADER PRO

# Keep model classes for Room and serialization
-keep class com.ibra.downloader.model.** { *; }

# Keep data classes for Room
-keep class com.ibra.downloader.data.** { *; }

# Keep engine classes
-keep class com.ibra.downloader.engine.** { *; }

# Keep service classes
-keep class com.ibra.downloader.service.** { *; }

# Keep util classes
-keep class com.ibra.downloader.util.** { *; }

# Keep UI classes
-keep class com.ibra.downloader.ui.** { *; }

# Keep Application class
-keep class com.ibra.downloader.IBRAApplication { *; }

# Kotlinx Serialization
-keep class kotlinx.serialization.** { *; }
-keep @kotlinx.serialization.Serializable class * { *; }

# Room
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**

# WorkManager
-keep class androidx.work.** { *; }

# Coroutines
-keep class kotlinx.coroutines.** { *; }

# OkHttp
-keep class okhttp3.** { *; }
-keep class okio.** { *; }

# Coil
-keep class coil3.** { *; }

# Gson
-keep class com.google.gson.** { *; }

# Keep Parcelable implementations
-keep class * implements android.os.Parcelable { *; }

# Keep Enum classes
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Remove logging in release
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}

# Keep native methods
-keepclasseswithmembernames class * {
    native <methods>;
}