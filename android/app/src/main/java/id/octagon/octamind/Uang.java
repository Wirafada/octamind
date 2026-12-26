package id.octagon.octamind;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Aturan kunci Keuangan, sama dengan kode/Brankas.cs di laptop tanpa OTP. Penyimpanannya diurus Brankas. */
class Uang {
  static final String SYARAT = "Pakai PIN 4 sampai 8 angka, atau kata sandi minimal 8 huruf.", SALAH = "PIN atau kata sandi salah."; private static final long LUPA = 86400000L;
  JSONObject w = new JSONObject(); boolean terbuka;
  /** Dipanggil setiap kali isinya berubah. */
  void tulis() throws Exception {}
  static boolean pinSah(String p) { return p.matches("[0-9]{4,8}") || (p.length() >= 8 && p.length() <= 64 && p.trim().equals(p)); }
  private static String sidik(String pin, byte[] garam) throws Exception { return Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(new PBEKeySpec(pin.toCharArray(), garam, 120000, 256)).getEncoded()); }
  private boolean cocok(String pin) throws Exception { if (pin.isEmpty()) return false; return MessageDigest.isEqual(sidik(pin, Base64.getDecoder().decode(w.optString("garam"))).getBytes(StandardCharsets.UTF_8), w.optString("sidik").getBytes(StandardCharsets.UTF_8)); }
  private void pasang(String pin) throws Exception { for (String k : new String[] {"gagal", "tunggu", "lupa", "garam", "sidik"}) w.remove(k); if (pin.isEmpty()) return; byte[] g = new byte[16]; new SecureRandom().nextBytes(g); w.put("garam", Base64.getEncoder().encodeToString(g)); w.put("sidik", sidik(pin, g)); }
  private static JSONObject awal() throws JSONException { return new JSONObject("{\"v\":1,\"dompet\":[{\"id\":\"tunai\",\"n\":\"Tunai\",\"b\":\"pribadi\",\"awal\":0}],\"trx\":[],\"tagihan\":[],\"angg\":{}}"); }
  private String cek(String pin, long kini) throws Exception {
    if (!w.has("sidik")) return null; long t = w.optLong("tunggu"); if (t > kini) return "Terlalu banyak salah. Coba lagi " + (t - kini + 59999) / 60000 + " menit lagi.";
    if (!cocok(pin)) { long g = w.optLong("gagal") + 1; w.put("gagal", g); if (g >= 5) w.put("tunggu", kini + 60000L * Math.min(60, 1L << (int) Math.min(10, g - 5))); tulis(); return SALAH; }
    if (w.has("gagal") || w.has("lupa")) { w.remove("gagal"); w.remove("tunggu"); w.remove("lupa"); tulis(); } return null;
  }
  /** Saat terkunci, halaman hanya menerima nama dompet, tanpa angka. */
  JSONObject kabar() throws JSONException { JSONObject u = w.optJSONObject("u"), o = new JSONObject(); boolean pin = w.has("sidik"); if (u != null && !pin) terbuka = true; o.put("keadaan", u == null ? "baru" : terbuka ? "buka" : "kunci"); o.put("pin", pin); o.put("otp", false); o.put("lupa", w.optLong("lupa")); o.put("tunggu", w.optLong("tunggu")); JSONArray N = new JSONArray(); if (u != null) { JSONArray D = Aturan.larik(u, "dompet"); for (int i = 0; i < D.length(); i++) { JSONObject d = D.optJSONObject(i); if (d != null) N.put(new JSONObject().put("id", d.optString("id")).put("n", d.optString("n")).put("b", d.optString("b")).put("tab", d.has("target"))); } } o.put("nama", N); if (u != null && terbuka) o.put("u", u); return o; }
  private static boolean sah(JSONObject u) { return u != null && u.optJSONArray("trx") != null && u.optJSONArray("dompet") != null && u.optJSONArray("dompet").length() > 0; }
  private String tambah(JSONObject t) throws Exception { if (t == null || t.optDouble("rp", 0) <= 0 || t.optString("id").isEmpty() || !t.optString("t").matches("\\d{4}-\\d\\d-\\d\\d") || !t.optString("j").matches("masuk|keluar|pindah")) return "Catatan uang itu belum lengkap."; if (w.optJSONObject("u") == null) return "Buat dulu kunci Keuangan."; w.getJSONObject("u").getJSONArray("trx").put(t); tulis(); return null; }
  private String lupa(long kini) throws Exception { if (!w.has("sidik")) return null; long l = w.optLong("lupa"); if (l == 0 || l > kini) { w.put("lupa", kini); tulis(); return "Kuncinya bisa dihapus 24 jam lagi. Kalau kamu berhasil masuk, itu dibatalkan."; } if (kini - l < LUPA) return "Belum 24 jam. Tunggu " + (LUPA - (kini - l) + 3599999) / 3600000 + " jam lagi."; pasang(""); tulis(); terbuka = true; return "Kuncinya sudah dihapus. Buat yang baru lewat Setelan."; }
  synchronized JSONObject jalan(JSONObject m, long kini) throws Exception {
    String g = null, pin = m.optString("pin"); switch (m.optString("a")) {
      case "kabar": break;
      case "mulai": if (w.optJSONObject("u") != null) g = "Keuangan sudah dibuat."; else if (!pinSah(pin)) g = SYARAT; else { w.put("u", awal()); pasang(pin); tulis(); terbuka = true; } break;
      case "buka": g = cek(pin, kini); if (g == null) terbuka = true; break;
      case "kunci": terbuka = false; break;
      case "lupa": g = lupa(kini); break;
      case "pin": g = w.has("sidik") ? cek(m.optString("lama"), kini) : terbuka ? null : "Keuangan terkunci."; if (g == null) { if (!pinSah(m.optString("baru"))) g = SYARAT; else { pasang(m.optString("baru")); tulis(); terbuka = true; } } break;
      case "simpan": if (!terbuka) g = "Keuangan terkunci."; else if (!sah(m.optJSONObject("u"))) g = "Data uang tidak lengkap, jadi tidak disimpan."; else { w.put("u", m.optJSONObject("u")); tulis(); } break;
      case "tambah": g = tambah(m.optJSONObject("t")); break;
      default: g = "Ini hanya ada di laptop."; }
    JSONObject o = kabar(); o.put("galat", g == null ? JSONObject.NULL : g); return o;
  }
}
