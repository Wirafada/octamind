package id.octagon.octamind;

import android.app.Activity;
import android.content.Intent;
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
  private final Handler h = new Handler(Looper.getMainLooper()); private TextView besar, pesan; private String apa = "", jenis = ""; private long sampai; private Button z0; private final Runnable tik = this::detik;
  @Override protected void onCreate(Bundle b) { super.onCreate(b); getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); susun(getIntent()); }
  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); susun(i); }
  static Intent niat(android.content.Context c, Aturan.Tahan a) { return new Intent(c, LayarTahan.class).putExtra("apa", a.apa).putExtra("jenis", a.jenis).putExtra("judul", a.judul).putExtra("pesan", a.pesan).putExtra("sampai", a.sampai).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION); }
  private void pilih(int menit, boolean luncur) { Data d = Data.ambil(this); String g; synchronized (d) { g = Aturan.mulaiNonton(d.s, d.m, apa, menit, System.currentTimeMillis()); if (g == null) d.simpanM(); } if (g != null) { pesan.setText(g); return; } Catur.tutup(); Catur.hibur = apa; Utama.kabari(); if (luncur) Catur.luncur(this, apa); finish(); }
  private void susun(Intent i) {
    apa = i.getStringExtra("apa"); jenis = i.getStringExtra("jenis"); sampai = i.getLongExtra("sampai", 0); LinearLayout l = Tampilan.kolom(this); Tampilan.isi(l); Tampilan.tambah(l, Tampilan.teks(this, i.getStringExtra("judul"), 30, 0xFFFFFFFF, true), 0); pesan = Tampilan.teks(this, i.getStringExtra("pesan"), 16, 0xFFA3A3A3, false); Tampilan.tambah(l, pesan, 12); besar = Tampilan.teks(this, "", 72, 0xFFFFFFFF, true); Tampilan.tambah(l, besar, 10); Tampilan.isi(l);
    EditText e = new EditText(this); e.setHint("Kenapa harus dibuka sekarang?"); e.setHintTextColor(0xFFA3A3A3); e.setTextColor(0xFFFFFFFF); e.setBackground(Tampilan.kotak(this, 0xFF0D0D0D, 0xFF6E6E6E, 20)); int p = Tampilan.dp(this, 16); e.setPadding(p, p, p, p); e.setVisibility(View.GONE); Tampilan.tambah(l, e, 10);
    boolean waktu = "pilih".equals(jenis) || "habis".equals(jenis), luncur = i.getBooleanExtra("luncur", false); if (waktu) { Data d = Data.ambil(this); java.util.List<Integer> P; boolean butuh; synchronized (d) { P = Aturan.pilihan(d.s, d.m, apa, System.currentTimeMillis()); butuh = Aturan.butuh(d.s, apa, "", apa); } if ("pilih".equals(jenis)) for (int n : P) Tampilan.tambah(l, Tampilan.tombol(this, n + " menit", true, () -> pilih(n, luncur)), 10); else if (butuh) Tampilan.tambah(l, Tampilan.tombol(this, "Main catur lagi", false, this::catur), 10); }
    if ("catur".equals(jenis)) Tampilan.tambah(l, Tampilan.tombol(this, "Main catur sekarang", true, this::catur), 10); if ("jatah".equals(jenis)) Tampilan.tambah(l, Tampilan.tombol(this, "Fokus 25 menit", true, () -> { Fokus.mulai(this, 25, "", ""); Utama.kabari(); pulang(); }), 10);
    Tampilan.tambah(l, Tampilan.tombol(this, "kerja".equals(jenis) ? "Kembali fokus" : "pilih".equals(jenis) ? "Tidak jadi" : "Tutup", !"pilih".equals(jenis) && !"catur".equals(jenis) && !"jatah".equals(jenis), this::pulang), 10);
    Button[] z = new Button[1]; z[0] = Tampilan.tombol(this, "Minta izin khusus", false, () -> { if (e.getVisibility() == View.GONE) { e.setVisibility(View.VISIBLE); e.requestFocus(); z[0].setText("catur".equals(jenis) ? "Tunggu " + Aturan.tunda(Aturan.anak(Data.ambil(this).s, "syarat")) + " menit tanpa pindah layar" : "Buka setelah 5 menit"); return; } Data d = Data.ambil(this); String g; synchronized (d) { g = Aturan.izin(d.m, apa, e.getText().toString(), System.currentTimeMillis(), "catur".equals(jenis) ? Aturan.tunda(Aturan.anak(d.s, "syarat")) : 5); if (g == null) d.simpanM(); } if (g != null) { e.setError(g); return; } e.setVisibility(View.GONE); z[0].setVisibility(View.GONE); detik(); }); z0 = z[0]; Tampilan.tambah(l, z[0], 10); if (waktu) z[0].setVisibility(View.GONE); detik();
  }
  private void catur() { Catur.mulai(this); finish(); }
  private void pulang() { startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); finish(); }
  private void detik() {
    h.removeCallbacks(tik); long n = System.currentTimeMillis(), buka = 0; Data d = Data.ambil(this); boolean usai; synchronized (d) { JSONArray I = Aturan.larik(d.m, "izin"); for (int k = 0; k < I.length(); k++) { JSONObject x = I.optJSONObject(k); if (apa != null && apa.equalsIgnoreCase(x.optString("apa")) && x.optLong("tutup") > n) buka = x.optLong("buka"); } usai = ("pilih".equals(jenis) && Aturan.nonton(d.m, apa, n) != null) || (buka > 0 && buka <= n) || (sampai > 0 && sampai <= n) || ("kerja".equals(jenis) && d.m.optJSONObject("sesi") == null) || ("catur".equals(jenis) && Aturan.terbuka(d.m, n)); }
    if (usai) { finish(); return; } if (buka > n) { pesan.setText("catur".equals(jenis) ? "Tetap di layar ini. Kalau kamu pindah, hitungannya batal" : "Izin khusus terbuka dalam"); besar.setText(Tampilan.jam(buka - n)); } else if (sampai > 0) besar.setText(Tampilan.jam(sampai - n)); else besar.setText(sampai < 0 ? -sampai + " menit" : ""); besar.setTextSize(besar.length() > 6 ? 56 : 72); h.postDelayed(tik, 1000);
  }
  /** Menunggu catur dilewati hanya dihitung selama layar ini tidak ditinggalkan. */
  @Override protected void onPause() { super.onPause(); if (!"catur".equals(jenis) || apa == null) return; Data d = Data.ambil(this); synchronized (d) { Aturan.batalIzin(d.m, apa, System.currentTimeMillis()); d.simpanM(); } if (z0 != null) z0.setVisibility(View.VISIBLE); }
  @SuppressWarnings("deprecation") @Override public void onBackPressed() { pulang(); }
  @Override protected void onDestroy() { h.removeCallbacks(tik); super.onDestroy(); }
}
