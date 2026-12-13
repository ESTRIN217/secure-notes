# Tareas 062 — Tabla expresiva con TextFieldState y barra inferior conectada

- [x] **T1. Celdas con TextFieldState.** RF-645, RF-646
  - `TableCell` con `rememberTextFieldState`, recarga externa acotando la selección y aviso de cambios al padre; fuera la supresión del archivo.
  - Hecho cuando: compila y la navegación, el foco y la selección de celda se conservan.

- [x] **T2. Superficie y cabecera del lenguaje.** RF-643, RF-644
  - `Surface` con `groupedCardShape(0, 1)` y color propio si existe; cabecera `surfaceContainerHigh`.
  - Hecho cuando: compila y la tarjeta no tiene borde.

- [x] **T3. Grupo inferior conectado.** RF-647, RF-648, RF-649, RF-650
  - `ButtonGroup` a todo el ancho dentro de la tarjeta, con tirador (`customItem`, menú vacío) y «más»; fuera la franja de 44 dp y la `FloatingToolbar`.
  - Hecho cuando: compila y abrir opciones y arrastrar la tabla funcionan como antes.

- [x] **T4. Invariante y verificación.** RNF-342…345
  - Invariante de fuentes + `:app:compileIndependentDebugKotlin` + revisión visual.
  - Hecho cuando: compilación y pruebas dirigidas en verde y el usuario confirma en dispositivo.

- [x] **T5. Deshacer y rehacer en celdas.** RF-652, RNF-346
  - `undoRedoKeys` compartido con el desplegable; `TextFieldUndoController` en la celda enfocada.
  - Hecho cuando: Ctrl+Z/Y y la barra flotante deshacen en la celda.

- [x] **T6. Tabla en el agrupado expresivo.** RF-651
  - `TABLE` entra en los tipos expresivos y `EditableTableBlock` recibe la forma del grupo.
  - Hecho cuando: `BlockGroupingTest` cubre la mezcla con tabla y compila.
