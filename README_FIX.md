JHOLY v2.6 - RESKIN KUCING LUCU + NOTIF JEDUK-JEDUK

RESKIN:
- Header baru: Card pastel pink #FFE3EC, gambar kucing lucu oranye-putih (cute_cat.webp) 150dp, tulisan "jholy2 - Si Kucing Hemat"
- Status kucing berubah: Hemat ON -> "Meong~ Hemat ON, baterai awet!" / OFF -> "Meong~ Hemat OFF, aku ngantuk..."
- Background app jadi pink muda #FFF1F5, Card rounded 24dp
- Icon app juga pakai kucing (android:icon="@drawable/cute_cat")
- File gambar: app/src/main/res/drawable/cute_cat.webp

JEDUK (dari v2.5):
- Toggle "Mode Jeduk" di app. Kalau ON + musik jalan (AudioManager.isMusicActive), notifikasi ganti jadi Custom View:
  bar "▁▃▅▇▅▃▁" + dots "●○○○" + emoji warna + tulisan DUG! / jeduk, update tiap 280ms (~128 BPM)
  Warna background notif ganti tiap ketukan: merah-kuning-hijau-biru-ungu-oranye
  Lampu notif setLights(color,120,120)
- Kalau musik mati, notifikasi balik diam lagi (anti kelap-kelip biasa: skip kalau teks sama, setOnlyAlertOnce, sisa dibulatkan 5 menit)

FIX LAMA TETAP ADA:
- Penghemat START_STICKY + restart, toggle 1 sumber DataStore, storage All Files, log simpan dimana saja (File Picker / Download/JHOLY_LOGS/ / Share)

UPDATE VIA CODESPACES - LIHAT update_codespace.sh
