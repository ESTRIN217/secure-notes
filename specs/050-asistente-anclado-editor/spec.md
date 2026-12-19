# Spec 050 — Asistente de IA anclado al editor en tablet/PC

Estado: **implementada y verificada** (2026-12-01; compila; test puro verde; verificación visual usuario; `EditorInvariantsTest` presupuesto-líneas rojo preexistente en HEAD)

## Contexto y objetivo

La spec 046 hace el **asistente de IA** (`AiChatScreen`) adaptativo **a pantalla completa**. El
editor de notas (`NoteEditorScreen`) tiene, en su barra, un botón **«asistente IA»** (icono
`AutoAwesome`) que, hoy, **navega a pantalla completa** a ese asistente; con **texto seleccionado**
no abre el asistente, sino una **hoja modal** (`NoteEditorAiContextSheet`) con dos acciones
*in-place* (resumir / corregir).

En **tablet y PC** (ventana **≥600 dp**, Media+ según la 046) el usuario prefiere **no salir del
editor**: pulsar ese botón debe abrir el **mismo asistente en modo compacto** en un **panel
anclado a la derecha**, **al lado** del editor (docked), sin ocultar la nota ni navegar, y cerrarlo
con un control propio. **En móvil (<600 dp) no cambia nada.** Es un cambio solo de **presentación**
de una entrada existente; no cambia envío, generación, modelos, herramientas ni adjuntos, y no toca
el otro botón «panel IA» (`NoteEditorAiPanel`).

Se **enmienda** la 046 **solo** para este punto de entrada desde el editor; la 046 sigue vigente
para el asistente a pantalla completa y para `Screen.AiChatStandalone`.

## Usuarios

- Usuario de tablet que quiere conversar con el asistente sin perder de vista la nota.
- Usuario de PC/ventana ancha que quiere un panel lateral compacto y seguir editando.
- Usuario de móvil: sin cambios.

## Historias de usuario

- HU-1. Como usuario de tablet/PC, quiero que el botón «asistente IA» abra el asistente compacto
  anclado a la derecha, para no salir del editor ni perder la nota.
- HU-2. Como usuario de tablet/PC, quiero pasar texto seleccionado al asistente anclado, para
  operar sobre lo seleccionado sin hoja modal.
- HU-3. Como usuario de tablet/PC, quiero cerrar el panel sin cerrar ni modificar la nota, y sin
  perder la conversación ni el borrador.
- HU-4. Como usuario de móvil, quiero que todo siga igual que hoy.

## Definiciones

- **Compacto**: `ChatWindowLayout.COMPACT` (spec 046); sin rail de historial ni destino Modelos.
- **Anclado / docked**: panel que **reserva espacio** a la derecha del editor (no tapa el contenido
  ni navega); ancho fijo.
- **Ventana del editor**: ancho útil de `NoteEditorScreen`, no clase física del dispositivo.
- **Umbral tablet/PC**: `isLargeScreenWidth` ≥600 dp (Media+ 046).

## Requisitos funcionales

- RF-405: CUANDO el usuario pulsa «asistente IA» (`onOpenAi`) en el editor MIENTRAS la ventana del
  editor es **Media o mayor (≥600 dp)**, EL SISTEMA abre el asistente en **modo compacto anclado a
  la derecha**, **sin** navegar a `Screen.AiChat` a pantalla completa, manteniendo el editor visible
  y usable.
- RF-406: MIENTRAS la ventana del editor es **Compacta (<600 dp)**, EL SISTEMA conserva el
  comportamiento actual: sin selección → navegación a `Screen.AiChat`; con selección →
  `NoteEditorAiContextSheet`. **RNF**: nada de lo de móvil cambia.
- RF-407: CUANDO se abre el asistente anclado **sin selección**, EL SISTEMA adjunta la nota
  (`attachNoteAsAttachment(noteId, title, content)`) como en el caso fullscreen.
- RF-408: CUANDO se abre el asistente anclado **con texto seleccionado**, EL SISTEMA pasa la
  selección como contexto (`selectedText`) y adjunta la nota; **no** muestra `NoteEditorAiContextSheet`.
- RF-409: EL SISTEMA renderiza el asistente anclado en **modo Compacto** (`ChatWindowLayout.COMPACT`,
  sin `shouldShowAssistantRail`, sin destino Modelos) **independientemente del ancho total de la
  ventana**; el panel tiene **ancho fijo**.
- RF-410: EL SISTEMA ofrece un control para **cerrar** el asistente anclado (**✕**, `R.string.close`)
  que **no** cierra ni modifica la nota; cerrar **no** borra la conversación ni el borrador.
- RF-411: MIENTRAS el asistente anclado está visible, EL SISTEMA mantiene vivo el modelo de IA
  (`onAiSurfaceOpened`) y lo libera al cerrarlo (`onAiSurfaceClosed`), igual que `Screen.AiChat`.
- RF-412: CUANDO el usuario inserta texto desde el asistente anclado, EL SISTEMA inserta en el
  editor (`requestInsert` → inserción existente) **sin salir** del editor; **no** cierra el panel.
- RF-413: CUANDO la ventana pasa de Media+ a **Compacta** con el panel abierto, EL SISTEMA cierra el
  panel anclado **sin perder** conversación, borrador ni selección (paridad 046 RF-365/RF-366); al
  volver a Media+ no reabre automáticamente.
- RF-414: EL SISTEMA **no** cambia el botón «panel IA» (`onToggleAiPanel` / `NoteEditorAiPanel`) ni
  la navegación fullscreen a `Screen.AiChat` por **otras** vías; el destino «chat» de
  `NoteEditorAiPanel` sigue navegando a pantalla completa.
- RF-415: CUANDO el usuario pulsa de nuevo «asistente IA» con el panel anclado abierto, EL SISTEMA
  no abre un segundo panel; mantiene el anclado (actualizando selección/adjunto como en RF-407/408).

## Requisitos no funcionales

- RNF-240: La **decisión de presentación** es **función pura** sin `android` ni Compose, con test
  **sin Robolectric**.
- RNF-241: **Sin dependencias nuevas**; ancho fijo del panel como constante.
- RNF-242: **Sin strings nuevos**: se reutiliza `R.string.ai_assistant`, `R.string.asistente_ia` y
  `R.string.close`. Si se añadiera alguno, debe estar en **los 9 locales**.
- RNF-243: `@Composable` solo pinta y lanza eventos; la decisión vive fuera; **funciones ≤20 líneas**;
  identificadores en inglés, comentarios en español; **0 accesos a DAO/`CipherService`** desde UI.
- RNF-244: Conservación de estado al redimensionar (RF-413); conversación en `AiViewModel`
  (singleton del host); `AiSurfaceLifecycle` reutilizable.

## Casos límite

- Ventana justo 599/600 dp: por debajo fullscreen/conducta actual; por encima panel anclado.
- Con selección en tablet/PC: no hoja modal; selección como contexto.
- Panel abierto y ventana reducida a Compacta: se cierra sin perder estado.
- `NoteEditorAiPanel` (otro botón) ya abierto: independiente del panel anclado.
- Inserción mientras el panel anclado está abierto: no cierra el panel.
- `noteId == 0` / nota nueva vacía: mismo tratamiento que el asistente fullscreen actual.

## Fuera de alcance

- Cambiar `NoteEditorAiPanel`, `NoteEditorAiContextSheet`, `NoteEditorAiProgressDialog`.
- `Screen.AiChat`, `Screen.AiChatStandalone`, `Screen.AiChatSession`, `ChatHistory`, `ChatSearch`.
- Ancho arrastrable, persistir ancho/estado, panel a la izquierda, modo expandido.
- Cambiar envío, streaming, modelos, herramientas, adjuntos, `AiViewModel`.
- Móvil <600 dp.
- **Destinos secundarios** del chat embebido (`onNavigateToChatSearch`, `onNavigateToMain`,
  `onNavigateToSettings`): se cablean de forma mínima sin romper el editor; ver `plan.md`.

## Criterios de finalización

- `editorAssistantPresentation` (nombre orientativo) pura + test rojo→verde; ≥600 dp + selección
  → `DOCKED_PANEL`.
- `AiChatScreen` embebida `forceCompact` → `COMPACT`, sin rail.
- `AiSurfaceLifecycle` reutilizable; `AiViewModel` vivo mientras el panel está visible.
- Editor + panel anclado a la derecha, ancho fijo, **no** navegación fullscreen para este botón en
  tablet/PC; móvil intacto.
- Sin strings nuevos (o ×9 locales); `MEMORY.md`; `./gradlew test` en verde **cuando el usuario lo
  autorice** (en esta entrega **no se ejecutan builds**).

## Dudas abiertas

- [RESUELTA] Umbral tablet/PC: **600 dp**.
- [RESUELTA] Lado: **derecha**; ancho fijo.
- [RESUELTA] Cerrar: **✕**; sin perder conversación/borrador.
- [RESUELTA] Con selección en tablet/PC: **asistente anclado con selección**, no hoja.
- [RESUELTA] RF-413 al bajar a Compacto: **cerrar sin perder estado**.
- [DECISIÓN DE PLAN] Destinos secundarios del embebido: `onNavigateToSettings` se cablea si hay
  navegación disponible; `onNavigateToChatSearch`/`onNavigateToMain` no rompen el editor (no-op o
  cerrar panel). Ver `plan.md`.

### Enmienda 050a — la selección viaja como adjunto (2026-12-18)

Revisa RF-406, RF-407 y RF-408: la selección deja de cambiar la superficie y pasa a ser un
adjunto del chat, junto a la nota.

- RF-765. CUANDO se abre el asistente desde el editor, EL SISTEMA adjunta la nota y, si hay texto seleccionado, también la selección.
- RF-766. CUANDO se abre el asistente sin selección, EL SISTEMA adjunta solo la nota.
- RF-767. EL SISTEMA abre el chat del asistente en móvil aunque haya selección, sin la hoja de acciones rápidas.
- RF-768. EL SISTEMA nombra el adjunto de la selección y sustituye los adjuntos automáticos anteriores de la misma nota, sin tocar los manuales.
- RNF-406. La lista de adjuntos de contexto es una función pura con pruebas en JVM.
