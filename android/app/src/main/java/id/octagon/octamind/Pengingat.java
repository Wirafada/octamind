package id.octagon.octamind;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import org.json.JSONArray;
import org.json.JSONObject;

/** Pengingat dan waktu salat. Halaman mengirim daftarnya, lalu hanya yang terdekat yang dipasang. */
public class Pengingat extends BroadcastReceiver {
  static PendingIntent berikut(Context c) { return PendingIntent.getBroadcast(c, 8, new Intent(c, Pengingat.class).setAction("ingat"), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE); }
  static void simpan(Context c, JSONArray L) { Data d = Data.ambil(c); synchronized (d) { Aturan.isi(d.m, "alarm", L); d.simpanM(); } pasang(c); }
  static void pasang(Context c) {
    Data d = Data.ambil(c); long kini = System.currentTimeMillis(), t = Long.MAX_VALUE; boolean penuh = false; synchronized (d) { JSONArray L = Aturan.larik(d.m, "alarm"); long lalu = d.m.optLong("alarmLalu"); for (int i = 0; i < L.length(); i++) { JSONObject x = L.optJSONObject(i); long w = x == null ? 0 : x.optLong("t"); if (w > Math.max(lalu, kini - 60000) && w < t) { t = w; penuh = "penuh".equals(x.optString("cara")); } } }
    AlarmManager a = c.getSystemService(AlarmManager.class); if (t == Long.MAX_VALUE) { a.cancel(berikut(c)); return; }
    if (penuh) try { a.setAlarmClock(new AlarmManager.AlarmClockInfo(t, Fokus.buka(c, "pengingat")), berikut(c)); return; } catch (SecurityException e) { /* pakai cara biasa */ } Fokus.tepat(a, t, berikut(c));
  }
  @Override public void onReceive(Context c, Intent i) {
    if ("fokus".equals(i.getAction())) { Fokus.tutup(c, false); return; } if ("tunda".equals(i.getAction())) { tampil(c, i.getStringExtra("judul"), i.getStringExtra("isi")); return; } if (!"ingat".equals(i.getAction())) return;
    Data d = Data.ambil(c); JSONArray kena = new JSONArray(); long kini = System.currentTimeMillis(); synchronized (d) { long lalu = Math.max(d.m.optLong("alarmLalu"), kini - 600000); JSONArray L = Aturan.larik(d.m, "alarm"), S = new JSONArray(); for (int k = 0; k < L.length(); k++) { JSONObject x = L.optJSONObject(k); if (x == null) continue; long w = x.optLong("t"); if (w > lalu && w <= kini + 1000) kena.put(x); else if (w > kini) S.put(x); } Aturan.isi(d.m, "alarm", S); Aturan.isi(d.m, "alarmLalu", kini + 1000); d.simpanM(); }
    for (int k = 0; k < kena.length(); k++) { JSONObject x = kena.optJSONObject(k); if ("penuh".equals(x.optString("cara"))) tampil(c, x.optString("judul"), x.optString("isi")); else Fokus.beritahu(c, x.optString("judul"), x.optString("isi"), x.optString("hal", "layar")); } pasang(c);
  }
  static void tampil(Context c, String judul, String isi) { Intent t = new Intent(c, LayarAlarm.class).putExtra("judul", judul).putExtra("isi", isi).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP); PendingIntent p = PendingIntent.getActivity(c, 9, t, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE); Fokus.nm(c).notify(2, Fokus.kabar(c, "alarm", judul, isi).setCategory(Notification.CATEGORY_ALARM).setOngoing(true).setFullScreenIntent(p, true).setContentIntent(p).build()); try { c.startActivity(t); } catch (RuntimeException e) { /* pemberitahuannya tetap tampil */ } }
  static void tunda(Context c, String judul, String isi, int menit) { Fokus.tepat(c.getSystemService(AlarmManager.class), System.currentTimeMillis() + menit * 60000L, PendingIntent.getBroadcast(c, 10, new Intent(c, Pengingat.class).setAction("tunda").putExtra("judul", judul).putExtra("isi", isi), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)); }
}
