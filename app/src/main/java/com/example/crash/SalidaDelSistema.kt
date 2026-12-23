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

/** Tipo de cierre del sistema, sin depender de los enteros de `ApplicationExitInfo`. */
enum class TipoDeSalida {
    ANR, CRASH, CRASH_NATIVE, SIGNALED, LOW_MEMORY,
    EXCESSIVE_RESOURCE_USAGE, DEPENDENCY_DIED, INITIALIZATION_FAILURE, OTHER
}

object SalidasDelSistema {

    const val SIN_TRAZA = "The system did not keep a trace for this exit."

    /** `SIGKILL`: muerte forzada del proceso (asesino de memoria, «matar app»). No es un fallo. */
    const val SENAL_SIGKILL = 9

    /**
     * Motivo legible si esa salida merece un informe, o `null` si no.
     *
     * Se informa lo que puede ser un fallo de la app: crash de app, crash nativo, ANR (el diálogo
     * «la app no responde» que sí se ve), fallo de inicialización y señales distintas de `SIGKILL`.
     * **No** se informa la muerte por falta de memoria ni una señal `SIGKILL`: el sistema cerrando
     * la app no es un fallo suyo, y meterlo en la bandeja convierte el aviso en ruido.
     */
    fun motivoInformable(tipo: TipoDeSalida, senal: Int = 0): String? = when (tipo) {
        TipoDeSalida.CRASH -> "App crash"
        TipoDeSalida.CRASH_NATIVE -> "Native crash"
        TipoDeSalida.ANR -> "ANR"
        TipoDeSalida.INITIALIZATION_FAILURE -> "Initialization failure"
        TipoDeSalida.SIGNALED -> when {
            senal == SENAL_SIGKILL -> null
            senal > 0 -> "Killed by signal ($senal)"
            else -> "Killed by signal"
        }
        TipoDeSalida.LOW_MEMORY,
        TipoDeSalida.EXCESSIVE_RESOURCE_USAGE,
        TipoDeSalida.DEPENDENCY_DIED,
        TipoDeSalida.OTHER -> null
    }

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

    /**
     * Deja solo lo imprimible de una traza del sistema.
     *
     * El tombstone de un crash nativo llega como protobuf: bytes binarios mezclados con los textos
     * útiles. Sin esto el informe no se puede ni copiar ni pegar en una incidencia. Se conserva
     * ASCII imprimible, tabulador y salto de línea, y cada racha de ruido se vuelve un espacio.
     *
     * **Pura** y sin `android`: se prueba con textos de verdad.
     */
    fun textoImprimible(texto: String): String = buildString(texto.length) {
        var ruido = false
        for (c in texto) {
            when {
                c == '\n' || c == '\t' -> {
                    append(c)
                    ruido = false
                }
                c in ' '..'~' -> {
                    append(c)
                    ruido = false
                }
                !ruido && c != '\r' -> {
                    append(' ')
                    ruido = true
                }
            }
        }
    }
}
