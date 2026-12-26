# Spec 100 — Subpáginas L2: datos y dominio

Estado: implementada y verificada en dispositivo

## Contexto y objetivo

Secure Notes dispone actualmente de bloques `PAGE` y `PAGE_LINK`, pero las páginas no tienen una relación jerárquica persistente. La app ya cifra el contenido de cada nota de forma independiente y conserva un editor basado en `DataBlock`; esta spec introduce una estructura L2 de páginas propietarias sin convertir los bloques en entidades ni reescribir el editor.

## Usuarios

- Usuario que organiza notas dentro de una estructura padre/hijo.
- Usuario que mueve, restaura, duplica o exporta subárboles.
- Usuario que usa bloques `PAGE` como páginas propias y `PAGE_LINK` como referencias libres.

## Historias de usuario

- HU-1. Como usuario, quiero ordenar notas dentro de un padre para conservar una jerarquía estable.
- HU-2. Como usuario, quiero mover una página sin crear ciclos padre-hijo.
- HU-3. Como usuario, quiero enviar una página y sus descendientes a la papelera de forma coherente.
- HU-4. Como usuario, quiero restaurar solo lo que puedo recuperar sin depender de la restauración automática de un padre eliminado.
- HU-5. Como usuario, quiero duplicar o exportar un subárbol sin romper las referencias internas.
- HU-6. Como usuario, quiero que las notas existentes sobrevivan intactas a la actualización del esquema.

## Definiciones

- **Página raíz:** nota con `parentId == null`.
- **Subpágina:** nota cuyo `parentId` identifica a otra nota.
- **Subárbol:** la página indicada y todos sus descendientes directos o indirectos.
- **Página propietaria:** bloque `PAGE` que referencia una nota que pertenece a la página actual como hija.
- **Referencia libre:** bloque `PAGE_LINK` que menciona otra nota sin cambiar su jerarquía.

## Requisitos funcionales

- RF-001: EL SISTEMA persistirá para cada nota su padre opcional y su posición entre hermanos.
- RF-002: CUANDO se actualice desde una versión anterior, EL SISTEMA conservará todas las notas, el contenido cifrado y sus metadatos sin depender de migración destructiva.
- RF-003: CUANDO se migre una instalación existente, EL SISTEMA asignará todas las notas históricas como raíces por defecto.
- RF-004: CUANDO exista un bloque `PAGE` válido, EL SISTEMA podrá asociar la nota referenciada como hija de la nota propietaria actual.
- RF-005: CUANDO se encuentre una nota ya referenciada por un bloque `PAGE`, EL SISTEMA reutilizará esa nota y no creará un duplicado.
- RF-006: CUANDO se cree una nueva subpágina, EL SISTEMA fijará `parentId` a la nota propietaria y asignará una posición válida al final de sus hermanos.
- RF-007: EL SISTEMA nunca cambiará `parentId` al procesar un bloque `PAGE_LINK`.
- RF-008: EL SISTEMA podrá obtener la ruta desde la raíz hasta una nota en orden raíz→actual.
- RF-009: EL SISTEMA podrá obtener el subárbol completo de una nota.
- RF-010: EL SISTEMA podrá obtener los hijos directos de una nota ordenados por `sortOrder ASC, id ASC`.
- RF-011: SI el destino de `moveNote` es la propia nota, ENTONCES EL SISTEMA rechazará la operación sin modificar datos.
- RF-012: SI el destino de `moveNote` pertenece al subárbol de la nota movida, ENTONCES EL SISTEMA rechazará la operación sin modificar datos.
- RF-013: CUANDO se mueva una nota con éxito, EL SISTEMA actualizará `parentId` y una posición válida entre los hermanos destino.
- RF-014: CUANDO una página se envíe a la papelera, EL SISTEMA enviará también sus descendientes a la papelera en una misma operación lógica.
- RF-015: CUANDO el padre restaurado se encuentre fuera de la papelera, EL SISTEMA restaurará coherentemente el subárbol asociado.
- RF-016: CUANDO se restaure una página cuyo padre continúa eliminado, EL SISTEMA asignará a la página restaurada `parentId = null`.
- RF-017: CUANDO se purgue definitivamente una página, EL SISTEMA eliminará o reasignará explícitamente su subárbol según la confirmación registrada por el usuario.
- RF-018: CUANDO se duplique un subárbol, EL SISTEMA recorrerá las notas en preorden y reemplazará las referencias internas de bloques `PAGE` clonados por las nuevas notas correspondientes.
- RF-019: CUANDO se duplique un subárbol, EL SISTEMA conservará intactos los bloques `PAGE_LINK`.
- RF-020: CUANDO se exporte o respalde un subárbol, EL SISTEMA conservará `parentId`, `sortOrder` y las referencias internas necesarias sin descifrar notas durante el almacenamiento local.
- RF-021: EL SISTEMA persistirá una identidad estable para cada `DataBlock` dentro del JSON cifrado de `Note.content`.
- RF-022: CUANDO se cargue un bloque sin identidad persistida, EL SISTEMA conservará su contenido y generará una identidad estable para escrituras posteriores.

## Requisitos no funcionales

- RNF-001: No se añadirá una tabla para bloques ni se convertirá ningún bloque distinto de `PAGE`/`PAGE_LINK` en una página nativa.
- RNF-002: Ninguna operación podrá leer o escribir el contenido descifrado de una nota fuera del flujo local que ya maneja el cifrado independiente por nota.
- RNF-003: Las funciones de cálculo de jerarquía y ciclos tendrán prueba pura sin `Context` ni Robolectric.
- RNF-004: La migración Room será aditiva y explícita; no será destructiva ni dependerá de `fallbackToDestructiveMigration` como mecanismo.
- RNF-005: Las operaciones de subárbol serán atómicas o devolverán un resultado controlado ante fallo parcial.
- RNF-006: Los identificadores de `DataBlock` no serán dependientes de memoria ni se reutilizarán entre cargas históricas.

## Casos límite

- Padres eliminados al restaurar hijos sueltos.
- Referencias `PAGE` con `noteId` inválido, duplicado o eliminado.
- Mover una nota entre ramas del mismo árbol.
- Árbol profundo que exceda una profundidad práctica de recursión.
- Ciclos existentes por datos corruptos o escritos antes de esta spec.
- Duplicación donde una referencia interna apunte a una nota fuera del subárbol seleccionado.
- Bloques `PAGE_LINK` que apuntan a una página inexistente.
- Importación/restauración de backups sin los campos nuevos.
- Múltiples hermanos con el mismo `sortOrder`.

## Fuera de alcance

- Edición simultánea de varias notas dentro de un mismo `DraftWriteGate`.
- Reescritura de undo/redo basado en snapshots.
- Migas de pan en la interfaz.
- Árbol lateral o toggle de vista plana.
- Vista previa colapsable/expandible de bloques `PAGE`.
- Índice inverso de backlinks.
- Conversión automática de otros tipos de bloque en subpáginas.
- Navegación por pila de ancestros en pestañas.

## Criterios de finalización

- Migración Room probada desde una base previa sin pérdida de datos.
- Prueba pura para anti-ciclos con padre, hijo, nieto y destino raíz.
- Prueba de orden estable entre hermanos con `sortOrder` repetido.
- Prueba de papelera y restauración con padre eliminado.
- Prueba de duplicación que reescriba solo `PAGE` internos y conserve `PAGE_LINK`.
- Prueba de serialización estable de `DataBlock.id`.
- Ninguna migración destructiva ni dependencia nueva.

## Dudas abiertas

- Ninguna dentro del alcance aprobado.
