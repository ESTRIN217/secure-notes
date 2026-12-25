# Tareas 095 — Usar con la IA desde el diálogo More
Estado: implementada

- [x] **T1. Crear la función pura de instrucciones y su test.** RF-95.3, RNF-95.3
  - Hecho cuando: `noteAsInstructions` convierte título y bloques a texto plano e ignora adjuntos; el test cubre título+cuerpo, solo cuerpo, solo título y vacío.

- [x] **T2. Crear la decisión pura de registro de formato y su test.** RF-95.7, RF-95.9, RNF-95.3
  - Hecho cuando: `meetingFormatEntryForNote` reutiliza la entrada de la nota o crea una nueva con nombre de reserva e id único, y el test lo verifica.

- [x] **T3. Añadir la sección IA y la fila «Usar con la IA» al diálogo More.** RF-95.1, RNF-95.4
  - Hecho cuando: el diálogo muestra la sección y la fila con `testTag`, y el callback llega a `NoteEditorScreen`.

- [x] **T4. Implementar la hoja modal con las dos opciones y la confirmación.** RF-95.2, RF-95.4
  - Hecho cuando: pulsar «Usar con la IA» cierra More y abre un `ModalBottomSheet` con dos opciones; existe confirmación para reemplazar un System Prompt existente.

- [x] **T5. Aplicar las opciones en el editor.** RF-95.3, RF-95.5–95.10
  - Hecho cuando: la opción del agente guarda el System Prompt con aviso, y la de reuniones guarda la nota si hace falta, añade la etiqueta, registra el formato y actualiza el aviso de nota de formato y la hoja de Formato.

- [x] **T6. Añadir los textos a los 9 locales.** RNF-95.2
  - Hecho cuando: las claves nuevas existen en los 9 `strings.xml` sin apóstrofos sin escapar.

- [x] **T7. Ejecutar pruebas y compilación independiente.** RNF-95.3, RNF-95.4
  - Hecho cuando: `UseWithAiTest` pasa y `:app:compileIndependentDebugKotlin` termina verde.

- [x] **T8. Actualizar la memoria del proyecto y cerrar la spec.** Criterio final
  - Hecho cuando: `MEMORY.md` resume la entrega y no supera el límite de líneas.
