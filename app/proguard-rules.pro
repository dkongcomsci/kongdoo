# KongdooTV ProGuard / R8 Rules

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
-keep public class com.kongdoo.tv.ui.MainActivity
-keep public class com.kongdoo.tv.ui.DetailActivity
-keep class com.kongdoo.tv.model.** { *; }
