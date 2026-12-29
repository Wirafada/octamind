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
  private void pilih(int menit, boolean luncur) { Data d = Data.ambil(this); String g; synchronized (d) { g = Aturan.mulaiNonton(d.s, d.m, apa, menit, System.currentTimeMillis()); if (g == null) d.simpanM(); } if (g != null) { pesan.setText(Bahasa.t(this, g)); return; } Catur.tutup(); Catur.hibur = apa; Utama.kabari(); if (luncur) Catur.luncur(this, apa); finish(); }
  /** Menit bisa diketik atau ditekan, dan tebusannya langsung terlihat. */
  private void pilihan(LinearLayout l, java.util.List<Integer> P, boolean butuh, boolean luncur) {
    Data d = Data.ambil(this); int maks; synchronized (d) { maks = Aturan.maks(d.s, d.m, apa, System.currentTimeMillis()); }
    EditText t = new EditText(this); t.setInputType(android.text.InputType.TYPE_CLASS_NUMBER); t.setTextColor(0xFFFFFFFF); t.setTextSize(72); t.setGravity(android.view.Gravity.CENTER); t.setBackground(Tampilan.kotak(this, 0xFF0D0D0D, 0xFF6E6E6E, 24)); t.setSelectAllOnFocus(true); t.setContentDescription(Bahasa.t(this, "Berapa menit")); t.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(3)}); t.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
    LinearLayout baris = new LinearLayout(this); Button[] B = new Button[P.size()]; Runnable segar = () -> { int n = angka(t); pesan.setText(Bahasa.t(this, n < 1 || n > maks ? "Isi 1 sampai " + maks + " menit" : butuh ? harga(n) : "Setelah habis, " + apa + " ditutup")); for (int k = 0; k < B.length; k++) { boolean on = P.get(k) == n; B[k].setTextColor(on ? 0xFF000000 : 0xFFFFFFFF); B[k].setBackground(Tampilan.kotak(this, on ? 0xFFFFFFFF : 0xFF000000, on ? 0xFFFFFFFF : 0xFF8A8A8A, 26)); } };
    for (int k = 0; k < B.length; k++) { int n = P.get(k); B[k] = Tampilan.tombol(this, String.valueOf(n), false, () -> { t.setText(String.valueOf(n)); t.setSelection(t.length()); }); B[k].setContentDescription(Bahasa.t(this, n + " menit")); B[k].setPadding(0, 0, 0, 0); B[k].setMinWidth(0); B[k].setMinimumWidth(0); LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, Tampilan.dp(this, 52), 1); if (k > 0) q.leftMargin = Tampilan.dp(this, 8); baris.addView(B[k], q); }
    t.addTextChangedListener(new android.text.TextWatcher() { @Override public void beforeTextChanged(CharSequence c, int a, int b, int e) {} @Override public void onTextChanged(CharSequence c, int a, int b, int e) { segar.run(); } @Override public void afterTextChanged(android.text.Editable e) {} });
    Tampilan.tambah(l, t, 10); Tampilan.tambah(l, Tampilan.teks(this, Bahasa.t(this, "menit, ketik atau pilih"), 14, 0xFFCFCFCF, false), 4); Tampilan.tambah(l, baris, 12); t.setText(String.valueOf(Math.min(30, maks))); Tampilan.tambah(l, Tampilan.tombol(this, "Buka " + apa, true, () -> { int n = angka(t); if (n < 1 || n > maks) { t.requestFocus(); return; } pilih(n, luncur); }), 14);
  }
  private String harga(int n) { Data d = Data.ambil(this); synchronized (d) { return Aturan.harga(d.s, d.m, apa, n, System.currentTimeMillis()); } }
  /** Fokus belajar bahasa selama sisa menitnya. Boleh dihentikan lebih awal, yang sudah berjalan tetap dihitung. */
  private void belajar() { Data d = Data.ambil(this); String n, b = ""; int sisa; synchronized (d) { n = Aturan.namaBelajar(Aturan.anak(d.s, "syarat")); sisa = Math.max(5, Aturan.sisaBelajar(d.s, d.m, System.currentTimeMillis())); String cari = n.toLowerCase(java.util.Locale.ROOT); JSONArray L = Aturan.larik(d.s, "sistem"); for (int k = 0; k < L.length(); k++) { JSONObject x = L.optJSONObject(k); if (x != null && "utang".equals(x.optString("c")) && !x.optBoolean("hapus") && x.optString("n").toLowerCase(java.util.Locale.ROOT).contains(cari)) { n = x.optString("n"); break; } } L = Aturan.larik(d.s, "bidang"); for (int k = 0; k < L.length(); k++) { JSONObject x = L.optJSONObject(k); if (x != null && "belajar".equals(x.optString("id"))) b = "belajar"; } } Fokus.mulai(this, sisa, b, n, ""); Utama.kabari(); pulang(); }
  private static int angka(EditText t) { try { return Integer.parseInt(t.getText().toString()); } catch (NumberFormatException e) { return 0; } }
  private void susun(Intent i) {
    apa = i.getStringExtra("apa"); jenis = i.getStringExtra("jenis"); sampai = i.getLongExtra("sampai", 0); LinearLayout l = Tampilan.kolom(this); Tampilan.isi(l); Tampilan.tambah(l, Tampilan.teks(this, Bahasa.t(this, i.getStringExtra("judul")), 30, 0xFFFFFFFF, true), 0); pesan = Tampilan.teks(this, Bahasa.t(this, i.getStringExtra("pesan")), 16, 0xFFA3A3A3, false); Tampilan.tambah(l, pesan, 12); besar = Tampilan.teks(this, "", 72, 0xFFFFFFFF, true); Tampilan.tambah(l, besar, 10); Tampilan.isi(l);
    EditText e = new EditText(this); e.setHint(Bahasa.t(this, "Kenapa harus dibuka sekarang?")); e.setHintTextColor(0xFFA3A3A3); e.setTextColor(0xFFFFFFFF); e.setBackground(Tampilan.kotak(this, 0xFF0D0D0D, 0xFF6E6E6E, 20)); int p = Tampilan.dp(this, 16); e.setPadding(p, p, p, p); e.setVisibility(View.GONE); Tampilan.tambah(l, e, 10);
    boolean waktu = "pilih".equals(jenis) || "habis".equals(jenis), luncur = i.getBooleanExtra("luncur", false); if (waktu) { Data d = Data.ambil(this); java.util.List<Integer> P; boolean butuh, kunci, perlu; synchronized (d) { long kn = System.currentTimeMillis(); kunci = !Aturan.terbuka(d.s, d.m, kn); perlu = !Aturan.sudah(d.s, d.m, kn) && Aturan.gratis(d.s, d.m, kn) == 0; P = Aturan.pilihan(d.s, d.m, apa, System.currentTimeMillis()); butuh = Aturan.butuh(d.s, apa, "", apa); } if ("pilih".equals(jenis)) { besar.setVisibility(View.GONE); pilihan(l, P, butuh, luncur); } else if (butuh) { if (perlu) Tampilan.tambah(l, Tampilan.tombol(this, "Mulai belajar", false, this::belajar), 10); if (kunci) Tampilan.tambah(l, Tampilan.tombol(this, "Tebus dengan catur", false, this::catur), 10); } }
    if ("belajar".equals(jenis)) { Data d = Data.ambil(this); boolean kunci; synchronized (d) { kunci = !Aturan.terbuka(d.s, d.m, System.currentTimeMillis()); } Tampilan.tambah(l, Tampilan.tombol(this, "Mulai belajar", true, this::belajar), 10); if (kunci) Tampilan.tambah(l, Tampilan.tombol(this, "Tebus dengan catur", false, this::catur), 10); }
    if ("catur".equals(jenis)) Tampilan.tambah(l, Tampilan.tombol(this, "Main catur sekarang", true, this::catur), 10); if ("jatah".equals(jenis)) Tampilan.tambah(l, Tampilan.tombol(this, "Fokus 25 menit", true, () -> { Fokus.mulai(this, 25, "", "", ""); Utama.kabari(); pulang(); }), 10);
    Tampilan.tambah(l, Tampilan.tombol(this, "kerja".equals(jenis) ? "Kembali fokus" : "pilih".equals(jenis) ? "Tidak jadi" : "Tutup", !"pilih".equals(jenis) && !"catur".equals(jenis) && !"jatah".equals(jenis) && !"belajar".equals(jenis), this::pulang), 10);
    Button[] z = new Button[1]; z[0] = Tampilan.tombol(this, "Minta izin khusus", false, () -> { if (e.getVisibility() == View.GONE) { e.setVisibility(View.VISIBLE); e.requestFocus(); z[0].setText(Bahasa.t(this, "catur".equals(jenis) ? "Tunggu " + Aturan.tunda(Aturan.anak(Data.ambil(this).s, "syarat")) + " menit tanpa pindah layar" : "Buka setelah 5 menit")); return; } Data d = Data.ambil(this); String g; synchronized (d) { g = Aturan.izin(d.m, apa, e.getText().toString(), System.currentTimeMillis(), "catur".equals(jenis) ? Aturan.tunda(Aturan.anak(d.s, "syarat")) : 5); if (g == null) d.simpanM(); } if (g != null) { e.setError(Bahasa.t(this, g)); return; } e.setVisibility(View.GONE); z[0].setVisibility(View.GONE); detik(); }); z0 = z[0]; Tampilan.tambah(l, z[0], 10); if (waktu || "belajar".equals(jenis)) z[0].setVisibility(View.GONE); detik();
  }
  private void catur() { Catur.mulai(this); finish(); }
  private void pulang() { startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); finish(); }
  private void detik() {
    h.removeCallbacks(tik); if ("pilih".equals(jenis) || "catur".equals(jenis) || "belajar".equals(jenis)) Tebus.cek(this, 15000); long n = System.currentTimeMillis(), buka = 0; Data d = Data.ambil(this); boolean usai; synchronized (d) { JSONArray I = Aturan.larik(d.m, "izin"); for (int k = 0; k < I.length(); k++) { JSONObject x = I.optJSONObject(k); if (apa != null && apa.equalsIgnoreCase(x.optString("apa")) && x.optLong("tutup") > n) buka = x.optLong("buka"); } usai = ("pilih".equals(jenis) && (Aturan.nonton(d.m, apa, n) != null || (!getIntent().getBooleanExtra("luncur", false) && Aturan.butuh(d.s, apa, "", apa) && !Aturan.bisa(d.s, d.m, n)))) || ("belajar".equals(jenis) && Aturan.sudah(d.s, d.m, n)) || (buka > 0 && buka <= n) || (sampai > 0 && sampai <= n) || ("kerja".equals(jenis) && d.m.optJSONObject("sesi") == null) || ("catur".equals(jenis) && Aturan.terbuka(d.s, d.m, n)); }
    if (usai) { finish(); return; } if (buka > n) { pesan.setText(Bahasa.t(this, "catur".equals(jenis) ? "Tetap di layar ini. Kalau kamu pindah, hitungannya batal" : "Izin khusus terbuka dalam")); besar.setText(Bahasa.t(this, Tampilan.jam(buka - n))); } else if (sampai > 0) besar.setText(Bahasa.t(this, Tampilan.jam(sampai - n))); else besar.setText(Bahasa.t(this, sampai < 0 ? -sampai + " menit" : "")); besar.setTextSize(besar.length() > 6 ? 56 : 72); h.postDelayed(tik, 1000);
  }
  /** Menunggu catur dilewati hanya dihitung selama layar ini tidak ditinggalkan. */
  @Override protected void onPause() { super.onPause(); if (!"catur".equals(jenis) || apa == null) return; Data d = Data.ambil(this); synchronized (d) { Aturan.batalIzin(d.m, apa, System.currentTimeMillis()); d.simpanM(); } if (z0 != null) z0.setVisibility(View.VISIBLE); }
  @SuppressWarnings("deprecation") @Override public void onBackPressed() { pulang(); }
  @Override protected void onDestroy() { h.removeCallbacks(tik); super.onDestroy(); }
}
