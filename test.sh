#!/usr/bin/env sh
# =====================================================================
# Runner pengujian terpadu D17 (Linux/macOS):
#   ./test.sh           -> uji inti (model, service/storage, integrasi berkas)
#   ./test.sh --mysql   -> termasuk skenario MySQL (server harus berjalan)
# Exit code 0 = semua lulus; 1 = ada kegagalan.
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

echo "[2/2] Menjalankan test.SistemBankDarahTest $*"
exec java -cp "$CP" test.SistemBankDarahTest "$@"
