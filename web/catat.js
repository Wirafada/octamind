// Menyelaraskan catatan dengan database Notion bernama Catatan Octa. Dipakai aplikasi laptop dan halaman web.
// Notion menjadi pusat. Tidak ada yang dihapus di Notion: catatan yang dihapus di sini hanya dicentang Arsip.
(function () {
  const norm = (t) => String(t === undefined || t === null ? '' : t).replace(/\r/g, '').split('\n').map((x) => x.replace(/[ \t\u00a0]+/g, ' ').trim()).join('\n').trim(), judul = (t) => (norm(t).split('\n').find(Boolean) || 'Catatan').slice(0, 80), sama = (a, b) => norm(a) === norm(b), kunci = (i) => String(i || '').replace(/^.*[/-](?=[0-9a-f]{32}(\?|$))/i, '').replace(/\?.*$/, '').replace(/-/g, '').toLowerCase();
  // Teks biasa ke tulisan yang aman untuk Notion, dan sebaliknya.
  const keNotion = (t) => String(t).replace(/&/g, '&amp;').replace(/[\\*_`~[\]$<>]/g, '\\$&');
  function dariNotion(t) { t = String(t || ''); let o = '', i = 0; while (i < t.length) { const c = t[i]; if (c === '\\' && i + 1 < t.length) { o += t[i + 1]; i += 2; continue; } const s = t.slice(i); let m; if (c === '<' && (m = s.match(/^<br\s*\/?>/i))) { o += '\n'; i += m[0].length; continue; } if (c === '<' && (m = s.match(/^<\/?[a-z][a-z-]*(\s[^<>]*)?>/i))) { i += m[0].length; continue; } if (c === '[' && (m = s.match(/^\[((?:\\.|[^\]\\])*)\]\(([^()\s]*(?:\([^()\s]*\)[^()\s]*)*)\)/))) { const a = dariNotion(m[1]); o += a === m[2] || !m[2] ? a : a + ' (' + m[2] + ')'; i += m[0].length; continue; } if (c === '&' && (m = s.match(/^&(amp|lt|gt|quot|#39);/))) { o += { amp: '&', lt: '<', gt: '>', quot: '"', '#39': "'" }[m[1]]; i += m[0].length; continue; } o += c; i++; } return o; }
  const isiBaris = (isi, jdl) => (norm(isi) ? isi : jdl || '');
  // api: semua() -> {R:[{i,kode,teks,arsip,t}], penuh}, buat(teks,kode) -> i, ubah(i,teks,hidupkan), arsip(i), hilang(i) -> true kalau pasti dibuang di Notion.
  // gudang: daftar(), tulis(catatan), buang(id), antre() -> [i], beres(i), boleh(catatan) -> boleh dikirim sekarang, luar -> versi luar yang dipakai kalau bentrok.
  async function jalan(api, G, baru) { const awal = new Set(G.daftar().map((x) => kunci(x.nt)).filter(Boolean)), { R: R0, penuh } = await api.semua(), R = R0.filter((r) => !/^__/.test(r.kode || '')), M = new Map(R.map((r) => [kunci(r.i), r])), K = new Map(R.filter((r) => r.kode).map((r) => [r.kode, r])), cari = (id) => G.daftar().find((x) => x.id === id), lewat = new Set(); let kirim = 0;
    for (const i of [...G.antre()]) { const r = M.get(kunci(i)); lewat.add(kunci(i)); if (r && !r.arsip) await api.arsip(r.i); if (r || penuh) G.beres(i); }
    for (const { id } of [...G.daftar()]) { let x = cari(id); if (!x || x.lokal || !norm(x.i)) continue; let r = x.nt ? M.get(kunci(x.nt)) : K.get(id);
      if (r && lewat.has(kunci(r.i))) continue; if (!x.nt && r) { x = { ...x, nt: r.i, sl: r.teks }; G.tulis(x); }
      if (x.nt && !r) { if (!penuh) continue; const h = await api.hilang(x.nt); x = cari(id); if (!x) continue; const { nt, sl, ...sisa } = x; if (!h) G.tulis({ ...sisa, lokal: true }); else if (sama(x.i, sl)) G.buang(id); else G.tulis({ ...sisa, id: baru() }); if (h && !sama(x.i, sl)) G.buang(id); continue; }
      if (!x.nt) { if (kirim >= (G.maks || 10) || !G.boleh(x)) continue; kirim++; const t = x.i, i = await api.buat(t, id); lewat.add(kunci(i)); x = cari(id); if (x) G.tulis({ ...x, nt: i, sl: t }); else await api.arsip(i); continue; }
      const L = !sama(x.i, x.sl), N = !sama(r.teks, x.sl);
      if (r.arsip && !L) { G.buang(id); continue; }
      if (L && sama(x.i, r.teks) && !r.arsip) { G.tulis({ ...x, sl: r.teks }); continue; }
      if (L && !G.boleh(x)) continue;
      if (L && N && G.luar) { G.tulis({ ...x, i: r.teks, sl: r.teks }); continue; }
      if (L && N) { G.tulis({ ...x, i: r.teks, sl: r.teks }); const { nt, sl, ...sisa } = x; G.tulis({ ...sisa, id: cari(id + '-k') ? baru() : id + '-k' }); continue; }
      if (L) { const t = x.i; await api.ubah(r.i, t, r.arsip); x = cari(id); if (x) G.tulis({ ...x, sl: t }); continue; }
      if (N) G.tulis({ ...x, i: r.teks, sl: r.teks }); }
    const punya = new Set(G.daftar().map((x) => kunci(x.nt)).filter(Boolean)), ada = new Set(G.daftar().map((x) => x.id));
    for (const r of R) { const k = kunci(r.i); if (r.arsip || !norm(r.teks) || punya.has(k) || awal.has(k) || lewat.has(k) || (r.kode && ada.has(r.kode)) || G.antre().some((i) => kunci(i) === k)) continue; G.tulis({ id: 'nt-' + k, i: r.teks, sl: r.teks, nt: r.i, t: r.t || 0 }); }
    return G.daftar().filter((x) => x.nt).length; }
  const o = { norm, judul, keNotion, dariNotion, isiBaris, kunci, jalan }; if (typeof module !== 'undefined') module.exports = o; else window.CATAT = o;
})();
