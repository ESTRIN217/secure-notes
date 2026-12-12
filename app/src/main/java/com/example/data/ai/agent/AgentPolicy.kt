package com.example.data.ai.agent

/**
 * Reglas del bucle agente (spec 051, RF-425, RF-426, RF-431, RF-440, RNF-245). Viven aquí, sin
 * Android ni reloj, para que el ViewModel y los adaptadores solo las consulten. Lo único sensible
 * al instante (`get_datetime`) recibe el instante desde fuera y no entra en esta pieza.
 */

/** Último paso permitido: el bucle ejecuta los pasos 1…5 y se detiene antes del sexto. */
const val AGENT_MAX_STEPS = 5

/** Máximo de herramientas que se ejecutan en un mismo paso. */
const val AGENT_MAX_CALLS_PER_STEP = 3

/** Tope de caracteres de una observación inyectada al modelo (RF-440). */
const val AGENT_MAX_OBSERVATION_CHARS = 2000

/** Herramientas que escriben en los datos del usuario y por eso piden aprobación (RF-431, spec 055). */
const val AGENT_CREATE_TOOL = "create_note"
const val AGENT_EDIT_TOOL = "edit_note"
private val AGENT_CONFIRMATION_TOOLS = setOf(AGENT_CREATE_TOOL, AGENT_EDIT_TOOL)

/** Aviso que se añade al recortar; la traza visible conserva el resultado completo. */
const val TRUNCATION_SUFFIX = "...[truncated]"

fun limitReached(step: Int, maxSteps: Int = AGENT_MAX_STEPS): Boolean = step > maxSteps

fun maxCallsPerStep(maxCalls: Int = AGENT_MAX_CALLS_PER_STEP): Int = maxCalls.coerceAtLeast(0)

fun requiresConfirmation(name: String): Boolean = name in AGENT_CONFIRMATION_TOOLS

fun capObservation(text: String, maxChars: Int = AGENT_MAX_OBSERVATION_CHARS): String {
    if (text.length <= maxChars) return text
    if (maxChars <= TRUNCATION_SUFFIX.length) return text.take(maxChars)
    val keep = maxChars - TRUNCATION_SUFFIX.length
    return text.take(keep) + TRUNCATION_SUFFIX
}

/**
 * Un saludo o una pregunta conversacional no pide acceso a notas, reloj ni entorno: anunciar
 * herramientas en ese caso hace que modelos pequeños inventen una escritura (RF-446). Es una
 * decisión pura sobre el texto, no una inferencia del modelo.
 */
private val INTENCION_HERRAMIENTA = Regex(
    "\\b(busca[r]?|crea[r]?|guarda[r]?|anota[r]?|lee[r]?|obt[eé]n|nota[s]?|fecha|hora|d[ií]a|sistema|informaci[oó]n|search|find|create|save|note[s]?|date|time|info|datetime|edita[r]?|modifica[r]?|actualiza[r]?|cambia[r]?|renombra[r]?|corrige|reemplaza[r]?|a[nñ]ade[r]?|agrega[r]?|edit|update|rename|append)\\b",
    RegexOption.IGNORE_CASE
)

fun needsToolAnnouncement(prompt: String): Boolean = INTENCION_HERRAMIENTA.containsMatchIn(prompt)

fun asksForTime(prompt: String): Boolean = HORA.containsMatchIn(prompt)

fun asksForDate(prompt: String): Boolean = FECHA.containsMatchIn(prompt)

private val HORA = Regex("\\b(hora|horas|tiempo|time|datetime)\\b", RegexOption.IGNORE_CASE)
private val FECHA = Regex("\\b(fecha|d[ií]a|calendario|date|day)\\b", RegexOption.IGNORE_CASE)
private val ENTORNO = Regex("\\b(sistema|entorno|informaci[oó]n|info|os)\\b", RegexOption.IGNORE_CASE)
private val CREAR = Regex("\\b(crea[r]?|guarda[r]?|anota[r]?|create|save|new)\\b", RegexOption.IGNORE_CASE)
// Editar incluye añadir al final: la herramienta decide el modo con `append`.
private val EDITAR = Regex(
    "\\b(edita[r]?|modifica[r]?|actualiza[r]?|cambia[r]?|renombra[r]?|corrige|reemplaza[r]?|a[nñ]ade[r]?|agrega[r]?|append|edit|update|rename)\\b",
    RegexOption.IGNORE_CASE
)
private val BUSCAR = Regex("\\b(busca[r]?|find|search|muestra|lista|list)", RegexOption.IGNORE_CASE)
// Sin cierre de palabra: «leela», «leerla» y «léela» también son leer.
private val LEER = Regex("\\b(lee|leer|abre|abrir|open|read|contenido|content)", RegexOption.IGNORE_CASE)
// «1», «[1]» o «la 1» se refieren a una nota ya listada: la herramienta es get_note.
private val NUMERO_REFERENCIA = Regex("^\\s*\\[?(?:la\\s+)?\\d+\\]?\\s*$", RegexOption.IGNORE_CASE)

/**
 * Un modelo pequeño no debe elegir entre cinco herramientas para una pregunta puntual: se le
 * anuncian solo las que corresponden a la intención detectada (RF-449).
 */
fun toolsForIntent(prompt: String, registered: List<String>): List<String> {
    // Un número suelto responde a una lista previa: el usuario quiere leer esa nota.
    if (NUMERO_REFERENCIA.matches(prompt)) return registered.filter { it == "get_note" }
    if (!needsToolAnnouncement(prompt)) return emptyList()
    val permitidas = when {
        EDITAR.containsMatchIn(prompt) -> listOf("search_notes", "get_note", "edit_note")
        LEER.containsMatchIn(prompt) -> listOf("get_note")
        HORA.containsMatchIn(prompt) || FECHA.containsMatchIn(prompt) -> listOf("get_datetime")
        ENTORNO.containsMatchIn(prompt) -> listOf("get_info")
        CREAR.containsMatchIn(prompt) -> listOf("create_note")
        BUSCAR.containsMatchIn(prompt) -> listOf("search_notes")
        else -> listOf("search_notes")
    }
    return registered.filter { it in permitidas }
}

/** Resumen acotado de lo que se va a escribir; la tarjeta no muestra el contenido completo. */
fun confirmationSummary(args: Map<String, Any>): String {
    val referencia = args["note_id"]?.toString()?.take(80).orEmpty()
    val titulo = args["title"]?.toString()?.take(80).orEmpty()
    val contenido = args["content"]?.toString()?.take(200).orEmpty()
    return listOf(referencia, titulo, contenido).filter { it.isNotBlank() }.joinToString(" - ")
}
