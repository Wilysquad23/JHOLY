# jholy2 v3.1.1 - Pembersih & Detektor Boros Baterai

Aplikasi Android native (Kotlin) untuk **iQOO Z9 - OriginOS - Android 16** (bisa di Android 10 sampai 16).
Preview web (simulasi): `docs/index.html`.

## Baru di v3.1.0
- **Jeduk berwarna dari audio internal**: 10 batang equalizer berwarna pelangi (bass ke treble) bergerak mengikuti musik yang keluar dari HP, dan latar berganti warna tiap dentuman bass. Memakai Visualizer pada output audio, bukan mikrofon; izin "mikrofon" hanya syarat Android. Tetap jalan untuk speaker dan headset kabel; untuk Bluetooth bergantung HP, dan kalau gagal otomatis kembali ke ketukan tetap (lihat baris `viz:` di log).
- **SOT lebih akurat**: waktu layar menyala dihitung dari event layar, bukan jumlah per aplikasi. Waktu aplikasi tidak lagi dihitung ganda saat activity tumpang tindih. Bisa dipilih jendela **Hari ini** atau **Sejak terakhir penuh** (seperti Pengaturan baterai). Estimasi sisa waktu kini memakai laju pemakaian nyata 24 jam bila datanya ada.
- **Cache semua aplikasi**: Pindai Cache Aplikasi (ukuran per aplikasi) dan Bersihkan Cache Semua Aplikasi lewat layar resmi sistem.
- **Hapus Log Tersimpan**: mengosongkan riwayat di aplikasi dan file di `Download/JHOLY_LOGS`.
- **Fitur kurang berguna dihapus dari tampilan**: Perangkat Terhubung, Kalibrasi, Internet Cepat, Kalibrasi Ketikan, Test 1000x, dan Versi APK Native.

## Baru di v3.0.1
- **Tanda tangan tetap**: APK debug kini ditandatangani dengan `app/jholy2-debug.keystore` yang ikut di repo, jadi build berikutnya bisa dipasang menimpa tanpa uninstall, dan izin `WRITE_SECURE_SETTINGS` tidak hilang. Pemasangan pertama dari versi ini tetap perlu uninstall sekali (tanda tangan lama berbeda), lalu beri izin ulang lewat adb. Keystore ini hanya untuk debug; kalau repo publik, jadikan privat.
- Teks bantuan Mode Otomatis diperbarui.

## Baru di v3.0.0
- **Menu 5 halaman** (Beranda, Hemat, Baterai, Aplikasi, Log) menggantikan satu halaman panjang. Halaman terakhir diingat.
- **Pemeriksaan Setup** di Beranda: daftar izin dan pengaturan yang membuat penghemat jalan terus (notifikasi, service hidup, bebas optimasi baterai, akses penggunaan, ubah kecerahan, mikrofon, akses semua file), masing-masing dengan tombol Perbaiki.
- **Grafik baterai 24 jam** (dicatat tiap 5 menit), laju pemakaian %/jam, dan perkiraan habis.
- **Tile Quick Settings "Mode Hemat"**: tarik panel cepat, edit tile, tambahkan Mode Hemat. Satu ketukan menyalakan atau mematikan tanpa membuka aplikasi.
- Semua fitur v2.7.x (jeduk ikut bass, pembersih storage, analisis AI, log) tetap ada.

## Baru di v2.7.1
- **Analisis dengan AI**: satu tombol di kartu Log menyalin log + pertanyaan siap pakai, lalu membuka menu bagikan ke aplikasi AI (Claude, ChatGPT, Gemini). Log kini memuat profil HP: RAM, storage, kecerahan, tren health, dan 10 aplikasi teratas.

## Baru di v2.7.0
- **Jeduk ikut lagu**: membaca bass dari output audio (Visualizer, butuh izin mikrofon; suara tidak direkam). Kalau Visualizer gagal di HP, otomatis kembali ke ketukan tetap 280 ms. Hasilnya tercatat di log (`viz: aktif` atau `viz: gagal`).
- **Penghemat Baterai sistem ikut Mode Hemat**: butuh izin khusus sekali saja lewat adb dari komputer atau Shizuku/Wireless debugging:
  `adb shell pm grant com.jholy2.app android.permission.WRITE_SECURE_SETTINGS`
  Tanpa izin ini aplikasi hanya membatasi kecerahan, dan status Penghemat sistem ditampilkan saja.
- **Pembersih Storage nyata**: Pindai File Sampah (.tmp, .log, .bak, thumbnail, APK di Download) lalu hapus dengan konfirmasi. Butuh Akses Semua File.
- Tombol Bebaskan dari Optimasi Baterai supaya OriginOS tidak mematikan service.

## Baru di v2.6.5
- **Penghemat jalan terus**: service `START_STICKY`, `stopWithTask=false`, dan dijadwalkan hidup lagi 5 detik setelah di-swipe atau dimatikan sistem. Toggle Mode Hemat dan Notifikasi disinkronkan dengan tombol di notifikasi (satu sumber data).
- **Storage**: tombol Izinkan Akses Storage (All Files Access), info pemakaian penyimpanan, dan Buka Penyimpanan Sistem.
- **Log**: Simpan Log Dimana Saja (File Picker), simpan ke `Download/JHOLY_LOGS/`, Bagikan / Upload Log (WA, Gmail, Drive), dan Laporan Bug dengan centang + catatan. Log memuat peristiwa service, izin, dan error terakhir.
- **Anti kelap-kelip**: lewati update kalau teks sama, tanpa suara/getar/lampu, sisa waktu dibulatkan 5 menit, diperhalus 95/5 saat musik, dan saat musik update dijeda (baterai % berubah / mode hemat berubah / 120 detik).
- **Mode Jeduk** (default ON): saat musik jalan, notifikasi memakai Custom View yang berganti warna tiap 280 ms (merah, kuning, hijau, biru, ungu, oranye) dengan bar, titik, dan tulisan DUG! / jeduk. Polling 2 detik hanya jalan selama Mode Jeduk ON.
- **Reskin kucing**: kartu header pink dengan kucing dan status "Meong~ Hemat ON/OFF".
- UI memakai View biasa (tanpa Compose), jadi tidak ada lagi konflik versi Compose Compiler dan Kotlin. Build: AGP 8.11.1, Gradle 8.13, Kotlin 2.1.20.

## Baru di v2.1
- Notifikasi pindah dari bagian "Senyap" ke bagian "Notifikasi" (tetap tanpa suara dan getar).
- Baris Mode Hemat menampilkan judul tetap dan nama mode aktif di bawahnya.
- Grafik health 6 bulan terlihat jelas untuk nilai di bawah 80%.

## Baru di v2.0
- Nama aplikasi **jholy2** (applicationId `com.jholy2.app`, bisa dipasang berdampingan dengan v1).
- **Notifikasi persisten dengan saklar** di dalam aplikasi, plus tiga tombol di notifikasi: **Mode Hemat ON/OFF**, **Buka**, **Matikan**.
- Notifikasi muncul lagi otomatis kalau digeser (Android 14+ mengizinkan notifikasi ini digeser).
- Pemantau menyala sendiri setelah HP restart atau setelah aplikasi diperbarui (selama saklar ON).
- Ikon aplikasi baru.
- **Laporan error di dalam aplikasi**: kalau ada crash atau error, kartu merah muncul di bagian atas dengan tombol **Salin laporan**.
- SOT dihitung dari event layar (lebih presisi).

## Notifikasi
| Bagian | Isi |
|---|---|
| Judul | jholy2 - persen baterai, plus watt saat mengisi |
| Isi | Sisa waktu dari arus saat ini, atau watt saat mengisi |
| Diperluas | Suhu, tegangan, cycle count, health, status mode hemat |
| Tombol | Mode Hemat ON/OFF, Buka, Matikan |

## Hemat baterai
Tanpa timer, polling, atau wakelock. Service hanya bangun saat sistem mengirim perubahan baterai atau saat tombol notifikasi ditekan. Layar aplikasi memperbarui data hanya saat terbuka.

## Fitur dan batasannya
| Fitur | Cara kerja | Batasan |
|---|---|---|
| Baterai, watt, suhu | `ACTION_BATTERY_CHANGED` + `BatteryManager` | Watt adalah daya sisi baterai |
| Health, cycle | `CHARGE_COUNTER` / 6000 mAh | Estimasi. Cycle hanya Android 14+ |
| SOT per aplikasi | `UsageStatsManager.queryEvents` | Bisa beda tipis dari Pengaturan sistem |
| Mode Hemat | Batas kecerahan lewat `WRITE_SETTINGS` | Penghemat Baterai sistem tetap manual |
| Batasi Background | Menandai + membuka info aplikasi | Android 14+ melarang aplikasi menghentikan aplikasi lain |
| Pembersih | Bersihkan cache jholy2 + shortcut sistem | Tidak menyentuh aplikasi lain |
| Kalibrasi baterai | Langkah maju otomatis dari kondisi baterai | Butuh sekitar 9 jam |
| Test 1000x | Menguji logika 1000 kali di 8 area | Tidak mengubah pengaturan HP |

## Build
AGP 8.11.1, Gradle 8.13, Kotlin 2.1.20, JDK 17, SDK 36. Lihat `TUTORIAL_GITHUB.md` untuk upload dan build di GitHub.

## OriginOS
Atur baterai jholy2 ke **Tanpa batasan**, izinkan **Mulai otomatis**, kunci aplikasi di Recent Apps, dan pastikan notifikasi jholy2 diizinkan.

## v3.3.0
- Mode Tidur (default 00:00-05:00): jeduk mati, Penghemat Baterai sistem ON, laporan % turun tiap pagi.
- Tema baru: hitam arang + emas champagne, angka serif.

## v3.4.0
- Dokter HP: diagnosis otomatis (skor, izin, service, suhu, health, laju drain, tidur, aplikasi boros) di tab Log, ikut masuk log & prompt AI.

## v3.5.0
- Audio Cerdas (dari jholy-audio-plugin): EQ otomatis per perangkat+genre, 5 slider, belajar selera, timer tidur musik.
- Pembersih: diagnosis alasan cache 0 KB, QUERY_ALL_PACKAGES, cari file terbesar, unduhan tak selesai.
- Tombol Analisis AI dibuang.

## v3.6.0
- Tampilan dirombak: navigasi bawah, header baru, kartu bisa dilipat, tipografi dan jarak dirapikan. Update menimpa versi lama (applicationId & keystore sama, versionCode 22).

## v3.6.1
- EQ jujur: dipasang per sesi audio pemutar (pengumuman + pemantauan), bukan sesi global yang diabaikan Android. Status menyebut BELUM/AKTIF apa adanya.
- Visualizer jalan juga saat jeduk mati selama aplikasi terbuka atau Audio Cerdas aktif.

## v3.6.2
- Susunan ulang: Beranda (baterai, SOT, Dokter HP, Setup), Hemat, Audio (EQ live, Audio Cerdas, timer), Baterai (health, grafik), Alat (aplikasi, pembersih, log).

## v3.6.3
- Perbaikan crash saat dibuka (kartu SOT salah menebak anak view). Tiap kartu dibangun terlindungi agar satu error tidak menutup aplikasi.

## v3.6.4
- Rapikan kontras: tombol Scan & tile SISA SOT terbaca; error lama dibersihkan otomatis tiap versi baru.

## v3.6.5
- EQ: sesi pemutar (mis. YouTube Music) disimpan & dipasang ulang setelah restart; pengumuman ganda diabaikan.

## v3.7.0
- Equalizer: 13 preset (Bass Mantap, Dangdut, Hip-hop, EDM, Pop, Rock, Akustik, Klasik, Vokal, Volume Kecil, Malam...), penjelasan tiap pita, slider langsung terdengar, bass tambahan, anti-pecah (headroom).

## v3.8.0
- Efek Suara Sistem: buka DeepField vivo/iQOO, pelajari perubahan pengaturan (rekam awal vs sesudah), simpan profil, terapkan otomatis saat earphone kabel/TWS tersambung.

## v3.9.0
- Equalizer: 30 preset dalam 4 kelompok (Umum, Bass, Genre, Suara & Fungsi), baris pilihan per kelompok. Baru antara lain Bass Ringan, Bass Super, Dentuman Dalam, Club, R&B, K-pop, Metal, Lo-fi, Sholawat, Live, Vokal Hangat, Film, Gaming, Speaker Jernih, Dengar Lama.
- Sesi EQ lama dilepas otomatis: maksimal 2 sesi terbaru per aplikasi pemutar.
- DeepField: kartu disederhanakan menjadi jalan pintas + tile Quick Settings "DeepField". Eksperimen rekam/bandingkan dipindah ke bagian Lanjutan, dan pengaturan layar/sentuhan tidak lagi muncul sebagai perubahan.
- Tampilan lebih rapi: keterangan panjang di tiap kartu kini lipat (ketuk ikon ⓘ di pojok kartu), penjelasan pita EQ dan "Cara kerja & batasan" jadi bagian lipat, kartu DeepField tertutup secara awal.

## v3.9.1 - Anti-Boros (angka bisa dicek ulang)
Enam bug v3.9.0 yang diperbaiki:
1. **"Total boros 70%" dihapus.** Diganti Drain per jam = (baterai awal % − akhir %) ÷ jam jendela, dengan satuan %/jam. Cek: 100% → 75% dalam 33,55 jam = 0,74%/jam (dipotong, bukan 70%).
2. **Estimasi ganda jadi satu angka.** Sisa SOT = sisa baterai % ÷ drain per jam SOT; angka yang sama tampil di kartu utama, kartu SOT, tab Hemat, dan log. Terpakai + Sisa SOT = Total.
3. **Charging 120 W dihapus.** Watt = Volt × Ampere dari sensor (EXTRA_VOLTAGE × CURRENT_NOW); saat tidak mengisi tampil 0 W. Charger maksimal iQOO Z9 (80 W) hanya keterangan.
4. **Ambang suhu diperbaiki.** Normal < 40°C, Panas ≥ 40°C, Warning ≥ 43°C (37,3°C = Normal).
5. **Kesehatan tampil dalam mAh + rumusnya.** Kapasitas desain 6000 mAh × kesehatan % (6000 × 79% = 4740 mAh), tampil "4740 mAh / 6000 mAh (79%)".
6. **SOT divalidasi UsageStatsManager.** Event layar dibandingkan dengan jumlah foreground app dan queryAndAggregateUsageStats; selisih > 15% ditandai.

Fitur baru: detektor app boros (latar ≥ 60 menit, ≥ 4× layar, porsi baterai ≥ 10%; tampil nama, layar, latar, drain/jam), idle drain semalam (turun > 5% = dugaan wakelock), kartu "Hemat Cerdas" (saran refresh rate, pemindaian Wi-Fi/Bluetooth, 5G→4G saat suhu ≥ 40°C atau drain > 10%/jam), pengingat batas cas 80/85/90%, notifikasi dengan Watt asli + suhu + drain/jam (hanya diperbarui saat isinya berubah), log harian otomatis di Download/JHOLY_LOGS. Tidak ada pembersih kill-all berkala.
Batas jujur: Android tidak memberi waktu latar per app selain service foreground, dan jholy2 tidak bisa menghentikan pengisian atau memaksa-berhenti app tanpa izin sistem (tombolnya membuka pengaturan baterai app itu).

## v3.9.2 - perbaikan dari log v3.9.1
- **Idle drain tidak lagi menuduh musik sebagai wakelock.** Hanya selang waktu yang kedua ujungnya benar-benar idle (layar mati, malam, tidak mengisi, tidak ada musik) yang dihitung. Sebelumnya musik saat layar mati ikut masuk, dan penurunan % dihitung tanpa waktunya sehingga lajunya membengkak.
- **Pembanding SOT (UsageStats) tidak lagi bocor dari hari lain.** Memakai bucket harian yang seluruhnya ada di dalam jendela; kalau jendela bukan hari penuh, tertulis "tidak tersedia" (sebelumnya muncul 2 jam 29 menit di jendela 5 menit).
- **Drain per jam tidak lagi "-" di jam pertama setelah penuh.** Selama jendela < 1 jam, dipakai rata-rata 24 jam terakhir dan diberi label.
- **Waktu latar per app diskalakan menurut porsi jendela** (bukan seluruh bucket harian).
- **Kesehatan bisa disamakan dengan Pengaturan vivo.** Tombol "Samakan dengan Pengaturan vivo" di kartu Battery Health (mis. vivo menulis 87% sementara hitungan CHARGE_COUNTER app 79%). Angka terukur app tetap ditampilkan sebagai pembanding.
- **Layar menyala saat Mode Hemat diperbaiki.** (1) "Layar tetap menyala saat aplikasi dibuka" otomatis dilepas selama Mode Hemat aktif, dengan keterangan di bawah tombolnya. (2) Waktu layar mati dibatasi menurut mode (Normal 60 dtk, Ekstra 30 dtk, Ultra 15 dtk) dan dikembalikan saat Mode Hemat mati, kecuali kamu sudah mengubahnya sendiri.
- **Log lebih bersih:** baris "viz: aktif" paling sering sekali per 15 menit, sehingga peristiwa penting tidak terdorong keluar.
