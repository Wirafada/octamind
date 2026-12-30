// Penjaga di luar jam kerja: jadwal blokir, catur sebelum YouTube, dan jatah hiburan. Tidak menyentuh Windows, jadi bisa diuji sendiri.
using System; using System.Collections.Generic; using System.Linq;
namespace Octa {
  using D = Dictionary<string, object>;
  public class Tahanan { public string Apa, Jenis, Judul, Pesan; public long Sampai; }
  public static class Jaga {
    public static string Tgl(long kini, int geser = 0) { return Inti.Lokal(kini).AddDays(geser).ToString("yyyy-MM-dd", System.Globalization.CultureInfo.InvariantCulture); }
    static D Anak(D s, string k) { object v; return s.TryGetValue(k, out v) ? v as D : null; }
    static long Atau(D o, string k, long b) { return o != null && o.ContainsKey(k) ? Inti.N(o, k) : b; }
    static bool Aktif(D o) { return o == null || !o.ContainsKey("aktif") || Inti.B(o, "aktif"); }
    // Pemakaian per hari, dalam detik: layar, main, catur, dan jam:<id jadwal>.
    public static D Hari(D s, string tgl) { var p = Anak(s, "pakai"); return p == null ? null : Anak(p, tgl); }
    public static void Pakai(D s, string jenis, double detik, long kini) { var p = Anak(s, "pakai"); if (p == null) s["pakai"] = p = new D(); var t = Tgl(kini); var h = Anak(p, t); if (h == null) { p[t] = h = new D(); foreach (var k in p.Keys.OrderByDescending(x => x, StringComparer.Ordinal).Skip(120).ToList()) p.Remove(k); } h[jenis] = Math.Round(Angka(h, jenis) + detik, 1); }
    public static double Angka(D o, string k) { object v; if (o == null || !o.TryGetValue(k, out v) || v == null) return 0; try { return Convert.ToDouble(v, System.Globalization.CultureInfo.InvariantCulture); } catch { return 0; } }
    // Menit fokus yang selesai di satu tanggal, ditambah jam kerja terjadwal yang benar-benar dipakai.
    public static double Fokus(D s, string tgl) { double n = Inti.LD(s, "waktu").Where(w => !Inti.B(w, "hapus") && Inti.T(w, "j", "fokus") == "fokus" && Tgl(Inti.N(w, "m")) == tgl).Sum(w => Angka(w, "n")); var h = Hari(s, tgl); if (h != null) n += h.Keys.Where(k => k.StartsWith("jam:")).Sum(k => Angka(h, k)) / 60; return n; }
    // Jatah hiburan hari ini dalam menit. Setiap fokus menambah, setiap hiburan mengurangi. Target kemarin tidak tercapai: bekal awal hari ini hilang.
    public static double Jatah(D s, long kini) { if (SyaratCatur(s)) return Gratis(s, kini); var p = Anak(s, "penalti"); double awal = Atau(p, "awal", 30), per = Atau(p, "per", 30); var kemarin = Tgl(kini, -1); if (Hari(s, kemarin) != null && Fokus(s, kemarin) < Atau(p, "target", 60)) awal = 0; return awal + Fokus(s, Tgl(kini)) * per / 60 - Angka(Hari(s, Tgl(kini)), "main") / 60; }
    // Selama fokus, jatah boleh diperketat tapi tidak boleh dilonggarkan.
    public static bool LonggarJatah(D lama, D baru) { D a = Anak(lama, "penalti"), b = Anak(baru, "penalti"); if (!Aktif(a)) return false; return !Aktif(b) || Atau(b, "awal", 30) > Atau(a, "awal", 30) || Atau(b, "per", 30) > Atau(a, "per", 30) || Atau(b, "target", 60) < Atau(a, "target", 60); }
    public static bool Kena(D s, long kini) { if (SyaratCatur(s)) return false; var k = Tgl(kini, -1); return Hari(s, k) != null && Fokus(s, k) < Atau(Anak(s, "penalti"), "target", 60); }
    // ---- catur
    public static bool Catur(string exe, string judul) { var j = (judul ?? "").ToLowerInvariant(); if (Inti.Browser(exe)) return (j.Contains("chess") || j.Contains("catur")) && !j.Contains("youtube"); return (exe ?? "").ToLowerInvariant().Contains("chess"); }
    // Saat giliranmu, judul halaman catur berganti dan nama situsnya bisa hilang.
    public static bool Giliran(string judul) { var j = (judul ?? "").ToLowerInvariant(); return !j.Contains("youtube") && new[] { "your move", "your turn", "giliran" }.Any(j.Contains); }
    // Satu jatah hiburan per hari, untuk semua situs dan aplikasi di daftar tahan:
    // 1. bonus awal (30 menit), tidak dihitung ke batas; 2. saldo dari misi dan belajar, tapi yang bisa dipakai paling banyak 20% dari menit belajar hari ini;
    // 3. di luar itu catur, setiap 15 menit bermain membuka 15 menit, dan koin sekali sehari. Referensi kerja diajukan dulu dan tidak memotong jatah.
    public class Misi { public string Nama; public int Menit, Hadiah, Lanjut; }
    public class Hitung { public List<Misi> M; public double[] N; public int Kini, Saldo, Boleh, Kuota, Ada, Lebih; }
    static int Batas(D o, string k, int bawaan, int maks) { return (int)Math.Max(0, Math.Min(maks, Atau(o, k, bawaan))); }
    public static int GratisMenit(D y) { return Batas(y, "gratis", 30, 60); }
    public static int Persen(D y) { return Math.Max(5, Batas(y, "batas", 20, 50)); }
    public const int BLOK = 15;
    static Misi BuatMisi(string n, int m, int h, int l) { return new Misi { Nama = n, Menit = m, Hadiah = h, Lanjut = l }; }
    // Selalu tiga misi, urutannya tetap. Menit nol berarti misinya dimatikan.
    public static List<Misi> DaftarMisi(D y) {
      var R = new List<Misi> { BuatMisi("Jepang", 30, 30, 10), BuatMisi("Inggris", 30, 30, 10), BuatMisi("Menggambar", 60, 30, 15) }; if (y != null && y.ContainsKey("misi")) { int i = 0; foreach (var x in Inti.LD(y, "misi").Take(3)) { var r = R[i++]; var n = Inti.T(x, "nama").Trim(); if (n != "") r.Nama = n; r.Menit = Aktif(x) ? Batas(x, "menit", r.Menit, 180) : 0; r.Hadiah = Batas(x, "hadiah", r.Hadiah, 180); r.Lanjut = Batas(x, "lanjut", r.Lanjut, 30); } return R; }
      var b = y == null ? null : Anak(y, "belajar"); if (b == null) return R; if (!Aktif(b)) { foreach (var r in R) r.Menit = 0; return R; } var t = Inti.T(b, "nama").Trim(); if (t != "") R[0].Nama = t; R[0].Menit = Batas(b, "menit", 30, 180); return R; }
    public static string Label(string n) { var r = n.ToLowerInvariant(); return r == "inggris" ? "Speaking Inggris" : r == "menggambar" ? "Menggambar" : "Belajar bahasa " + n; }
    static readonly Dictionary<string, string[]> LAIN = new Dictionary<string, string[]> { { "jepang", new[] { "japan", "nihongo", "jlpt" } }, { "inggris", new[] { "english", "speaking", "ielts", "toefl" } }, { "menggambar", new[] { "gambar", "drawing", "sketsa", "sketch", "ilustrasi" } } };
    public static bool SamaBelajar(string t, string nama) { t = (t ?? "").ToLowerInvariant(); nama = nama.ToLowerInvariant(); string[] L; return t.Contains(nama) || (LAIN.TryGetValue(nama, out L) && L.Any(t.Contains)); }
    static double HariC(D s, string t, string n, string tgl) { var c = Anak(s, "catur"); return Inti.T(c, t) == tgl ? Angka(c, n) : 0; }
    // Kunci catatan harian: jatah yang dipakai, menit tiap misi, semua menit fokus, menit catur, menit dari koin, dan pemakaian di luar 20%.
    static readonly string[][] HARIAN = { new[] { "gt", "gn" }, new[] { "jt", "jn" }, new[] { "jt2", "jn2" }, new[] { "jt3", "jn3" }, new[] { "ft", "fn" }, new[] { "ct", "cn" }, new[] { "pt", "pn" }, new[] { "xt", "xn" } };
    public static string TandaHari(D c) { return string.Join("|", HARIAN.Select(k => Inti.T(c, k[0]) + Inti.T(c, k[1]))); }
    // Nomor misi untuk satu catatan fokus, atau -1. Namanya dilihat dulu, lalu bidangnya, lalu kartu galeri di kategorinya.
    static Func<string, string, string, int> Penyaring(D s) { var M = DaftarMisi(Syarat(s)); Func<string, int> C = t => M.FindIndex(m => SamaBelajar(t, m.Nama)); var B = Inti.LD(s, "bidang").GroupBy(x => Inti.T(x, "id")).ToDictionary(g => g.Key, g => C(Inti.T(g.First(), "n"))); var G = new Dictionary<string, int>(); foreach (var x in Inti.LD(s, "sistem").Where(x => Inti.T(x, "c") == "utang" && !Inti.B(x, "hapus"))) { int i = C(Inti.T(x, "n")); if (i >= 0) foreach (var g in Inti.LS(x, "kt")) if (!G.ContainsKey(g)) G[g] = i; }
      return (t, b, g) => { int i = C(t); if (i >= 0) return i; if (B.TryGetValue(b ?? "", out i) && i >= 0) return i; return G.TryGetValue(g ?? "", out i) ? i : -1; }; }
    // Fokus untuk misi boleh berhenti kapan saja, karena misinya memang dicicil.
    public static bool Luwes(D s, string nama, string bidang, string kartu) { if (!SyaratCatur(s)) return false; int i = Penyaring(s)(nama ?? "", bidang ?? "", kartu ?? ""); return i >= 0 && DaftarMisi(Syarat(s))[i].Menit > 0; }
    // Menit fokus hari ini: tiga misi, lalu semuanya.
    static double[] BelajarSini(D s, string tgl) { var cocok = Penyaring(s); var N = new double[4]; foreach (var w in Inti.LD(s, "waktu").Where(w => !Inti.B(w, "hapus") && Inti.T(w, "j", "fokus") == "fokus" && Tgl(Inti.N(w, "m")) == tgl)) { double n = Angka(w, "n"); N[3] += n; int i = cocok(Inti.T(w, "t"), Inti.T(w, "b"), Inti.T(w, "g")); if (i >= 0) N[i] += n; } return N; }
    public static Hitung Hitungan(D s, long kini) {
      var y = Syarat(s); var t = Tgl(kini); var N = BelajarSini(s, t); for (int i = 0; i < 4; i++) N[i] = Math.Max(N[i], HariC(s, HARIAN[i + 1][0], HARIAN[i + 1][1], t)); var h = new Hitung { M = DaftarMisi(y), N = N, Kini = -1 }; bool ada = false;
      for (int i = 0; i < 3; i++) { if (h.M[i].Menit == 0) continue; ada = true; if (N[i] + 0.01 < h.M[i].Menit) { h.Kini = i; break; } h.Saldo += h.M[i].Hadiah; }
      h.Boleh = Bagian(y, N[3]); if (!ada) h.Saldo = h.Boleh; else if (h.Kini < 0) { double l = Math.Max(0, N[3] - N[0] - N[1] - N[2]) * 10; for (int i = 0; i < 3; i++) l += Math.Max(0, N[i] - h.M[i].Menit) * h.M[i].Lanjut; h.Saldo += (int)Math.Floor(l / 30 + 0.01); }
      h.Kuota = GratisMenit(y) + Math.Min(h.Saldo, h.Boleh); double q = HariC(s, "gt", "gn", t), x = HariC(s, "xt", "xn", t); foreach (var w in Inti.LD(s, "nonton").Where(w => Inti.N(w, "tutup") > kini)) { q += Inti.N(w, "gratis"); x += Inti.N(w, "menit") - Inti.N(w, "gratis"); }
      h.Ada = (int)Math.Max(0, h.Kuota - q); h.Lebih = (int)Math.Max(0, Math.Floor(HariC(s, "ct", "cn", t) / BLOK) * BLOK + HariC(s, "pt", "pn", t) - x); return h; }
    static int Bagian(D y, double menit) { return (int)Math.Floor(menit * Persen(y) / 100 + 0.01); }
    // Misi yang sedang ditunggu, atau null kalau semuanya selesai.
    public static Misi MisiKini(D s, long kini) { if (!SyaratCatur(s)) return null; var h = Hitungan(s, kini); return h.Kini < 0 ? null : h.M[h.Kini]; }
    public static double Belajar(D s, long kini) { var h = Hitungan(s, kini); return h.Kini < 0 ? 0 : h.N[h.Kini]; }
    public static int SisaBelajar(D s, long kini) { if (!SyaratCatur(s)) return 0; var h = Hitungan(s, kini); return h.Kini < 0 ? 0 : (int)Math.Ceiling(h.M[h.Kini].Menit - h.N[h.Kini]); }
    public static bool Sudah(D s, long kini) { return MisiKini(s, kini) == null; }
    public static int Gratis(D s, long kini) { if (!SyaratCatur(s)) return 0; var h = Hitungan(s, kini); return h.Ada + h.Lebih; }
    public static bool Bisa(D s, long kini) { return !SyaratCatur(s) || Gratis(s, kini) > 0; }
    // Angka hari ini hanya bisa naik, jadi aman digabung dari laptop dan HP kapan saja.
    static bool Naik(D c, string t, string n, string tgl, double v) { int b = string.CompareOrdinal(tgl, Inti.T(c, t)); if (b < 0 || v <= 0 || (b == 0 && v <= Angka(c, n))) return false; c[t] = tgl; c[n] = Math.Min(1440, v); return true; }
    public static bool CatatBelajar(D s, long kini) { var t = Tgl(kini); var N = BelajarSini(s, t); bool ubah = false; for (int i = 0; i < 4; i++) { var k = HARIAN[i + 1]; if (N[i] <= HariC(s, k[0], k[1], t)) continue; var c = Anak(s, "catur"); if (c == null) s["catur"] = c = new D(); ubah |= Naik(c, k[0], k[1], t, N[i]); } return ubah; }
    static bool GabungHari(D s, D r, long kini) { var esok = Tgl(kini, 1); bool ubah = false; foreach (var k in HARIAN) { var t = Inti.T(r, k[0]); if (!System.Text.RegularExpressions.Regex.IsMatch(t, @"^\d{4}-\d\d-\d\d$") || string.CompareOrdinal(t, esok) > 0) continue; var c = Anak(s, "catur"); if (c == null) s["catur"] = c = new D(); ubah |= Naik(c, k[0], k[1], t, Angka(r, k[1])); } return ubah; }
    public static string DuluBelajar(D s, long kini) { var m = MisiKini(s, kini); if (m == null) return ""; var l = Label(m.Nama); return char.ToLowerInvariant(l[0]) + l.Substring(1) + " " + SisaBelajar(s, kini) + " menit lagi"; }
    // Berapa menit lagi yang terbuka kalau belajar sekian menit lagi. misi: menyelesaikan misi yang sedang ditunggu.
    static int Tambah(D s, Hitung h, int menit, bool misi) { return Math.Max(0, Math.Min(h.Saldo + (misi ? h.M[h.Kini].Hadiah : menit), Bagian(Syarat(s), h.N[3] + menit)) - Math.Min(h.Saldo, h.Boleh)); }
    static string Berikut(D s, long kini) { var m = MisiKini(s, kini); if (m != null) return DuluBelajar(s, kini); int n = 50; return "belajar " + n + " menit lagi menambah " + Bagian(Syarat(s), n) + " menit"; }
    // Keterangan di pilihan menit, dan di layar setelah waktunya habis.
    public static string Harga(D s, string apa, int menit, long kini) { var h = Hitungan(s, kini); int ada = h.Ada + h.Lebih; return "Sisa hari ini " + ada + " menit" + (menit > h.Ada && h.Lebih > 0 ? ", " + Math.Min(menit - h.Ada, h.Lebih) + " menit dari catur atau koin" : ""); }
    public static string Habis(D s, string apa, long kini) { if (!Butuh(s, apa)) return "Istirahatkan matamu sebentar"; int g = Gratis(s, kini); if (g > 0) return "Masih ada " + g + " menit untuk hari ini"; return "Jatah hari ini habis. Berikutnya, " + Berikut(s, kini); }
    // Angka harian dari laptop dan HP digabung. Yang lebih besar yang dipakai.
    public static bool TerimaTebus(D s, D r, long kini) { return GabungHari(s, r, kini); }
    // Catur satu banding satu. Mengembalikan true saat 15 menit berikutnya lengkap, jadi 15 menit hiburan terbuka.
    public static bool Bermain(D s, double detik, long kini) { Pakai(s, "catur", detik, kini); if (!SyaratCatur(s)) return false; var c = Anak(s, "catur"); if (c == null) s["catur"] = c = new D(); var t = Tgl(kini); if (Inti.T(c, "dt") != t) { c["dt"] = t; c["detik"] = 0; } double n = Angka(c, "detik") + detik, m = HariC(s, "ct", "cn", t); if (n < 60) { c["detik"] = Math.Round(n, 1); return false; } double baru = m + Math.Floor(n / 60); c["detik"] = Math.Round(n % 60, 1); Naik(c, "ct", "cn", t, baru); return Math.Floor(baru / BLOK) > Math.Floor(m / BLOK); }
    // Koin: poin dipotong di halaman, lalu 15 menit terbuka. Hanya sekali sehari, supaya saldo poin yang besar tidak menghapus batasnya.
    public static string Koin(D s, long kini) { if (!SyaratCatur(s)) return "Batas hiburan sedang mati."; var t = Tgl(kini); if (HariC(s, "pt", "pn", t) >= BLOK) return "Koin hanya bisa dipakai sekali sehari."; var c = Anak(s, "catur"); if (c == null) s["catur"] = c = new D(); Naik(c, "pt", "pn", t, BLOK); return null; }
    // ---- referensi kerja: diajukan dengan keperluan dan menitnya, disetujui setelah jeda. Waktunya mulai saat dibuka, berlaku juga selama fokus, dan tidak memotong jatah.
    const long SAHSAMPAI = 7200000;
    public static string RujukKe(D x, long kini) { long a = Inti.N(x, "siap"), m = Inti.N(x, "mulai"); if (Inti.B(x, "batal")) return "selesai"; if (a > kini) return "tunggu"; if (m == 0) return kini < a + SAHSAMPAI ? "siap" : "selesai"; return kini < m + Inti.N(x, "menit") * 60000 ? "jalan" : "selesai"; }
    public static D Rujuk(D s, string apa, long kini) { return Inti.LD(s, "rujuk").LastOrDefault(x => Sama(Inti.T(x, "apa"), apa) && RujukKe(x, kini) != "selesai"); }
    static bool RujukBoleh(D s, string apa, long kini) { var x = Rujuk(s, apa, kini); return x != null && RujukKe(x, kini) != "tunggu"; }
    public static string MintaRujuk(D s, string apa, string alasan, int menit, long kini) { apa = Rapi(apa); if (apa == "") return "Pilih situs atau aplikasinya."; if ((alasan ?? "").Trim().Length < 5) return "Tulis keperluannya dulu."; if (menit < 5 || menit > 60) return "Isi 5 sampai 60 menit."; if (Rujuk(s, apa, kini) != null) return "Masih ada pengajuan untuk " + apa + "."; var L = Inti.LD(s, "rujuk").Where(x => Inti.N(x, "minta") > kini - 14 * 86400000L).Cast<object>().ToList(); L.Add(new D { { "id", "r" + kini.ToString("x") }, { "apa", apa }, { "alasan", alasan.Trim().Length > 200 ? alasan.Trim().Substring(0, 200) : alasan.Trim() }, { "menit", menit }, { "minta", kini }, { "siap", kini + Tunda(Syarat(s)) * 60000L }, { "mulai", 0L } }); s["rujuk"] = L; return null; }
    // Dipanggil saat situsnya benar-benar dibuka. true kalau waktunya baru mulai.
    public static bool BukaRujuk(D s, string apa, long kini) { var x = Rujuk(s, apa, kini); if (x == null || RujukKe(x, kini) != "siap") return false; x["mulai"] = kini; return true; }
    public static bool BatalRujuk(D s, string i, long kini) { var x = Inti.LD(s, "rujuk").FirstOrDefault(q => Inti.T(q, "id") == i && RujukKe(q, kini) != "selesai"); if (x == null) return false; x["batal"] = true; x["akhir"] = kini; return true; }
    // Melonggarkan tantangan catur: mematikan, mempersingkat, atau mengurangi daftarnya. Ini harus lewat jeda dulu.
    static bool LonggarMisi(List<Misi> a, List<Misi> b) { for (int i = 0; i < 3; i++) if (b[i].Menit < a[i].Menit || b[i].Hadiah > a[i].Hadiah || b[i].Lanjut > a[i].Lanjut || (a[i].Menit > 0 && !Sama(a[i].Nama, b[i].Nama))) return true; return false; }
    public static bool Longgar(D lama, D baru) { if (!Aktif(lama)) return false; if (!Aktif(baru)) return true; return Tunda(baru) < Tunda(lama) || GratisMenit(baru) > GratisMenit(lama) || Persen(baru) > Persen(lama) || LonggarMisi(DaftarMisi(lama), DaftarMisi(baru)); }
    public static int Tunda(D y) { return Atau(y, "tunda", 5) == 1 ? 1 : 5; }
    public static D Syarat(D s) { return Anak(s, "syarat"); }
    public static D SyaratBaru(D m) { var o = new D { { "aktif", Aktif(m) }, { "tunda", Tunda(m) }, { "gratis", GratisMenit(m) }, { "batas", Persen(m) }, { "misi", DaftarMisi(m).Select((x, i) => (object)new D { { "nama", x.Nama }, { "aktif", x.Menit > 0 }, { "menit", x.Menit > 0 ? x.Menit : i == 2 ? 60 : 30 }, { "hadiah", x.Hadiah }, { "lanjut", x.Lanjut } }).ToList() } }; o["untuk"] = m == null || !m.ContainsKey("untuk") ? new List<object> { "YouTube" } : Inti.LS(m, "untuk").Where(x => x.Trim() != "").Take(30).Cast<object>().ToList(); return o; }
    // Sisa detik main catur sampai 15 menit berikutnya lengkap, dan alamat situs yang menunggu.
    public static double SisaCatur(D s, long kini) { var c = Anak(s, "catur"); var t = Tgl(kini); return Math.Max(1, (BLOK - Math.Floor(HariC(s, "ct", "cn", t)) % BLOK) * 60 - (Inti.T(c, "dt") == t ? Angka(c, "detik") : 0)); }
    public static bool SyaratCatur(D s) { return Aktif(Anak(s, "syarat")); }
    public static string UntukCatur(D s) { var y = Anak(s, "syarat"); var U = y == null || !y.ContainsKey("untuk") ? new List<string>() : Inti.LS(y, "untuk"); var u = U.FirstOrDefault(x => x.Trim().TrimEnd('*') != ""); return u == null ? "YouTube" : u.Trim().TrimEnd('*'); }
    public static string Alamat(string nama) { var n = (nama ?? "").Trim().TrimEnd('*').ToLowerInvariant().Replace(" ", ""); if (n == "x") n = "x.com"; if (n.Contains(".")) return System.Text.RegularExpressions.Regex.IsMatch(n, "^[a-z0-9-]+([.][a-z0-9-]+)+(/[a-z0-9/_-]*)?$") ? "https://" + n : ""; return System.Text.RegularExpressions.Regex.IsMatch(n, "^[a-z0-9-]+$") ? "https://www." + n + ".com/" : ""; }
    // ---- hiburan berwaktu. Setiap membuka hiburan, pilih dulu berapa menit. Setelah habis, situsnya ditutup.
    static string Rapi(string t) { return (t ?? "").Trim().TrimEnd('*').Trim(); }
    static bool Sama(string a, string b) { return string.Equals(Rapi(a), Rapi(b), StringComparison.OrdinalIgnoreCase); }
    // Semua hiburan memakai jatah yang sama, kecuali aturannya dimatikan.
    public static bool Butuh(D s, string apa) { return SyaratCatur(s); }
    public static D Nonton(D s, string apa, long kini) { return Inti.LD(s, "nonton").FirstOrDefault(x => Sama(Inti.T(x, "apa"), apa) && Inti.N(x, "tutup") > kini); }
    public static int Maks(D s, string apa, long kini) { if (Butuh(s, apa)) return Math.Max(1, Math.Min(180, Gratis(s, kini))); return !Aktif(Anak(s, "penalti")) ? 180 : (int)Math.Max(1, Math.Min(180, Math.Floor(Jatah(s, kini)))); }
    public static List<int> Pilihan(D s, string apa, long kini) { int m = Maks(s, apa, kini); var R = new[] { 10, 15, 30, 45, 60 }.Where(x => x <= m).ToList(); if (R.Count == 0) R.Add(m); return R; }
    public static string MulaiNonton(D s, string apa, int menit, long kini) { int maks = Maks(s, apa, kini); bool bt = Butuh(s, apa); if (bt && Gratis(s, kini) == 0) return "Jatah hari ini habis."; if (menit < 1 || menit > maks) return "Isi 1 sampai " + maks + " menit."; int g = bt ? Math.Min(menit, Hitungan(s, kini).Ada) : 0; var L = Inti.LD(s, "nonton").Where(x => !Sama(Inti.T(x, "apa"), apa)).Cast<object>().ToList(); L.Add(new D { { "apa", Rapi(apa) }, { "mulai", kini }, { "tutup", kini + menit * 60000L }, { "menit", menit }, { "gratis", g } }); s["nonton"] = L; return null; }
    // Mengambil yang waktunya habis. Jatahnya dipotong sebanyak menit yang benar-benar dipakai.
    public static List<string> SelesaiNonton(D s, long kini) { var L = Inti.LD(s, "nonton"); var H = L.Where(x => Inti.N(x, "tutup") <= kini).ToList(); if (H.Count == 0) return new List<string>(); s["nonton"] = L.Where(x => Inti.N(x, "tutup") > kini).Cast<object>().ToList(); foreach (var x in H.Where(q => Butuh(s, Inti.T(q, "apa")))) { long pakai = Math.Max(1, Math.Min(Inti.N(x, "menit"), (Inti.N(x, "tutup") - Inti.N(x, "mulai") + 59999) / 60000)); var c = Anak(s, "catur"); if (c == null) s["catur"] = c = new D(); long g = Math.Min(pakai, Inti.N(x, "gratis")); var t = Tgl(Inti.N(x, "mulai")); if (g > 0) Naik(c, "gt", "gn", t, HariC(s, "gt", "gn", t) + g); if (pakai > g) Naik(c, "xt", "xn", t, HariC(s, "xt", "xn", t) + pakai - g); } return H.Select(x => Inti.T(x, "apa")).ToList(); }
    public static void AkhiriNonton(D s, string apa, long kini) { foreach (var x in Inti.LD(s, "nonton")) if (Sama(Inti.T(x, "apa"), apa)) x["tutup"] = kini; }
    public static void TundaNonton(D s, long ms) { foreach (var x in Inti.LD(s, "nonton")) { x["mulai"] = Inti.N(x, "mulai") + ms; x["tutup"] = Inti.N(x, "tutup") + ms; } }
    static bool Jendela(D j, long kini, out long akhir) { akhir = 0; var t = Inti.Lokal(kini); foreach (var g in new[] { 0, -1 }) { DateTime a, b; if (Inti.Jendela(j, t.Date.AddDays(g), out a, out b) && a <= t && t < b) { akhir = Inti.Ms(b); return true; } } return false; }
    public static bool Berjalan(D b, long kini) { long z; return Inti.B(b, "aktif") && Jendela(b, kini, out z); }
    // Situs buatan sendiri yang sedang dibuka, dikenali dari kata di judul tabnya.
    public static string Platform(D s, string judul) { if (string.IsNullOrEmpty(judul) || System.Text.RegularExpressions.Regex.IsMatch(judul, @"\b(Notion|Claude|YouTube|GitHub|Google Search|Penelusuran Google|Gmail)\b", System.Text.RegularExpressions.RegexOptions.IgnoreCase)) return null; foreach (var x in Inti.LD(s, "platform")) { var k = Inti.T(x, "kata").Trim(); if (!Inti.B(x, "hapus") && k.Length > 2 && judul.IndexOf(k, StringComparison.OrdinalIgnoreCase) >= 0) return Inti.T(x, "id"); } return null; }
    // Hiburan: situs dan aplikasi di daftar tahan.
    public static string Hiburan(D s, string exe, string judul, long kini) { return Inti.Cocok(s, exe, judul, Inti.LS(s, "situs"), Inti.LS(s, "app"), 0); }
    public static Tahanan Cek(D s, string exe, string judul, long kini) { var a = CekSemua(s, exe, judul, kini); return a != null && RujukBoleh(s, a.Apa, kini) ? null : a; }
    static Tahanan CekSemua(D s, string exe, string judul, long kini) {
      var k = Inti.Sekarang(s, kini); if (k != null) { var a = Inti.Tahan(s, exe, judul, kini); if (a != null) return new Tahanan { Apa = a, Jenis = "kerja", Judul = a.TrimEnd('*') + " ditahan", Pesan = k.Jeda > 0 ? k.Nama + " sedang dijeda" : k.Henti ? k.Nama + " masih berjalan" : k.Nama + " masih berjalan. Selesai dalam", Sampai = k.Henti || k.Jeda > 0 ? 0 : k.Akhir }; }
      foreach (var b in Inti.LD(s, "blokir")) { long z; if (!Inti.B(b, "aktif") || !Jendela(b, kini, out z)) continue; var st = Inti.LS(b, "situs"); var ap = Inti.LS(b, "app"); bool umum = st.Count + ap.Count == 0; var a = Inti.Cocok(s, exe, judul, umum ? Inti.LS(s, "situs") : st, umum ? Inti.LS(s, "app") : ap, kini); if (a != null) return new Tahanan { Apa = a, Jenis = "jadwal", Judul = a.TrimEnd('*') + " sedang diblokir", Pesan = Inti.T(b, "nama", "Jadwal blokir") + ". Terbuka lagi dalam", Sampai = z }; }
      var h = Inti.Cocok(s, exe, judul, Inti.LS(s, "situs"), Inti.LS(s, "app"), kini); if (h == null) return null;
      bool bt = Butuh(s, h), sedang = Nonton(s, h, kini) != null; var p = Anak(s, "penalti"); if (!bt && Aktif(p) && Jatah(s, kini) <= 0) { double kurang = Math.Ceiling(Math.Max(5, (5 - Jatah(s, kini)) * 60 / Math.Max(1, Atau(p, "per", 30)))); return new Tahanan { Apa = h, Jenis = "jatah", Judul = "Jatah hiburan habis", Pesan = Kena(s, kini) ? "Target fokus kemarin belum tercapai, jadi bekal hari ini nol. Fokus dulu" : "Buka lagi dengan fokus", Sampai = -(long)Math.Min(600, kurang) }; }
      if (bt && !sedang && Gratis(s, kini) == 0) { var q = Hitungan(s, kini); if (q.Kini >= 0) { var m = q.M[q.Kini]; int r = SisaBelajar(s, kini), z = Tambah(s, q, r, true); return new Tahanan { Apa = h, Jenis = "belajar", Judul = Label(m.Nama) + " dulu", Pesan = "Sudah " + (int)Math.Floor(q.N[q.Kini]) + " dari " + m.Menit + " menit hari ini, boleh dicicil" + (z > 0 ? ". Setelah itu terbuka " + z + " menit" : ""), Sampai = -r }; }
        return new Tahanan { Apa = h, Jenis = "batas", Judul = "Batas " + Persen(Syarat(s)) + "% sudah terpakai", Pesan = "Belajar " + (int)Math.Floor(q.N[3]) + " menit hari ini membuka " + q.Boleh + " menit. Setiap 50 menit belajar menambah " + Bagian(Syarat(s), 50) + " menit", Sampai = 0 }; }
      if (sedang) return null; return new Tahanan { Apa = h, Jenis = "pilih", Judul = "Buka " + Rapi(h) + " berapa menit?", Pesan = "", Sampai = 0 }; }
  }
}
