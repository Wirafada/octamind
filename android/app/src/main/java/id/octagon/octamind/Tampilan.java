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
  static int dp(Context c, float n) { return Math.round(n * c.getResources().getDisplayMetrics().density); }
  static GradientDrawable kotak(Context c, int isi, int garis, float r) { GradientDrawable g = new GradientDrawable(); g.setColor(isi); g.setStroke(dp(c, 1), garis); g.setCornerRadius(dp(c, r)); return g; }
  static TextView teks(Context c, String t, float sp, int warna, boolean tipis) { TextView v = new TextView(c); v.setText(t); v.setTextSize(sp); v.setTextColor(warna); v.setGravity(Gravity.CENTER); v.setTypeface(Typeface.create(tipis ? "sans-serif-light" : "sans-serif", Typeface.NORMAL)); return v; }
  static Button tombol(Context c, String t, boolean utama, Runnable f) { Button b = new Button(c); b.setText(Bahasa.t(c, t)); b.setAllCaps(false); b.setTextSize(16); b.setTextColor(utama ? Color.BLACK : Color.WHITE); b.setStateListAnimator(null); b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44888888), kotak(c, utama ? Color.WHITE : Color.BLACK, utama ? Color.WHITE : 0xFF6E6E6E, 28), null)); b.setMinHeight(dp(c, 54)); b.setOnClickListener(v -> f.run()); return b; }
  static LinearLayout kolom(Activity a) { LinearLayout l = new LinearLayout(a); l.setOrientation(LinearLayout.VERTICAL); l.setGravity(Gravity.CENTER_HORIZONTAL); l.setBackgroundColor(Color.BLACK); int p = dp(a, 26); l.setPadding(p, p, p, p); l.setOnApplyWindowInsetsListener((v, w) -> { if (android.os.Build.VERSION.SDK_INT >= 30) { android.graphics.Insets i = w.getInsets(android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.ime()); v.setPadding(p + i.left, p + i.top, p + i.right, p + i.bottom); } else v.setPadding(p + w.getSystemWindowInsetLeft(), p + w.getSystemWindowInsetTop(), p + w.getSystemWindowInsetRight(), p + w.getSystemWindowInsetBottom()); return w; }); a.setContentView(l); return l; }
  static void tambah(LinearLayout l, View v, float atas) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); p.topMargin = dp(l.getContext(), atas); l.addView(v, p); }
  static void isi(LinearLayout l) { l.addView(new View(l.getContext()), new LinearLayout.LayoutParams(1, 0, 1)); }
  static String jam(long ms) { long d = Math.max(0, (ms + 999) / 1000), j = d / 3600; return (j > 0 ? j + "." : "") + String.format(java.util.Locale.ROOT, "%02d.%02d", d / 60 % 60, d % 60); }
}
