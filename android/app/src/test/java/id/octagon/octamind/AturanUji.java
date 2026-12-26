package id.octagon.octamind;

import java.util.Calendar;
import org.json.JSONObject;

/** Pemeriksaan aturan penahan, bisa dijalankan tanpa Android. */
final class AturanUji {
  static int lulus, gagal;
  static void c(String n, boolean v) { if (v) lulus++; else { gagal++; System.out.println("GAGAL " + n); } }
  static long t(int hari, int jam, int menit) { Calendar k = Calendar.getInstance(); k.clear(); k.set(2026, 11, hari, jam, menit); return k.getTimeInMillis(); }
  static JSONObject j(String t) throws Exception { return new JSONObject(t.replace('\'', '"')); }
  static String jenis(Aturan.Tahan a) { return a == null ? "" : a.jenis; }
  static int jalan() throws Exception {
    c("host", Aturan.host("https://www.youtube.com/watch?v=1").equals("youtube.com") && Aturan.host("m.youtube.com/x").equals("youtube.com") && Aturan.host("cari youtube").isEmpty());
    c("situs", Aturan.situs("YouTube", "youtube.com") && Aturan.situs("YouTube", "youtu.be") && Aturan.situs("X", "x.com") && !Aturan.situs("X", "netflix.com") && Aturan.situs("TikTok*", "vt.tiktok.com") && !Aturan.situs("YouTube", "com.contoh.id") && Aturan.situs("shopee.co.id", "shopee.co.id") && !Aturan.situs("YouTube", "bukanyoutube.com"));
    String T = "'tahanHp':{'situs':['YouTube','Instagram*'],'app':['com.instagram.android','com.google.android.youtube']}"; long n = t(26, 10, 0);
    JSONObject s = j("{" + T + ",'waktu':[]}"), m = new JSONObject(); String yt = "com.google.android.youtube", ch = "com.android.chrome";
    c("bebas", Aturan.cek(s, m, "com.whatsapp", "WhatsApp", "", n) == null && Aturan.cek(s, m, ch, "Chrome", "wikipedia.org", n) == null);
    c("catur dulu", jenis(Aturan.cek(s, m, yt, "YouTube", "", n)).equals("catur") && jenis(Aturan.cek(s, m, ch, "Chrome", "youtube.com", n)).equals("catur")); c("instagram memakai jatah", Aturan.cek(s, m, "com.instagram.android", "Instagram", "", n) == null);
    c("catur belum cukup", !Aturan.bermain(s, m, 200, n)); c("sisa catur", Aturan.cek(s, m, yt, "YouTube", "", n).sampai == -2); c("catur cukup", Aturan.bermain(s, m, 101, n) && Aturan.terbuka(m, n + 59 * 60000) && !Aturan.terbuka(m, n + 61 * 60000)); c("YouTube terbuka", Aturan.cek(s, m, yt, "YouTube", "", n) == null);
    Aturan.pakai(m, "main", 1800, n); c("jatah habis", Aturan.jatah(s, m, n) == 0 && jenis(Aturan.cek(s, m, yt, "YouTube", "", n)).equals("jatah")); c("fokus mulai", Aturan.mulai(m, 60, "kuliah", "", n) == null && Aturan.mulai(m, 25, "", "", n) != null); c("fokus menahan", jenis(Aturan.cek(s, m, "com.instagram.android", "Instagram", "", n)).equals("kerja") && Aturan.cek(s, m, "com.whatsapp", "WhatsApp", "", n) == null);
    c("izin perlu alasan", Aturan.izin(m, "Instagram", "ya", n) != null); c("izin", Aturan.izin(m, "Instagram", "kirim tugas", n) == null && Aturan.cek(s, m, "com.instagram.android", "Instagram", "", n) != null && Aturan.cek(s, m, "com.instagram.android", "Instagram", "", n + 6 * 60000) == null && Aturan.cek(s, m, "com.instagram.android", "Instagram", "", n + 11 * 60000) != null);
    c("tutup sesi", Aturan.tutup(m, n + 90 * 60000L) == 60 && m.optJSONObject("sesi") == null && Aturan.fokus(s, m, "2026-12-26") == 60); c("jatah bertambah", Aturan.jatah(s, m, n) == 30); s.getJSONArray("waktu").put(new JSONObject(m.getJSONArray("selesai").getJSONObject(0).toString())); c("tidak dihitung dua kali", Aturan.fokus(s, m, "2026-12-26") == 60);
    c("target kemarin", !Aturan.kena(s, m, n)); Aturan.pakai(m, "layar", 60, t(25, 10, 0)); c("kena", Aturan.kena(s, m, n) && Aturan.jatah(s, m, n) == 0); c("target nol", !Aturan.kena(j("{'penalti':{'target':0}}"), m, n)); c("penalti mati", !jenis(Aturan.cek(j("{" + T + ",'penalti':{'aktif':false},'syarat':{'aktif':false}}"), m, yt, "YouTube", "", n)).equals("jatah"));
    JSONObject b = j("{'aktif':true,'mulai':'21:00','selesai':'05:00','hari':[6],'nama':'Malam'}"); c("jadwal lewat tengah malam", Aturan.jendela(b, t(26, 22, 0)) == t(27, 5, 0) && Aturan.jendela(b, t(27, 4, 0)) == t(27, 5, 0) && Aturan.jendela(b, t(27, 22, 0)) == 0 && Aturan.jendela(b, t(26, 4, 0)) == 0);
    JSONObject z = j("{" + T + ",'syarat':{'aktif':false},'penalti':{'aktif':false},'blokir':[{'aktif':true,'mulai':'09:00','selesai':'11:00','hari':[0,1,2,3,4,5,6],'situs':['Reddit'],'app':['Mobile Legends']}]}"); JSONObject k = new JSONObject(); c("blokir sendiri", jenis(Aturan.cek(z, k, "com.mobile.legends", "Mobile Legends: Bang Bang", "", n)).equals("jadwal") && jenis(Aturan.cek(z, k, ch, "Chrome", "old.reddit.com", n)).equals("jadwal") && Aturan.cek(z, k, yt, "YouTube", "", n) == null && Aturan.cek(z, k, "com.mobile.legends", "Mobile Legends: Bang Bang", "", t(26, 12, 0)) == null);
    Aturan.mulai(k, 0, "", "Uji", n); c("stopwatch", jenis(Aturan.cek(z, k, yt, "YouTube", "", n + 20000000)).equals("kerja") && Aturan.habis(k) == n + 43200000L); Aturan.isi(k, "akhiri", n + 300000); c("akhiri", Aturan.habis(k) == n + 300000); c("di bawah semenit", Aturan.tutup(k, n + 20000) == 0 && !k.has("selesai"));
    String ds = "441f6a6d-f475-81cf-843f-000be060eb29", p = "pages/441f6a6df47581628e9cf89974ab1cbc"; c("notion boleh", Aturan.sahNotion("POST", "data_sources/" + ds + "/query", "{}", ds) && Aturan.sahNotion("POST", "search", "{}", "") && Aturan.sahNotion("PATCH", p, "{\"properties\":{\"Isi\":{}}}", ds) && Aturan.sahNotion("POST", "pages", "{\"parent\":{\"data_source_id\":\"" + ds.replace("-", "") + "\"},\"properties\":{}}", ds));
    c("notion ditolak", !Aturan.sahNotion("DELETE", p, "{}", ds) && !Aturan.sahNotion("PATCH", p, "{\"archived\":true}", ds) && !Aturan.sahNotion("PATCH", p, "{\"properties\":{\"Isi\":{}},\"in_trash\":true}", ds) && !Aturan.sahNotion("PATCH", p, "{\"properties\":{\"Status\":{}}}", ds) && !Aturan.sahNotion("POST", "../users", "{}", ds) && !Aturan.sahNotion("POST", "pages", "{\"parent\":{\"data_source_id\":\"lain\"},\"properties\":{}}", ds) && !Aturan.sahNotion("POST", "pages", "{\"parent\":{\"data_source_id\":\"\"},\"properties\":{}}", ""));
    JSONObject sc = j("{'syarat':{'menit':5}}"), mc = j("{}"); c("sisa catur awal", Aturan.sisaCatur(sc, mc) == 300 && Aturan.menitDetik(300).equals("5.00")); Aturan.bermain(sc, mc, 28.5, 1000); c("sisa catur", Aturan.menitDetik(Aturan.sisaCatur(sc, mc)).equals("4.32"));
    c("alamat situs", Aturan.alamat("YouTube").equals("https://www.youtube.com/") && Aturan.alamat("x").equals("https://x.com") && Aturan.alamat("reddit.com*").equals("https://reddit.com") && Aturan.alamat("a b\"&c").isEmpty() && Aturan.untukCatur(sc).equals("YouTube") && Aturan.untukCatur(j("{'syarat':{'untuk':['','Instagram*']}}")).equals("Instagram"));
    System.out.println("Aturan HP: " + lulus + " lulus, " + gagal + " gagal"); return gagal;
  }
  public static void main(String[] a) throws Exception { if (jalan() > 0) System.exit(1); }
}
