package id.octagon.octamind;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import org.json.JSONObject;

/** Membaca dan mengendalikan lagu di aplikasi Spotify. Android meminta akses notifikasi untuk itu, tapi kelas ini sengaja tidak punya kode yang membaca notifikasi. */
public class Spotify extends NotificationListenerService {
  private static final String APP = "com.spotify.music";

  private static ComponentName nama(Context c) { return new ComponentName(c, Spotify.class); }
  private static boolean pasang(Context c) { try { c.getPackageManager().getPackageInfo(APP, 0); return true; } catch (Exception e) { return false; } }
  private static boolean uji(Context c) { return (c.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0; }
  static boolean izin(Context c) { String s = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners"); if (s != null) for (String x : s.split(":")) if (nama(c).equals(ComponentName.unflattenFromString(x))) return true; return false; }

  /** Hanya sesi milik Spotify. Di versi uji, sesi OCTAMind sendiri dipakai sebagai penggantinya. */
  private static MediaController sesi(Context c) {
    if (!izin(c)) return null;
    try { for (MediaController m : c.getSystemService(MediaSessionManager.class).getActiveSessions(nama(c))) if (APP.equals(m.getPackageName()) || (uji(c) && c.getPackageName().equals(m.getPackageName()))) return m; } catch (SecurityException e) { return null; }
    return null;
  }

  static JSONObject keadaan(Context c) {
    JSONObject o = new JSONObject(); Aturan.isi(o, "pasang", pasang(c) || uji(c)); Aturan.isi(o, "izin", izin(c)); MediaController m = sesi(c); if (m == null) return o;
    MediaMetadata d = m.getMetadata(); PlaybackState p = m.getPlaybackState();
    if (d != null) { String j = d.getString(MediaMetadata.METADATA_KEY_TITLE), a = d.getString(MediaMetadata.METADATA_KEY_ARTIST); Aturan.isi(o, "judul", j == null ? "" : j); Aturan.isi(o, "oleh", a == null ? "" : a); Aturan.isi(o, "d", Math.max(0, d.getLong(MediaMetadata.METADATA_KEY_DURATION))); }
    if (p != null) { boolean main = p.getState() == PlaybackState.STATE_PLAYING || p.getState() == PlaybackState.STATE_BUFFERING; long t = p.getPosition(); if (p.getState() == PlaybackState.STATE_PLAYING) t += (long) ((SystemClock.elapsedRealtime() - p.getLastPositionUpdateTime()) * p.getPlaybackSpeed()); Aturan.isi(o, "main", main); Aturan.isi(o, "t", Math.max(0, t)); }
    return o;
  }

  /** null kalau berhasil, atau pesan untuk ditampilkan. */
  static String suruh(Context c, String a, String apa) {
    switch (a) {
      case "buka": { if (!apa.startsWith("https://open.spotify.com/")) return "Tautan itu bukan dari Spotify."; Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(apa)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); if (pasang(c)) i.setPackage(APP); return mulai(c, i) ? null : "Spotify tidak bisa dibuka."; }
      case "pasang": return mulai(c, new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + APP)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) ? null : "Play Store tidak bisa dibuka.";
      case "izin": { if (Build.VERSION.SDK_INT >= 30 && mulai(c, new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, nama(c).flattenToString()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) return null; return mulai(c, new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) ? null : "Setelannya tidak bisa dibuka."; }
      case "cek": return null;
      default: MediaController m = sesi(c); if (m == null) return "Spotify belum memutar lagu."; MediaController.TransportControls t = m.getTransportControls(); switch (a) { case "putar": t.play(); break; case "jeda": t.pause(); break; case "lanjut": t.skipToNext(); break; case "balik": t.skipToPrevious(); break; default: } return null;
    }
  }
  private static boolean mulai(Context c, Intent i) { try { c.startActivity(i); return true; } catch (Exception e) { return false; } }
}
