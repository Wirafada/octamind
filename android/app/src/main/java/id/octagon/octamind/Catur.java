package id.octagon.octamind;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;
import org.json.JSONObject;

/** Catur untuk membuka hiburan: kapsul hitung mundur di atas papan catur, lalu tombol untuk membuka situsnya. */
final class Catur {
  private Catur() {}
  static volatile long n; static volatile boolean siap, main; static volatile String hibur = ""; private static TextView v; private static boolean sembunyi; private static String isi = ""; private static long lalu;
  private static boolean aktif(Data d, long t) { return Aturan.syaratCatur(d.s) && !siap && n > 0 && t - n < 600000; }
  private static boolean bisaBuka(Data d, long t) { return siap && Aturan.bisa(d.s, d.m, t) && d.m.optJSONObject("sesi") == null; }
  private static boolean tunggu(Data d, long t) { return siap && Aturan.bisa(d.s, d.m, t) && d.m.optJSONObject("sesi") != null; }
  static JSONObject keadaan(Data d, long t) { JSONObject o = new JSONObject(); double sisa = Aturan.sisaCatur(d.m, t); Aturan.isi(o, "aktif", aktif(d, t)); Aturan.isi(o, "siap", bisaBuka(d, t)); Aturan.isi(o, "main", false); Aturan.isi(o, "sisa", Math.ceil(sisa)); Aturan.isi(o, "penuh", Aturan.BLOK * 60); Aturan.isi(o, "nama", Aturan.untukCatur(d.s)); return o; }
  private static void jalankan(Context c, Intent i) { try { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException e) { Fokus.beritahu(c, Bahasa.t(c, "Tidak bisa dibuka"), Bahasa.t(c, "Buka lewat browser."), "fokus"); } }
  static void mulai(Context c) { n = System.currentTimeMillis(); siap = false; Intent i = c.getPackageManager().getLaunchIntentForPackage("com.chess"); jalankan(c, i != null ? i : new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.chess.com/play"))); }
  static void buka(Context c) { Data d = Data.ambil(c); String a; synchronized (d) { a = Aturan.untukCatur(d.s); } minta(c, a); }
  /** Membuka hiburan dari OCTAMind: lewat pilihan menit dulu, atau layar tahan kalau belum boleh. */
  static void minta(Context c, String a) { Data d = Data.ambil(c); Aturan.Tahan t; synchronized (d) { t = Aturan.cek(d.s, d.m, "", a, Aturan.host(Aturan.alamat(a)), System.currentTimeMillis()); } if (t == null) { luncur(c, a); return; } jalankan(c, LayarTahan.niat(c, t).putExtra("luncur", true)); }
  static void luncur(Context c, String a) { Intent i = a.equalsIgnoreCase("YouTube") ? c.getPackageManager().getLaunchIntentForPackage("com.google.android.youtube") : null; String u = Aturan.alamat(a); if (i == null && u.isEmpty()) return; jalankan(c, i != null ? i : new Intent(Intent.ACTION_VIEW, Uri.parse(u))); }
  static void tutup() { n = 0; siap = false; lepas(); }
  static void lepas() { if (v == null) return; try { v.getContext().getSystemService(WindowManager.class).removeView(v); } catch (RuntimeException e) { /* sudah lepas */ } v = null; isi = ""; }
  /** Dipanggil layanan penahan tiap detik. Kapsulnya milik layanan itu, jadi tidak perlu izin tambahan. */
  static void tampil(AccessibilityService c, Data d, long t) {
    boolean b; String x; synchronized (d) { if (d.m.optJSONObject("sesi") != null) Aturan.tundaNonton(d.m, Math.max(0, Math.min(3000, t - lalu))); JSONObject hn = d.m.optJSONObject("sesi") != null ? null : Aturan.nonton(d.m, hibur, t); lalu = t; if (!Aturan.syaratCatur(d.s)) siap = false; else if (siap && t - n > 3600000) siap = false; b = bisaBuka(d, t); if (tunggu(d, t)) x = Aturan.untukCatur(d.s) + " setelah fokus"; else if (!b && !aktif(d, t)) { x = null; } else x = b ? "Buka " + Aturan.untukCatur(d.s) : "Catur  " + Aturan.menitDetik(Aturan.sisaCatur(d.m, t)) + (main ? "" : ", jeda"); if (hn != null) { long sisa = hn.optLong("tutup") - t; b = sisa <= 60000; x = sembunyi && !b ? null : hn.optString("apa") + "  " + Aturan.menitDetik(sisa / 1000.0); } else { JSONObject rj = Aturan.rujuk(d.m, hibur, t); if (rj != null && Aturan.rujukKe(rj, t).equals("jalan")) { long sisa = rj.optLong("mulai") + rj.optLong("menit") * 60000L - t; b = sisa <= 60000; x = sembunyi && !b ? null : rj.optString("apa") + ", kerja  " + Aturan.menitDetik(sisa / 1000.0); } else sembunyi = false; } }
    if (x == null) { lepas(); return; } if (v == null) { WindowManager.LayoutParams p = new WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT); p.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL; android.content.SharedPreferences S = Tampilan.letak(c); p.x = S.getInt("kapsulX", 0); p.y = S.getInt("kapsulY", Tampilan.dp(c, 96)); p.setTitle("OCTAMind catur"); TextView w = Tampilan.teks(c, "", 15, Color.WHITE, false); w.setPadding(Tampilan.dp(c, 18), 0, Tampilan.dp(c, 18), 0); w.setMinHeight(Tampilan.dp(c, 44)); WindowManager wm = c.getSystemService(WindowManager.class); android.graphics.Point A = Tampilan.luas(wm, c); p.y = Tampilan.jepit(p.y, 0, A.y - Tampilan.dp(c, 44)); p.x = Tampilan.jepit(p.x, -A.x / 2, A.x / 2);
      Tampilan.geser(w, new Tampilan.Gerak() { int bx, by; public boolean mulai() { bx = p.x; by = p.y; return true; } public void ke(int dx, int dy) { android.graphics.Point q = Tampilan.luas(wm, c); int s = Math.max(0, (q.x - w.getWidth()) / 2); p.x = Tampilan.jepit(bx + dx, -s, s); p.y = Tampilan.jepit(by - dy, 0, q.y - w.getHeight()); if (v == w) wm.updateViewLayout(w, p); } public void lepas() { S.edit().putInt("kapsulX", p.x).putInt("kapsulY", p.y).apply(); } });
      w.setOnClickListener(q -> { if (siap && isi.startsWith("Buka ")) buka(c); else jalankan(c, new Intent(c, Utama.class).putExtra("hal", "fokus")); }); w.setOnLongClickListener(q -> { sembunyi = true; tutup(); return true; }); try { c.getSystemService(WindowManager.class).addView(w, p); v = w; } catch (RuntimeException e) { return; } }
    if (!x.equals(isi)) { isi = x; v.setText(Bahasa.t(c, x)); v.setTextColor(b ? Color.BLACK : Color.WHITE); v.setBackground(Tampilan.kotak(c, b ? Color.WHITE : Color.BLACK, b ? Color.WHITE : 0xFF8A8A8A, 26)); }
  }
}
