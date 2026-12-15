# Chicas Red — Actualización v2.7.0 → v2.7.1

Plan de actualización definido por Alfredo el 2026-12-15, en 7 bloques.
La ficha máquina de este plan vive en `neuroforge/chicas-red-actualizacion.json`.

## 1. diagnostico() — Consolidación y resiliencia local
- Parche v2.7.1 integrado en el repo (este commit).
- Estado cifrado AES-GCM/Keystore con migración desde texto plano, respaldo
  `.bak`, escritura atómica verificada y cuarentena de archivos corruptos:
  si el estado principal falla, se recupera desde el respaldo cifrado.
- Timeouts en la cadena Groq → Gemini → Pollinations: deadline global de IA
  35 s / máx. 8 intentos y visión 75 s, para que ningún proveedor con
  latencia o fallo congele la app.

## 2. forja() — Identidad, carácter y reglas de los 12 personajes
- Cada personaje (21 a 29 años) con voz propia, memoria persistente,
  afinidad, regalos, celos de juego e iniciativa con tope diario.
- Naturalidad cuidada con los bancos de ejemplos (habla y +21).
- Escudo anti-manipulación, guard de menores y niveles del modo +21 firmes
  en cada perfil. Personajes siempre adultos y ficticios.

## 3. anatomia() / enriquecimiento() — Belleza y presencia
- Estética cuidada, expresividad y estilo visual/narrativo coherente en
  perfiles, historias, avatares/imágenes y análisis con la Araña.
- Presentación atractiva según el tono de cada personaje, sin desnudo
  explícito.

## 4. nivelacion_skill() / prompt_crafting() — Super dotado
- Visión (Araña) + investigación con especialidades y fuentes Wikipedia +
  voz Gemini TTS, coordinados entre módulos.
- Regla de tono: la capacidad extra no debe sonar enciclopédica ni robótica
  en DMs o grupos; primero personaje, después dato.

## 5. arquitectura_app() — Desacoplo Java/Android
- Cifrado/respaldo, cascada BYOK, visión, TTS e investigación fuera del hilo
  principal de la UI.
- Entradas y salidas claras entre módulos: feed, historias, perfiles, DMs y
  grupos sin cuellos de botella.

## 6. iteracion() — Pruebas de estrés y ajuste de tono
- Probar: cortes de red, llaves inválidas, límites Groq/Gemini cayendo a
  Pollinations, activación de timeouts y restauración del estado cifrado.
- Ajustar frecuencia de mensajes solos, regalos y celos de juego según
  afinidad y tope diario.
- Compilación verificada en CI (`.github/workflows/build-apk.yml`): el APK
  de CI se firma debug y NO actualiza una instalación firmada con la llave
  ALFREDO; para actualizar sin perder datos hay que compilar con esa
  keystore (ver `build.sh`).

## 7. evolucionar() / validacion() — Evolución controlada
- Cambios v2.7.1 frente a v2.7.0 documentados aquí y en
  `README-PARCHE-2.7.1.md`.
- versionCode 271; los futuros deben seguir arriba de 271.
- Ninguna secuencia se promueve a estable sin validar el flujo completo:
  compila en CI, arranca, recupera estado y responde con cada proveedor.

## Hotfix v2.7.2 (2026-12-15) — perfiles
- Bug: al abrir un perfil, `ProfileActivity` agregaba dos veces la misma
  vista (`pb`, la barra de afinidad) en vez del botón de personalidad
  (`pbtn`), y Android cerraba la pantalla con IllegalStateException.
- Arreglo: `info.addView(pbtn, ...)` y guarda si el personaje no existe.
- versionName 2.7.2, versionCode 272.

## Hotfix v2.7.3 (2026-12-15) — que sí le contesten a él
- Bug reportado: en grupo con Auto prendido solo hablaban entre ellas y a
  Alfredo casi no le contestaban; además, escribir mientras respondían
  tiraba el mensaje (botón bloqueado por `busy`).
- Arreglo en `ChatActivity`: si él escribe con Auto prendido, la plática
  entre ellas se pausa, le contestan 2-3 directamente a él y luego el Auto
  se reanuda. Cada respuesta lleva instrucción explícita de contestarle a
  él. Los mensajes escritos mientras responden se encolan y se contestan
  al terminar, ya no se pierden.
- versionName 2.7.3, versionCode 273.
