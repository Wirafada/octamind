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
import android.provider.MediaStore;
import android.util.Log;
import org.json.JSONObject;

/** Memutar lagu dari HP, juga saat layar mati. Urutan lagu diatur halaman. */
public class Pemutar extends Service {
  static Pemutar satu; private MediaPlayer p; private MediaSession ms; private AudioManager am; private AudioFocusRequest af; private String judul = "", seniman = ""; private boolean siap, mau; private float vol = 1; private final Handler h = new Handler(Looper.getMainLooper());
  private final Runnable tik = new Runnable() { @Override public void run() { lapor(""); h.postDelayed(this, 1000); } };
  private final BroadcastReceiver cabut = new BroadcastReceiver() { @Override public void onReceive(Context c, Intent i) { jeda(); } };
  static void perintah(Context c, JSONObject o) { Intent i = new Intent(c, Pemutar.class).setAction(o.optString("a")).putExtra("id", o.optLong("id")).putExtra("judul", o.optString("judul")).putExtra("seniman", o.optString("seniman")).putExtra("n", o.optDouble("n")); if ("muat".equals(o.optString("a"))) c.startForegroundService(i); else if (satu != null) satu.jalankan(i); }
  @Override public IBinder onBind(Intent i) { return null; }
  @Override public void onCreate() { super.onCreate(); satu = this; am = getSystemService(AudioManager.class); ms = new MediaSession(this, "octa"); ms.setCallback(new MediaSession.Callback() { @Override public void onPlay() { putar(); } @Override public void onPause() { jeda(); } @Override public void onSkipToNext() { Utama.js("perintahMusik('lanjut')"); } @Override public void onSkipToPrevious() { Utama.js("perintahMusik('balik')"); } @Override public void onSeekTo(long t) { if (p != null && siap) p.seekTo((int) t); lapor(""); } @Override public void onStop() { stopSelf(); } }); ms.setActive(true); if (Build.VERSION.SDK_INT >= 33) registerReceiver(cabut, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), Context.RECEIVER_NOT_EXPORTED); else registerReceiver(cabut, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)); }
  @Override public int onStartCommand(Intent i, int f, int id) { if (i != null) jalankan(i); return START_NOT_STICKY; }
  private void jalankan(Intent i) {
    String a = i.getAction() == null ? "" : i.getAction(); switch (a) {
      case "muat": judul = i.getStringExtra("judul"); seniman = i.getStringExtra("seniman"); siap = false; mau = true; tampil(); if (p != null) p.release(); p = new MediaPlayer(); try { p.setWakeMode(this, android.os.PowerManager.PARTIAL_WAKE_LOCK); p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()); p.setDataSource(this, ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, i.getLongExtra("id", 0))); p.setOnPreparedListener(x -> { siap = true; x.setVolume(vol, vol); if (mau) putar(); }); p.setOnCompletionListener(x -> lapor("selesai")); p.setOnErrorListener((x, q, w) -> { siap = false; lapor("gagal"); return true; }); p.prepareAsync(); } catch (Exception e) { Log.w("octa", e); lapor("gagal"); } break;
      case "putar": putar(); break; case "jeda": jeda(); break; case "geser": if (p != null && siap) p.seekTo((int) (i.getDoubleExtra("n", 0) * 1000)); lapor(""); break; case "vol": vol = (float) Math.max(0, Math.min(1, i.getDoubleExtra("n", 1))); if (p != null && siap) p.setVolume(vol, vol); break; case "lanjut": Utama.js("perintahMusik('lanjut')"); break; case "balik": Utama.js("perintahMusik('balik')"); break; case "tutup": jeda(); stopSelf(); break; default: }
  }
  private void putar() { mau = true; if (p == null || !siap) return; if (af == null) af = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()).setOnAudioFocusChangeListener(x -> { if (x == AudioManager.AUDIOFOCUS_LOSS || x == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) jeda(); }, h).build(); am.requestAudioFocus(af); p.start(); h.removeCallbacks(tik); h.post(tik); tampil(); }
  private void jeda() { mau = false; if (p != null && siap && p.isPlaying()) p.pause(); h.removeCallbacks(tik); lapor(""); tampil(); }
  private boolean main() { return p != null && siap && p.isPlaying(); }
  private void lapor(String e) { double t = p != null && siap ? p.getCurrentPosition() / 1000.0 : 0, d = p != null && siap ? p.getDuration() / 1000.0 : 0; ms.setPlaybackState(new PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS | PlaybackState.ACTION_SEEK_TO).setState(main() ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED, (long) (t * 1000), 1).build()); Utama.js("musikHp(" + main() + "," + t + "," + d + ",'" + e + "')"); }
  private Notification.Action aksi(String a, String n, int ik) { return new Notification.Action.Builder(Icon.createWithResource(this, ik), Bahasa.t(this, n), PendingIntent.getService(this, a.hashCode(), new Intent(this, Pemutar.class).setAction(a), PendingIntent.FLAG_IMMUTABLE)).build(); }
  private void tampil() { ms.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, judul).putString(MediaMetadata.METADATA_KEY_ARTIST, seniman).putLong(MediaMetadata.METADATA_KEY_DURATION, p != null && siap ? p.getDuration() : -1).build()); Notification n = Fokus.kabar(this, "musik", judul, seniman).setStyle(new Notification.MediaStyle().setMediaSession(ms.getSessionToken()).setShowActionsInCompactView(0, 1, 2)).setContentIntent(Fokus.buka(this, "musik")).setOngoing(main()).addAction(aksi("balik", "Sebelumnya", android.R.drawable.ic_media_previous)).addAction(main() ? aksi("jeda", "Jeda", android.R.drawable.ic_media_pause) : aksi("putar", "Putar", android.R.drawable.ic_media_play)).addAction(aksi("lanjut", "Berikutnya", android.R.drawable.ic_media_next)).build(); if (Build.VERSION.SDK_INT >= 29) startForeground(3, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK); else startForeground(3, n); }
  @Override public void onTaskRemoved(Intent i) { if (!main()) stopSelf(); }
  @Override public void onDestroy() { satu = null; h.removeCallbacks(tik); unregisterReceiver(cabut); if (af != null) am.abandonAudioFocusRequest(af); if (p != null) p.release(); ms.release(); super.onDestroy(); }
}
