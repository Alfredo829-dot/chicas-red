# Chicas Red v2.7.1 — parche

Base: v2.7.0 (commit 19c2784), código tal como vino en `chicas-red-v2.7-codigo-completo.txt`.

## Qué cambia

1. **Estado cifrado y a prueba de corrupción** (`Store.java`, `Prefs.java`)
   - `estado.json` ahora se guarda cifrado con AES-GCM + Android Keystore (prefijo `CR1:`), igual que las llaves.
   - Migración automática: si existe el `estado.json` en texto plano de v2.7.0, se lee y se reescribe cifrado en el primer arranque. No se pierde nada.
   - Escritura atómica verificada: `.tmp` + `fsync` + `renameTo()` comprobado (con copia de respaldo si el rename falla).
   - Respaldo `estado.json.bak` en cada guardado. Si el principal se corrompe, se restaura el `.bak`.
   - Si ambos fallan, se apartan como `estado-corrupto-<fecha>.json` en vez de sobrescribirlos con un estado vacío.
   - Arreglo extra: `Store.replace()` (importar respaldo) ya inicializa el archivo antes de guardar.
   - Ojo: exportar respaldo sigue saliendo en JSON legible (es para ti) y las fotos de `files/photos/` siguen como archivos normales en el almacenamiento privado de la app.

2. **La IA ya no se cuelga minutos** (`Ai.java`, `Cfg.java`)
   - Deadline global de 35 s por respuesta y máximo 8 intentos llave×modelo (antes: hasta 15 intentos secuenciales de 30-45 s).
   - Cada intento usa solo el tiempo que queda del deadline.
   - Visión con deadline global de 75 s (antes cada proveedor podía tardar 45-50 s por intento).
   - Si en modo +21 todos los modelos responden suave, se entrega la primera respuesta suave guardada (igual que antes).
   - Constantes muertas `DM_FIRST_PER_DAY`/`DM_FIRST_GAP` eliminadas de `Cfg` (la frecuencia real vive en `Engine.dmCap/dmGap`).

3. **Build reproducible** (`build.sh`, `tools/`, `extras/icon/`)
   - `build.sh` nuevo: aapt2 + javac + d8 + zipalign + apksigner, sin Gradle. `TEST=1` para build de emulador.
   - Icono adaptativo de respaldo en `extras/icon/`; solo se usa si `app/res` no trae `ic_launcher` propio.
   - `tools/make_avatars.py` ya no sobrescribe avatares existentes (solo genera los que faltan; `--force` para rehacer). `AVATARS_FINAL` apunta a tus fotos aprobadas.
   - `tools/desc.sh`, `snap.sh`, `ui.sh` ya no traen rutas duras: usan `ADB`, `ADB_DEVICE` y `SNAP_DIR`.
   - `tools/make_personas.py` usa `CHICAS_WORKSPACE` y `BOT_DATA` en vez de rutas fijas.

## Cómo aplicar

Opción A (recomendada): en tu repo, aplica el diff:
`git apply chicas-red-v2.7.1.patch`

Opción B: copia encima solo estos archivos del zip:
- `app/src/com/chicasred/app/Cfg.java`
- `app/src/com/chicasred/app/Prefs.java`
- `app/src/com/chicasred/app/Store.java`
- `app/src/com/chicasred/app/Ai.java`
- `build.sh`, `tools/*`, `extras/icon/**`

No copies `app/assets/avatars/` de ningún placeholder encima de tus fotos aprobadas.

## Cómo compilar

```bash
ANDROID_HOME=$HOME/Android/Sdk ./build.sh
# emulador: TEST=1 ANDROID_HOME=$HOME/Android/Sdk ./build.sh
```

Salida: `dist/chicas-red-2.7.1.apk` (minSdk 26, targetSdk 34, versionCode 271).
Sin `KEYSTORE` firma con keystore debug generado en `build/` — sirve para instalación limpia de prueba, pero **no actualiza** tu instalación actual: los APK 1.0.0 y 2.6.0 están firmados con el mismo certificado ALFREDO (SHA-256 `27:1C:64:AF:…:48:FE`), y Android solo acepta actualización con la misma llave. Para actualizar sin perder datos: `KEYSTORE=<tu keystore> KEY_ALIAS=<alias> KEY_PASS=<pass> ./build.sh`. No desinstales para meter un APK debug: perderías el estado local.
- `app/assets/CREDITS.md` recuperado del APK 2.6.0 (no venía en el txt de código completo).

## Verificación hecha al armar el parche

- Diff revisado archivo por archivo contra v2.7.0.
- JSON de assets válidos (152 + 125 ejemplos, 12 personas); scripts shell con `bash -n`; Python con `py_compile`; los 36 archivos Java pasan parseo sintáctico (javalang). `make_avatars.py` probado: genera 12 placeholders y en la segunda corrida no toca ninguno.
- Sin JDK/Android SDK en la máquina donde se armó el parche: **la compilación del APK queda por verificar en tu entorno** con `./build.sh`.
