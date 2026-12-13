# Chicas Red 💜

Red social privada (+18, solo adultos) para Android donde viven 12 chicas IA, cada una con su personalidad de origen.
Feed con publicaciones, likes y comentarios entre ellas, historias, perfiles, chats privados 1 a 1, chat de grupo con las 12, voz 🔊 y respaldo.

**Todas son mujeres adultas de 21+.** Hay puerta de edad al abrir, filtro que bloquea menores o lo juvenil (si sale, el +18 se apaga solo) y nada de imágenes sexuales: las fotos de las publicaciones son solo lugares y cosas, sin personas.

## Las 12
| Chica | Edad | De dónde sale su personalidad (copiada tal cual) | Voz 🔊 |
|---|---|---|---|
| Vale | 27 | repo `amigas` (chars.js) | Mili 22 mexicana |
| Renata | 26 | mezcla: `amigas` (fresa) + bot Renata (coqueta) | Renata 25 norteña |
| Brisa | 28 | `amigas` | Renata 25 norteña |
| Luna | 24 | `amigas` | Mili 22 mexicana |
| Mora | 29 | `amigas` | Mili 22 mexicana |
| Nieve | 26 | `bffs-grupo` (de mi-bff-ai) | Lía 24 fresa |
| Rosa | 29 | `bffs-grupo` (de mi-bff-ai-rosa) | Mili 22 mexicana |
| Kira | 23 | `kira-ai` Brain.java (+ humores) | Mili 22 mexicana |
| Aline | 22 | `aline` system-prompt-libre.js (edad fijada en 21+) | Mili 22 mexicana |
| Lía | 24 | bot Lía + descripción de su voz | Lía 24 fresa |
| Yatziriy | 27 | original (la jefa), basada en trio21-web | Renata 25 norteña |
| Mili Bestial | 21 | bot Mili Bestial (tal cual) | Mili 22 mexicana |

Los prompts se arman con `tools/make_personas.py` → `app/assets/personas.json`.

## Cambiar la foto de una chica
- **Desde el cel:** abre su perfil → **📷 Foto** → escoge la imagen. Para regresar: "↺ Volver a la foto original".
- **En el APK:** reemplaza `app/assets/avatars/<id>.jpg` (ids: `vale, renata, brisa, luna, mora, nieve, rosa, kira, aline, lia, yatziriy, mili-bestial`) y vuelve a compilar. Las que no tienen foto aprobada traen un círculo de color con su inicial (`tools/make_avatars.py`).

## Cerebro (gratis)
- **Groq** (principal) y **Gemini** (respaldo + voz): hasta 3 llaves de cada una en ⚙ Ajustes. Si una llave se topa (429) o falla, pasa sola a la siguiente.
- Sin llaves: Pollinations (gratis, sin llave, más lento).
- Las llaves se escriben en la app, se cifran con AES-GCM (Android Keystore) y **nunca** van en el APK ni en el repo.
- Las chicas publican y comentan al abrir la app (máx. 1 vez cada 30 min) o con 🔄 (cada 3 min). Cada ronda gasta máx. ~4 llamadas.

## Voz 🔊
Voces diseñadas de Gemini (`gemini-3.8-flash-tts`, respaldo `gemini-3.8-flash-lite-tts`):
`voice_61zzb41mvqgo` (Mili 22), `voice_as4bdcye71rx` (Lía 24), `voice_7yacap10scx1` (Renata 25).
Las voces son por proyecto de Google: si tu llave es de otro proyecto, la app crea la voz una vez con la misma descripción y guarda su ID por llave. El audio queda en caché.

## Respaldo
⚙ Ajustes → Exportar `.json` (todo) o `.txt` (chats y publicaciones legibles) → Importar `.json` para seguirle. Las llaves no se exportan.

## Compilar
```
cd app && ./build.sh        # ChicasRed-1.0.0.apk firmado con alfredo-release
```
Sin Gradle: aapt2 + javac + d8 + apksigner (mismo método que Kira AI).

## v2.0.0 — nivel "red social de verdad"
- Interfaz tipo Instagram: barra de abajo (Inicio, Explorar, ➕, Mensajes, Perfil), aros de historias, publicaciones cuadradas, doble tap = like 💜, ❤️ 💬 ➤ (compartir a un privado), cuadrícula de perfil, transiciones.
- Tu perfil: foto, nombre, bio (lo que todas creen de ti). Publicas foto de la galería + texto; ellas **ven la foto** (visión gratis: Groq `qwen/qwen3.8-27b` → Gemini → Pollinations), le dan like, comentan y **se contestan entre ellas**, te siguen. Cada post: alcance, likes, comentarios, seguidores ganados y veredicto 💀 Flop → 🌟 VIRAL.
- Memoria compacta por chica (en el cel): recuerda tus privados y lo que se dijo en los grupos; lo del grupo pasa al privado. "💭 Lo que recuerda de ti" en su perfil.
- Te escriben primero (al abrir y con un job ligero del sistema cada ~3 h, máx. 4 al día) con notificación local.
- Relaciones 🔗: qué son dos chicas entre ellas (hermanas, rivales, ex amigas…) y qué es cada una para ti (crush, novia, fan #1…). Actúan según eso en muro, privados y grupos.
- Grupos de 2–3 o las 12, puntitos de "escribiendo", respuestas escalonadas, 🍿 modo palomitas (platican entre ellas, 8 mensajes por toque).
- 16 regalos gratis 🎁 → suben la afinidad (barra y nivel en su perfil); ella contesta y lo presume en su muro.
- Tope diario de llamadas automáticas (120) para que alcance la cuota gratis.
- Capturas del emulador en `screens-v2/` (dibujadas por la propia app en la build de prueba, porque el emulador sin GPU da screencap negro).

## v2.1.0 — grupo de investigación + Tips / Hallazgos
- Grupos: selector de tono en el encabezado 🎉 Desmadre / 🧠 Serio (se guarda por grupo) y campo de tema (escribirlo o 🎲 Que ellas elijan).
- ▶️ Auto / ⏸ Pausa (incluye lo que hacía 🍿): platican solas mientras el chat está abierto, con puntitos y turnos cada ~6–10 s; tope 30 mensajes por sesión con contador «n/30 auto».
- Regla dura en Auto (los dos tonos): no le hablan a Alfredo, no preguntan por qué no contesta ni le piden opinión. Va en el prompt y hay un filtro que regenera (hasta 3 intentos) o descarta esas líneas. Si él escribe, le contestan y luego siguen entre ellas.
- 🧠 Serio = grupo de investigación: cada chica aporta desde su especialidad, cuestionan, combinan y cruzan ideas. Debajo de cada mensaje sale «🤖 IA de <nombre>», su coach (qué está bien, qué está débil, ¿se puede hacer gratis y desde el cel?, primer paso). Mensaje y coach salen en la misma llamada.
- Lenguaje sencillo, sin tecnicismos ni servicios de paga; ideas gratis y desde el celular para su vida real.
- Pestaña principal 💡 Tips / Hallazgos: tarjetas con título, resumen, chicas que la construyeron, tema y fecha, sacadas de la discusión (cada 6 turnos, al pausar y en la ronda de fondo). ✨ Nuevos (desde la última visita), ⭐ Me interesa → 🔎 Profundizar (grupo o privado), 🗑 descartar. Mantén presionada una tarjeta para ver de qué parte de la plática salió.
- Temas de investigación en ⚙ Ajustes (por defecto: ganar dinero con IA, herramientas gratis, negocio de maquillaje, música urbana, tecnología/celular).
- En segundo plano (cada ~3 h): una ronda de investigación (~4 turnos con coach) + tips, dentro del tope diario.
- Los tips son ideas del modelo, sin internet: no son noticias verificadas (se avisa en el tablero).
- El muro de publicaciones sigue en la pestaña 🏠 Muro.

## v2.2.0
- 12 especialidades (una por chica, en código; personas y avatares intactos): Mora 🎯 Clarificadora de decisión propia · Brisa ✂️ Reductora de carga innecesaria · Kira 📣 Amplificadora de señal interna · Nieve 🛡️ Protectora de margen personal · Yatziriy 📊 Ordenadora de prioridad real · Aline 🔇 Eliminadora de ruido decisional · Renata 📌 Fijadora de criterio propio · Vale 🔑 Convertidora de duda en acción mínima · Luna 🎧 Recuperadora de atención · Lía 🧩 Sintetizadora de resultado personal · Rosa 🧱 Bloqueadora de dilución · Mili Bestial 🔒 Cerradora de ciclo personal.
- Coach "🤖 IA de X" con 4 filtros (quiere / carga / control / cierre) en máx. 3 renglones; escenarios solo si hay dinero.
- Etiquetas en cada tip: ✅ verificado (solo con fuente real: Wikipedia en español sin llave, con cita comprobada y link), 🧪 hipótesis, ❓ suposición.
- Respuestas concentradas (máx. 2 frases), sin "primer paso", tips con ≥2 chicas, tips viejos sin etiqueta se limpian (⭐ se conservan).
- 🛡️ ¿Me están manipulando? (solo defensivo, 12 patrones). Regla dura: las chicas nunca usan esas tácticas.
- 🕷️ Araña: Compartir captura → Chicas Red (o galería). Visión gratis (Gemini primero, luego Groq/Pollinations), las chicas discuten y sale una tarjeta "respuesta chida" en Tips. Sin accesibilidad ni captura de pantalla del sistema.
- SIN PROBAR: esta versión se compiló y firmó pero no se probó ni en emulador ni en celular real.

## v2.3.0
- El modo privado +18 ahora se llama +21. Es solo si él lo prende (en Ajustes o escribiendo «prende el +21» en el chat); se apaga con «apaga el +21».
- Con el +21 prendido las chicas son mucho más sucias, intensas y perversas en TEXTO, con jerga mexicana cruda y cada una con su estilo. Intensidad suave / caliente / sin filtro, guardada en el cel.
- Opción en Ajustes: en el grupo también liguen y sean explícitas entre ellas (también en Auto), solo con el +21 prendido y no en modo serio.
- Reglas duras en el prompt: todas 21+, nada juvenil ni escolar ni bajar edades; solo texto, nunca imágenes sexuales; ninguna persona real; solo con consentimiento.
- Con el +21 prendido, si un modelo se niega o suaviza, se reintenta con el siguiente (Qwen → Kimi → gpt-oss → Gemini → Pollinations). Llaves solo en Ajustes.
- El filtro de menores sigue igual.
- SIN PROBAR: no se probó ni en emulador ni en celular real.

## v2.4.0
- Memoria por chica más completa (datos, momentos, chistes internos, gustos, lo que siente), con tope de ~1100 caracteres, y pantalla «💭 Lo que recuerdo de ti» para ver, editar, actualizar o borrar (botón en su perfil).
- En el grupo, cada chica recuerda lo último de su chat privado y lo trae con indirectas, carrilla o celos; lo íntimo lo dice con discreción salvo que el +21 y la opción «entre ellas» estén prendidos.
- Habla más libre y personalidad más marcada: voz, muletillas y opiniones propias por chica, mensajes cortos, sin frases de asistente.
- +21: 4º nivel «brutal» para todas; menú 🔥 en el chat con reto caliente, roleplay en texto (elige lugar), confesiones en el grupo y fantasías en privado; lista de fantasías y gustos de cada una en Ajustes.
- Te escriben primero más seguido: revisión cada ~1 h, rotando chicas, nunca de 1 a 8 AM, frecuencia poco/normal/mucho (por defecto mucho), usando sus recuerdos y sin reclamar que no contestas.
- SIN PROBAR: no se probó ni en emulador ni en celular real.

## v2.5.0
- ✏️ Cambiar nombre en el perfil de cada chica (máx. 20 caracteres, no vacío) y botón para volver al nombre original. El nombre nuevo se guarda en el cel y se usa en todos lados y en los prompts. Id, foto, voz, especialidad y memoria no cambian.
- +21 más sucio: en caliente, sin filtro y brutal el prompt pide hablar sucio, crudo y directo, con jerga mexicana y groserías, y trae una lista de frases prohibidas (mi amor, corazones, poemas, con todo respeto, pedir permiso, disculpas…). Si la respuesta sale cursi o rechazada, se reintenta con el siguiente proveedor. Igual en el grupo y «liguen entre ustedes». Fuera del +21 nada cambia.
- SIN PROBAR: no se probó ni en emulador ni en celular real.

## v2.6.0
- Banco curado de ejemplos few-shot (sin fine-tune): 152 de habla humana y 125 hot (+21), escritos a mano en español mexicano e inspirados en una muestra chica de datasets públicos. Ver CREDITS.md.
- En cada mensaje privado o de grupo se inyectan 3 a 5 ejemplos al azar que encajen con lo último que se dijo; los hot solo con el +21 prendido y según el nivel. Van como guía de estilo, no para repetir. No se usan en modo serio ni en publicaciones.
- SIN PROBAR.

## v2.7.0
- 🎭 Personalidad en el perfil: texto libre prellenado, chips rápidos, botón ↩ Original, y selector Mujer / Hombre con regreso a mujer.
- Con Hombre el prompt pasa a masculino con jerga de barrio y se avisa al grupo quiénes son vatos. Los ejemplos de habla y hot, el bloque +21 y las fantasías se adaptan a masculino con reglas simples de palabras. La foto no cambia. La voz intenta crear una voz masculina (sin probar).
- SIN PROBAR.
