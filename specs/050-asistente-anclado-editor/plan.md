# Plan — Spec 050 (asistente anclado en tablet/PC)

Cubre RF-405…RF-415 / RNF-240…RNF-244. Sin dependencias nuevas. Sin strings nuevos.

## Archivos y responsabilidades

**Nuevos**
- `app/src/main/java/com/example/ui/chat/EditorAssistantPresentation.kt` — enum + función pura +
  constante de ancho. `com.example.ui.chat`.
- `app/src/test/java/com/example/ui/chat/EditorAssistantPresentationTest.kt` — JVM puro, JUnit6.
- `app/src/main/java/com/example/ui/AiSurfaceLifecycle.kt` — composable reutilizable
  (`AiSurfaceLifecycle(aiViewModel)`); `com.example.ui`.
- `app/src/main/java/com/example/ui/NoteEditorDockedAiPanel.kt` — `NoteEditorDockedAiPanel`, pinta
  header (título `R.string.ai_assistant` + **✕** `R.string.close`) + `AiChatScreen(forceCompact=true)`;
  `com.example.ui`. Aplica `AiSurfaceLifecycle`.

**Modificados**
- `app/.../ui/chat/EditorAssistantPresentation.kt` (nuevo).
- `app/.../ui/AiChatScreen.kt` — `forceCompact: Boolean = false`; `isLargeScreen=false`,
  `chatLayout=COMPACT`; import `ChatWindowLayout`.
- `app/.../ui/Screen.kt` — `Screen.NoteEditor` pasa `chatHistoryViewModel`; `AiChat`/`AiChatSession`/
  `AiChatStandalone` usan `AiSurfaceLifecycle(context.aiViewModel)`; **quitar** `private fun
  AiSurfaceLifecycle(context)`.
- `app/.../ui/NoteEditorScreen.kt` — `chatHistoryViewModel` param; `showDockedAssistant`;
  `openAiAssistant()`; **panel anclado a la derecha** (`Modifier.align(CenterEnd)`, ancho fijo) +
  `padding(end=…)` del editor; `LaunchedEffect(isLargeScreen)` cierre RF-413; `onInsert=requestInsert`.
- `app/.../ui/NoteEditorTabsHost.kt` — `chatHistoryViewModel` param → `TabContent` → `NoteEditorScreen`.

## Funciones puras (con tests, sin Robolectric)

```kotlin
enum class EditorAssistantPresentation { FULLSCREEN_NAV, DOCKED_PANEL, CONTEXT_SHEET }

fun editorAssistantPresentation(isLargeScreen: Boolean, hasSelection: Boolean): EditorAssistantPresentation =
    when {
        isLargeScreen -> EditorAssistantPresentation.DOCKED_PANEL   // tablet/PC; selección adjunta
        hasSelection -> EditorAssistantPresentation.CONTEXT_SHEET   // móvil + selección (hoy)
        else -> EditorAssistantPresentation.FULLSCREEN_NAV          // móvil sin selección (hoy)
    }

const val DOCKED_ASSISTANT_WIDTH_DP: Int = 380
```

- `isLargeScreen` reutiliza `isLargeScreenWidth(screenWidthDp)` (≥600 dp). Bordes 599/600 testados.
- Reutiliza `chatLayoutMode`, `shouldShowAssistantRail`, `ChatWindowLayout` (046); **no** se
  reimplementan. `forceCompact` fuerza `COMPACT`.
- Extracción de selección pura (reutiliza el patrón actual `substring(start,end)` con `coerceIn`):
```kotlin
fun selectedRangeText(text: String, start: Int, end: Int): String
```
  test: selección vacía→"", límites fuera de rango→clamp, invertida→"".

**Algoritmo `onOpenAi`** (lambda ×2 → `openAiAssistant()`):
```kotlin
val hasSel = activeSelection.first != activeSelection.last
aiSelectionStart = activeSelection.first; aiSelectionEnd = activeSelection.last
when (editorAssistantPresentation(isLargeScreen, hasSel)) {
    DOCKED_PANEL -> { aiViewModel.attachNoteAsAttachment(noteId, title, content); showDockedAssistant = true }
    CONTEXT_SHEET -> showAiContextSheet = true
    FULLSCREEN_NAV -> { aiViewModel.attachNoteAsAttachment(noteId, title, content); onNavigateToAiChat(noteId) }
}
```

## Interfaz

- `AiChatScreen(..., forceCompact: Boolean = false)`. Sin romper call sites actuales.
- `NoteEditorScreen(..., chatHistoryViewModel: ChatHistoryViewModel, ...)`.
- `NoteEditorTabsHost(..., chatHistoryViewModel: ChatHistoryViewModel, ...)`.
- `NoteEditorDockedAiPanel(...)`: `noteId`, `selectedText`, `aiViewModel`, `chatHistoryViewModel`,
  `onClose`, `onInsert`.
- `AiSurfaceLifecycle(aiViewModel: AiViewModel)`.

## Decisiones justificadas (alternativa descartada)

1. **Reusar `AiChatScreen`, no crear asistente compacto nuevo.** Evita duplicar chat/streaming/
   modelos; `forceCompact` fuerza Compacto. *Descartado:* componente reducido propio (perdería
   capacidad).
2. **Docked como `Modifier.align(CenterEnd)` + `padding(end=…)`, no `Scaffold`+`Row`.** Reserva
   espacio sin reestructurar las ~2500 líneas ni romper overlays Nivel1/2/3. *Descartado:* `Row`
   exterior (braces/overlays, sin poder compilar aquí).
3. **`forceCompact` en vez de medir `BoxWithConstraints`.** Mínimo, sin restructurar `AiChatScreen`;
   fullscreen intacto. *Descartado:* cambiar `screenWidthDp`→ancho propio (riesgo sin compilar).
   RF-409 satisfecho porque `forceCompact` ignora el ancho total. *Pendiente:* medir ancho propio en
   una pasada futura con build.
4. **`AiSurfaceLifecycle` público.** Reutilizar el mismo patrón; `Screen.AiChat` delega.
5. **Inserción sin navegar.** `requestInsert`; editor ya consume `pendingAiInsert`. *Descartado:*
   `onNavigateBack`.
6. **Cerrar en Compacto (RF-413).** `LaunchedEffect(isLargeScreen){ if(!isLargeScreen)
   showDockedAssistant=false }`; `AiViewModel` (singleton) conserva conversación.
7. **Sin strings nuevos.** `ai_assistant`, `asistente_ia`, `close`. (Si se añade → ×9 locales.)
8. **`onNavigateToChatSearch`/`onNavigateToMain` no-op; `onNavigateToSettings` mínimo.** No romper
   editor; spec no exige. `onBack=onClose`; `onInsert`. BackHandler interno → `onClose`.
9. **Otro botón `onToggleAiPanel` intacto.** RF-414.
10. **`sessionId=0`, `fullContent=""`, `noteId=noteId`.** Paridad `Screen.AiChat`; nota por adjunto.

## Estrategia de tests (`./gradlew test`, **no ejecutado en esta entrega**)

- **Rojo→verde:** `EditorAssistantPresentationTest` (nuevo): tabla `isLargeScreen×hasSelection`;
  borde `isLargeScreenWidth(599/600)`; `selectedRangeText`. `ChatWindowLayoutTest` sin cambios;
  `forceCompact→COMPACT` cubierto por reutilizar `chatLayoutMode`.
- Puros JUnit6; sin Robolectric para las decisiones. `compileKotlin` + tests **al autorizar**.
- No se añaden tests instrumentados. Invariantes de `:app` existentes no deben romperse.

## Verificación pendiente (usuario autoriza build)

`./gradlew :app:compileIndependentDebugKotlin` + `:app:testIndependentDebugUnitTest` (este host
aarch64 aborta la suite completa; CI x86_64). Confirmar con `grep` RF-405…415 libre.

### Enmienda 050a

- `editorAssistantPresentation(isLargeScreen)` vuelve a depender solo del ancho: ≥600 dp anclado,
  menos navegación. La hoja `NoteEditorAiContextSheet` queda sin llamadores y se retira.
- `editorContextAttachments` construye la lista: conserva los adjuntos manuales, sustituye
  `note:<id>` y `note:<id>:selection`, añade la nota y la selección si no está vacía.
- La selección se lee de `activeSegments()` para que valga también dentro de una celda de tabla.
