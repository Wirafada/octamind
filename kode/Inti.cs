// Aturan jam kerja, penahan, izin, dan pengingat. Tidak menyentuh Windows, jadi bisa diuji sendiri.
using System; using System.Collections; using System.Collections.Generic; using System.Linq; using System.Text.RegularExpressions; using System.Web.Script.Serialization;
namespace Octa {
  using D = Dictionary<string, object>;
  public class Kerja { public string Id, Nama; public long Mulai, Akhir; }
  public static class Inti {
    static readonly DateTime E0 = new DateTime(1970, 1, 1, 0, 0, 0, DateTimeKind.Utc);
    public static long Ms(DateTime lokal) { return (long)(lokal.ToUniversalTime() - E0).TotalMilliseconds; }
    public static DateTime Lokal(long ms) { return E0.AddMilliseconds(ms).ToLocalTime(); }
    public static JavaScriptSerializer Js() { return new JavaScriptSerializer { MaxJsonLength = 20000000, RecursionLimit = 60 }; }
    public static string T(D o, string k, string b = "") { object v; return o != null && o.TryGetValue(k, out v) && v != null ? Convert.ToString(v, System.Globalization.CultureInfo.InvariantCulture) : b; }
    public static long N(D o, string k) { object v; if (o == null || !o.TryGetValue(k, out v) || v == null) return 0; try { return Convert.ToInt64(v); } catch { return 0; } }
    public static bool B(D o, string k) { object v; return o != null && o.TryGetValue(k, out v) && v is bool && (bool)v; }
    public static List<object> L(D o, string k) { object v; if (o == null || !o.TryGetValue(k, out v) || v == null || v is string) return new List<object>(); var e = v as IEnumerable; return e == null || v is D ? new List<object>() : e.Cast<object>().ToList(); }
    public static List<D> LD(D o, string k) { return L(o, k).OfType<D>().ToList(); }
    public static List<string> LS(D o, string k) { return L(o, k).Select(x => Convert.ToString(x)).Where(x => !string.IsNullOrWhiteSpace(x)).ToList(); }
    static bool Jam(string t, out TimeSpan h) { return TimeSpan.TryParseExact(t ?? "", @"hh\:mm", null, out h); }
    static List<int> Hari(D o) { return L(o, "hari").Select(x => { try { return Convert.ToInt32(x); } catch { return -1; } }).Where(x => x >= 0 && x < 7).Distinct().ToList(); }
    static bool Jendela(D j, DateTime hari, out DateTime a, out DateTime b) { TimeSpan m, s; a = b = hari; if (!Jam(T(j, "mulai"), out m) || !Jam(T(j, "selesai"), out s) || m == s || !Hari(j).Contains((int)hari.DayOfWeek)) return false; a = hari.Date + m; b = hari.Date.AddDays(s <= m ? 1 : 0) + s; return true; }
    public static Kerja Sekarang(D s, long kini) {
      object v; var x = s.TryGetValue("sesi", out v) ? v as D : null; if (x != null && N(x, "akhir") > kini) return new Kerja { Id = T(x, "id"), Nama = T(x, "nama", "Fokus"), Mulai = N(x, "mulai"), Akhir = N(x, "akhir") };
      var lw = s.TryGetValue("lewat", out v) ? v as D : null; var t = Lokal(kini);
      foreach (var j in LD(s, "jadwal")) { if (!B(j, "aktif") || N(lw, T(j, "id")) > kini) continue; foreach (var g in new[] { 0, -1 }) { DateTime a, b; if (Jendela(j, t.Date.AddDays(g), out a, out b) && a <= t && t < b) return new Kerja { Id = T(j, "id"), Nama = T(j, "nama", "Jam kerja"), Mulai = Ms(a), Akhir = Ms(b) }; } }
      return null; }
    // Judul jendela browser dipecah, lalu tiap bagian dicocokkan. "YouTube" harus sama persis, "Instagram*" cukup awalannya.
    public static IEnumerable<string> Bagian(string judul) { foreach (var p in Regex.Split(Regex.Replace(judul ?? "", "[\u200b\u200e\u200f\u00a0]", " "), @"\s+[-–—|•·/]\s+")) { var q = Regex.Replace(p.Trim(), @"^\(\d+\+?\)\s*", ""); q = Regex.Replace(q, @"\s+(and|dan)\s+\d+\s+(more|other|tab|halaman|lainnya).*$", "", RegexOptions.IgnoreCase); if (q.Length > 0) yield return q; } }
    static readonly HashSet<string> PB = new HashSet<string>(new[] { "chrome", "msedge", "firefox", "brave", "opera", "opera_gx", "vivaldi", "arc", "zen", "chromium", "browser", "iexplore", "duckduckgo", "librewolf" }, StringComparer.OrdinalIgnoreCase);
    public static bool Browser(string exe) { return PB.Contains(exe ?? ""); }
    static bool Kena(string bagian, string aturan) { aturan = aturan.Trim(); return aturan.EndsWith("*") ? aturan.Length > 1 && bagian.StartsWith(aturan.TrimEnd('*').Trim(), StringComparison.OrdinalIgnoreCase) : string.Equals(bagian, aturan, StringComparison.OrdinalIgnoreCase); }
    public static string Tahan(D s, string exe, string judul, long kini) {
      if (Sekarang(s, kini) == null) return null; string kena = null;
      if (Browser(exe)) { if (LS(s, "boleh").Any(b => (judul ?? "").IndexOf(b.Trim(), StringComparison.OrdinalIgnoreCase) >= 0)) return null; var P = Bagian(judul).ToList(); kena = LS(s, "situs").FirstOrDefault(a => P.Any(p => Kena(p, a))); }
      else kena = LS(s, "app").FirstOrDefault(a => string.Equals(Regex.Replace(a.Trim(), @"\.exe$", "", RegexOptions.IgnoreCase), exe, StringComparison.OrdinalIgnoreCase));
      if (kena == null) return null; return LD(s, "izin").Any(i => T(i, "apa") == kena && N(i, "buka") <= kini && kini < N(i, "tutup")) ? null : kena; }
    // Saat kerja: daftar tahan hanya boleh bertambah, daftar boleh hanya berkurang, jam kerja dan izin tidak berubah dari layar.
    static readonly string[] Milik = { "sesi", "lewat", "izin", "akhiri", "riwayat" };
    public static D Simpan(D lama, D baru, long kini) {
      var h = new D(baru); foreach (var k in Milik) { object v; if (lama.TryGetValue(k, out v)) h[k] = v; else h.Remove(k); }
      if (Sekarang(lama, kini) == null) return h;
      h["jadwal"] = L(lama, "jadwal"); foreach (var k in new[] { "situs", "app" }) h[k] = LS(lama, k).Union(LS(baru, k)).ToList();
      var bl = LS(lama, "boleh"); h["boleh"] = LS(baru, "boleh").Where(x => bl.Contains(x)).ToList(); return h; }
    public static string Izin(D s, string apa, string alasan, long kini, long tunggu = 300000, long lama = 300000) { if ((alasan ?? "").Trim().Length < 5) return "Tulis alasannya dulu."; if (LD(s, "izin").Any(i => T(i, "apa") == apa && N(i, "tutup") > kini)) return null; var I = LD(s, "izin").Where(i => N(i, "tutup") > kini - 864e5).Cast<object>().ToList(); I.Add(new D { { "apa", apa }, { "alasan", alasan.Trim() }, { "buka", kini + tunggu }, { "tutup", kini + tunggu + lama } }); s["izin"] = I; return null; }
    public static long IzinBuka(D s, string apa, long kini) { return LD(s, "izin").Where(i => T(i, "apa") == apa && N(i, "buka") > kini).Select(i => N(i, "buka")).DefaultIfEmpty(0).Min(); }
    public static string Mulai(D s, int menit, long kini) { if (Sekarang(s, kini) != null) return "Jam kerja sudah berjalan."; if (menit < 1 || menit > 720) return "Isi 1 sampai 720 menit."; s["sesi"] = new D { { "id", "" }, { "nama", "Fokus" }, { "mulai", kini }, { "akhir", kini + menit * 60000L } }; return null; }
    public static string Akhiri(D s, string alasan, long kini, long tunggu = 300000) { if (Sekarang(s, kini) == null) return null; if ((alasan ?? "").Trim().Length < 5) return "Tulis alasannya dulu."; if (N(s, "akhiri") <= kini) s["akhiri"] = kini + tunggu; Catat(s, "akhiri", alasan.Trim(), kini); return null; }
    static void Catat(D s, string apa, string isi, long kini) { var R = L(s, "riwayat"); R.Add(new D { { "apa", apa }, { "isi", isi }, { "t", kini } }); if (R.Count > 300) R = R.Skip(R.Count - 300).ToList(); s["riwayat"] = R; }
    // Dipanggil tiap detik. true kalau ada yang berubah.
    public static bool Detak(D s, long kini) { bool u = false; object v; long a = N(s, "akhiri"); var x = s.TryGetValue("sesi", out v) ? v as D : null;
      if (a > 0 && a <= kini) { var k = Sekarang(s, a) ?? Sekarang(s, kini); if (k != null && kini < k.Akhir) { if (x != null && N(x, "akhir") > kini) { s["sesi"] = null; x = null; Catat(s, "fokus", Math.Max(0, (a - k.Mulai) / 60000) + "", kini); } else { var lw = s.TryGetValue("lewat", out v) && v is D ? new D((D)v) : new D(); lw[k.Id] = k.Akhir; s["lewat"] = lw; } } s["akhiri"] = 0; u = true; }
      if (x != null && N(x, "akhir") <= kini) { Catat(s, "fokus", (N(x, "akhir") - N(x, "mulai")) / 60000 + "", kini); s["sesi"] = null; if (a > 0) s["akhiri"] = 0; u = true; }
      return u; }
    public static long Berikut(D p, long sejak) { long z = N(p, "tunda"); if (z > 0) return z; TimeSpan j; if (!Jam(T(p, "jam"), out j)) return long.MaxValue; var H = Hari(p); if (H.Count == 0) { DateTime t; if (!DateTime.TryParseExact(T(p, "tanggal"), "yyyy-MM-dd", null, System.Globalization.DateTimeStyles.None, out t)) return long.MaxValue; var w = Ms(t + j); return w > sejak ? w : long.MaxValue; }
      var d = Lokal(sejak).Date; for (int g = 0; g < 8; g++) { var c = d.AddDays(g) + j; if (Ms(c) > sejak && H.Contains((int)c.DayOfWeek)) return Ms(c); } return long.MaxValue; }
    // Mengembalikan pengingat yang waktunya tiba dan menandainya sudah ditangani.
    public static D Bunyi(D s, long kini, out long waktu) { waktu = 0; foreach (var p in LD(s, "pengingat")) { if (!B(p, "aktif")) continue; if (N(p, "sejak") == 0) p["sejak"] = kini; var w = Berikut(p, N(p, "sejak")); if (w > kini) continue; waktu = w; p["sejak"] = kini; p["tunda"] = 0; if (Hari(p).Count == 0) p["aktif"] = false; return p; } return null; }
    public static void Tunda(D p, long kini, int menit = 5) { p["tunda"] = kini + menit * 60000L; p["aktif"] = true; }
  }
}
