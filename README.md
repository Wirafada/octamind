# OCTAMind untuk laptop

Aplikasi Windows yang menjadi tampilan dasar laptop: tanggal 27 10 33, tugas, proyek, fokus, jam kerja yang menahan YouTube dan situs lain, serta alarm satu layar penuh.

## Memasang

Unduh `octamind-laptop.zip` dari halaman [Releases](https://github.com/Wirafada/octamind/releases/latest), ekstrak, lalu ikuti `BACA-DULU.txt`. Perlu Windows 10 atau 11, 64 bit.

## Pembaruan otomatis

Aplikasi memeriksa rilis terbaru 30 detik setelah dibuka, lalu tiap 6 jam. Unduhan diperiksa sidik SHA-256-nya dan dipasang saat aplikasi dibuka lagi. Kalau versi baru gagal terbuka, versi lama dikembalikan.

Menerbitkan versi baru: naikkan nomor di `kode/Versi.cs`, tulis isinya di `PERUBAHAN.md`, lalu kirim ke `main`. GitHub menyusun, menguji di Windows, dan menerbitkannya.

## Aplikasi Android

Folder `android` memakai halaman yang sama dengan laptop, ditambah penahan aplikasi dan situs, alarm layar penuh, musik, dan catatan melayang. Perlu Android 8 ke atas. Setiap kiriman ke `main` dibangun dan diuji di emulator; hasilnya ada di cabang `hasil-uji-hp`. APK di sana belum ditandatangani, dan kunci tanda tangannya tidak disimpan di repositori ini.

## Isi

| Folder | Isi |
| --- | --- |
| `kode` | Aturan inti, pembaruan, dan jendela Windows (C#) |
| `web` | Tampilan |
| `android` | Aplikasi HP (Java) dan uji emulator |
| `uji` | Uji aturan dan uji layar |
| `lib` | WebView2 milik Microsoft |

Data pengguna tersimpan di `%LocalAppData%\OCTAMind` dan tidak pernah masuk ke repositori ini. Huruf Geist memakai lisensi SIL Open Font License. Pembuat kode QR (`web/qr.js`) oleh Kazuhiko Arase, lisensi MIT.
