package id.octagon.octamind;

import android.content.Context;
import android.util.Log;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Bahasa untuk layar dan pemberitahuan yang dibuat aplikasi sendiri. Kamusnya asli.tsv, sama dengan versi laptop. */
final class Bahasa {
  private Bahasa() {}
  private static Map<String, String> k; private static final List<Pola> P = new ArrayList<>();
  private static final class Pola { Pattern p; String e, a; List<Integer> n = new ArrayList<>(); }
  static boolean inggris(Context c) { Data d = Data.ambil(c); synchronized (d) { return "en".equals(d.s.optString("bahasa")); } }
  static String t(Context c, String x) { if (x == null || x.isEmpty() || !inggris(c)) return x; synchronized (P) { if (k == null) muat(c); } return arti(x); }
  private static void muat(Context c) { List<String> L = new ArrayList<>(); try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("asli.tsv"), StandardCharsets.UTF_8))) { for (String b = r.readLine(); b != null; b = r.readLine()) L.add(b); } catch (IOException e) { Log.w("octa", e); } isi(L); }
  static void isi(List<String> L) {
    Map<String, String> m = new HashMap<>(); P.clear(); for (String b : L) { int i = b.indexOf('\t'); if (i > 0) m.put(b.substring(0, i).replace("\\n", "\n"), b.substring(i + 1).replace("\\n", "\n")); }
    for (Map.Entry<String, String> x : m.entrySet()) { if (!x.getKey().contains("{0}")) continue; Pola o = new Pola(); o.a = x.getKey(); o.e = x.getValue(); StringBuilder r = new StringBuilder(); Matcher q = Pattern.compile("\\{(\\d)\\}").matcher(o.a); int z = 0; while (q.find()) { r.append(Pattern.quote(o.a.substring(z, q.start()))).append("(.+?)"); o.n.add(Integer.parseInt(q.group(1))); z = q.end(); } r.append(Pattern.quote(o.a.substring(z))); o.p = Pattern.compile(r.toString(), Pattern.DOTALL); P.add(o); }
    P.sort((a, b) -> b.a.length() - a.a.length()); k = m;
  }
  private static String ganti(String t, String pola, java.util.function.Function<Matcher, String> f) { Matcher m = Pattern.compile(pola).matcher(t); StringBuffer b = new StringBuffer(); while (m.find()) m.appendReplacement(b, Matcher.quoteReplacement(f.apply(m))); m.appendTail(b); return b.toString(); }
  /** Jam dan lama waktu: 7.05 menjadi 7:05, 2 jam menjadi 2 hours. */
  private static String angka(String t) { t = ganti(t, "(?<![\\d.,])\\d{1,2}(?:\\.\\d\\d){1,2}(?![\\d.]{0,9}\\d)", m -> m.group().replace('.', ':')); t = ganti(t, "\\b(\\d+) (jam|menit)\\b", m -> m.group(1) + ("jam".equals(m.group(2)) ? " hour" : " minute") + ("1".equals(m.group(1)) ? "" : "s")); return t.replaceAll("\\b(\\d+)j(?= |$)", "$1h").replaceAll(", jeda$", ", paused"); }
  static String arti(String x) { String h = k.get(x); if (h != null) return h; for (Pola o : P) { Matcher m = o.p.matcher(x); if (!m.matches()) continue; String r = o.e; for (int i = 0; i < o.n.size(); i++) { String c = m.group(i + 1), z = k.get(c); r = r.replace("{" + o.n.get(i) + "}", z != null ? z : angka(c)); } return r.replaceAll("\\b1 (minute|point|hour)s\\b", "1 $1"); } return angka(x); }
}
