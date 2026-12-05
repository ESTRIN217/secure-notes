package com.example.data.ai.agent

/**
 * Emite el texto del campo `final` mientras llegan tokens (spec 051, RF-435, RNF-255). Como la
 * gramática obliga a JSON, el burbujeo no puede esperar al objeto completo; este decodificador
 * guarda los escapes a medias y solo entrega caracteres completos y legibles. Sin Android ni reloj.
 */
class JsonStringStreamDecoder {

    private enum class Estado { CLAVE, TEXTO, ESCAPE, UNICODE, FIN }

    private val clave = StringBuilder()
    private val hex = StringBuilder()
    private var estado = Estado.CLAVE

    /** Devuelve solo los caracteres nuevos y legibles de este trozo. */
    fun accept(chunk: String): String {
        val salida = StringBuilder()
        for (ch in chunk) {
            when (estado) {
                Estado.CLAVE -> {
                    clave.append(ch)
                    if (clave.length > MAX_CLAVE) clave.delete(0, clave.length - MAX_CLAVE)
                    if (yaEmpezo()) continue
                }
                Estado.TEXTO -> texto(ch, salida)
                Estado.ESCAPE -> escape(ch, salida)
                Estado.UNICODE -> unicode(ch, salida)
                Estado.FIN -> Unit
            }
        }
        return salida.toString()
    }

    /** Descarta un escape incompleto: nunca se publica media secuencia. */
    fun finish(): String {
        estado = Estado.FIN
        clave.setLength(0)
        hex.setLength(0)
        return ""
    }

    private fun yaEmpezo(): Boolean {
        val texto = clave.toString()
        val inicio = texto.indexOf(CLAVE)
        if (inicio < 0) return false
        val dosPuntos = texto.indexOf(':', inicio + CLAVE.length)
        if (dosPuntos < 0) return false
        val comilla = texto.indexOf('"', dosPuntos + 1)
        if (comilla < 0) return false
        if (texto.substring(dosPuntos + 1, comilla).any { !it.isWhitespace() }) return false
        clave.setLength(0)
        estado = Estado.TEXTO
        return true
    }

    private fun texto(ch: Char, salida: StringBuilder) {
        when (ch) {
            '"' -> estado = Estado.FIN
            '\\' -> estado = Estado.ESCAPE
            else -> if (ch >= ' ') salida.append(ch)
        }
    }

    private fun escape(ch: Char, salida: StringBuilder) {
        when (ch) {
            'u' -> {
                hex.setLength(0)
                estado = Estado.UNICODE
            }
            '"', '\\', '/' -> salida.append(ch).also { estado = Estado.TEXTO }
            'b' -> salida.append('\b').also { estado = Estado.TEXTO }
            'f' -> salida.append('\u000C').also { estado = Estado.TEXTO }
            'n' -> salida.append('\n').also { estado = Estado.TEXTO }
            'r' -> salida.append('\r').also { estado = Estado.TEXTO }
            't' -> salida.append('\t').also { estado = Estado.TEXTO }
            else -> estado = Estado.TEXTO
        }
    }

    private fun unicode(ch: Char, salida: StringBuilder) {
        if (!ch.isDigit() && ch !in 'a'..'f' && ch !in 'A'..'F') {
            estado = Estado.TEXTO
            return
        }
        hex.append(ch)
        if (hex.length == LONGITUD_HEX) {
            salida.append(hex.toString().toInt(16).toChar())
            estado = Estado.TEXTO
        }
    }

    private companion object {
        const val CLAVE = "\"final\""
        const val MAX_CLAVE = 128
        const val LONGITUD_HEX = 4
    }
}
