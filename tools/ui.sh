#!/bin/bash
# ui.sh tap "texto" | ui.sh dump | ui.sh shot nombre   (emulador emulator-5580)
A="/workspace/panel-cel/toolchain/sdk/platform-tools/adb -s emulator-5580"
case "$1" in
 tap) $A shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; $A shell cat /sdcard/u.xml > /tmp/cr-u.xml
   python3 - "$2" "${3:-0}" <<'PY'
import re,sys,subprocess,html
x=html.unescape(open('/tmp/cr-u.xml').read()); want=sys.argv[1]; k=int(sys.argv[2]); hits=[]
for m in re.finditer(r'<node [^>]*>',x):
    n=m.group(0); t=(re.search(r' text="([^"]*)"',n) or [0,""])[1]; d=(re.search(r'content-desc="([^"]*)"',n) or [0,""])[1]
    if want in t or want in d: hits.append(n)
if len(hits)<=k: print('NOTFOUND',want); sys.exit()
b=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',hits[k]).group(1))))
subprocess.run("/workspace/panel-cel/toolchain/sdk/platform-tools/adb -s emulator-5580 shell input tap %d %d"%((b[0]+b[2])//2,(b[1]+b[3])//2),shell=True); print('tap',want)
PY
 ;;
 dump) $A shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; $A shell cat /sdcard/u.xml | python3 -c "import sys,re,html;[print(html.unescape(t)) for t in re.findall(r' text=\"([^\"]+)\"',sys.stdin.read())]";;
 shot) $A exec-out screencap -p > /workspace/chicas-red/screens/$2.png; echo saved $2;;
esac
