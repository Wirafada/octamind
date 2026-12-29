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
    public static double Jatah(D s, long kini) { var p = Anak(s, "penalti"); double awal = Atau(p, "awal", 30), per = Atau(p, "per", 30); var kemarin = Tgl(kini, -1); if (Hari(s, kemarin) != null && Fokus(s, kemarin) < Atau(p, "target", 60)) awal = 0; return awal + Fokus(s, Tgl(kini)) * per / 60 - Angka(Hari(s, Tgl(kini)), "main") / 60; }
    // Selama fokus, jatah boleh diperketat tapi tidak boleh dilonggarkan.
    public static bool LonggarJatah(D lama, D baru) { D a = Anak(lama, "penalti"), b = Anak(baru, "penalti"); if (!Aktif(a)) return false; return !Aktif(b) || Atau(b, "awal", 30) > Atau(a, "awal", 30) || Atau(b, "per", 30) > Atau(a, "per", 30) || Atau(b, "target", 60) < Atau(a, "target", 60); }
    public static bool Kena(D s, long kini) { var k = Tgl(kini, -1); return Hari(s, k) != null && Fokus(s, k) < Atau(Anak(s, "penalti"), "target", 60); }
    // ---- catur
    public static bool Catur(string exe, string judul) { var j = (judul ?? "").ToLowerInvariant(); if (Inti.Browser(exe)) return (j.Contains("chess") || j.Contains("catur")) && !j.Contains("youtube"); return (exe ?? "").ToLowerInvariant().Contains("chess"); }
    // Saat giliranmu, judul halaman catur berganti dan nama situsnya bisa hilang.
    public static bool Giliran(string judul) { var j = (judul ?? "").ToLowerInvariant(); return !j.Contains("youtube") && new[] { "your move", "your turn", "giliran" }.Any(j.Contains); }
    // Misi harian, berurutan: gratis di awal hari, lalu setiap misi yang selesai membuka menit baru tanpa jeda dan catur. Setelah semua misi selesai, belajar lagi menambah menit menurut Lanjut (menit per 30 menit), dan jeda atau catur kembali berlaku. Hitungannya boleh dicicil dan mulai lagi tiap hari.
    public class Misi { public string Nama; public int Menit, Hadiah, Lanjut; }
    class Hitung { public List<Misi> M; public double[] N; public int Kini, Jatah, Ada; }
    static int Batas(D o, string k, int bawaan, int maks) { return (int)Math.Max(0, Math.Min(maks, Atau(o, k, bawaan))); }
    public static int GratisMenit(D y) { return Batas(y, "gratis", 30, 60); }
    static Misi BuatMisi(string n, int m, int h, int l) { return new Misi { Nama = n, Menit = m, Hadiah = h, Lanjut = l }; }
    // Selalu tiga misi, urutannya tetap. Menit nol berarti misinya dimatikan.
    public static List<Misi> DaftarMisi(D y) {
      var R = new List<Misi> { BuatMisi("Jepang", 30, 30, 10), BuatMisi("Inggris", 30, 30, 10), BuatMisi("Menggambar", 60, 30, 15) }; if (y != null && y.ContainsKey("misi")) { int i = 0; foreach (var x in Inti.LD(y, "misi").Take(3)) { var r = R[i++]; var n = Inti.T(x, "nama").Trim(); if (n != "") r.Nama = n; r.Menit = Aktif(x) ? Batas(x, "menit", r.Menit, 180) : 0; r.Hadiah = Batas(x, "hadiah", r.Hadiah, 180); r.Lanjut = Batas(x, "lanjut", r.Lanjut, 30); } return R; }
      var b = y == null ? null : Anak(y, "belajar"); if (b == null) return R; if (!Aktif(b)) { foreach (var r in R) r.Menit = 0; return R; } var t = Inti.T(b, "nama").Trim(); if (t != "") R[0].Nama = t; R[0].Menit = Batas(b, "menit", 30, 180); return R; }
    public static string Label(string n) { var r = n.ToLowerInvariant(); return r == "inggris" ? "Speaking Inggris" : r == "menggambar" ? "Menggambar" : "Belajar bahasa " + n; }
    static readonly Dictionary<string, string[]> LAIN = new Dictionary<string, string[]> { { "jepang", new[] { "japan", "nihongo", "jlpt" } }, { "inggris", new[] { "english", "speaking", "ielts", "toefl" } }, { "menggambar", new[] { "gambar", "drawing", "sketsa", "sketch", "ilustrasi" } } };
    public static bool SamaBelajar(string t, string nama) { t = (t ?? "").ToLowerInvariant(); nama = nama.ToLowerInvariant(); string[] L; return t.Contains(nama) || (LAIN.TryGetValue(nama, out L) && L.Any(t.Contains)); }
    static double HariC(D s, string t, string n, string tgl) { var c = Anak(s, "catur"); return Inti.T(c, t) == tgl ? Angka(c, n) : 0; }
    // Kunci catatan harian: menit yang dipakai, menit tiap misi, dan semua menit fokus.
    static readonly string[][] HARIAN = { new[] { "gt", "gn" }, new[] { "jt", "jn" }, new[] { "jt2", "jn2" }, new[] { "jt3", "jn3" }, new[] { "ft", "fn" } };
    public static string TandaHari(D c) { return string.Join("|", HARIAN.Select(k => Inti.T(c, k[0]) + Inti.T(c, k[1]))); }
    // Nomor misi untuk satu catatan fokus, atau -1. Namanya dilihat dulu, lalu bidangnya, lalu kartu galeri di kategorinya.
    static Func<string, string, string, int> Penyaring(D s) { var M = DaftarMisi(Syarat(s)); Func<string, int> C = t => M.FindIndex(m => SamaBelajar(t, m.Nama)); var B = Inti.LD(s, "bidang").GroupBy(x => Inti.T(x, "id")).ToDictionary(g => g.Key, g => C(Inti.T(g.First(), "n"))); var G = new Dictionary<string, int>(); foreach (var x in Inti.LD(s, "sistem").Where(x => Inti.T(x, "c") == "utang" && !Inti.B(x, "hapus"))) { int i = C(Inti.T(x, "n")); if (i >= 0) foreach (var g in Inti.LS(x, "kt")) if (!G.ContainsKey(g)) G[g] = i; }
      return (t, b, g) => { int i = C(t); if (i >= 0) return i; if (B.TryGetValue(b ?? "", out i) && i >= 0) return i; return G.TryGetValue(g ?? "", out i) ? i : -1; }; }
    // Fokus untuk misi boleh berhenti kapan saja, karena misinya memang dicicil.
    public static bool Luwes(D s, string nama, string bidang, string kartu) { if (!SyaratCatur(s)) return false; int i = Penyaring(s)(nama ?? "", bidang ?? "", kartu ?? ""); return i >= 0 && DaftarMisi(Syarat(s))[i].Menit > 0; }
    // Menit fokus hari ini: tiga misi, lalu semuanya.
    static double[] BelajarSini(D s, string tgl) { var cocok = Penyaring(s); var N = new double[4]; foreach (var w in Inti.LD(s, "waktu").Where(w => !Inti.B(w, "hapus") && Inti.T(w, "j", "fokus") == "fokus" && Tgl(Inti.N(w, "m")) == tgl)) { double n = Angka(w, "n"); N[3] += n; int i = cocok(Inti.T(w, "t"), Inti.T(w, "b"), Inti.T(w, "g")); if (i >= 0) N[i] += n; } return N; }
    static Hitung Hitungan(D s, long kini) {
      var y = Syarat(s); var t = Tgl(kini); var N = BelajarSini(s, t); for (int i = 0; i < 4; i++) N[i] = Math.Max(N[i], HariC(s, HARIAN[i + 1][0], HARIAN[i + 1][1], t)); var h = new Hitung { M = DaftarMisi(y), N = N, Kini = -1, Jatah = GratisMenit(y) }; bool ada = false;
      for (int i = 0; i < 3; i++) { if (h.M[i].Menit == 0) continue; ada = true; if (N[i] + 0.01 < h.M[i].Menit) { h.Kini = i; break; } h.Jatah += h.M[i].Hadiah; }
      if (ada && h.Kini < 0) { double l = Math.Max(0, N[3] - N[0] - N[1] - N[2]) * 10; for (int i = 0; i < 3; i++) l += Math.Max(0, N[i] - h.M[i].Menit) * h.M[i].Lanjut; h.Jatah += (int)Math.Floor(l / 30 + 0.01); }
      h.Ada = (int)Math.Max(0, h.Jatah - HariC(s, "gt", "gn", t)); return h; }
    // Misi yang sedang ditunggu, atau null kalau semuanya selesai.
    public static Misi MisiKini(D s, long kini) { if (!SyaratCatur(s)) return null; var h = Hitungan(s, kini); return h.Kini < 0 ? null : h.M[h.Kini]; }
    public static double Belajar(D s, long kini) { var h = Hitungan(s, kini); return h.Kini < 0 ? 0 : h.N[h.Kini]; }
    public static int SisaBelajar(D s, long kini) { if (!SyaratCatur(s)) return 0; var h = Hitungan(s, kini); return h.Kini < 0 ? 0 : (int)Math.Ceiling(h.M[h.Kini].Menit - h.N[h.Kini]); }
    public static bool Sudah(D s, long kini) { return MisiKini(s, kini) == null; }
    public static int Gratis(D s, long kini) { return !SyaratCatur(s) ? 0 : Hitungan(s, kini).Ada; }
    public static bool Bisa(D s, long kini) { return Gratis(s, kini) > 0 || (Terbuka(s, kini) && Sudah(s, kini)); }
    // Angka hari ini hanya bisa naik, jadi aman digabung dari laptop dan HP kapan saja.
    static bool Naik(D c, string t, string n, string tgl, double v) { int b = string.CompareOrdinal(tgl, Inti.T(c, t)); if (b < 0 || v <= 0 || (b == 0 && v <= Angka(c, n))) return false; c[t] = tgl; c[n] = Math.Min(1440, v); return true; }
    public static bool CatatBelajar(D s, long kini) { var t = Tgl(kini); var N = BelajarSini(s, t); bool ubah = false; for (int i = 0; i < 4; i++) { var k = HARIAN[i + 1]; if (N[i] <= HariC(s, k[0], k[1], t)) continue; var c = Anak(s, "catur"); if (c == null) s["catur"] = c = new D(); ubah |= Naik(c, k[0], k[1], t, N[i]); } return ubah; }
    static bool GabungHari(D s, D r, long kini) { var esok = Tgl(kini, 1); bool ubah = false; foreach (var k in HARIAN) { var t = Inti.T(r, k[0]); if (!System.Text.RegularExpressions.Regex.IsMatch(t, @"^\d{4}-\d\d-\d\d$") || string.CompareOrdinal(t, esok) > 0) continue; var c = Anak(s, "catur"); if (c == null) s["catur"] = c = new D(); ubah |= Naik(c, k[0], k[1], t, Angka(r, k[1])); } return ubah; }
    public static string DuluBelajar(D s, long kini) { var m = MisiKini(s, kini); if (m == null) return ""; var l = Label(m.Nama); return char.ToLowerInvariant(l[0]) + l.Substring(1) + " " + SisaBelajar(s, kini) + " menit lagi"; }
    // Keterangan di pilihan menit, dan di layar setelah waktunya habis.
    public static string Harga(D s, string apa, int menit, long kini) { int ada = Gratis(s, kini), g = Math.Min(menit, ada); if (g <= 0) return Tebusan(apa, menit); if (g < menit) return g + " menit gratis, sisanya " + Tebusan(apa, menit - g); return "Gratis. Sisa jatah hari ini " + ada + " menit" + (Sudah(s, kini) ? "" : ". Setelah itu, " + DuluBelajar(s, kini)); }
    public static string Habis(D s, string apa, long kini) { if (!Butuh(s, apa)) return "Istirahatkan matamu sebentar"; int g = Gratis(s, kini); if (g > 0) return "Jatah gratis hari ini masih " + g + " menit"; if (!Sudah(s, kini)) return "Jatah gratis habis. Berikutnya, " + DuluBelajar(s, kini); if (Terbuka(s, kini)) return "Berikutnya memakai tebusan"; return "Tebus dengan catur " + (long)Math.Ceiling(SisaCatur(s) / 60) + " menit, atau tunggu sampai pukul " + Inti.Lokal(Inti.N(Anak(s, "catur"), "sampai")).ToString("HH.mm", System.Globalization.CultureInfo.InvariantCulture); }
    // Tebusan: hiburan dibayar setelah dipakai. 1 menit = 1 poin, ditebus catur setengahnya, atau terkunci dua kali lamanya. Mana yang lebih dulu.
    public static long CaturUntuk(long menit) { return (menit + 1) / 2; }
    static string Durasi(long m) { return m < 60 ? m + " menit" : m / 60 + " jam" + (m % 60 > 0 ? " " + m % 60 + " menit" : ""); }
    public static string Tebusan(string apa, long menit) { return menit + " poin. Setelah selesai, " + Rapi(apa) + " terkunci " + Durasi(menit * 2) + ", atau tebus dengan catur " + Durasi(CaturUntuk(menit)); }
    static void Lunas(D c, long kini) { if (Inti.N(c, "utang") > 0) c["u"] = kini; c["utang"] = 0; c["sampai"] = 0; c["detik"] = 0; }
    // Tebusan bersama laptop dan HP. g: tanda tebusan, u: waktu berubah, kg: tebusan terakhir yang sudah diketahui perangkat lain. Yang terbaru dipakai, tetapi tebusan yang belum sempat dikirim tetap ditambahkan.
    public static bool TerimaTebus(D s, D r, long kini) { bool a = GabungHari(s, r, kini); return TerimaUtang(s, r, kini) || a; }
    static bool TerimaUtang(D s, D r, long kini) { long u = Inti.N(r, "u"); if (u <= 0 || u > kini + 86400000) return false; var c = Anak(s, "catur"); if (c == null) s["catur"] = c = new D(); if (u <= Inti.N(c, "u")) return false; bool buka = Terbuka(s, kini); long saya = !buka && Inti.T(c, "g") != "" && Inti.T(c, "g") != Inti.T(c, "kg") && Inti.T(c, "g") != Inti.T(r, "g") ? Inti.N(c, "utang") : 0; string gs = Inti.T(c, "g");
      c["utang"] = Math.Max(0, Math.Min(600, Inti.N(r, "utang"))); c["sampai"] = Math.Min(kini + 72000000, Inti.N(r, "sampai")); c["detik"] = Math.Max(0, Angka(r, "detik")); c["g"] = Inti.T(r, "g"); c["kg"] = Inti.T(r, "g"); c["u"] = u; if (saya > 0) { bool sisa = !Terbuka(s, kini); if (!sisa) c["detik"] = 0; c["utang"] = (sisa ? Inti.N(c, "utang") : 0) + saya; c["sampai"] = Math.Max(kini, Inti.N(c, "sampai")) + saya * 120000; c["g"] = gs; c["u"] = Math.Max(kini, u + 1); }
      if (buka && !Terbuka(s, kini)) foreach (var x in Inti.LD(s, "nonton")) if (Butuh(s, Inti.T(x, "apa")) && Inti.N(x, "gratis") < Inti.N(x, "menit")) x["tutup"] = Math.Min(kini, Inti.N(x, "tutup")); return true; }
    // Mengembalikan true saat tebusannya baru saja lunas.
    public static bool Bermain(D s, double detik, long kini) { Pakai(s, "catur", detik, kini); if (Terbuka(s, kini)) return false; var c = Anak(s, "catur"); double n = Angka(c, "detik") + detik; if (n < CaturUntuk(Inti.N(c, "utang")) * 60) { if (Math.Floor(n / 60) > Math.Floor(Angka(c, "detik") / 60)) c["u"] = kini; c["detik"] = Math.Round(n, 1); return false; } Lunas(c, kini); return true; }
    // Melonggarkan tantangan catur: mematikan, mempersingkat, atau mengurangi daftarnya. Ini harus lewat jeda dulu.
    static List<string> Untuk(D y) { return (y == null || !y.ContainsKey("untuk") ? new List<string> { "YouTube" } : Inti.LS(y, "untuk")).Select(x => x.Trim().TrimEnd('*').ToLowerInvariant()).Where(x => x != "").ToList(); }
    static bool LonggarMisi(List<Misi> a, List<Misi> b) { for (int i = 0; i < 3; i++) if (b[i].Menit < a[i].Menit || b[i].Hadiah > a[i].Hadiah || b[i].Lanjut > a[i].Lanjut || (a[i].Menit > 0 && !Sama(a[i].Nama, b[i].Nama))) return true; return false; }
    public static bool Longgar(D lama, D baru) { if (!Aktif(lama)) return false; if (!Aktif(baru)) return true; var b = Untuk(baru); return Tunda(baru) < Tunda(lama) || GratisMenit(baru) > GratisMenit(lama) || LonggarMisi(DaftarMisi(lama), DaftarMisi(baru)) || Untuk(lama).Any(x => !b.Contains(x)); }
    public static int Tunda(D y) { return Atau(y, "tunda", 5) == 1 ? 1 : 5; }
    public static D Syarat(D s) { return Anak(s, "syarat"); }
    public static D SyaratBaru(D m) { var o = new D { { "aktif", Aktif(m) }, { "tunda", Tunda(m) }, { "gratis", GratisMenit(m) }, { "misi", DaftarMisi(m).Select((x, i) => (object)new D { { "nama", x.Nama }, { "aktif", x.Menit > 0 }, { "menit", x.Menit > 0 ? x.Menit : i == 2 ? 60 : 30 }, { "hadiah", x.Hadiah }, { "lanjut", x.Lanjut } }).ToList() } }; o["untuk"] = m == null || !m.ContainsKey("untuk") ? new List<object> { "YouTube" } : Inti.LS(m, "untuk").Where(x => x.Trim() != "").Take(30).Cast<object>().ToList(); return o; }
    // Sisa detik main catur sebelum situsnya terbuka, dan alamat situs yang menunggu.
    public static double SisaCatur(D s) { var c = Anak(s, "catur"); return Math.Max(0, CaturUntuk(Inti.N(c, "utang")) * 60 - Angka(c, "detik")); }
    public static bool SyaratCatur(D s) { return Aktif(Anak(s, "syarat")); }
    public static string UntukCatur(D s) { var y = Anak(s, "syarat"); var U = y == null || !y.ContainsKey("untuk") ? new List<string>() : Inti.LS(y, "untuk"); var u = U.FirstOrDefault(x => x.Trim().TrimEnd('*') != ""); return u == null ? "YouTube" : u.Trim().TrimEnd('*'); }
    public static string Alamat(string nama) { var n = (nama ?? "").Trim().TrimEnd('*').ToLowerInvariant().Replace(" ", ""); if (n == "x") n = "x.com"; if (n.Contains(".")) return System.Text.RegularExpressions.Regex.IsMatch(n, "^[a-z0-9-]+([.][a-z0-9-]+)+(/[a-z0-9/_-]*)?$") ? "https://" + n : ""; return System.Text.RegularExpressions.Regex.IsMatch(n, "^[a-z0-9-]+$") ? "https://www." + n + ".com/" : ""; }
    public static bool Terbuka(D s, long kini) { var c = Anak(s, "catur"); return !SyaratCatur(s) || Inti.N(c, "utang") <= 0 || Inti.N(c, "sampai") <= kini; }
    // ---- hiburan berwaktu. Setiap membuka hiburan, pilih dulu berapa menit. Setelah habis, situsnya ditutup.
    static string Rapi(string t) { return (t ?? "").Trim().TrimEnd('*').Trim(); }
    static bool Sama(string a, string b) { return string.Equals(Rapi(a), Rapi(b), StringComparison.OrdinalIgnoreCase); }
    public static bool Butuh(D s, string apa) { var y = Anak(s, "syarat"); return Aktif(y) && Untuk(y).Contains(Rapi(apa).ToLowerInvariant()); }
    public static D Nonton(D s, string apa, long kini) { return Inti.LD(s, "nonton").FirstOrDefault(x => Sama(Inti.T(x, "apa"), apa) && Inti.N(x, "tutup") > kini); }
    // Situs yang dibayar dengan tebusan bebas dipilih sampai 3 jam. Yang lain tidak melebihi sisa jatah hiburan hari ini.
    public static int Maks(D s, string apa, long kini) { if (Butuh(s, apa) && !(Terbuka(s, kini) && Sudah(s, kini))) return Math.Max(1, Gratis(s, kini)); return Butuh(s, apa) || !Aktif(Anak(s, "penalti")) ? 180 : (int)Math.Max(1, Math.Min(180, Math.Floor(Jatah(s, kini)))); }
    public static List<int> Pilihan(D s, string apa, long kini) { int m = Maks(s, apa, kini); var R = new[] { 10, 15, 30, 45, 60 }.Where(x => x <= m).ToList(); if (R.Count == 0) R.Add(m); return R; }
    public static string MulaiNonton(D s, string apa, int menit, long kini) { int maks = Maks(s, apa, kini); if (menit < 1 || menit > maks) return "Isi 1 sampai " + maks + " menit."; bool bt = Butuh(s, apa); int g = bt ? Math.Min(menit, Gratis(s, kini)) : 0; if (bt && g == 0 && !Sudah(s, kini)) return Label(MisiKini(s, kini).Nama) + " dulu."; if (bt && g == 0 && !Terbuka(s, kini)) return "Tebus dulu dengan catur."; var L = Inti.LD(s, "nonton").Where(x => !Sama(Inti.T(x, "apa"), apa)).Cast<object>().ToList(); long tutup = kini + menit * 60000L; L.Add(new D { { "apa", Rapi(apa) }, { "mulai", kini }, { "tutup", tutup }, { "menit", menit }, { "gratis", g } }); s["nonton"] = L; var c = Anak(s, "catur"); if (bt && c != null && Terbuka(s, kini)) Lunas(c, kini); return null; }
    // Mengambil yang waktunya habis. Tebusannya dihitung dari menit yang benar-benar dipakai.
    public static List<string> SelesaiNonton(D s, long kini) { var L = Inti.LD(s, "nonton"); var H = L.Where(x => Inti.N(x, "tutup") <= kini).ToList(); if (H.Count == 0) return new List<string>(); s["nonton"] = L.Where(x => Inti.N(x, "tutup") > kini).Cast<object>().ToList(); foreach (var x in H.Where(q => Butuh(s, Inti.T(q, "apa")))) { long pakai = Math.Max(1, Math.Min(Inti.N(x, "menit"), (Inti.N(x, "tutup") - Inti.N(x, "mulai") + 59999) / 60000)); var c = Anak(s, "catur"); if (c == null) s["catur"] = c = new D(); long g = Math.Min(pakai, Inti.N(x, "gratis")); if (g > 0) { var t = Tgl(Inti.N(x, "mulai")); Naik(c, "gt", "gn", t, HariC(s, "gt", "gn", t) + g); pakai -= g; } if (pakai <= 0) continue; c["utang"] = Inti.N(c, "utang") + pakai; c["sampai"] = Math.Max(kini, Inti.N(c, "sampai")) + pakai * 120000; c["detik"] = 0; c["u"] = kini; c["g"] = "l" + kini; } return H.Select(x => Inti.T(x, "apa")).ToList(); }
    public static void AkhiriNonton(D s, string apa, long kini) { foreach (var x in Inti.LD(s, "nonton")) if (Sama(Inti.T(x, "apa"), apa)) x["tutup"] = kini; }
    public static void TundaNonton(D s, long ms) { foreach (var x in Inti.LD(s, "nonton")) { x["mulai"] = Inti.N(x, "mulai") + ms; x["tutup"] = Inti.N(x, "tutup") + ms; } }
    static bool Jendela(D j, long kini, out long akhir) { akhir = 0; var t = Inti.Lokal(kini); foreach (var g in new[] { 0, -1 }) { DateTime a, b; if (Inti.Jendela(j, t.Date.AddDays(g), out a, out b) && a <= t && t < b) { akhir = Inti.Ms(b); return true; } } return false; }
    public static bool Berjalan(D b, long kini) { long z; return Inti.B(b, "aktif") && Jendela(b, kini, out z); }
    // Situs buatan sendiri yang sedang dibuka, dikenali dari kata di judul tabnya.
    public static string Platform(D s, string judul) { if (string.IsNullOrEmpty(judul) || System.Text.RegularExpressions.Regex.IsMatch(judul, @"\b(Notion|Claude|YouTube|GitHub|Google Search|Penelusuran Google|Gmail)\b", System.Text.RegularExpressions.RegexOptions.IgnoreCase)) return null; foreach (var x in Inti.LD(s, "platform")) { var k = Inti.T(x, "kata").Trim(); if (!Inti.B(x, "hapus") && k.Length > 2 && judul.IndexOf(k, StringComparison.OrdinalIgnoreCase) >= 0) return Inti.T(x, "id"); } return null; }
    // Hiburan: situs dan aplikasi di daftar tahan.
    public static string Hiburan(D s, string exe, string judul, long kini) { return Inti.Cocok(s, exe, judul, Inti.LS(s, "situs"), Inti.LS(s, "app"), 0); }
    public static Tahanan Cek(D s, string exe, string judul, long kini) {
      var k = Inti.Sekarang(s, kini); if (k != null) { var a = Inti.Tahan(s, exe, judul, kini); if (a != null) return new Tahanan { Apa = a, Jenis = "kerja", Judul = a.TrimEnd('*') + " ditahan", Pesan = k.Jeda > 0 ? k.Nama + " sedang dijeda" : k.Henti ? k.Nama + " masih berjalan" : k.Nama + " masih berjalan. Selesai dalam", Sampai = k.Henti || k.Jeda > 0 ? 0 : k.Akhir }; }
      foreach (var b in Inti.LD(s, "blokir")) { long z; if (!Inti.B(b, "aktif") || !Jendela(b, kini, out z)) continue; var st = Inti.LS(b, "situs"); var ap = Inti.LS(b, "app"); bool umum = st.Count + ap.Count == 0; var a = Inti.Cocok(s, exe, judul, umum ? Inti.LS(s, "situs") : st, umum ? Inti.LS(s, "app") : ap, kini); if (a != null) return new Tahanan { Apa = a, Jenis = "jadwal", Judul = a.TrimEnd('*') + " sedang diblokir", Pesan = Inti.T(b, "nama", "Jadwal blokir") + ". Terbuka lagi dalam", Sampai = z }; }
      var h = Inti.Cocok(s, exe, judul, Inti.LS(s, "situs"), Inti.LS(s, "app"), kini); if (h == null) return null;
      bool bt = Butuh(s, h), sedang = Nonton(s, h, kini) != null; int gr = bt ? Gratis(s, kini) : 0; var p = Anak(s, "penalti"); if (Aktif(p) && Jatah(s, kini) <= 0 && !(bt && (sedang || gr > 0 || !Kena(s, kini)))) { double kurang = Math.Ceiling(Math.Max(5, (5 - Jatah(s, kini)) * 60 / Math.Max(1, Atau(p, "per", 30)))); return new Tahanan { Apa = h, Jenis = "jatah", Judul = "Jatah hiburan habis", Pesan = Kena(s, kini) ? "Target fokus kemarin belum tercapai, jadi bekal hari ini nol. Fokus dulu" : "Buka lagi dengan fokus", Sampai = -(long)Math.Min(600, kurang) }; }
      if (bt && !sedang && gr == 0 && !Sudah(s, kini)) { var m = MisiKini(s, kini); return new Tahanan { Apa = h, Jenis = "belajar", Judul = Label(m.Nama) + " dulu", Pesan = "Sudah " + (int)Math.Floor(Belajar(s, kini)) + " dari " + m.Menit + " menit hari ini, boleh dicicil" + (m.Hadiah > 0 ? ". Setelah itu, " + Rapi(h) + " terbuka " + m.Hadiah + " menit" : ""), Sampai = -SisaBelajar(s, kini) }; }
      if (bt && !sedang && gr == 0 && !Terbuka(s, kini)) { var c = Anak(s, "catur"); return new Tahanan { Apa = h, Jenis = "catur", Judul = Rapi(h) + " terkunci", Pesan = "Tebus dengan catur " + Durasi((long)Math.Ceiling(SisaCatur(s) / 60)) + ", atau tunggu. Terbuka sendiri dalam", Sampai = Inti.N(c, "sampai") }; }
      if (sedang) return null; return new Tahanan { Apa = h, Jenis = "pilih", Judul = "Buka " + Rapi(h) + " berapa menit?", Pesan = "", Sampai = 0 }; }
  }
}
