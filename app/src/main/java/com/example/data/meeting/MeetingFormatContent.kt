package com.example.data.meeting

import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import com.example.data.model.createRawContent
import com.example.data.model.parseNoteContentAndAttachments
import com.example.util.RichTextConverter

/**
 * Qué parte del contenido de una nota de formato es instrucción para la IA (spec 080).
 *
 * La nota de formato es una nota normal que el usuario edita, así que su texto incluye cosas
 * que no son instrucciones: el H1 que repite el título (que ya se pasa aparte) y los callouts,
 * que son mensajes para el usuario (el `<aside>` de las plantillas). Ninguno viaja al modelo.
 */
fun formatInstruction(content: String, title: String): String {
    val (rawText, _) = parseNoteContentAndAttachments(content)
    val blocks = blocksOf(rawText).filterNot { it.type == BlockType.CALLOUT }
    return RichTextConverter.blocksToPlainText(withoutDuplicateTitle(blocks, title))
}

/**
 * Contenido de la nota sin el H1 inicial que repite su título, o `null` si no hay nada que reparar.
 *
 * Las notas de formato antiguas nacieron con `# <nombre>` además del título en su campo: al
 * abrirlas se quita una sola vez. Solo se toca el **primer** bloque y solo si su texto coincide
 * con el título; un H1 distinto es contenido del usuario y se queda. Los adjuntos se conservan.
 */
fun contentWithoutDuplicateTitle(content: String, title: String): String? {
    val (rawText, attachments) = parseNoteContentAndAttachments(content)
    val blocks = blocksOf(rawText)
    if (!isDuplicateTitle(blocks.firstOrNull(), title)) return null
    return createRawContent(DataBlock.serialize(blocks.drop(1)), attachments)
}

private fun blocksOf(rawText: String): List<DataBlock> =
    RichTextConverter.contentToBlocks(rawText) ?: DataBlock.migrateLegacyContent(rawText)

private fun withoutDuplicateTitle(blocks: List<DataBlock>, title: String): List<DataBlock> =
    if (isDuplicateTitle(blocks.firstOrNull(), title)) blocks.drop(1) else blocks

private fun isDuplicateTitle(block: DataBlock?, title: String): Boolean {
    if (block?.type != BlockType.HEADING1) return false
    val text = RichTextConverter.segmentsToPlainText(block.ensureSegments()).trim()
    return text.isNotEmpty() && text.equals(title.trim(), ignoreCase = true)
}
