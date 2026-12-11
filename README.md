# KairoPlay — Aplikasi Anime Liquid Glass (Android)

Kotlin + Jetpack Compose (Material 3) + Media3 ExoPlayer + Retrofit/OkHttp + Room + DataStore.
**Tanpa iklan pop-up**: tidak ada WebView, tidak ada SDK iklan; video diputar langsung oleh ExoPlayer.

## Fitur
- 4 tab: **Beranda** (profil + level, Terakhir Ditonton, New Update Anime, Genres, Hot Anime, Completed Anime, bagian per genre), **Terpopuler**, **Watchlist**, **Riwayat**.
- Sumber data: **AniList** (GraphQL) lebih dulu; jika gagal otomatis memakai **Jikan** (MyAnimeList) sebagai cadangan. Id anime selalu id MyAnimeList.
- Pencarian langsung (debounce 450 ms) + filter cepat (Semua / TV / Movie / OVA / ONA).
- Grid poster kaca: poster, judul, skor, jumlah episode/status, penanda watchlist & riwayat.
- Halaman detail: poster, skor, status, genre, sinopsis, daftar episode, tombol **Lanjutkan Episode X**.
- Riwayat & watchlist tersimpan lokal (Room) — bertahan setelah aplikasi ditutup; posisi putar per episode tersimpan.
- Pemutar Media3: HLS (.m3u8) & .mp4, play/pause, seek, ±10 detik (ketuk dua kali kiri/kanan), volume,
  kecepatan 0.5x–2x, fullscreen landscape, URL manual.
- `StreamProvider` terpisah: `resolveEpisodeStream(animeTitle, episodeNumber)` + stream cadangan + penanganan error/loading.

## Fitur tambahan (terinspirasi aplikasi referensi)
- Beranda: baris **Terakhir Ditonton** (tombol putar langsung melanjutkan episode terakhir) dan tombol **Lihat Lainnya** di tiap bagian.
- **Profil** lokal: level + XP dari jam menonton, statistik, daftar subscribe, riwayat terbaru.
- **Jadwal rilis** mingguan (AniList `airingSchedules`, dalam waktu setempat).
- **Subscribe + notifikasi episode baru** (WorkManager tiap 3 jam; Android 13+ meminta izin notifikasi).
- Detail: chip **rentang episode** untuk judul panjang.
- Pemutar: **pilihan kualitas** (stream HLS multi-kualitas), **Lewati 85 dtk**, **putar otomatis** episode berikutnya,
  **Picture-in-Picture** (tombol PiP atau tekan Home saat video berjalan).
- **Animasi gerak** (efek tekan + transisi layar) dengan saklar di Pengaturan > Tampilan.
- **Dompet**: diamond dan **key**. 1 key membuka 1 episode (key tidak diperlukan untuk Premium). Key didapat dari
  **Kotak Harian** (ketuk 5x: 100-1.000 diamond atau 1-4 key, bonus +1 key tiap 7 hari beruntun), dari menonton
  **iklan reward**, atau ditukar dengan diamond (harga 100, diskon jadi 75).
- **Tonton di platform resmi**: tombol tautan streaming berlisensi (data AniList) di halaman detail.

## Akun, komentar, Timeline, chat, clan, premium, donasi (Supabase)

Fitur sosial memakai proyek Supabase **milik Anda sendiri** (gratis). Tanpa server ini aplikasi tetap berjalan penuh;
hanya bagian sosial yang menampilkan petunjuk "Server akun belum diatur".

1. Buat proyek di supabase.com. Di **Authentication → Providers → Email**, matikan *Confirm email* (atau biarkan: aplikasi
   akan meminta pengguna mengecek email).
2. Buka **SQL Editor**, tempel seluruh isi `backend/supabase_schema.sql`, lalu **Run** (aman dijalankan ulang).
3. Di **Project Settings → API** salin *Project URL* dan kunci **anon/public**. Isi di aplikasi: **Pengaturan → Server akun**,
   atau saat build lewat `gradle.properties` (`supabase.url`, `supabase.key`). Jangan pernah memakai kunci `service_role` di aplikasi.
4. Daftar di aplikasi, lalu di **Table Editor → profiles** centang `is_admin` pada akun Anda (admin bisa menghapus komentar/pesan
   siapa pun dan membaca laporan). Atur tautan donasi, kontak pembayaran Premium, dan harga di tabel `app_config`.

**Premium** (paket 1/3/6/12 bulan, sekali bayar, bukan langganan): tanpa key, bebas iklan reward, komentar tanpa batas
harian (gratis 10/hari), kualitas sampai 1080p (gratis 720p), mini videoplayer (PiP), bonus XP 50%, bingkai avatar emas,
lencana. Dari Google Play dibeli lewat Play Billing (produk `premium_1m`, `premium_3m`, `premium_6m`, `premium_12m`).
Pada APK hasil unduhan langsung (bukan dari Play), admin dapat mengaktifkan `is_premium` manual di tabel `profiles`.

Keamanan akun: **Profil > Hapus Akun** (fungsi `delete_my_account` di skema SQL), laporkan dan **blokir** pengguna dari menu
komentar/chat/Timeline. Untuk rilis Play Store lihat `docs/PLAY_STORE.md` dan `docs/privacy-policy.md`.

## Build otomatis di GitHub (tanpa laptop)
Workflow `.github/workflows/build-apk.yml` membangun APK setiap push ke `main` lalu menerbitkannya di
**Releases > latest > KairoPlay.apk**. APK ditandatangani `app/debug.keystore` (kunci debug tetap), sehingga
versi baru bisa dipasang menimpa versi lama. Untuk rilis publik, ganti dengan keystore pribadi Anda.

## Cara build di Android Studio
1. Pasang **Android Studio Ladybug (2024.2.1)** atau lebih baru (JDK 17 sudah termasuk).
2. `File > Open` → pilih folder `KairoPlay`. Tunggu *Gradle Sync* selesai (butuh internet untuk mengunduh dependensi).
   Jika Android Studio menawarkan *Update Gradle/AGP*, pilih **Don't remind / Skip** agar versi tetap sesuai.
3. Jalankan di emulator/HP: pilih perangkat → tombol **Run ▶**.
4. Membuat APK:
   - Menu `Build > Build Bundle(s) / APK(s) > Build APK(s)`.
   - Hasil: `app/build/outputs/apk/debug/app-debug.apk` (klik *locate* pada notifikasi yang muncul).
   - Via terminal: `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`).
   - Build *release* memakai debug-signing agar langsung bisa dipasang: `./gradlew assembleRelease`
     → `app/build/outputs/apk/release/app-release.apk`. Untuk rilis publik, buat keystore sendiri.

## Sumber stream (penting)
Jikan hanya menyediakan **metadata** (judul, poster, skor, daftar episode), bukan video. Aplikasi ini tidak
menyertakan scraper situs bajakan. Video diputar lewat `StreamSource` yang bisa diganti:

| Sumber | Keterangan |
| --- | --- |
| `TemplateStreamSource` | Template URL milik Anda, mis. `https://server-anda.com/{title}/{episode}.m3u8`. Placeholder: `{title}`, `{slug}`, `{episode}`, `{episode2}` (2 digit). Diatur di halaman Detail → kartu *Sumber stream saya*. |
| URL manual | Tempel URL `.m3u8` / `.mp4` di halaman Detail (*Uji stream manual*) atau di panel bawah pemutar. |
| `DemoStreamSource` | Stream demo publik (Big Buck Bunny, dll.) sebagai cadangan agar pemutar selalu bisa diuji. |

Menambah sumber sendiri: implementasikan `StreamSource` (`data/stream/StreamProvider.kt`) dan daftarkan di
`di/AppContainer.kt` pada `StreamProvider(listOf(...))`. Pastikan Anda berhak memutar konten dari sumber tersebut.

## Struktur proyek
```
KairoPlay/
├── settings.gradle.kts · build.gradle.kts · gradle.properties · gradlew(.bat) · gradle/wrapper/
└── app/
    ├── build.gradle.kts · proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml            (izin INTERNET)
        ├── res/                           (tema gelap, ikon adaptif, warna, string)
        └── java/com/kairoplay/app/
            ├── KairoPlayApp.kt · MainActivity.kt
            ├── di/AppContainer.kt         (dependensi manual, tanpa Hilt)
            ├── data/
            │   ├── remote/                (AniListApi, AniListSource, JikanApi, DTO, NetworkModule)
            │   ├── local/                 (Room: watchlist, riwayat, progres; DataStore: pengaturan)
            │   ├── model/                 (model domain + mapper)
            │   ├── repository/            (AnimeRepository, LibraryRepository)
            │   └── stream/                (StreamProvider, StreamSources)
            ├── ui/
            │   ├── theme/                 (warna, tipografi, ikon, tema)
            │   ├── components/            (GlassSurface, kontrol kaca, Aurora, AnimeCard, dll.)
            │   ├── main/                  (MainScreen, bottom bar, grid, Watchlist, Riwayat)
            │   ├── detail/                (DetailScreen, DetailViewModel, bagian-bagian detail)
            │   ├── player/                (PlayerScreen, kontrol overlay, panel info, PlayerViewModel)
            │   └── navigation/KairoNavHost.kt
            └── util/Formatters.kt
```

## Catatan teknis
- Efek kaca nyata (blur latar) memakai library **Haze** (`dev.chrisbanes.haze:haze:1.1.1`) pada header, bottom bar,
  dan tombol melayang; elemen di dalam daftar memakai kaca tanpa blur (fill + kilau + border specular) agar tetap ringan.
- Semua ikon ada di `ui/theme/KairoIcons.kt` — jika ada nama ikon yang tidak ditemukan, cukup ganti di satu file itu.
- AniList dicoba lebih dulu (timeout ketat); bila jaringan gagal, AniList dilewati 60 detik dan Jikan dipakai.
- Jikan dibatasi ±3 permintaan/detik; repository otomatis mengulang saat 429/5xx. Hasil duplikat dibuang (`distinctBy malId`).
- `usesCleartextTraffic=true` agar URL stream `http://` milik Anda tetap bisa diputar. Hapus jika hanya memakai HTTPS.
