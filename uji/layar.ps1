# Menjalankan aplikasi sungguhan di Windows: tampilan, penahan, alarm, lalu pembaruan.
$ErrorActionPreference = 'Stop'; Set-Location (Split-Path $PSScriptRoot)
Add-Type -AssemblyName System.Windows.Forms, System.Drawing
$g = 'hasil\gambar'; New-Item -ItemType Directory $g -Force | Out-Null; $script:gagal = 0
function Potret($n) { $b = [Windows.Forms.Screen]::PrimaryScreen.Bounds; $i = New-Object Drawing.Bitmap $b.Width, $b.Height; $x = [Drawing.Graphics]::FromImage($i); try { $x.CopyFromScreen(0, 0, 0, 0, $i.Size) } catch { "potret ${n}: $_" }; $i.Save("$PWD\$g\$n.png"); $x.Dispose(); $i.Dispose() }
function Cek($n, $ok) { if ($ok) { "LULUS $n" } else { "GAGAL $n"; $script:gagal++ } }
function Tutup { Get-Process OCTAMind -ErrorAction SilentlyContinue | Stop-Process -Force; Start-Sleep 1; Get-Process msedgewebview2 -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue; Start-Sleep 2 }
$data = "$PWD\hasil\data"; $env:OCTA_DATA = $data; Remove-Item $data -Recurse -Force -ErrorAction SilentlyContinue; New-Item -ItemType Directory $data | Out-Null
$app = "$PWD\hasil\OCTAMind\OCTAMind.exe"; $ms = { [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds() }
Add-Type -Namespace U -Name W -MemberDefinition '[DllImport("user32.dll")] public static extern bool IsIconic(IntPtr h); [DllImport("user32.dll")] public static extern bool ShowWindow(IntPtr h, int c); public delegate bool F(IntPtr h, IntPtr l); [DllImport("user32.dll")] public static extern bool EnumWindows(F f, IntPtr l); [DllImport("user32.dll")] public static extern bool IsWindowVisible(IntPtr h); [DllImport("user32.dll", CharSet = CharSet.Unicode)] public static extern int GetWindowText(IntPtr h, System.Text.StringBuilder s, int n); [DllImport("user32.dll")] public static extern void keybd_event(byte k, byte s, uint f, UIntPtr e); [DllImport("user32.dll")] public static extern bool SetForegroundWindow(IntPtr h);'
function Jendela { $r = [Collections.ArrayList]::new(); [void][U.W]::EnumWindows({ param($h, $l) if ([U.W]::IsWindowVisible($h)) { $b = [Text.StringBuilder]::new(512); [void][U.W]::GetWindowText($h, $b, 512); if ($b.Length) { [void]$r.Add([pscustomobject]@{ h = $h; j = $b.ToString() }) } }; $true }, [IntPtr]::Zero); $r }
# Kecilkan jendela milik mesin uji supaya layarnya terlihat.
Jendela | Where-Object { $_.j -notmatch 'Program Manager' } | ForEach-Object { [void][U.W]::ShowWindow($_.h, 6) }
$edge = "${env:ProgramFiles(x86)}\Microsoft\Edge\Application\msedge.exe"; $E = '--no-first-run', '--no-default-browser-check', "--user-data-dir=$PWD\hasil\edge"
function Halaman($n, $judul) { $f = "$PWD\hasil\$n.html"; "<!doctype html><title>$judul</title><h1>$judul</h1>" | Set-Content $f -Encoding utf8; Start-Process $edge ($E + '--new-window' + "file:///$($f -replace '\\', '/')") }
function Kecil($pola) { $w = @(Jendela | Where-Object { $_.j -match $pola }); if (-not $w.Count) { "tidak ada jendela $pola"; return $null }; -not (@($w | Where-Object { -not [U.W]::IsIconic($_.h) }).Count) }
# 1. tampilan utama
Start-Process $app; Start-Sleep 20; Potret '1-utama'; Cek 'aplikasi berjalan' (@(Get-Process OCTAMind -ErrorAction SilentlyContinue).Count -ge 1); Cek 'mesin tampilan berjalan' (Test-Path "$data\mesin\EBWebView"); Tutup
# 1b. sambungan dan keuangan, dengan layanan tiruan di komputer ini
$env:OCTA_NET = 'http://127.0.0.1:18766/'
foreach ($n in 1, 2) { Start-Process $app; node uji/jembatan.js 9333 $n; if ($LASTEXITCODE) { $script:gagal++ }; Start-Sleep 2; Potret "1-uang-$n"; Tutup }
$isi = (Get-ChildItem $data -File | ForEach-Object { [Text.Encoding]::UTF8.GetString([IO.File]::ReadAllBytes($_.FullName)) }) -join ' '; Cek 'kunci dan data uang tidak terbaca di berkas' ((Test-Path "$data\kunci.dat") -and (Test-Path "$data\uang.dat") -and $isi -notmatch 'kunci-uji|ntn_uji|private-1|25000')
Remove-Item Env:OCTA_NET
# 2. jam kerja, penahan, dan alarm
$s = Get-Content web\awal.json -Raw | ConvertFrom-Json; $s.jadwal[0].aktif = $true; $s.jadwal[0].mulai = '00:00'; $s.jadwal[0].selesai = '23:59'; $s | Add-Member gaya 'octa' -Force; $s | Add-Member catatan @([pscustomobject]@{ id = 'c'; i = 'Catatan contoh' }) -Force; $s.tugas = @([pscustomobject]@{ id = 't'; n = 'Tugas contoh'; ok = $false }); $t = & $ms; $s.pengingat = @([pscustomobject]@{ id = 'z'; judul = 'Contoh alarm'; jam = '00:00'; tanggal = '2099-01-01'; hari = @(); cara = 'penuh'; catatan = 'Uji'; aktif = $true; sejak = $t; tunda = $t + 40000 }); $s | ConvertTo-Json -Depth 9 | Set-Content "$data\data.json" -Encoding utf8NoBOM
Start-Process $app; Start-Sleep 12; Potret '2-jam-kerja'
Halaman 'catatan' 'Catatan kuliah - Google Docs'; Start-Sleep 9; Potret '3-boleh'; Cek 'halaman biasa tidak ditahan' ((Kecil 'Google Docs') -eq $false)
Halaman 'video' '(3) Video lucu - YouTube'; Start-Sleep 9; Potret '4-ditahan'; Jendela | ForEach-Object { "  jendela: $($_.j)" }; Cek 'YouTube di Edge dikecilkan' ((Kecil 'YouTube.*Edge') -eq $true)
Start-Sleep 14; Potret '5-alarm'; Get-Process msedge -ErrorAction SilentlyContinue | Where-Object MainWindowTitle | Stop-Process -Force; Tutup
# 2b. di luar jam kerja: catur dulu sebelum YouTube, catatan tempel, dan pintasan untuk pencarian Windows
Remove-Item $data -Recurse -Force; New-Item -ItemType Directory $data | Out-Null; $s = Get-Content web\awal.json -Raw | ConvertFrom-Json; $s.pengingat = @(); $s | Add-Member syarat ([pscustomobject]@{ aktif = $true; menit = 5; jatah = 60; untuk = @('YouTube') }) -Force; $s | Add-Member catur ([pscustomobject]@{ detik = 294; buka = 0 }) -Force; $s | Add-Member sticky @([pscustomobject]@{ id = 's1'; x = 60; y = 60; w = 300; h = 300; atas = $true; gelap = $false; lipat = $false; hal = 0; buka = $true; isi = @('Catatan contoh', 'Halaman dua') }) -Force; $s | ConvertTo-Json -Depth 9 | Set-Content "$data\data.json" -Encoding utf8NoBOM
$pin = Join-Path ([Environment]::GetFolderPath('Programs')) 'OCTAMind (OCTAGON).lnk'; Remove-Item $pin -ErrorAction SilentlyContinue
Start-Process $app; Start-Sleep 14; Cek 'ada di menu Start' (Test-Path $pin); Cek 'catatan tempel tampil' (@(Jendela | Where-Object { $_.j -eq 'OCTAMind catatan tempel' }).Count -eq 1)
Halaman 'video2' 'Video santai - YouTube'; Start-Sleep 8; Potret '5b-catur-dulu'; Cek 'YouTube menunggu catur' ((Kecil 'YouTube.*Edge') -eq $true)
Get-Process msedge -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue; Start-Sleep 2; Halaman 'catur' 'Play Chess Online - Chess.com'; Start-Sleep 4; for ($i = 0; $i -lt 12; $i++) { Jendela | Where-Object { $_.j -match 'Chess.com' } | ForEach-Object { [void][U.W]::SetForegroundWindow($_.h) }; [U.W]::keybd_event(0x10, 0, 0, [UIntPtr]::Zero); [U.W]::keybd_event(0x10, 0, 2, [UIntPtr]::Zero); Start-Sleep 1 }
Potret '5c-catur'; $c = (Get-Content "$data\data.json" -Raw | ConvertFrom-Json).catur; "  catur: $($c | ConvertTo-Json -Compress)"; Cek 'catur dihitung' ($c.buka -gt (& $ms)); Halaman 'video3' 'Video santai - YouTube'; Start-Sleep 8; Potret '5d-terbuka'; Cek 'YouTube terbuka setelah catur' ((Kecil 'YouTube.*Edge') -eq $false); Get-Process msedge -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue; Tutup
# 3. buka otomatis saat login: alamat di daftar mulai Windows ikut diperbarui
$run = 'HKCU:\Software\Microsoft\Windows\CurrentVersion\Run'; if (-not (Test-Path $run)) { New-Item $run -Force | Out-Null }; Set-ItemProperty $run OCTAMind '"C:\lama\OCTAMind.exe"'; Start-Process $app; Start-Sleep 8; Cek 'alamat buka otomatis benar' ((Get-ItemProperty $run).OCTAMind -eq "`"$app`""); Tutup
# 4. pembaruan sungguhan: versi 9.9.9 disiapkan, lalu aplikasi dibuka
& { . .\susun.ps1 -Versi '9.9.9' | Out-Null }; Move-Item hasil\OCTAMind hasil\baru -Force; .\susun.ps1 | Out-Null
Remove-Item $data -Recurse -Force; New-Item -ItemType Directory "$data\pembaruan" | Out-Null; Move-Item hasil\baru "$data\pembaruan\siap"; '{"siap":"9.9.9"}' | Set-Content "$data\pembaruan\tanda.json" -Encoding utf8NoBOM; Set-Content hasil\OCTAMind\web\latar.jpg 'foto'
Start-Process $app; Start-Sleep 30; Potret '6-diperbarui'; $v = [Diagnostics.FileVersionInfo]::GetVersionInfo($app).FileVersion
Cek "versi berganti ($v)" ($v -eq '9.9.9.0'); Cek 'berjalan lagi sendiri' (@(Get-Process OCTAMind -ErrorAction SilentlyContinue).Count -eq 1); Cek 'ditandai sehat' (-not ((Get-Content "$data\pembaruan\tanda.json" -Raw) -match '"ke"')); Cek 'foto tetap ada' (Test-Path hasil\OCTAMind\web\latar.jpg); Tutup
if (Test-Path "$data\catatan-galat.txt") { Get-Content "$data\catatan-galat.txt" }
.\susun.ps1 | Out-Null
if ($script:gagal) { throw "$script:gagal uji layar gagal." }
