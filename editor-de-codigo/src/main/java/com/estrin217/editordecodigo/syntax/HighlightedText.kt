package com.estrin217.editordecodigo.syntax

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle

/**
 * Los estilos del último resaltado, aplicados al texto de **ahora**.
 *
 * El resaltado se calcula fuera del hilo principal y puede llegar un instante tarde: entre que el
 * usuario teclea y el resultado nuevo está listo, el campo tiene que seguir pintando el texto actual.
 * Reutilizar los estilos anteriores tal cual sería incorrecto (sus rangos pueden pasarse del texto),
 * y pintar el texto plano haría parpadear el color en cada tecla. Esta es la decisión intermedia, y
 * por eso es **pura** y se prueba sin hilo ni `Context`.
 *
 * Nunca cambia el texto: el resultado siempre es [texto] con más o menos estilos.
 */
fun estilosVigentes(texto: AnnotatedString, ultimo: AnnotatedString?): AnnotatedString {
    if (ultimo == null) return texto
    if (ultimo.text == texto.text) return ultimo
    val recortados = ultimo.spanStyles.mapNotNull { recortar(it, texto.length) }
    return AnnotatedString(
        text = texto.text,
        spanStyles = texto.spanStyles + recortados,
        paragraphStyles = texto.paragraphStyles
    )
}

/** El mismo estilo acotado al texto actual, o `null` si ya no cae dentro. */
private fun recortar(
    tramo: AnnotatedString.Range<SpanStyle>,
    maximo: Int
): AnnotatedString.Range<SpanStyle>? {
    if (tramo.start >= maximo) return null
    val fin = minOf(tramo.end, maximo)
    if (fin <= tramo.start) return null
    return AnnotatedString.Range(tramo.item, tramo.start, fin)
}
