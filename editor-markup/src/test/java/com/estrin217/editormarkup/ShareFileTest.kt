package com.estrin217.editormarkup

import com.estrin217.editormarkup.utils.ShareFile
import com.estrin217.editormarkup.utils.nombreSeguroParaCompartir
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

/**
 * Instantánea que se comparte como archivo (spec 092, RF-1037, RNF-482).
 *
 * Pruebas JVM puras: escriben en un directorio temporal real y no necesitan `Robolectric`.
 */
class ShareFileTest {

    @TempDir
    lateinit var cache: File

    @Test
    fun `el nombre conserva el archivo y quita las rutas`() {
        assertEquals("Main.kt", nombreSeguroParaCompartir("src/main/Main.kt", "script"))
        assertEquals("datos.json", nombreSeguroParaCompartir("C:\\tmp\\datos.json", "script"))
        assertEquals("nota.txt", nombreSeguroParaCompartir("  nota.txt  ", "script"))
    }

    @Test
    fun `un nombre vacio o de escape cae al nombre por defecto`() {
        assertEquals("script", nombreSeguroParaCompartir("", "script"))
        assertEquals("script", nombreSeguroParaCompartir("   ", "script"))
        assertEquals("script", nombreSeguroParaCompartir(".", "script"))
        assertEquals("script", nombreSeguroParaCompartir("..", "script"))
    }

    @Test
    fun `escribir la instantanea guarda el contenido en utf8 bajo share`() {
        val archivo = ShareFile.escribirInstantanea(cache, "src/Main.kt", "val mensaje = \"mañana\"")

        assertEquals("Main.kt", archivo.name)
        assertEquals(File(cache, "share").canonicalFile, requireNotNull(archivo.parentFile).canonicalFile)
        assertEquals("val mensaje = \"mañana\"", archivo.readText(Charsets.UTF_8))
    }

    @Test
    fun `compartir dos veces el mismo nombre conserva el contenido mas reciente`() {
        val primero = ShareFile.escribirInstantanea(cache, "script.sh", "echo viejo")
        val segundo = ShareFile.escribirInstantanea(cache, "script.sh", "echo nuevo")

        assertEquals(primero.canonicalFile, segundo.canonicalFile)
        assertEquals("echo nuevo", segundo.readText(Charsets.UTF_8))
    }
}
