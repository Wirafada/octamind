#!/bin/sh
# Menyalin halaman ke dalam aplikasi Android. Halamannya sama dengan versi laptop.
set -e
cd "$(dirname "$0")"
T=app/src/main/assets
mkdir -p "$T"
cp aset/* "$T/"
for f in kamus bahasa urung dua tugas tugashal poin goal kalhal tanggal catat dana uang uangselaras waktu salat ide satu berkas kartu halaman halaman2 kerja kerjahal olah jurus tubuh busana raga olahhal naskah museum tokoh tulis musik putar prodigi sinkron perintah kubus; do cp "../web/$f.js" "$T/"; done
cp ../web/asli.tsv ../web/geist.woff2 ../web/geist-lisensi.txt "$T/"
