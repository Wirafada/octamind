// Pembaruan otomatis: unduh, periksa sidik SHA-256, siapkan, lalu ganti berkas saat aplikasi dibuka ulang.
// Berkas lama disimpan supaya bisa dikembalikan kalau versi baru gagal terbuka.
using System; using System.Collections.Generic; using System.Diagnostics; using System.IO; using System.IO.Compression; using System.Linq; using System.Net; using System.Security.Cryptography; using System.Text.RegularExpressions;
namespace Octa {
  using D = Dictionary<string, object>;
  public class Pembaruan {
    public const string Sumber = "https://github.com/Wirafada/octamind/releases/latest/download/";
    readonly string app, dir, sumber, kini; const long BATAS = 60000000;
    public Pembaruan(string app, string dir, string kini, string sumber = Sumber) { this.app = Path.GetFullPath(app).TrimEnd('\\', '/'); this.dir = Path.Combine(dir, "pembaruan"); this.kini = kini; this.sumber = sumber; }
    string Siap { get { return Path.Combine(dir, "siap"); } } string Lama { get { return Path.Combine(app, ".lama"); } } string Tanda { get { return Path.Combine(dir, "tanda.json"); } }
    static bool Bentuk(string v) { return Regex.IsMatch(v ?? "", @"^\d{1,4}\.\d{1,4}\.\d{1,4}$"); }
    public static bool LebihBaru(string a, string b) { return Bentuk(a) && Bentuk(b) && new Version(a) > new Version(b); }
    D BacaTanda() { try { return File.Exists(Tanda) ? Inti.Js().Deserialize<D>(File.ReadAllText(Tanda)) ?? new D() : new D(); } catch { return new D(); } }
    void TulisTanda(D t) { Directory.CreateDirectory(dir); File.WriteAllText(Tanda, Inti.Js().Serialize(t)); }
    public string VersiSiap { get { var t = BacaTanda(); var v = Inti.T(t, "siap"); return LebihBaru(v, kini) && Directory.Exists(Siap) ? v : null; } }
    static void Hapus(string d) { if (Directory.Exists(d)) Directory.Delete(d, true); }
    byte[] Unduh(string nama, long batas) { ServicePointManager.SecurityProtocol |= (SecurityProtocolType)3072; var q = (HttpWebRequest)WebRequest.Create(sumber + nama); q.UserAgent = "OCTAMind/" + kini; q.Timeout = 20000; q.ReadWriteTimeout = 60000; q.CachePolicy = new System.Net.Cache.HttpRequestCachePolicy(System.Net.Cache.HttpRequestCacheLevel.NoCacheNoStore); using (var r = (HttpWebResponse)q.GetResponse()) { if (sumber.StartsWith("https:") && r.ResponseUri.Scheme != "https") throw new InvalidDataException("Alamat unduhan tidak aman."); using (var s = r.GetResponseStream()) using (var m = new MemoryStream()) { var b = new byte[65536]; int n; while ((n = s.Read(b, 0, b.Length)) > 0) { m.Write(b, 0, n); if (m.Length > batas) throw new InvalidDataException("Berkas terlalu besar."); } return m.ToArray(); } } }
    // Mengembalikan versi yang siap dipasang, atau null kalau sudah terbaru.
    public string Periksa() { var j = Inti.Js().Deserialize<D>(System.Text.Encoding.UTF8.GetString(Unduh("versi.json", 100000))); var v = Inti.T(j, "versi"); var t = BacaTanda(); if (!LebihBaru(v, kini) || v == Inti.T(t, "lewati")) return null; if (VersiSiap == v) return v; var zip = Unduh("octamind-laptop.zip", BATAS); Siapkan(zip, Inti.T(j, "sha256"), v); return v; }
    public void Siapkan(byte[] zip, string sha, string v) { string h; using (var s = SHA256.Create()) h = BitConverter.ToString(s.ComputeHash(zip)).Replace("-", ""); if (!string.Equals(h, sha, StringComparison.OrdinalIgnoreCase)) throw new InvalidDataException("Sidik berkas tidak cocok, jadi tidak dipasang."); if (!Bentuk(v)) throw new InvalidDataException("Nomor versi salah.");
      var t = BacaTanda(); t.Remove("siap"); TulisTanda(t); Hapus(Siap); Directory.CreateDirectory(Siap); var akar = Path.GetFullPath(Siap) + Path.DirectorySeparatorChar; long jumlah = 0;
      using (var z = new ZipArchive(new MemoryStream(zip), ZipArchiveMode.Read)) foreach (var e in z.Entries) { var n = e.FullName.Replace('\\', '/'); int g = n.IndexOf('/'); if (g < 0 || n.EndsWith("/")) continue; n = n.Substring(g + 1); if (n.Length == 0) continue; var p = Path.GetFullPath(Path.Combine(Siap, n)); if (!p.StartsWith(akar, StringComparison.OrdinalIgnoreCase) || n.Contains(":")) throw new InvalidDataException("Isi paket tidak wajar."); jumlah += e.Length; if (jumlah > BATAS * 3) throw new InvalidDataException("Isi paket terlalu besar."); Directory.CreateDirectory(Path.GetDirectoryName(p)); using (var a = e.Open()) using (var b = File.Create(p)) a.CopyTo(b); }
      if (!File.Exists(Path.Combine(Siap, "OCTAMind.exe"))) { Hapus(Siap); throw new InvalidDataException("Paket tidak lengkap."); } t["siap"] = v; TulisTanda(t); }
    static IEnumerable<string> Isi(string d) { var a = Path.GetFullPath(d).TrimEnd('\\', '/') + Path.DirectorySeparatorChar; return Directory.GetFiles(d, "*", SearchOption.AllDirectories).Select(f => Path.GetFullPath(f).Substring(a.Length)).ToList(); }
    static void Pindah(string a, string b) { Directory.CreateDirectory(Path.GetDirectoryName(b)); if (File.Exists(b)) File.Delete(b); File.Move(a, b); }
    // Berkas lama dipindah, bukan ditimpa, karena Windows membolehkan aplikasi yang sedang berjalan diganti namanya.
    public void Pasang() { var v = VersiSiap; if (v == null) throw new InvalidOperationException("Belum ada versi baru."); Hapus(Lama); Directory.CreateDirectory(Lama); var baru = new List<object>(); var t = BacaTanda(); t["dari"] = kini; t["ke"] = v; t["kali"] = 0; t.Remove("siap"); try { foreach (var n in Isi(Siap)) { var tuj = Path.Combine(app, n); if (File.Exists(tuj)) Pindah(tuj, Path.Combine(Lama, n)); else baru.Add(n); Directory.CreateDirectory(Path.GetDirectoryName(tuj)); File.Copy(Path.Combine(Siap, n), tuj, false); } t["baru"] = baru; TulisTanda(t); Hapus(Siap); } catch { t["baru"] = baru; Kembalikan(t); throw; } }
    void Kembalikan(D t) { var buang = Path.Combine(app, ".gagal"); try { Hapus(buang); } catch { buang += DateTime.Now.Ticks; } foreach (var n in Inti.LS(t, "baru")) { var p = Path.Combine(app, n); if (File.Exists(p)) Pindah(p, Path.Combine(buang, n)); } if (Directory.Exists(Lama)) foreach (var n in Isi(Lama)) { var p = Path.Combine(app, n); if (File.Exists(p)) Pindah(p, Path.Combine(buang, n)); Pindah(Path.Combine(Lama, n), p); } var b = new D { { "lewati", Inti.T(t, "ke") } }; TulisTanda(b); try { Hapus(Lama); Hapus(buang); Hapus(Siap); } catch { } }
    public void Batalkan() { var t = BacaTanda(); if (Inti.T(t, "ke") != "") Kembalikan(t); }
    // Dipanggil paling awal. true berarti berkas sudah diganti dan aplikasi harus dibuka ulang.
    public bool SaatMulai() { var t = BacaTanda(); if (Inti.T(t, "ke") != "") { long k = Inti.N(t, "kali") + 1; if (k > 2) { Kembalikan(t); return true; } t["kali"] = k; TulisTanda(t); return false; } if (VersiSiap == null) return false; Pasang(); return true; }
    // Dipanggil setelah layar benar-benar tampil.
    public void Sehat() { var t = BacaTanda(); if (Inti.T(t, "ke") == "") return; foreach (var k in new[] { "ke", "dari", "kali", "baru" }) t.Remove(k); TulisTanda(t); try { Hapus(Lama); } catch { } }
    // Menjalankan versi baru sebentar untuk memastikan berkasnya bisa dibuka.
    public static bool Coba(string exe) { try { using (var p = Process.Start(new ProcessStartInfo(exe, "--periksa") { UseShellExecute = false })) { if (!p.WaitForExit(30000)) { p.Kill(); return false; } return p.ExitCode == 0; } } catch { return false; } }
  }
}
