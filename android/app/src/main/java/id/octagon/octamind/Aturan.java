package id.octagon.octamind;

import java.util.Calendar;
import java.util.Iterator;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Aturan penahan. Isinya sama dengan kode/Jaga.cs di laptop. s: data halaman, m: data milik aplikasi (sesi, pakai, catur, izin, selesai). */
final class Aturan {
  static final class Tahan { String apa, jenis, judul, pesan; long sampai; Tahan(String a, String j, String t, String p, long s) { apa = a; jenis = j; judul = t; pesan = p; sampai = s; } }
  private Aturan() {}

  static Calendar kal(long t) { Calendar c = Calendar.getInstance(); c.setTimeInMillis(t); return c; }
  static String tgl(long t, int geser) { Calendar c = kal(t); c.add(Calendar.DATE, geser); return String.format(Locale.ROOT, "%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DATE)); }
  static JSONObject anak(JSONObject o, String k) { JSONObject x = o == null ? null : o.optJSONObject(k); return x == null ? new JSONObject() : x; }
  static JSONArray larik(JSONObject o, String k) { JSONArray x = o == null ? null : o.optJSONArray(k); return x == null ? new JSONArray() : x; }
  static boolean aktif(JSONObject o) { return o.optBoolean("aktif", true); }
  static void isi(JSONObject o, String k, Object v) { try { o.put(k, v); } catch (org.json.JSONException e) { throw new IllegalStateException(e); } }

  static JSONObject hari(JSONObject m, String t) { return anak(m, "pakai").optJSONObject(t); }
  static void pakai(JSONObject m, String jenis, double detik, long kini) {
    JSONObject p = anak(m, "pakai"); isi(m, "pakai", p); String t = tgl(kini, 0); JSONObject h = p.optJSONObject(t);
    if (h == null) { h = new JSONObject(); isi(p, t, h); String tua = tgl(kini, -60); for (Iterator<String> i = p.keys(); i.hasNext(); ) if (i.next().compareTo(tua) < 0) i.remove(); }
    isi(h, jenis, Math.round((h.optDouble(jenis, 0) + detik) * 10) / 10.0);
  }
  static double fokus(JSONObject s, JSONObject m, String t) {
    double n = 0; java.util.HashSet<String> id = new java.util.HashSet<>();
    for (JSONArray L : new JSONArray[] {larik(s, "waktu"), larik(m, "selesai")}) for (int i = 0; i < L.length(); i++) { JSONObject w = L.optJSONObject(i); if (w == null || !id.add(w.optString("id")) || w.optBoolean("hapus") || !"fokus".equals(w.optString("j", "fokus")) || !tgl(w.optLong("m"), 0).equals(t)) continue; n += w.optDouble("n", 0); }
    return n;
  }
  static boolean kena(JSONObject s, JSONObject m, long kini) { if (syaratCatur(s)) return false; JSONObject p = anak(s, "penalti"); long target = p.optLong("target", 60); return target > 0 && hari(m, tgl(kini, -1)) != null && fokus(s, m, tgl(kini, -1)) < target; }
  static double jatah(JSONObject s, JSONObject m, long kini) { if (syaratCatur(s)) return gratis(s, m, kini); JSONObject p = anak(s, "penalti"), h = hari(m, tgl(kini, 0)); return (kena(s, m, kini) ? 0 : p.optLong("awal", 30)) + fokus(s, m, tgl(kini, 0)) * p.optLong("per", 30) / 60.0 - (h == null ? 0 : h.optDouble("main", 0)) / 60; }

  // Satu jatah hiburan per hari, sama dengan kode/Jaga.cs: bonus awal, lalu saldo misi yang bisa dipakai paling banyak 20% dari menit belajar, lalu catur dan koin.
  static final int BLOK = 15;
  private static int batas(JSONObject o, String k, int b, int maks) { return (int) Math.max(0, Math.min(maks, o.optLong(k, b))); }
  static int gratisMenit(JSONObject y) { return batas(y, "gratis", 30, 60); }
  static int persen(JSONObject y) { return Math.max(5, batas(y, "batas", 20, 50)); }
  private static int bagian(JSONObject y, double menit) { return (int) Math.floor(menit * persen(y) / 100 + 0.01); }
  static final class Misi { String nama; int menit, hadiah, lanjut; Misi(String n, int m, int h, int l) { nama = n; menit = m; hadiah = h; lanjut = l; } }
  /** Selalu tiga misi, urutannya tetap. Menit nol berarti misinya dimatikan. */
  static Misi[] daftarMisi(JSONObject y) {
    Misi[] R = {new Misi("Jepang", 30, 30, 10), new Misi("Inggris", 30, 30, 10), new Misi("Menggambar", 60, 30, 15)}; JSONArray L = y.optJSONArray("misi");
    if (L != null) { for (int i = 0; i < 3 && i < L.length(); i++) { JSONObject x = L.optJSONObject(i); if (x == null) continue; Misi r = R[i]; String n = x.optString("nama").trim(); if (!n.isEmpty()) r.nama = n; r.menit = aktif(x) ? batas(x, "menit", r.menit, 180) : 0; r.hadiah = batas(x, "hadiah", r.hadiah, 180); r.lanjut = batas(x, "lanjut", r.lanjut, 30); } return R; }
    JSONObject b = y.optJSONObject("belajar"); if (b == null) return R; if (!aktif(b)) { for (Misi r : R) r.menit = 0; return R; } String n = b.optString("nama").trim(); if (!n.isEmpty()) R[0].nama = n; R[0].menit = batas(b, "menit", 30, 180); return R;
  }
  static String label(String n) { String r = n.toLowerCase(Locale.ROOT); return r.equals("inggris") ? "Speaking Inggris" : r.equals("menggambar") ? "Menggambar" : "Belajar bahasa " + n; }
  static boolean samaBelajar(String t, String nama) { t = t.toLowerCase(Locale.ROOT); nama = nama.toLowerCase(Locale.ROOT); if (t.contains(nama)) return true; String[] L = nama.equals("jepang") ? new String[] {"japan", "nihongo", "jlpt"} : nama.equals("inggris") ? new String[] {"english", "speaking", "ielts", "toefl"} : nama.equals("menggambar") ? new String[] {"gambar", "drawing", "sketsa", "sketch", "ilustrasi"} : new String[0]; for (String x : L) if (t.contains(x)) return true; return false; }
  /** Menit yang dipakai, menit tiap misi, dan semua menit fokus hari ini. */
  static final String[][] HARIAN = {{"gt", "gn"}, {"jt", "jn"}, {"jt2", "jn2"}, {"jt3", "jn3"}, {"ft", "fn"}, {"ct", "cn"}, {"pt", "pn"}, {"xt", "xn"}};
  private static double hariC(JSONObject m, String t, String n, String tgl) { JSONObject c = anak(m, "catur"); return c.optString(t).equals(tgl) ? c.optDouble(n, 0) : 0; }
  private interface Saring { int misi(String t, String b, String g); }
  private static int nomor(Misi[] M, String t) { for (int i = 0; i < M.length; i++) if (samaBelajar(t, M[i].nama)) return i; return -1; }
  /** Nomor misi untuk satu catatan fokus, atau -1. Namanya dilihat dulu, lalu bidangnya, lalu kartu galeri di kategorinya. */
  private static Saring saring(JSONObject s) {
    Misi[] M = daftarMisi(anak(s, "syarat")); java.util.Map<String, Integer> B = new java.util.HashMap<>(), K = new java.util.HashMap<>(); JSONArray L = larik(s, "bidang"); for (int i = 0; i < L.length(); i++) { JSONObject x = L.optJSONObject(i); int n = x == null ? -1 : nomor(M, x.optString("n")); if (n >= 0 && !B.containsKey(x.optString("id"))) B.put(x.optString("id"), n); }
    L = larik(s, "sistem"); for (int i = 0; i < L.length(); i++) { JSONObject x = L.optJSONObject(i); if (x == null || !"utang".equals(x.optString("c")) || x.optBoolean("hapus")) continue; int n = nomor(M, x.optString("n")); JSONArray G = larik(x, "kt"); if (n >= 0) for (int k = 0; k < G.length(); k++) if (!K.containsKey(G.optString(k))) K.put(G.optString(k), n); }
    return (t, b, g) -> { int i = nomor(M, t); if (i >= 0) return i; Integer x = B.get(b); if (x == null) x = K.get(g); return x == null ? -1 : x; };
  }
  /** Fokus untuk misi boleh berhenti kapan saja, karena misinya memang dicicil. Tandanya hilang kalau sesinya dipakai untuk hal lain. */
  static boolean luwes(JSONObject s, String nama, String bidang, String kartu) { if (!syaratCatur(s)) return false; int i = saring(s).misi(nama == null ? "" : nama, bidang == null ? "" : bidang, kartu == null ? "" : kartu); return i >= 0 && daftarMisi(anak(s, "syarat"))[i].menit > 0; }
  static void tandaiLuwes(JSONObject s, JSONObject m, boolean baru) { JSONObject k = m.optJSONObject("sesi"); if (k != null) isi(k, "luwes", (baru || k.optBoolean("luwes")) && luwes(s, k.optString("nama"), k.optString("bidang"), k.optString("kartu"))); }
  /** Menit fokus hari ini: tiga misi, lalu semuanya. */
  private static double[] belajarSini(JSONObject s, JSONObject m, String t) {
    Saring f = saring(s); java.util.Set<String> id = new java.util.HashSet<>(); double[] N = new double[4]; for (JSONArray W : new JSONArray[] {larik(s, "waktu"), larik(m, "selesai")}) for (int i = 0; i < W.length(); i++) { JSONObject w = W.optJSONObject(i); if (w == null || !id.add(w.optString("id")) || w.optBoolean("hapus") || !"fokus".equals(w.optString("j", "fokus")) || !tgl(w.optLong("m"), 0).equals(t)) continue; double n = w.optDouble("n", 0); N[3] += n; int k = f.misi(w.optString("t"), w.optString("b"), w.optString("g")); if (k >= 0) N[k] += n; } return N;
  }
  static final class Hitung { Misi[] M; double[] N; int kini = -1, saldo, boleh, kuota, ada, lebih; }
  static Hitung hitungan(JSONObject s, JSONObject m, long kini) {
    JSONObject y = anak(s, "syarat"); String t = tgl(kini, 0); Hitung h = new Hitung(); h.M = daftarMisi(y); h.N = belajarSini(s, m, t); for (int i = 0; i < 4; i++) h.N[i] = Math.max(h.N[i], hariC(m, HARIAN[i + 1][0], HARIAN[i + 1][1], t)); boolean ada = false;
    for (int i = 0; i < 3; i++) { if (h.M[i].menit == 0) continue; ada = true; if (h.N[i] + 0.01 < h.M[i].menit) { h.kini = i; break; } h.saldo += h.M[i].hadiah; }
    h.boleh = bagian(y, h.N[3]); if (!ada) h.saldo = h.boleh; else if (h.kini < 0) { double l = Math.max(0, h.N[3] - h.N[0] - h.N[1] - h.N[2]) * 10; for (int i = 0; i < 3; i++) l += Math.max(0, h.N[i] - h.M[i].menit) * h.M[i].lanjut; h.saldo += (int) Math.floor(l / 30 + 0.01); }
    h.kuota = gratisMenit(y) + Math.min(h.saldo, h.boleh); double q = hariC(m, "gt", "gn", t), x = hariC(m, "xt", "xn", t); JSONArray L = larik(m, "nonton"); for (int i = 0; i < L.length(); i++) { JSONObject w = L.optJSONObject(i); if (w == null || w.optLong("tutup") <= kini) continue; q += w.optLong("gratis"); x += w.optLong("menit") - w.optLong("gratis"); }
    h.ada = (int) Math.max(0, h.kuota - q); h.lebih = (int) Math.max(0, Math.floor(hariC(m, "ct", "cn", t) / BLOK) * BLOK + hariC(m, "pt", "pn", t) - x); return h;
  }
  /** Misi yang sedang ditunggu, atau null kalau semuanya selesai. */
  static Misi misiKini(JSONObject s, JSONObject m, long kini) { if (!syaratCatur(s)) return null; Hitung h = hitungan(s, m, kini); return h.kini < 0 ? null : h.M[h.kini]; }
  static double belajar(JSONObject s, JSONObject m, long kini) { Hitung h = hitungan(s, m, kini); return h.kini < 0 ? 0 : h.N[h.kini]; }
  static int sisaBelajar(JSONObject s, JSONObject m, long kini) { if (!syaratCatur(s)) return 0; Hitung h = hitungan(s, m, kini); return h.kini < 0 ? 0 : (int) Math.ceil(h.M[h.kini].menit - h.N[h.kini]); }
  static boolean sudah(JSONObject s, JSONObject m, long kini) { return misiKini(s, m, kini) == null; }
  static int gratis(JSONObject s, JSONObject m, long kini) { if (!syaratCatur(s)) return 0; Hitung h = hitungan(s, m, kini); return h.ada + h.lebih; }
  static boolean bisa(JSONObject s, JSONObject m, long kini) { return !syaratCatur(s) || gratis(s, m, kini) > 0; }
  private static boolean naik(JSONObject c, String t, String n, String tgl, double v) { int b = tgl.compareTo(c.optString(t)); if (b < 0 || v <= 0 || (b == 0 && v <= c.optDouble(n, 0))) return false; isi(c, t, tgl); isi(c, n, Math.min(1440, v)); return true; }
  static boolean catatBelajar(JSONObject s, JSONObject m, long kini) { String t = tgl(kini, 0); double[] N = belajarSini(s, m, t); boolean ubah = false; for (int i = 0; i < 4; i++) { String[] k = HARIAN[i + 1]; if (N[i] <= hariC(m, k[0], k[1], t)) continue; JSONObject c = anak(m, "catur"); isi(m, "catur", c); ubah |= naik(c, k[0], k[1], t, N[i]); } return ubah; }
  /** Benar kalau angka hari ini di a lebih baru daripada di b. */
  static boolean lebihHari(JSONObject a, JSONObject b) { for (String[] k : HARIAN) { int q = a.optString(k[0]).compareTo(b.optString(k[0])); if (q > 0 || (q == 0 && a.optDouble(k[1], 0) > b.optDouble(k[1], 0))) return true; } return false; }
  private static boolean gabungHari(JSONObject m, JSONObject r, long kini) { String esok = tgl(kini, 1); boolean ubah = false; for (String[] k : HARIAN) { String t = r.optString(k[0]); if (!t.matches("\\d{4}-\\d\\d-\\d\\d") || t.compareTo(esok) > 0) continue; JSONObject c = anak(m, "catur"); isi(m, "catur", c); ubah |= naik(c, k[0], k[1], t, r.optDouble(k[1], 0)); } return ubah; }
  static String duluBelajar(JSONObject s, JSONObject m, long kini) { Misi x = misiKini(s, m, kini); if (x == null) return ""; String l = label(x.nama); return Character.toLowerCase(l.charAt(0)) + l.substring(1) + " " + sisaBelajar(s, m, kini) + " menit lagi"; }
  /** Berapa menit lagi yang terbuka setelah belajar sekian menit lagi. */
  private static int tambah(JSONObject s, Hitung h, int menit) { return Math.max(0, Math.min(h.saldo + h.M[h.kini].hadiah, bagian(anak(s, "syarat"), h.N[3] + menit)) - Math.min(h.saldo, h.boleh)); }
  private static String berikut(JSONObject s, JSONObject m, long kini) { return !sudah(s, m, kini) ? duluBelajar(s, m, kini) : "belajar 50 menit lagi menambah " + bagian(anak(s, "syarat"), 50) + " menit"; }
  static String harga(JSONObject s, JSONObject m, String apa, int menit, long kini) { Hitung h = hitungan(s, m, kini); return "Sisa hari ini " + (h.ada + h.lebih) + " menit" + (menit > h.ada && h.lebih > 0 ? ", " + Math.min(menit - h.ada, h.lebih) + " menit dari catur atau koin" : ""); }
  static String habis(JSONObject s, JSONObject m, String apa, long kini) { if (!syaratCatur(s)) return "Istirahatkan matamu sebentar"; int g = gratis(s, m, kini); if (g > 0) return "Masih ada " + g + " menit untuk hari ini"; return "Jatah hari ini habis. Berikutnya, " + berikut(s, m, kini); }
  /** Angka harian dari laptop dan HP digabung. Yang lebih besar yang dipakai. */
  static boolean terimaTebus(JSONObject s, JSONObject m, JSONObject r, long kini) { return gabungHari(m, r, kini); }
  /** Catur satu banding satu. Benar saat 15 menit berikutnya lengkap, jadi 15 menit hiburan terbuka. */
  static boolean bermain(JSONObject s, JSONObject m, double detik, long kini) {
    pakai(m, "catur", detik, kini); if (!syaratCatur(s)) return false; JSONObject c = anak(m, "catur"); isi(m, "catur", c); String t = tgl(kini, 0); if (!c.optString("dt").equals(t)) { isi(c, "dt", t); isi(c, "detik", 0); }
    double n = c.optDouble("detik", 0) + detik, a = hariC(m, "ct", "cn", t); if (n < 60) { isi(c, "detik", Math.round(n * 10) / 10.0); return false; } double baru = a + Math.floor(n / 60); isi(c, "detik", Math.round(n % 60 * 10) / 10.0); naik(c, "ct", "cn", t, baru); return Math.floor(baru / BLOK) > Math.floor(a / BLOK);
  }
  /** Koin: poin dipotong di halaman, lalu 15 menit terbuka. Hanya sekali sehari, supaya saldo poin yang besar tidak menghapus batasnya. */
  static String koin(JSONObject s, JSONObject m, long kini) { if (!syaratCatur(s)) return "Batas hiburan sedang mati."; String t = tgl(kini, 0); if (hariC(m, "pt", "pn", t) >= BLOK) return "Koin hanya bisa dipakai sekali sehari."; JSONObject c = anak(m, "catur"); isi(m, "catur", c); naik(c, "pt", "pn", t, BLOK); return null; }

  // ---- referensi kerja: diajukan dengan keperluan dan menitnya, disetujui setelah jeda. Waktunya mulai saat dibuka, berlaku juga selama fokus, dan tidak memotong jatah.
  static String rujukKe(JSONObject x, long kini) { long a = x.optLong("siap"), n = x.optLong("mulai"); if (x.optBoolean("batal")) return "selesai"; if (a > kini) return "tunggu"; if (n == 0) return kini < a + 7200000L ? "siap" : "selesai"; return kini < n + x.optLong("menit") * 60000L ? "jalan" : "selesai"; }
  static JSONObject rujuk(JSONObject m, String apa, long kini) { JSONArray L = larik(m, "rujuk"); for (int i = L.length() - 1; i >= 0; i--) { JSONObject x = L.optJSONObject(i); if (x != null && rapi(x.optString("apa")).equalsIgnoreCase(rapi(apa)) && !rujukKe(x, kini).equals("selesai")) return x; } return null; }
  static boolean rujukBoleh(JSONObject m, String apa, long kini) { JSONObject x = rujuk(m, apa, kini); return x != null && !rujukKe(x, kini).equals("tunggu"); }
  static boolean rujukJalan(JSONObject m, String apa, long kini) { JSONObject x = rujuk(m, apa, kini); return x != null && rujukKe(x, kini).equals("jalan"); }
  static String mintaRujuk(JSONObject s, JSONObject m, String apa, String alasan, int menit, long kini) { apa = rapi(apa); alasan = alasan == null ? "" : alasan.trim(); if (apa.isEmpty()) return "Pilih situs atau aplikasinya."; if (alasan.length() < 5) return "Tulis keperluannya dulu."; if (menit < 5 || menit > 60) return "Isi 5 sampai 60 menit."; if (rujuk(m, apa, kini) != null) return "Masih ada pengajuan untuk " + apa + "."; JSONArray I = larik(m, "rujuk"), L = new JSONArray(); for (int i = 0; i < I.length(); i++) { JSONObject x = I.optJSONObject(i); if (x != null && x.optLong("minta") > kini - 14 * 86400000L) L.put(x); } JSONObject o = new JSONObject(); isi(o, "id", "r" + Long.toString(kini, 36)); isi(o, "apa", apa); isi(o, "alasan", alasan.length() > 200 ? alasan.substring(0, 200) : alasan); isi(o, "menit", menit); isi(o, "minta", kini); isi(o, "siap", kini + tunda(anak(s, "syarat")) * 60000L); isi(o, "mulai", 0L); L.put(o); isi(m, "rujuk", L); return null; }
  /** Dipanggil saat situsnya benar-benar dibuka. Benar kalau waktunya baru mulai. */
  static boolean bukaRujuk(JSONObject m, String apa, long kini) { JSONObject x = rujuk(m, apa, kini); if (x == null || !rujukKe(x, kini).equals("siap")) return false; isi(x, "mulai", kini); return true; }
  static boolean batalRujuk(JSONObject m, String id, long kini) { JSONArray L = larik(m, "rujuk"); for (int i = 0; i < L.length(); i++) { JSONObject x = L.optJSONObject(i); if (x == null || !x.optString("id").equals(id) || rujukKe(x, kini).equals("selesai")) continue; isi(x, "batal", true); isi(x, "akhir", kini); return true; } return false; }
  static int tunda(JSONObject y) { return y.optInt("tunda", 5) == 1 ? 1 : 5; }
  /** Mematikan, mempersingkat, atau menaikkan batas hiburan. Ini harus lewat jeda dulu. */
  private static boolean longgarMisi(Misi[] a, Misi[] b) { for (int i = 0; i < 3; i++) if (b[i].menit < a[i].menit || b[i].hadiah > a[i].hadiah || b[i].lanjut > a[i].lanjut || (a[i].menit > 0 && !a[i].nama.equalsIgnoreCase(b[i].nama))) return true; return false; }
  static boolean longgar(JSONObject lama, JSONObject baru) { if (!aktif(lama)) return false; return !aktif(baru) || tunda(baru) < tunda(lama) || gratisMenit(baru) > gratisMenit(lama) || persen(baru) > persen(lama) || longgarMisi(daftarMisi(lama), daftarMisi(baru)); }
  /** Sisa detik main catur sampai 15 menit berikutnya lengkap. */
  static double sisaCatur(JSONObject m, long kini) { JSONObject c = anak(m, "catur"); String t = tgl(kini, 0); return Math.max(1, (BLOK - Math.floor(hariC(m, "ct", "cn", t)) % BLOK) * 60 - (c.optString("dt").equals(t) ? c.optDouble("detik", 0) : 0)); }
  static boolean syaratCatur(JSONObject s) { return aktif(anak(s, "syarat")); }
  static String untukCatur(JSONObject s) { JSONArray U = anak(s, "syarat").optJSONArray("untuk"); if (U != null) for (int i = 0; i < U.length(); i++) if (!rapi(U.optString(i)).isEmpty()) return rapi(U.optString(i)); return "YouTube"; }
  static String alamat(String nama) { String n = rapi(nama).toLowerCase(Locale.ROOT).replace(" ", ""); if (n.equals("x")) n = "x.com"; if (n.matches("[a-z0-9-]+(\\.[a-z0-9-]+)+(/[a-z0-9/_-]*)?")) return "https://" + n; return n.matches("[a-z0-9-]+") ? "https://www." + n + ".com/" : ""; }
  static String menitDetik(double d) { long n = (long) Math.ceil(d); return n / 60 + "." + (n % 60 < 10 ? "0" : "") + n % 60; }

  // ---- hiburan berwaktu, sama dengan kode/Jaga.cs
  static JSONObject nonton(JSONObject m, String apa, long kini) { JSONArray L = larik(m, "nonton"); for (int i = 0; i < L.length(); i++) { JSONObject x = L.optJSONObject(i); if (x != null && rapi(x.optString("apa")).equalsIgnoreCase(rapi(apa)) && x.optLong("tutup") > kini) return x; } return null; }
  static int maks(JSONObject s, JSONObject m, String apa, long kini) { if (syaratCatur(s)) return Math.max(1, Math.min(180, gratis(s, m, kini))); return !aktif(anak(s, "penalti")) ? 180 : (int) Math.max(1, Math.min(180, Math.floor(jatah(s, m, kini)))); }
  static java.util.List<Integer> pilihan(JSONObject s, JSONObject m, String apa, long kini) { int b = maks(s, m, apa, kini); java.util.List<Integer> L = new java.util.ArrayList<>(); for (int x : new int[] {10, 15, 30, 45, 60}) if (x <= b) L.add(x); if (L.isEmpty()) L.add(b); return L; }
  static String mulaiNonton(JSONObject s, JSONObject m, String apa, int menit, long kini) { if (!bisa(s, m, kini)) return "Jatah hari ini habis."; int mk = maks(s, m, apa, kini); if (menit < 1 || menit > mk) return "Isi 1 sampai " + mk + " menit."; int g = syaratCatur(s) ? Math.min(menit, hitungan(s, m, kini).ada) : 0; JSONArray L = larik(m, "nonton"), N = new JSONArray(); for (int i = 0; i < L.length(); i++) { JSONObject x = L.optJSONObject(i); if (x != null && !rapi(x.optString("apa")).equalsIgnoreCase(rapi(apa))) N.put(x); } long tutup = kini + menit * 60000L; JSONObject o = new JSONObject(); isi(o, "apa", rapi(apa)); isi(o, "mulai", kini); isi(o, "tutup", tutup); isi(o, "menit", menit); isi(o, "gratis", g); N.put(o); isi(m, "nonton", N); return null; }
  static java.util.List<String> selesaiNonton(JSONObject s, JSONObject m, long kini) { java.util.List<String> H = new java.util.ArrayList<>(); JSONArray L = larik(m, "nonton"), N = new JSONArray(); for (int i = 0; i < L.length(); i++) { JSONObject x = L.optJSONObject(i); if (x == null) continue; if (x.optLong("tutup") > kini) { N.put(x); continue; } String h = x.optString("apa"); H.add(h); if (!syaratCatur(s)) continue; long pakai = Math.max(1, Math.min(x.optLong("menit"), (x.optLong("tutup") - x.optLong("mulai") + 59999) / 60000)); JSONObject c = anak(m, "catur"); isi(m, "catur", c); long g = Math.min(pakai, x.optLong("gratis")); String t = tgl(x.optLong("mulai"), 0); if (g > 0) naik(c, "gt", "gn", t, hariC(m, "gt", "gn", t) + g); if (pakai > g) naik(c, "xt", "xn", t, hariC(m, "xt", "xn", t) + pakai - g); } if (!H.isEmpty()) isi(m, "nonton", N); return H; }
  static void akhiriNonton(JSONObject m, String apa, long kini) { JSONObject x = nonton(m, apa, kini); if (x != null) isi(x, "tutup", kini); }
  static void tundaNonton(JSONObject m, long ms) { JSONArray L = larik(m, "nonton"); for (int i = 0; i < L.length(); i++) { JSONObject x = L.optJSONObject(i); if (x != null) { isi(x, "mulai", x.optLong("mulai") + ms); isi(x, "tutup", x.optLong("tutup") + ms); } } }

  static int menit(String t) { String[] b = t.split(":"); try { return Integer.parseInt(b[0]) * 60 + Integer.parseInt(b[1]); } catch (RuntimeException e) { return 0; } }
  /** Waktu berakhir jadwal yang sedang berjalan, atau 0. */
  static long jendela(JSONObject b, long kini) {
    JSONArray H = larik(b, "hari"); int a = menit(b.optString("mulai")), z = menit(b.optString("selesai"));
    for (int g = 0; g >= -1; g--) { Calendar c = kal(kini); c.add(Calendar.DATE, g); int h = c.get(Calendar.DAY_OF_WEEK) - 1; boolean ada = false; for (int i = 0; i < H.length(); i++) ada |= H.optInt(i, -1) == h; if (!ada) continue; c.set(Calendar.HOUR_OF_DAY, a / 60); c.set(Calendar.MINUTE, a % 60); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0); long A = c.getTimeInMillis(); if (z <= a) c.add(Calendar.DATE, 1); c.set(Calendar.HOUR_OF_DAY, z / 60); c.set(Calendar.MINUTE, z % 60); if (A <= kini && kini < c.getTimeInMillis()) return c.getTimeInMillis(); }
    return 0;
  }
  static String rapi(String t) { return t.trim().replaceAll("\\*+$", "").trim(); }
  static String host(String url) { if (url == null) return ""; String u = url.trim().toLowerCase(Locale.ROOT).replaceFirst("^[a-z]+://", "").replaceFirst("^(www|m|mobile)\\.", ""); int i = u.indexOf('/'); if (i >= 0) u = u.substring(0, i); return u.contains(".") && !u.contains(" ") ? u : ""; }
  /** Situs cocok kalau alamatnya sama, atau salah satu bagian alamatnya sama dengan nama yang ditulis. "X" berarti x.com dan twitter.com. */
  static boolean situs(String nama, String host) { String n = rapi(nama).toLowerCase(Locale.ROOT); if (n.isEmpty() || host.isEmpty()) return false; if (n.contains(".")) { n = host(n); return host.equals(n) || host.endsWith("." + n); } if (n.equals("x")) return host.equals("x.com") || host.endsWith(".x.com") || host.equals("twitter.com"); if (n.equals("youtube") && host.equals("youtu.be")) return true; n = n.replace(" ", ""); String[] B = host.split("\\."); for (int i = 0; i < B.length - 1; i++) if (B[i].equals(n)) return true; return false; }
  static boolean app(String nama, String pkg, String label) { String n = rapi(nama).toLowerCase(Locale.ROOT), l = label == null ? "" : label.toLowerCase(Locale.ROOT); if (n.isEmpty()) return false; return n.equals(pkg) || l.equals(n) || (n.length() > 2 && l.startsWith(n)); }
  /** Nama yang ditahan, atau null. */
  static String cocok(JSONObject m, JSONArray situs, JSONArray app, String pkg, String label, String host, long kini) {
    String a = null; for (int i = 0; i < situs.length() && a == null; i++) { String n = situs.optString(i); if (situs(n, host) || (host.isEmpty() && app(n, pkg, label))) a = rapi(n); }
    for (int i = 0; i < app.length() && a == null; i++) if (app(app.optString(i), pkg, label)) a = label == null || label.isEmpty() ? pkg : label; if (a == null) return null;
    return a;
  }
  /** Situs atau aplikasi buatan sendiri yang sedang dibuka. Situs dikenali dari alamatnya, aplikasi dari namanya. */
  static String platform(JSONObject s, String label, String host) { JSONArray L = larik(s, "platform"); for (int i = 0; i < L.length(); i++) { JSONObject x = L.optJSONObject(i); if (x == null || x.optBoolean("hapus") || x.optString("id").isEmpty()) continue; String h = host(x.optString("a")), k = x.optString("kata").trim(); if (host.isEmpty() ? k.length() > 2 && label.trim().equalsIgnoreCase(k) : !h.isEmpty() && (host.equals(h) || host.endsWith("." + h))) return x.optString("id"); } return ""; }
  static boolean catur(String pkg, String host) { return pkg.equals("com.chess") || pkg.equals("org.lichess.mobileapp") || pkg.equals("org.lichess.mobileV2") || host.equals("chess.com") || host.endsWith(".chess.com") || host.equals("lichess.org"); }
  static String hiburan(JSONObject s, String pkg, String label, String host) { JSONObject t = anak(s, "tahanHp"); return cocok(new JSONObject(), larik(t, "situs"), larik(t, "app"), pkg, label, host, 0); }

  static Tahan cek(JSONObject s, JSONObject m, String pkg, String label, String host, long kini) { Tahan a = cekSemua(s, m, pkg, label, host, kini); return a != null && rujukBoleh(m, a.apa, kini) ? null : a; }
  private static Tahan cekSemua(JSONObject s, JSONObject m, String pkg, String label, String host, long kini) {
    JSONObject t = anak(s, "tahanHp"); JSONArray ts = larik(t, "situs"), ta = larik(t, "app"); String h = cocok(m, ts, ta, pkg, label, host, kini);
    JSONObject k = m.optJSONObject("sesi"); if (k != null && h != null && (k.optBoolean("henti") || k.optLong("jeda") > 0 || k.optLong("akhir") > kini)) return new Tahan(h, "kerja", h + " ditahan", k.optString("nama", "Fokus") + (k.optLong("jeda") > 0 ? " sedang dijeda" : k.optBoolean("henti") ? " masih berjalan" : " masih berjalan. Selesai dalam"), k.optBoolean("henti") || k.optLong("jeda") > 0 ? 0 : k.optLong("akhir"));
    JSONArray B = larik(s, "blokir"); for (int i = 0; i < B.length(); i++) { JSONObject b = B.optJSONObject(i); if (b == null || !b.optBoolean("aktif")) continue; long z = jendela(b, kini); if (z == 0) continue; JSONArray bs = larik(b, "situs"), ba = larik(b, "app"); boolean umum = bs.length() + ba.length() == 0; String a = umum ? h : cocok(m, bs, ba, pkg, label, host, kini); if (a != null) return new Tahan(a, "jadwal", a + " sedang diblokir", b.optString("nama", "Jadwal blokir") + ". Terbuka lagi dalam", z); }
    if (h == null) return null; JSONObject p = anak(s, "penalti");
    boolean bt = syaratCatur(s), sedang = nonton(m, h, kini) != null; if (!bt && aktif(p) && jatah(s, m, kini) <= 0) { double kurang = Math.ceil(Math.max(5, (5 - jatah(s, m, kini)) * 60 / Math.max(1, p.optLong("per", 30)))); return new Tahan(h, "jatah", "Jatah hiburan habis", kena(s, m, kini) ? "Target fokus kemarin belum tercapai, jadi bekal hari ini nol. Fokus dulu" : "Buka lagi dengan fokus", -(long) Math.min(600, kurang)); }
    if (bt && !sedang && gratis(s, m, kini) == 0) { Hitung q = hitungan(s, m, kini); JSONObject y = anak(s, "syarat"); if (q.kini >= 0) { Misi x = q.M[q.kini]; int r = sisaBelajar(s, m, kini), z = tambah(s, q, r); return new Tahan(h, "belajar", label(x.nama) + " dulu", "Sudah " + (int) Math.floor(q.N[q.kini]) + " dari " + x.menit + " menit hari ini, boleh dicicil" + (z > 0 ? ". Setelah itu terbuka " + z + " menit" : ""), -r); }
      return new Tahan(h, "batas", "Batas " + persen(y) + "% sudah terpakai", "Belajar " + (int) Math.floor(q.N[3]) + " menit hari ini membuka " + q.boleh + " menit. Setiap 50 menit belajar menambah " + bagian(y, 50) + " menit", 0); }
    if (!sedang) return new Tahan(h, "pilih", "Buka " + h + " berapa menit?", "", 0);
    return null;
  }

  // ---- sesi fokus
  static String mulai(JSONObject m, int menit, String bidang, String nama, String kartu, long kini) { if (m.optJSONObject("sesi") != null) return "Fokus sudah berjalan."; if (menit < 0 || menit > 720) return "Isi 1 sampai 720 menit."; JSONObject k = new JSONObject(); isi(k, "id", ""); isi(k, "nama", nama == null || nama.isEmpty() ? "Fokus" : nama); isi(k, "bidang", bidang == null ? "" : bidang); isi(k, "kartu", kartu == null ? "" : kartu); isi(k, "henti", menit == 0); isi(k, "mulai", kini); isi(k, "akhir", kini + (menit == 0 ? 720 : menit) * 60000L); isi(m, "sesi", k); m.remove("akhiri"); return null; }
  /** Menjeda atau melanjutkan. Jeda paling lama satu jam, lalu sesinya ditutup. */
  static String jeda(JSONObject m, boolean mulai, long kini) { JSONObject k = m.optJSONObject("sesi"); if (k == null) return "Tidak ada fokus yang berjalan."; long j = k.optLong("jeda"); if (mulai) { if (j == 0) isi(k, "jeda", kini); return null; } if (j == 0) return null; long d = Math.max(0, kini - j); isi(k, "akhir", k.optLong("akhir") + d); isi(k, "dj", k.optLong("dj") + d); isi(k, "jeda", 0L); if (m.optLong("akhiri") > 0) isi(m, "akhiri", m.optLong("akhiri") + d); return null; }
  /** Menutup sesi dan mencatatnya. Mengembalikan jumlah menitnya. */
  static int tutup(JSONObject m, long kini) { JSONObject k = m.optJSONObject("sesi"); if (k == null) return 0; long j = k.optLong("jeda"), a = Math.min(j > 0 ? j : kini, k.optLong("akhir")); int n = (int) Math.round((a - k.optLong("mulai") - k.optLong("dj")) / 60000.0); m.remove("sesi"); m.remove("akhiri"); if (n >= 1) { JSONObject w = new JSONObject(); isi(w, "id", "f" + Long.toString(k.optLong("mulai"), 36)); isi(w, "m", k.optLong("mulai")); isi(w, "n", n); isi(w, "b", k.optString("bidang")); isi(w, "t", "Fokus".equals(k.optString("nama")) ? "" : k.optString("nama")); isi(w, "g", k.optString("kartu")); isi(w, "j", "fokus"); isi(w, "u", a); JSONArray L = larik(m, "selesai"); L.put(w); isi(m, "selesai", L); } return n; }
  /** Mengganti untuk apa sesi ini dipakai, tanpa memutus hitungannya. */
  static String untuk(JSONObject m, String bidang, String nama, String kartu) { JSONObject k = m.optJSONObject("sesi"); if (k == null) return "Tidak ada fokus yang bisa diubah."; isi(k, "bidang", bidang); isi(k, "nama", nama.isEmpty() ? "Fokus" : nama); isi(k, "kartu", kartu); return null; }
  static long habis(JSONObject m) { JSONObject k = m.optJSONObject("sesi"); if (k == null) return 0; if (k.optLong("jeda") > 0) return k.optLong("jeda") + 3600000L; long a = m.optLong("akhiri"); return a > 0 ? Math.min(a, k.optLong("akhir")) : k.optLong("akhir"); }

  /** Permintaan Notion yang boleh dikirim dari halaman: mencari, membaca, menambah baris, dan mengubah isi. */
  static boolean sahNotion(String cara, String jalur, String badan, String ds) { return sahNotion(cara, jalur, badan, ds, ""); }
  private static final java.util.Set<String> KOLOM = new java.util.HashSet<>(java.util.Arrays.asList("Keterangan", "Tanggal", "Jenis", "Jumlah", "Kategori", "Dompet", "Ke dompet", "Buku", "Kode", "Arsip"));
  private static boolean kolomUang(JSONObject P) { if (P.length() == 0) return false; for (java.util.Iterator<String> i = P.keys(); i.hasNext();) if (!KOLOM.contains(i.next())) return false; return true; }
  /** uds: tabel Transaksi, kalau Keuangan disinkronkan. */
  static boolean sahNotion(String cara, String jalur, String badan, String ds, String uds) {
    if (jalur == null || jalur.length() > 120) return false; String i = "[0-9a-fA-F-]{32,36}"; if (cara.equals("POST") && jalur.equals("search")) return true; if (cara.equals("GET")) return !uds.isEmpty() && jalur.matches("pages/" + i); if (cara.equals("POST") && jalur.matches("data_sources/" + i + "/query")) return true;
    try { JSONObject b = new JSONObject(badan); JSONObject P = b.optJSONObject("properties"); if (P == null) return false; if (!uds.isEmpty() && kolomUang(P) && ((cara.equals("POST") && jalur.equals("pages") && b.length() == 2 && rata(anak(b, "parent").optString("data_source_id")).equals(rata(uds))) || (cara.equals("PATCH") && jalur.matches("pages/" + i) && b.length() == 1))) return true; if (cara.equals("POST") && jalur.equals("pages")) return b.length() == 2 && P.length() <= 9 && !ds.isEmpty() && rata(anak(b, "parent").optString("data_source_id")).equals(rata(ds)); if (cara.equals("PATCH") && jalur.matches("pages/" + i)) return b.length() == 1 && P.length() == 1 && P.has("Isi"); } catch (org.json.JSONException e) { return false; } return false;
  }
  private static final java.util.Set<String> KERJA = new java.util.HashSet<>(java.util.Arrays.asList("Nama", "Selesai", "Jenis", "Bidang", "Proyek", "Bagian", "Tenggat", "Tautan", "Keterangan", "Kode", "Arsip"));
  /** Tugas dan tautan bidang. kj: {k: tabel Pekerjaan Octa, d: tabel tugas}. Di tabel tugas hanya kolom Status yang boleh diganti. */
  static boolean sahKerja(String cara, String jalur, String badan, JSONObject kj) {
    if (jalur == null || jalur.length() > 120 || kj == null) return false; String k = kj.optString("k"), d = kj.optString("d"); try { JSONObject b = new JSONObject(badan), P = b.optJSONObject("properties"); if (P == null || P.length() == 0 || P.length() > 9) return false; boolean pas = true; for (java.util.Iterator<String> i = P.keys(); i.hasNext();) if (!KERJA.contains(i.next())) pas = false;
      if (cara.equals("POST")) return jalur.equals("pages") && pas && !k.isEmpty() && b.length() == 2 && rata(anak(b, "parent").optString("data_source_id")).equals(rata(k)); return cara.equals("PATCH") && jalur.matches("pages/[0-9a-fA-F-]{32,36}") && b.length() == 1 && ((pas && !k.isEmpty()) || (!d.isEmpty() && P.length() == 1 && P.has("Status"))); } catch (org.json.JSONException e) { return false; }
  }
  static String rata(String t) { return t.replace("-", "").toLowerCase(Locale.ROOT); }
}
