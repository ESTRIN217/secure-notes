# Tareas 078 — Atajos Markdown al escribir

- [x] **T1. Extender la decisión de edición con el rango insertado.** RF-839…848, RNF-424
  - `TextFieldEditDecision.Apply` lleva `inserted: IntRange`, calculado en la misma pasada que ya hace el diff (`prefix until newEnd`); al borrar queda vacío.
  - Hecho cuando: `TextFieldEditDecisionTest` prueba una inserción en medio, un pegado al final y un borrado.

- [x] **T2. Función pura de marcas de bloque.** RF-839…843, RF-853, RF-854
  - `MarkdownShortcuts.kt` con `blockMarkerFor`: títulos `# `…`#### `, viñeta, numerada `1. `, cita y el encadenado `- ` → `[ ] `/`[x] `.
  - Hecho cuando: `MarkdownShortcutsTest` cubre cada marca, `##### ` y `2. ` literales, y que el espacio de la marca esté en el rango insertado.

- [x] **T3. Función pura de marcas inline.** RF-844…849
  - Delimitadores con reglas GFM, escapes, misma línea, acentos con tirada del mismo tamaño, enlace; el estilo se aplica directo al contenido.
  - Hecho cuando: los casos felices y los negativos (`2 * 3 * 4`, `a*b*c`, `\*hola\*`, sin cerrar) pasan con cursor y tramos comprobados.

- [x] **T4. Integrar en `EditableTextBlock`.** RF-850…853, RF-855, RNF-425, RNF-426
  - Parámetro `onMarkdownBlock`, guardas (IME, borrado, modo plano, código), descarte rápido por carácter disparador, `textState.edit` con selección, `onChange` o callback, limpieza del historial tras bloque.
  - Hecho cuando: la compilación independent pasa y el invariante de pureza del archivo nuevo también.

- [x] **T5. Cablear el bloque en `BlockEditor`.** RF-853
  - Actualización atómica de tipo, tramos y meta; re-petición de foco al pasar a checklist.
  - Hecho cuando: convertir `# ` cambia el bloque sin perder foco y `- [ ] ` deja el campo de la tarea enfocado en su posición.

- [x] **T6. Verificación y cierre.**
  - `./gradlew test --tests "com.example.ui.editor.MarkdownShortcutsTest" --tests "com.example.TextFieldEditDecisionTest"` y `:app:compileIndependentDebugKotlin` en verde.
  - Spec marcada como implementada, `MEMORY.md` y `docs/EDITOR.md` actualizados.
  - Revisión en dispositivo de cada marca y del deshacer (verificada por el usuario).
