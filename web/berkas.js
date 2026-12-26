// Berkas besar (gambar galeri dan teks buku) disimpan terpisah dari data utama: di IndexedDB, atau di penyimpanan Octa untuk web.
(function () {
  if (window.BERKAS) return; let P = null; const db = () => (P = P || new Promise((ok, no) => { const r = indexedDB.open('octa-berkas', 1); r.onupgradeneeded = () => r.result.createObjectStore('b'); r.onsuccess = () => ok(r.result); r.onerror = () => no(r.error); })), T = async (m, f) => { const d = await db(); return new Promise((ok, no) => { const t = d.transaction('b', m), r = f(t.objectStore('b')); t.oncomplete = () => ok(r.result); t.onerror = t.onabort = () => no(t.error); }); };
  window.BERKAS = { ambil: (k) => T('readonly', (o) => o.get(k)), simpan: (k, v) => T('readwrite', (o) => o.put(v, k)), hapus: (k) => T('readwrite', (o) => o.delete(k)) };
})();
