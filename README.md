# Ular Tangga (Android, offline)

Game ular tangga 2-4 pemain yang main bergiliran di satu perangkat. Tidak butuh internet
(aplikasi tidak meminta izin INTERNET). Ditulis dengan Kotlin dan View biasa (tanpa library game).

## Fitur

- Papan 10x10 (kotak 1-100) lengkap dengan 9 tangga dan 10 ular, pion beranimasi, dadu bergambar titik.
- 2, 3, atau 4 pemain lokal, tiap pemain punya warna pion sendiri.
- **Hukuman per kotak**: setiap kotak 1-100 bisa diberi teks hukuman dan diedit kapan saja
  lewat menu **Atur Hukuman**. Teks tersimpan di perangkat dan tetap ada setelah aplikasi ditutup.
  Kotak yang punya hukuman diberi titik merah kecil di papan. Saat pion berhenti di sana,
  muncul dialog berisi hukumannya.
- Tombol **Isi contoh** (mengisi kotak kosong dengan hukuman contoh) dan **Hapus semua**.

## Aturan

- Dadu 6 memberi giliran tambahan.
- Mendarat di kaki tangga: naik. Mendarat di kepala ular: turun ke ekor.
- Harus mendarat tepat di kotak 100 untuk menang. Angka dadu yang kelebihan tidak menggerakkan pion.
- Hukuman berlaku di kotak tempat pion **berhenti** (setelah ular/tangga). Karena itu hukuman di kaki
  tangga atau kepala ular tidak pernah terpakai, dan pemenang di kotak 100 tidak dihukum.
  Editor menandai kotak-kotak itu dengan catatan kecil.

Posisi ular dan tangga ada di `GameEngine.kt` (`LADDERS` dan `SNAKES`) kalau ingin diubah.

## Membuat file APK

1. Pasang [Android Studio](https://developer.android.com/studio) versi terbaru.
2. Pilih **File > Open** lalu buka folder proyek ini, tunggu Gradle sync selesai
   (butuh internet saat pertama kali). Kalau Android Studio menawarkan pembaruan versi plugin
   Android Gradle, boleh diterima.
3. Untuk mencoba: sambungkan HP (aktifkan USB debugging) atau jalankan emulator, lalu klik tombol **Run**.
4. Untuk membuat APK: **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
   Hasilnya ada di `app/build/outputs/apk/debug/app-debug.apk`. Salin ke HP dan buka untuk memasang
   (izinkan pemasangan dari sumber tidak dikenal).
5. Untuk APK rilis yang ditandatangani: **Build > Generate Signed Bundle / APK**.
   Ganti `applicationId` di `app/build.gradle.kts` dulu kalau akan dipublikasikan.

Persyaratan: Android 8.0 (API 26) atau lebih baru, JDK 17 (sudah termasuk di Android Studio).

Jika ingin build lewat terminal, jalankan `gradle wrapper` sekali di folder proyek untuk membuat `gradlew`.

## Struktur kode

| File | Isi |
|---|---|
| `GameEngine.kt` | Aturan permainan, ular, tangga (tanpa kode Android, ada tes unitnya) |
| `BoardView.kt` | Menggambar papan, ular, tangga, pion, dan animasinya |
| `DiceView.kt` | Dadu bergambar titik |
| `GameActivity.kt` | Layar permainan: giliran, dadu, dialog hukuman dan pemenang |
| `PunishmentStore.kt` | Penyimpanan teks hukuman (SharedPreferences) |
| `PunishmentEditorActivity.kt` | Layar untuk mengedit hukuman 100 kotak |
| `MainActivity.kt` | Menu utama |

Tes logika: `./gradlew test` atau klik kanan `GameEngineTest` di Android Studio.
