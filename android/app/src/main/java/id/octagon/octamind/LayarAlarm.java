package id.octagon.octamind;

import android.app.Activity;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import android.view.WindowManager;
import android.widget.LinearLayout;
import java.util.Calendar;
import java.util.Locale;

/** Alarm layar penuh dengan bunyi berulang. Berhenti sendiri setelah 3 menit. */
public class LayarAlarm extends Activity {
  @Override protected void onResume() { super.onResume(); Tampilan.maju(); }
  @Override protected void onPause() { super.onPause(); Tampilan.mundur(); }
  private MediaPlayer p; private Vibrator g; private String judul = "", isi = ""; private final Handler h = new Handler(Looper.getMainLooper()); private boolean dijawab;
  @Override protected void onCreate(Bundle b) { super.onCreate(b); getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); susun(); }
  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); susun(); }
  private void susun() {
    judul = getIntent().getStringExtra("judul"); isi = getIntent().getStringExtra("isi"); int t = Math.max(1, Math.min(60, Aturan.anak(Data.ambil(this).s, "alarm").optInt("tunda", 5))); Calendar c = Calendar.getInstance(); LinearLayout l = Tampilan.kolom(this); Tampilan.isi(l); Tampilan.tambah(l, Tampilan.teks(this, Bahasa.t(this, String.format(Locale.ROOT, "%02d.%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))), 88, 0xFFFFFFFF, true), 0); Tampilan.tambah(l, Tampilan.teks(this, judul, 28, 0xFFFFFFFF, true), 8); Tampilan.tambah(l, Tampilan.teks(this, isi, 17, 0xFFA3A3A3, false), 10); Tampilan.isi(l); Tampilan.tambah(l, Tampilan.tombol(this, "Matikan", true, () -> jawab(0)), 0); Tampilan.tambah(l, Tampilan.tombol(this, "Tunda " + t + " menit", false, () -> jawab(t)), 10); bunyi(); h.removeCallbacksAndMessages(null); h.postDelayed(() -> jawab(t), 180000);
  }
  private void bunyi() { diam(); Uri[] U = {RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM), RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE), RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)}; for (Uri u : U) { if (u == null) continue; try { p = new MediaPlayer(); p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()); p.setDataSource(this, u); p.setLooping(true); p.prepare(); p.start(); break; } catch (Exception e) { Log.w("octa", e); p = null; } } g = getSystemService(Vibrator.class); if (g != null && g.hasVibrator()) g.vibrate(VibrationEffect.createWaveform(new long[] {0, 600, 900}, 0)); }
  private void diam() { if (p != null) { p.release(); p = null; } if (g != null) g.cancel(); }
  private void jawab(int menit) { if (dijawab) return; dijawab = true; Fokus.nm(this).cancel(2); if (menit > 0) Pengingat.tunda(this, judul, isi, menit); finish(); }
  @SuppressWarnings("deprecation") @Override public void onBackPressed() { /* harus dijawab */ }
  @Override protected void onDestroy() { h.removeCallbacksAndMessages(null); diam(); super.onDestroy(); }
}
