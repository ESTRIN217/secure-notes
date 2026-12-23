package com.example.data.model

/**
 * Las etiquetas que se pintan en la fila de filtros de la lista principal.
 *
 * Las de la app ([MeetingTags]) solo aparecen mientras alguna nota de la sección las lleve: se
 * añaden cuando faltan en la tabla y se ocultan cuando no las usa nadie, para no ofrecer filtros
 * que no llevan a ningún sitio. El resto de etiquetas se pinta tal cual.
 *
 * **Pura**: se decide sin `Context` para poder probarla en JVM.
 */
fun visibleTagFilters(tags: List<Tag>, notes: List<Note>): List<Tag> {
    val used = notes.flatMapTo(mutableSetOf()) { it.parseTags() }
    val visible = tags.filter { tag -> tag.name !in MeetingTags.all || tag.name in used }
    val missing = MeetingTags.all
        .filter { name -> name in used && visible.none { it.name == name } }
        .map { name -> Tag(name, MeetingTags.defaultColor(name)) }
    return visible + missing
}
