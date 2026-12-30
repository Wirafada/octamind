package id.octagon.octamind;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

/** Melihat aplikasi yang terbuka dan alamat situs di browser, lalu menutupinya kalau aturannya berkata begitu. Tidak ada nama atau alamat yang disimpan. */
public class Penjaga extends AccessibilityService {
  static volatile boolean hidup; private static final long JEDA = 1000; private static final Map<String, String> BROWSER = new HashMap<>();
  static { String[][] B = {{"com.android.chrome", "url_bar"}, {"com.chrome.beta", "url_bar"}, {"com.brave.browser", "url_bar"}, {"com.microsoft.emmx", "url_bar"}, {"com.vivaldi.browser", "url_bar"}, {"com.kiwibrowser.browser", "url_bar"}, {"com.sec.android.app.sbrowser", "location_bar_edit_text"}, {"org.mozilla.firefox", "mozac_browser_toolbar_url_view"}, {"com.opera.browser", "url_field"}, {"com.opera.mini.native", "url_field"}, {"com.duckduckgo.mobile.android", "omnibarTextInput"}, {"com.mi.globalbrowser", "url"}, {"org.chromium.webview_shell", "url_field"}}; for (String[] b : B) BROWSER.put(b[0], b[0] + ":id/" + b[1]); }
  private final Handler h = new Handler(Looper.getMainLooper()); private final Map<String, String> label = new HashMap<>(); private long lalu, tulis, tampil; private boolean kotor; private String situsLalu = "", pkgLalu = "";
  private final Runnable tik = new Runnable() { @Override public void run() { periksa(); h.postDelayed(this, JEDA); } };
  @Override protected void onServiceConnected() { hidup = true; lalu = SystemClock.elapsedRealtime(); h.removeCallbacks(tik); h.post(tik); Utama.kabari(); }
  @Override public void onAccessibilityEvent(AccessibilityEvent e) { if (e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return; String q = e.getPackageName() == null ? "" : e.getPackageName().toString(); if (Tampilan.tampak == 0 && luncur(q)) Tampilan.terbuka = q; periksa(); }
  private final Map<String, Boolean> bisaLuncur = new HashMap<>();
  /** Benar untuk aplikasi biasa dan layar utama, bukan papan ketik atau bagian sistem. */
  private boolean luncur(String q) { if (q.isEmpty() || q.equals(getPackageName())) return false; Boolean b = bisaLuncur.get(q); if (b == null) { b = getPackageManager().getLaunchIntentForPackage(q) != null; bisaLuncur.put(q, b); } return b; }
  @Override public void onInterrupt() {}
  @Override public boolean onUnbind(Intent i) { mati(); return super.onUnbind(i); }
  @Override public void onDestroy() { mati(); super.onDestroy(); }
  private void mati() { hidup = false; Catur.lepas(); h.removeCallbacks(tik); if (kotor) Data.ambil(this).simpanM(); Utama.kabari(); }
  private String nama(String p) { String n = label.get(p); if (n == null) { try { PackageManager m = getPackageManager(); n = m.getApplicationLabel(m.getApplicationInfo(p, 0)).toString(); } catch (PackageManager.NameNotFoundException e) { n = ""; } label.put(p, n); } return n; }
  // Aplikasi terakhir yang benar-benar terbuka. Menyentuh kapsul atau catatan melayang membuat jendela kecil itu dianggap aktif, padahal aplikasinya tidak berganti.
  private String catatan = "";
  private void jejak(String t) { if (t.equals(catatan) || (getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) == 0) return; catatan = t; android.util.Log.i("octa-jaga", t); }
  /** Pengajuan kerja: memberi tahu saat disetujui, dan menandai yang waktunya habis. */
  private void rujuk(Data d, long n) { java.util.List<String> K = new java.util.ArrayList<>(); boolean ubah = false; synchronized (d) { org.json.JSONArray L = Aturan.larik(d.m, "rujuk"); for (int i = 0; i < L.length(); i++) { JSONObject x = L.optJSONObject(i); if (x == null) continue; String ke = Aturan.rujukKe(x, n); if (ke.equals("siap") && !x.optBoolean("kabar")) { Aturan.isi(x, "kabar", true); ubah = true; K.add(x.optString("apa") + " bisa dibuka " + x.optLong("menit") + " menit untuk kerja. Waktunya mulai saat dibuka."); } else if (ke.equals("selesai") && x.optLong("akhir") == 0) { Aturan.isi(x, "akhir", n); ubah = true; } } if (ubah) d.simpanM(); } for (String x : K) Fokus.beritahu(this, Bahasa.t(this, "Pengajuan disetujui"), Bahasa.t(this, x), "fokus"); if (ubah) Utama.kabari(); }
  private void periksa() {
    long t = SystemClock.elapsedRealtime(); double dt = Math.min(3, (t - lalu) / 1000.0); lalu = t; Fokus.tutup(this, false); if (!getSystemService(PowerManager.class).isInteractive()) return; rujuk(Data.ambil(this), System.currentTimeMillis()); Catur.main = false;
    if (android.os.Build.VERSION.SDK_INT >= 33) clearCache(); AccessibilityNodeInfo r = getRootInActiveWindow(); String p = r == null || r.getPackageName() == null ? "" : r.getPackageName().toString(); boolean pinjam = p.isEmpty() || p.equals(getPackageName()); jejak("aktif=" + p + " terbuka=" + Tampilan.terbuka + " sendiri=" + Tampilan.tampak);
    if (pinjam) { if (Tampilan.tampak > 0) { Catur.lepas(); return; } if (Tampilan.terbuka.isEmpty()) return; p = Tampilan.terbuka; } if (p.equals("com.android.systemui")) return; Tampilan.terbuka = p;
    String s = pinjam && p.equals(pkgLalu) ? situsLalu : "", id = BROWSER.get(p); if (id != null && !pinjam) { List<AccessibilityNodeInfo> L = r.findAccessibilityNodeInfosByViewId(id); if (L.isEmpty()) for (AccessibilityWindowInfo w : getWindows()) { AccessibilityNodeInfo q = w.getRoot(); if (q != null && p.contentEquals(q.getPackageName() == null ? "" : q.getPackageName())) { L = q.findAccessibilityNodeInfosByViewId(id); if (!L.isEmpty()) break; } } if (!L.isEmpty() && !L.get(0).isFocused()) { CharSequence u = L.get(0).getText(); s = Aturan.host(u == null ? "" : u.toString()); } if (s.isEmpty() && p.equals(pkgLalu)) s = situsLalu; } situsLalu = s; pkgLalu = p;
    long n = System.currentTimeMillis(); Data d = Data.ambil(this); Aturan.Tahan a; boolean syarat = false; String habis = null; synchronized (d) { JSONObject S = d.s, M = d.m; String l = nama(p); String hb = Aturan.hiburan(S, p, l, s); boolean baru = hb != null && Aturan.bukaRujuk(M, hb, n); if (hb != null) Aturan.pakai(M, Aturan.rujukJalan(M, hb, n) ? "rujuk" : "main", dt, n); Aturan.pakai(M, "layar", dt, n); String pf = Aturan.platform(S, l, s); if (!pf.isEmpty()) Aturan.pakai(M, "app:" + pf, dt, n); if (Aturan.catur(p, s)) { Catur.main = true; if (!Catur.siap) Catur.n = n; syarat = Aturan.bermain(S, M, dt, n); if (syarat) { Catur.siap = true; Catur.n = n; } } kotor = true; if (baru) d.simpanM(); Catur.hibur = hb == null ? "" : hb; for (String x : Aturan.selesaiNonton(S, M, n)) { d.simpanM(); if (x.equalsIgnoreCase(Aturan.rapi(Catur.hibur))) habis = x; else Fokus.beritahu(this, Bahasa.t(this, "Waktu " + x + " habis"), Bahasa.t(this, "Terbuka lagi setelah kamu memilih waktu baru."), "fokus"); } a = habis != null ? new Aturan.Tahan(habis, "habis", "Waktu " + habis + " habis", Aturan.habis(S, M, habis, n), 0) : Aturan.cek(S, M, p, l, s, n); if (syarat || n - tulis > 60000) { d.simpanM(); tulis = n; kotor = false; } }
    if (syarat) { Fokus.beritahu(this, Bahasa.t(this, "Catur 15 menit selesai"), Bahasa.t(this, "15 menit hiburan terbuka."), "fokus"); Utama.kabari(); }
    if (pinjam && habis == null) a = null;
    if (a != null) Catur.lepas(); else Catur.tampil(this, d, n);
    if (syarat || habis != null || Catur.main) Tebus.cek(this, 20000); else if (!Catur.hibur.isEmpty() && Aturan.syaratCatur(d.s)) Tebus.cek(this, 15000); else Tebus.cek(this, 300000);
    if (habis != null) { performGlobalAction(GLOBAL_ACTION_HOME); Utama.kabari(); } if (a != null && (habis != null || t - tampil > 900)) { tampil = t; startActivity(LayarTahan.niat(this, a)); }
  }
}
