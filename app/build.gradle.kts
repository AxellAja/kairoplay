plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.kairoplay.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.kairoplay.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        // Server akun bawaan (kunci anon Supabase memang publik). Bisa juga diisi dari dalam aplikasi: Pengaturan.
        buildConfigField("String", "SUPABASE_URL", "\"${(project.findProperty("supabase.url") as String?).orEmpty()}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${(project.findProperty("supabase.key") as String?).orEmpty()}\"")
    }

    // Kunci debug TETAP (app/debug.keystore) agar APK hasil build di mana pun (laptop atau GitHub Actions)
    // memakai tanda tangan yang sama dan bisa dipasang menimpa versi sebelumnya tanpa uninstall.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            // Minify dimatikan agar APK rilis aman tanpa uji tambahan.
            // Untuk memperkecil APK, ubah ke true (aturan R8 sudah ada di proguard-rules.pro).
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Ditandatangani dengan debug key supaya APK rilis langsung bisa dipasang untuk uji coba.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Lint tidak boleh menggagalkan build (mis. peringatan opt-in Media3 UnstableApi).
    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    // ---------- Jetpack Compose (versi diatur oleh BOM) ----------
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // ---------- AndroidX inti, Lifecycle, Navigation ----------
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-savedstate:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.4")

    // ---------- Media3 ExoPlayer (HLS .m3u8 + progressive .mp4) ----------
    val media3 = "1.5.0"
    implementation("androidx.media3:media3-common:$media3")
    implementation("androidx.media3:media3-exoplayer:$media3")
    implementation("androidx.media3:media3-exoplayer-hls:$media3")
    implementation("androidx.media3:media3-ui:$media3")

    // ---------- Jaringan: Retrofit + OkHttp + kotlinx.serialization ----------
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-kotlinx-serialization:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // ---------- Gambar poster ----------
    implementation("io.coil-kt:coil-compose:2.7.0")

    // ---------- Penyimpanan lokal: Room (Watchlist + Riwayat) & DataStore (pengaturan) ----------
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // ---------- Notifikasi episode baru (pengecekan berkala di latar belakang) ----------
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // ---------- Efek kaca: blur latar belakang (backdrop blur) ----------
    implementation("dev.chrisbanes.haze:haze:1.1.1")
}
