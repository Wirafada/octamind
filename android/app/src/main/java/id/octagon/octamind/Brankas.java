package id.octagon.octamind;

import android.content.Context;
import android.util.Log;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.json.JSONObject;

/** Data uang di HP: satu berkas yang dienkripsi kunci dari Android Keystore, jadi tidak terbaca di luar aplikasi ini. */
final class Brankas extends Uang {
  private static Brankas satu; private final File f; private boolean rusak;
  static synchronized Brankas ambil(Context c) { if (satu == null) satu = new Brankas(new File(c.getApplicationContext().getFilesDir(), "uang.dat")); return satu; }
  private Brankas(File f) { this.f = f; for (File x : new File[] {f, new File(f.getPath() + ".lama")}) if (x.exists()) try { w = new JSONObject(new String(Kunci.buka(Files.readAllBytes(x.toPath())), StandardCharsets.UTF_8)); rusak = false; return; } catch (Exception e) { rusak = true; Log.w("octa", "uang", e); } }
  @Override void tulis() throws Exception { File b = new File(f.getPath() + ".baru"); try (FileOutputStream o = new FileOutputStream(b)) { o.write(Kunci.tutup(w.toString().getBytes(StandardCharsets.UTF_8))); o.getFD().sync(); } if (f.exists() && !f.renameTo(new File(f.getPath() + ".lama"))) throw new java.io.IOException("cadangan gagal"); if (!b.renameTo(f)) throw new java.io.IOException("simpan gagal"); }
  /** Mengunci saat aplikasi lama ditinggalkan. Benar kalau tadinya terbuka. */
  synchronized boolean kunci() { boolean b = terbuka; terbuka = false; return b; }
  JSONObject pesan(JSONObject m, long kini) { JSONObject o = new JSONObject(); if (rusak) { Aturan.isi(o, "keadaan", "rusak"); Aturan.isi(o, "galat", "Data uang di HP ini tidak bisa dibuka."); return o; } try { return jalan(m, kini); } catch (Exception e) { Log.w("octa", "uang", e); Aturan.isi(o, "keadaan", "kunci"); Aturan.isi(o, "pin", true); Aturan.isi(o, "galat", "Belum tersimpan. Coba lagi."); return o; } }
}
