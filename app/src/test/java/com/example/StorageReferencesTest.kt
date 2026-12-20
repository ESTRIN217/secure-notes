package com.example

import com.example.data.storage.estaReferenciada
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Pruebas de la protección de rutas frente a la limpieza de almacenamiento.
 *
 * Puras: la decisión no necesita `Context` ni Robolectric.
 */
class StorageReferencesTest {

    @Test
    fun `una ruta referenciada esta protegida`() {
        assertTrue(estaReferenciada("/files/crash", setOf("/files/crash")))
    }

    @Test
    fun `todo lo que cuelga de una carpeta protegida tambien`() {
        val referencias = setOf("/files/crash")

        assertTrue(estaReferenciada("/files/crash/last_crash.txt", referencias))
        assertTrue(estaReferenciada("/files/crash/seen_exits.txt", referencias))
    }

    @Test
    fun `un nombre que solo empieza igual NO se protege`() {
        assertFalse(estaReferenciada("/files/crash_otra_cosa/informe.txt", setOf("/files/crash")))
    }

    @Test
    fun `una ruta ajena no esta protegida`() {
        assertFalse(estaReferenciada("/files/attachment_1.png", setOf("/files/crash")))
    }
}
