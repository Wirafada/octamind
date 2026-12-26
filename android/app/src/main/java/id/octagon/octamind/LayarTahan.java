package id.octagon.octamind;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

/** Layar yang menutupi aplikasi atau situs yang ditahan. */
public class LayarTahan extends Activity {
  private final Handler h = new Handler(Looper.getMainLooper()); private TextView besar, pesan; private String apa = "", jenis = ""; private long sampai; private final Runnable tik = this::detik;
  @Override protected void onCreate(Bundle b) { super.onCreate(b); susun(getIntent()); }
  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); susun(i); }
  private void susun(Intent i) {
    apa = i.getStringExtra("apa"); jenis = i.getStringExtra("jenis"); sampai = i.getLongExtra("sampai", 0); LinearLayout l = Tampilan.kolom(this); Tampilan.isi(l); Tampilan.tambah(l, Tampilan.teks(this, i.getStringExtra("judul"), 30, 0xFFFFFFFF, true), 0); pesan = Tampilan.teks(this, i.getStringExtra("pesan"), 16, 0xFFA3A3A3, false); Tampilan.tambah(l, pesan, 12); besar = Tampilan.teks(this, "", 72, 0xFFFFFFFF, true); Tampilan.tambah(l, besar, 10); Tampilan.isi(l);
    EditText e = new EditText(this); e.setHint("Kenapa harus dibuka sekarang?"); e.setHintTextColor(0xFFA3A3A3); e.setTextColor(0xFFFFFFFF); e.setBackground(Tampilan.kotak(this, 0xFF0D0D0D, 0xFF6E6E6E, 20)); int p = Tampilan.dp(this, 16); e.setPadding(p, p, p, p); e.setVisibility(View.GONE); Tampilan.tambah(l, e, 10);
    if ("catur".equals(jenis)) Tampilan.tambah(l, Tampilan.tombol(this, "Main catur sekarang", true, this::catur), 10); if ("jatah".equals(jenis)) Tampilan.tambah(l, Tampilan.tombol(this, "Fokus 25 menit", true, () -> { Fokus.mulai(this, 25, "", ""); Utama.kabari(); pulang(); }), 10);
    Tampilan.tambah(l, Tampilan.tombol(this, "kerja".equals(jenis) ? "Kembali fokus" : "Tutup", !"catur".equals(jenis) && !"jatah".equals(jenis), this::pulang), 10);
    Button[] z = new Button[1]; z[0] = Tampilan.tombol(this, "Minta izin khusus", false, () -> { if (e.getVisibility() == View.GONE) { e.setVisibility(View.VISIBLE); e.requestFocus(); z[0].setText("Buka setelah 5 menit"); return; } Data d = Data.ambil(this); String g; synchronized (d) { g = Aturan.izin(d.m, apa, e.getText().toString(), System.currentTimeMillis()); if (g == null) d.simpanM(); } if (g != null) { e.setError(g); return; } e.setVisibility(View.GONE); z[0].setVisibility(View.GONE); detik(); }); Tampilan.tambah(l, z[0], 10); detik();
  }
  private void catur() { Intent t = getPackageManager().getLaunchIntentForPackage("com.chess"); if (t == null) t = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.chess.com/play")); t.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); try { startActivity(t); } catch (RuntimeException e) { Fokus.beritahu(this, "Chess.com tidak bisa dibuka", "Buka lewat browser.", "fokus"); } finish(); }
  private void pulang() { startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); finish(); }
  private void detik() {
    h.removeCallbacks(tik); long n = System.currentTimeMillis(), buka = 0; Data d = Data.ambil(this); boolean usai; synchronized (d) { JSONArray I = Aturan.larik(d.m, "izin"); for (int k = 0; k < I.length(); k++) { JSONObject x = I.optJSONObject(k); if (apa != null && apa.equalsIgnoreCase(x.optString("apa")) && x.optLong("tutup") > n) buka = x.optLong("buka"); } usai = (buka > 0 && buka <= n) || (sampai > 0 && sampai <= n) || ("kerja".equals(jenis) && d.m.optJSONObject("sesi") == null) || ("catur".equals(jenis) && Aturan.terbuka(d.m, n)); }
    if (usai) { finish(); return; } if (buka > n) { pesan.setText("Izin khusus terbuka dalam"); besar.setText(Tampilan.jam(buka - n)); } else if (sampai > 0) besar.setText(Tampilan.jam(sampai - n)); else besar.setText(sampai < 0 ? -sampai + " menit" : ""); besar.setTextSize(besar.length() > 6 ? 56 : 72); h.postDelayed(tik, 1000);
  }
  @SuppressWarnings("deprecation") @Override public void onBackPressed() { pulang(); }
  @Override protected void onDestroy() { h.removeCallbacks(tik); super.onDestroy(); }
}
