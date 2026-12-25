# Plan 094 — FAB Lista de tareas
Estado: implementada

## Archivos y responsabilidades
- `app/src/main/java/com/example/ui/MainListScreen.kt`: añade la acción visible y dispara la creación en modo lista.
- `app/src/main/java/com/example/ui/MainContentView.kt`: incorpora la decisión pura de disponibilidad de la acción en la vista Notas.
- `app/src/main/java/com/example/ui/Screen.kt` y navegación: transporta el modo de creación desde el FAB hasta `NoteEditorScreen`.
- `app/src/main/java/com/example/ui/NoteEditorScreen.kt`: inicializa el primer checklist y conecta el `+` al modo de creación.
- `app/src/main/java/com/example/ui/FloatingEditorToolbar.kt`: conserva el callback general del `+`; el comportamiento específico se decide fuera de la pieza visual.
- `app/src/main/res/values*/strings.xml`: añade el nombre visible en los 9 locales.
- Tests unitarios puros: cubren navegación de modo y construcción de bloques iniciales/adicionales.

## Funciones puras propuestas
- `taskListCreationMode` o equivalente: decide si el editor se inicializa en modo lista de tareas.
- `taskListInitialBlock()`: devuelve un `DataBlock(CHECKLIST_ITEM, checked=false)`.
- `plusBlockForMode(mode)`: devuelve checklist para modo lista y el comando existente para modo normal.

## Algoritmo
1. El menú FAB consulta la misma decisión de acciones por vista y añade «Lista de tareas» solo en Notas.
2. Al pulsarla, navega al editor con un modo de creación explícito `TASK_LIST`, no con `noteId` inferido.
3. El editor recibe el modo una sola vez al crear la nota y lo recuerda durante la sesión.
4. Al cargar una nota `noteId == 0` con modo `TASK_LIST`, instala el checklist inicial y el estado de interacción listo para escribir.
5. El callback del `+` consulta el modo y, si es `TASK_LIST`, inserta el checklist usando la inserción existente por cursor. En modo normal, conserva el flujo actual.
6. Las notas existentes reciben `NORMAL` y no detectan listas por su contenido.

## Interfaz
- No se requieren nuevas pantallas ni widgets.
- Una acción nueva en el FAB extendido.
- Texto visible: «Lista de tareas».

## Decisiones y alternativas
- Transportar un enum de modo de creación es preferible a inferir por el contenido: cumple el alcance exacto y evita afectar checklists existentes.
- Aunque el modo no se persista en Room, la nota conserva sus bloques checklist al guardarla y al reabrirla por su `noteId`; al reabrirla ya no hace falta modo especial: el `+` vuelve al comportamiento normal según RF-94.5. Esto coincide con la aprobación.
- No se persiste metadata nueva: se reutiliza `CHECKLIST_ITEM` y `meta["checked"]="false"`.

## Estrategia de tests
- Test puro para creación inicial checklist.
- Test puro para decisión del botón `+` según modo.
- Test puro para que el modo normal no cambie.
- Test de navegación/compilación para transporte del parámetro.
- `./gradlew test` sobre el módulo aplicable y compilación independiente si es viable.

## Cobertura RF
- RF-94.1–94.2: navegación FAB + inicialización.
- RF-94.3–94.5: decisión pura del `+` y alcance explícito.
- RNF-94.1–94.4: solución sin nuevas dependencias, recursos completos y lógica pura probada.
