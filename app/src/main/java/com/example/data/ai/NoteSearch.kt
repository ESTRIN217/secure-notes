package com.example.data.ai

import java.text.Normalizer
import java.util.Locale

/**
 * Búsqueda de notas para el agente (spec 051, RF-457). El modelo suele reformular la consulta
 * («note of welcome» para «nota de bienvenida»), así que la coincidencia es por tokens normalizados
 * (sin acentos, en minúsculas, sin palabras vacías y sin plural) y con puntuación por campo; si no
 * hay coincidencia, se enumeran los títulos disponibles para que el modelo pueda elegir. Pieza pura,
 * sin Android: el descifrado y la carga de la base de datos quedan en quien llama.
 */

data class SearchableNote(
    val id: Int,
    val title: String,
    val content: String,
    val lastModified: Long = 0L
)

data class NoteHit(
    val id: Int,
    val title: String,
    val excerpt: String,
    val score: Int
)

private val PALABRAS_VACIAS = setOf(
    "de", "del", "la", "el", "los", "las", "un", "una", "unos", "unas", "y", "e", "o",
    "of", "the", "a", "an", "and", "or", "to", "for", "in", "on", "at", "is", "my", "me",
    "da", "do", "das", "dos", "te", "le", "les", "il", "lo", "que", "con", "en", "por",
    "para", "mi", "mis", "su", "sus", "es", "son",
    "nota", "notas", "note", "notes",
    "busca", "buscar", "find", "search", "dame", "muestra", "show", "lista", "list"
)

/** Tokens normalizados: sin acentos ni marcas, minúsculas, sin vacías y con plural simple. */
fun searchTokens(text: String): List<String> =
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase(Locale.ROOT)
        .split(Regex("[^\\p{L}\\p{N}]+"))
        .filter { it.length >= 2 && it !in PALABRAS_VACIAS }
        .map(::singular)

private fun singular(token: String): String =
    if (token.length > 3 && token.endsWith("s") && !token.endsWith("ss")) token.dropLast(1) else token

private fun normalizedText(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase(Locale.ROOT)

/** Puntuación: frase en título 5, token en título 3, prefijo de título 2, contenido 1. */
fun rankNotes(query: String, notes: List<SearchableNote>, maxResults: Int = 5): List<NoteHit> {
    if (maxResults <= 0) return emptyList()
    val tokens = searchTokens(query)
    val frase = normalizedText(query).trim()
    val conPuntos = notes.map { nota ->
        var puntos = 0
        if (tokens.isNotEmpty() && frase.isNotBlank() && normalizedText(nota.title).contains(frase)) puntos += 5
        val titulo = searchTokens(nota.title)
        val contenido = searchTokens(nota.content)
        tokens.forEach { token ->
            puntos += when {
                titulo.contains(token) -> 3
                titulo.any { esPrefijo(it, token) } -> 2
                contenido.contains(token) -> 1
                contenido.any { esPrefijo(it, token) } -> 1
                else -> 0
            }
        }
        nota to puntos
    }
    return conPuntos.filter { it.second > 0 }
        .sortedWith(compareByDescending<Pair<SearchableNote, Int>> { it.second }.thenByDescending { it.first.lastModified })
        .take(maxResults)
        .map { (nota, puntos) ->
            NoteHit(nota.id, nota.title, nota.content.replace(Regex("\\s+"), " ").trim().take(200), puntos)
        }
}

private fun esPrefijo(a: String, b: String): Boolean =
    minOf(a.length, b.length) >= 3 && (a.startsWith(b) || b.startsWith(a))

/**
 * Texto que recibe el modelo. Con coincidencias, `[id] título: extracto`; sin ellas, la lista de
 * notas disponibles para que elija en vez de rendirse.
 */
fun searchNotesMessage(query: String, notes: List<SearchableNote>, maxResults: Int = 5): String {
    val hits = rankNotes(query, notes, maxResults)
    if (hits.isNotEmpty()) {
        return hits.joinToString("\n") { "[${it.id}] ${it.title}: ${it.excerpt}" }
    }
    if (notes.isEmpty()) return "No notes yet."
    return "No exact match for '$query'. Available notes:\n" +
        notes.sortedByDescending { it.lastModified }.take(maxResults)
            .joinToString("\n") { "[${it.id}] ${it.title}" } +
        "\nTo read one, call get_note with its ID or title."
}
