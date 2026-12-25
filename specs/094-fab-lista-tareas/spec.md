# Spec 094 — FAB Lista de tareas
Estado: implementada

## Contexto y objetivo
Añadir una acción «Lista de tareas» al menú del FAB extendido de la vista Notas. Al activarla, se abre una nota nueva con un bloque checklist pendiente como primer bloque. El botón `+` de la barra flotante del editor añade un bloque checklist adicional solo dentro de notas creadas mediante esta acción.

## Usuarios
- Usuario que quiere crear rápidamente una lista de tareas.

## Historias de usuario
- HU-1. Como usuario, quiero una acción directa en el FAB para crear una nota que ya empieza como lista de tareas.
- HU-2. Como usuario, quiero añadir nuevas tareas con el botón `+` mientras estoy creando una lista de tareas.

## Definiciones
- **Lista de tareas:** nota creada desde el FAB con una colección de bloques `CHECKLIST_ITEM`.
- **Nota normal:** nota creada por los otros medios existentes; conserva el comportamiento actual del botón `+`.

## Requisitos funcionales
- RF-94.1: CUANDO el usuario abre el menú del FAB en la vista Notas, EL SISTEMA muestra una acción visible llamada «Lista de tareas».
- RF-94.2: CUANDO el usuario pulsa «Lista de tareas», EL SISTEMA abre una nota nueva cuyo primer bloque sea `CHECKLIST_ITEM` con `checked=false`.
- RF-94.3: CUANDO el usuario pulsa el botón `+` de la barra flotante en una nota creada desde «Lista de tareas», EL SISTEMA añade un nuevo bloque `CHECKLIST_ITEM` vacío con `checked=false` y deja el editor preparado para escribir en él.
- RF-94.4: CUANDO el usuario pulsa el botón `+` en una nota normal, EL SISTEMA conserva el comportamiento existente del botón `+`.
- RF-94.5: EL SISTEMA reconoce una lista de tareas solo por haber sido creada mediante la acción del FAB; el contenido existente no cambia el modo de otras notas.

## Requisitos no funcionales
- RNF-94.1: No se añaden dependencias ni servicios externos.
- RNF-94.2: Toda cadena visible de la nueva acción sale de `strings.xml` y se añade a los 9 locales.
- RNF-94.3: Se conserva la arquitectura actual de navegación, ViewModel y bloques.
- RNF-94.4: Las funciones nuevas decidibles sin `Context` deben tener pruebas puras.

## Casos límite
- Si la nota se recrea o rota la pantalla, el modo lista de tareas debe conservarse durante la sesión.
- Si se abandona una lista recién creada sin contenido, debe seguir aplicándose la regla de borrador vacío existente.
- Si el usuario convierte o elimina los bloques checklist, las reglas de borrador deben seguir siendo las existentes.
- Si el usuario abre una nota existente con checklist creada por otro medio, el botón `+` no añade checklist por detección automática del contenido.

## Fuera de alcance
- Filtros, subtítulos o etiquetas propias de una lista de tareas.
- Persistencia de metadatos específicos adicionales al tipo de bloque.
- Cambiar el comportamiento de notas existentes.

## Criterios de finalización
- El FAB muestra «Lista de tareas» en la vista Notas.
- Pulsarla abre una nota nueva con el primer bloque checklist vacío pendiente.
- El `+` añade checklists consecutivos solo en esta modalidad.
- Las pruebas puras y la suite aplicable pasan.
- `MEMORY.md` se actualiza con esta entrega.

## Dudas abiertas
- Ninguna.
