package id.octagon.octamind;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.graphics.drawable.Icon;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.MediaPlayer;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.MediaStore;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;

/** Memutar lagu dari HP, juga saat layar mati. Halaman mengirim antreannya, jadi lagu berikutnya tetap jalan walaupun halamannya tidur atau ditutup. */
public class Pemutar extends Service {
  static Pemutar satu; private MediaPlayer p; private MediaSession ms; private AudioManager am; private AudioFocusRequest af; private String judul = "", seniman = ""; private boolean siap, mau, layarMati = true, ulang, lagi; private long kini; private int rusak, lompat, detak; private JSONArray antre = new JSONArray(); private PowerManager.WakeLock wl; private float vol = 1; private final Handler h = new Handler(Looper.getMainLooper());
  private final Runnable tik = new Runnable() { @Override public void run() { lapor(""); if (++detak % 5 == 0) ingat(); h.postDelayed(this, 1000); } };
  private final BroadcastReceiver cabut = new BroadcastReceiver() { @Override public void onReceive(Context c, Intent i) { if (!Intent.ACTION_SCREEN_OFF.equals(i.getAction()) || !layarMati) jeda(); } };
  static void perintah(Context c, JSONObject o) { Intent i = new Intent(c, Pemutar.class).setAction(o.optString("a")).putExtra("id", o.optLong("id")).putExtra("judul", o.optString("judul")).putExtra("seniman", o.optString("seniman")).putExtra("n", o.optDouble("n")).putExtra("antre", o.optString("antre", "[]")).putExtra("layarMati", o.optBoolean("layarMati", true)).putExtra("ulang", o.optBoolean("ulang")); if (satu != null) satu.jalankan(i); else if ("muat".equals(o.optString("a"))) c.startForegroundService(i); }
  @Override public IBinder onBind(Intent i) { return null; }
  @Override public void onCreate() { super.onCreate(); satu = this; wl = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "octa:musik"); wl.setReferenceCounted(false); am = getSystemService(AudioManager.class); ms = new MediaSession(this, "octa"); ms.setCallback(new MediaSession.Callback() { @Override public void onPlay() { putar(); } @Override public void onPause() { jeda(); } @Override public void onSkipToNext() { lanjut(); } @Override public void onSkipToPrevious() { balik(); } @Override public void onSeekTo(long t) { if (p != null && siap) p.seekTo((int) t); lapor(""); } @Override public void onStop() { stopSelf(); } }); ms.setActive(true); IntentFilter f = new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY); f.addAction(Intent.ACTION_SCREEN_OFF); if (Build.VERSION.SDK_INT >= 33) registerReceiver(cabut, f, Context.RECEIVER_NOT_EXPORTED); else registerReceiver(cabut, f); }
  @Override public int onStartCommand(Intent i, int f, int id) { if (i != null) jalankan(i); else pulihkan(); return START_STICKY; }
  /** Android bisa menutup aplikasi lalu menghidupkan layanan ini lagi. Lagunya dilanjutkan dari tempat terakhir. */
  private void ingat() { JSONObject o = new JSONObject(); Aturan.isi(o, "id", kini); Aturan.isi(o, "judul", judul); Aturan.isi(o, "seniman", seniman); Aturan.isi(o, "antre", antre); Aturan.isi(o, "ulang", ulang); Aturan.isi(o, "layarMati", layarMati); Aturan.isi(o, "vol", (double) vol); Aturan.isi(o, "t", p != null && siap ? p.getCurrentPosition() : lompat); Aturan.isi(o, "w", System.currentTimeMillis()); getSharedPreferences("musik", MODE_PRIVATE).edit().putString("kini", jalan() ? o.toString() : "").apply(); }
  private void pulihkan() { try { JSONObject o = new JSONObject(getSharedPreferences("musik", MODE_PRIVATE).getString("kini", "")); if (System.currentTimeMillis() - o.optLong("w") > 600000) { stopSelf(); return; } antre = Aturan.larik(o, "antre"); ulang = o.optBoolean("ulang"); layarMati = o.optBoolean("layarMati", true); vol = (float) o.optDouble("vol", 1); muat(o.optLong("id"), o.optString("judul"), o.optString("seniman")); lompat = o.optInt("t"); } catch (Exception e) { stopSelf(); } }
  private void jalankan(Intent i) {
    String a = i.getAction() == null ? "" : i.getAction(); switch (a) {
      case "muat": rusak = 0; antrean(i); muat(i.getLongExtra("id", 0), i.getStringExtra("judul"), i.getStringExtra("seniman")); break; case "antre": antrean(i); break;
      case "putar": putar(); break; case "jeda": jeda(); break; case "geser": if (p != null && siap) p.seekTo((int) (i.getDoubleExtra("n", 0) * 1000)); lapor(""); break; case "vol": vol = (float) Math.max(0, Math.min(1, i.getDoubleExtra("n", 1))); if (p != null && siap) p.setVolume(vol, vol); break; case "lanjut": lanjut(); break; case "balik": balik(); break; case "tutup": jeda(); stopSelf(); break; default: }
  }
  private void antrean(Intent i) { try { antre = new JSONArray(i.getStringExtra("antre")); } catch (Exception e) { antre = new JSONArray(); } layarMati = i.getBooleanExtra("layarMati", true); ulang = i.getBooleanExtra("ulang", false); if (p != null && siap) p.setLooping(ulang); }
  private void muat(long id, String j, String s) {
    lompat = 0; kini = id; judul = j; seniman = s; siap = false; mau = true; wl.acquire(30000); tampil(); if (p != null) p.release(); final MediaPlayer q = p = new MediaPlayer();
    try { p.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK); p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()); p.setDataSource(this, ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)); p.setOnPreparedListener(x -> { if (x != p) return; siap = true; rusak = 0; x.setVolume(vol, vol); x.setLooping(ulang); if (lompat > 0) x.seekTo(lompat); lompat = 0; if (mau) putar(); }); p.setOnCompletionListener(x -> { if (x == p && !maju()) lapor("selesai"); }); p.setOnErrorListener((x, a, b) -> { if (x == p) galat(); return true; }); p.prepareAsync(); } catch (Exception e) { Log.w("octa", e); h.post(() -> { if (q == p) galat(); }); }
  }
  private void galat() { siap = false; if (++rusak > 5 || !maju()) { mau = false; lapor("gagal"); } }
  /** Lagu berikutnya dari antrean. false kalau antreannya habis. */
  private boolean maju() { if (antre.length() == 0) { wl.acquire(10000); return false; } JSONObject x = antre.optJSONObject(0); antre.remove(0); if (x == null) return false; muat(x.optLong("id"), x.optString("judul"), x.optString("seniman")); lapor(""); return true; }
  private void lanjut() { if (!maju()) Utama.js("perintahMusik('lanjut')"); }
  private void balik() { if (Utama.ada()) Utama.js("perintahMusik('balik')"); else if (p != null && siap) { p.seekTo(0); lapor(""); } }
  private void putar() { mau = true; if (p == null || !siap) return; if (af == null) af = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()).setOnAudioFocusChangeListener(x -> { if (x == AudioManager.AUDIOFOCUS_LOSS || x == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) { boolean b = main() && x == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT; jeda(); lagi = b; } else if (x == AudioManager.AUDIOFOCUS_GAIN && lagi) { lagi = false; putar(); } }, h).build(); am.requestAudioFocus(af); p.start(); ingat(); h.removeCallbacks(tik); h.post(tik); tampil(); }
  private void jeda() { mau = lagi = false; if (p != null && siap && p.isPlaying()) p.pause(); h.removeCallbacks(tik); lapor(""); ingat(); tampil(); }
  private boolean main() { return p != null && siap && p.isPlaying(); }
  private boolean jalan() { return main() || (mau && p != null && !siap); }
  private void lapor(String e) { double t = p != null && siap ? p.getCurrentPosition() / 1000.0 : 0, d = p != null && siap ? p.getDuration() / 1000.0 : 0; ms.setPlaybackState(new PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS | PlaybackState.ACTION_SEEK_TO).setState(jalan() ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED, (long) (t * 1000), 1).build()); Utama.js("window.musikHp&&musikHp(" + jalan() + "," + t + "," + d + ",'" + e + "'," + kini + ")"); }
  private Notification.Action aksi(String a, String n, int ik) { return new Notification.Action.Builder(Icon.createWithResource(this, ik), Bahasa.t(this, n), PendingIntent.getService(this, a.hashCode(), new Intent(this, Pemutar.class).setAction(a), PendingIntent.FLAG_IMMUTABLE)).build(); }
  private void tampil() { ms.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, judul).putString(MediaMetadata.METADATA_KEY_ARTIST, seniman).putLong(MediaMetadata.METADATA_KEY_DURATION, p != null && siap ? p.getDuration() : -1).build()); Notification n = Fokus.kabar(this, "musik", judul, seniman).setStyle(new Notification.MediaStyle().setMediaSession(ms.getSessionToken()).setShowActionsInCompactView(0, 1, 2)).setContentIntent(Fokus.buka(this, "musik")).setOngoing(main()).addAction(aksi("balik", "Sebelumnya", android.R.drawable.ic_media_previous)).addAction(main() ? aksi("jeda", "Jeda", android.R.drawable.ic_media_pause) : aksi("putar", "Putar", android.R.drawable.ic_media_play)).addAction(aksi("lanjut", "Berikutnya", android.R.drawable.ic_media_next)).build(); if (Build.VERSION.SDK_INT >= 29) startForeground(3, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK); else startForeground(3, n); }
  @Override public void onTaskRemoved(Intent i) { if (!main()) stopSelf(); }
  @Override public void onDestroy() { satu = null; h.removeCallbacks(tik); unregisterReceiver(cabut); if (af != null) am.abandonAudioFocusRequest(af); if (p != null) p.release(); if (wl.isHeld()) wl.release(); ms.release(); super.onDestroy(); }
}
