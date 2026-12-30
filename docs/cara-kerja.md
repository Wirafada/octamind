# Cara kerja

Petunjuk teknis yang jarang berubah. Status dan antrean kerja ada di Notion.

## Letak kode

| Bagian | Folder | Catatan |
| --- | --- | --- |
| Laptop | `kode` | C# 7.3, WinForms, WebView2. Berkas baru ditambahkan ke daftar di `susun.ps1` |
| Halaman bersama | `web` | JavaScript biasa. Dipakai laptop, HP, dan web Octa |
| Android | `android` | Java. `android/susun.sh` menyalin modul dari `web`; daftar modulnya ada di skrip itu |
| Web Octa | repositori privat `octa-web` | Memakai modul dari `web` di sini. Hanya akun pemilik artifact yang bisa memperbarui yang tayang |

Skrip baru di `web` harus masuk ke `web/index.html`, `android/aset/hp.html`, dan daftar di `android/susun.sh`. Gaya halaman bersama ditulis dua kali di repositori ini: `web/gaya.css` dan `android/aset/ruang.css`.

## Bahasa

Teks baru ditulis dalam bahasa Indonesia, lalu ditambahkan ke `web/kamus.js`:

```bash
python3 alat/bahasa/tambah.py baru.tsv          # Indonesia<TAB>Inggris
python3 alat/bahasa/tambah.py --asli baru.tsv   # teks di kode C# atau Java
```

Jangan menyusun ulang `kamus.js` dari sumber lain, karena terjemahan dari akun lain bisa hilang.

## Uji sebelum mengirim

```bash
for f in uji/*.test.js; do TZ=Asia/Jakarta node $f || echo GAGAL $f; done
python3 alat/bahasa/tambah.py --cek
ACORN=/letak/node_modules/acorn node alat/bahasa/kembar.js web/index.html
bash android/susun.sh && ACORN=/letak/node_modules/acorn node alat/bahasa/kembar.js android/app/src/main/assets/hp.html
```

`kembar.js` mencari nama fungsi yang dibuat dua kali. Nama yang sama di dua skrip saling menimpa tanpa pesan galat. Kelas CSS juga dipakai bersama, jadi cari dulu sebelum membuat nama baru.

## Manekin Olahraga

`web/raga.js` menggambar, `web/tubuh.js` berisi tubuh Melan dan Okta (dibuat oleh `alat/tubuh`, jangan diubah langsung), `web/busana.js` berisi skin dan pakaiannya, `web/olah.js` dan `web/jurus.js` berisi gerakannya. Batas sendi, angka acuan, dan sumbernya ada di [gerakan.md](gerakan.md). Baca itu dulu sebelum menambah gerakan.

```bash
python3 uji/manekin/lihat.py gambar.png "n=4&g=jab:1,squat:1:samping"   # melihat pose
python3 uji/manekin/lihat.py gambar.png "n=2&g=jab:1:serong:okta:petinju" # avatar dan skin tertentu
python3 uji/manekin/lihat.py --ukur kombo4                              # gambar per detik
node uji/manekin/periksa.js squat,jab                                   # lantai, pijakan, tembus, sentakan, batas sendi, genggaman
node uji/manekin/periksa.js pullup --okta --sudut                       # avatar Okta, dan tampilkan sudut sendinya
```

`periksa.js` tanpa nama memeriksa semua gerakan, sekitar satu menit. Di versi 0.34.1 sisanya sekitar 13 catatan untuk Melan dan 24 untuk Okta; angka itu tidak boleh naik. Sesudah angkanya lolos, tetap lihat gambarnya dari beberapa arah.

Pose diam tidak digambar ulang. Gerakan cepat digambar sampai 60 kali per detik, yang pelan 30. Di data gerakan, `C` adalah posisi tengah, dan `lewat: true` berarti langkah itu dilalui tanpa berhenti.

## Merilis

1. Kunci bagian **Rilis** di Notion. Hanya satu sesi yang boleh menaikkan nomor versi.
2. `git pull --rebase`. Naikkan `kode/Versi.cs`, dan `android/versi.txt` kalau HP ikut berubah.
3. Ganti isi `PERUBAHAN.md` dengan perubahan versi baru saja, tanpa istilah teknis.
4. Kirim ke `main`. GitHub menguji di Windows lalu menerbitkan, sekitar 10 menit. Laptop pemilik memasangnya sendiri.
5. Uji Android berjalan 14 sampai 22 menit. Hasilnya di cabang `hasil-uji-hp`: `emulator.txt`, gambar, dan APK yang belum ditandatangani. Pastikan judul commit cabang itu memuat commit yang benar.
6. APK ditandatangani di akun utama. Kuncinya tidak ada di sini dan tidak boleh dicatat di mana pun.

Kalau hanya dokumen yang berubah, tambahkan `[skip ci]` di pesan commit.

## Uji yang diketahui goyah

- `layar mati` di emulator selalu gagal. Alur kerjanya tetap berwarna merah walaupun uji lain lulus.
- Kalau semua uji penahan gagal bersamaan, emulatornya tidak membaca aplikasi yang terbuka. Ulangi sekali sebelum mencari galat di kode.

## Bentuk Octa

`web/kubus.js` menggambar bentuk di tengah versi Octa, untuk laptop dan HP. Pilihannya tersimpan di `s.kubus`. Menambah bentuk: tulis satu fungsi di `HIAS`, daftarkan di `BENTUK`, lalu tambahkan terjemahan namanya.
