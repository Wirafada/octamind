# Dasar gerakan manekin

Baca sebelum menambah atau mengubah gerakan. `uji/manekin/periksa.js` memakai angka di sini.

## Langkah menambah gerakan

1. Cari dulu sumber yang mengukur gerakannya: sendi mana yang bergerak, porosnya, dan berapa derajat.
2. Tulis fasenya: siap, ancang-ancang, bergerak, kena atau tahan, kembali.
3. Tulis datanya di `web/jurus.js` (tiga dimensi) atau `web/olah.js` (dari samping).
4. Masukkan angka acuannya ke `ACUAN` di `periksa.js`, lalu jalankan untuk Melan dan `--octa`.
5. Lihat gambarnya dari depan, samping, dan belakang.

## Menempel di lantai dan ekspresi

- Gerakan berbaring (`REBAH` di `web/raga.js`) diturunkan sampai kulit punggung, pinggul, atau rambut yang sebenarnya menyentuh lantai. Titik sentuhnya (`kontak`) dibuat oleh `alat/tubuh/tulis.py`.
- Ekspresi dihitung oleh `wajah`: `usaha` mengikuti beratnya gerakan, `kedip` beberapa detik sekali, dan mata terpejam di pose yang ada di `TENANG`. Gerakan baru otomatis mendapat ekspresi.
- `raut` menambah napas yang ditiup saat mendorong atau memukul dan senyum kecil saat peregangan. `lirik` menggerakkan mata sedikit tiap satu setengah detik.
- `reda` membuat tangan dan badan sedikit kelewatan saat sampai, lalu tenang. Hanya berlaku saat bergerak, jadi pose diam tetap sama persis.
- `uji/busana.test.js` gagal kalau ada kulit yang disembunyikan tanpa kain di atasnya, jadi jari tidak bisa hilang lagi tanpa ketahuan.

## Kain, rambut, dan bayangan

- Kain longgar mengayun lewat `goyang`: lima kelompok (dua kaki, dua lengan, rok), masing-masing pegas yang ditarik bumi. Seberapa jauh tiap titik ikut ditulis di `l` pada potongannya di `web/busana.js`.
- `rapatkan` membelah segitiga di dekat garis pola sebelum kain dipotong. `lentur` meratakan bobot tulang seragam, supaya kainnya tidak terlipat ke lekuk tulang selangka.
- Satu titik hanya boleh ikut empat tulang. `empat` di `alat/tubuh/tulis.py` memindahkan sisanya ke tulang tetangga sedikit demi sedikit. Kalau langsung dibuang, tepi kain di bahu patah.
- Bayangan di badan dibaca dari peta tinggi 1024 piksel yang juga dipakai bayangan di lantai.
- Kalau gambar tetap lambat, `el` memakai naskah berakhiran `H`: tanpa bayangan di badan, dengan lipatan dan helai rambut yang lebih sederhana.

## Otot, rambut, dan panjang lengan

- `tegang` menghidupkan tonjolan dari `kembang`: tiap kelompok otot adalah pegas. Ia menonjol lebih saat mendorong dan bergetar saat sendinya berhenti mendadak. Pose diam tidak memakainya.
- Otot bahu menonjol lebih saat lengan di atas kepala, dan kulit ketiak lebih ikut rusuk (`alat/tubuh/tulis.py`). Tanpa itu bahunya terlihat lepas dari badan.
- Rambut dibuat dari `pita` yang dikumpulkan ke `jalur` induknya di ujung. Panjang dan belahannya diatur di `UJUNG`, `LAPIS`, dan `belah`.
- `LENGAN` menyimpan panjang lengan tiap avatar. Lengan Octa sedikit lebih pendek.
- Pose bela diri disusun dari video acuan pemilik. Pemeriksa menghitung tumit yang berputar di bola kaki sebagai "geser kaki"; kalau bola kakinya diam, itu bukan kesalahan.

## Lompatan

Langkah bertanda `lompat` di `web/jurus.js` dihitung oleh `lompatan` di `web/raga.js`, bukan digambar satu per satu:

1. Menolak (0 sampai 24% waktu pindah): bola kaki tetap di tempat, tumit naik, lutut lurus.
2. Melayang (24 sampai 76%): pinggul mengikuti lintasan benda yang dilempar. Tingginya g t² / 8, dengan t lama melayang. Jadi lompatan yang lebih tinggi harus lebih lama, dan `ms` yang mengaturnya.
3. Mendarat (76 sampai 100%): bola kaki menyentuh dulu, lalu lutut dan pinggul meredam sampai pose berikutnya.

Satu satuan panjang sekitar 1,23 cm.

## Poros dan batas tiap sendi

Sudut dalam derajat, dihitung dari berdiri tegak dengan lengan di samping badan.

| Sendi | Poros | Batas orang dewasa | Dipakai pemeriksa |
|---|---|---|---|
| Siku | kiri-kanan | tekuk 145 sampai 150 | 0 sampai 151 |
| Lengan bawah | sepanjang lengan | telapak ke bawah 77 sampai 82, ke atas 85 sampai 91 | arah telapak `gn` dan `gr` |
| Pergelangan tangan | kiri-kanan, depan-belakang | tekuk 80, tengadah 70, samping 20 | 100, karena bertumpu di lantai |
| Bahu | tiga poros | angkat 169 sampai 180 | 184 |
| Pinggul | kiri-kanan | tekuk 130 sampai 134, ke belakang 17 sampai 20 | 136, peregangan 158 |
| Pinggul | depan-belakang | buka 40 | 48, tendangan dan split 95 |
| Lutut | kiri-kanan | tekuk 138 sampai 142 | 146, berlutut 160 |
| Pergelangan kaki | kiri-kanan | tengadah 13 sampai 20, jinjit 50 sampai 62 | 40 saat menahan badan, jinjit 72 |
| Leher | tiga poros | tekuk 45, putar 60 | 65 |

Saat lengan terangkat, sekitar sepertiga geraknya datang dari belikat dan tulang selangka. Di `raga.js` itu dikerjakan oleh `bahuDi`.

## Angka acuan gerakan

| Gerakan | Yang diperiksa |
|---|---|
| Squat | di bawah: pinggul sekitar 128, lutut 113, pergelangan kaki 23 |
| Lunge | kaki depan: pinggul sekitar 96, lutut 98, pergelangan kaki 8 |
| Pull up | siku hampir lurus di bawah, tertekuk sekitar 130 sampai 148 di atas |
| Jab dan cross | siku hampir lurus saat kena, bahu sekitar 90 sampai 105, pergelangan tangan lurus |
| Hook | siku sekitar 90, lengan atas setinggi bahu |
| Uppercut | siku sekitar 90, telapak menghadap diri sendiri |
| Tendangan putar | lutut tertekuk sekitar 99 saat ancang-ancang, 15 sampai 43 saat kena; pinggul terbuka sekitar 50; panggul berputar 90 sampai 120 |

Pukulan berjalan dari bawah ke atas: kaki belakang mendorong, pinggul berputar, bahu menyusul, baru tangan. Di `raga.js` urutannya diatur oleh `RUNTUT`.

Angka hook dan uppercut adalah patokan teknik tinju yang umum, bukan hasil satu penelitian. Untuk uppercut, penelitian tahun 2024 di bawah mengukur bahu sekitar 64 derajat.

## Sumber

- Batas gerak sendi: CDC, Normal Joint Range of Motion Study, usia 20 sampai 44; dan tabel AAOS.
- Squat dan lunge: Central European Journal of Sport Sciences and Medicine, 2022.
- Pull up: Prinold dan Bull, 2016 (PMC4916995).
- Bahu dan belikat: Ludewig dan rekan, 2009 (PMC2657311).
- Pukulan: Frontiers in Sports and Active Living, 2024 (fspor.2024.1441470); Dinu dan Louis, 2020 (PMC7739747); Gatt dan rekan, 2021.
- Tendangan putar: PMC5571909, membandingkan Muay Thai, karate, dan taekwondo.
