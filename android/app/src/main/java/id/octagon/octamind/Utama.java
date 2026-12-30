package id.octagon.octamind;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.text.TextUtils;
import android.util.Log;
import android.view.WindowInsets;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Layar utama: halaman OCTAMind dari dalam aplikasi, ditambah hal yang hanya bisa dilakukan Android. */
public class Utama extends Activity {
  private static final String KJ = java.util.UUID.randomUUID().toString(); static final String ASAL = "https://octa.lokal/"; @SuppressLint("StaticFieldLeak") private static Utama satu; private static final Handler H = new Handler(Looper.getMainLooper());
  private boolean rumah; private static String tuju; private WebView w; private ValueCallback<Uri[]> pilih; private GeolocationPermissions.Callback lokasi; private String asalLokasi; private JSONObject tungguMusik, tungguSehat; private TextToSpeech ucap; private final ExecutorService kerja = Executors.newFixedThreadPool(2);
  static boolean ada() { return satu != null; }
  static void js(String t) { H.post(() -> { if (satu != null && satu.w != null) satu.w.evaluateJavascript(t, null); }); }
  static void kabari() { H.post(() -> { if (satu != null) satu.negara(); }); }
  private void negara() { JSONObject o = Data.ambil(this).negara(System.currentTimeMillis()); Aturan.isi(o, "izinHp", izinHp()); js("window.terimaHp&&terimaHp(" + aman(o.toString()) + ")"); }
  static String aman(String t) { return t.replace("\u2028", "\\u2028").replace("\u2029", "\\u2029"); }

  @SuppressLint("SetJavaScriptEnabled") @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    // Android memisahkan jendela layar utama dari jendela biasa. Datanya satu, jadi yang boleh hidup juga hanya satu.
    rumah = getIntent().hasCategory(Intent.CATEGORY_HOME); Utama lain = satu; if (lain != null && lain != this && !lain.isFinishing() && lain.getTaskId() != getTaskId()) { if (!rumah && lain.rumah && beranda()) { tuju = hal(getIntent()); finish(); startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return; } lain.finishAndRemoveTask(); }
    satu = this; if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false); getWindow().setStatusBarColor(Color.TRANSPARENT); getWindow().setNavigationBarColor(Color.TRANSPARENT); Fokus.saluran(this); FrameLayout f = new FrameLayout(this); f.setBackgroundColor(Color.BLACK); w = new WebView(this); w.setBackgroundColor(Color.BLACK); f.addView(w, new FrameLayout.LayoutParams(-1, -1)); setContentView(f);
    f.setOnApplyWindowInsetsListener((v, i) -> { if (Build.VERSION.SDK_INT >= 30) { android.graphics.Insets q = i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime() | WindowInsets.Type.displayCutout()); v.setPadding(q.left, q.top, q.right, q.bottom); return WindowInsets.CONSUMED; } v.setPadding(i.getSystemWindowInsetLeft(), i.getSystemWindowInsetTop(), i.getSystemWindowInsetRight(), i.getSystemWindowInsetBottom()); return i.consumeSystemWindowInsets(); });
    WebSettings s = w.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setAllowFileAccess(false); s.setAllowContentAccess(false); s.setMediaPlaybackRequiresUserGesture(false); s.setTextZoom(100); s.setGeolocationEnabled(true);
    w.addJavascriptInterface(new Jembatan(), "OctaHp"); w.setWebViewClient(new Klien()); w.setWebChromeClient(new Krom()); w.loadUrl(ASAL + "hp.html"); if (Build.VERSION.SDK_INT >= 33) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0, this::kembali);
  }
  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); String h = hal(i); if (h != null) js("bukaDariHp(" + JSONObject.quote(h) + ")"); else if (i.hasCategory(Intent.CATEGORY_HOME)) { String t = tuju; tuju = null; js(t == null ? "window.pulangHp&&pulangHp()" : "bukaDariHp(" + JSONObject.quote(t) + ")"); } }
  @Override protected void onResume() { super.onResume(); Tampilan.maju(); Tebus.cek(this, 5000); if (pergi > 0 && android.os.SystemClock.elapsedRealtime() - pergi > 60000 && Brankas.ambil(this).kunci()) js("window.kunciHp&&kunciHp()"); Fokus.tutup(this, false); negara(); js("window.kembaliHp&&kembaliHp()"); }
  /** Health Connect membuka aplikasi ini untuk menjelaskan pemakaian datanya. Penjelasannya ada di halaman Olahraga. */
  private static String hal(Intent i) { return "android.intent.action.VIEW_PERMISSION_USAGE".equals(i.getAction()) ? "olah" : i.getStringExtra("hal"); }
  // Melonggarkan batas hiburan: tunggu 1 atau 5 menit tanpa meninggalkan aplikasi.
  private JSONObject lepas; private long lepasN; private final Runnable lepasTik = this::urusLepas;
  private void mulaiLepas(JSONObject b) { Data d = Data.ambil(this); if (b == null) return; synchronized (d) { if (d.m.optJSONObject("sesi") != null) { js("kabar('Selesaikan fokus dulu, lalu ubah aturan ini.')"); return; } if (!Aturan.longgar(Aturan.anak(d.s, "syarat"), b)) { d.syarat(b); return; } } lepas = b; lepasN = android.os.SystemClock.elapsedRealtime(); getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); urusLepas(); }
  private void akhirLepas(String hasil) { if (lepas == null) return; H.removeCallbacks(lepasTik); getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); JSONObject b = lepas; lepas = null; if (hasil.equals("selesai")) { Data.ambil(this).syarat(b); js("s.syarat=" + aman(b.toString()) + ";kabar('Aturan hiburan sudah diubah.')"); } js("lepasMasuk({jalan:false,hasil:'" + hasil + "'})"); }
  private void urusLepas() { if (lepas == null) return; Data d = Data.ambil(this); long penuh; synchronized (d) { penuh = Aturan.tunda(Aturan.anak(d.s, "syarat")) * 60000L; } long sisa = penuh - (android.os.SystemClock.elapsedRealtime() - lepasN); if (sisa <= 0) { akhirLepas("selesai"); return; } js("lepasMasuk({jalan:true,sisa:" + sisa + ",penuh:" + penuh + "})"); H.postDelayed(lepasTik, 500); }
  private long pergi; @Override protected void onPause() { super.onPause(); Tampilan.mundur(); pergi = android.os.SystemClock.elapsedRealtime(); akhirLepas("batal"); }
  private void kembali() { w.evaluateJavascript("window.mundurHp?mundurHp():false", v -> { if (!"true".equals(v) && !beranda()) moveTaskToBack(true); }); }
  // ---- layar utama HP
  private ComponentName namaBeranda() { return new ComponentName(this, getPackageName() + ".Beranda"); }
  private boolean beranda() { ResolveInfo r = getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY); return r != null && r.activityInfo.packageName.equals(getPackageName()); }
  private long mintaN; private void aturBeranda(boolean on) {
    getPackageManager().setComponentEnabledSetting(namaBeranda(), on ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED : PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP); if (!on) { H.postDelayed(this::negara, 600); js("kabar('Layar bawaan HP dipakai lagi.')"); return; }
    H.postDelayed(() -> { if (Build.VERSION.SDK_INT >= 29) { android.app.role.RoleManager r = getSystemService(android.app.role.RoleManager.class); if (r != null && r.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME) && !r.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)) { mintaN = android.os.SystemClock.elapsedRealtime(); try { startActivityForResult(r.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME), 6); return; } catch (RuntimeException e) { Log.i("octa", "peran", e); } } } buka(new Intent(Settings.ACTION_HOME_SETTINGS)); }, 400);
  }
  /** Foto latar digambar di belakang halaman, dipotong supaya memenuhi layar, dan sedikit digelapkan supaya tulisannya terbaca. */
  private static final class Foto extends android.graphics.drawable.Drawable { private final android.graphics.Bitmap b; private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG); Foto(android.graphics.Bitmap b) { this.b = b; } @Override public void draw(android.graphics.Canvas c) { android.graphics.Rect r = getBounds(); float q = Math.max(r.width() / (float) b.getWidth(), r.height() / (float) b.getHeight()), l = b.getWidth() * q, t = b.getHeight() * q, x = r.left + (r.width() - l) / 2, y = r.top + (r.height() - t) / 2; c.save(); c.clipRect(r); c.drawBitmap(b, null, new android.graphics.RectF(x, y, x + l, y + t), p); c.drawColor(0x55000000); c.restore(); } @Override public void setAlpha(int a) { p.setAlpha(a); } @Override public void setColorFilter(android.graphics.ColorFilter f) { p.setColorFilter(f); } @Override public int getOpacity() { return android.graphics.PixelFormat.OPAQUE; } }
  private java.io.File berkasLatar() { return new java.io.File(getFilesDir(), "latar.jpg"); }
  private void latar(boolean on) { android.graphics.Bitmap b = on ? android.graphics.BitmapFactory.decodeFile(berkasLatar().getPath()) : null; android.view.View f = (android.view.View) w.getParent(); if (b == null) f.setBackgroundColor(Color.BLACK); else f.setBackground(new Foto(b)); w.setBackgroundColor(b == null ? Color.BLACK : Color.TRANSPARENT); }
  private void simpanLatar(JSONObject m) { kerja.execute(() -> { JSONObject o = new JSONObject(); String t = m.optString("data"); int k = t.indexOf(','); try { byte[] b = android.util.Base64.decode(t.substring(k + 1), android.util.Base64.DEFAULT); android.graphics.BitmapFactory.Options u = new android.graphics.BitmapFactory.Options(); u.inJustDecodeBounds = true; android.graphics.BitmapFactory.decodeByteArray(b, 0, b.length, u); if (u.outWidth <= 0) throw new IOException("bukan gambar"); java.io.File s = new java.io.File(getFilesDir(), "latar.baru"); try (java.io.FileOutputStream f = new java.io.FileOutputStream(s)) { f.write(b); } Aturan.isi(o, "ok", s.renameTo(berkasLatar())); } catch (IOException | IllegalArgumentException e) { Log.i("octa", "latar", e); } balas(m, o); }); }
  private byte[] ikonApp(String p) throws IOException { try { android.graphics.drawable.Drawable d = getPackageManager().getApplicationIcon(p); int n = 144; android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(n, n, android.graphics.Bitmap.Config.ARGB_8888); d.setBounds(0, 0, n, n); d.draw(new android.graphics.Canvas(b)); java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(); b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o); b.recycle(); return o.toByteArray(); } catch (PackageManager.NameNotFoundException e) { throw new IOException(e); } }
  @SuppressWarnings("deprecation") @Override public void onBackPressed() { kembali(); }
  @Override protected void onDestroy() { if (satu == this) satu = null; if (ucap != null) ucap.shutdown(); kerja.shutdown(); if (w != null) w.destroy(); super.onDestroy(); }

  private boolean punya(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }
  private static String audio() { return Build.VERSION.SDK_INT >= 33 ? Manifest.permission.READ_MEDIA_AUDIO : Manifest.permission.READ_EXTERNAL_STORAGE; }
  private boolean penjaga() { String a = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES); if (a == null) return false; TextUtils.SimpleStringSplitter p = new TextUtils.SimpleStringSplitter(':'); p.setString(a); ComponentName k = new ComponentName(this, Penjaga.class); while (p.hasNext()) if (k.equals(ComponentName.unflattenFromString(p.next()))) return true; return false; }
  private JSONObject izinHp() { JSONObject o = new JSONObject(); Aturan.isi(o, "beranda", beranda()); Aturan.isi(o, "penjaga", penjaga()); Aturan.isi(o, "atas", Settings.canDrawOverlays(this)); Aturan.isi(o, "kabar", getSystemService(NotificationManager.class).areNotificationsEnabled()); Aturan.isi(o, "penuh", Build.VERSION.SDK_INT < 34 || getSystemService(NotificationManager.class).canUseFullScreenIntent()); Aturan.isi(o, "musik", punya(audio())); Aturan.isi(o, "baterai", getSystemService(android.os.PowerManager.class).isIgnoringBatteryOptimizations(getPackageName())); Aturan.isi(o, "notion", Kunci.ada(this)); Aturan.isi(o, "sehat", Sehat.boleh(this) ? "ya" : Sehat.bisa(this) ? "belum" : "tidak"); try { Aturan.isi(o, "versi", getPackageManager().getPackageInfo(getPackageName(), 0).versionName); } catch (PackageManager.NameNotFoundException e) { Log.w("octa", e); } return o; }
  private void buka(Intent i) { try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException e) { js("kabar('Tidak bisa dibuka di HP ini.')"); } }
  private void balas(JSONObject m, JSONObject o) { Aturan.isi(o, "balas", m.optInt("id")); js("balasHp(" + aman(o.toString()) + ")"); }

  private final class Jembatan {
    /** Kuncinya acak tiap kali aplikasi dibuka dan hanya ditulis di halaman utama, jadi bingkai YouTube tidak bisa memanggil ini. */
    @JavascriptInterface public String muat(String kj) { if (!KJ.equals(kj)) return "{}"; Data d = Data.ambil(Utama.this); synchronized (d) { return d.s.toString(); } }
    @JavascriptInterface public void kirim(String kj, String t) { if (!KJ.equals(kj)) return; try { JSONObject m = new JSONObject(t); if ("simpan".equals(m.optString("k"))) { Data.ambil(Utama.this).simpanS(m.getString("s")); Tempelan.segarkan(); return; } H.post(() -> pesan(m)); } catch (JSONException e) { Log.w("octa", e); } }
  }
  private void pesan(JSONObject m) {
    if (w == null) return; String g = null; Data d = Data.ambil(this); switch (m.optString("k")) {
      case "siap": negara(); String h = hal(getIntent()); if (h != null) { setIntent(new Intent()); js("bukaDariHp(" + JSONObject.quote(h) + ")"); } return;
      case "mulai": g = Fokus.mulai(this, m.optInt("menit"), m.optString("bidang"), m.optString("nama"), m.optString("kartu")); break; case "untuk": g = Fokus.untuk(this, m.optString("bidang"), m.optString("nama"), m.optString("kartu")); break; case "tambah": g = Fokus.tambah(this, m.optInt("menit")); break; case "jeda": g = Fokus.jeda(this, true); break; case "lanjut": g = Fokus.jeda(this, false); break; case "akhiri": g = Fokus.akhiri(this, m.optString("alasan")); break;
      case "terima": d.terima(m.optString("kunci"), Aturan.larik(m, "L")); return; case "alarm": Pengingat.simpan(this, Aturan.larik(m, "L")); return; case "beritahu": Fokus.beritahu(this, m.optString("judul"), m.optString("isi"), "layar"); return; case "coba": Pengingat.tampil(this, m.optString("judul", "Contoh alarm"), m.optString("catatan", "Begini tampilannya")); return;
      case "buka": { String u = m.optString("apa"); if (u.startsWith("https://") || u.startsWith("http://")) buka(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); else js("kabar('Berkas ini hanya ada di laptop.')"); return; }
      case "latar": if (m.optString("a").equals("simpan")) simpanLatar(m); else latar(m.optBoolean("on")); return; case "beranda": aturBeranda(m.optBoolean("on")); return;
      case "luncur": { Intent i = getPackageManager().getLaunchIntentForPackage(m.optString("p")); if (i == null) js("kabar('Tidak bisa dibuka di HP ini.')"); else buka(i); return; }
      case "lepas": if (m.optString("a").equals("mulai")) mulaiLepas(m.optJSONObject("syarat")); else akhirLepas("batal"); return;
      case "nonton": { String a = Aturan.rapi(m.optString("apa")); if (m.optString("a").equals("selesai")) { synchronized (d) { Aturan.akhiriNonton(d.m, a, System.currentTimeMillis()); Aturan.selesaiNonton(d.s, d.m, System.currentTimeMillis()); d.simpanM(); } Tebus.cek(this, 0); negara(); } else if (d.m.optJSONObject("sesi") != null && !Aturan.rujukBoleh(d.m, a, System.currentTimeMillis())) js("kabar('Selesaikan fokus dulu.')"); else Catur.minta(this, a); return; }
      case "koin": synchronized (d) { g = Aturan.koin(d.s, d.m, System.currentTimeMillis()); if (g == null) d.simpanM(); } Tebus.cek(this, 0); break;
      case "rujuk": synchronized (d) { long kn = System.currentTimeMillis(); if (m.optString("a").equals("batal")) Aturan.batalRujuk(d.m, m.optString("id"), kn); else g = Aturan.mintaRujuk(d.s, d.m, m.optString("apa"), m.optString("alasan"), m.optInt("menit"), kn); d.simpanM(); } break;
      case "catur": switch (m.optString("a")) { case "main": Catur.mulai(this); break; case "buka": Catur.buka(this); break; default: Catur.tutup(); negara(); } return;
      case "melayang": if (!Tempelan.boleh(this)) { buka(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))); return; } Tempelan.tampil(this, m.optString("apa", "*")); return;
      case "musik": Pemutar.perintah(this, m); return; case "ucap": ucapkan(m.optString("teks"), m.optString("bahasa")); return;
      case "spotify": { String p = Spotify.suruh(this, m.optString("a"), m.optString("apa")); if (p != null) js("kabar(" + JSONObject.quote(p) + ")"); js("window.spotifyHp&&spotifyHp(" + aman(Spotify.keadaan(this).toString()) + ")"); return; }
      case "redup": { android.view.WindowManager.LayoutParams l = getWindow().getAttributes(); boolean on = m.optBoolean("on"); l.screenBrightness = on ? 0.01f : -1f; getWindow().setAttributes(l); if (on) getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); else getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); return; }
      case "izin": switch (m.optString("apa")) { case "baterai": buka(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))); break; case "penjaga": buka(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); break; case "info": buka(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); break; case "atas": buka(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))); break; case "penuh": if (Build.VERSION.SDK_INT >= 34) buka(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + getPackageName()))); break; case "kabar": if (Build.VERSION.SDK_INT >= 33 && !punya(Manifest.permission.POST_NOTIFICATIONS) && !m.optBoolean("setelan")) requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, 3); else buka(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())); break; default: } return;
      case "aplikasi": kerja.execute(() -> { JSONObject o = new JSONObject(); Aturan.isi(o, "daftar", aplikasi()); balas(m, o); }); return;
      case "musikDaftar": if (!punya(audio())) { tungguMusik = m; requestPermissions(new String[] {audio()}, 2); return; } kerja.execute(() -> { JSONObject o = new JSONObject(); Aturan.isi(o, "daftar", lagu()); balas(m, o); }); return;
      case "kunci": kerja.execute(() -> { JSONObject o = new JSONObject(); try { Kunci.simpan(this, m.optString("nilai").trim()); Aturan.isi(o, "ok", true); } catch (Exception e) { Log.w("octa", "kunci", e); } balas(m, o); kabari(); }); return;
      case "sehat": if (m.optBoolean("minta") && Sehat.bisa(this) && !Sehat.boleh(this)) { if (tungguSehat != null) balas(tungguSehat, new JSONObject()); tungguSehat = m; requestPermissions(new String[] {Sehat.LATIHAN, Sehat.JARAK}, 5); return; } kerja.execute(() -> balas(m, Sehat.baca(this, System.currentTimeMillis()))); return;
      case "uang": kerja.execute(() -> balas(m, Brankas.ambil(this).pesan(m, System.currentTimeMillis()))); return;
      case "panggil": { String ds = Aturan.anak(d.s, "ntc").optString("ds"), uds = d.s.optString("uds"); JSONObject kj = Aturan.anak(d.s, "kj"); kerja.execute(() -> balas(m, Kunci.notion(this, m.optString("cara"), m.optString("jalur"), m.optString("badan"), ds, uds, kj))); return; } default: return; }
    if (g != null) js("kabar(" + JSONObject.quote(g) + ")"); negara();
  }
  private JSONArray aplikasi() { PackageManager p = getPackageManager(); List<ResolveInfo> L = p.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0); Map<String, String> M = new TreeMap<>(); for (ResolveInfo r : L) if (!r.activityInfo.packageName.equals(getPackageName())) M.put(r.activityInfo.packageName, r.loadLabel(p).toString()); JSONArray A = new JSONArray(); for (Map.Entry<String, String> e : M.entrySet()) { JSONObject o = new JSONObject(); Aturan.isi(o, "p", e.getKey()); Aturan.isi(o, "n", e.getValue()); A.put(o); } return A; }
  private JSONArray lagu() { JSONArray A = new JSONArray(); try (Cursor c = getContentResolver().query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, new String[] {MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST}, MediaStore.Audio.Media.DURATION + " > 30000", null, MediaStore.Audio.Media.TITLE)) { while (c != null && c.moveToNext() && A.length() < 5000) { JSONObject o = new JSONObject(); Aturan.isi(o, "i", c.getLong(0)); Aturan.isi(o, "n", c.getString(1)); String a = c.getString(2); Aturan.isi(o, "a", a == null || a.equals("<unknown>") ? "" : a); A.put(o); } } catch (RuntimeException e) { Log.w("octa", e); } return A; }
  private void ucapkan(String t, String b) { if (t.length() > 600) return; if (ucap == null) { ucap = new TextToSpeech(this, k -> { if (k == TextToSpeech.SUCCESS) ucapkan(t, b); else js("kabar('Pembaca suara tidak ada di HP ini.')"); }); return; } if (ucap.setLanguage(Locale.forLanguageTag(b)) < 0) js("kabar('Suara bahasa ini belum terpasang di HP.')"); ucap.speak(t, TextToSpeech.QUEUE_FLUSH, null, "o"); }

  private final class Klien extends WebViewClient {
    private final Map<String, String> JENIS = new HashMap<>(); { JENIS.put("html", "text/html"); JENIS.put("js", "text/javascript"); JENIS.put("css", "text/css"); JENIS.put("woff2", "font/woff2"); JENIS.put("json", "application/json"); }
    @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { Uri u = r.getUrl(); if (!"octa.lokal".equals(u.getHost())) return null; String n = u.getLastPathSegment(); Map<String, String> K = new HashMap<>(); K.put("Cache-Control", "no-store"); try { if (n != null && u.getPathSegments().size() == 2 && u.getPathSegments().get(0).equals("ikon")) { byte[] b = ikonApp(n); K.put("Cache-Control", "max-age=86400"); return new WebResourceResponse("image/png", null, 200, "OK", K, new ByteArrayInputStream(b)); } if (n == null || !n.matches("[a-z0-9]+\\.(html|js|css|woff2|json)")) throw new IOException(); java.io.InputStream isi = getAssets().open(n); if (n.equals("hp.html")) { if (!r.isForMainFrame()) throw new IOException(); isi = new ByteArrayInputStream(new String(baca(isi), java.nio.charset.StandardCharsets.UTF_8).replace("data-kj=\"\"", "data-kj=\"" + KJ + "\"").getBytes(java.nio.charset.StandardCharsets.UTF_8)); } return new WebResourceResponse(JENIS.get(n.substring(n.lastIndexOf('.') + 1)), "utf-8", 200, "OK", K, isi); } catch (IOException e) { return new WebResourceResponse("text/plain", "utf-8", 404, "Tidak ada", K, new ByteArrayInputStream(new byte[0])); } }
    private byte[] baca(java.io.InputStream i) throws IOException { java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(); byte[] b = new byte[8192]; int n; while ((n = i.read(b)) > 0) o.write(b, 0, n); i.close(); return o.toByteArray(); }
    /** Bingkai di dalam halaman hanya boleh pemutar YouTube. Tautan lain dibuka di browser. */
    @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { if (r.getUrl().toString().startsWith(ASAL)) return false; if (!r.isForMainFrame()) return !r.getUrl().toString().startsWith("https://www.youtube-nocookie.com/embed/"); if (r.hasGesture() && "https".equals(r.getUrl().getScheme())) buka(new Intent(Intent.ACTION_VIEW, r.getUrl())); return true; }
    @Override public boolean onRenderProcessGone(WebView v, android.webkit.RenderProcessGoneDetail d) { recreate(); return true; }
  }
  private final class Krom extends WebChromeClient {
    @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> k, FileChooserParams p) { if (pilih != null) pilih.onReceiveValue(null); pilih = k; Intent i = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE); boolean g = p.getAcceptTypes().length > 0 && p.getAcceptTypes()[0].startsWith("image"); i.setType(g ? "image/*" : "*/*"); if (!g) i.putExtra(Intent.EXTRA_MIME_TYPES, new String[] {"application/epub+zip", "text/plain", "text/markdown", "text/xml", "application/xml", "application/gpx+xml", "application/vnd.garmin.tcx+xml", "application/octet-stream"}); try { startActivityForResult(i, 1); } catch (RuntimeException e) { pilih = null; return false; } return true; }
    @Override public void onGeolocationPermissionsShowPrompt(String o, GeolocationPermissions.Callback k) { if (!o.startsWith("https://octa.lokal")) { k.invoke(o, false, false); return; } if (punya(Manifest.permission.ACCESS_COARSE_LOCATION)) { k.invoke(o, true, false); return; } lokasi = k; asalLokasi = o; requestPermissions(new String[] {Manifest.permission.ACCESS_COARSE_LOCATION}, 4); }
    @Override public boolean onConsoleMessage(android.webkit.ConsoleMessage c) { if (c.messageLevel() == android.webkit.ConsoleMessage.MessageLevel.ERROR) Log.e("octa-hal", c.message() + " " + c.sourceId() + ":" + c.lineNumber()); return true; }
  }
  @Override protected void onActivityResult(int k, int r, Intent i) { super.onActivityResult(k, r, i); if (k == 6) { if (r != RESULT_OK && android.os.SystemClock.elapsedRealtime() - mintaN < 700) buka(new Intent(Settings.ACTION_HOME_SETTINGS)); else if (r != RESULT_OK) aturBeranda(false); else js("kabar('OCTAMind sekarang menjadi layar utama.')"); H.postDelayed(this::negara, 600); return; } if (k == 1 && pilih != null) { pilih.onReceiveValue(r == RESULT_OK && i != null && i.getData() != null ? new Uri[] {i.getData()} : null); pilih = null; } }
  @Override public void onRequestPermissionsResult(int k, String[] p, int[] h) { super.onRequestPermissionsResult(k, p, h); boolean ya = h.length > 0 && h[0] == PackageManager.PERMISSION_GRANTED; if (k == 4 && lokasi != null) { lokasi.invoke(asalLokasi, ya, false); lokasi = null; } if (k == 5 && tungguSehat != null) { JSONObject m = tungguSehat; tungguSehat = null; Aturan.isi(m, "minta", false); pesan(m); } if (k == 2 && tungguMusik != null) { JSONObject m = tungguMusik; tungguMusik = null; if (ya) pesan(m); else balas(m, new JSONObject()); } negara(); }
}
