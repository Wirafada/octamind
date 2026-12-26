package id.octagon.octamind;

import android.annotation.TargetApi;
import android.app.Activity;
import android.health.connect.HealthConnectException;
import android.health.connect.HealthConnectManager;
import android.health.connect.InsertRecordsResponse;
import android.health.connect.datatypes.DistanceRecord;
import android.health.connect.datatypes.ExerciseSessionRecord;
import android.health.connect.datatypes.ExerciseSessionType;
import android.health.connect.datatypes.Metadata;
import android.health.connect.datatypes.units.Length;
import android.os.Bundle;
import android.os.OutcomeReceiver;
import android.util.Log;
import java.time.Instant;
import java.util.Arrays;

/** Menaruh satu lari contoh di Health Connect emulator. Tidak ikut di versi rilis. */
@TargetApi(34) public class UjiSehat extends Activity {
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b); Instant z = Instant.now().minusSeconds(3600), a = z.minusSeconds(1860);
    getSystemService(HealthConnectManager.class).insertRecords(Arrays.asList(new ExerciseSessionRecord.Builder(new Metadata.Builder().build(), a, z, ExerciseSessionType.EXERCISE_SESSION_TYPE_RUNNING).setTitle("Lari uji").build(), new DistanceRecord.Builder(new Metadata.Builder().build(), a, z, Length.fromMeters(5020)).build()), Runnable::run, new OutcomeReceiver<InsertRecordsResponse, HealthConnectException>() {
      @Override public void onResult(InsertRecordsResponse r) { Log.i("octa-uji", "masuk " + r.getRecords().size()); }
      @Override public void onError(HealthConnectException e) { Log.i("octa-uji", "gagal " + e); } }); finish();
  }
}
