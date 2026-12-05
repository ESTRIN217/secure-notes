package com.example.data.ai.agent

/**
 * Catálogo que se inyecta al modelo on-device (spec 051, RF-437). Debe salir de las mismas specs que
 * se anuncian a Ollama: si el catálogo está vacío, un modelo pequeño inventa nombres de herramienta
 * y el bucle acaba en un error tras error sin respuesta final. Función pura, sin Android ni red.
 */
fun filterSpecsByName(specs: List<Map<String, Any>>, names: List<String>): List<Map<String, Any>> =
    specs.filter { spec ->
        val nombre = (spec["function"] as? Map<*, *>)?.get("name")?.toString().orEmpty()
        nombre in names
    }

fun agentToolCatalog(specs: List<Map<String, Any>>): String = specs.joinToString("\n") { spec ->
    val funcion = spec["function"] as? Map<*, *>
    val nombre = funcion?.get("name")?.toString().orEmpty()
    val descripcion = funcion?.get("description")?.toString().orEmpty()
    val propiedades = (funcion?.get("parameters") as? Map<*, *>)?.get("properties") as? Map<*, *>
    val argumentos = propiedades?.keys?.joinToString(", ").orEmpty()
    "$nombre: $descripcion [args: $argumentos]"
}
