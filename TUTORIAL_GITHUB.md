# Tutorial GitHub - JHOLY (dari nol sampai APK jadi)

## A. Isi proyek (semua file harus ikut terupload)

```
JHOLY/
  README.md                          penjelasan proyek
  TUTORIAL_GITHUB.md                 file ini
  .gitignore                         file yang diabaikan git
  .github/workflows/build.yml        build APK otomatis (WAJIB ikut)
  build.gradle.kts                   versi plugin (AGP 8.11.1, Kotlin 2.1.20)
  settings.gradle.kts                daftar modul
  gradle.properties                  pengaturan Gradle
  gradle/wrapper/gradle-wrapper.properties
  docs/index.html                    preview web (GitHub Pages)
  app/build.gradle.kts               pengaturan aplikasi (SDK 36, minSdk 29)
  app/src/main/AndroidManifest.xml   izin dan komponen aplikasi
  app/src/main/java/com/jholy/app/
    MainActivity.kt                  seluruh tampilan
    Logic.kt                         estimasi, kalibrasi, mode hemat, test 1000x
    ChargingHelper.kt                baca baterai, watt, health
    UsageStatsHelper.kt              SOT per aplikasi
    BatteryMonitorService.kt         pemantau latar (hemat baterai)
    NotificationHelper.kt            notifikasi persisten
    Ui.kt                            komponen tampilan
```

Cek cepat: kalau folder `.github` tidak ada di repo kamu, APK tidak akan terbuild.

## B. Persiapan (sekali saja)
1. Punya akun di github.com (gratis).
2. Buat repo: klik **+ > New repository**, nama `JHOLY`, pilih **Public**, **jangan** centang "Add a README", lalu **Create repository**.
3. Buat token (untuk push dari terminal): **Foto profil > Settings > Developer settings > Personal access tokens > Tokens (classic) > Generate new token (classic)**. Centang `repo` dan `workflow`, klik Generate, lalu **salin tokennya** (hanya tampil sekali).

## C. Upload (pilih salah satu)

### C1. Termux di HP
```
pkg install git unzip -y
termux-setup-storage
cd ~/storage/downloads
unzip JHOLY.zip
cd JHOLY
git config --global user.name "NAMA_KAMU"
git config --global user.email "EMAIL_GITHUB_KAMU"
git init
git add .
git commit -m "JHOLY v1.6"
git branch -M main
git remote add origin https://github.com/USERNAME/JHOLY.git
git push -u origin main
```
Username = nama akun GitHub. Password = token dari langkah B3.

### C2. Codespaces (tanpa token)
1. Di repo kosong: **Code > Codespaces > Create codespace on main**.
2. Klik kanan area kosong di panel file, pilih **Upload**, pilih `JHOLY.zip`.
3. Di terminal:
```
unzip JHOLY.zip
cp -r JHOLY/. .
rm -rf JHOLY JHOLY.zip
git add .
git commit -m "JHOLY v1.6"
git push
```

### C3. Upload lewat browser di PC
1. Ekstrak zip.
2. Di repo kosong klik **uploading an existing file**.
3. Drag seluruh isi folder `JHOLY`, termasuk `.github`.
4. Klik **Commit changes**.
Catatan: GitHub web tidak bisa upload zip langsung (zip tidak otomatis diekstrak) dan folder tersembunyi sering terlewat.

## D. Build APK
1. Buka tab **Actions**. Kalau ada tombol "I understand my workflows, enable them", klik.
2. Workflow **Build APK** berjalan otomatis. Kalau tidak, pilih **Build APK > Run workflow**.
3. Tunggu 4-8 menit sampai ada centang hijau.
4. Klik run tersebut, turun ke **Artifacts**, unduh **JHOLY-debug-apk**.
5. Ekstrak zip, hasilnya `app-debug.apk`.

## E. Install di iQOO Z9
1. Buka `app-debug.apk` lewat File Manager, izinkan "Install dari sumber tidak dikenal".
2. Buka JHOLY, izinkan **notifikasi**.
3. Tekan **Izinkan Akses Penggunaan**, lalu aktifkan JHOLY.
4. Di kartu Mode Hemat, tekan **Izinkan Ubah Kecerahan**, lalu aktifkan.
5. Pengaturan > Baterai > JHOLY > **Tanpa batasan**, dan izinkan Mulai otomatis.

## F. Preview web (opsional)
**Settings > Pages > Build and deployment > Source: Deploy from a branch > Branch: main, folder /docs > Save.**
Tunggu 1-2 menit. Alamat: `https://USERNAME.github.io/JHOLY/`

## G. Kalau ada masalah
| Gejala | Penyebab / solusi |
|---|---|
| Tab Actions kosong | Folder `.github/workflows/build.yml` belum terupload. Upload ulang. |
| `git push` ditolak / authentication failed | Pakai token (bukan password akun) dan pastikan centang `repo` + `workflow`. |
| Actions merah | Klik run > klik langkah yang merah > salin 30 baris error terakhir, kirim ke Claude. |
| Artifact tidak ada | Build belum hijau. Tunggu selesai. |
| APK gagal diinstall | Hapus versi lama JHOLY dulu, lalu install ulang. |
| Pages 404 | Cek Source = main dan folder /docs, tunggu beberapa menit. |
