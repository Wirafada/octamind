package id.octagon.octamind;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import org.json.JSONObject;

/** Token Notion disimpan terenkripsi oleh Android Keystore dan tidak pernah dikirim ke halaman. */
final class Kunci {
  private Kunci() {}
  private static SecretKey kunci() throws Exception { KeyStore k = KeyStore.getInstance("AndroidKeyStore"); k.load(null); if (k.getKey("octa", null) instanceof SecretKey) return (SecretKey) k.getKey("octa", null); KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore"); g.init(new KeyGenParameterSpec.Builder("octa", KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build()); return g.generateKey(); }
  static void simpan(Context c, String t) throws Exception { android.content.SharedPreferences.Editor e = c.getSharedPreferences("kunci", 0).edit(); if (t.isEmpty()) { e.clear().apply(); return; } Cipher x = Cipher.getInstance("AES/GCM/NoPadding"); x.init(Cipher.ENCRYPT_MODE, kunci()); e.putString("v", Base64.encodeToString(x.getIV(), Base64.NO_WRAP) + "." + Base64.encodeToString(x.doFinal(t.getBytes(StandardCharsets.UTF_8)), Base64.NO_WRAP)).apply(); }
  static byte[] tutup(byte[] b) throws Exception { Cipher x = Cipher.getInstance("AES/GCM/NoPadding"); x.init(Cipher.ENCRYPT_MODE, kunci()); byte[] iv = x.getIV(), o = x.doFinal(b), h = new byte[1 + iv.length + o.length]; h[0] = (byte) iv.length; System.arraycopy(iv, 0, h, 1, iv.length); System.arraycopy(o, 0, h, 1 + iv.length, o.length); return h; }
  static byte[] buka(byte[] b) throws Exception { int n = b[0]; Cipher x = Cipher.getInstance("AES/GCM/NoPadding"); x.init(Cipher.DECRYPT_MODE, kunci(), new GCMParameterSpec(128, b, 1, n)); return x.doFinal(b, 1 + n, b.length - 1 - n); }
  static boolean ada(Context c) { return c.getSharedPreferences("kunci", 0).contains("v"); }
  private static String ambil(Context c) throws Exception { String v = c.getSharedPreferences("kunci", 0).getString("v", ""); String[] b = v.split("\\."); if (b.length != 2) return ""; Cipher x = Cipher.getInstance("AES/GCM/NoPadding"); x.init(Cipher.DECRYPT_MODE, kunci(), new GCMParameterSpec(128, Base64.decode(b[0], Base64.NO_WRAP))); return new String(x.doFinal(Base64.decode(b[1], Base64.NO_WRAP)), StandardCharsets.UTF_8); }
  static JSONObject notion(Context c, String cara, String jalur, String badan, String ds, String uds) { return notion(c, cara, jalur, badan, ds, uds, null); }
  static JSONObject notion(Context c, String cara, String jalur, String badan, String ds, String uds, JSONObject kj) {
    JSONObject o = new JSONObject(); Aturan.isi(o, "status", 0); if (!Aturan.sahNotion(cara, jalur, badan, ds, uds) && !Aturan.sahKerja(cara, jalur, badan, kj)) { Aturan.isi(o, "teks", "{\"message\":\"Permintaan ini tidak diizinkan.\"}"); return o; } HttpURLConnection h = null;
    try { h = (HttpURLConnection) new URL("https://api.notion.com/v1/" + jalur).openConnection(); h.setInstanceFollowRedirects(false); h.setConnectTimeout(15000); h.setReadTimeout(30000); if (cara.equals("PATCH")) patch(h); else h.setRequestMethod(cara.equals("GET") ? "GET" : "POST"); h.setRequestProperty("Authorization", "Bearer " + ambil(c)); h.setRequestProperty("Notion-Version", "2025-09-03"); h.setRequestProperty("Content-Type", "application/json"); if (!cara.equals("GET")) { h.setDoOutput(true); h.getOutputStream().write(badan.getBytes(StandardCharsets.UTF_8)); } int s = h.getResponseCode(); InputStream i = s >= 400 ? h.getErrorStream() : h.getInputStream(); Aturan.isi(o, "teks", i == null ? "" : semua(i)); Aturan.isi(o, "status", s); } catch (Exception e) { Aturan.isi(o, "teks", "Tidak bisa tersambung ke Notion."); } finally { if (h != null) h.disconnect(); } return o;
  }
  private static void patch(HttpURLConnection h) throws Exception { h.setRequestMethod("PATCH"); }
  static String semua(InputStream i) throws java.io.IOException { ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[16384]; int n; while ((n = i.read(b)) > 0) { o.write(b, 0, n); if (o.size() > 8000000) throw new java.io.IOException("terlalu besar"); } return o.toString("UTF-8"); }
}
