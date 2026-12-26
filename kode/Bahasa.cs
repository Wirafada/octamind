using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Text;
using System.Text.RegularExpressions;

namespace Octa {
  // Bahasa untuk layar yang digambar aplikasi sendiri: bar, layar tahan, pemberitahuan, dan menu. Kamusnya web/asli.tsv.
  static class Bahasa {
    public static Func<bool> Inggris = () => false; static Dictionary<string, string> K; static List<Tuple<Regex, string>> P;
    public static void Muat(string berkas) { try { Isi(File.ReadAllLines(berkas, Encoding.UTF8)); } catch (IOException) { K = null; } }
    public static void Isi(IEnumerable<string> baris) { var k = new Dictionary<string, string>(); foreach (var b in baris) { int i = b.IndexOf('\t'); if (i > 0) k[b.Substring(0, i).Replace("\\n", "\n")] = b.Substring(i + 1).Replace("\\n", "\n"); }
      P = k.Where(x => x.Key.Contains("{0}")).OrderByDescending(x => x.Key.Length).Select(x => Tuple.Create(new Regex("^" + Regex.Replace(Regex.Escape(x.Key), @"\\\{(\d)}", "(?<n$1>.+?)") + "$", RegexOptions.Singleline), x.Value)).ToList(); K = k; }
    // Jam dan lama waktu: 7.05 menjadi 7:05, 2 jam menjadi 2 hours.
    static string Angka(string t) { t = Regex.Replace(t, @"(?<![\d.,])(\d{1,2}(?:\.\d\d){1,2})(?![\d.]*\d)", m => m.Value.Replace('.', ':')); t = Regex.Replace(t, @"\b(\d+) (jam|menit)\b", m => m.Groups[1].Value + (m.Groups[2].Value == "jam" ? " hour" : " minute") + (m.Groups[1].Value == "1" ? "" : "s")); t = Regex.Replace(t, @"\b(\d+)j(?= |$)", "$1h"); return Regex.Replace(t, @", jeda$", ", paused"); }
    public static string T(string t) { if (string.IsNullOrEmpty(t) || K == null || !Inggris()) return t; string h; if (K.TryGetValue(t, out h)) return h; foreach (var x in P) { var m = x.Item1.Match(t); if (m.Success) return Regex.Replace(Regex.Replace(x.Item2, @"\{(\d)\}", q => { var c = m.Groups["n" + q.Groups[1].Value].Value; string z; return K.TryGetValue(c, out z) ? z : Angka(c); }), @"\b1 (minute|point|hour)s\b", "1 $1"); } return Angka(t); }
  }
}
