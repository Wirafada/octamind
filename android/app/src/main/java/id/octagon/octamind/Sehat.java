package id.octagon.octamind;

import android.annotation.TargetApi;
import android.content.Context;
import android.content.pm.PackageManager;
import android.health.connect.AggregateRecordsRequest;
import android.health.connect.AggregateRecordsResponse;
import android.health.connect.HealthConnectException;
import android.health.connect.HealthConnectManager;
import android.health.connect.ReadRecordsRequestUsingFilters;
import android.health.connect.ReadRecordsResponse;
import android.health.connect.TimeInstantRangeFilter;
import android.health.connect.datatypes.DistanceRecord;
import android.health.connect.datatypes.ExerciseSessionRecord;
import android.health.connect.datatypes.ExerciseSessionType;
import android.health.connect.datatypes.units.Length;
import android.os.Build;
import android.os.OutcomeReceiver;
import android.util.Log;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;

/** Membaca aktivitas olahraga dari Health Connect, tempat Strava menaruh catatannya. Hanya membaca jenis, waktu, dan jaraknya. */
final class Sehat {
  private Sehat() {}
  static final String LATIHAN = "android.permission.health.READ_EXERCISE", JARAK = "android.permission.health.READ_DISTANCE"; private static final Executor E = Runnable::run;
  static boolean bisa(Context c) { return Build.VERSION.SDK_INT >= 34 && c.getSystemService(HealthConnectManager.class) != null; }
  static boolean boleh(Context c) { return bisa(c) && c.checkSelfPermission(LATIHAN) == PackageManager.PERMISSION_GRANTED; }

  @TargetApi(34) private static <T> OutcomeReceiver<T, HealthConnectException> isi(CompletableFuture<T> f) { return new OutcomeReceiver<T, HealthConnectException>() { @Override public void onResult(T r) { f.complete(r); } @Override public void onError(HealthConnectException e) { f.completeExceptionally(e); } }; }
  @TargetApi(34) private static String jenis(int t) { switch (t) { case ExerciseSessionType.EXERCISE_SESSION_TYPE_RUNNING: case ExerciseSessionType.EXERCISE_SESSION_TYPE_RUNNING_TREADMILL: return "Lari"; case ExerciseSessionType.EXERCISE_SESSION_TYPE_WALKING: return "Jalan kaki"; case ExerciseSessionType.EXERCISE_SESSION_TYPE_BIKING: case ExerciseSessionType.EXERCISE_SESSION_TYPE_BIKING_STATIONARY: return "Bersepeda"; case ExerciseSessionType.EXERCISE_SESSION_TYPE_HIKING: return "Mendaki"; case ExerciseSessionType.EXERCISE_SESSION_TYPE_SWIMMING_POOL: case ExerciseSessionType.EXERCISE_SESSION_TYPE_SWIMMING_OPEN_WATER: return "Renang"; default: return "Olahraga"; } }

  /** Dipanggil dari utas belakang. Android hanya memberi catatan sejak 30 hari sebelum izinnya diberikan. */
  @TargetApi(34) static JSONObject baca(Context c, long kini) {
    JSONObject o = new JSONObject(); if (!boleh(c)) { Aturan.isi(o, "galat", bisa(c) ? "izin" : "tidak ada"); return o; }
    try {
      HealthConnectManager m = c.getSystemService(HealthConnectManager.class); boolean jarak = c.checkSelfPermission(JARAK) == PackageManager.PERMISSION_GRANTED; JSONArray A = new JSONArray(); long token = -1;
      do {
        ReadRecordsRequestUsingFilters.Builder<ExerciseSessionRecord> b = new ReadRecordsRequestUsingFilters.Builder<>(ExerciseSessionRecord.class).setTimeRangeFilter(new TimeInstantRangeFilter.Builder().setStartTime(Instant.ofEpochMilli(kini - 45L * 86400000)).setEndTime(Instant.ofEpochMilli(kini)).build()).setPageSize(100); if (token != -1) b.setPageToken(token);
        CompletableFuture<ReadRecordsResponse<ExerciseSessionRecord>> f = new CompletableFuture<>(); m.readRecords(b.build(), E, isi(f)); ReadRecordsResponse<ExerciseSessionRecord> r = f.get(20, TimeUnit.SECONDS);
        for (ExerciseSessionRecord x : r.getRecords()) {
          JSONObject y = new JSONObject(); long mulai = x.getStartTime().toEpochMilli(), akhir = x.getEndTime().toEpochMilli(); CharSequence n = x.getTitle(); Aturan.isi(y, "id", "hc" + x.getMetadata().getId()); Aturan.isi(y, "m", mulai); Aturan.isi(y, "menit", Math.round((akhir - mulai) / 60000.0)); Aturan.isi(y, "n", n == null || n.toString().trim().isEmpty() ? jenis(x.getExerciseType()) : n.toString().trim()); Aturan.isi(y, "j", jenis(x.getExerciseType())); String p = x.getMetadata().getDataOrigin().getPackageName(); Aturan.isi(y, "asal", p == null ? "" : p);
          if (jarak && akhir > mulai) { CompletableFuture<AggregateRecordsResponse<Length>> d = new CompletableFuture<>(); m.aggregate(new AggregateRecordsRequest.Builder<Length>(new TimeInstantRangeFilter.Builder().setStartTime(x.getStartTime()).setEndTime(x.getEndTime()).build()).addAggregationType(DistanceRecord.DISTANCE_TOTAL).addDataOriginsFilter(x.getMetadata().getDataOrigin()).build(), E, isi(d)); Length l = d.get(20, TimeUnit.SECONDS).get(DistanceRecord.DISTANCE_TOTAL); if (l != null) Aturan.isi(y, "km", Math.round(l.getInMeters() / 10) / 100.0); }
          A.put(y);
        }
        token = r.getNextPageToken();
      } while (token != -1 && A.length() < 500);
      Aturan.isi(o, "daftar", A);
    } catch (Exception e) { if (e instanceof InterruptedException) Thread.currentThread().interrupt(); Log.i("octa-sehat", String.valueOf(e)); Aturan.isi(o, "galat", "baca"); }
    return o;
  }
}
