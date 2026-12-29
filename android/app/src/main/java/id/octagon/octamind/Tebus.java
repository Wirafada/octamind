package id.octagon.octamind;

import android.content.Context;
import android.util.Log;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Mencocokkan tebusan dengan laptop lewat satu baris kecil di Catatan Octa. Jalan dari latar belakang, jadi halamannya tidak perlu dibuka. */
final class Tebus {
  static final String KODE = "__tebus"; private static final ExecutorService kerja = Executors.newSingleThreadExecutor(); private static volatile long akhir, terkirim, dicatat; private static volatile boolean antre;
  private Tebus() {}
  interface Jalur { JSONObject panggil(String cara, String jalur, String badan) throws JSONException; }
  /** Tanda isi tebusan, termasuk menit gratis dan menit belajar hari ini. */
  private static long tanda(JSONObject m) { JSONObject c = Aturan.anak(m, "catur"); StringBuilder o = new StringBuilder(); for (String[] k : Aturan.HARIAN) o.append(c.optString(k[0])).append(c.optDouble(k[1], 0)); return c.optLong("u") + o.toString().hashCode(); }
  /** jeda: paling sedikit sekian milidetik sejak pemeriksaan terakhir. Tebusan yang baru berubah dikirim lebih cepat. */
  static void cek(Context c, long jeda) {
    Context a = c.getApplicationContext(); Data d = Data.ambil(a); long n = System.currentTimeMillis(), u; String ds; synchronized (d) { JSONObject t = Aturan.anak(d.s, "ntc"); if (!t.optBoolean("on") || (d.s.has("sinkronOtomatis") && !d.s.optBoolean("sinkronOtomatis"))) return; ds = t.optString("ds"); if (n - dicatat > 10000) { dicatat = n; if (Aturan.catatBelajar(d.s, d.m, n)) d.simpanM(); } u = tanda(d.m); }
    if (antre || ds.isEmpty() || n - akhir < (u != terkirim ? Math.min(jeda, 5000) : jeda) || !Kunci.ada(a)) return; antre = true; akhir = n;
    kerja.execute(() -> { try { String judul; synchronized (d) { judul = Aturan.anak(d.s, "ntc").optString("judul", "Catatan"); } boolean ubah = jalan(d.s, d.m, d, ds, judul, (x, y, z) -> Kunci.notion(a, x, y, z, ds, ""), System.currentTimeMillis()); synchronized (d) { terkirim = tanda(d.m); if (ubah) d.simpanM(); } if (ubah) Utama.kabari(); } catch (JSONException | RuntimeException e) { akhir = System.currentTimeMillis() + 45000; Log.w("octa", "tebus", e); } finally { antre = false; } });
  }
  private static JSONArray rt(String t) throws JSONException { return new JSONArray().put(new JSONObject().put("type", "text").put("text", new JSONObject().put("content", t))); }
  private static JSONObject jawab(JSONObject h) throws JSONException { if (h.optInt("status") != 200) throw new JSONException("Notion " + h.optInt("status")); return new JSONObject(h.optString("teks")); }
  private static String polos(JSONObject p, String k) { StringBuilder o = new StringBuilder(); JSONArray L = Aturan.larik(Aturan.anak(p, k), "rich_text"); for (int i = 0; i < L.length(); i++) { JSONObject x = L.optJSONObject(i); if (x != null) o.append(x.optString("plain_text")); } return o.toString().trim(); }
  /** Benar kalau data di HP berubah. gembok dipegang hanya saat membaca dan menulis data, bukan saat menunggu jaringan. */
  static boolean jalan(JSONObject s, JSONObject m, Object gembok, String ds, String judul, Jalur j, long kini) throws JSONException {
    JSONObject q = new JSONObject().put("page_size", 5).put("filter", new JSONObject().put("property", "Kode").put("rich_text", new JSONObject().put("equals", KODE))).put("sorts", new JSONArray().put(new JSONObject().put("timestamp", "created_time").put("direction", "ascending")));
    JSONArray L = Aturan.larik(jawab(j.panggil("POST", "data_sources/" + ds + "/query", q.toString())), "results"); String id = ""; JSONObject r = new JSONObject(); for (int i = 0; i < L.length() && id.isEmpty(); i++) { JSONObject x = L.optJSONObject(i); if (x == null || x.optBoolean("in_trash") || x.optBoolean("archived") || !polos(Aturan.anak(x, "properties"), "Kode").equals(KODE)) continue; id = x.optString("id"); try { r = new JSONObject(polos(Aturan.anak(x, "properties"), "Isi")); } catch (JSONException e) { r = new JSONObject(); } }
    boolean ubah; JSONObject t = new JSONObject(); synchronized (gembok) { ubah = r.optInt("v") == 1 && Aturan.terimaTebus(s, m, r, kini); JSONObject c = Aturan.anak(m, "catur"); if (c.optLong("u") <= r.optLong("u") && !Aturan.lebihHari(c, r)) { if (!c.optString("g").isEmpty() && c.optString("g").equals(r.optString("g")) && !c.optString("kg").equals(c.optString("g"))) { Aturan.isi(c, "kg", c.optString("g")); ubah = true; } return ubah; } t.put("v", 1).put("utang", c.optLong("utang")).put("sampai", c.optLong("sampai")).put("detik", (long) Math.floor(c.optDouble("detik", 0) / 60) * 60).put("u", c.optLong("u")).put("g", c.optString("g")); for (String[] k : Aturan.HARIAN) t.put(k[0], c.optString(k[0])).put(k[1], c.optDouble(k[1], 0)); }
    JSONObject isi = new JSONObject().put("rich_text", rt(t.toString())); if (!id.isEmpty()) jawab(j.panggil("PATCH", "pages/" + id, new JSONObject().put("properties", new JSONObject().put("Isi", isi)).toString()));
    else jawab(j.panggil("POST", "pages", new JSONObject().put("parent", new JSONObject().put("type", "data_source_id").put("data_source_id", ds)).put("properties", new JSONObject().put(judul, new JSONObject().put("title", rt("Tebusan OCTAMind, jangan diubah"))).put("Isi", isi).put("Kode", new JSONObject().put("rich_text", rt(KODE))).put("Arsip", new JSONObject().put("checkbox", true))).toString()));
    synchronized (gembok) { JSONObject c = Aturan.anak(m, "catur"); if (c.optString("g").equals(t.optString("g"))) Aturan.isi(c, "kg", t.optString("g")); } return true;
  }
}
