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
  @Override public void onAccessibilityEvent(AccessibilityEvent e) { if (e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) periksa(); }
  @Override public void onInterrupt() {}
  @Override public boolean onUnbind(Intent i) { mati(); return super.onUnbind(i); }
  @Override public void onDestroy() { mati(); super.onDestroy(); }
  private void mati() { hidup = false; Catur.lepas(); h.removeCallbacks(tik); if (kotor) Data.ambil(this).simpanM(); Utama.kabari(); }
  private String nama(String p) { String n = label.get(p); if (n == null) { try { PackageManager m = getPackageManager(); n = m.getApplicationLabel(m.getApplicationInfo(p, 0)).toString(); } catch (PackageManager.NameNotFoundException e) { n = ""; } label.put(p, n); } return n; }
  private static boolean berpaket(AccessibilityNodeInfo r) { return r != null && r.getPackageName() != null; }
  /** Aplikasi yang sedang dipakai. Menyentuh kapsul atau catatan melayang membuat jendela itu dianggap aktif, jadi yang dicari lalu jendela aplikasi di bawahnya. */
  private AccessibilityNodeInfo depan() { AccessibilityNodeInfo r = getRootInActiveWindow(); if (berpaket(r) && !getPackageName().contentEquals(r.getPackageName())) return r; AccessibilityNodeInfo atas = null; for (AccessibilityWindowInfo w : getWindows()) { if (w.getType() != AccessibilityWindowInfo.TYPE_APPLICATION) continue; AccessibilityNodeInfo q = w.getRoot(); if (!berpaket(q)) continue; if (w.isFocused()) return q; if (atas == null) atas = q; } return atas != null ? atas : r; }
  private void periksa() {
    long t = SystemClock.elapsedRealtime(); double dt = Math.min(3, (t - lalu) / 1000.0); lalu = t; Fokus.tutup(this, false); if (!getSystemService(PowerManager.class).isInteractive()) return; Catur.main = false;
    AccessibilityNodeInfo r = depan(); if (r == null || r.getPackageName() == null) return; String p = r.getPackageName().toString(); if (p.equals(getPackageName())) { Catur.lepas(); return; } if (p.equals("com.android.systemui")) return;
    String s = "", id = BROWSER.get(p); if (id != null) { List<AccessibilityNodeInfo> L = r.findAccessibilityNodeInfosByViewId(id); if (L.isEmpty()) for (AccessibilityWindowInfo w : getWindows()) { AccessibilityNodeInfo q = w.getRoot(); if (q != null && p.contentEquals(q.getPackageName() == null ? "" : q.getPackageName())) { L = q.findAccessibilityNodeInfosByViewId(id); if (!L.isEmpty()) break; } } if (!L.isEmpty() && !L.get(0).isFocused()) { CharSequence u = L.get(0).getText(); s = Aturan.host(u == null ? "" : u.toString()); } if (s.isEmpty() && p.equals(pkgLalu)) s = situsLalu; } situsLalu = s; pkgLalu = p;
    long n = System.currentTimeMillis(); Data d = Data.ambil(this); Aturan.Tahan a; boolean syarat = false; String habis = null; synchronized (d) { JSONObject S = d.s, M = d.m; String l = nama(p); if (Aturan.hiburan(S, p, l, s) != null) Aturan.pakai(M, "main", dt, n); Aturan.pakai(M, "layar", dt, n); String pf = Aturan.platform(S, l, s); if (!pf.isEmpty()) Aturan.pakai(M, "app:" + pf, dt, n); if (Aturan.catur(p, s)) { Catur.main = true; if (!Aturan.terbuka(S, M, n)) Catur.n = n; syarat = Aturan.bermain(S, M, dt, n); if (syarat) { Catur.siap = true; Catur.n = n; } } kotor = true; String hb = Aturan.hiburan(S, p, l, s); Catur.hibur = hb == null ? "" : hb; for (String x : Aturan.selesaiNonton(S, M, n)) { d.simpanM(); if (x.equalsIgnoreCase(Aturan.rapi(Catur.hibur))) habis = x; else Fokus.beritahu(this, Bahasa.t(this, "Waktu " + x + " habis"), Bahasa.t(this, "Terbuka lagi setelah kamu memilih waktu baru."), "fokus"); } a = habis != null ? new Aturan.Tahan(habis, "habis", "Waktu " + habis + " habis", Aturan.habis(S, M, habis, n), Aturan.butuh(S, habis, "", habis) && Aturan.gratis(S, M, n) == 0 && Aturan.sudah(S, M, n) && !Aturan.terbuka(S, M, n) ? Aturan.anak(M, "catur").optLong("sampai") : 0) : Aturan.cek(S, M, p, l, s, n); if (syarat || n - tulis > 60000) { d.simpanM(); tulis = n; kotor = false; } }
    if (syarat) { String sb; synchronized (d) { sb = Aturan.sudah(d.s, d.m, n) ? "Tekan tombol Buka, lalu pilih berapa menit." : "Tinggal " + Aturan.duluBelajar(d.s, d.m, n) + "."; } Fokus.beritahu(this, Bahasa.t(this, "Tebusan lunas"), Bahasa.t(this, sb), "fokus"); Utama.kabari(); }
    if (a != null) Catur.lepas(); else Catur.tampil(this, d, n);
    if (syarat || habis != null || Catur.main) Tebus.cek(this, 20000); else if (!Catur.hibur.isEmpty() && Aturan.butuh(d.s, Catur.hibur, "", Catur.hibur)) Tebus.cek(this, 15000); else Tebus.cek(this, 300000);
    if (habis != null) { performGlobalAction(GLOBAL_ACTION_HOME); Utama.kabari(); } if (a != null && (habis != null || t - tampil > 900)) { tampil = t; startActivity(LayarTahan.niat(this, a)); }
  }
}
