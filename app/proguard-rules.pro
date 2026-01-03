# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in $ANDROID_HOME/tools/proguard/proguard-android.txt

# --- ROOM ---
-keep class androidx.room.** { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    public <methods>;
}
-keep @androidx.room.Entity class *
-keep class * extends androidx.room.RoomDatabase

# --- RETROFIT ---
-keepattributes Signature
-keepattributes *Annotation*
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# --- GSON ---
-keep class com.google.gson.** { *; }
-keep class * implements com.google.gson.TypeAdapter
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# --- APP MODELS (Crucial Fix: Updated Package Name) ---
# Ensure these match your actual package structure
-keep class com.example.assignment.locationtracker.domain.** { *; }
-keep class com.example.assignment.locationtracker.data.** { *; }
-keep class com.example.assignment.locationtracker.network.** { *; }

# --- COROUTINES ---
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}

# --- LOCATION SERVICES ---
-keep class com.google.android.gms.location.** { *; }
-keep interface com.google.android.gms.location.** { *; }

# --- WORK MANAGER ---
-keep class androidx.work.** { *; }
-keep class * extends androidx.work.Worker
-keep class * extends androidx.work.CoroutineWorker

# --- SERVICES ---
-keep class com.example.assignment.locationtracker.service.** { *; }

# --- LOGGING (Remove logs in release) ---
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# --- GENERAL ---
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile