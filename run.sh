#!/usr/bin/env sh
# =====================================================================
# Menjalankan aplikasi GUI D17 (Linux/macOS):
#   ./run.sh            -> mode sesuai db.properties (bawaan: mysql)
#   ./run.sh --file     -> mode berkas lokal tanpa MySQL
#   ./run.sh --mysql    -> paksa MySQL
# Syarat: JDK 17+ (javac/java di PATH) dan server MySQL berjalan.
# =====================================================================
set -e
cd "$(dirname "$0")"

JAR=lib/mysql-connector-j-8.0.33.jar
CP="build/classes:$JAR"

command -v javac >/dev/null 2>&1 || { echo "[GAGAL] javac tidak ditemukan. Pasang JDK 17+."; exit 1; }
[ -f "$JAR" ] || { echo "[GAGAL] Driver JDBC $JAR tidak ada. Clone ulang repository."; exit 1; }

mkdir -p build/classes
find src -name '*.java' | sed 's/.*/"&"/' > build/sources.txt

echo "[1/2] Kompilasi: javac --release 17 -encoding UTF-8 ..."
javac --release 17 -encoding UTF-8 -cp "$JAR" -d build/classes @build/sources.txt

echo "[2/2] Menjalankan ui.Main $*"
exec java -cp "$CP" ui.Main "$@"
