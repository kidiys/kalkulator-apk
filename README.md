# Kalkulator Lengkap

Aplikasi kalkulator Android native, ditulis dengan Java tanpa library tambahan.
Jalan sepenuhnya offline dan tidak meminta izin apa pun. Minimal Android 7.0.

## Fitur dan cara pakai

| Mode | Isi | Contoh |
|---|---|---|
| Standar | Tambah, kurang, kali, bagi, akar, persen, kurung, memori, riwayat | `(12+8)×5` = 100 |
| Ilmiah | Trigonometri, logaritma, pangkat, faktorial, kombinasi, permutasi, π, e | `5 nCr 2` = 10 |
| Program | HEX, DEC, OCT, BIN, AND, OR, XOR, NOT, geser bit (64-bit) | `12 AND 10` = 8 |
| Konversi | Panjang, berat, data, kecepatan, waktu, suhu | 1 KB = 1024 byte |
| Grafik | Gambar f(x), rentang bisa digeser | `x^2-4` |

Catatan:
- Desimal pakai titik, bukan koma.
- `%` artinya dibagi 100, jadi `200×10%` = 20.
- `M+` menambah ke memori, `M−` mengurangi, `MR` memanggil, `MC` mengosongkan.
- `Ans` adalah hasil terakhir setelah tombol `=`.
- `DEG/RAD` mengganti satuan sudut (awalnya derajat). Grafik selalu radian.
- Mengganti basis di mode Program akan mengosongkan input.

## Download APK
1. Login GitHub, buka tab **Actions**.
2. Pilih **Build APK** terbaru yang centang hijau.
3. Download **kalkulator-apk** di bagian *Artifacts*.
4. Ekstrak, pindahkan `app-debug.apk` ke HP, lalu instal.

Lewat terminal: `gh run download -n kalkulator-apk`

Kalau instalasi gagal karena aplikasi bentrok, uninstall versi lama dulu.

## Cara build
Setiap `git push` menjalankan `.github/workflows/apk.yml`, yang merakit APK debug
dengan JDK 17 dan Gradle 8.9.

Build di komputer sendiri (butuh Android SDK, JDK 17, Gradle 8.9):

    gradle assembleDebug

## Struktur proyek

    app/src/main/java/com/kidis/kalkulator/
      MainActivity.java   tampilan, tombol, konversi, riwayat
      Parser.java         membaca dan menghitung ekspresi
      GraphView.java      menggambar grafik
    app/src/main/AndroidManifest.xml   identitas aplikasi
    app/build.gradle                   versi dan target Android
    .github/workflows/apk.yml          build otomatis
