# Plan 055 — Herramienta del agente para editar notas

Spec: `spec.md` · RF-535…RF-545 · RNF-281…RNF-287

## Archivos y responsabilidades

| Archivo | Responsabilidad |
|---|---|
| `app/src/main/java/com/example/data/ai/NoteEditPlan.kt` | Decisión pura del contenido resultante: reemplazar o añadir bloques (RF-541, RF-542, RNF-282). |
| `app/src/main/java/com/example/data/ai/tools/EditNoteTool.kt` | `ToolSpec` de `edit_note` (RF-535). |
| `app/src/main/java/com/example/data/ai/agent/AgentPolicy.kt` | Intención de edición, conjunto de herramientas que confirman y resumen (RF-535, RF-543). |
| `app/src/main/java/com/example/ui/viewmodel/AiViewModel.kt` | Registro de la herramienta, resolución de nota compartida con `get_note` y manejador de la edición (RF-536…RF-544). |
| `app/src/main/java/com/example/ui/chat/AgentConfirmationDialog.kt` | Título propio para la edición (RF-543, RNF-283). |
| `app/src/main/res/values*/strings.xml` | Título del diálogo de edición en los 9 locales. |
| `app/src/test/java/com/example/data/ai/NoteEditPlanTest.kt` | Pruebas puras del contenido resultante. |
| `app/src/test/java/com/example/data/ai/agent/AgentPolicyTest.kt` | Intención, confirmación y resumen de edición. |
| `app/src/test/java/com/example/data/ai/ToolRegistryTest.kt` y `AgentInvariantsTest.kt` | Invariante de «cinco herramientas» → seis (RNF-286). |

## Funciones puras

```kotlin
/**
 * Contenido resultante de una edición (spec 055, RF-541/RF-542).
 * - reemplazar: Markdown → bloques con la conversión única de importación.
 * - añadir: bloques actuales (o su migración legacy) + bloques nuevos al final.
 */
fun editedNoteContent(current: String, markdown: String, append: Boolean): String {
    val nuevos = DataBlock.migrateLegacyContent(markdown)
    if (!append) return DataBlock.serialize(nuevos)
    val actuales = DataBlock.deserialize(current) ?: DataBlock.migrateLegacyContent(current)
    return DataBlock.serialize(actuales + nuevos)
}
```

Y en `AgentPolicy`:

```kotlin
const val AGENT_CREATE_TOOL = "create_note"
const val AGENT_EDIT_TOOL = "edit_note"
private val AGENT_CONFIRMATION_TOOLS = setOf(AGENT_CREATE_TOOL, AGENT_EDIT_TOOL)

fun requiresConfirmation(name: String): Boolean = name in AGENT_CONFIRMATION_TOOLS

private val EDITAR = Regex("\\b(edita[r]?|modifica[r]?|actualiza[r]?|cambia[r]?|renombra[r]?|corrige|reemplaza[r]?|append|update|edit|rename)\\b", IGNORE_CASE)
```

`toolsForIntent` gana la rama antes de `LEER`:

```kotlin
EDITAR.containsMatchIn(prompt) -> listOf("search_notes", "get_note", "edit_note")
```

## Algoritmo del manejador

1. Resolver la referencia con un helper compartido con `get_note`
   (`notaPorReferencia`): lista de notas no borradas, títulos descifrados si se
   puede y `findNoteId`.
2. Si la nota es cifrada y no hay contraseña maestra → mensaje y fin.
3. Descifrar título y contenido si hace falta.
4. Calcular cambios:
   - `title` no blanco → nuevo título; si no, el actual.
   - `content` no blanco → `editedNoteContent(actual, markdown, append)`; si no, el actual.
5. Si nada cambió → mensaje y fin.
6. Re-cifrar con `salt`/`iv` existentes (generarlos si faltan) y `noteDao.updateNote`
   con una copia que solo cambia título, contenido, salt, iv y `lastModified`.
7. Devolver `Note #<id> updated: <campos>`.

## Interfaz de la herramienta

```kotlin
ToolSpec(
    name = "edit_note",
    description = "Edit ONE existing note. Pass only what changes; content is Markdown and replaces the body unless append is true. Use search_notes first to get its ID.",
    parameters = listOf(
        ToolParam("note_id", "string or integer", "Note ID or exact/partial title", true),
        ToolParam("title", "string", "New title; omit to keep it", false),
        ToolParam("content", "string", "Markdown content; omit to keep it", false),
        ToolParam("append", "boolean", "true adds content at the end instead of replacing it", false)
    )
)
```

## Decisiones justificadas

- **Añadir conserva bloques, no re-convierte Markdown.** Convertir el contenido
  actual a Markdown y volver habría perdido imágenes, dibujos y tablas; serializar
  bloques no.
- **La confirmación pasa de un nombre a un conjunto.** Editar es más destructivo que
  crear y el bucle ya tiene el diálogo; no se añade un mecanismo nuevo (RNF-287).
- **Una nota cifrada exige la sesión desbloqueada.** Es la misma regla que leerla;
  editar a ciegas podría corromper el cifrado.
- **Título vacío se ignora, no borra.** Un modelo pequeño manda `""` cuando no quiere
  cambiar algo; tratarlo como borrado sería una pérdida silenciosa.
- **El reemplazo usa la conversión de importación.** Es el único punto que convierte
  Markdown a bloques (misma regla que el envío del editor).
- **La resolución se comparte con `get_note`.** Duplicarla habría creado dos reglas
  de «qué nota es» que se separarían en la primera corrección.

## Estrategia de tests

- Puras: `./gradlew :app:testIndependentDebugUnitTest --tests "com.example.data.ai.*"`
  cubre `NoteEditPlanTest`, `AgentPolicyTest`, `ToolRegistryTest` y
  `AgentInvariantsTest`.
- Casos del contenido: reemplazo pierde los bloques no reproducidos (esperado),
  añadir conserva imagen + texto, añadir sobre contenido legacy, añadir vacío no
  cambia los bloques.
- Casos de política: `edit_note` pide confirmación; la intención «edita» anuncia
  búsqueda, lectura y edición; «lee» sigue anunciando solo `get_note`.
- Compilación: `./gradlew :app:compileIndependentDebugKotlin`.
- La suite completa no se usa aquí (los screenshot tests abortan en este host
  aarch64); CI la cubre.
