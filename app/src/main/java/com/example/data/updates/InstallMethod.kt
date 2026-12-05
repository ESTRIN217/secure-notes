package com.example.data.updates

/** Método de instalación de la actualización ya descargada (enmienda a la spec 049). */
enum class InstallMethod {
    ANDROID,
    ROOT,
    SHIZUKU;

    companion object {
        /** Valor guardado desconocido o ausente → instalador del sistema. */
        fun from(value: String?): InstallMethod =
            entries.firstOrNull { it.name == value?.uppercase() } ?: ANDROID
    }
}
