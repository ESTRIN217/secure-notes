# Plan 068 — La cita y el resumen del desplegable sin énfasis impuesto

## Decisiones

### D1. El énfasis del bloque no es formato del contenido

La negrita del resumen y la cursiva de la cita son estilo **base** del campo, no un estilo guardado
en sus tramos. Se quitan del estilo base y no se toca el enriquecido: lo que el usuario aplicó
viaja en sus `TextSegment` y se sigue pintando.

- *Alternativa descartada:* limpiar la negrita/cursiva de los tramos al guardar. Borraría formato
  del usuario y no arreglaría el estilo base.

### D2. Las exportaciones con formato siguen la misma regla

Markdown y HTML ya exportan los tramos con su formato; lo que se corrige es el énfasis implícito:
`<summary>` pierde la negrita por defecto del navegador y el PDF deja de pintar la cita en cursiva y
el resumen en negrita. Los spans explícitos del contenido no cambian.

- *Alternativa descartada:* dejar PDF y HTML como estaban. La spec se decidió con el usuario con
  las cuatro superficies dentro.

## Archivos y responsabilidades

| Archivo | Responsabilidad |
|---|---|
| `ui/EditableCollapsibleBlock.kt` | Resumen del editor sin `FontWeight.Medium`. |
| `ui/NoteContentBlockRenderer.kt` | Resumen de lectura sin `FontWeight.Medium`. |
| `ui/EditableTextBlock.kt` | Rama `QUOTE` sin `FontStyle.Italic`. |
| `ui/ReadOnlyTextBlock.kt` | Rama `QUOTE` inactiva sin `FontStyle.Italic`. |
| `util/export/PdfBlockRenderer.kt` | `drawQuote` sin pinta cursiva; `drawCollapsible` sin `StyleSpan(BOLD)` ni pinta negrita. |
| `util/RichTextConverter.kt` | `<summary style="font-weight:normal">` en la exportación HTML. |
| `test/...` | `CollapsibleExportTest` ajustado e invariante de fuentes nuevo. |

## Estrategia de tests

- `CollapsibleExportTest`: el `<summary>` lleva `font-weight:normal` y el tramo explícito en negrita sigue exportándose en negrita.
- `SheetsSettingsLanguageInvariantsTest`: invariante de fuentes que prohíbe `FontStyle.Italic` en los dos bloques de texto y `FontWeight.Medium` en el resumen (editor y lectura).
- `:app:compileIndependentDebugKotlin` valida el PDF, que no se puede ejecutar en este host.
- En dispositivo: aspecto de la cita y del resumen, y formato explícito.

## Cobertura

| RF | Dónde |
|---|---|
| RF-749 | `EditableCollapsibleBlock`, `NoteContentBlockRenderer` |
| RF-750 | `EditableTextBlock`, `ReadOnlyTextBlock` |
| RF-751 | `RichTextConverter` (HTML), `PdfBlockRenderer.drawCollapsible` |
| RF-752 | `PdfBlockRenderer.drawQuote` |
