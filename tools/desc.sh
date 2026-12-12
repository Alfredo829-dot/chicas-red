#!/bin/bash
A="/workspace/panel-cel/toolchain/sdk/platform-tools/adb -s emulator-5580"
$A shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; $A shell cat /sdcard/u.xml | python3 -c "
import sys,re,html
x=html.unescape(sys.stdin.read())
for m in re.finditer(r'<node [^>]*>',x):
    n=m.group(0); d=re.search(r'content-desc=\"([^\"]*)\"',n).group(1); t=re.search(r' text=\"([^\"]*)\"',n).group(1); b=re.search(r'bounds=\"([^\"]*)\"',n).group(1)
    if d or t: print(repr(d), '|', t[:40], '|', b)
" | head -30
