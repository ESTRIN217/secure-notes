# Plan 080 — Anotador de reuniones

## Decisiones

- **Tipo de bloque propio** (`BlockType.MEETING`) en vez de reutilizar CALLOUT o COLLAPSIBLE: el
  bloque tiene estado, hojas y persistencia propios, y el `when` exhaustivo del editor obliga a
  tratarlo en cada superficie (exportaciones, copia, vista de lectura).
  Alternativa descartada: guardar la reunión como un bloque de texto con markup especial; se
  perdería el estado y no habría UI que lo gobierne.
- **La reunión se guarda dentro del bloque**: `meta["meeting"]` con el JSON de `MeetingNote`
  (título, fase, transcripción, resumen, formato, idioma, preferencias y tiempo). El audio
  subido, si existe, va en `content` como ruta, igual que VOICE.
  Alternativa descartada: una tabla Room nueva; el bloque ya tiene un contenedor y así viaja con
  la nota en backup y pestañas.
- **Formatos en SharedPreferences** (`MeetingFormatStore`): catálogo de fábrica + personalizados
  + predeterminado, porque es configuración global y no de una reunión.
  Alternativa descartada: guardarlos por bloque; el «predeterminado» no serviría entre notas.
- **Transcripción en vivo con `SpeechRecognizer`**: on-device cuando esté disponible
  (`createOnDeviceSpeechRecognizer`), si no el del sistema con aviso previo. Sin MediaRecorder en
  paralelo: comparten micrófono. El modelo local de voz a texto queda anotado como camino
  futuro (RF-904) y el audio subido se conserva sin fingir transcripción.
  Alternativa descartada: añadir Whisper ahora; es una dependencia y un modelo grandes que la
  petición dejó para después.
- **Resumen con la IA de la app** a través de `AiViewModel.summarizeMeeting`, no con una llamada
  directa desde la UI (constitución, principio 3).

## Archivos y responsabilidades

- `app/src/main/java/com/example/data/model/MeetingNote.kt` (nuevo): `MeetingPhase`,
  `MeetingFormat`, `MeetingNote` con codec JSON, catálogo de fábrica, máquina de estados pura,
  temporizador y prompt de resumen. Sin `android` ni `Context`.
- `app/src/main/java/com/example/data/meeting/MeetingFormatStore.kt` (nuevo): persistencia de
  formatos personalizados y predeterminado en SharedPreferences.
- `app/src/main/java/com/example/data/meeting/MeetingSpeechTranscriber.kt` (nuevo): fachada fina
  de `SpeechRecognizer` (crear on-device o del sistema, escuchar en continuo, soltar).
- `app/src/main/java/com/example/ui/meeting/MeetingNoteBlock.kt` (nuevo): bloque, estados,
  temporizador, indicador, dos pestañas del final, copia, TTS y diálogo a pantalla completa.
- `app/src/main/java/com/example/ui/meeting/MeetingSheets.kt` (nuevo): hojas de Acciones,
  Formato, Idioma y Consentimiento, y el editor de plantilla.
- `app/src/main/java/com/example/ui/viewmodel/AiViewModel.kt`: `summarizeMeeting(instrucción,
  transcripción)`.
- `app/src/main/java/com/example/ui/BlockEditor.kt`: rama MEETING, nombre visible y márgenes.
- `app/src/main/java/com/example/ui/NoteEditorScreen.kt`: cableado de resumen, TTS y borrado con
  deshacer (Snackbar), y creación de la reunion desde el menú `/`.
- `app/src/main/java/com/example/ui/SlashCommandMenu.kt`: comando nuevo.
- `app/src/main/java/com/example/ui/BlockGrouping.kt`, `DraftEmptiness.kt`,
  `NoteCardItem.kt`: trato del tipo nuevo.
- `app/src/main/java/com/example/util/RichTextConverter.kt`, `util/export/JsonExporter.kt`,
  `MarkdownAttachmentCollector.kt`, `PdfBlockRenderer.kt`, `HtmlExporter.kt`,
  `BackupAttachmentHelper.kt`: ramas de exportación y copia.
- `app/src/main/res/values*/strings.xml` (9 locales): textos nuevos.
- `app/src/test/java/com/example/MeetingNoteTest.kt` (nuevo): codec, fases, temporizador,
  formatos y prompt.

## Funciones puras

- `MeetingNote.fromJson` / `toJson`: ida y vuelta y tolerancia a JSON roto (cae a reunión vacía).
- `MeetingPhase.canStart` / `canStop` / `canProcess`: transiciones válidas.
- `formatElapsed(ms)`: `mm:ss` y `h:mm:ss`.
- `MeetingFormats.resolve(custom, defaultId)`: catálogo efectivo sin duplicados.
- `summaryPrompt(format, title, transcript)`: instrucción + transcripción.
- `MeetingNote.plainText()`: proyección para copiar y exportar.

## Algoritmo de la máquina de estados

```
IDLE --start--> RECORDING --stop--> PROCESSING --ok--> COMPLETED
  ^                 |                  |
  |                 | cancelar         | error
  +----- ERROR <----+------------------+
COMPLETED --nueva grabación--> RECORDING
PROCESSING --reintentar--> PROCESSING
```

## Interfaz

- `MeetingNoteBlock(block, onChange, onDelete, onMoveTo, onSummarize, onSpeak, onSnackbar, …)`.
- `MeetingSpeechTranscriber(context)`: `start(locale, onText, onError)`, `stop()`, `release()`.

## Estrategia de tests

- `MeetingNoteTest` (JVM puro): ida y vuelta del JSON, JSON inválido, temporizador, transiciones,
  formato predeterminado y prompt.
- `:app:compileIndependentDebugKotlin` para las superficies Android.
- En dispositivo: los cuatro estados, las hojas y el consentimiento.

## Cobertura de requisitos

| Parte | RF |
|---|---|
| Modelo y codec | RF-863, RF-870, RF-892 |
| Bloque y estados | RF-861…869, RF-896…901 |
| Hojas y acciones | RF-871…891 |
| Consentimiento | RF-875…877, RF-893…895 |
| Transcripción | RF-902…904 |
| Exportaciones y copia | RNF-431, RNF-434 |

## Enmienda 080a

- **`MeetingNote`** gana `PAUSED` (máquina de estados con PAUSE/RESUME), notas manuales,
  segmentos con tiempo y etapas de proceso derivadas (`meetingStages`), además del título
  automático y el borrado de transcripción conservando notas.
- **Formatos como notas**: `MeetingFormatStore` guarda el registro formato → nota (y el
  predeterminado); `MeetingFormatTemplates` lee las plantillas de `assets/meeting_formats/`;
  `MeetingFormatNotes` resuelve o recrea la nota al abrir; `MeetingFormatUi` transporta el
  catálogo resuelto a la pantalla. `Auto` no tiene nota ni edición. La nota de formato se
  reconoce por el registro y `NoteEditorScreen` pinta el aviso.
- **Vista expandida**: un diálogo a pantalla completa dentro de la misma nota con barra del
  editor (volver, título, fecha, acciones), selector de vista y el mismo estado del bloque.
  No crea notas.
- **Subir audio** queda detrás de `MeetingCapabilities.canTranscribeFiles` (hoy `false`).

## Enmienda 080b

- **Fuente de verdad**: la nota enlazada. El bloque incrustado guarda `linkedNoteId` y una copia
  de recuperación (`MeetingLink`, puro); el bloque dueño dentro de la nota lleva
  `meetingOwner = true` y escribe su propia reunión.
- **`MeetingNotesHost`** (`ui/meeting`): `read`, `exists`, `update` y `create`. Lo construye
  `NoteEditorScreen` con `allNotes` (descifradas) y el ViewModel; el bloque nunca toca la base.
- **`MeetingNoteContent`** (puro): encuentra el bloque dueño en la nota y actualiza solo su meta,
  conservando adjuntos y el resto de la nota.
- **`[OpenInFull]`** navega a la nota enlazada con `onNavigateToNote`; se elimina el diálogo
  `MeetingFullScreen` y su barra imitada.
- **Borrado**: si la nota desaparece, el bloque avisa y ofrece recrearla; la copia de
  recuperación evita perder lo último visto.
