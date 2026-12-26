# Menyusun OCTAMind di Windows. Hasilnya ada di folder hasil.
param([string]$Versi)
$ErrorActionPreference = 'Stop'; Set-Location $PSScriptRoot
$vs = & "${env:ProgramFiles(x86)}\Microsoft Visual Studio\Installer\vswhere.exe" -latest -products * -find 'MSBuild\**\Roslyn\csc.exe' | Select-Object -First 1
if (-not $vs) { throw 'Kompiler C# tidak ditemukan. Pasang Visual Studio Build Tools.' }
$fw = "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319"
function Susun([string]$tujuan, [string]$versi) {
  Remove-Item $tujuan -Recurse -Force -ErrorAction SilentlyContinue; New-Item -ItemType Directory $tujuan | Out-Null
  $v = "hasil\Versi.cs"; $isi = Get-Content kode\Versi.cs -Raw; if ($versi) { $isi = $isi -replace 'Kini = "[^"]+"', "Kini = `"$versi`"" }; Set-Content $v $isi -Encoding utf8
  & $vs /nologo /optimize /platform:x64 /target:winexe /win32icon:ikon.ico "/out:$tujuan\OCTAMind.exe" "/r:$fw\System.Web.Extensions.dll" "/r:$fw\System.IO.Compression.dll" "/r:$fw\System.Windows.Forms.dll" "/r:$fw\System.Security.dll" "/r:$fw\System.Drawing.dll" /r:lib\Microsoft.Web.WebView2.Core.dll /r:lib\Microsoft.Web.WebView2.WinForms.dll kode\Inti.cs kode\Jaga.cs $v kode\Pembaruan.cs kode\Brankas.cs kode\Bahasa.cs kode\Jendela.cs kode\JendelaTugas.cs kode\Program.cs
  if ($LASTEXITCODE) { throw 'Gagal menyusun.' }
  Copy-Item lib\*.dll, OCTAMind.exe.config, BACA-DULU.txt $tujuan; Copy-Item web $tujuan -Recurse
}
New-Item -ItemType Directory hasil -Force | Out-Null
Susun 'hasil\OCTAMind' $Versi
foreach ($u in 'UjiInti', 'UjiJaga', 'UjiPembaruan', 'UjiBrankas', 'UjiBahasa') { & $vs /nologo "/out:hasil\$u.exe" "/r:$fw\System.Web.Extensions.dll" "/r:$fw\System.IO.Compression.dll" "/r:$fw\System.Security.dll" kode\Inti.cs kode\Jaga.cs kode\Versi.cs kode\Pembaruan.cs kode\Brankas.cs kode\Bahasa.cs "uji\$u.cs"; if ($LASTEXITCODE) { throw "Gagal menyusun $u." }; & "hasil\$u.exe"; if ($LASTEXITCODE) { throw "$u gagal." } }
