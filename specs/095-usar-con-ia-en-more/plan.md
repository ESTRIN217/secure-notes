# Plan 095 — Usar con la IA desde el diálogo More
Estado: implementada

## Archivos y responsabilidades
- `app/src/main/java/com/example/ui/MoreOptionsDialog.kt`: añade la sección IA y la fila «Usar con la IA»; transporta el callback hasta el editor.
- `app/src/main/java/com/example/ui/UseWithAiSheet.kt`: hoja modal con las dos opciones y el diálogo de confirmación de reemplazo del System Prompt.
- `app/src/main/java/com/example/ui/NoteEditorScreen.kt`: abre la hoja tras cerrar More, aplica el System Prompt, guarda/registra la nota como formato y eleva el estado de formatos de reuniones al ámbito de la pantalla.
- `app/src/main/java/com/example/data/ai/NoteInstructions.kt`: función pura que convierte título y contenido en texto de instrucciones.
- `app/src/main/java/com/example/data/meeting/MeetingFormatRegistration.kt`: función pura que decide la entrada de formato para una nota (reutiliza la existente, nombre de reserva e id único).
- `app/src/main/res/values*/strings.xml`: textos nuevos en los 9 locales.
- `app/src/test/java/com/example/UseWithAiTest.kt`: pruebas JVM puras.

## Funciones puras
- `noteAsInstructions(title: String, content: String): String`: cuerpo con `RichTextConverter.contentToPlainText` (sin adjuntos), recortado; antepone el título si existe; devuelve vacío si no hay nada.
- `meetingFormatEntryForNote(entries, noteId, title, fallbackName, now): MeetingFormatEntry?`: `null` si `noteId <= 0`; reutiliza la entrada con el mismo `noteId`; si no existe, crea `MeetingFormatEntry` con id `custom_<now>` (sufijo si colisiona) y nombre `title` o `fallbackName`. `now` entra como parámetro para no depender del reloj.

## Algoritmo
1. El diálogo More añade la sección «IA» con la fila «Usar con la IA».
2. Al pulsarla se cierra el diálogo (`showMoreSheet = false`) y se abre la hoja (`showUseWithAiSheet = true`) para no superponer dos ventanas modales.
3. Opción agente:
   - `prompt = noteAsInstructions(title, content)`.
   - Si está vacío: aviso y fin.
   - Si `aiViewModel.systemPrompt.value` no está vacío y difiere: guardar `pendingAgentPrompt` y mostrar confirmación; al cancelar se descarta.
   - Si se confirma o no hacía falta: `aiViewModel.setSystemPrompt(prompt)` y aviso de aplicación al siguiente mensaje.
4. Opción reuniones:
   - Si `!hasContentToSave()`: aviso y fin.
   - Añadir `MeetingTags.FORMAT` a `selectedNoteTags` si falta.
   - Guardar la nota con el camino existente (`persistNote`), que crea la fila si hace falta y devuelve el id en `onWritten`.
   - Con el id resultante, consultar `MeetingFormatStore`: si ya hay entrada con ese `noteId`, avisar; si no, calcular con la función pura, `putEntry`, actualizar `meetingFormatEntries` y avisar.
5. No se toca el formato predeterminado.

## Decisiones y alternativas
- **Cerrar More antes de abrir la hoja:** evita un `ModalBottomSheet` sobre un `Dialog` en otra ventana; mismo patrón que el chat.
- **Registrar la nota actual como formato en vez de copiarla:** las instrucciones de formato ya viven en notas (spec 080); copiar duplicaría la fuente de verdad.
- **Elevar `meetingFormatStore` y `meetingFormatEntries` al ámbito del editor:** la fila de More se pinta fuera del `Column` donde se declaraban; así el registro y el aviso de nota de formato comparten el mismo estado.
- **Convertir a texto plano en vez de Markdown para el System Prompt:** es el formato que ya usa el diálogo del chat y evita enviar marcas de formato al modelo.
- **Reutilizar `MeetingTags.FORMAT` y el aviso existente:** mantiene las notas de formato reconocibles y consistentes con los formatos creados desde la hoja de Formato.

## Estrategia de tests
- `./gradlew :app:testIndependentDebugUnitTest --tests "com.example.UseWithAiTest"`: cubre título+cuerpo, solo cuerpo, solo título, nota vacía, adjuntos ignorados y callouts incluidos como texto; y registro de formato: nota nueva, nota ya registrada, nota sin id, título vacío con reserva e id sin colisión.
- `./gradlew :app:compileIndependentDebugKotlin --rerun` para verificar recursos, imports y llamadas.

## Cobertura RF
- RF-95.1–95.2: sección y hoja modal en `MoreOptionsDialog`/`UseWithAiSheet`.
- RF-95.3–95.6: `noteAsInstructions`, confirmación y aviso en `UseWithAiSheet`/`NoteEditorScreen`.
- RF-95.7–95.10: `meetingFormatEntryForNote`, guardado con `persistNote`, etiqueta, estado compartido y avisos.
- RNF-95.1–95.5: sin dependencias, 9 locales, funciones puras probadas, `testTag` y sin logs de contenido.
