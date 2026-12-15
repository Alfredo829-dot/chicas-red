#!/bin/bash
# snap.sh nombre [espera] → pide captura a la app (build TEST) y la baja a screens-v2/nombre.png
# Variables: ADB, ADB_DEVICE, SNAP_DIR
set -euo pipefail
ADB="${ADB:-adb}"; DEVICE="${ADB_DEVICE:-emulator-5580}"; OUT="${SNAP_DIR:-screens-v2}"
D=/sdcard/Android/data/com.chicasred.app/files
mkdir -p "$OUT"
sleep "${2:-2}"; "$ADB" -s "$DEVICE" shell "rm -f $D/snap.png; touch $D/req"
for i in $(seq 1 40); do sleep 1; "$ADB" -s "$DEVICE" shell "[ -f $D/snap.png ] && echo y" | grep -q y && break; done
"$ADB" -s "$DEVICE" pull "$D/snap.png" "$OUT/$1.png" >/dev/null 2>&1 && echo "ok $1"
