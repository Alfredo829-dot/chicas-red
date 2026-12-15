#!/bin/bash
# ui.sh tap "texto" | ui.sh dump | ui.sh shot nombre
# Variables: ADB, ADB_DEVICE, SNAP_DIR
set -euo pipefail
ADB="${ADB:-adb}"; DEVICE="${ADB_DEVICE:-emulator-5580}"; OUT="${SNAP_DIR:-screens}"
case "${1:-}" in
 tap) "$ADB" -s "$DEVICE" shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; "$ADB" -s "$DEVICE" shell cat /sdcard/u.xml > /tmp/cr-u.xml
   ADB="$ADB" ADB_DEVICE="$DEVICE" python3 - "$2" "${3:-0}" <<'PY'
import re,sys,subprocess,html,os
x=html.unescape(open('/tmp/cr-u.xml').read()); want=sys.argv[1]; k=int(sys.argv[2]); hits=[]
for m in re.finditer(r'<node [^>]*>',x):
    n=m.group(0); t=(re.search(r' text="([^"]*)"',n) or [0,""])[1]; d=(re.search(r'content-desc="([^"]*)"',n) or [0,""])[1]
    if want in t or want in d: hits.append(n)
if len(hits)<=k: print('NOTFOUND',want); sys.exit(1)
b=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',hits[k]).group(1))))
subprocess.run([os.environ.get('ADB','adb'),'-s',os.environ.get('ADB_DEVICE','emulator-5580'),'shell','input','tap',str((b[0]+b[2])//2),str((b[1]+b[3])//2)],check=True); print('tap',want)
PY
 ;;
 dump) "$ADB" -s "$DEVICE" shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; "$ADB" -s "$DEVICE" shell cat /sdcard/u.xml | python3 -c "import sys,re,html;[print(html.unescape(t)) for t in re.findall(r' text=\"([^\"]+)\"',sys.stdin.read())]";;
 shot) mkdir -p "$OUT"; "$ADB" -s "$DEVICE" exec-out screencap -p > "$OUT/$2.png"; echo saved "$2";;
 *) echo 'Uso: tools/ui.sh tap "texto" | dump | shot nombre' >&2; exit 2;;
esac
