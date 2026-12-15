#!/bin/bash
# Chicas Red v2.7.3 — build manual sin Gradle (aapt2 + javac + d8 + zipalign + apksigner).
#
# Requisitos: JDK 17+, Android SDK con platform android-34 (o ANDROID_JAR) y build-tools.
# Uso:
#   ANDROID_HOME=$HOME/Android/Sdk ./build.sh
#   TEST=1 ANDROID_HOME=... ./build.sh        # build de emulador (Cfg.TEST=true, Snap activo)
#   KEYSTORE=mi.keystore KEY_ALIAS=... KEY_PASS=... ANDROID_HOME=... ./build.sh
# Sin KEYSTORE genera/usa build/debug.keystore (solo para instalar en tu cel, no para publicar).
# Salida: dist/chicas-red-2.7.3.apk
set -euo pipefail
cd "$(dirname "$0")"
ROOT="$PWD"; BUILD="$ROOT/build"; DIST="$ROOT/dist"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
[ -n "$SDK" ] || { echo "Falta ANDROID_HOME (ruta del Android SDK)" >&2; exit 1; }
BT="${BUILD_TOOLS:-$(ls -d "$SDK"/build-tools/* 2>/dev/null | sort -V | tail -1)}"
[ -n "$BT" ] && [ -x "$BT/aapt2" ] || { echo "No encontré build-tools en $SDK" >&2; exit 1; }
AJAR="${ANDROID_JAR:-$(ls "$SDK"/platforms/android-*/android.jar 2>/dev/null | sort -V | tail -1)}"
[ -n "$AJAR" ] && [ -f "$AJAR" ] || { echo "No encontré android.jar en $SDK/platforms" >&2; exit 1; }
for x in javac jar keytool; do command -v "$x" >/dev/null || { echo "Falta $x (JDK 17+)" >&2; exit 1; }; done

# Avatares: genera solo los que falten (placeholders si no hay AVATARS_FINAL). No pisa los tuyos.
if ls app/assets/avatars/*.jpg >/dev/null 2>&1 && [ "$(ls app/assets/avatars/*.jpg | wc -l)" -ge 12 ]; then
  echo "Avatares: ok"
else
  python3 tools/make_avatars.py
fi

rm -rf "$BUILD/gen" "$BUILD/classes" "$BUILD/dex" "$BUILD/src"
mkdir -p "$BUILD/gen" "$BUILD/classes" "$BUILD/dex" "$DIST"
cp -R app/src "$BUILD/src"
if [ "${TEST:-0}" = "1" ]; then
  perl -0pi -e 's/static boolean TEST = false;/static boolean TEST = true;/' "$BUILD/src/com/chicasred/app/Cfg.java"
  echo "Build TEST (emulador)"
fi

# Recursos + icono de respaldo solo si el repo no trae ic_launcher propio.
"$BT/aapt2" compile --dir app/res -o "$BUILD/res.zip"
RES_ZIPS=("$BUILD/res.zip")
if ! ls app/res/mipmap*/ic_launcher.* app/res/drawable*/ic_launcher.* >/dev/null 2>&1; then
  "$BT/aapt2" compile --dir extras/icon/res -o "$BUILD/res-icon.zip"
  RES_ZIPS+=("$BUILD/res-icon.zip")
  echo "Icono: usando extras/icon (no había ic_launcher en app/res)"
fi
"$BT/aapt2" link -o "$BUILD/unsigned.apk" -I "$AJAR" \
  --manifest app/AndroidManifest.xml -A app/assets --java "$BUILD/gen" \
  --min-sdk-version 26 --target-sdk-version 34 \
  --version-code 273 --version-name 2.7.3 \
  "${RES_ZIPS[@]}"

find "$BUILD/src" "$BUILD/gen" -name '*.java' > "$BUILD/sources.txt"
javac -encoding UTF-8 -classpath "$AJAR" -d "$BUILD/classes" @"$BUILD/sources.txt"
find "$BUILD/classes" -name '*.class' > "$BUILD/classes.txt"
"$BT/d8" --lib "$AJAR" --min-api 26 --output "$BUILD/dex" @"$BUILD/classes.txt"
jar --update --file "$BUILD/unsigned.apk" -C "$BUILD/dex" classes.dex
"$BT/zipalign" -f 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"

KS="${KEYSTORE:-$BUILD/debug.keystore}"; ALIAS="${KEY_ALIAS:-androiddebugkey}"; PASS="${KEY_PASS:-android}"
if [ -z "${KEYSTORE:-}" ]; then
  echo "AVISO: sin KEYSTORE se firma debug. Ese APK NO actualiza una instalación firmada con tu llave ALFREDO;"
  echo "       para actualizar sin perder datos compila con KEYSTORE=<tu keystore ALFREDO> KEY_ALIAS=... KEY_PASS=..."
fi
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -storepass "$PASS" -keypass "$PASS" -alias "$ALIAS" \
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Chicas Red Debug,O=Chicas Red,C=MX" >/dev/null
  echo "Keystore debug creado en $KS"
fi
"$BT/apksigner" sign --ks "$KS" --ks-key-alias "$ALIAS" --ks-pass "pass:$PASS" --key-pass "pass:$PASS" \
  --out "$DIST/chicas-red-2.7.3.apk" "$BUILD/aligned.apk"
"$BT/apksigner" verify --verbose "$DIST/chicas-red-2.7.3.apk" | head -5
echo "OK → dist/chicas-red-2.7.3.apk"
