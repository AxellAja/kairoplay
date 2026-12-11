# Panduan merilis KairoPlay ke Google Play

Yang sudah siap di kode: target Android 16 (API 36), hapus akun dari dalam aplikasi, laporkan + blokir pengguna,
Google Play Billing untuk Premium, iklan reward AdMob, R8 (APK kecil), file AAB lewat GitHub Actions,
teks kebijakan privasi (`docs/privacy-policy.md` dan di dalam aplikasi: Pengaturan > Tentang).

Yang HARUS Anda kerjakan sendiri (butuh akun/KTP/pembayaran atas nama Anda):

## 1. Akun dan layanan
1. **Google Play Console** – daftar akun developer (biaya sekali bayar US$25, butuh verifikasi identitas).
   Akun pribadi baru wajib melakukan *closed testing* dengan minimal 12 penguji selama 14 hari sebelum bisa
   merilis ke produksi (aturan Google; cek ulang di Play Console).
2. **AdMob** (admob.google.com) – buat aplikasi Android, lalu buat satu unit iklan **Rewarded**.
   Catat *App ID* (`ca-app-pub-xxxx~yyyy`) dan *Ad unit ID* (`ca-app-pub-xxxx/zzzz`).
3. **Supabase** – jalankan `backend/supabase_schema.sql` (sudah termasuk fungsi `delete_my_account`) di SQL Editor.
   Catat URL proyek dan kunci *anon public* (jangan pernah memakai kunci `service_role` di aplikasi).
4. **Kebijakan privasi** harus punya URL publik (Play mewajibkannya). Repo ini privat, jadi salin isi
   `docs/privacy-policy.md` ke halaman publik (mis. Google Docs "siapa pun dengan tautan", Notion publik, atau
   GitHub Pages dari repo terpisah), isi email kontak, lalu tempel URL-nya di Play Console.

## 2. Kunci unggah (sekali saja)
Jalankan workflow **Buat kunci unggah** (Actions > Run workflow), isi sandi yang Anda ingat. Salin nilai yang
tercetak di log ke GitHub Secrets (Settings > Secrets and variables > Actions > New repository secret):

| Secret | Isi |
|---|---|
| `PLAY_KEYSTORE_BASE64` | teks base64 dari log workflow |
| `PLAY_KEYSTORE_PASSWORD` | sandi yang Anda ketik |
| `PLAY_KEY_ALIAS` | `kairo-upload` |
| `PLAY_KEY_PASSWORD` | sama dengan sandi di atas |
| `ADMOB_APP_ID` | App ID AdMob |
| `ADMOB_REWARDED_ID` | Ad unit ID rewarded |
| `SUPABASE_URL`, `SUPABASE_ANON_KEY` | server akun (agar akun langsung jalan di aplikasi dari Play) |

Setelah selesai, **hapus run workflow pembuat kunci** (Actions > run > Delete) supaya base64 tidak tersisa di log.
Simpan juga cadangan file kunci (artifact `upload-keystore`) di tempat aman. Dengan *Play App Signing* (bawaan),
kunci unggah yang hilang masih bisa direset lewat dukungan Google.

## 3. Buat AAB
Actions > **Release AAB (Play Store)** > Run workflow. Hasilnya: artifact `KairoPlay-aab` (file `.aab`) dan
`r8-mapping-aab` (unggah ke Play Console > App bundle explorer > Deobfuscation agar crash terbaca).
Nomor versi (`versionCode`) otomatis naik setiap run.

## 4. Play Console
- **Produk dalam aplikasi** (Monetize > Products > In-app products), jenis *Managed (sekali beli)*, ID persis:
  `premium_1m`, `premium_3m`, `premium_6m`, `premium_12m` (harga contoh: Rp12.000 / 30.000 / 55.000 / 99.000).
- **Data safety**: data yang dikumpulkan – email, nama pengguna, konten buatan pengguna (komentar/chat),
  ID perangkat/iklan (AdMob), riwayat pembelian. Centang: data dienkripsi saat transit; pengguna bisa meminta
  penghapusan (Profil > Hapus Akun, plus URL/email untuk penghapusan di luar aplikasi).
- **Penghapusan akun**: isi URL/instruksi (mis. halaman kebijakan privasi bagian "Menghapus akun").
- **Content rating**: jawab kuesioner (ada konten buatan pengguna dan iklan).
- **Ads**: tandai "Ya, aplikasi memuat iklan".
- **Target audience**: 13+ (bukan untuk anak-anak). Pilih negara distribusi (mis. hanya Indonesia, supaya
  persetujuan GDPR/UMP untuk Eropa tidak diperlukan).
- **Deskripsi toko**: jelaskan aplikasi sebagai pelacak/penemu anime dengan komunitas. Jangan mengklaim
  menyediakan streaming anime berhak cipta; aplikasi hanya memutar sumber video yang diatur pengguna dan menautkan
  ke platform resmi.
- **Uji**: unggah AAB ke *Internal testing*, tambahkan email penguji (akun lisensi) agar pembelian Premium dan iklan
  bisa diuji dengan benar.

## 5. Hal yang perlu diketahui
- Pembelian Premium diverifikasi di perangkat (Google Play Billing). Untuk antipemalsuan lintas perangkat,
  tambahkan verifikasi server (Supabase Edge Function + Google Play Developer API) – belum termasuk.
- Dompet (diamond/key) disimpan lokal di perangkat; pengguna root bisa mengubahnya. Nilainya hanya fitur dalam
  aplikasi, tanpa uang nyata, namun pertimbangkan menyimpannya di server bila bisnis Anda bergantung padanya.
- Jalur pembayaran manual/donasi di luar Play hanya ditampilkan pada APK hasil unduhan langsung (bukan dari Play).
- APK dari GitHub Releases ditandatangani kunci berbeda dari AAB Play, jadi pengguna tidak bisa "menimpa"
  aplikasi Play dengan APK tersebut (harus uninstall dulu).
- Firebase (Crashlytics/Analytics/FCM) bisa ditambahkan belakangan; butuh file `google-services.json` dari
  proyek Firebase Anda. Auth/database tetap memakai Supabase.
