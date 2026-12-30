package id.octagon.octamind;

import android.content.Context;
import android.util.Log;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Dua berkas pribadi: data.json milik halaman, milik.json milik aplikasi. */
final class Data {
  private static Data satu;
  final File fs, fm; JSONObject s, m;
  static synchronized Data ambil(Context c) { if (satu == null) satu = new Data(c.getApplicationContext().getFilesDir()); return satu; }
  private Data(File d) { fs = new File(d, "data.json"); fm = new File(d, "milik.json"); s = baca(fs); m = baca(fm); }
  private static JSONObject baca(File f) { for (File x : new File[] {f, new File(f.getPath() + ".lama")}) if (x.exists()) try { return new JSONObject(new String(Files.readAllBytes(x.toPath()), StandardCharsets.UTF_8)); } catch (IOException | JSONException e) { Log.w("octa", e); } return new JSONObject(); }
  private static void tulis(File f, String t) { File b = new File(f.getPath() + ".baru"), l = new File(f.getPath() + ".lama"); try (FileOutputStream o = new FileOutputStream(b)) { o.write(t.getBytes(StandardCharsets.UTF_8)); o.getFD().sync(); } catch (IOException e) { Log.w("octa", e); return; } if (f.exists() && !f.renameTo(l)) Log.w("octa", "cadangan gagal"); if (!b.renameTo(f)) Log.w("octa", "simpan gagal"); }
  synchronized void simpanS(String t) throws JSONException { JSONObject o = new JSONObject(t); JSONObject y = Aturan.anak(s, "syarat"); if (Aturan.longgar(y, Aturan.anak(o, "syarat"))) { if (s.has("syarat")) o.put("syarat", y); else o.remove("syarat"); t = o.toString(); } s = o; tulis(fs, t); }
  synchronized void syarat(JSONObject y) { Aturan.isi(s, "syarat", y); tulis(fs, s.toString()); }
  synchronized void simpanM() { tulis(fm, m.toString()); }
  /** Keadaan untuk halaman. */
  synchronized JSONObject negara(long kini) { JSONObject o = new JSONObject(), j = new JSONObject(); Aturan.isi(j, "jatah", Math.round(Aturan.jatah(s, m, kini) * 10) / 10.0); Aturan.isi(j, "kena", Aturan.kena(s, m, kini)); Aturan.isi(j, "fokus", Math.round(Aturan.fokus(s, m, Aturan.tgl(kini, 0)) * 10) / 10.0); Aturan.isi(o, "jaga", j); Aturan.isi(o, "caturKini", Catur.keadaan(this, kini)); for (String k : new String[] {"sesi", "akhiri", "pakai", "catur", "nonton", "rujuk", "selesai", "tempel"}) if (m.has(k)) Aturan.isi(o, k, m.opt(k)); return o; }
  /** Halaman sudah menyimpan catatan ini, jadi salinannya boleh dilepas. */
  synchronized void terima(String kunci, JSONArray id) { java.util.HashSet<String> I = new java.util.HashSet<>(); for (int i = 0; i < id.length(); i++) I.add(id.optString(i)); JSONArray L = Aturan.larik(m, kunci), B = new JSONArray(); for (int i = 0; i < L.length(); i++) { JSONObject x = L.optJSONObject(i); if (x != null && !I.contains(x.optString("id") + (kunci.equals("tempel") ? ":" + x.optLong("u") : ""))) B.put(x); } Aturan.isi(m, kunci, B); simpanM(); }
}
