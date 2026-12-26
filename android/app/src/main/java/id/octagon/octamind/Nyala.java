package id.octagon.octamind;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Memasang ulang alarm setelah HP dinyalakan atau aplikasi diperbarui. */
public class Nyala extends BroadcastReceiver { @Override public void onReceive(Context c, Intent i) { Fokus.saluran(c); if (!Fokus.tutup(c, false)) Fokus.pasang(c); Pengingat.pasang(c); } }
