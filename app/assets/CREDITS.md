# Créditos y fuentes de los ejemplos (v2.6.0)

Los bancos `app/assets/habla_bank.json` (152 ejemplos) y `app/assets/hot_bank.json` (125 ejemplos, solo +21) son **patrones escritos a mano** en español mexicano informal.
**No se copió ni se redistribuye ningún texto de los datasets**: solo se revisó una muestra chica (streaming / primeros KB) para ver ritmo, estructura y tono, y todo se reescribió desde cero.
No se hizo fine-tune: los ejemplos se inyectan como guía de estilo en el prompt.

| Fuente (Hugging Face) | Licencia | Uso |
|---|---|---|
| awsaf49/persona-chat (Persona-Chat; en-es-personachat no estuvo accesible: 401) | MIT | inspiración de habla humana (muestra de 100 filas) |
| ConvLab/dailydialog (DailyDialog) | CC BY-NC-SA 4.0 | inspiración de ritmo y emociones (100 filas) |
| shahules786/OA-cornell-movies-dialog (Cornell Movie Dialogs) | sin licencia declarada en HF | inspiración de humor y coqueteo corto (100 filas) |
| mariagrandury/SpanishCasualChat | Apache-2.0 | inspiración de charla casual en español (100 filas) |
| devesh75/NSFW-Roleplay-Conversations | CC BY 4.0 | inspiración de estructura de roleplay adulto (muestra, filtrada) |
| Eikovo/NSFW_roleplay_annotated | CC BY-NC 4.0 | inspiración de estructura (muestra de ~400 KB, filtrada) |
| openerotica/long-roleplay-v0.1 | Apache-2.0 | muestra revisada; ningún fragmento pasó el filtro de longitud, no aportó |

**Descartadas a propósito:**
- PygmalionAI/PIPPA: se sabe que trae contenido con menores.
- Ghosid/natasha: el dataset solo tiene README (sin datos) y su personaje es de 19 años, menor de 21.

**Filtro aplicado a las muestras hot:** se descartó todo lo que mencionara o insinuara menores o lo juvenil (edades menores a 21, escuela, colegio, prepa, secundaria, teen, loli, petite girl, little, young girl, uniformes), familia o incesto, y lo no consensuado o violento; ante duda, se descarta. Los ejemplos finales se pasaron otra vez por el mismo filtro.
