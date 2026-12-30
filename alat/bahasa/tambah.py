#!/usr/bin/env python3
"""Menambah terjemahan ke web/kamus.js, atau ke web/asli.tsv dengan --asli.

Berkas masukan: satu baris satu terjemahan, "Indonesia<TAB>Inggris".
{0}, {1}, dan seterusnya adalah bagian yang berubah-ubah, dan harus sama di kedua sisi.
  python3 alat/bahasa/tambah.py baru.tsv
  python3 alat/bahasa/tambah.py --cek
"""
import json, os, re, sys
AKAR = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'web')
KEPALA = '// Bahasa Indonesia ke Inggris. {0}, {1}, dan seterusnya adalah bagian yang berubah-ubah.\nconst KAMUS = {\n'
EKOR = "\n};\nif (typeof module !== 'undefined') module.exports = KAMUS;\n"
def baca(p):
    t = open(p, encoding='utf-8').read(); return json.loads(t[t.index('{\n'):t.rindex('\n};') + 2])
def tsv(p): return [l.split('\t', 1) for l in open(p, encoding='utf-8').read().split('\n') if '\t' in l]
def lubang(t): return set(re.findall(r'\{\d\}', t))
kamus = os.path.join(AKAR, 'kamus.js'); asli = os.path.join(AKAR, 'asli.tsv'); K = baca(kamus)
def tulis(K): return KEPALA + ',\n'.join(json.dumps(k, ensure_ascii=False) + ': ' + json.dumps(K[k], ensure_ascii=False) for k in K) + EKOR
arg = [a for a in sys.argv[1:] if not a.startswith('--')]
salah = [k for k in K if lubang(k) != lubang(K[k])]
if '--cek' in sys.argv or not arg:
    print(len(K), 'terjemahan', '' if not salah else 'BEDA LUBANG: ' + ' | '.join(salah)); sys.exit(bool(salah) or tulis(K) != open(kamus, encoding='utf-8').read())
baru = tsv(arg[0]); buruk = [a for a, b in baru if lubang(a) != lubang(b)]
if buruk: sys.exit('Lubang tidak sama: ' + ' | '.join(buruk))
if '--asli' in sys.argv:
    A = dict(tsv(asli)); A.update({a: b for a, b in baru if a != b}); open(asli, 'w', encoding='utf-8').write('\n'.join(a + '\t' + b for a, b in A.items()) + '\n')
for a, b in baru: K[a.replace('\\n', '\n')] = b.replace('\\n', '\n')
open(kamus, 'w', encoding='utf-8').write(tulis(K)); print(len(baru), 'ditambah, jumlah sekarang', len(K))
