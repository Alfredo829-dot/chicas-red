#!/bin/bash
# snap.sh nombre [espera] → pide captura a la app (build TEST) y la baja a screens-v2/nombre.png
A="/workspace/panel-cel/toolchain/sdk/platform-tools/adb -s emulator-5580"; D=/sdcard/Android/data/com.chicasred.app/files
sleep ${2:-2}; $A shell "rm -f $D/snap.png; touch $D/req"
for i in $(seq 1 40); do sleep 1; $A shell "[ -f $D/snap.png ] && echo y" | grep -q y && break; done
$A pull $D/snap.png /workspace/chicas-red/screens-v2/$1.png >/dev/null 2>&1 && echo "ok $1"
