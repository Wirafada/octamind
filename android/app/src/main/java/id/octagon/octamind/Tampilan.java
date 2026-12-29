package id.octagon.octamind;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Potongan tampilan hitam putih untuk layar tahan dan alarm. */
final class Tampilan {
  private Tampilan() {}
  /** Banyaknya layar OCTAMind yang sedang di depan. */
  static int tampak;
  // Aplikasi lain yang terakhir terbuka, menurut penahan. Dikosongkan begitu OCTAMind tampil, supaya tidak dikira masih di sana.
  static String terbuka = "";
  static void maju() { tampak++; terbuka = ""; }
  static void mundur() { tampak = Math.max(0, tampak - 1); }
  static int dp(Context c, float n) { return Math.round(n * c.getResources().getDisplayMetrics().density); }
  static GradientDrawable kotak(Context c, int isi, int garis, float r) { GradientDrawable g = new GradientDrawable(); g.setColor(isi); g.setStroke(dp(c, 1), garis); g.setCornerRadius(dp(c, r)); return g; }
  static TextView teks(Context c, String t, float sp, int warna, boolean tipis) { TextView v = new TextView(c); v.setText(t); v.setTextSize(sp); v.setTextColor(warna); v.setGravity(Gravity.CENTER); v.setTypeface(Typeface.create(tipis ? "sans-serif-light" : "sans-serif", Typeface.NORMAL)); return v; }
  static Button tombol(Context c, String t, boolean utama, Runnable f) { Button b = new Button(c); b.setText(Bahasa.t(c, t)); b.setAllCaps(false); b.setTextSize(16); b.setTextColor(utama ? Color.BLACK : Color.WHITE); b.setStateListAnimator(null); b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44888888), kotak(c, utama ? Color.WHITE : Color.BLACK, utama ? Color.WHITE : 0xFF6E6E6E, 28), null)); b.setMinHeight(dp(c, 54)); b.setOnClickListener(v -> f.run()); return b; }
  static LinearLayout kolom(Activity a) { LinearLayout l = new LinearLayout(a); l.setOrientation(LinearLayout.VERTICAL); l.setGravity(Gravity.CENTER_HORIZONTAL); l.setBackgroundColor(Color.BLACK); int p = dp(a, 26); l.setPadding(p, p, p, p); l.setOnApplyWindowInsetsListener((v, w) -> { if (android.os.Build.VERSION.SDK_INT >= 30) { android.graphics.Insets i = w.getInsets(android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.ime()); v.setPadding(p + i.left, p + i.top, p + i.right, p + i.bottom); } else v.setPadding(p + w.getSystemWindowInsetLeft(), p + w.getSystemWindowInsetTop(), p + w.getSystemWindowInsetRight(), p + w.getSystemWindowInsetBottom()); return w; }); a.setContentView(l); return l; }
  /** Ukuran layar yang boleh dipakai jendela melayang, tanpa bilah status dan navigasi. */
  static android.graphics.Point luas(android.view.WindowManager w, Context c) { if (android.os.Build.VERSION.SDK_INT >= 30) { android.view.WindowMetrics m = w.getMaximumWindowMetrics(); android.graphics.Insets i = m.getWindowInsets().getInsetsIgnoringVisibility(android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout()); return new android.graphics.Point(m.getBounds().width() - i.left - i.right, m.getBounds().height() - i.top - i.bottom); } android.util.DisplayMetrics d = c.getResources().getDisplayMetrics(); return new android.graphics.Point(d.widthPixels, d.heightPixels); }
  static int jepit(int n, int a, int b) { return Math.max(a, Math.min(Math.max(a, b), n)); }
  interface Gerak { boolean mulai(); void ke(int dx, int dy); void lepas(); }
  /** Geser dari bagian mana pun. Sentuhan biasa tetap sampai ke tombolnya, dan baru dibatalkan setelah jarinya benar-benar bergerak. */
  @android.annotation.SuppressLint("ClickableViewAccessibility") static void geser(View v, Gerak g) {
    int batas = android.view.ViewConfiguration.get(v.getContext()).getScaledTouchSlop(); float[] a = new float[2]; boolean[] k = new boolean[2];
    v.setOnTouchListener((x, m) -> { switch (m.getActionMasked()) {
      case android.view.MotionEvent.ACTION_DOWN: a[0] = m.getRawX(); a[1] = m.getRawY(); k[0] = false; k[1] = g.mulai(); return false;
      case android.view.MotionEvent.ACTION_MOVE: if (!k[1]) return false; if (!k[0]) { if (Math.hypot(m.getRawX() - a[0], m.getRawY() - a[1]) < batas) return false; k[0] = true; android.view.MotionEvent b = android.view.MotionEvent.obtain(m); b.setAction(android.view.MotionEvent.ACTION_CANCEL); x.onTouchEvent(b); b.recycle(); } g.ke(Math.round(m.getRawX() - a[0]), Math.round(m.getRawY() - a[1])); return true;
      case android.view.MotionEvent.ACTION_UP: case android.view.MotionEvent.ACTION_CANCEL: if (!k[0]) return false; k[0] = false; if (m.getActionMasked() == android.view.MotionEvent.ACTION_UP) g.ke(Math.round(m.getRawX() - a[0]), Math.round(m.getRawY() - a[1])); g.lepas(); return true;
      default: return k[0]; } });
  }
  static android.content.SharedPreferences letak(Context c) { return c.getSharedPreferences("letak", Context.MODE_PRIVATE); }
  static void tambah(LinearLayout l, View v, float atas) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); p.topMargin = dp(l.getContext(), atas); l.addView(v, p); }
  static void isi(LinearLayout l) { l.addView(new View(l.getContext()), new LinearLayout.LayoutParams(1, 0, 1)); }
  static String jam(long ms) { long d = Math.max(0, (ms + 999) / 1000), j = d / 3600; return (j > 0 ? j + "." : "") + String.format(java.util.Locale.ROOT, "%02d.%02d", d / 60 % 60, d % 60); }
}
