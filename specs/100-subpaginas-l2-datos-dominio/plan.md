# Plan 100 — Subpáginas L2: datos y dominio

Estado: aprobado

## Archivos previstos

- `app/src/main/java/com/example/data/model/Note.kt`: campos `parentId` y `sortOrder`; inclusión en backup JSON y reconstrucción.
- `app/src/main/java/com/example/data/model/DataBlock.kt`: identidad persistida en JSON; compatibilidad con bloques históricos sin ID.
- `app/src/main/java/com/example/data/local/NoteDatabase.kt`: migración aditiva 12→13 y registro sin destruir datos.
- `app/src/main/java/com/example/data/local/NoteDao.kt`: consultas de hijos, descendientes y movimientos jerárquicos.
- `app/src/main/java/com/example/ui/viewmodel/NotesViewModel.kt`: API de dominio para operar sobre subárboles.
- Pieza pura nueva para reglas de jerarquía y ciclos: sin Android ni Room.
- Tests puros JUnit y tests de backup/migración compatibles con el proyecto.

## Decisiones

- `Note.parentId: Int? = null` y `Note.sortOrder: Int = 0`; ambas columnas se añaden a Room sin borrar filas.
- Las notas históricas no reciben backfill automático: quedan en raíz, salvo una asociación futura explícita creada por `PAGE`.
- `PAGE` siempre identifica una relación propietaria: si ya tiene una `noteId` válida, reutiliza la nota; si no, crea una página nueva y la vincula.
- `PAGE_LINK` no modifica jerarquía.
- `getDescendants` prioriza BFS/iterativo para evitar dependencia de la profundidad de recursión.
- `moveNote` consulta el subárbol completo antes de escribir y rechaza si el destino es la nota o uno de sus descendientes.
- La restauración de un hijo cuyo padre sigue eliminado lo convierte en raíz.
- El duplicado usa preorden e un mapa `oldId -> newId`; solo reescribe `PAGE` internos.
- `DataBlock.id` cambia de identidad in-memory a String estable persistida, conservando una nueva identidad solo para bloques antiguos.
- No se usa `fallbackToDestructiveMigration` como mecanismo de esta migración.

## Algoritmo de jerarquía

1. Leer el identificador, padre y hermanos desde el estado persistido.
2. Para mover: construir descendientes iterativamente; rechazar si destino está en el conjunto o coincide con el origen.
3. Calcular la posición destino como el máximo de `sortOrder` de los hermanos + 1.
4. Actualizar padre y posición en una sola operación lógica.
5. Para árbol: recorrer con cola, añadir hijos por consulta y conservar preorden.
6. Para ancestros: seguir `parentId` hasta raíz, revertir la lista y detener ante ciclo corrupto.

## Interfaz de dominio

- `getAncestors(noteId): List<Note>`
- `getDescendants(noteId): List<Note>`
- `getChildren(parentId): Flow<List<Note>>`
- `moveNote(noteId, newParentId): Result<Unit>`
- `moveToTrash(noteId): Result<Unit>`
- `restoreNote(noteId): Result<Unit>`
- `purgeNote(noteId): Result<Unit>`
- `duplicateSubtree(noteId): Result<Int>`

## Datos persistidos

- Migración SQL:
  - `ALTER TABLE notes ADD COLUMN parentId INTEGER DEFAULT NULL`
  - `ALTER TABLE notes ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0`
  - `CREATE INDEX IF NOT EXISTS index_notes_parentId ON notes(parentId)`
- JSON de exportación incluye los nuevos campos con valores por defecto.
- Importación/restauración acepta ausencia de ambos campos y conserva notas válidas.
- `DataBlock.toJson()` serializa `id`; `fromJson()` acepta ID ausente y asigna una identidad estable para próximas escrituras.

## Estrategia de tests

- Tests puros para anti-ciclos, ancestros, descendientes, orden hermanos y restauración hija-raíz.
- Tests de `Note.toJson()/noteFromJson()` con campos históricos ausentes y nuevos campos presentes.
- Tests de `DataBlock.serialize/deserialize` con ID presente, ausente y duplicado.
- Tests de migración sobre una base SQLite Room desde versión 12.
- Tests de papelera con subárbol y fecha común lógica.
- Tests de duplicado verificando reescritura de `PAGE`, conservación de `PAGE_LINK` y exclusión de referencias externas.
- Verificación final con las tareas puras y `./gradlew test` según las limitaciones del host.

## Cobertura RF

- Modelo/migración: RF-001–003, RF-021–022, RNF-004.
- Dominio árbol: RF-008–010, RF-011–013.
- Papelera: RF-014–017.
- Duplicación/export: RF-018–020.
- `PAGE`/`PAGE_LINK`: RF-004–007.
