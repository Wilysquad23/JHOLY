# Tutorial GitHub - jholy2 v2.6.5 (tanpa Termux)

## A. Update repo yang sudah ada (repo JHOLY dari v1)
1. Buka github.com/USERNAME/JHOLY, tekan **Code > Codespaces > Create codespace on main** (atau buka codespace lama).
2. Di panel file, klik kanan area kosong > **Upload...** > pilih `jholy2.zip`.
3. Buka terminal (menu ☰ > Terminal > New Terminal), lalu tempel:
```
unzip -o jholy2.zip
cp -r jholy2/. .
rm -rf jholy2 jholy2.zip
git add -A
git commit -m "jholy2 v2.6.5"
git pull --rebase origin main
git push
```
4. Kalau `unzip: command not found`: `sudo apt-get install -y unzip`, lalu ulangi.

## B. Repo baru (opsional)
Buat repo kosong dengan **Add a README file** dicentang, buka Codespaces, lalu ikuti langkah A nomor 2-4.

## C. Build APK
1. Tab **Actions** > klik **I understand my workflows, enable them** kalau muncul.
2. **Build APK** berjalan otomatis (atau Run workflow). Tunggu 4-8 menit sampai hijau.
3. Buka run > **Artifacts** > unduh **JHOLY-debug-apk** (zip berisi `app-debug.apk`).
4. Ekstrak lalu install. jholy2 punya ID berbeda, jadi v1 tidak perlu dihapus.

## D. Pengaturan pertama kali di HP
1. Izinkan **notifikasi**.
2. Tekan **Izinkan Akses Penggunaan**, aktifkan jholy2.
3. Di Mode Hemat, tekan **Izinkan Ubah Kecerahan**, aktifkan, lalu matikan kecerahan otomatis agar batas berlaku.
4. Pengaturan > Baterai > jholy2 > **Tanpa batasan**; izinkan **Mulai otomatis**.

## E. Preview web
Settings > Pages > Deploy from a branch > `main` > `/docs` > Save.
Alamat: `https://USERNAME.github.io/JHOLY/`

## F. Kalau ada masalah
| Gejala | Solusi |
|---|---|
| Actions merah | Klik run > langkah merah > salin 30 baris terakhir, kirim ke Claude |
| Aplikasi menutup sendiri | Buka lagi: kartu merah "Laporan error terakhir" muncul. Tekan **Salin laporan**, kirim ke Claude |
| Notifikasi tidak muncul | Cek kartu Notifikasi di aplikasi. Kalau "Diblokir", tekan **Izinkan Notifikasi** |
| Notifikasi hilang setelah beberapa jam | Atur baterai jholy2 ke Tanpa batasan dan kunci aplikasi di Recent Apps |
| Kecerahan tidak berubah | Aktifkan izin Ubah Pengaturan Sistem dan matikan kecerahan otomatis |
