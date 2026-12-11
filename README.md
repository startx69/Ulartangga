# Ular Tangga (Android, offline)

Game ular tangga 2-4 pemain di satu HP, tanpa internet, tanpa library tambahan.

## Cara membuat APK

1. Install Android Studio (versi terbaru).
2. File > Open > pilih folder `UlarTangga` ini. Tunggu sinkronisasi Gradle selesai
   (butuh internet sekali, untuk mengunduh Gradle dan plugin Android).
3. Menu **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. File APK ada di `app/build/outputs/apk/debug/app-debug.apk`.
5. Kirim ke HP, buka, izinkan "install dari sumber tidak dikenal" jika diminta.

Atau lewat terminal: `./gradlew assembleDebug` (setelah Android Studio membuat wrapper).

## Aturan di dalam game

- Pemain harus mendapat angka **6** untuk mengeluarkan bidak dari area start (masuk ke kotak 1).
- Angka 6 memberi giliran tambahan.
- Harus pas di kotak 100 untuk menang (kelebihan angka = tetap di tempat).
- Kotak bertanda **!** punya hukuman; muncul saat bidak mendarat di sana.
- Kotak yang terhubung ke ular/tangga (awal maupun akhir) **tidak bisa** diberi hukuman.

## Mengedit hukuman

- Dari menu: tombol **Edit hukuman kotak** (daftar 1-100, ketuk untuk mengisi).
- Dari papan saat main: **tekan lama** sebuah kotak. Ketuk sebentar untuk melihat isinya.
- Tombol "Isi contoh" mengisi contoh hukuman ke kotak kosong; "Hapus semua" mengosongkan semuanya.
- Hukuman tersimpan di HP dan tetap ada setelah aplikasi ditutup.

## Mengubah posisi ular dan tangga

Edit `BoardConfig.kt`. Pastikan tidak ada angka yang dipakai dua kali.

## Struktur kode

- `BoardView.kt`: papan, ular, tangga, bidak pion, animasi gerak.
- `DiceView.kt`: dadu bergambar.
- `GameActivity.kt`: aturan dan alur giliran.
- `PunishmentStore.kt`, `PunishmentEditorActivity.kt`: penyimpanan dan editor hukuman.
- `MainActivity.kt`: menu awal (jumlah pemain, nama).

## Build otomatis lewat GitHub Actions

Setelah proyek ini diunggah (push) ke repositori GitHub, workflow `.github/workflows/build-apk.yml`
berjalan sendiri. Buka tab **Actions** > run terbaru > bagian **Artifacts** > unduh `UlarTangga-debug-apk`.
Bisa juga dijalankan manual lewat tombol **Run workflow**.
