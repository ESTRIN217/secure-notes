package com.example.data.model

/**
 * Lectura y escritura de una reunión dentro de su nota (spec 080, enmienda 080b).
 *
 * La nota enlazada es la fuente de verdad; estas funciones puras encuentran el bloque dueño y
 * lo actualizan sin tocar el resto de la nota ni sus adjuntos.
 */
object MeetingNoteContent {

    /** La reunión guardada en la nota, prefiriendo el bloque dueño, o `null` si no hay. */
    fun meetingIn(content: String): MeetingNote? {
        val block = ownerBlock(blocksOf(content)) ?: return null
        return MeetingNote.fromJson(block.meta[MeetingNote.META_KEY])
    }

    /** Contenido de la nota con la reunión actualizada, o `null` si no hay bloque que la guarde. */
    fun update(content: String, meeting: MeetingNote): String? {
        val (textPart, attachments) = parseNoteContentAndAttachments(content)
        val blocks = DataBlock.deserialize(textPart) ?: return null
        val index = ownerIndex(blocks)
        if (index < 0) return null
        val updated = blocks.toMutableList().apply {
            this[index] = this[index].copy(
                meta = this[index].meta + (MeetingNote.META_KEY to meeting.serialize())
            )
        }
        return createRawContent(DataBlock.serialize(updated), attachments)
    }

    private fun blocksOf(content: String): List<DataBlock> =
        DataBlock.deserialize(parseNoteContentAndAttachments(content).first) ?: emptyList()

    private fun ownerBlock(blocks: List<DataBlock>): DataBlock? {
        val index = ownerIndex(blocks)
        return if (index >= 0) blocks[index] else null
    }

    private fun ownerIndex(blocks: List<DataBlock>): Int {
        val owner = blocks.indexOfFirst { it.type == BlockType.MEETING && MeetingLink.isOwner(it.meta) }
        return if (owner >= 0) owner else blocks.indexOfFirst { it.type == BlockType.MEETING }
    }
}
