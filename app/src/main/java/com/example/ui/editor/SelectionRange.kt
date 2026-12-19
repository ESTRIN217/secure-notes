package com.example.ui.editor

/**
 * La selección como rango ordenado (spec 071).
 *
 * Un IME puede informar la selección con el cursor antes que el ancla (`start > end`): GBoard lo
 * hace al seleccionar hacia atrás con sus flechas. El campo conserva esa dirección para moverse,
 * pero lo que sale hacia la barra de formato y el asistente es el **rango**, y un rango invertido
 * se lee como vacío en todo lo que hace `substring(first, last)`.
 *
 * Es pura a propósito: la decisión se prueba en JVM sin levantar interfaz.
 */
fun orderedSelection(start: Int, end: Int): IntRange =
    minOf(start, end)..maxOf(start, end)
