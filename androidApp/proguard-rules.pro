# Proguard rules for TaySecurity Release

# Keep all TaySecurity package classes, models, services, activities, and viewmodels
-keep class com.tay.taysecurity.** { *; }
-keepclassmembers class com.tay.taysecurity.** { *; }

# Keep Kotlinx Serialization (used by Navigation Compose / DestinationsMain routes)
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.Serializable *;
}
-keepclassmembers class * {
    *** Companion;
}
-keepclassmembers class * {
    *** serializer(...);
}
-keep class kotlinx.serialization.** { *; }

# Keep Android System Components
-keep class * extends android.telecom.InCallService { *; }
-keep class * extends android.app.Service { *; }
-keep class * extends android.content.BroadcastReceiver { *; }
-keep class * extends android.app.Activity { *; }

# SQLite & SQLDelight
-dontwarn org.sqlite.**
-dontwarn java.sql.**

# Keep Gson models
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn com.google.gson.**
-keep class com.google.gson.** { *; }

# Keep Hilt / Dagger
-dontwarn dagger.hilt.**
-keep class dagger.hilt.** { *; }
-keepclassmembers class * {
    @dagger.hilt.** *;
}

# Keep Coroutines
-dontwarn kotlinx.coroutines.**
-keepclassmembers class kotlinx.coroutines.** { *; }

# Strip Log.d and Log.v in Release
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
}
