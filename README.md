# BandNavBridge

Aplikasi Android (Kotlin + Jetpack Compose) sebagai jembatan notifikasi navigasi Google Maps ke **Huawei Band 10** melalui aplikasi **Huawei Health** tanpa menggunakan Google Maps API.

## Download APK

- **[Download BandNavBridge.apk (v1.0.0 — 957 KB)](https://github.com/ridovierry747/BandNavBridge/raw/main/releases/BandNavBridge.apk)**
- **SHA-256**: `e228d66931358331018e0a3668e747620e040ae892b839ab7efe755ce4f21275`
- **Minimal Android**: Android 8.0 (API 26)

## Fitur Utama

1. **`MapsNotificationListener` (`NotificationListenerService`)**
   Mendengarkan notifikasi masuk khusus dari paket `com.google.android.apps.maps` dan mengabaikan header grup kosong maupun notifikasi milik aplikasi sendiri.
2. **Ekstraksi Data Navigasi (`NavigationParser`)**
   Mengekstrak `android.title`, `android.text`, `android.bigText`, dan `android.subText` (mendukung format Bahasa Indonesia & Inggris), mengonversi jarak (`m`, `km`, `mi`, `ft`), serta mendeteksi simbol arah Unicode (`←`, `→`, `↑`, `↖`, `↗`, `↙`, `↘`, `↶`, `↻`, `⇄`, `◉`) maupun ikon besar (`largeIcon`) dari Google Maps.
3. **Filter Anti-Spam (`NavigationSpamFilter`)**
   - Instruksi pertama selalu diteruskan.
   - Duplikat persis ditahan.
   - Perubahan arah belokan (`DirectionType`) langsung diteruskan.
   - Pembaruan jarak saja wajib memenuhi interval minimal (default **5 detik**, dapat diubah di UI: 3/5/10 detik) dan perubahan jarak signifikan adaptif (≥ 10 m saat ≤ 100 m, ≥ 20 m saat ≤ 300 m, ≥ 50 m saat ≤ 1000 m, ≥ 100 m saat > 1000 m).
4. **Forwarding Prioritas Tinggi (`NotificationForwarder`)**
   Membuat ulang notifikasi lokal berkanal `IMPORTANCE_HIGH` (`band_nav_bridge_alerts`), `VISIBILITY_PUBLIC`, `setOngoing(false)`, dan `setOnlyAlertOnce(false)` agar Huawei Health reliably meneruskannya beserta getaran ke Huawei Band 10.
5. **UI Jetpack Compose**
   - Status & pintasan cepat ke `ACTION_NOTIFICATION_LISTENER_SETTINGS` serta permintaan izin `POST_NOTIFICATIONS` (Android 13+).
   - Sakelar aktif/nonaktif penerusan navigasi, pemilih interval anti-spam, statistik terkirim/difilter, dan tombol **Kirim Notifikasi Tes ke Band 10**.
   - Log riwayat instruksi yang dikirim lengkap dengan timestamp, simbol arah, dan alasan filter.

## Persiapan di Ponsel Android & Huawei Band 10

1. Build dan install aplikasi menggunakan Android Studio (JDK 17, compileSdk 35, minSdk 26) atau perintah `./gradlew assembleDebug`.
2. Buka **BandNavBridge**, lalu:
   - Tekan **Buka Pengaturan Notification Access** dan aktifkan izin untuk **BandNavBridge**.
   - Jika diminta pada Android 13+, tekan **Izinkan Notifikasi**.
   - *(Opsional Android 13+ sideload)* Jika sakelar Notification Access terkunci dengan pesan *Restricted setting*, buka **Info Aplikasi BandNavBridge → menu titik tiga (⋮) → Allow restricted settings**.
3. Buka **Huawei Health → Perangkat → Huawei Band 10 → Notifikasi**, aktifkan notifikasi untuk **BandNavBridge** (dan matikan untuk Google Maps jika tidak ingin notifikasi ganda).
4. Matikan pembatasan baterai (*Battery Optimization → Unrestricted / Jangan Optimalkan*) untuk **BandNavBridge** dan **Huawei Health** agar service tidak dihentikan sistem saat layar mati.
5. Gunakan tombol **Kirim Notifikasi Tes ke Band 10** di dalam aplikasi untuk memverifikasi getaran dan teks di layar gelang.

## Struktur Proyek

```text
BandNavBridge/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradle/libs.versions.toml
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── java/com/bandnavbridge/app/
        │   │   ├── BandNavBridgeApp.kt
        │   │   ├── MainActivity.kt
        │   │   ├── data/
        │   │   │   ├── NavigationData.kt
        │   │   │   └── BridgePreferences.kt
        │   │   ├── domain/
        │   │   │   ├── NavigationParser.kt
        │   │   │   └── NavigationSpamFilter.kt
        │   │   ├── service/
        │   │   │   ├── MapsNotificationListener.kt
        │   │   │   └── NotificationForwarder.kt
        │   │   ├── state/
        │   │   │   └── BridgeStateHolder.kt
        │   │   └── ui/
        │   │       ├── theme/Theme.kt
        │   │       ├── components/
        │   │       │   ├── StatusCard.kt
        │   │       │   ├── ForwardingControlCard.kt
        │   │       │   └── LogHistoryList.kt
        │   │       └── MainScreen.kt
        │   └── res/
        │       ├── drawable/
        │       ├── mipmap-anydpi-v26/
        │       └── values/
        └── test/java/com/bandnavbridge/app/
            ├── NavigationParserTest.kt
            └── NavigationSpamFilterTest.kt
```
