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
    public static bool Kena(D s, long kini) { var k = Tgl(kini, -1); return Hari(s, k) != null && Fokus(s, k) < Atau(Anak(s, "penalti"), "target", 60); }
    // ---- catur
    public static bool Catur(string exe, string judul) { var j = (judul ?? "").ToLowerInvariant(); if (Inti.Browser(exe)) return (j.Contains("chess") || j.Contains("catur")) && !j.Contains("youtube"); return (exe ?? "").ToLowerInvariant().Contains("chess"); }
    // Saat giliranmu, judul halaman catur berganti dan nama situsnya bisa hilang.
    public static bool Giliran(string judul) { var j = (judul ?? "").ToLowerInvariant(); return !j.Contains("youtube") && new[] { "your move", "your turn", "giliran" }.Any(j.Contains); }
    // Mengembalikan true saat syaratnya baru saja terpenuhi.
    public static bool Bermain(D s, double detik, long kini) { Pakai(s, "catur", detik, kini); var y = Anak(s, "syarat"); if (!Aktif(y)) return false; var c = Anak(s, "catur"); if (c == null) s["catur"] = c = new D(); if (Inti.N(c, "buka") > kini) return false; double n = Angka(c, "detik") + detik; if (n < Atau(y, "menit", 5) * 60) { c["detik"] = Math.Round(n, 1); return false; } c["detik"] = 0; c["buka"] = kini + Atau(y, "jatah", 60) * 60000; return true; }
    // Melonggarkan tantangan catur: mematikan, mempersingkat, atau mengurangi daftarnya. Ini harus lewat jeda dulu.
    static List<string> Untuk(D y) { return (y == null || !y.ContainsKey("untuk") ? new List<string> { "YouTube" } : Inti.LS(y, "untuk")).Select(x => x.Trim().TrimEnd('*').ToLowerInvariant()).Where(x => x != "").ToList(); }
    public static bool Longgar(D lama, D baru) { if (!Aktif(lama)) return false; if (!Aktif(baru)) return true; var b = Untuk(baru); return Atau(baru, "menit", 5) < Atau(lama, "menit", 5) || Atau(baru, "jatah", 60) > Atau(lama, "jatah", 60) || Tunda(baru) < Tunda(lama) || Untuk(lama).Any(x => !b.Contains(x)); }
    public static int Tunda(D y) { return Atau(y, "tunda", 5) == 1 ? 1 : 5; }
    public static D Syarat(D s) { return Anak(s, "syarat"); }
    public static D SyaratBaru(D m) { var o = new D { { "aktif", Aktif(m) }, { "menit", Math.Max(1, Math.Min(60, Atau(m, "menit", 5))) }, { "jatah", Math.Max(5, Math.Min(300, Atau(m, "jatah", 60))) }, { "tunda", Tunda(m) } }; o["untuk"] = m == null || !m.ContainsKey("untuk") ? new List<object> { "YouTube" } : Inti.LS(m, "untuk").Where(x => x.Trim() != "").Take(30).Cast<object>().ToList(); return o; }
    // Sisa detik main catur sebelum situsnya terbuka, dan alamat situs yang menunggu.
    public static double SisaCatur(D s) { return Math.Max(0, Atau(Anak(s, "syarat"), "menit", 5) * 60 - Angka(Anak(s, "catur"), "detik")); }
    public static bool SyaratCatur(D s) { return Aktif(Anak(s, "syarat")); }
    public static string UntukCatur(D s) { var y = Anak(s, "syarat"); var U = y == null || !y.ContainsKey("untuk") ? new List<string>() : Inti.LS(y, "untuk"); var u = U.FirstOrDefault(x => x.Trim().TrimEnd('*') != ""); return u == null ? "YouTube" : u.Trim().TrimEnd('*'); }
    public static string Alamat(string nama) { var n = (nama ?? "").Trim().TrimEnd('*').ToLowerInvariant().Replace(" ", ""); if (n == "x") n = "x.com"; if (n.Contains(".")) return System.Text.RegularExpressions.Regex.IsMatch(n, "^[a-z0-9-]+([.][a-z0-9-]+)+(/[a-z0-9/_-]*)?$") ? "https://" + n : ""; return System.Text.RegularExpressions.Regex.IsMatch(n, "^[a-z0-9-]+$") ? "https://www." + n + ".com/" : ""; }
    // Selama fokus, situsnya tetap tertahan, jadi jatah waktunya baru berjalan setelah fokus selesai.
    public static void TundaBuka(D s, long ms) { var c = Anak(s, "catur"); if (c != null) c["buka"] = Inti.N(c, "buka") + ms; }
    public static bool Terbuka(D s, long kini) { return Inti.N(Anak(s, "catur"), "buka") > kini; }
    // ---- hiburan berwaktu. Setiap membuka hiburan, pilih dulu berapa menit. Setelah habis, situsnya ditutup.
    static string Rapi(string t) { return (t ?? "").Trim().TrimEnd('*').Trim(); }
    static bool Sama(string a, string b) { return string.Equals(Rapi(a), Rapi(b), StringComparison.OrdinalIgnoreCase); }
    public static bool Butuh(D s, string apa) { var y = Anak(s, "syarat"); return Aktif(y) && Untuk(y).Contains(Rapi(apa).ToLowerInvariant()); }
    public static D Nonton(D s, string apa, long kini) { return Inti.LD(s, "nonton").FirstOrDefault(x => Sama(Inti.T(x, "apa"), apa) && Inti.N(x, "tutup") > kini); }
    // Setelah catur pilihannya mengikuti kesepakatan: 30 menit atau jatah penuh. Tidak pernah melebihi sisa jatah hiburan hari ini.
    public static List<int> Pilihan(D s, string apa, long kini) { int jatah = (int)Atau(Anak(s, "syarat"), "jatah", 60); var L = (Butuh(s, apa) ? new[] { 30, jatah }.Where(x => x <= jatah) : new[] { 10, 20, 30, 60 }).Distinct().OrderBy(x => x).ToList(); if (!Aktif(Anak(s, "penalti"))) return L; int sisa = (int)Math.Max(1, Math.Floor(Jatah(s, kini))); var R = L.Where(x => x <= sisa).ToList(); if (R.Count == 0) R.Add(sisa); return R; }
    public static string MulaiNonton(D s, string apa, int menit, long kini) { if (!Pilihan(s, apa, kini).Contains(menit)) return "Pilih lama waktunya dulu."; if (Butuh(s, apa) && !Terbuka(s, kini)) return "Main catur dulu."; var L = Inti.LD(s, "nonton").Where(x => !Sama(Inti.T(x, "apa"), apa)).Cast<object>().ToList(); long tutup = kini + menit * 60000L; L.Add(new D { { "apa", Rapi(apa) }, { "mulai", kini }, { "tutup", tutup }, { "menit", menit } }); s["nonton"] = L; if (Butuh(s, apa)) Anak(s, "catur")["buka"] = tutup; return null; }
    // Mengambil yang waktunya habis. Yang bersyarat catur terkunci lagi sampai catur berikutnya.
    public static List<string> SelesaiNonton(D s, long kini) { var L = Inti.LD(s, "nonton"); var H = L.Where(x => Inti.N(x, "tutup") <= kini).Select(x => Inti.T(x, "apa")).ToList(); if (H.Count == 0) return H; s["nonton"] = L.Where(x => Inti.N(x, "tutup") > kini).Cast<object>().ToList(); var c = Anak(s, "catur"); if (c != null && H.Any(x => Butuh(s, x))) { c["buka"] = 0; c["detik"] = 0; } return H; }
    public static void AkhiriNonton(D s, string apa, long kini) { foreach (var x in Inti.LD(s, "nonton")) if (Sama(Inti.T(x, "apa"), apa)) x["tutup"] = kini; }
    public static void TundaNonton(D s, long ms) { foreach (var x in Inti.LD(s, "nonton")) { x["mulai"] = Inti.N(x, "mulai") + ms; x["tutup"] = Inti.N(x, "tutup") + ms; } }
    static bool Jendela(D j, long kini, out long akhir) { akhir = 0; var t = Inti.Lokal(kini); foreach (var g in new[] { 0, -1 }) { DateTime a, b; if (Inti.Jendela(j, t.Date.AddDays(g), out a, out b) && a <= t && t < b) { akhir = Inti.Ms(b); return true; } } return false; }
    public static bool Berjalan(D b, long kini) { long z; return Inti.B(b, "aktif") && Jendela(b, kini, out z); }
    // Hiburan: situs dan aplikasi di daftar tahan.
    public static string Hiburan(D s, string exe, string judul, long kini) { return Inti.Cocok(s, exe, judul, Inti.LS(s, "situs"), Inti.LS(s, "app"), 0); }
    public static Tahanan Cek(D s, string exe, string judul, long kini) {
      var k = Inti.Sekarang(s, kini); if (k != null) { var a = Inti.Tahan(s, exe, judul, kini); if (a != null) return new Tahanan { Apa = a, Jenis = "kerja", Judul = a.TrimEnd('*') + " ditahan", Pesan = k.Henti ? k.Nama + " masih berjalan" : k.Nama + " masih berjalan. Selesai dalam", Sampai = k.Henti ? 0 : k.Akhir }; }
      foreach (var b in Inti.LD(s, "blokir")) { long z; if (!Inti.B(b, "aktif") || !Jendela(b, kini, out z)) continue; var st = Inti.LS(b, "situs"); var ap = Inti.LS(b, "app"); bool umum = st.Count + ap.Count == 0; var a = Inti.Cocok(s, exe, judul, umum ? Inti.LS(s, "situs") : st, umum ? Inti.LS(s, "app") : ap, kini); if (a != null) return new Tahanan { Apa = a, Jenis = "jadwal", Judul = a.TrimEnd('*') + " sedang diblokir", Pesan = Inti.T(b, "nama", "Jadwal blokir") + ". Terbuka lagi dalam", Sampai = z }; }
      var h = Inti.Cocok(s, exe, judul, Inti.LS(s, "situs"), Inti.LS(s, "app"), kini); if (h == null) return null;
      var p = Anak(s, "penalti"); if (Aktif(p) && Jatah(s, kini) <= 0) { double kurang = Math.Ceiling(Math.Max(5, (5 - Jatah(s, kini)) * 60 / Math.Max(1, Atau(p, "per", 30)))); return new Tahanan { Apa = h, Jenis = "jatah", Judul = "Jatah hiburan habis", Pesan = Kena(s, kini) ? "Target fokus kemarin belum tercapai, jadi bekal hari ini nol. Fokus dulu" : "Buka lagi dengan fokus", Sampai = -(long)Math.Min(600, kurang) }; }
      var y = Anak(s, "syarat"); if (Aktif(y)) { var U = y == null || !y.ContainsKey("untuk") ? new List<string> { "YouTube" } : Inti.LS(y, "untuk"); var c = Anak(s, "catur"); if (U.Any(u => string.Equals(u.Trim().TrimEnd('*'), h.Trim().TrimEnd('*'), StringComparison.OrdinalIgnoreCase)) && Inti.N(c, "buka") <= kini) return new Tahanan { Apa = h, Jenis = "catur", Judul = "Catur dulu", Pesan = "Main di chess.com, lalu " + h.TrimEnd('*') + " terbuka. Sisa", Sampai = -(long)Math.Ceiling((Atau(y, "menit", 5) * 60 - Angka(c, "detik")) / 60) }; }
      if (Nonton(s, h, kini) != null) return null; return new Tahanan { Apa = h, Jenis = "pilih", Judul = "Buka " + Rapi(h) + " berapa menit?", Pesan = "Hitung mundurnya langsung berjalan. Setelah habis, " + Rapi(h) + " ditutup.", Sampai = 0 }; }
  }
}
