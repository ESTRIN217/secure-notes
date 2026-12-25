package com.example.data.ai

import com.example.util.RichTextConverter

/**
 * Texto de una nota para usarlo como instrucciones de la IA (spec 095).
 *
 * Incluye el título si lo hay y el cuerpo convertido a texto plano con el conversor de siempre:
 * los adjuntos no viajan y los bloques dejan sus marcas de lista o cita. [content] es el
 * contenido tal como lo guarda el editor (bloques serializados o markup antiguo).
 */
fun noteAsInstructions(title: String, content: String): String {
    val body = RichTextConverter.contentToPlainText(content).trim()
    val heading = title.trim()
    return when {
        heading.isEmpty() -> body
        body.isEmpty() -> heading
        else -> "$heading\n\n$body"
    }
}
