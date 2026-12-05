package com.example.ui.settings

/**
 * Pila de navegación de ajustes (enmienda a la spec 049): guarda los `extraValue` de los destinos
 * visitados para que atrás vuelva a la pantalla anterior antes de cerrar ajustes.
 * Pura y sin `android`: se prueba en JVM (RNF-210).
 */

/** Apila el destino actual si no es ya la cima (evita duplicados al reentrar). */
fun pushBackStack(stack: List<String>, current: String): List<String> =
    if (stack.lastOrNull() == current) stack else stack + current

/** Devuelve la pila restante y el destino anterior, o `null` si no hay a dónde volver. */
fun popBackStack(stack: List<String>): Pair<List<String>, String?> =
    if (stack.isEmpty()) stack to null else stack.dropLast(1) to stack.last()
