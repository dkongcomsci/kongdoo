# DooraideeTV ProGuard / R8 Rules

# Keep Kotlin metadata & coroutines safe
-dontwarn kotlinx.coroutines.**
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# Keep Coil image loader components
-dontwarn coil.**
-dontwarn okio.**
-dontwarn okhttp3.**

# Keep AndroidManifest-referenced activities & Serializable models
-keep public class com.dooraidee.tv.ui.MainActivity
-keep public class com.dooraidee.tv.ui.DetailActivity
-keep class com.dooraidee.tv.model.** { *; }
