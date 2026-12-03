@echo off
rem =====================================================================
rem Menjalankan aplikasi GUI D17 (Windows). Jalankan dari root repository:
rem   run.bat            -> mode sesuai db.properties (bawaan: mysql)
rem   run.bat --file     -> mode berkas lokal tanpa MySQL
rem   run.bat --mysql    -> paksa MySQL
rem Syarat: JDK 17+ (javac/java di PATH) dan server MySQL berjalan.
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
  echo [GAGAL] Kompilasi gagal. Perbaiki pesan di atas lalu jalankan lagi.
  exit /b 1
)

echo [2/2] Menjalankan ui.Main %*
java -cp "%CP%" ui.Main %*
exit /b %errorlevel%
