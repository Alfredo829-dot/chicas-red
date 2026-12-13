#!/bin/bash
# Chicas Red: aapt2 + javac + d8 + zipalign + apksigner, sin Gradle (mismo método que Kira AI).
#   ./build.sh            → ChicasRed-<VER>.apk
#   TEST=1 ./build.sh     → /tmp/ChicasRed-<VER>-test-solo-emulador.apk (logs de voz; NO subir)
set -euo pipefail
cd "$(dirname "$0")"
VER=${VER:-2.4.0}; CODE=${CODE:-6}
TC=/workspace/panel-cel/toolchain
export JAVA_HOME=$TC/jdk-17.0.20.1+1; export PATH=$JAVA_HOME/bin:$PATH
BT=$TC/sdk/build-tools/36.0.0; AJ=$TC/sdk/platforms/android-36/android.jar
OUT=apk-out; [ "${TEST:-0}" = 1 ] && OUT=apk-out-test
SRC=/tmp/chicas-src-$$; rm -rf $SRC; cp -r src $SRC; trap 'rm -rf $SRC' EXIT
APK="ChicasRed-$VER.apk"
if [ "${TEST:-0}" = 1 ]; then sed -i 's/static boolean TEST = false;/static boolean TEST = true;/' $SRC/com/chicasred/app/Cfg.java; APK="/tmp/ChicasRed-$VER-test-solo-emulador.apk"; fi
ASSETS=assets; if [ "${TEST:-0}" = 1 ] && [ -f /tmp/tacos.jpg ]; then ASSETS=/tmp/chicas-assets-$$; rm -rf $ASSETS; cp -r assets $ASSETS; cp /tmp/tacos.jpg $ASSETS/test.jpg; fi
rm -rf "$OUT"; mkdir -p "$OUT/cls" "$OUT/compiled" "$OUT/gen" "$OUT/dex"
"$BT/aapt2" compile --dir res -o "$OUT/compiled"
"$BT/aapt2" link -I "$AJ" --manifest AndroidManifest.xml --min-sdk-version 26 --target-sdk-version 34 \
  --version-code "$CODE" --version-name "$VER" --java "$OUT/gen" -A "$ASSETS" -o "$OUT/base.apk" "$OUT/compiled"/*.flat
javac -encoding UTF-8 --release 11 -Xlint:-options -Xlint:-deprecation -cp "$AJ" -d "$OUT/cls" $(find $SRC "$OUT/gen" -name '*.java')
"$BT/d8" --release --min-api 26 --lib "$AJ" --output "$OUT/dex" $(find "$OUT/cls" -name '*.class')
cp "$OUT/base.apk" "$OUT/unsigned.apk"
python3 -c "import zipfile,glob,os,sys; z=zipfile.ZipFile(sys.argv[1],'a',zipfile.ZIP_DEFLATED); [z.write(f,os.path.basename(f)) for f in sorted(glob.glob(sys.argv[2]+'/*.dex'))]; z.close()" "$OUT/unsigned.apk" "$OUT/dex"
"$BT/zipalign" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
"$BT/apksigner" sign --min-sdk-version 26 --ks "$HOME/.keystores/alfredo-release.jks" --ks-key-alias alfredo \
  --ks-pass "file:$HOME/.keystores/alfredo-release.pass" --out "$APK" "$OUT/aligned.apk"
rm -f "$APK.idsig"
"$BT/apksigner" verify "$APK" && echo "firma OK"
ls -la "$APK"; echo "BUILD_OK $APK"
