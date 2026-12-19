# Tareas — Spec 050

Orden de dependencia. **No se ejecutan builds en esta entrega** (usuario lo autoriza aparte).
Tests primero (rojo→verde). Cada tarea verificable.

- [x] **T1. Spec aprobada.** `specs/050-asistente-anclado-editor/spec.md`.
  - Hecho cuando: existe y aprobada.
- [x] **T2. `EditorAssistantPresentation` + test.** `com.example.ui.chat`.
  - `enum`, `editorAssistantPresentation`, `DOCKED_ASSISTANT_WIDTH_DP`, `selectedRangeText`.
  - `EditorAssistantPresentationTest` (rojo→verde, sin Robolectric). RF-405…408, RF-413, RNF-240.
  - Hecho cuando: tabla + bordes 599/600 + `selectedRangeText`; *(no ejecutado: no builds)*.
- [x] **T3. `AiChatScreen.forceCompact`.** `forceCompact=false`; `isLargeScreen=false`; `COMPACT`.
  - RF-409, RF-414. Hecho cuando: sin rail embebida; call sites actuales sin cambio.
- [x] **T4. `AiSurfaceLifecycle` público.** `AiSurfaceLifecycle(aiViewModel)`; `Screen` delega.
  - RF-411. Hecho cuando: `Screen.AiChat*` siguen funcionando.
- [x] **T5. `NoteEditorDockedAiPanel`.** header + ✕ + `AiChatScreen(forceCompact=true)`.
  - RF-405, RF-410, RF-412; `onClose`, `onInsert=requestInsert`. Sin strings nuevos (RNF-242).
- [x] **T6. `NoteEditorScreen`.** `chatHistoryViewModel`; `showDockedAssistant`; `openAiAssistant()`
  (×2 call sites); `DOCKED_PANEL` vs `CONTEXT_SHEET` vs `FULLSCREEN_NAV`; `padding(end=…)` +
  `align(CenterEnd)`; `selectedText`; `LaunchedEffect(isLargeScreen)` (RF-413); `AiSurfaceLifecycle`.
  - RF-405…415, RF-414. Hecho cuando: móvil intacto; tablet anclado.
- [x] **T7. Threading `chatHistoryViewModel`.** `Screen.NoteEditor`→`NoteEditorTabsHost`→`NoteEditorScreen`.
- [x] **T8. `MEMORY.md`.** spec 050 + decisiones. 

**Ejecutado (autorizado):** `:app:compileIndependentDebugKotlin` ✅; `:app:testIndependentDebugUnitTest --tests com.example.ui.chat.EditorAssistantPresentationTest` ✅; `--tests "*Invariant*"` 126/127 ✅ salvo **`EditorInvariantsTest` `el editor no supera su presupuesto de lineas`** que **ya está rojo en HEAD limpio** (2472 > `MAX_LINEAS=2283`; no es regresión; esta spec añade +32 líneas en `NoteEditorScreen.kt`). `Modifier.align`→`Box` anidado. **No** se añaden strings; `ChatWindowLayoutTest` reutilizado. Suite completa **no** ejecutada (este host aarch64 aborta `GreetingScreenshotTest`; CI x86_64).

**Cerrada**: spec verificada por el usuario. Panel hermano del `Scaffold`, `DockedAiPanelHeader` visible + `statusBarsPadding`, `TopAppBar` interna oculta en `forceCompact`, botones historial/compartir/cerrar; `AiChatScreen` `forceCompact`. Compila ✅. `EditorInvariantsTest` presupuesto-líneas rojo **preexistente** en HEAD (no regresión).

## Enmienda 050a

- [x] **T16. La presentación depende solo del ancho.** RF-767
  - Hecho cuando: `EditorAssistantPresentationTest` espera navegación en móvil con y sin selección.

- [x] **T17. La selección se adjunta con la nota.** RF-765, RF-766, RF-768, RNF-406
  - Hecho cuando: la lista pura conserva lo manual, sustituye lo automático y añade la selección solo si hay texto, con pruebas en JVM.

- [x] **T18. La hoja de contexto se retira.** RF-767
  - Hecho cuando: `NoteEditorAiContextSheet` no tiene llamadores ni queda declarada.
