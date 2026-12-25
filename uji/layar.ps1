# Menjalankan aplikasi sungguhan di Windows: tampilan, penahan, alarm, lalu pembaruan.
$ErrorActionPreference = 'Stop'; Set-Location (Split-Path $PSScriptRoot)
Add-Type -AssemblyName System.Windows.Forms, System.Drawing
$g = 'hasil\gambar'; New-Item -ItemType Directory $g -Force | Out-Null; $script:gagal = 0
function Potret($n) { $b = [Windows.Forms.Screen]::PrimaryScreen.Bounds; $i = New-Object Drawing.Bitmap $b.Width, $b.Height; $x = [Drawing.Graphics]::FromImage($i); try { $x.CopyFromScreen(0, 0, 0, 0, $i.Size) } catch { "potret ${n}: $_" }; $i.Save("$PWD\$g\$n.png"); $x.Dispose(); $i.Dispose() }
function Cek($n, $ok) { if ($ok) { "LULUS $n" } else { "GAGAL $n"; $script:gagal++ } }
function Tutup { Get-Process OCTAMind -ErrorAction SilentlyContinue | Stop-Process -Force; Start-Sleep 2 }
$data = "$PWD\hasil\data"; $env:OCTA_DATA = $data; Remove-Item $data -Recurse -Force -ErrorAction SilentlyContinue; New-Item -ItemType Directory $data | Out-Null
$app = "$PWD\hasil\OCTAMind\OCTAMind.exe"; $ms = { [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds() }
# 1. tampilan utama
Start-Process $app; Start-Sleep 20; Potret '1-utama'; Cek 'aplikasi berjalan' (@(Get-Process OCTAMind -ErrorAction SilentlyContinue).Count -ge 1); Cek 'mesin tampilan berjalan' (Test-Path "$data\mesin\EBWebView"); Tutup
# 2. jam kerja, penahan, dan alarm
$s = Get-Content web\awal.json -Raw | ConvertFrom-Json; $s.jadwal[0].aktif = $true; $s.jadwal[0].mulai = '00:00'; $s.jadwal[0].selesai = '23:59'; $s.app = @('umpan'); $t = & $ms; $s.pengingat = @([pscustomobject]@{ id = 'z'; judul = 'Contoh alarm'; jam = '00:00'; tanggal = '2099-01-01'; hari = @(); cara = 'penuh'; catatan = 'Uji'; aktif = $true; sejak = $t; tunda = $t + 45000 }); $s | ConvertTo-Json -Depth 9 | Set-Content "$data\data.json" -Encoding utf8NoBOM
Copy-Item "$env:WINDIR\System32\charmap.exe" hasil\umpan.exe -ErrorAction SilentlyContinue
Start-Process $app; Start-Sleep 15; Potret '2-jam-kerja'; $u = Start-Process hasil\umpan.exe -PassThru; Start-Sleep 7; Potret '3-ditahan'; Start-Sleep 28; Potret '4-alarm'; $u | Stop-Process -Force -ErrorAction SilentlyContinue; Tutup
# 3. buka otomatis saat login
# 4. pembaruan sungguhan: versi 9.9.9 disiapkan, lalu aplikasi dibuka
& { . .\susun.ps1 -Versi '9.9.9' | Out-Null }; Move-Item hasil\OCTAMind hasil\baru -Force; .\susun.ps1 | Out-Null
Remove-Item $data -Recurse -Force; New-Item -ItemType Directory "$data\pembaruan" | Out-Null; Move-Item hasil\baru "$data\pembaruan\siap"; '{"siap":"9.9.9"}' | Set-Content "$data\pembaruan\tanda.json" -Encoding utf8NoBOM; Set-Content hasil\OCTAMind\web\latar.jpg 'foto'
Start-Process $app; Start-Sleep 30; Potret '5-diperbarui'; $v = [Diagnostics.FileVersionInfo]::GetVersionInfo($app).FileVersion
Cek "versi berganti ($v)" ($v -eq '9.9.9.0'); Cek 'berjalan lagi sendiri' (@(Get-Process OCTAMind -ErrorAction SilentlyContinue).Count -eq 1); Cek 'ditandai sehat' (-not ((Get-Content "$data\pembaruan\tanda.json" -Raw) -match '"ke"')); Cek 'foto tetap ada' (Test-Path hasil\OCTAMind\web\latar.jpg); Tutup
if (Test-Path "$data\catatan-galat.txt") { Get-Content "$data\catatan-galat.txt" }
.\susun.ps1 | Out-Null
if ($script:gagal) { throw "$script:gagal uji layar gagal." }
