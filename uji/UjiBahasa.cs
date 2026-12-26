using System;
using System.IO;
using System.Text;
using Octa;

static class UjiBahasa {
  static int ok, gagal; static void Sama(string a, string b) { var h = Bahasa.T(a); if (h == b) ok++; else { gagal++; Console.WriteLine("GAGAL " + a + " => " + h); } }
  static int Main(string[] a) {
    Bahasa.Isi(File.ReadAllLines(a.Length > 0 ? a[0] : "web/asli.tsv", Encoding.UTF8)); Sama("Tutup", "Tutup"); Bahasa.Inggris = () => true;
    Sama("Tutup", "Close"); Sama("Buka YouTube", "Open YouTube"); Sama("Buka YouTube berapa menit?", "Open YouTube for how many minutes?"); Sama("Catur  4.05, jeda", "Chess  4:05, paused"); Sama("Fokus  24.10", "Focus  24:10"); Sama("Aljabar  1j 20m", "Aljabar  1h 20m");
    Sama("30 poin. Setelah selesai, YouTube terkunci 1 jam, atau tebus dengan catur 15 menit", "30 points. Afterwards YouTube locks for 1 hour, or redeem it with chess for 15 minutes"); Sama("Tunggu 1 menit tanpa pindah layar", "Wait 1 minute without leaving the screen"); Sama("Tunda 5 menit", "Snooze 5 minutes"); Sama("19.57", "19:57"); Sama("Tebus dengan catur 12 menit, atau tunggu sampai pukul 20.15", "Redeem with 12 minutes of chess, or wait until 20:15"); Sama("Jadwal blokir. Terbuka lagi dalam", "Block schedule. Opens again in"); Sama("", ""); Sama("Rapat dosen", "Rapat dosen");
    Console.WriteLine(ok + " lulus, " + gagal + " gagal"); return gagal == 0 ? 0 : 1; }
}
