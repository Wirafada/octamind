package id.octagon.octamind;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** Catatan tempel yang melayang di atas aplikasi lain. Bisa digeser, dilipat, dan ditulisi. */
public class Tempelan extends Service {
  static Tempelan satu; private WindowManager wm; private final Map<String, Kertas> K = new HashMap<>(); private final Handler h = new Handler(Looper.getMainLooper());
  static boolean boleh(android.content.Context c) { return Settings.canDrawOverlays(c); }
  static void tampil(android.content.Context c, String id) { if (boleh(c)) c.startForegroundService(new Intent(c, Tempelan.class).putExtra("id", id)); }
  @Override public IBinder onBind(Intent i) { return null; }
  @Override public void onCreate() { super.onCreate(); satu = this; wm = getSystemService(WindowManager.class); }
  @Override public int onStartCommand(Intent i, int f, int n) {
    PendingIntent t = PendingIntent.getService(this, 21, new Intent(this, Tempelan.class).setAction("tutup"), PendingIntent.FLAG_IMMUTABLE); Notification k = Fokus.kabar(this, "tempel", Bahasa.t(this, "Catatan tempel tampil"), Bahasa.t(this, "Ketuk untuk membuka OCTAMind")).setContentIntent(Fokus.buka(this, "tempel")).addAction(new Notification.Action.Builder(null, Bahasa.t(this, "Sembunyikan semua"), t).build()).build(); try { if (Build.VERSION.SDK_INT >= 34) startForeground(4, k, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE); else startForeground(4, k); } catch (IllegalStateException x) { android.util.Log.i("octa", "tempel", x); stopSelf(); return START_NOT_STICKY; }
    if ((i != null && "tutup".equals(i.getAction())) || !boleh(this)) { Tampilan.letak(this).edit().remove("tampil").apply(); stopSelf(); return START_NOT_STICKY; } String id = i == null ? "" : i.getStringExtra("id"); java.util.Set<String> lalu = i == null ? Tampilan.letak(this).getStringSet("tampil", new java.util.HashSet<>()) : java.util.Collections.emptySet(); JSONArray L = Aturan.larik(Data.ambil(this).s, "sticky"); for (int q = 0; q < L.length(); q++) { JSONObject x = L.optJSONObject(q); if (x != null && ("*".equals(id) || x.optString("id").equals(id) || lalu.contains(x.optString("id"))) && !K.containsKey(x.optString("id")) && K.size() < 8) K.put(x.optString("id"), new Kertas(x)); } if (K.isEmpty()) stopSelf(); else ingat(); return START_STICKY;
  }
  private void ingat() { Tampilan.letak(this).edit().putStringSet("tampil", new java.util.HashSet<>(K.keySet())).apply(); }
  /** HP diputar: catatannya dikembalikan ke dalam layar. */
  @Override public void onConfigurationChanged(android.content.res.Configuration c) { super.onConfigurationChanged(c); h.postDelayed(() -> { for (Kertas k : K.values()) k.rapikan(); }, 200); }
  /** Dipanggil saat isinya berubah dari halaman atau perangkat lain. */
  static void segarkan() { Tempelan t = satu; if (t != null) t.h.post(() -> { JSONArray L = Aturan.larik(Data.ambil(t).s, "sticky"); Map<String, JSONObject> A = new HashMap<>(); for (int i = 0; i < L.length(); i++) if (L.optJSONObject(i) != null) A.put(L.optJSONObject(i).optString("id"), L.optJSONObject(i)); for (String id : new java.util.ArrayList<>(t.K.keySet())) { JSONObject x = A.get(id); Kertas k = t.K.get(id); if (x == null) k.tutup(); else if (x.optLong("u") > k.u) k.muat(x); } }); }
  @Override public void onDestroy() { satu = null; for (Kertas k : new java.util.ArrayList<>(K.values())) k.lepas(); K.clear(); super.onDestroy(); }

  private final class Kertas {
    final String id; long u; private JSONArray isi; private int hal; private boolean gelap, lipat, muatan; private final LinearLayout l; private final EditText e; private final TextView n, judul; private final WindowManager.LayoutParams p; private int bx, by; private boolean tunda; private final Runnable simpan = this::catat;
    Kertas(JSONObject x) {
      id = x.optString("id"); android.content.Context c = Tempelan.this; l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); LinearLayout a = new LinearLayout(c); a.setGravity(Gravity.CENTER_VERTICAL); judul = Tampilan.teks(c, Bahasa.t(c, "Catatan"), 15, Color.BLACK, false); judul.setGravity(Gravity.CENTER_VERTICAL | Gravity.START); judul.setPadding(Tampilan.dp(c, 14), 0, 0, 0); judul.setSingleLine(true); a.addView(judul, new LinearLayout.LayoutParams(0, Tampilan.dp(c, 46), 1)); a.addView(tmb("‹", "Halaman sebelumnya", () -> pindah(-1))); n = Tampilan.teks(c, "1", 13, Color.GRAY, false); a.addView(n); a.addView(tmb("›", "Halaman berikutnya", () -> pindah(1))); a.addView(tmb("–", "Lipat", () -> lipat(!lipat))); a.addView(tmb("×", "Sembunyikan", this::tutup)); l.addView(a); e = new EditText(c); e.setBackground(null); e.setTextSize(17); e.setGravity(Gravity.TOP | Gravity.START); int q = Tampilan.dp(c, 14); e.setPadding(q, 0, q, q); l.addView(e, new LinearLayout.LayoutParams(-1, Tampilan.dp(c, 190)));
      p = new WindowManager.LayoutParams(Tampilan.dp(c, 270), WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH, PixelFormat.TRANSLUCENT); p.setTitle("OCTAMind catatan"); p.gravity = Gravity.TOP | Gravity.START; android.content.SharedPreferences S = Tampilan.letak(c); p.x = S.getInt("x:" + id, Tampilan.dp(c, 24 + K.size() * 18)); p.y = S.getInt("y:" + id, Tampilan.dp(c, 90 + K.size() * 34)); lipat = S.getBoolean("l:" + id, false);
      Tampilan.Gerak g = gerak(() -> true); for (int i = 0; i < a.getChildCount(); i++) Tampilan.geser(a.getChildAt(i), g); judul.setClickable(true); n.setClickable(true); judul.setOnClickListener(v -> { if (lipat) lipat(false); });
      // Isi catatan juga bisa dipakai menggeser, kecuali sedang ditulisi atau perlu digulir.
      Tampilan.geser(e, gerak(() -> !ditulis() && (e.getLayout() == null || e.getLayout().getHeight() <= e.getHeight()))); e.setOnClickListener(v -> tulis()); e.setOnFocusChangeListener((v, ada) -> { if (ada) tulis(); }); l.setFocusableInTouchMode(true); l.setOnTouchListener((v, m) -> { if (m.getAction() == MotionEvent.ACTION_OUTSIDE) fokus(false); return false; });
      e.addTextChangedListener(new TextWatcher() { @Override public void beforeTextChanged(CharSequence s, int a, int b, int d) {} @Override public void onTextChanged(CharSequence s, int a, int b, int d) {} @Override public void afterTextChanged(Editable s) { if (muatan) return; try { isi.put(hal, s.toString()); } catch (org.json.JSONException x) { return; } tunda = true; h.removeCallbacks(simpan); h.postDelayed(simpan, 800); } }); muat(x); wm.addView(l, p); l.post(this::rapikan);
    }
    private Tampilan.Gerak gerak(java.util.function.BooleanSupplier boleh) { return new Tampilan.Gerak() { public boolean mulai() { bx = p.x; by = p.y; return boleh.getAsBoolean(); } public void ke(int dx, int dy) { taruh(bx + dx, by + dy); } public void lepas() { Tampilan.letak(Tempelan.this).edit().putInt("x:" + id, p.x).putInt("y:" + id, p.y).apply(); } }; }
    /** Seluruh catatan selalu berada di dalam layar, jadi tidak pernah tersangkut di tepi. */
    private void taruh(int x, int y) { android.graphics.Point q = Tampilan.luas(wm, Tempelan.this); int X = Tampilan.jepit(x, 0, q.x - l.getWidth()), Y = Tampilan.jepit(y, 0, q.y - l.getHeight()); if (X == p.x && Y == p.y) return; p.x = X; p.y = Y; if (l.isAttachedToWindow()) wm.updateViewLayout(l, p); }
    void rapikan() { taruh(p.x, p.y); }
    private void lipat(boolean on) { lipat = on; Tampilan.letak(Tempelan.this).edit().putBoolean("l:" + id, on).apply(); pasang(); l.post(this::rapikan); }
    private boolean ditulis() { return (p.flags & WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) == 0; }
    private void tulis() { if (ditulis()) return; fokus(true); if (!e.hasFocus()) e.requestFocus(); e.postDelayed(() -> getSystemService(android.view.inputmethod.InputMethodManager.class).showSoftInput(e, 0), 120); }
    private TextView tmb(String t, String d, Runnable f) { TextView v = Tampilan.teks(Tempelan.this, t, 20, Color.BLACK, false); v.setContentDescription(Bahasa.t(Tempelan.this, d)); v.setMinWidth(Tampilan.dp(Tempelan.this, 40)); v.setMinHeight(Tampilan.dp(Tempelan.this, 46)); v.setOnClickListener(x -> f.run()); return v; }
    void muat(JSONObject x) { u = x.optLong("u"); isi = new JSONArray(); JSONArray L = Aturan.larik(x, "isi"); for (int i = 0; i < L.length(); i++) isi.put(L.optString(i)); if (isi.length() == 0) isi.put(""); hal = Math.min(hal, isi.length() - 1); gelap = x.optBoolean("gelap"); pasang(); }
    private void pasang() { int w = gelap ? Color.WHITE : Color.BLACK; l.setBackground(Tampilan.kotak(Tempelan.this, gelap ? 0xFF111111 : Color.WHITE, 0xFF8A8A8A, 10)); LinearLayout a = (LinearLayout) l.getChildAt(0); for (int i = 0; i < a.getChildCount(); i++) ((TextView) a.getChildAt(i)).setTextColor(a.getChildAt(i) == n ? 0xFF777777 : w); e.setTextColor(w); e.setHint(Bahasa.t(Tempelan.this, "Tulis di sini")); e.setHintTextColor(0xFF777777); muatan = true; if (!e.getText().toString().equals(isi.optString(hal))) e.setText(isi.optString(hal)); muatan = false; e.setVisibility(lipat ? View.GONE : View.VISIBLE); n.setText(hal + 1 + "/" + isi.length()); String j = isi.optString(hal).trim().split("\n")[0]; judul.setText(lipat && !j.isEmpty() ? j : "Catatan"); }
    private void pindah(int d) { int k = hal + d; if (k < 0) return; if (k >= isi.length()) { if (isi.optString(isi.length() - 1).trim().isEmpty()) return; isi.put(""); catat(); } hal = k; pasang(); }
    private void fokus(boolean on) { int f = on ? p.flags & ~WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL : p.flags | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE; if (f != p.flags) { p.flags = f; wm.updateViewLayout(l, p); } if (!on) l.requestFocus(); }
    /** Perubahan dititipkan ke data aplikasi, lalu diambil halaman. */
    private void catat() { tunda = false; h.removeCallbacks(simpan); Data d = Data.ambil(Tempelan.this); synchronized (d) { u = System.currentTimeMillis(); JSONObject x = new JSONObject(); Aturan.isi(x, "id", id); Aturan.isi(x, "isi", isi); Aturan.isi(x, "gelap", gelap); Aturan.isi(x, "u", u); JSONArray L = Aturan.larik(d.m, "tempel"), B = new JSONArray(); for (int i = 0; i < L.length(); i++) if (!L.optJSONObject(i).optString("id").equals(id)) B.put(L.optJSONObject(i)); try { B.put(new JSONObject(x.toString())); } catch (org.json.JSONException z) { return; } Aturan.isi(d.m, "tempel", B); JSONArray S = Aturan.larik(d.s, "sticky"); for (int i = 0; i < S.length(); i++) if (S.optJSONObject(i) != null && S.optJSONObject(i).optString("id").equals(id)) { Aturan.isi(S.optJSONObject(i), "isi", x.opt("isi")); Aturan.isi(S.optJSONObject(i), "u", u); } d.simpanM(); } Utama.kabari(); }
    void lepas() { if (tunda) catat(); try { wm.removeView(l); } catch (IllegalArgumentException x) { /* sudah lepas */ } }
    void tutup() { lepas(); K.remove(id); ingat(); if (K.isEmpty()) stopSelf(); }
  }
}
