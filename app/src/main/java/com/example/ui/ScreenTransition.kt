package com.example.ui

/**
 * Qué transición merece un cambio de pantalla (spec 075).
 *
 * El par lista ↔ editor es el único con animación propia; el resto de destinos conserva la
 * genérica. Es puro para poder probarlo en JVM: `Screen` es una clase sellada normal y sus
 * métodos `@Composable` no se ejecutan al instanciarla.
 */
fun isMainEditorPair(from: Screen, to: Screen): Boolean =
    (from is Screen.MainList && to is Screen.NoteEditor) ||
        (from is Screen.NoteEditor && to is Screen.MainList)

/**
 * Dirección del deslizamiento: 1 adelante (la pantalla nueva entra por la derecha) y -1 al
 * volver atrás (entra por la izquierda).
 */
fun slideDirection(isBackNavigation: Boolean): Int = if (isBackNavigation) -1 else 1
