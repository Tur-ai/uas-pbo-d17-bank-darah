@echo off
rem =====================================================================
rem Runner pengujian terpadu D17 (Windows):
rem   test.bat           -> uji inti (model, service/storage, integrasi berkas)
rem   test.bat --mysql   -> termasuk skenario MySQL (server harus berjalan)
rem Exit code 0 = semua lulus; 1 = ada kegagalan.
rem =====================================================================
setlocal
cd /d "%~dp0"

set JAR=lib\mysql-connector-j-8.0.33.jar
set CP=build\classes;%JAR%

where javac >nul 2>nul
if errorlevel 1 (
  echo [GAGAL] javac tidak ditemukan. Pasang JDK 17+ lalu pastikan bin-nya ada di PATH.
  exit /b 1
)
if not exist "%JAR%" (
  echo [GAGAL] Driver JDBC %JAR% tidak ada. Clone ulang repository.
  exit /b 1
)

if not exist build\classes mkdir build\classes
if exist build\sources.txt del build\sources.txt
for /f "delims=" %%f in ('dir /s /b src\*.java') do echo "%%f">> build\sources.txt

echo [1/2] Kompilasi: javac --release 17 -encoding UTF-8 ...
javac --release 17 -encoding UTF-8 -cp "%JAR%" -d build\classes @build\sources.txt
if errorlevel 1 (
  echo [GAGAL] Kompilasi gagal.
  exit /b 1
)

echo [2/2] Menjalankan test.SistemBankDarahTest %*
java -cp "%CP%" test.SistemBankDarahTest %*
exit /b %errorlevel%
