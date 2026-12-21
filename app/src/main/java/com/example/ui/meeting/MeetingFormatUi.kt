package com.example.ui.meeting

import com.example.data.model.MeetingFormat

/**
 * Formatos resueltos y sus acciones, tal como los entrega la pantalla del editor (spec 080).
 *
 * La nota de cada formato es la fuente de la instrucción; esta pieza solo transporta el catálogo
 * ya resuelto y los callbacks, para que el bloque no toque la base de datos.
 */
data class MeetingFormatUi(
    val formats: List<MeetingFormat> = emptyList(),
    val defaultId: String = "",
    val onSetDefault: (String) -> Unit = {},
    val onOpen: (MeetingFormat) -> Unit = {},
    val onAdd: () -> Unit = {}
)
