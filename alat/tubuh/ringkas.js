// Meringkas tubuh untuk halaman. Dipanggil oleh tulis.py: node ringkas.js masukan.json keluaran.js
// Tubuhnya dihaluskan satu kali di sini, lalu segitiga yang tidak menambah bentuk dibuang. Arah cahaya tiap titik tetap dari tubuh yang halus, jadi garis ototnya tidak hilang.
// Yang disimpan hanya separuh kanan. web/raga.js mencerminkannya. Perlu: npm i meshoptimizer (hanya untuk membuat berkas, bukan untuk halaman).
const fs = require('fs'), path = require('path');
const HALUS = Number(process.env.HALUS || 14000), KASAR = Number(process.env.KASAR || 3600); // segitiga untuk separuh badan
const buka64 = (s, T) => { const b = Buffer.from(s, 'base64'); return new T(b.buffer.slice(b.byteOffset, b.byteOffset + b.length)); };

// ---- satu kali Catmull-Clark, urutannya sama dengan bagi() di tulis.py.
function halus(t) {
  const n = t.n, Q = buka64(t.q, Uint16Array), p0 = buka64(t.p, Int16Array), nq = Q.length / 4, P = new Float32Array(p0.length), F = new Float32Array(p0.length);
  for (let i = 0; i < p0.length; i++) P[i] = F[i] = p0[i] / 400;
  { const jf = buka64(t.jf, Uint16Array), f = buka64(t.f, Int16Array); for (let i = 0; i < jf.length; i++) for (let a = 0; a < 3; a++) F[jf[i] * 3 + a] = f[i * 3 + a] / 400; }
  const E = new Map(), ea = [], ef = [], qe = new Int32Array(nq * 4);
  for (let i = 0; i < nq; i++) for (let a = 0; a < 4; a++) { const x = Q[i * 4 + a], y = Q[i * 4 + (a + 1) % 4], k = Math.min(x, y) * 65536 + Math.max(x, y); let e = E.get(k); if (e === undefined) { e = ea.length / 2; E.set(k, e); ea.push(Math.min(x, y), Math.max(x, y)); ef.push(-1, -1, 0); } qe[i * 4 + a] = e; const c = ef[e * 3 + 2]++; if (c < 2) ef[e * 3 + c] = i; }
  const m = ea.length / 2, N = n + m + nq, val = new Uint8Array(n), ev = new Uint8Array(n), tepi = new Uint8Array(n);
  for (let i = 0; i < Q.length; i++) val[Q[i]]++;
  for (let e = 0; e < m; e++) for (const v of [ea[e * 2], ea[e * 2 + 1]]) { ev[v]++; if (ef[e * 3 + 2] !== 2) tepi[v] = 1; }
  const bagi = (A) => { const O = new Float32Array(N * 3), Fs = new Float32Array(n * 3), Rs = new Float32Array(n * 3);
    for (let i = 0; i < nq; i++) for (let a = 0; a < 3; a++) { const v = (A[Q[i * 4] * 3 + a] + A[Q[i * 4 + 1] * 3 + a] + A[Q[i * 4 + 2] * 3 + a] + A[Q[i * 4 + 3] * 3 + a]) / 4; O[(n + m + i) * 3 + a] = v; for (let c = 0; c < 4; c++) Fs[Q[i * 4 + c] * 3 + a] += v; }
    for (let e = 0; e < m; e++) for (let a = 0; a < 3; a++) { const x = ea[e * 2], y = ea[e * 2 + 1], v = (A[x * 3 + a] + A[y * 3 + a]) / 2; Rs[x * 3 + a] += v; Rs[y * 3 + a] += v; O[(n + e) * 3 + a] = ef[e * 3 + 2] === 2 ? (v + (O[(n + m + ef[e * 3]) * 3 + a] + O[(n + m + ef[e * 3 + 1]) * 3 + a]) / 2) / 2 : v; }
    for (let i = 0; i < n; i++) for (let a = 0; a < 3; a++) O[i * 3 + a] = tepi[i] ? A[i * 3 + a] : (Fs[i * 3 + a] / val[i] + 2 * Rs[i * 3 + a] / ev[i] + (val[i] - 3) * A[i * 3 + a]) / val[i];
    return O; };
  const QX = new Uint32Array(nq * 16); for (let i = 0, k = 0; i < nq; i++) for (let a = 0; a < 4; a++) for (const v of [Q[i * 4 + a], n + qe[i * 4 + a], n + m + i, n + qe[i * 4 + (a + 3) % 4]]) QX[k++] = v;
  const normal = (A) => { const O = new Float32Array(N * 3); for (let i = 0; i < QX.length; i += 4) { const a = QX[i] * 3, b = QX[i + 1] * 3, c = QX[i + 2] * 3, d = QX[i + 3] * 3, x = A[c] - A[a], y = A[c + 1] - A[a + 1], z = A[c + 2] - A[a + 2], u = A[d] - A[b], v = A[d + 1] - A[b + 1], w = A[d + 2] - A[b + 2], nx = y * w - z * v, ny = z * u - x * w, nz = x * v - y * u; for (const s of [a, b, c, d]) { O[s] += nx; O[s + 1] += ny; O[s + 2] += nz; } } for (let i = 0; i < O.length; i += 3) { const l = Math.hypot(O[i], O[i + 1], O[i + 2]) || 1; O[i] /= l; O[i + 1] /= l; O[i + 2] /= l; } return O; };
  const X = bagi(P), Y = bagi(F), D = buka64(t.d, Int8Array), n0 = normal(X), n1 = normal(Y);
  for (let i = 0; i < N; i++) for (let a = 0; a < 3; a++) { X[i * 3 + a] += n0[i * 3 + a] * D[i] / 127; Y[i * 3 + a] += n1[i * 3 + a] * D[i] / 127; }
  const nx = normal(X), ny = normal(Y);
  // Lekuk: dipakai untuk menggelapkan celah di antara otot.
  let cv = new Float32Array(N); { const S = new Float32Array(N * 3), c = new Uint8Array(N), l = new Float32Array(N); for (let i = 0; i < QX.length; i += 4) for (let a = 0; a < 4; a++) { const u = QX[i + a], v = QX[i + (a + 1) % 4]; let d = 0; for (let b = 0; b < 3; b++) { const e = X[v * 3 + b] - X[u * 3 + b]; S[u * 3 + b] += e; S[v * 3 + b] -= e; d += e * e; } d = Math.sqrt(d); l[u] += d; l[v] += d; c[u]++; c[v]++; } for (let i = 0; i < N; i++) cv[i] = (S[i * 3] * nx[i * 3] + S[i * 3 + 1] * nx[i * 3 + 1] + S[i * 3 + 2] * nx[i * 3 + 2]) / (l[i] || 1); for (let r = 0; r < 3; r++) { const s = new Float32Array(N); c.fill(0); for (let i = 0; i < QX.length; i += 4) for (let a = 0; a < 4; a++) { const u = QX[i + a], v = QX[i + (a + 1) % 4]; s[u] += cv[v]; s[v] += cv[u]; c[u]++; c[v]++; } for (let i = 0; i < N; i++) s[i] = 0.4 * cv[i] + 0.6 * s[i] / (c[i] || 1); cv = s; } }
  // Bobot tulang, otot, dan warna sendi: rata-rata dari titik asalnya.
  const asal = (i) => (i < n ? [i] : i < n + m ? [ea[(i - n) * 2], ea[(i - n) * 2 + 1]] : [0, 1, 2, 3].map((a) => Q[(i - n - m) * 4 + a])), bi0 = buka64(t.bi, Uint8Array), bw0 = buka64(t.bw, Uint8Array), M = buka64(t.m, Uint8Array), sd0 = buka64(t.sd, Uint8Array);
  const TB = [], OB = [], sd = new Float32Array(N), tambah = (o, k, v) => { if (v) o.set(k, (o.get(k) || 0) + v); };
  for (let i = 0; i < N; i++) { const b = new Map(), o = new Map(), L = asal(i); for (const v of L) { let s = 0; for (let a = 0; a < 4; a++) s += bw0[v * 4 + a]; for (let a = 0; a < 4; a++) tambah(b, bi0[v * 4 + a], bw0[v * 4 + a] / s / L.length); const w = M[v * 3 + 2] / 255; tambah(o, M[v * 3], (1 - w) / L.length); tambah(o, M[v * 3 + 1], w / L.length); sd[i] += sd0[v] / 255 / L.length; } TB.push(b); OB.push(o); }
  return { N, nq, Q, QX, X, Y, nx, ny, cv, sd, TB, OB };
}

// ---- bagian kepala yang tidak pernah terlihat dari luar (rongga mulut, belakang mata).
function tersembunyi(B, idH) {
  const { Q, X, TB } = B, H = [], T = []; for (let i = 0; i < B.nq; i++) { const v = [0, 1, 2, 3].map((a) => Q[i * 4 + a]); if (v.every((x) => X[x * 3 + 1] > 38)) { T.push([v[0], v[1], v[2]], [v[0], v[2], v[3]]); if (v.every((x) => (TB[x].get(idH) || 0) > 0.9) && v.every((x) => X[x * 3 + 2] >= -0.01)) H.push([i, v]); } }
  const P = (i) => [X[i * 3], X[i * 3 + 1], X[i * 3 + 2]], tri = T.map(([a, b, c]) => { const A = P(a), p = P(b), q = P(c); return [...A, p[0] - A[0], p[1] - A[1], p[2] - A[2], q[0] - A[0], q[1] - A[1], q[2] - A[2]]; }), D = []; for (let i = 0; i < 90; i++) { const y = 1 - 2 * (i + 0.5) / 90, r = Math.sqrt(1 - y * y), a = i * 2.39996; D.push([Math.cos(a) * r, y, Math.sin(a) * r]); }
  const kena = (o, d) => { for (const t of tri) { const px = d[1] * t[8] - d[2] * t[7], py = d[2] * t[6] - d[0] * t[8], pz = d[0] * t[7] - d[1] * t[6], det = t[3] * px + t[4] * py + t[5] * pz; if (Math.abs(det) < 1e-9) continue; const f = 1 / det, x = o[0] - t[0], y = o[1] - t[1], z = o[2] - t[2], u = f * (x * px + y * py + z * pz); if (u < 0 || u > 1) continue; const qx = y * t[5] - z * t[4], qy = z * t[3] - x * t[5], qz = x * t[4] - y * t[3], v = f * (d[0] * qx + d[1] * qy + d[2] * qz); if (v < 0 || u + v > 1) continue; if (f * (t[6] * qx + t[7] * qy + t[8] * qz) > 0.02) return true; } return false; };
  const gelap = new Set(); for (const [i, v] of H) { const c = [0, 1, 2].map((a) => v.reduce((s, x) => s + X[x * 3 + a], 0) / 4), nn = [0, 1, 2].map((a) => v.reduce((s, x) => s + B.nx[x * 3 + a], 0) / 4), o = c.map((x, a) => x + nn[a] * 0.03); let lihat = false; for (const d of D) if (d[0] * nn[0] + d[1] * nn[1] + d[2] * nn[2] > 0.02 && !kena(o, d)) { lihat = true; break; } if (!lihat) gelap.add(i); }
  // Sisakan dua lapis di tepi yang terlihat, supaya bibir dan kelopak mata tidak berlubang.
  for (let r = 0; r < 2; r++) { const tp = new Set(); for (const [i, v] of H) if (!gelap.has(i)) v.forEach((x) => tp.add(x)); for (const [i, v] of H) if (gelap.has(i) && v.some((x) => tp.has(x))) gelap.delete(i); }
  return gelap;
}

(async () => {
  const S = await import(require.resolve('meshoptimizer', { paths: [process.cwd(), __dirname, process.env.NODE_PATH || '.'] })), { MeshoptSimplifier: MS, MeshoptEncoder: ME } = S; await MS.ready; await ME.ready;
  const t = JSON.parse(fs.readFileSync(process.argv[2], 'utf8')), B = halus(t), { N, X, Y, nx, ny } = B, idH = t.TL.indexOf('H'), gelap = tersembunyi(B, idH);
  // Separuh kanan. Titik tengah ditaruh tepat di z = 0.
  const I0 = []; for (let i = 0; i < B.nq; i++) { if (gelap.has(i)) continue; for (let a = 0; a < 4; a++) { const q = [0, 1, 2, 3].map((c) => B.QX[i * 16 + a * 4 + c]); if (q.every((v) => X[v * 3 + 2] > -0.01)) I0.push(q[0], q[1], q[2], q[0], q[2], q[3]); } }
  for (let i = 0; i < N; i++) if (Math.abs(X[i * 3 + 2]) < 0.01) { X[i * 3 + 2] = Y[i * 3 + 2] = 0; for (const A of [nx, ny]) { A[i * 3 + 2] = 0; const l = Math.hypot(A[i * 3], A[i * 3 + 1]) || 1; A[i * 3] /= l; A[i * 3 + 1] /= l; } }
  const [cel, kaki] = t.celana, R = t.R, ax = [0, 1, 2].map((a) => R.l[a] - R.p[a]), LT = Math.hypot(...ax), celana = (i) => { const x = X[i * 3], y = X[i * 3 + 1], z = X[i * 3 + 2], u = ((x - R.p[0]) * ax[0] + (y - R.p[1]) * ax[1] + (z - R.p[2]) * ax[2]) / LT; return Math.min(cel - (y - x * 0.1), kaki * LT - u); };
  // Yang dijaga saat meringkas: bentuk, arah cahaya, kepalan, lekuk, sendi, batas otot, tepi celana, dan bobot sendi yang menekuk.
  const HB = ['hS', 'hE', 'hW', 'hH', 'hK', 'hA', 'S', 'D', 'T', 'NK'].map((b) => t.TL.indexOf(b === 'NK' ? b : b + 'R')), OT = [...Array(15).keys()].map((i) => i + 1).filter((i) => i !== 1), KA = 3 + 3 + 1 + 1 + 1 + HB.length + 13, A = new Float32Array(N * KA), W = [0.6, 0.6, 0.6, 0.35, 0.35, 0.35, 1.6, 0.35, 0.05, ...HB.map(() => 0.12), ...Array(13).fill(0.1)];
  for (let i = 0; i < N; i++) { let k = i * KA; for (let a = 0; a < 3; a++) A[k++] = nx[i * 3 + a]; for (let a = 0; a < 3; a++) A[k++] = (Y[i * 3 + a] - X[i * 3 + a]) * 0.05; A[k++] = B.cv[i]; A[k++] = B.sd[i]; A[k++] = Math.max(-1, Math.min(1, celana(i))); for (const b of HB) A[k++] = B.TB[i].get(b) || 0; for (let a = 0; a < 13; a++) A[k++] = (B.OB[i].get(OT[a]) || 0) + (a === 12 ? B.OB[i].get(OT[13]) || 0 : 0); }
  const ringkas = (I, n) => MS.simplifyWithAttributes(I, X, 3, A, KA, W, null, n * 3, 1, []);
  let [L0, g0] = ringkas(new Uint32Array(I0), HALUS), [L1, g1] = ringkas(L0, KASAR); console.log('separuh', I0.length / 3, '->', L0.length / 3, 'dan', L1.length / 3, 'segitiga; geser', g0.toFixed(4), g1.toFixed(4), '; tersembunyi', gelap.size * 4);
  // Urutan yang ramah kartu grafis, lalu penomoran ulang.
  const [peta, V] = ME.reorderMesh(L0, true, false), asal = new Uint32Array(V); for (let i = 0; i < N; i++) if (peta[i] !== 0xffffffff) asal[peta[i]] = i; L1 = L1.map((v) => peta[v]); ME.reorderMesh(L1.slice(), true, false);
  { const c = new Map([...new Set(L1)].map((v, i) => [v, i])), r = [...c.keys()], u = L1.map((v) => c.get(v)), [q] = ME.reorderMesh(u, true, false), k = []; q.forEach((x, i) => { if (x !== 0xffffffff) k[x] = r[i]; }); L1 = u.map((v) => k[v]); }
  // ---- menulis: satu deret angka kecil. Letak titik baru ditebak dari segitiga sebelahnya, yang disimpan hanya selisihnya.
  const o = [], vr = (v) => { while (v > 127) { o.push(v & 127 | 128); v >>>= 7; } o.push(v); }, zz = (v) => vr(v < 0 ? -v * 2 - 1 : v * 2), SK = 200, NK = 255, p = new Int32Array(V * 3), nn = new Int32Array(V * 3); for (let i = 0; i < V; i++) for (let a = 0; a < 3; a++) { p[i * 3 + a] = Math.round(X[asal[i] * 3 + a] * SK); nn[i * 3 + a] = Math.round(nx[asal[i] * 3 + a] * NK); }
  const segitiga = (I, isi) => { const F = []; let baru = 0, akhir = 0; for (let k = 0; k < I.length; k += 3) { const T = [I[k], I[k + 1], I[k + 2]]; let e = -1, r = 0; for (let f = 0; f < F.length && e < 0; f++) for (let s = 0; s < 3; s++) if (F[f][0] === T[s] && F[f][1] === T[(s + 1) % 3]) { e = f; r = s; break; } const [a, b, c] = [T[r], T[(r + 1) % 3], T[(r + 2) % 3]], tulisV = (v, tebak) => { if (isi) { if (v === baru) { baru++; isi(v, tebak); } } else akhir = v; };
      if (e >= 0) { const d = isi ? baru - c : c - akhir, u = isi ? d : d < 0 ? -d * 2 - 1 : d * 2; o.push(e << 4 | Math.min(u, 15)); if (u >= 15) vr(u - 15); tulisV(c, [a, b, F[e][2]]); } else { o.push(255); for (const v of [a, b, c]) { if (isi) vr(baru - v); else zz(v - akhir); tulisV(v, null); } }
      F.unshift([b, a, c], [c, b, a], [a, c, b]); if (e >= 0) F.splice(3 + e, 1); F.length = Math.min(F.length, 15); } };
  let lalu = 0; segitiga(L0, (v, t3) => { for (const [q, s] of [[p, 1], [nn, 0]]) for (let a = 0; a < 3; a++) zz(q[v * 3 + a] - (!t3 ? (v ? q[lalu * 3 + a] : 0) : s ? q[t3[0] * 3 + a] + q[t3[1] * 3 + a] - q[t3[2] * 3 + a] : (q[t3[0] * 3 + a] + q[t3[1] * 3 + a]) >> 1)); lalu = v; }); const z0 = o.length; segitiga(L1); const z1 = o.length;
  // Daftar pasangan tulang dan otot, lalu bobotnya.
  const daftar = (ambil, maks) => { const D = new Map(), L = []; for (let i = 0; i < V; i++) { let q = [...ambil(asal[i])].sort((a, b) => b[1] - a[1]).slice(0, maks).filter((x) => x[1] > 0.004); const s = q.reduce((a, x) => a + x[1], 0); q = q.map(([k, w]) => [k, w / s]).sort((a, b) => a[0] - b[0]); const k = q.map((x) => x[0]).join(); if (!D.has(k)) D.set(k, D.size); vr(D.get(k)); for (const x of q.slice(0, -1)) o.push(Math.round(x[1] * 255)); } return [...D.keys()].map((k) => k.split(',').map(Number)); };
  const bt = daftar((i) => B.TB[i], 4), ot = daftar((i) => B.OB[i], 3); for (let i = 0; i < V; i++) o.push(Math.round(B.sd[asal[i]] * 255)); for (let i = 0; i < V; i++) o.push(Math.max(0, Math.min(255, Math.round((B.cv[asal[i]] + 0.05) / 0.22 * 255))));
  // Kepalan: hanya titik yang berpindah.
  let kp = 0, l = 0; const z2 = o.length, G = []; for (let i = 0; i < V; i++) { const j = asal[i]; if ([0, 1, 2].some((a) => Math.abs(Y[j * 3 + a] - X[j * 3 + a]) > 0.004 || Math.abs(ny[j * 3 + a] - nx[j * 3 + a]) > 0.01)) G.push(i); } for (const i of G) { vr(i - l); l = i; kp++; for (let a = 0; a < 3; a++) zz(Math.round(Y[asal[i] * 3 + a] * SK) - p[i * 3 + a]); for (let a = 0; a < 3; a++) zz(Math.round(ny[asal[i] * 3 + a] * NK) - nn[i * 3 + a]); }
  console.log('titik', V, 'kepalan', kp, '; byte: jaring', z0, 'kasar', z1 - z0, 'bobot', z2 - z1, 'kepalan', o.length - z2);
  const d = { n: V, s: [L0.length / 3, L1.length / 3], g: kp, bt, ot, TL: t.TL, leher: t.leher, R: t.R, L: t.L, celana: t.celana, d: Buffer.from(o).toString('base64') };
  const s = '// Tubuh manekin. Dibuat oleh alat/tubuh dari model dasar MakeHuman (lisensi CC0), lalu diolah untuk Octa. Jangan diubah langsung.\nconst TUBUH = ' + JSON.stringify(d) + ";\nif (typeof module === 'object') module.exports = TUBUH;\n"; fs.writeFileSync(process.argv[3], s); console.log(path.basename(process.argv[3]), s.length);
})();
