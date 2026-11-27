# PushGet — alat tempur tim support Vendis

Aplikasi Android native (Kotlin + Jetpack Compose), tanpa WebView.

## Cara build APK lewat GitHub (tanpa Android Studio)
1. Buat repository baru di github.com (boleh private), misal `pushget`.
2. Upload SEMUA isi folder proyek ini (termasuk folder `.github`, `app`, dan file gradle) lewat
   Add file > Upload files, lalu Commit.
3. Buka tab **Actions** > workflow **Build PushGet APK**. Kalau belum jalan, klik **Run workflow**.
4. Tunggu sekitar 5–10 menit sampai centang hijau.
5. Klik run yang berhasil > bagian **Artifacts** > unduh **PushGet-APK** (zip berisi PushGet.apk).
6. Ekstrak, pindahkan ke HP, install (izinkan "install dari sumber tidak dikenal").

## Login aplikasi
Username `l7systems`. Password disimpan sebagai hash SHA-256 di `Logic.kt`.

## Hal yang mungkin perlu disesuaikan (Logic.kt)
- Host sdxlet: `sdxletHost()` -> `sdxlet-<server>.vendis.biz`
- Host api unlock: `apiHost()` -> `api-<server>.vendis.biz`
- Angka di akhir link unlock: random 10–99 (di `doUnlock` pada Ui.kt)
- Pembaca OID dari respons login: `extractOid()`
