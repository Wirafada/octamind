// Bahasa: kamusnya utuh, polanya benar, dan tulisan pengguna tidak ikut diterjemahkan.
const fs = require('fs'), A = require('assert'); global.KAMUS = require('../web/kamus.js'); const B = require('../web/bahasa.js'); let n = 0; const sama = (a, b, bebas) => { A.strictEqual(B.T(a, !!bebas), b); n++; };
for (const k in KAMUS) { const p = (t) => [...new Set(t.match(/\{\d\}/g) || [])].sort().join(); A.strictEqual(p(k), p(KAMUS[k]), k); A.ok(KAMUS[k].trim(), k); A.ok(!/—/.test(KAMUS[k]), k); } n++;
for (const b of fs.readFileSync(__dirname + '/../web/asli.tsv', 'utf8').split('\n')) if (b) { const [k, e] = b.split('\t'); A.ok(k && e, b); } n++;
sama('Sabtu, 26 Desember 2026', 'Saturday, 26 December 2026'); sama('3j 41m', '3h 41m'); sama('07.00 sampai 08.40', '07:00 to 08:40'); sama('Rp1.250.000', 'Rp1,250,000'); sama('1 hari lagi', '1 day to go'); sama('2.503 hari 4 jam lagi', '2,503 days 4 hours to go'); sama('Versi 0.24.0', 'Version 0.24.0', true); sama('3 jam 41 menit', '3 hours 41 minutes'); sama('12,5%', '12.5%'); sama('Subuh 03.59', 'Fajr 03:59'); sama('Kuliah 23 persen, Hiburan 15 persen', 'College 23 percent, Entertainment 15 percent');
sama('Buka YouTube', 'Open YouTube', true); sama('Hapus Puisi hujan', 'Delete Puisi hujan', true);
for (const t of ['Kirim surat ke dosen', 'Buka puasa bersama', 'Dan kalau pagi datang lebih dulu', 'Rapat dengan panitia, bawa berkas', '0.24.0']) sama(t, t);
console.log(n + ' lulus');
