package com.example.data.ai.agent

import org.json.JSONObject
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Salida del agente (spec 051, RF-427, RF-439). La ruta principal es el JSON que fuerza la gramática
 * en on-device; el formato con etiquetas `<tool_call>` queda como respaldo para modelos que no
 * respetan la gramática. Ninguna de las dos rutas toca Android, red ni reloj.
 */

private const val TOOL_OPEN = "<tool_call>"
private const val TOOL_CLOSE = "</tool_call>"
private const val LEGACY_PREFIX = "TOOL_CALLS:"

/** Parsea la forma estructurada; `null` significa «no encaja» y habilita una sola corrección. */
fun parseStructuredJson(text: String): AgentOutput? {
    val raw = text.trim()
    if (!raw.startsWith("{")) return null
    val json = try {
        JSONObject(raw)
    } catch (_: Exception) {
        return null
    }
    val tool = json.optJSONObject("tool")
    if (tool != null) return structuredInvocation(tool)
    if (json.has("final")) return AgentOutput.Final(json.optString("final", ""))
    return null
}

private fun structuredInvocation(tool: JSONObject): AgentOutput? {
    val name = tool.optString("name", "")
    if (name.isBlank()) return null
    val args = tool.optJSONObject("args")?.let(::jsonObjectToMap) ?: emptyMap()
    return AgentOutput.Calls(listOf(AgentInvocation("tc_0", name, args)))
}

private fun jsonObjectToMap(json: JSONObject): Map<String, Any> =
    json.keys().asSequence().associateWith { key -> json.get(key) }

/** Fecha larga localizada a partir del ISO-8601 que devuelve `get_datetime` (RF-450). */
fun formatDateAnswer(iso: String, pattern: String, locale: Locale): String {
    if (pattern.isBlank()) return iso
    return try {
        DateTimeFormatter.ofPattern(pattern, locale).format(OffsetDateTime.parse(iso).toLocalDate())
    } catch (_: Exception) {
        iso
    }
}

/** Hora en formato «son las 4:24 P.M»; la plantilla y el idioma vienen de recursos (RF-451). */
private val MERIDIANO = Regex("([ap])\\s*\\.?\\s*m\\s*\\.?", RegexOption.IGNORE_CASE)

private fun clock(iso: String, locale: Locale, dotted: Boolean): String {
    val hora = DateTimeFormatter.ofPattern("h:mm a", locale)
        .format(OffsetDateTime.parse(iso))
        .replace('\u202F', ' ')
        .replace('\u00A0', ' ')
    return MERIDIANO.replace(hora) { match ->
        val meridiano = match.groupValues[1].uppercase()
        if (dotted) "$meridiano.M" else "${meridiano}M"
    }
}

fun formatTimeAnswer(iso: String, template: String, locale: Locale): String {
    if (template.isBlank()) return iso
    return try {
        template.replace("%1\$s", clock(iso, locale, dotted = true))
    } catch (_: Exception) {
        iso
    }
}

/** Fecha y hora juntas: «Viernes, 4 de diciembre de 2026 — 4:38 PM.» (RF-452). */
fun formatDateTimeAnswer(
    iso: String,
    datePattern: String,
    template: String,
    locale: Locale
): String {
    if (template.isBlank()) return iso
    return try {
        val fecha = formatDateAnswer(iso, datePattern, locale).replaceFirstChar { it.uppercase() }
        template.replace("%1\$s", fecha).replace("%2\$s", clock(iso, locale, dotted = false))
    } catch (_: Exception) {
        iso
    }
}

/** Convierte la observación de una herramienta de texto legible para la burbuja (RF-448). */
fun answerFromObservation(
    name: String,
    result: String,
    datePattern: String = "",
    locale: Locale = Locale.ROOT,
    timeTemplate: String = "",
    timeOnly: Boolean = false,
    dateTimeTemplate: String = "",
    combined: Boolean = false
): String = when (name) {
    "get_datetime" -> try {
        val json = JSONObject(result)
        val instante = json.optString("result")
        if (combined && instante.isNotBlank() && dateTimeTemplate.isNotBlank()) {
            formatDateTimeAnswer(instante, datePattern, dateTimeTemplate, locale)
        } else if (timeOnly && instante.isNotBlank() && timeTemplate.isNotBlank()) {
            formatTimeAnswer(instante, timeTemplate, locale)
        } else if (instante.isNotBlank() && datePattern.isNotBlank()) {
            formatDateAnswer(instante, datePattern, locale)
        } else {
            val zona = json.optString("timezone")
            listOf(instante, zona.takeIf { it.isNotBlank() }?.let { "($it)" })
                .filterNotNull().joinToString(" ")
        }
    } catch (_: Exception) {
        result
    }
    "get_info" -> try {
        JSONObject(result).optString("note", result)
    } catch (_: Exception) {
        result
    }
    else -> result
}

/** Parseo tolerante: estructurado primero, etiquetas después, texto limpio al final. */
fun parseAgentText(text: String): AgentOutput {
    parseStructuredJson(text)?.let { return it }
    val invocations = legacyInvocations(text)
    return if (invocations.isEmpty()) AgentOutput.Final(answerWithoutProtocol(text))
    else AgentOutput.Calls(invocations)
}

/** Quita etiquetas y el prefijo heredado para que la burbuja nunca muestre protocolo (RF-427). */
fun answerWithoutProtocol(text: String): String {
    val limpio = stripDelimited(text, TOOL_OPEN, TOOL_CLOSE)
    return if (limpio.startsWith(LEGACY_PREFIX)) limpio.removePrefix(LEGACY_PREFIX).trim() else limpio
}

private fun stripDelimited(text: String, open: String, close: String): String {
    val salida = StringBuilder()
    var cursor = 0
    var huboBloque = false
    while (true) {
        val inicio = text.indexOf(open, cursor)
        if (inicio < 0) break
        appendLimpio(salida, text.substring(cursor, inicio), huboBloque)
        val fin = text.indexOf(close, inicio + open.length)
        cursor = if (fin < 0) text.length else fin + close.length
        huboBloque = true
    }
    appendLimpio(salida, text.substring(cursor), huboBloque)
    return salida.toString().trim()
}

/** Al quitar un bloque, un solo espacio entre las dos mitades; el resto del texto no se toca. */
private fun appendLimpio(salida: StringBuilder, parte: String, huboBloque: Boolean) {
    val uneEspacios = huboBloque && salida.lastOrNull()?.isWhitespace() == true &&
        parte.firstOrNull()?.isWhitespace() == true
    salida.append(if (uneEspacios) parte.trimStart() else parte)
}

private fun legacyInvocations(text: String): List<AgentInvocation> {
    val resultado = mutableListOf<AgentInvocation>()
    var cursor = 0
    while (true) {
        val inicio = text.indexOf(TOOL_OPEN, cursor)
        if (inicio < 0) break
        val contenido = inicio + TOOL_OPEN.length
        val fin = text.indexOf(TOOL_CLOSE, contenido)
        cursor = if (fin < 0) text.length else fin + TOOL_CLOSE.length
        val raw = text.substring(contenido, if (fin < 0) text.length else fin).trim()
        legacyInvocation(raw, resultado.size)?.let(resultado::add)
        if (fin < 0) break
    }
    return resultado
}

private fun legacyInvocation(raw: String, index: Int): AgentInvocation? {
    val json = try {
        JSONObject(raw)
    } catch (_: Exception) {
        return null
    }
    val name = json.optString("name", "").ifBlank { json.optString("function", "") }
    if (name.isBlank()) return null
    val argsJson = json.optJSONObject("args") ?: json.optJSONObject("arguments")
    val args = argsJson?.let(::jsonObjectToMap) ?: emptyMap()
    return AgentInvocation("tc_$index", name, args)
}
