# Tubuh Melan dan Octa

`web/tubuh.js` dibuat dari model dasar, bentuk, dan rangka [MakeHuman](https://github.com/makehumancommunity/makehuman). Aset itu dilepas dengan lisensi CC0 1.0 (`LICENSE.ASSETS.md` di repo tersebut). Garis otot, kepalan, rambut, dan warna sendi dibuat untuk Octa. Keduanya orang dewasa.

1. Ambil folder `makehuman/data` dari repo MakeHuman.
2. Pasang `numpy` dan `scipy`, lalu `npm i meshoptimizer` di folder mana saja.
3. Jalankan `NODE_PATH=/letak/node_modules MAKEHUMAN=/letak/makehuman python3 alat/tubuh/tulis.py`.

`sumber.py` membaca model dasar. `avatar.py` membentuk kedua tubuh lalu memahat ototnya. `ringkas.js` membuang segitiga yang tidak menambah bentuk dan menyimpan separuh kanannya. Melan dan Octa memakai daftar segitiga yang sama, jadi satu gerakan berlaku untuk keduanya. Halaman tidak memakai pustaka itu. Jumlah segitiga diatur dengan `HALUS` dan `KASAR`.

Pakaian tidak ada di sini. Kainnya dijahit di halaman oleh `web/busana.js`.
