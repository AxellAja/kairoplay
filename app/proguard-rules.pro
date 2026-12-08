# Aturan R8/ProGuard. Aktif hanya jika isMinifyEnabled = true pada build release.

# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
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

# Retrofit (antarmuka API dibaca lewat refleksi)
-keepattributes Signature, Exceptions
-keep interface com.kairoplay.app.data.remote.JikanApi { *; }
-dontwarn retrofit2.KotlinExtensions
-dontwarn retrofit2.KotlinExtensions$*

# OkHttp / Okio
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
