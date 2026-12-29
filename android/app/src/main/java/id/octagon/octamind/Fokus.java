package id.octagon.octamind;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import org.json.JSONObject;

/** Sesi fokus: pemberitahuan berjalan, dan alarm saat waktunya habis. */
final class Fokus {
  private Fokus() {}
  static NotificationManager nm(Context c) { return c.getSystemService(NotificationManager.class); }
  static void saluran(Context c) { NotificationManager n = nm(c); String[][] S = {{"fokus", "Fokus berjalan"}, {"kabar", "Pengingat"}, {"alarm", "Alarm layar penuh"}, {"musik", "Musik"}, {"tempel", "Catatan tempel"}}; int[] P = {NotificationManager.IMPORTANCE_LOW, NotificationManager.IMPORTANCE_HIGH, NotificationManager.IMPORTANCE_HIGH, NotificationManager.IMPORTANCE_LOW, NotificationManager.IMPORTANCE_MIN}; for (int i = 0; i < S.length; i++) { NotificationChannel k = new NotificationChannel(S[i][0], Bahasa.t(c, S[i][1]), P[i]); if (S[i][0].equals("alarm")) k.setSound(null, null); n.createNotificationChannel(k); } }
  static PendingIntent buka(Context c, String hal) { return PendingIntent.getActivity(c, hal.hashCode(), new Intent(c, Utama.class).putExtra("hal", hal).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE); }
  static Notification.Builder kabar(Context c, String saluran, String judul, String isi) { return new Notification.Builder(c, saluran).setSmallIcon(R.drawable.ikon_kecil).setContentTitle(judul).setContentText(isi).setColor(0xFF000000); }
  static void beritahu(Context c, String judul, String isi, String hal) { nm(c).notify((judul + isi).hashCode(), kabar(c, "kabar", judul, isi).setStyle(new Notification.BigTextStyle().bigText(isi)).setAutoCancel(true).setContentIntent(buka(c, hal)).build()); }
  static PendingIntent habis(Context c) { return PendingIntent.getBroadcast(c, 7, new Intent(c, Pengingat.class).setAction("fokus"), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE); }
  /** Menyamakan pemberitahuan dan alarm dengan sesi yang tersimpan. */
  static void pasang(Context c) {
    Data d = Data.ambil(c); JSONObject k; long z; synchronized (d) { k = d.m.optJSONObject("sesi"); z = Aturan.habis(d.m); } AlarmManager a = c.getSystemService(AlarmManager.class);
    if (k == null) { a.cancel(habis(c)); nm(c).cancel(1); return; } boolean henti = k.optBoolean("henti") && !d.m.has("akhiri"), dijeda = k.optLong("jeda") > 0;
    tepat(a, z, habis(c));
    nm(c).notify(1, kabar(c, "fokus", Bahasa.t(c, k.optString("nama", "Fokus")), Bahasa.t(c, dijeda ? "Dijeda. Ketuk untuk melanjutkan" : henti ? "Berjalan sampai kamu berhenti" : d.m.has("akhiri") ? "Berakhir setelah hitungan ini" : "Situs dan aplikasi di daftar tahan tertutup")).setOngoing(true).setOnlyAlertOnce(true).setUsesChronometer(!dijeda).setChronometerCountDown(!henti).setShowWhen(!dijeda).setWhen(henti ? k.optLong("mulai") + k.optLong("dj") : z).setContentIntent(buka(c, "fokus")).build());
  }
  static void tepat(AlarmManager a, long t, PendingIntent p) { try { a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p); } catch (SecurityException e) { a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p); } }
  static String mulai(Context c, int menit, String bidang, String nama, String kartu) { Data d = Data.ambil(c); String g; synchronized (d) { g = Aturan.mulai(d.m, menit, bidang, nama, kartu, System.currentTimeMillis()); if (g == null) { Aturan.tandaiLuwes(d.s, d.m, true); d.simpanM(); } } pasang(c); return g; }
  static String tambah(Context c, int menit) { Data d = Data.ambil(c); synchronized (d) { JSONObject k = d.m.optJSONObject("sesi"); if (k == null || k.optBoolean("henti") || menit < 1 || menit > 120) return "Tidak ada fokus yang bisa ditambah."; Aturan.isi(k, "akhir", Math.min(k.optLong("mulai") + k.optLong("dj") + 43200000L, k.optLong("akhir") + menit * 60000L)); d.simpanM(); } pasang(c); return null; }
  static String untuk(Context c, String bidang, String nama, String kartu) { Data d = Data.ambil(c); String g; synchronized (d) { g = Aturan.untuk(d.m, bidang, nama, kartu); if (g == null) { Aturan.tandaiLuwes(d.s, d.m, false); d.simpanM(); } } pasang(c); return g; }
  static String jeda(Context c, boolean mulai) { Data d = Data.ambil(c); String g; synchronized (d) { g = Aturan.jeda(d.m, mulai, System.currentTimeMillis()); if (g == null) d.simpanM(); } pasang(c); return g; }
  static String akhiri(Context c, String alasan) { Data d = Data.ambil(c); synchronized (d) { JSONObject k = d.m.optJSONObject("sesi"); if (k == null) return "Tidak ada fokus yang berjalan."; if (!k.optBoolean("henti") && !k.optBoolean("luwes")) { if (k.optLong("jeda") > 0) return "Lanjutkan fokusnya dulu."; if (alasan == null || alasan.trim().length() < 5) return "Tulis alasannya dulu."; if (!d.m.has("akhiri")) Aturan.isi(d.m, "akhiri", System.currentTimeMillis() + 300000); d.simpanM(); pasang(c); return null; } } tutup(c, true); return null; }
  /** Menutup sesi yang sudah habis, atau sekarang juga kalau diminta. */
  static boolean tutup(Context c, boolean paksa) { Data d = Data.ambil(c); int n; synchronized (d) { long t = System.currentTimeMillis(), z = Aturan.habis(d.m); if (z == 0 || (!paksa && t < z)) return false; n = Aturan.tutup(d.m, paksa ? t : z); d.simpanM(); } pasang(c); if (n >= 1) beritahu(c, Bahasa.t(c, "Fokus selesai"), Bahasa.t(c, (n >= 60 ? n / 60 + "j " : "") + n % 60 + "m tercatat."), "waktu"); Utama.kabari(); return true; }
}
