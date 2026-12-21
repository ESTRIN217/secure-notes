# Tareas 080 — Anotador de reuniones

- [x] **T1. Modelo y codec de la reunión.** RF-863, RF-870, RF-892
  - Hecho cuando: `MeetingNoteTest` cubre ida y vuelta, JSON roto, temporizador y transiciones en verde.
- [x] **T2. Formatos y prompt.** RF-887, RF-892, RF-899
  - Hecho cuando: el catálogo efectivo resuelve predeterminado y el prompt se prueba puro.
- [x] **T3. Tipo de bloque y ramas del editor.** RF-861, RF-864
  - Hecho cuando: `:app:compileIndependentDebugKotlin` en verde con el comando `/` y el nombre visible.
- [x] **T4. Bloque principal (inactivo, grabando, procesando, completado).** RF-862…869, RF-873, RF-874, RF-896…901
  - Hecho cuando: los cuatro estados se pintan y el temporizador avanza.
- [x] **T5. Hojas de Acciones, Formato, Idioma y Consentimiento.** RF-871, RF-872, RF-875…895
  - Hecho cuando: cada fila hace su acción y las preferencias persisten.
- [x] **T6. Transcripción con `SpeechRecognizer`.** RF-902…904
  - Hecho cuando: on-device arranca sin aviso, el del sistema pide confirmación y el audio subido no finge.
- [x] **T7. Resumen IA.** RF-899…901
  - Hecho cuando: `AiViewModel.summarizeMeeting` devuelve el resumen o el error y la transcripción no se pierde.
- [x] **T8. Exportaciones, copia y vista de lectura.** RNF-431, RNF-434
  - Hecho cuando: las exportaciones compilan y la reunión aparece como texto legible.
- [x] **T9. Textos en 9 locales.** RNF-430
  - Hecho cuando: no falta ninguna clave en los 9 `strings.xml`.
- [ ] **T10. Verificación.** 
  - Hecho cuando: pruebas puras en verde, `compileIndependentDebugKotlin` en verde y revisión en dispositivo anotada.
  - Verificado: `MeetingNoteTest`, `BlockGroupingTest`, `EditorInvariantsTest`, `RichTextConverterTest`, `DraftWriteTest` y `CrashInvariantsTest` en verde; `:app:compileIndependentDebugKotlin` en verde. Falta la revisión en dispositivo (este host no tiene dispositivo) y `PdfExporterTest` no corre aquí por el límite conocido de Robolectric.

## Enmienda 080a

- [x] **T11. Pausa, notas, segmentos y etapas.** RF-905, RF-907…909, RF-912
- [x] **T12. Vistas y pantalla completa de la misma nota.** RF-906, RF-910, RF-911, RF-921
- [x] **T13. Acciones por fase, reanudar, regenerar y borrar transcripción con deshacer.** RF-913…916
- [x] **T14. Formatos como notas, registro, plantillas en assets y aviso.** RF-917…920
- [x] **T15. Subir audio solo con modelo local y notas en el prompt.** RF-922, RF-923
- [x] **T16. Textos en los 9 locales y pruebas puras.** RNF-430

## Enmienda 080b

- [x] **T17. Enlace bloque ↔ nota, copia de recuperación y piezas puras.** RF-925, RF-928, RF-929
- [x] **T18. Creación de la nota al insertar y apertura desde OpenInFull.** RF-924, RF-926, RF-930
- [x] **T19. Actualización de la nota enlazada y recreación si se borra.** RF-927, RF-931
- [x] **T20. Pruebas puras del enlace y del contenido de la nota.** `MeetingNoteTest` ✅
