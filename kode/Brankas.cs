// Kunci sambungan dan data uang. Keduanya dienkripsi Windows (DPAPI) dan hanya terbuka di akun Windows ini.
using System; using System.Collections.Generic; using System.IO; using System.Linq; using System.Net; using System.Security.Cryptography; using System.Text; using System.Text.RegularExpressions;
namespace Octa {
  using D = Dictionary<string, object>;
  public class Brankas {
    readonly string dir; static readonly byte[] BUMBU = Encoding.UTF8.GetBytes("OCTAMind.brankas.1"); public Brankas(string dir) { this.dir = dir; }
    string F(string n) { return Path.Combine(dir, n + ".dat"); }
    public bool Ada(string n) { return File.Exists(F(n)); }
    D Buka(string f) { return Inti.Js().Deserialize<D>(Encoding.UTF8.GetString(ProtectedData.Unprotect(File.ReadAllBytes(f), BUMBU, DataProtectionScope.CurrentUser))); }
    // Berkas yang rusak tidak pernah ditimpa diam-diam: coba cadangan, lalu beri tahu.
    public D Baca(string n) { if (!File.Exists(F(n))) return File.Exists(F(n) + ".cadangan") ? Buka(F(n) + ".cadangan") : new D(); try { return Buka(F(n)); } catch { if (File.Exists(F(n) + ".cadangan")) return Buka(F(n) + ".cadangan"); throw; } }
    public void Tulis(string n, D isi) { Directory.CreateDirectory(dir); var b = F(n) + ".baru"; File.WriteAllBytes(b, ProtectedData.Protect(Encoding.UTF8.GetBytes(Inti.Js().Serialize(isi)), BUMBU, DataProtectionScope.CurrentUser)); if (File.Exists(F(n))) File.Replace(b, F(n), F(n) + ".cadangan"); else File.Move(b, F(n)); }
  }
  public class Uang {
    const int PUTARAN = 120000; public const long LUPA = 86400000; readonly Brankas b; public bool Terbuka; public Uang(Brankas b) { this.b = b; }
    static string Sidik(string pin, byte[] garam) { using (var k = new Rfc2898DeriveBytes(pin, garam, PUTARAN)) return Convert.ToBase64String(k.GetBytes(32)); }
    static bool Sama(string x, string y) { int d = x.Length ^ y.Length; for (int i = 0; i < Math.Min(x.Length, y.Length); i++) d |= x[i] ^ y[i]; return d == 0; }
    static D Isi(D w) { object v; return w.TryGetValue("u", out v) && v is D ? (D)v : null; }
    static D Awal() { return new D { { "v", 1 }, { "dompet", new List<object> { new D { { "id", "tunai" }, { "n", "Tunai" }, { "b", "pribadi" }, { "awal", 0 } } } }, { "trx", new List<object>() }, { "tagihan", new List<object>() }, { "angg", new D() } }; }
    static bool Cocok(D w, string pin) { return Sama(Sidik(pin ?? "", Convert.FromBase64String(Inti.T(w, "garam"))), Inti.T(w, "sidik")); }
    public static bool PinSah(string p) { return Regex.IsMatch(p ?? "", "^[0-9]{4,8}$"); }
    // Yang boleh dilihat halaman saat terkunci: nama dompet saja, tanpa angka.
    public D Kabar() { var w = b.Baca("uang"); var u = Isi(w); bool pin = Inti.T(w, "sidik") != ""; if (u != null && !pin) Terbuka = true; var o = new D { { "keadaan", u == null ? "baru" : Terbuka ? "buka" : "kunci" }, { "pin", pin }, { "lupa", Inti.N(w, "lupa") }, { "tunggu", Inti.N(w, "tunggu") }, { "nama", u == null ? new List<object>() : Inti.LD(u, "dompet").Select(d => (object)new D { { "id", Inti.T(d, "id") }, { "n", Inti.T(d, "n") }, { "b", Inti.T(d, "b") }, { "tab", d.ContainsKey("target") } }).ToList() } }; if (u != null && Terbuka) o["u"] = u; return o; }
    public string Mulai(string pin) { var w = b.Baca("uang"); if (Isi(w) != null) return "Keuangan sudah dibuat."; if (pin != "" && !PinSah(pin)) return "PIN harus 4 sampai 8 angka."; w["u"] = Awal(); Pasang(w, pin); b.Tulis("uang", w); Terbuka = true; return null; }
    static void Pasang(D w, string pin) { foreach (var k in new[] { "garam", "sidik", "gagal", "tunggu", "lupa" }) w.Remove(k); if (pin == "") return; var g = new byte[16]; using (var r = new RNGCryptoServiceProvider()) r.GetBytes(g); w["garam"] = Convert.ToBase64String(g); w["sidik"] = Sidik(pin, g); }
    public string Buka(string pin, long kini) { var w = b.Baca("uang"); if (Isi(w) == null || Inti.T(w, "sidik") == "") return null; if (Inti.N(w, "tunggu") > kini) return "Terlalu banyak salah. Coba lagi " + (Inti.N(w, "tunggu") - kini + 59999) / 60000 + " menit lagi.";
      if (!Cocok(w, pin)) { long g = Inti.N(w, "gagal") + 1; w["gagal"] = g; if (g >= 5) w["tunggu"] = kini + 60000L * Math.Min(60, 1L << (int)Math.Min(10, g - 5)); b.Tulis("uang", w); return "PIN salah."; }
      if (Inti.N(w, "gagal") > 0 || Inti.N(w, "lupa") > 0) { foreach (var k in new[] { "gagal", "tunggu", "lupa" }) w.Remove(k); b.Tulis("uang", w); } Terbuka = true; return null; }
    // Lupa PIN: menunggu sehari penuh, lalu PIN dihapus dan bisa dibuat lagi. Masuk dengan PIN yang benar membatalkannya.
    public string Lupa(long kini) { var w = b.Baca("uang"); if (Inti.T(w, "sidik") == "") return null; long l = Inti.N(w, "lupa"); if (l == 0 || l > kini) { w["lupa"] = kini; b.Tulis("uang", w); return "PIN bisa dihapus 24 jam lagi. Masuk dengan PIN membatalkannya."; } if (kini - l < LUPA) return "Belum 24 jam. Tunggu " + (LUPA - (kini - l) + 3599999) / 3600000 + " jam lagi."; Pasang(w, ""); b.Tulis("uang", w); Terbuka = true; return "PIN sudah dihapus. Buat yang baru lewat Setelan."; }
    public string GantiPin(string lama, string baru, long kini) { var w = b.Baca("uang"); if (Inti.T(w, "sidik") != "") { var g = Buka(lama, kini); if (g != null) return g; w = b.Baca("uang"); } if (baru != "" && !PinSah(baru)) return "PIN harus 4 sampai 8 angka."; Pasang(w, baru); b.Tulis("uang", w); Terbuka = true; return null; }
    static bool Sah(D u) { return u != null && u.ContainsKey("trx") && u.ContainsKey("dompet") && Inti.LD(u, "dompet").Count > 0 && Inti.L(u, "trx").All(x => x is D); }
    public string Simpan(D u) { if (!Terbuka) return "Keuangan terkunci."; if (!Sah(u)) return "Data uang tidak lengkap, jadi tidak disimpan."; var w = b.Baca("uang"); w["u"] = u; b.Tulis("uang", w); return null; }
    // Mencatat boleh tanpa PIN, melihat tidak.
    public string Tambah(D t) { if (Inti.N(t, "rp") <= 0 || Inti.T(t, "id") == "" || !Regex.IsMatch(Inti.T(t, "t"), @"^\d{4}-\d\d-\d\d$") || !new[] { "masuk", "keluar", "pindah" }.Contains(Inti.T(t, "j"))) return "Catatan uang itu belum lengkap."; var w = b.Baca("uang"); var u = Isi(w); if (u == null) { w["u"] = u = Awal(); } var D0 = Inti.LD(u, "dompet"); if (!D0.Any(x => Inti.T(x, "id") == Inti.T(t, "dom"))) t["dom"] = Inti.T(D0[0], "id"); if (Inti.T(t, "j") == "pindah" && (!D0.Any(x => Inti.T(x, "id") == Inti.T(t, "ke")) || Inti.T(t, "ke") == Inti.T(t, "dom"))) return "Dompet tujuannya belum ada."; var L = Inti.L(u, "trx"); L.Add(t); u["trx"] = L; b.Tulis("uang", w); return null; }
    public void Batal(string id) { var w = b.Baca("uang"); var u = Isi(w); if (u == null) return; u["trx"] = Inti.L(u, "trx").Where(x => Inti.T(x as D, "id") != id).ToList(); b.Tulis("uang", w); }
  }
  // Satu-satunya jalan ke internet untuk Octa. Alamatnya tetap, dan kuncinya ditempel di sini, tidak pernah dikirim ke halaman.
  public class Jaringan {
    public static readonly string[] Nama = { "gemini", "claude", "openai", "notion", "kalender" }; readonly Brankas b; public string Dasar; public Jaringan(Brankas b) { this.b = b; }
    public D Ada() { var o = new D(); D k; try { k = b.Baca("kunci"); } catch { k = new D(); } foreach (var n in Nama) o[n] = Inti.T(k, n) != ""; return o; }
    public string Pasang(string n, string isi) { if (!Nama.Contains(n)) return "Sambungan itu tidak dikenal."; isi = (isi ?? "").Trim(); if (n == "kalender") { foreach (var u in isi.Split(new[] { '\n', '\r', ' ' }, StringSplitOptions.RemoveEmptyEntries)) if (!Regex.IsMatch(u, @"^https://calendar\.google\.com/calendar/ical/\S+\.ics$")) return "Tempel alamat rahasia format iCal dari Google Calendar. Akhirannya .ics."; } else if (isi != "" && !Regex.IsMatch(isi, @"^[\x21-\x7e]{12,400}$")) return "Kuncinya belum benar. Salin lagi tanpa spasi."; D k; try { k = b.Baca("kunci"); } catch { k = new D(); } if (isi == "") k.Remove(n); else k[n] = isi; b.Tulis("kunci", k); return null; }
    static readonly Regex NOTION = new Regex(@"^(POST search|GET pages/[0-9a-f-]{32,36}|GET data_sources/[0-9a-f-]{32,36}|POST data_sources/[0-9a-f-]{32,36}/query|GET blocks/[0-9a-f-]{32,36}/children\?page_size=100(&start_cursor=[0-9a-f-]{32,36})?)$");
    public static string Alamat(string ke, string cara, string jalur) { var p = cara + " " + jalur; bool sah = p == "GET models" || p == "POST chat"; switch (ke) {
        case "gemini": return sah ? "https://generativelanguage.googleapis.com/v1beta/openai/" + (jalur == "chat" ? "chat/completions" : "models") : null;
        case "openai": return sah ? "https://api.openai.com/v1/" + (jalur == "chat" ? "chat/completions" : "models") : null;
        case "claude": return sah ? "https://api.anthropic.com/v1/" + (jalur == "chat" ? "messages" : "models?limit=100") : null;
        case "notion": return NOTION.IsMatch(p) ? "https://api.notion.com/v1/" + jalur : null; } return null; }
    // Mengembalikan {status, teks}. Status 0 berarti tidak tersambung.
    public D Panggil(string ke, string cara, string jalur, string badan) { string kunci; try { kunci = Inti.T(b.Baca("kunci"), ke); } catch { return Hasil(0, "Kunci tidak bisa dibuka. Pasang lagi di Sambungan."); } if (kunci == "") return Hasil(0, "Belum disambungkan.");
      if (ke == "kalender") { var S = new List<object>(); foreach (var u in kunci.Split(new[] { '\n', '\r', ' ' }, StringSplitOptions.RemoveEmptyEntries)) { var h = Ambil(u, "GET", null, null); if (Inti.N(h, "status") != 200) return h; S.Add(h["teks"]); } return new D { { "status", 200 }, { "teks", "" }, { "isi", S } }; }
      var a = Alamat(ke, cara, jalur); if (a == null) return Hasil(0, "Permintaan itu tidak diizinkan."); if (badan != null && badan.Length > 2000000) return Hasil(0, "Isinya terlalu panjang.");
      return Ambil(a, cara, cara == "POST" ? badan ?? "{}" : null, q => { if (ke == "claude") { q.Headers["x-api-key"] = kunci; q.Headers["anthropic-version"] = "2023-06-01"; } else q.Headers["Authorization"] = "Bearer " + kunci; if (ke == "notion") q.Headers["Notion-Version"] = "2026-03-11"; }); }
    static D Hasil(int s, string t) { return new D { { "status", s }, { "teks", t } }; }
    D Ambil(string a, string cara, string badan, Action<HttpWebRequest> hias) { if (Dasar != null) a = Dasar + Regex.Replace(a, "^https://", ""); try { ServicePointManager.SecurityProtocol |= (SecurityProtocolType)3072; var q = (HttpWebRequest)WebRequest.Create(a); q.Method = cara; q.UserAgent = "OCTAMind/" + Versi.Kini; q.Timeout = 120000; q.ReadWriteTimeout = 120000; q.AllowAutoRedirect = false; q.AutomaticDecompression = DecompressionMethods.GZip | DecompressionMethods.Deflate; if (hias != null) hias(q); if (badan != null) { var B = Encoding.UTF8.GetBytes(badan); q.ContentType = "application/json"; q.ContentLength = B.Length; using (var o = q.GetRequestStream()) o.Write(B, 0, B.Length); } using (var r = (HttpWebResponse)q.GetResponse()) return Hasil((int)r.StatusCode, Baca(r)); }
      catch (WebException x) { var r = x.Response as HttpWebResponse; if (r == null) return Hasil(0, x.Status == WebExceptionStatus.Timeout ? "Terlalu lama menunggu jawaban." : "Tidak bisa tersambung ke internet."); using (r) return Hasil((int)r.StatusCode, Baca(r)); } catch (InvalidDataException x) { return Hasil(0, x.Message); } catch (IOException) { return Hasil(0, "Sambungannya terputus."); } }
    static string Baca(WebResponse r) { using (var i = r.GetResponseStream()) using (var m = new MemoryStream()) { var t = new byte[65536]; int n; while ((n = i.Read(t, 0, t.Length)) > 0) { m.Write(t, 0, n); if (m.Length > 12000000) throw new InvalidDataException("Jawabannya terlalu besar."); } return Encoding.UTF8.GetString(m.ToArray()); } }
  }
}
