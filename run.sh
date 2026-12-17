#!/bin/bash
# Launch this folder with the system JDK.
# Usage: ./run.sh <sf> <output_dir> <log_file> [digen args...]
# ClickHouse, no data files (fails if a target table already exists):
#   ./run.sh 10 "$PWD/ch-out" "$PWD/digen.log" -ch http://127.0.0.1:8123 -database tpcdi_src
set -u

SF="$1"
OUT="$2"
LOG="$3"

ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT" || exit 1
rm -f digen_fifo
mkfifo digen_fifo

{
    exec 3>digen_fifo
    printf '\nYES\n' >&3
    sleep 86400
} &
WRITER=$!

set -o pipefail
java -Xmx32g \
    --add-opens=java.base/java.net=ALL-UNNAMED \
    --add-opens=java.base/java.lang=ALL-UNNAMED \
    -jar "$ROOT/target/pdgf.jar" \
    -sf "$SF" -o "$OUT" "${@:4}" < digen_fifo 2>&1 | tee "$LOG"
RC=${PIPESTATUS[0]}

kill "$WRITER" 2>/dev/null
rm -f digen_fifo
echo "digen exit=$RC" >> "$LOG"
exit "$RC"
