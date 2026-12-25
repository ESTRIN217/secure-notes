# Tareas 094 — FAB Lista de tareas
Estado: borrador

- [x] **T1. Definir el modo de creación y sus bloques puros.** RF-94.2, RF-94.3, RF-94.5
  - Hecho cuando: existe una decisión pura para modo normal/lista y devuelve el checklist inicial y adicional con `checked=false`.

- [x] **T2. Añadir la acción «Lista de tareas» al catálogo del FAB.** RF-94.1
  - Hecho cuando: la acción aparece solo en la vista Notas y llama a la navegación en modo lista.

- [x] **T3. Transportar el modo de creación hasta el editor.** RF-94.2, RF-94.5
  - Hecho cuando: `Screen.NoteEditor` recibe el modo explícito sin inferir por el contenido existente.

- [x] **T4. Inicializar la nota nueva con un bloque checklist vacío.** RF-94.2
  - Hecho cuando: una creación con modo lista empieza con un único checklist pendiente y preparado para escribir.

- [x] **T5. Especializar el botón `+` solo en el modo lista.** RF-94.3, RF-94.4
  - Hecho cuando: el `+` añade checklist en una creación de lista y conserva el comportamiento actual en modo normal.

- [x] **T6. Añadir los 9 recursos localizados.** RNF-94.2
  - Hecho cuando: no existen literales visibles nuevos y las nueve variantes contienen «Lista de tareas» o su traducción.

- [x] **T7. Ejecutar pruebas y validar compilación.** RNF-94.4
  - Hecho cuando: los tests nuevos pasan y la compilación/tareas aplicables quedan verdes.

- [x] **T8. Actualizar memoria del proyecto.** Criterio final
  - Hecho cuando: `MEMORY.md` resume estado, decisión y próximos pasos sin exceder el límite establecido.
