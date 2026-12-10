# Aturan R8/ProGuard untuk build release (isMinifyEnabled = true).

# Atribut yang dibaca lewat refleksi (Retrofit, kotlinx.serialization, Kotlin)
-keepattributes Signature, Exceptions, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault
-keepattributes *Annotation*
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

# ---------- kotlinx.serialization ----------
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.kairoplay.app.**$$serializer { *; }
-keepclassmembers class com.kairoplay.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.kairoplay.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
# Semua kelas @Serializable milik aplikasi dipertahankan utuh (nama properti = nama JSON).
-keep @kotlinx.serialization.Serializable class com.kairoplay.app.** { *; }

# ---------- Retrofit (antarmuka API dibaca lewat refleksi) ----------
-keep interface com.kairoplay.app.data.remote.** { *; }
-keep class com.kairoplay.app.data.remote.** { *; }
-dontwarn retrofit2.KotlinExtensions
-dontwarn retrofit2.KotlinExtensions$*
-if interface * { @retrofit2.http.* <methods>; }
-keep,allowobfuscation interface <1>

# ---------- OkHttp / Okio ----------
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# ---------- Room (entitas dipakai kode hasil KSP; aturan utama sudah ikut di pustaka) ----------
-keep class com.kairoplay.app.data.local.** { *; }

# ---------- WorkManager (Worker dibuat lewat refleksi) ----------
-keep class com.kairoplay.app.notify.** { *; }
