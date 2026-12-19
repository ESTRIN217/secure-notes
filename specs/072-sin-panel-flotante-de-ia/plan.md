# Plan 072 — Sin el panel flotante de IA

## Decisiones

### D1. Se retira la superficie y todo lo que cuelga de ella

El panel, su botón, su estado, el diálogo de progreso, el efecto in-place y las APIs in-place del
ViewModel forman un único grafo: lo único que los produce es el panel. Se van juntos.

- *Alternativa descartada:* quitar solo el overlay. Dejaría `executeInPlace`, cuatro flujos y un
  diálogo que ya nadie puede disparar.

### D2. El asistente no pierde ninguna entrada

AutoAwesome sigue abriendo el asistente (chat anclado o a pantalla completa) con la nota y la
selección adjuntas (enmienda 050a). El panel anclado no depende del retirado.

### D3. `NoteEditorAiSurfaces.kt` desaparece

Sus dos composables eran el panel y el diálogo de progreso. Sin ellos el archivo queda vacío, y un
archivo vacío no se conserva.

## Archivos y responsabilidades

| Archivo | Cambio |
|---|---|
| `ui/NoteEditorScreen.kt` | Fuera estado (`showAiPanel`, `aiPromptInput`), collects y efectos in-place, overlay, diálogo y los dos parámetros de la barra. |
| `ui/FloatingEditorToolbar.kt` | Fuera `showAiPanel`/`onToggleAiPanel` de las tres firmas, el icono y la vista previa. |
| `ui/NoteEditorAiSurfaces.kt` | Se borra. |
| `ui/viewmodel/AiViewModel.kt` | Fuera `executeInPlace`, `clearInPlaceResult` y los cuatro flujos `inPlace*`. |
| `res/values*/strings.xml` | Fuera las ocho cadenas sin uso. |
| `test/.../FloatingToolbarSearchHeightTest.kt` | Fuera los dos parámetros. |
| `test/.../EditorInvariantsTest.kt` | Inventario de ficheros extraídos y presupuesto de líneas. |

## Estrategia de tests

- `:app:compileIndependentDebugKotlin`: valida las firmas de la barra y del ViewModel.
- `EditorInvariantsTest`: el inventario ya no menciona el archivo borrado y el presupuesto baja a 2523.
- `EditorAssistantPresentationTest`: el asistente no cambia.
- En dispositivo: la barra sin el botón y las dos entradas restantes funcionando.

## Cobertura

| RF | Dónde |
|---|---|
| RF-772 | D1; barra y overlay |
| RF-773 | D2; AutoAwesome y panel anclado |
| RF-774 | D1; ViewModel, cadenas y archivo borrado |
