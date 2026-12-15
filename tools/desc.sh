#!/bin/bash
# Uso: [ADB=/ruta/adb] [ADB_DEVICE=emulator-5580] tools/desc.sh
ADB="${ADB:-adb}"; DEVICE="${ADB_DEVICE:-emulator-5580}"
"$ADB" -s "$DEVICE" shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1
"$ADB" -s "$DEVICE" shell cat /sdcard/u.xml | python3 -c "
import sys,re,html
x=html.unescape(sys.stdin.read())
for m in re.finditer(r'<node [^>]*>',x):
    n=m.group(0); d=re.search(r'content-desc=\"([^\"]*)\"',n).group(1); t=re.search(r' text=\"([^\"]*)\"',n).group(1); b=re.search(r'bounds=\"([^\"]*)\"',n).group(1)
    if d or t: print(repr(d), '|', t[:40], '|', b)
" | head -30
