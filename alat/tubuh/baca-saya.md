# Tubuh manekin

`web/tubuh.js` dibuat dari model dasar, bentuk, dan rangka [MakeHuman](https://github.com/makehumancommunity/makehuman). Aset itu dilepas dengan lisensi CC0 1.0 (`LICENSE.ASSETS.md` di repo tersebut). Garis otot, celana, kepalan, dan warna sendi dibuat untuk Octa.

1. Ambil folder `makehuman/data` dari repo MakeHuman.
2. Pasang `numpy` dan `scipy`, lalu `npm i meshoptimizer` di folder mana saja.
3. Jalankan `NODE_PATH=/letak/node_modules MAKEHUMAN=/letak/makehuman python3 alat/tubuh/tulis.py`.

`tulis.py` membuat tubuh lengkapnya, lalu `ringkas.js` menghaluskan, membuang segitiga yang tidak menambah bentuk, dan menyimpan separuh kanannya. Halaman tidak memakai pustaka itu. Jumlah segitiga diatur dengan `HALUS` dan `KASAR`.
