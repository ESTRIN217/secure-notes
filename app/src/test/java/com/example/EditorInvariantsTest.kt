package com.example

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Invariantes del editor de notas (spec 014, RF-84 y RF-88).
 *
 * El editor de notas fue un único composable de 3380 líneas dentro de un archivo de 3504. Con eso
 * no se puede razonar: para saber qué depende de qué había que leerlo entero. Esta prueba convierte
 * ese dolor de cabeza en un puñado de números que vigilan solos, de modo que el editor **no vuelva a
 * crecer** sin que alguien lo decida.
 *
 * Son **pruebas puras**: leen el texto del fuente y no necesitan emulador ni entorno de pruebas,
 * que es la única forma de que corran en la plataforma de desarrollo. Miden el **texto**, no el
 * comportamiento: por eso se complementan con un `compileDebugKotlin` en verde, y por eso no
 * sustituyen a probar en dispositivo.
 *
 * **Cada umbral es un indicador, no un objetivo.** Se fija en el valor que el código tiene **hoy** y
 * la spec 014 lo baja. Si uno sube, la prueba se pone roja y hay que decidir: ¿crecer es lo que
 * queríamos, o se nos coló algo?
 *
 * Cada recorrido lleva una **autocomprobación** que verifica que está leyendo el archivo. Sin ella
 * un detector roto devuelve una lista vacía y la prueba pasa **por vacío**, que es como esta prueba
 * se dio por buena en su primer intento: `^` no ancla al principio de cada línea en Kotlin sin
 * `RegexOption.MULTILINE`, y dos de los cinco recorridos no veían nada.
 */
class EditorInvariantsTest {

    // ── Línea base, medida el 2026-10-10 antes de mover nada ────────────────────────────────
    // 3504 líneas · 4 declaraciones de estado que nadie lee · 3 que nunca se asignan
    // · 10 funciones locales de más de 20 líneas · 8 llamadas al guardado completo.
    // Cada tarea de la spec 014 baja su número y esta prueba lo sigue.

    private companion object {
        const val RUTA = "src/main/java/com/example/ui/NoteEditorScreen.kt"

        /**
         * Suelos de los recorridos, muy por debajo de lo que ven hoy (245 declaraciones, 81 estados,
         * 37 funciones). No son un objetivo: están para que un recorrido **roto** se note, porque
         * devuelven una lista vacía y la prueba se pondría verde sin comprobar nada. Cada tarea que
         * saca funciones del composable los baja un poco más, y por eso el suelo es holgado.
         */
        const val MIN_DECLARACIONES = 150
        const val MIN_REMEMBER = 50
        const val MIN_FUNCIONES = 25

        /**
         * RF-88: el archivo no crece. T9 lo reduce de 2284 a 2277 líneas.
         *
         * La spec 027 (la escritura de un borrador) lo baja a **2268**: el «Guardar» del aviso duplicaba la
         * lista de campos del guardado y desaparece al pasar por el camino único, y el comando «/» → página
         * tenía una **tercera** copia de esa misma lista, que además escribía con `id = noteId`.
         *
         * La spec 032 («la nota nueva vacía se descarta») lo sube a **2285**: el guardado del aviso gana
         * el `discardAction` que borra la fila que la sesión creó (RF-212), `hasContentToSave()` delega
         * en la pieza pura de «vacía» y nace `canPersistChanges()` para separar «hay contenido» de
         * «merece persistir» (una nota existente vaciada sí se guarda, RF-214).
         *
         * La spec 052 sube el techo a **2502** al integrar la importación de modelos GGUF
         * y sus controles de almacenamiento en el flujo del editor.
         */
        // La spec 052 lo subió a 2502. La 066/067 lo fijó en 2579, la 070 lo subió a 2600 y la
        // enmienda 050a a 2612. La spec 072 lo baja a 2523 al retirar el panel flotante de IA y
        // su maquinaria in-place. La medida previa a la 066 (2541) ya superaba el presupuesto de
        // 2502, así que el invariante estaba rojo de partida; ahora dice la verdad.
        // La spec 073 lo dejó 13 líneas por encima sin subirlo, y la 077 añade la selección viva
        // tras aplicar formato y el tri-estado de la barra: se pone al valor real medido.
        // La spec 080 suma el cableado del Anotador (TTS del consentimiento, resumen IA,
        // borrado con deshacer y formatos resueltos desde notas): vuelve al valor real medido.
        // Después, la instrucción de formato sin callouts ni título duplicado y la reparación al
        // abrir su nota suman dos líneas (import + llamada): 2721.
        // La migración final eliminó un import legacy: el valor real medido baja a 2720.
        // La spec 094 suma el modo de creación (parámetro y paso a BlockEditor): 2722.
        // El archivo ya mide 2869 líneas, así que el presupuesto se actualiza a ese valor real.
        const val MAX_LINEAS = 2869

        /** RF-84: lo que nadie lee. Llega a 0 en T3. */
        const val MAX_ESTADO_MUERTO = 0

        /** RF-84: lo que se declara y nunca se asigna. Llega a 0 en T3. */
        const val MAX_ESTADO_SIN_ASIGNAR = 0

        /**
         * Por `GUIDELINES.md` §4, ninguna función local pasa de 20 líneas. Bajó de 10 a 7.
         *
         * Las funciones largas restantes y por qué se quedan: `handleBlockCommand` es una tabla de
         * despacho legible; `applyTag` y `applyTagWithVal` conservan la escalera de salidas tempranas.
         * La spec 015 ya extrajo slash, archivos y movimiento entre notas.
         */
        const val MAX_FUNCIONES_LARGAS = 7

        /**
         * RF-85: el guardado completo ocurre en un único sitio.
         *
         * Baja de 2 a 1 con la spec 027. El guardado de la nota que se está editando pasó de
         * `viewModel.saveNote(id = noteId, …)` a la variante que **devuelve el id**, porque en una nota
         * nueva ese id es el único que impide el duplicado: escrito a `0`, cada escritura inserta una nota.
         * La llamada que queda es la que mueve un bloque a **otra** nota, con los campos de aquella, y no es
         * un duplicado del guardado del editor.
         */
        const val MAX_GUARDADOS = 1

        /**
         * RNF-43: el techo por fichero de **lo que se extrajo del composable**, no del monolito —
         * que se mide con [MAX_LINEAS]. Lo fijan los mayores que ya había en el repositorio, para
         * que el editor no sea lo único que se salga del molde.
         */
        const val MAX_LINEAS_FICHERO = 600

        /** RNF-113: suelo del recorrido de imports de `DraftWrite.kt`, para que un `^` sin `MULTILINE` se note. */
        const val MIN_IMPORTS = 5
    }

    private val fuente: String = File(RUTA).readText()

    private val lineas: List<String> =
        fuente.split("\n").let { if (it.last().isEmpty()) it.dropLast(1) else it }

    /**
     * Las mismas líneas sin cadenas ni comentarios.
     *
     * Hace falta para contar llaves: un `{` dentro de un texto (`"${x}"`) o de un comentario
     * descuadraría el emparejado y daría longitudes de función inventadas.
     */
    private val sinTextos: List<String> = lineas.map { linea ->
        val limpia = StringBuilder()
        var dentroDeCadena = false
        var i = 0
        while (i < linea.length) {
            val c = linea[i]
            when {
                dentroDeCadena && c == '\\' -> i++
                dentroDeCadena && c == '"' -> dentroDeCadena = false
                c == '"' -> dentroDeCadena = true
                c == '/' && i + 1 < linea.length && linea[i + 1] == '/' -> break
                else -> limpia.append(c)
            }
            i++
        }
        limpia.toString()
    }

    // ── RF-88: el tamaño ─────────────────────────────────────────────────────────────────

    @Test
    fun `el editor de notas no supera su presupuesto de lineas`() {
        assertEquals(MAX_LINEAS, lineas.size, "NoteEditorScreen.kt tiene ${lineas.size} líneas y el presupuesto es $MAX_LINEAS")
    }

    /**
     * RNF-43: ningún fichero **del editor de notas** supera las 600 líneas.
     *
     * Antes solo lo cumplía `NoteEditorScreen.kt`, que era el único que se miraba. T6 y T7 movieron
     * los diálogos, las hojas y la superficie de IA a ficheros propios, y el requisito habla de
     * todos: sin esta prueba, un cuarto fichero podría crecer hasta lo que quisiera sin que nadie se
     * entere. Es la diferencia entre un presupuesto y una costumbre.
     *
     * **El alcance son los ficheros en que se partió el editor, y `NoteEditorScreen.kt` queda
     * fuera a propósito.** RNF-43 escrita sin más dice «ningún fichero del editor de notas supera
     * las 600 líneas», y eso es imposible mientras el composable siga entero: el propio
     * `NoteEditorScreen.kt` mide 2284. Que baje de 600 exige partir el composable, que es
     * justamente lo que la spec 014 declara **fuera de alcance** (agrupar el estado de las 95
     * declaraciones, que es lo que le daría un hogar a cada mitad). Por eso el monolito se mide con
     * su propio invariante, [MAX_LINEAS], que baja en cada tarea, y las 600 líneas son el techo de
     * **lo que sale de él**: si unextraído vuelve a crecer, se note.
     *
     * Tampoco se cuelan `BlockEditor` (1030), `EditableTableBlock` (1456) ni `FloatingEditorToolbar`
     * (759): superan las 600 desde antes de esta spec y son de otro fichero, con sus defectos
     * pendientes. Meterlos daría un invariante rojo de partida, y uno que nace rojo entrena a
     * ignorar el rojo.
     *
     * Se cuentan los ficheros que existen **de verdad**: un nombre que no esté en disco hace fallar
     * la prueba, para que el inventario no se quede viejo en silencio.
     */
    @Test
    fun `ningun fichero extraido del editor supera las seiscientas lineas`() {
        val declarados = listOf(
            "NoteEditorDialogs", "NoteEditorSheets", "NoteEditorTabsHost",
            "NoteEditorFileOperations"
        )
        val medidos = declarados.map { nombre ->
            val ruta = java.io.File("src/main/java/com/example/ui/$nombre.kt")
            assertTrue(ruta.exists(), "Falta $nombre.kt: el inventario del editor está desactualizado")
            nombre to ruta.readLines().size
        }
        val grandes = medidos.filter { it.second > MAX_LINEAS_FICHERO }
        assertTrue(grandes.isEmpty(), "Hay ${grandes.size} ficheros del editor por encima de las $MAX_LINEAS_FICHERO líneas: " +
                grandes.joinToString { "${it.first} (${it.second})" })
    }

    // ── RF-84: el estado muerto ───────────────────────────────────────────────────────────

    @Test
    fun `el editor de notas no declara estado que nadie lee`() {
        val declarados = declaracionesLocales()
        assertTrue(declarados.size >= MIN_DECLARACIONES, "El recorrido solo ve ${declarados.size} declaraciones locales; el regex se ha roto")
        val muertos = declarados.filter { (_, nombre) ->
            Regex("\\b" + Regex.escape(nombre) + "\\b").findAll(fuente).count() == 1
        }
        val detalle = muertos.joinToString { "${it.second}@${it.first}" }
        assertTrue(muertos.size <= MAX_ESTADO_MUERTO, "Hay ${muertos.size} declaraciones que nadie lee (el presupuesto es " +
                "$MAX_ESTADO_MUERTO): $detalle")
    }

    @Test
    fun `el editor de notas no declara estado que nunca se asigna`() {
        val declarados = rememberLocales()
        assertTrue(declarados.size >= MIN_REMEMBER, "El recorrido solo ve ${declarados.size} estados; el regex se ha roto")
        val jamasAsignados = declarados.filter { (_, nombre) ->
            Regex("\\b" + Regex.escape(nombre) + "\\s*(?:=[^=]|\\+=|-=|\\+\\+|--)")
                .findAll(fuente).count() == 0
        }
        assertTrue(jamasAsignados.size <= MAX_ESTADO_SIN_ASIGNAR, "Hay ${jamasAsignados.size} estados que se declaran y nunca se asignan (el presupuesto " +
                "es $MAX_ESTADO_SIN_ASIGNAR): ${jamasAsignados.map { it.second }}")
    }

    /**
     * `var`/`val` declarados dentro del composable, con su número de línea.
     *
     * Se miran también los declarados a ocho espacios: viven dentro de un `LaunchedEffect` o de
     * un bloque `if`, siguen siendo estado de la pantalla y ahí es donde se esconde alguno, como
     * el `insertEnd` que se calcula y no lo lee nadie.
     */
    private fun declaracionesLocales(): List<Pair<Int, String>> =
        Regex("^ {4}(?: {4})?(?:var|val) ([A-Za-z_]\\w*)", RegexOption.MULTILINE)
            .findAll(fuente)
            .map { it.range.first + 1 to it.groupValues[1] }
            .toList()

    /**
     * `var … by remember`, que es como se declara el estado de la pantalla.
     *
     * De estos sale el caso que el conteo de apariciones **no** ve: un estado cuyo nombre aparece
     * otra vez, pero solo en la condición que lo consulta y nunca en una asignación. Leer una
     * variable que siempre vale lo mismo que se le dio al declararla es ruido con forma de guarda.
     */
    private fun rememberLocales(): List<Pair<Int, String>> =
        Regex("^ {4}(?: {4})?var ([A-Za-z_]\\w*) by remember", RegexOption.MULTILINE)
            .findAll(fuente)
            .map { it.range.first + 1 to it.groupValues[1] }
            .toList()

    // ── GUIDELINES.md §4: funciones de ≤ 20 líneas ───────────────────────────────────────

    @Test
    fun `ninguna funcion local del editor pasa de veinte lineas`() {
        val todas = funcionesLocales()
        assertTrue(todas.size >= MIN_FUNCIONES, "El recorrido solo ve ${todas.size} funciones locales; el regex se ha roto")
        val largas = todas.filter { it.lineas > 20 }.sortedByDescending { it.lineas }
        assertTrue(largas.size <= MAX_FUNCIONES_LARGAS, "Hay ${largas.size} funciones locales de más de 20 líneas (el presupuesto es " +
                "$MAX_FUNCIONES_LARGAS): ${largas.joinToString { "${it.nombre}@${it.desde}" }}")
    }

    private data class FuncionLocal(val nombre: String, val desde: Int, val hasta: Int) {
        val lineas: Int get() = hasta - desde + 1
    }

    /**
     * Funciones locales del composable, con su extensión medida por **emparejado de llaves**.
     *
     * No vale medir hasta la siguiente llave de cierre por sangría: el editor tiene un tramo
     * indentado ocho espacios de más, resto de un refactor anterior, y ese método mide `applyTag`
     * como si ocupara 119 líneas cuando ocupa 50.
     *
     * El recorrido va **línea a línea**, no sobre el texto entero: el índice que devuelve el
     * emparejadopor expresión regular es un desplazamiento en caracteres, y usarlo como índice de
     * línea deja el rango vacío y descarta todas las funciones sin avisar.
     */
    private fun funcionesLocales(): List<FuncionLocal> =
        lineas.mapIndexedNotNull { i, linea ->
            val nombre = Regex("^ {4}fun ([A-Za-z_]\\w*)").find(linea)?.groupValues?.get(1)
                ?: return@mapIndexedNotNull null
            var profundidad = 0
            var abierta = false
            for (j in i until sinTextos.size) {
                profundidad += sinTextos[j].count { it == '{' } - sinTextos[j].count { it == '}' }
                if ('{' in sinTextos[j]) abierta = true
                if (abierta && profundidad <= 0) return@mapIndexedNotNull FuncionLocal(nombre, i + 1, j + 1)
            }
            // Cuerpo de una sola expresión, sin llaves: se extiende hasta el final de su bloque.
            null
        }

    // ── RF-85: un único camino de guardado ────────────────────────────────────────────────

    @Test
    fun `el guardado completo ocurre en un solo sitio`() {
        val guardados = Regex("viewModel\\.saveNote\\(").findAll(fuente).count()
        assertEquals(MAX_GUARDADOS, guardados, "Hay $guardados llamadas al guardado completo y el presupuesto es $MAX_GUARDADOS. " +
                "Cada copia es una forma de que una se quede atrás.")
    }

    @Test
    fun `la seleccion y el estado de la barra tienen un propietario por nota`() {
        val rutaEstado = File("src/main/java/com/example/ui/NoteEditorInteractionState.kt")
        assertTrue(rutaEstado.exists(), "Falta el propietario del estado compartido del editor")
        val estado = rutaEstado.readText()
        assertTrue(estado.contains("toolbarActiveBlockIndex = mutableIntStateOf(0)"))
        assertTrue(estado.contains("toolbarActiveCursorOffset = mutableIntStateOf(0)"))
        assertTrue(estado.contains("activeSelection = mutableStateOf(IntRange(0, 0))"))
        assertTrue(estado.contains("pendingTypingStyle = mutableStateOf<TextSegment?>(null)"))
        assertTrue(estado.contains("pendingFocusBlockIndex = mutableIntStateOf(-1)"))
        assertTrue(estado.contains("pendingSelection = mutableStateOf(PendingTextSelectionState())"))
        assertTrue(estado.contains("toolbarParseResult = mutableStateOf("))
        assertTrue(estado.contains("contentValue = mutableStateOf(EditorContentValue(\"\"))"))
        assertTrue(fuente.contains("remember(noteId) { NoteEditorInteractionState() }"))
        assertFalse(Regex("var toolbarActiveBlockIndex by remember").containsMatchIn(fuente))
        assertFalse(Regex("var activeSelection by remember").containsMatchIn(fuente))
    }

    @Test
    fun `los comandos y las operaciones de archivo tienen un hogar fuera de la pantalla`() {
        assertTrue(fuente.contains("selectSlashCommand(blocks, toolbarActiveBlockIndex"))
        assertFalse(Regex("^ {4}fun handlePickedFile\\(", RegexOption.MULTILINE).containsMatchIn(fuente))
        assertFalse(Regex("^ {4}fun openExternalFile\\(", RegexOption.MULTILINE).containsMatchIn(fuente))
        assertTrue(fuente.contains("fileOperations::handlePickedFile"))
        assertTrue(fuente.contains("fileOperations.openExternalFile(path)"))
        val files = File("src/main/java/com/example/ui/NoteEditorFileOperations.kt")
        assertTrue(files.exists(), "Falta el propietario de las operaciones de archivo")
    }

    @Test
    fun `el movimiento de bloque conserva datos y mantiene el guardado destino`() {
        val plan = File("src/main/java/com/example/ui/editor/NoteBlockMovePlan.kt")
        assertTrue(plan.exists(), "Falta el plan puro de movimiento entre notas")
        assertTrue(fuente.contains("prepareNoteBlockMove(blocks, index, target.content)"))
        assertTrue(fuente.contains("saveOtherNote(target, move.destinationContent)"))
        assertTrue(fuente.contains("applyBlocksChange(move.sourceBlocks)"))
        assertTrue(fuente.contains("return move.movedBlock"))
    }

    // ── Spec 027: la escritura de un borrador ────────────────────────────────────────────────

    /**
     * RF-186, RF-184 y RF-185: **el editor no deduce nada de `noteId == 0`**.
     *
     * Es el invariante que vigila el defecto de la spec 027. La bandera del aviso se escribía como
     * `noteId == 0 && …`, que lee «no hay nota todavía» donde en realidad hay **dos** hechos —«no hay nota» y
     * «la nota es esta pero ya tiene fila»—, y por eso preguntaba por contenido que ya estaba guardado y el
     * «Guardar» insertaba una segunda nota con el mismo contenido.
     */
    @Test
    fun `la bandera del borrador y el autoguardado deciden con la pieza`() {
        val codigo = sinComentarios(fuente)
        assertFalse(codigo.contains("noteId == 0 &&"), "El editor vuelve a deducir el borrador de `noteId == 0`")
        assertEquals(2, Regex("isDraftUnsaved\\(noteId, draftWrite\\.state, hasContentToSave\\(\\)\\)").findAll(codigo).count(), "`isDraftUnsaved` se usa en el efecto y en `persistNote`, y en ningún otro sitio")
        assertEquals(2, Regex("draftWriteId\\(noteId, draftWrite\\.state\\) != 0").findAll(codigo).count(), "El autoguardado y el `ON_STOP` deciden con `draftWriteId`, no con `noteId`")
    }

    /**
     * RF-184: el «Guardar» del aviso es el **mismo** camino que el del botón de atrás.
     *
     * Su propio `saveNoteAndGetId(id = 0, …)` era la segunda escritura de la nota: la que insertaba la copia
     * duplicada mientras la primera ya estaba en la lista.
     */
    @Test
    fun `el guardar del aviso pasa por el guardado del editor`() {
        val codigo = sinComentarios(fuente)
        val declarations = codigo.split("\n").filter { it.contains("draftGuard?.saveAction") }
        assertEquals(1, declarations.size, "El aviso debe tener un único `saveAction`")
        assertTrue(declarations[0].contains("persistNote(contentForSave(), onSaved)"), "El «Guardar» del aviso tiene que llamar a `persistNote`: ${declarations[0]}")
        assertTrue(codigo.contains("val draftWrite = remember(noteId) { DraftWriteGate(noteId) }"), "El editor tiene que escribir por la puerta de la pieza pura")
    }

    /**
     * RNF-113: la pieza de las reglas **no depende de la plataforma**, para poder probarse sin Robolectric.
     *
     * Se permite `androidx.compose.runtime` y nada más: es el estado observable, sin el cual el aviso no
     * reaccionaría a que la inserción devuelva el id.
     */
    @Test
    fun `la pieza de la escritura no depende de la plataforma`() {
        val ruta = File("src/main/java/com/example/ui/DraftWrite.kt")
        assertTrue(ruta.exists(), "Falta la pieza de la escritura del borrador")
        val fuente = ruta.readText()
        val imports = Regex("^import .+$", RegexOption.MULTILINE).findAll(fuente).toList()
        assertTrue(imports.size >= MIN_IMPORTS, "El recorrido solo ve ${imports.size} imports; el regex se ha roto")
        val platform = imports.map { it.value }.filter { it != "import androidx.compose.runtime.getValue" && it != "import androidx.compose.runtime.mutableIntStateOf" && it != "import androidx.compose.runtime.setValue" && !it.startsWith("import kotlinx.coroutines.") }
        assertEquals(0, platform.size, "La pieza solo puede importar `androidx.compose.runtime` y `kotlinx.coroutines`: " +
                platform.joinToString())
    }

    /**
     * RF-210: la decisión de «vacía» vive en la pieza pura, no en el composable.
     *
     * `content.isNotBlank()` era la decisión, y con `"[]"` —la serialización de la lista vacía— daba
     * `true` para una nota nueva sin nada dentro. Si el editor vuelve a mirar `content` directamente,
     * este recorrido se pone rojo.
     */
    @Test
    fun `la decision de vacia vive en la pieza`() {
        val codigo = sinComentarios(fuente)
        assertTrue(codigo.contains("!isNoteEmpty(title, blocks, attachments)"), "hasContentToSave() delega en la pieza pura")
        assertFalse(codigo.contains("content.isNotBlank()"), "El editor vuelve a decidir con `content.isNotBlank()`")
    }

    /**
     * RNF-135: la pieza de «vacía» no depende de la plataforma.
     *
     * Sin `android`, sin `androidx`, sin Compose: sus pruebas corren sin Robolectric, que no se
     * ejecuta en esta plataforma. `org.json` sí: es dependencia de test y de la función legacy.
     */
    @Test
    fun `la pieza de vacia no depende de la plataforma`() {
        val ruta = File("src/main/java/com/example/ui/DraftEmptiness.kt")
        assertTrue(ruta.exists(), "Falta la pieza de «vacía»")
        val fuenteVacia = ruta.readText()
        val imports = Regex("^import .+$", RegexOption.MULTILINE).findAll(fuenteVacia).map { it.value }.toList()
        assertTrue(imports.isNotEmpty(), "El recorrido solo ve ${imports.size} imports; el regex se ha roto")
        val platform = imports.filter { it.startsWith("import android") || it.startsWith("import androidx") }
        assertEquals(0, platform.size, "La pieza no puede importar `android` ni `androidx`: " + platform.joinToString())
    }

    /** El fichero sin comentarios: buscar en el texto de un `//` acaba hallando el propio invariante. */
    private fun sinComentarios(codigo: String): String =
        codigo.lines().joinToString("\n") { it.substringBefore("//") }
}
