# R8 / ProGuard rules for Nurra

# Preserve Kotlin internal sequences to prevent IllegalAccessError (kotlin.sequences.d)
-keep class kotlin.sequences.** { *; }
-keepclassmembers class kotlin.sequences.** { *; }
-dontwarn kotlin.sequences.**

# Preserve Kotlin coroutines continuation and scopes
-keep class kotlin.coroutines.** { *; }
-keepclassmembers class kotlin.coroutines.** { *; }
-dontwarn kotlin.coroutines.**

# Retrofit & Gson models
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Room Database
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.**

# DataStore Preferences
-keep class androidx.datastore.** { *; }

# Jetpack Compose & Navigation
-dontwarn androidx.compose.**
