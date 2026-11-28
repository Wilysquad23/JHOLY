# jholy2 v2.6 - Pembersih & Detektor Boros Baterai

Aplikasi Android native (Kotlin) untuk iQOO Z9 - OriginOS - Android 16 (bisa di Android 10 sampai 16). Preview web (simulasi): `docs/index.html`.

## Baru di v2.6
- Reskin kucing lucu: header pastel pink, maskot kucing oranye-putih, icon app kucing
- Notifikasi jeduk-jeduk saat musik: bar naik-turun, warna ganti merah-kuning-hijau-biru, tulisan DUG! / jeduk, update tiap 280ms
- Toggle Mode Jeduk di app, kalau musik mati notifikasi balik diam

## Baru di v2.5
- Notifikasi anti kelap-kelip: skip kalau teks sama, setOnlyAlertOnce, sisa dibulatkan 5 menit

## Baru di v2.4
- Log bisa disimpan dimana saja: File Picker / Download/JHOLY_LOGS/ / Share

## Baru di v2.3
- Penghemat START_STICKY + restart, toggle 1 sumber DataStore, storage All Files

## Baru di v2.1
- Notifikasi pindah dari bagian "Senyap" ke bagian "Notifikasi" (tetap tanpa suara dan getar).
- Baris Mode Hemat menampilkan judul tetap dan nama mode aktif di bawahnya.
- Grafik health 6 bulan terlihat jelas untuk nilai di bawah 80%.

## Baru di v2.0
- Nama aplikasi jholy2 (applicationId `com.jholy.jholy2`, bisa dipasang berdampingan dengan v1).
- Notifikasi persisten dengan saklar di dalam aplikasi, plus tiga tombol di notifikasi: Mode Hemat ON/OFF, Buka, Matikan.
- Notifikasi muncul lagi otomatis kalau digeser (Android 14+ mengizinkan notifikasi ini digeser).
- Pemantau menyala sendiri setelah HP restart atau setelah aplikasi diperbarui (selama saklar ON).
- Ikon aplikasi baru.
- Laporan error di dalam aplikasi: kalau ada crash atau error, kartu merah muncul di bagian atas dengan tombol Salin laporan.
- SOT dihitung dari event layar (lebih presisi).

## Notifikasi
| Bagian | Isi |
| Judul | jholy2 - persen baterai, plus watt saat mengisi |
| Isi | Sisa waktu dari arus saat ini, atau watt saat mengisi |
| Diperluas | Suhu, tegangan, cycle count, health, status mode hemat |
| Tombol | Mode Hemat ON/OFF, Buka, Matikan |
| Jeduk | Saat musik jalan, notifikasi ikut jeduk DUG! / jeduk |
