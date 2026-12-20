package com.estrin217.editordecodigo.syntax

/** El tipo de un tramo de JSON, para que el resaltador solo tenga que darle un estilo. */
enum class JsonTokenKind { KEY, STRING, NUMBER, LITERAL, PUNCTUATION }

/** Un tramo `[start, end)` del código con su tipo. */
data class JsonToken(val start: Int, val end: Int, val kind: JsonTokenKind)

/**
 * Tokenizador de JSON de **una sola pasada**.
 *
 * Sustituye a los siete regex con los que se resaltaba JSON: cada uno recorría el documento entero y se
 * compilaba en cada pasada, y ejecutados en el hilo principal bastaban para bloquear la app (ANR real de
 * 8 s en el editor de código). Aquí el coste es lineal y, al ser puro, se prueba sin `android` ni
 * Robolectric.
 *
 * No valida el JSON: un texto roto (una cadena sin cerrar) produce tramos hasta donde se puede, que es
 * exactamente lo que necesita un resaltador mientras se escribe.
 */
object JsonSyntax {

    private val LITERALES = listOf("true", "false", "null")

    fun tokenize(code: String): List<JsonToken> {
        val tokens = mutableListOf<JsonToken>()
        var i = 0
        while (i < code.length) {
            val c = code[i]
            when {
                c.isWhitespace() -> i++
                c == '"' -> {
                    val end = stringEnd(code, i)
                    val kind = if (nextNonSpace(code, end) == ':') JsonTokenKind.KEY else JsonTokenKind.STRING
                    tokens.add(JsonToken(i, end, kind))
                    i = end
                }
                c == '-' || c.isDigit() -> {
                    val end = numberEnd(code, i)
                    tokens.add(JsonToken(i, end, JsonTokenKind.NUMBER))
                    i = end
                }
                c == 't' || c == 'f' || c == 'n' -> {
                    val end = literalEnd(code, i)
                    if (end > i) {
                        tokens.add(JsonToken(i, end, JsonTokenKind.LITERAL))
                        i = end
                    } else {
                        i++
                    }
                }
                c in "{}[]:," -> {
                    tokens.add(JsonToken(i, i + 1, JsonTokenKind.PUNCTUATION))
                    i++
                }
                else -> i++
            }
        }
        return tokens
    }

    /** Final exclusivo de la cadena que empieza en [inicio]; si no cierra, el final del texto. */
    private fun stringEnd(code: String, inicio: Int): Int {
        var i = inicio + 1
        while (i < code.length) {
            when (code[i]) {
                '\\' -> i += 2
                '"' -> return i + 1
                else -> i++
            }
        }
        return code.length
    }

    private fun numberEnd(code: String, inicio: Int): Int {
        var i = inicio
        if (i < code.length && code[i] == '-') i++
        while (i < code.length && code[i].isDigit()) i++
        if (i < code.length && code[i] == '.') {
            i++
            while (i < code.length && code[i].isDigit()) i++
        }
        if (i < code.length && (code[i] == 'e' || code[i] == 'E')) {
            i++
            if (i < code.length && (code[i] == '+' || code[i] == '-')) i++
            while (i < code.length && code[i].isDigit()) i++
        }
        return if (i > inicio) i else inicio + 1
    }

    private fun literalEnd(code: String, inicio: Int): Int {
        // El `\b` del regex anterior mira a los dos lados: `snull` no lleva el literal `null`.
        if (inicio > 0 && !boundaryAt(code, inicio - 1)) return inicio
        for (literal in LITERALES) {
            if (code.startsWith(literal, inicio) && boundaryAt(code, inicio + literal.length)) {
                return inicio + literal.length
            }
        }
        return inicio
    }

    /** `truex` no es el literal `true`: el límite es el mismo que el `\b` del regex anterior. */
    private fun boundaryAt(code: String, i: Int): Boolean =
        i >= code.length || (!code[i].isLetterOrDigit() && code[i] != '_')

    private fun nextNonSpace(code: String, desde: Int): Char? {
        var i = desde
        while (i < code.length && code[i].isWhitespace()) i++
        return code.getOrNull(i)
    }
}
