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
        // Play Store menolak versionCode yang sama dua kali: workflow rilis mengirim -PversionCode=<nomor run>.
        versionCode = (project.findProperty("versionCode") as String?)?.toIntOrNull() ?: 1
        versionName = (project.findProperty("versionName") as String?)?.takeIf { it.isNotBlank() } ?: "1.0.0"

        // Server akun bawaan (kunci anon Supabase memang publik). Bisa juga diisi dari dalam aplikasi: Pengaturan.
        buildConfigField("String", "SUPABASE_URL", "\"${(project.findProperty("supabase.url") as String?).orEmpty()}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${(project.findProperty("supabase.key") as String?).orEmpty()}\"")

        // Iklan reward (AdMob). Bawaan = ID TES milik Google (aman dipakai, tidak menghasilkan uang).
        // Sebelum rilis ke Play Store, isi ID asli lewat gradle.properties (admob.appId, admob.rewardedId)
        // atau variabel lingkungan ADMOB_APP_ID / ADMOB_REWARDED_ID.
        val admobAppId = (project.findProperty("admob.appId") as String?)
            ?: System.getenv("ADMOB_APP_ID")?.takeIf { it.isNotBlank() }
            ?: "ca-app-pub-3940256099942544~3347511713"
        val admobRewardedId = (project.findProperty("admob.rewardedId") as String?)
            ?: System.getenv("ADMOB_REWARDED_ID")?.takeIf { it.isNotBlank() }
            ?: "ca-app-pub-3940256099942544/5224354917"
        manifestPlaceholders["admobAppId"] = admobAppId
        buildConfigField("String", "ADMOB_REWARDED_ID", "\"$admobRewardedId\"")
    }

    // Kunci TETAP (app/debug.keystore, RSA 2048 + SHA256withRSA seperti kunci debug bawaan Android) agar
    // APK hasil build di mana pun (laptop atau GitHub Actions) bisa dipasang menimpa versi sebelumnya
    // tanpa uninstall. Tanda tangan v1 + v2 + v3 diaktifkan sekaligus supaya semua installer HP bisa membacanya.
    //
    // Untuk Google Play: isi variabel lingkungan KAIRO_STORE_FILE / KAIRO_STORE_PASSWORD / KAIRO_KEY_ALIAS /
    // KAIRO_KEY_PASSWORD (GitHub Secrets) dan build dengan `bundleRelease`. Tanpa itu, kunci tetap di atas dipakai.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
        create("kairoRelease") {
            val envStore = System.getenv("KAIRO_STORE_FILE")
            if (!envStore.isNullOrBlank() && file(envStore).exists()) {
                storeFile = file(envStore)
                storePassword = System.getenv("KAIRO_STORE_PASSWORD").orEmpty()
                keyAlias = System.getenv("KAIRO_KEY_ALIAS").orEmpty()
                keyPassword = System.getenv("KAIRO_KEY_PASSWORD").orEmpty()
            } else {
                storeFile = file("debug.keystore")
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        release {
            // R8 memperkecil APK (dari ~22 MB jadi jauh lebih kecil) dan jumlah file dex-nya.
            // Aturan keep ada di proguard-rules.pro; CI menguji APK rilis di emulator sebelum dipakai.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName("kairoRelease")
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

    // ---------- Iklan reward (nonton iklan -> dapat key) ----------
    implementation("com.google.android.gms:play-services-ads:23.6.0")

    // ---------- Pembelian Premium lewat Google Play ----------
    implementation("com.android.billingclient:billing:7.1.1")
}
