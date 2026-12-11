package com.example.ui

/**
 * Divide [items] en grupos consecutivos: un elemento que cumple [startsGroup] abre grupo nuevo
 * (y pasa a ser su primer elemento). Un divisor en la primera posición no crea un grupo vacío.
 *
 * Spec 053, RF-475. Es genérica a propósito: la prueba la ejercita con cadenas y no arrastra
 * Compose ni `BlockSheetAction` al test JVM.
 */
internal fun <T> groupByDivider(items: List<T>, startsGroup: (T) -> Boolean): List<List<T>> {
    val groups = mutableListOf<List<T>>()
    var current = mutableListOf<T>()
    for (item in items) {
        if (startsGroup(item) && current.isNotEmpty()) {
            groups.add(current)
            current = mutableListOf()
        }
        current.add(item)
    }
    if (current.isNotEmpty()) {
        groups.add(current)
    }
    return groups
}
