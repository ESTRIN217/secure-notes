package com.example.crash

/**
 * Un cierre que el sistema vio y que el manejador de excepciones no puede ver (spec 020): un ANR,
 * un crash nativo, una señal o una muerte por falta de memoria.
 *
 * Es un dato **puro** (sin `android`) para que la decisión de cuál informar y cómo se escribe se
 * pruebe sin `Context` ni Robolectric. Quien lo construye desde `ApplicationExitInfo` es
 * [SystemExitReports].
 */
data class SalidaDelSistema(
    /** Tipo legible del cierre: `ANR`, `Native crash`, … Ya en inglés, como el resto del informe. */
    val motivo: String,
    /** Cuándo murió el proceso, en milisegundos de época. */
    val marcaTiempo: Long,
    /** Lo que el sistema cuenta del cierre; puede venir vacío. */
    val descripcion: String,
    /** La traza del sistema (ANR, tombstone…), o `null` si no la conservó. */
    val traza: String?
)

object SalidasDelSistema {

    const val SIN_TRAZA = "The system did not keep a trace for this exit."

    /**
     * La salida más nueva que no se ha informado todavía, o `null` si no hay ninguna.
     *
     * Gana la última porque el informe guarda **solo el último fallo** (caso límite 1 de la spec):
     * de los varios cierres que pueda haber entre dos arranques, lo que el usuario necesita ver es
     * el más reciente.
     */
    fun elegirLaUltima(salidas: List<SalidaDelSistema>, ultimaVista: Long): SalidaDelSistema? =
        salidas.filter { it.marcaTiempo > ultimaVista }.maxByOrNull { it.marcaTiempo }

    /** Texto que va al informe: la descripción del sistema delante y su traza detrás. */
    fun trazaDe(salida: SalidaDelSistema): String = buildString {
        if (salida.descripcion.isNotBlank()) {
            appendLine(salida.descripcion)
            appendLine()
        }
        append(salida.traza?.takeIf { it.isNotBlank() } ?: SIN_TRAZA)
    }
}
