# JHOLY - Pembersih & Detektor Boros Baterai

Aplikasi Android native (Kotlin) untuk **iQOO Z9 - OriginOS - Android 16**. Bisa dipasang di Android 10 sampai 16.
Preview tampilan web (simulasi): `docs/index.html`.

## Fitur dan cara kerjanya (jujur)

| Fitur | Cara kerja | Batasan |
|---|---|---|
| Baterai realtime, watt, suhu | `ACTION_BATTERY_CHANGED` + `BatteryManager` (Watt = Volt x Ampere) | Watt adalah daya sisi baterai, lebih kecil dari 120W charger |
| Battery health, cycle count | `CHARGE_COUNTER` / kapasitas desain 6000 mAh | Estimasi. Cycle count hanya Android 14+ |
| Riwayat health, prediksi 80% | Dicatat otomatis tiap bulan | Perlu minimal 2 bulan data |
| SOT per aplikasi | `UsageStatsManager.queryEvents` (RESUMED sampai PAUSED, dipotong saat layar mati) | Bisa beda tipis dari angka Pengaturan sistem |
| Mode Hemat (Normal/Ekstra/Ultra, Manual/Otomatis) | Mengatur batas kecerahan lewat `WRITE_SETTINGS` | Penghemat Baterai sistem tetap dinyalakan manual |
| Detektor boros + Batasi Background | Daftar dari SOT, status "ditandai", tombol membuka info aplikasi di sistem | Android 14+ tidak mengizinkan aplikasi menghentikan aplikasi lain |
| Pembersih | Bersihkan cache JHOLY + shortcut ke pengaturan sistem | Tidak menghapus data aplikasi lain |
| Kalibrasi baterai 4 langkah | Langkah maju otomatis dari kondisi baterai (100%, 5%, 30 menit, 100%) | Tetap butuh sekitar 9 jam |
| Internet | Info jaringan dari sistem + profil estimasi | Kecepatan sebenarnya dari sistem, bukan speedtest |
| Kalibrasi ketikan | Getar (`VibrationEffect`), ukuran tombol, KPM, akurasi | Keyboard tes ada di dalam aplikasi |
| Test 1000x | Menguji logika perhitungan 1000 kali di 8 area | Tidak mengubah pengaturan HP |
| Notifikasi persisten | Foreground service `specialUse`, berbasis event tanpa timer | Pengguna bisa menutup notifikasi di Android 14+ |

## Hemat baterai
Service tidak memakai timer atau wakelock. Ia hanya bangun saat sistem mengirim perubahan baterai. Layar aplikasi memperbarui data hanya saat terbuka.

## Tutorial GitHub
1. Buat repo baru, lalu push seluruh isi folder (termasuk `.github`):
```
git init
git add .
git commit -m "JHOLY v1.6"
git branch -M main
git remote add origin https://github.com/USERNAME/JHOLY.git
git push -u origin main
```
2. Tab **Actions**: workflow **Build APK** jalan otomatis. Tunggu centang hijau, lalu unduh artifact **JHOLY-debug-apk**.
3. Preview web: **Settings > Pages > Source: Deploy from a branch > main > /docs > Save**. Alamat: `https://USERNAME.github.io/JHOLY/`.
4. Install `app-debug.apk` di HP, lalu izinkan: notifikasi, Akses Penggunaan, dan Ubah Pengaturan Sistem (kecerahan).

## Versi build (hasil riset dokumentasi)
- AGP 8.11.1, Gradle 8.13, Kotlin 2.1.20, JDK 17, compileSdk dan targetSdk 36.
- Gradle diunduh langsung di workflow, jadi tidak perlu `gradle-wrapper.jar`.
- Jangan upgrade ke AGP 9 tanpa menghapus plugin `org.jetbrains.kotlin.android` (AGP 9 punya Kotlin bawaan).

## OriginOS
Atur baterai JHOLY ke **Tanpa batasan**, izinkan **Mulai otomatis**, dan kunci aplikasi di Recent Apps agar pemantau tidak dimatikan sistem.

## Troubleshooting
| Masalah | Solusi |
|---|---|
| Workflow tidak muncul | Folder `.github` belum terupload. Push ulang lewat `git`. |
| Build gagal | Salin 30 baris error terakhir dari log Actions. |
| SOT kosong | Aktifkan Akses Penggunaan. |
| Kecerahan tidak berubah | Aktifkan izin Ubah Pengaturan Sistem dan matikan kecerahan otomatis. |
| Pemantau mati sendiri | Atur baterai JHOLY ke Tanpa batasan. |
