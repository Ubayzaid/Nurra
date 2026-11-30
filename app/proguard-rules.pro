# R8 / ProGuard rules for Nurra

# Preserve ALL package classes, models, DTOs, and member fields for Nurra
-keep class com.nurra.islamic.** { *; }
-keepclassmembers class com.nurra.islamic.** { *; }

# Preserve Gson models, annotations, and reflection
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class com.google.gson.** { *; }
-dontwarn com.google.gson.**

# Preserve Retrofit interfaces, annotations, and response types
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}
-dontwarn retrofit2.**

# Preserve OkHttp
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**

# Preserve Kotlin internal sequences and coroutines
-keep class kotlin.sequences.** { *; }
-keepclassmembers class kotlin.sequences.** { *; }
-dontwarn kotlin.sequences.**

-keep class kotlin.coroutines.** { *; }
-keepclassmembers class kotlin.coroutines.** { *; }
-dontwarn kotlin.coroutines.**

# Room Database
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.**

# DataStore Preferences
-keep class androidx.datastore.** { *; }

# Jetpack Compose & Navigation
-dontwarn androidx.compose.**
