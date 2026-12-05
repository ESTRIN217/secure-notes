package com.example.data.ai.tools

import com.example.data.ai.ToolSpec

/**
 * Herramienta del grupo Browser (spec 043 RF-311/312, enmendada por spec 051 RF-454): sin
 * parámetros, devuelve nombre y versión de la app, SO, y las versiones de llama.cpp y Ollama
 * cuando están disponibles. Descripción en inglés, dato de protocolo (D6 de la 042); sin cwd.
 */
object GetInfoTool {
    val spec = ToolSpec(
        name = "get_info",
        description = "Returns runtime info: app name and version, Android version, and llama.cpp / Ollama versions when available.",
        parameters = emptyList()
    )
}
