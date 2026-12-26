// Format naskah: dibaca, diubah menjadi teks polos, dan potongan awalnya.
const N = require('../web/naskah.js'); let n = 0; const c = (k, a, b) => { if (JSON.stringify(a) !== JSON.stringify(b)) { console.log('GAGAL ' + k, JSON.stringify(a)); process.exitCode = 1; } else n++; };
c('tebal miring', N.sebaris('a **b *c*** d'), [{ t: 'a ' }, { b: true, t: 'b ' }, { b: true, i: true, t: 'c' }, { t: ' d' }]);
c('tautan', N.sebaris('[situs](https://a.b) x'), [{ a: 'https://a.b', t: 'situs' }, { t: ' x' }]); c('tautan jahat', N.sebaris('[x](javascript:alert)').map((q) => q.a), [undefined]);
c('bintang tunggal', N.sebaris('2 * 3 = 6'), [{ t: '2 * 3 = 6' }]); c('lolos', N.sebaris('\\*a\\*'), [{ t: '*a*' }]);
c('blok', N.blok('# J\n\nsatu\ndua\n\n- a\n- b\n\n1. x\n\n- [x] ok\n- [ ] no\n\n> kut\n> dua\n\n---\n![ket](g:k1)').map((b) => b.j), ['h1', 'p', 'ul', 'ol', 'cek', 'kut', 'hr', 'gbr']);
for (const t of ['- bukan daftar\n1. bukan nomor\n# bukan judul\n> bukan kutipan\n--- \na*b*c_d_ [x](https://a.b)', 'Baris satu\nBaris dua\n\nBait dua']) c('polos kembali', N.polos(N.dariPolos(t)).replace(/ $/gm, ''), t.replace(/ $/gm, ''));
c('kata', N.kata('**Halo** dunia, 3 kali. Orang-orang'), 5); c('awal', N.awal('aaa\n\nbbb\n\nccc', 7), 'aaa\n\nbbb'); c('awal utuh', N.awal('pendek', 70), 'pendek'); c('awal panjang', N.awal('kata '.repeat(100), 50).length < 80, true); c('gambar', N.gambarDi('a\n![x](g:k1)\n![y](g:k-2)'), ['k1', 'k-2']);
console.log(n + ' naskah lulus');
