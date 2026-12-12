package com.example.data.ai

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Invariantes de fuentes del agente (spec 051, RF-443, RNF-252, RNF-254). No cambian ninguna salida
 * de una prueba de comportamiento: por eso se lee el código, igual que `BackupSettingsInvariantsTest`.
 * JUnit 5 puro, sin Robolectric.
 */
class AgentInvariantsTest {

    private val viewModel = File("src/main/java/com/example/ui/viewmodel/AiViewModel.kt")

    private companion object {
        val CLAVES = listOf(
            "agent_thinking", "agent_tool_call", "agent_observation",
            "agent_rejected", "agent_limit_reached", "agent_confirm_title",
            "agent_confirm_title_edit",
            "agent_confirm_approve", "agent_confirm_reject", "agent_empty_answer", "agent_date_pattern", "agent_time_template", "agent_datetime_template"
        )
        val LOCALES = listOf(
            "values", "values-en-rGB", "values-es-rVE", "values-pt-rBR", "values-fr",
            "values-it", "values-es-rES", "values-pt-rPT", "values-b+es+419"
        )
    }

    @Test
    fun `siguen siendo seis herramientas registradas`() {
        val fuente = viewModel.readText()
        assertEquals(6, fuente.lineSequence().count { it.trimStart().startsWith("register(") })
    }

    @Test
    fun `get_note sin argumentos no devuelve null`() {
        val vm = sinComentariosNiTextos(viewModel.readText())
        assertTrue(vm.contains("buscarNotas(consulta)"))
        assertFalse(vm.contains("\"Note not found: 'null'"))
    }

    @Test
    fun `get_note acepta titulos ademas del id`() {
        val spec = File("src/main/java/com/example/data/ai/tools/GetNoteTool.kt").readText()
        val vm = sinComentariosNiTextos(viewModel.readText())
        assertTrue(spec.contains("string or integer"))
        assertTrue(vm.contains("findNoteId("))
        assertFalse(vm.contains("Invalid note_id"))
    }

    @Test
    fun `get_info expone las versiones sin identificadores`() {
        val nativo = File("../lib/src/main/cpp/ai_chat.cpp").readText()
        val formato = File("src/main/java/com/example/data/ai/DateTimeToolFormat.kt").readText()
        assertTrue(nativo.contains("nativeLlamaVersion"))
        assertTrue(formato.contains("appVersion"))
        assertTrue(formato.contains("llamaCpp"))
        assertFalse(formato.contains("imei"))
        assertFalse(formato.contains("\"cwd\""))
    }

    @Test
    fun `la traza no lleva titulo ni etiqueta de respuesta`() {
        val fuente = File("src/main/java/com/example/ui/chat/AgentTraceTimeline.kt").readText()
        assertFalse(fuente.contains("agent_trace_title"))
        assertFalse(fuente.contains("agent_answer"))
    }

    @Test
    fun `la traza se guarda en la conversacion con migracion aditiva`() {
        val entidad = File("src/main/java/com/example/data/local/ConversationEntity.kt").readText()
        val base = File("src/main/java/com/example/data/local/NoteDatabase.kt").readText()
        assertTrue(entidad.contains("agentStepsJson"))
        assertTrue(base.contains("version = 12"))
        assertTrue(base.contains("MIGRATION_11_12"))
        assertTrue(base.contains("ALTER TABLE conversations ADD COLUMN agentStepsJson TEXT"))
    }

    @Test
    fun `la confirmacion es un dialogo modal y no una tarjeta`() {
        val fichero = File("src/main/java/com/example/ui/chat/AgentConfirmationDialog.kt")
        assertTrue(fichero.exists(), "Falta el diálogo de confirmación")
        val codigo = fichero.readText()
        assertTrue(codigo.contains("AlertDialog("))
        assertFalse(codigo.contains("Card("))
        assertFalse(File("src/main/java/com/example/ui/chat/AgentConfirmationCard.kt").exists())
    }

    @Test
    fun `el catalogo de herramientas no se limita a Ollama`() {
        val codigo = sinComentariosNiTextos(viewModel.readText())
        assertFalse(codigo.contains("toolRegistry.isNotEmpty() && _backend.value == AiBackend.OLLAMA"))
        assertTrue(codigo.contains("agentToolCatalog(toolSpecs)"))
    }

    @Test
    fun `el ViewModel no reescribe el protocolo antiguo ni el bucle`() {
        val codigo = sinComentariosNiTextos(viewModel.readText())
        assertFalse(codigo.contains("TOOL_CALLS:"), "El round-trip de texto fue sustituido por AgentLoop")
        assertEquals(1, Regex("AgentLoop\\(").findAll(codigo).count())
    }

    @Test
    fun `el modelo no se instancia fuera de su anfitrion`() {
        val codigo = sinComentariosNiTextos(viewModel.readText())
        assertFalse(codigo.contains("LlamaCppEngine("))
        assertFalse(codigo.contains("InferenceEngineImpl("))
        assertTrue(codigo.contains("aiModelHost"))
    }

    @Test
    fun `la ventana del motor sigue siendo la constante 8192`() {
        val fuente = File("src/main/java/com/example/ui/chat/ContextUsage.kt").readText()
        assertTrue(fuente.contains("LLAMA_CPP_CONTEXT_TOKENS = 8192"))
        assertFalse(fuente.contains("context_length"))
    }

    @Test
    fun `las piezas del agente no tocan Room ni persistencia`() {
        val carpeta = File("src/main/java/com/example/data/ai/agent")
        assertTrue(carpeta.exists())
        carpeta.listFiles { it.extension == "kt" }?.forEach { fichero ->
            val codigo = sinComentariosNiTextos(fichero.readText())
            assertFalse(codigo.contains("androidx.room"), "${fichero.name} no debe depender de Room")
            assertFalse(codigo.contains("File("), "${fichero.name} no debe escribir ficheros")
        }
    }

    @Test
    fun `las claves del agente estan en los nueve locales`() {
        LOCALES.forEach { locale ->
            val ruta = "src/main/res/$locale/strings.xml"
            val fuente = File(ruta)
            assertTrue(fuente.exists(), "Falta $ruta")
            val texto = fuente.readText()
            CLAVES.forEach { clave ->
                assertTrue(texto.contains("name=\"$clave\""), "$ruta no tiene $clave")
            }
        }
    }

    /** Quita comentarios y literales para que un KDoc que nombra `TOOL_CALLS:` no cuente como código. */
    private fun sinComentariosNiTextos(texto: String): String {
        val sinBloques = Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL).replace(texto, " ")
        return sinBloques.split("\n").joinToString("\n") { linea ->
            val limpia = StringBuilder()
            var enTexto = false
            var i = 0
            while (i < linea.length) {
                val c = linea[i]
                when {
                    enTexto && c == '\\' -> i++
                    enTexto && c == '"' -> enTexto = false
                    !enTexto && c == '"' -> enTexto = true
                    !enTexto && c == '/' && i + 1 < linea.length && linea[i + 1] == '/' -> break
                    !enTexto -> limpia.append(c)
                }
                i++
            }
            limpia.toString()
        }
    }
}
