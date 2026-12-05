package com.example.data.ai.agent

import kotlin.math.ln
import kotlin.math.sqrt

/**
 * Recuperación local sobre notas ya descifradas (spec 051, RF-441, RF-442, RNF-247, RNF-248).
 * TF-IDF con similitud coseno, sin dependencias y sin disco: el índice se construye en cada turno y
 * se descarta al terminar. Ninguna función lee reloj, fichero ni red; quien llama inyecta el texto.
 */

data class RetrievalDocument(val id: String, val text: String)

data class RetrievedChunk(val documentId: String, val text: String, val score: Double)

data class TfidfIndex(
    val documents: List<RetrievalDocument>,
    val vectors: List<Map<String, Double>>,
    val idf: Map<String, Double>
)

private val STOPWORDS = setOf(
    "de", "la", "el", "los", "las", "un", "una", "que", "con", "para",
    "por", "del", "al", "se", "su", "y", "en"
)

fun tokenize(text: String): List<String> =
    text.lowercase()
        .split(Regex("[^\\p{L}\\p{N}]+"))
        .filter { it.length >= 3 && it !in STOPWORDS }

fun buildTfidfIndex(documents: List<RetrievalDocument>): TfidfIndex {
    val tokens = documents.map { tokenize(it.text) }
    val idf = documentFrequency(tokens).mapValues { (_, n) ->
        ln(1.0 + documents.size.toDouble() / (1 + n))
    }
    val vectors = tokens.map { raw ->
        termFrequencies(raw).mapValues { (term, tf) -> tf * (idf[term] ?: 0.0) }
    }
    return TfidfIndex(documents, vectors, idf)
}

private fun documentFrequency(tokens: List<List<String>>): Map<String, Int> =
    tokens.fold(mutableMapOf<String, Int>()) { acc, lista ->
        lista.toSet().forEach { termino -> acc[termino] = (acc[termino] ?: 0) + 1 }
        acc
    }

private fun termFrequencies(tokens: List<String>): Map<String, Double> {
    if (tokens.isEmpty()) return emptyMap()
    val counts = tokens.groupingBy { it }.eachCount()
    val max = counts.values.maxOrNull() ?: 1
    return counts.mapValues { it.value.toDouble() / max }
}

fun query(
    index: TfidfIndex,
    text: String,
    maxResults: Int = 3,
    maxChunkChars: Int = 400
): List<RetrievedChunk> {
    if (maxResults <= 0 || index.documents.isEmpty()) return emptyList()
    val terminos = tokenize(text).toSet()
    val vector = termFrequencies(tokenize(text))
        .mapValues { (termino, tf) -> tf * (index.idf[termino] ?: 0.0) }
    val ordenados = index.vectors.mapIndexed { pos, otro -> pos to cosine(vector, otro) }
        .filter { it.second > 0.0 }
        .sortedWith(compareByDescending<Pair<Int, Double>> { it.second }.thenBy { it.first })
        .take(maxResults)
    return ordenados.map { (pos, similitud) ->
        val documento = index.documents[pos]
        RetrievedChunk(documento.id, excerpt(documento.text, terminos, maxChunkChars), similitud)
    }
}

private fun cosine(a: Map<String, Double>, b: Map<String, Double>): Double {
    val producto = a.entries.sumOf { (termino, peso) -> peso * (b[termino] ?: 0.0) }
    val normaA = sqrt(a.values.sumOf { it * it })
    val normaB = sqrt(b.values.sumOf { it * it })
    return if (normaA == 0.0 || normaB == 0.0) 0.0 else producto / (normaA * normaB)
}

private fun excerpt(text: String, terminos: Set<String>, maxChars: Int): String {
    if (maxChars <= 0) return ""
    if (text.length <= maxChars) return text
    val minusculas = text.lowercase()
    val hallado = terminos.map { minusculas.indexOf(it) }.filter { it >= 0 }.minOrNull() ?: 0
    val inicio = (hallado - maxChars / 3).coerceAtLeast(0)
    val fin = (inicio + maxChars).coerceAtMost(text.length)
    return text.substring(inicio, fin).trim()
}
