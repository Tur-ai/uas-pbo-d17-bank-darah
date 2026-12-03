# =====================================================================
# Skrip build PowerShell D17:
#   .\build.ps1            -> kompilasi saja
#   .\build.ps1 -Run       -> kompilasi lalu jalankan GUI
#   .\build.ps1 -Test      -> kompilasi lalu jalankan runner uji
#   .\build.ps1 -Test -AppArgs '--mysql'  -> runner termasuk skenario MySQL
# Syarat: JDK 17+ (javac/java di PATH).
# =====================================================================
param(
    [switch]$Run,
    [switch]$Test,
    [string[]]$AppArgs = @()
)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$jar = 'lib/mysql-connector-j-8.0.33.jar'
$cp = "build/classes;$jar"
if (-not (Get-Command javac -ErrorAction SilentlyContinue)) {
    Write-Error 'javac tidak ditemukan. Pasang JDK 17+ lalu pastikan bin-nya ada di PATH.'
}
if (-not (Test-Path $jar)) {
    Write-Error "Driver JDBC $jar tidak ada. Clone ulang repository."
}

New-Item -ItemType Directory -Force -Path build/classes | Out-Null
$sources = Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { '"' + $_.FullName + '"' }
# Tulis tanpa BOM agar argfile javac terbaca benar (PS 5.1 Set-Content UTF8 menambah BOM).
[System.IO.File]::WriteAllLines((Join-Path $PWD 'build/sources.txt'), $sources)

Write-Host '[1/2] Kompilasi: javac --release 17 -encoding UTF-8 ...'
& javac --release 17 -encoding UTF-8 -cp $jar -d build/classes '@build/sources.txt'
if ($LASTEXITCODE -ne 0) { Write-Error 'Kompilasi gagal.' }

if ($Run) {
    Write-Host '[2/2] Menjalankan ui.Main ...'
    & java -cp $cp ui.Main @AppArgs
    exit $LASTEXITCODE
}
if ($Test) {
    Write-Host '[2/2] Menjalankan test.SistemBankDarahTest ...'
    & java -cp $cp test.SistemBankDarahTest @AppArgs
    exit $LASTEXITCODE
}
Write-Host 'Build selesai. Kelas ada di build/classes.'
