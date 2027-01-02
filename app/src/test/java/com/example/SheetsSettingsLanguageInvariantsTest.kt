package com.example

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Spec 053, RNF-267. Las hojas migradas al lenguaje de ajustes no deben volver a las tarjetas con
 * borde ni a los divisores entre filas. Se vigila leyendo la fuente (sin comentarios ni textos):
 * es un cambio visual y ninguna prueba de comportamiento lo notaría en este host.
 */
class SheetsSettingsLanguageInvariantsTest {

    @Test
    fun `the sort sheet uses grouped settings rows`() {
        val source = sinComentariosNiTextos(mainListPath)
        assertTrue(source.contains("groupedCardShape"), "la hoja de ordenar no usa la forma agrupada")
        val row = functionBody(mainListPath, "fun SortOptionRow(")
        assertTrue(row.contains("surfaceContainer"), "SortOptionRow no usa la superficie compartida")
        assertFalse(row.contains("OutlinedCard"), "SortOptionRow volvió a la tarjeta con borde")
    }

    @Test
    fun `the block options sheet uses the settings rows`() {
        val body = functionBody(blockOptionsPath, "fun BlockOptionsSheet(")
        assertTrue(body.contains("groupByDivider"), "BlockOptionsSheet no agrupa por divisores")
        assertTrue(body.contains("groupedCardShape"), "BlockOptionsSheet no usa la forma agrupada")
        val rows = functionBody(blockOptionsPath, "private fun BlockSheetRow(")
        assertTrue(rows.contains("SettingsSelectionRow("), "la hoja no usa la fila de selección")
        assertTrue(rows.contains("SettingsSwitchRow("), "la hoja no usa la fila de interruptor")
        assertTrue(rows.contains("SettingsActionRow("), "la hoja no usa la fila de acción")
        assertFalse(rows.contains("Switch("), "la hoja volvió a su interruptor propio")
    }

    @Test
    fun `the block insert menu uses the shared header and row grouping`() {
        val source = sinComentariosNiTextos(moreFormattingPath)
        assertTrue(source.contains("SettingsSectionHeader"), "el menú de bloques no usa la cabecera compartida")
        assertTrue(source.contains("shape = gridCardShape("), "el menú de bloques no agrupa por fila y columna")
        assertFalse(source.contains("OutlinedCard"), "el menú de bloques volvió a la tarjeta con borde")
    }

    @Test
    fun `the table and audio sheets use the settings language`() {
        val table = functionBody(tablePath, "private fun TableBlockOptionsSheet(")
        assertTrue(table.contains("SettingsSectionHeader("), "la tabla no usa la cabecera de sección")
        assertTrue(table.contains("SettingsGroupedCard("), "los colores de la tabla no van en tarjeta agrupada")
        val audio = sinComentariosNiTextos(audioBlockPath)
        assertTrue(audio.contains("SettingsActionRow("), "el audio no usa las filas compartidas")
        assertTrue(audio.contains("selected = speed == playbackSpeed"), "la velocidad no se marca como selección")
        assertFalse(audio.contains("AudioSheetRow("), "volvió la fila propia del audio")
    }

    @Test
    fun `the add attachment sheet uses settings rows and a grouped card`() {
        val body = functionBody(noteEditorSheetsPath, "fun NoteEditorVoiceFileSheet(")
        assertTrue(body.contains("SettingsActionRow"), "la hoja de adjuntos no usa filas compartidas")
        assertTrue(body.contains("SettingsGroupedCard"), "el grabador no va en una tarjeta agrupada")
        assertFalse(body.contains("AttachmentOptionCard"), "volvió la tarjeta propia de adjuntos")
    }

    @Test
    fun `the color sheet follows the settings language`() {
        val source = sinComentariosNiTextos(textBgColorSheetPath)
        assertTrue(source.contains("SettingsSectionHeader("), "la hoja de color no usa la cabecera de sección")
        assertTrue(source.contains("SettingsGroupedCard("), "la paleta no va en tarjeta agrupada")
        assertTrue(source.contains("SettingsActionRow("), "las acciones no usan las filas compartidas")
        assertFalse(source.contains("HorizontalDivider"), "la hoja de color volvió al divisor")
        assertFalse(source.contains("OutlinedButton"), "la hoja de color volvió al botón con borde")
        val swatch = functionBody(textBgColorSheetPath, "private fun ColorSwatch(")
        assertTrue(swatch.contains("size(48.dp)"), "las muestras no tienen objetivo de 48 dp")
        assertTrue(swatch.contains("contentDescription"), "las muestras no se anuncian al lector de pantalla")
    }

    @Test
    fun `the font sheet follows the settings language`() {
        val source = sinComentariosNiTextos(fontSizeSheetPath)
        assertTrue(source.contains("SettingsSectionHeader("), "la hoja de fuente no usa la cabecera de sección")
        assertTrue(source.contains("SettingsActionRow("), "la hoja de fuente no usa las filas compartidas")
        assertTrue(source.contains("groupedCardShape("), "la hoja de fuente no usa la forma agrupada")
        assertTrue(source.contains("titleFontFamily"), "la familia no se previsualiza en su fila")
        assertFalse(source.contains("HorizontalDivider"), "la hoja de fuente volvió al divisor")
    }

    @Test
    fun `session cards and their menu follow the settings language`() {
        val card = functionBody(chatHistoryPath, "fun ChatSessionCard(")
        assertTrue(card.contains("shape: RoundedCornerShape"), "ChatSessionCard no recibe la forma del grupo")
        assertFalse(card.contains("BorderStroke"), "la sesión activa volvió al borde")
        val menu = functionBody(chatHistoryPath, "private fun SheetAction(")
        assertTrue(menu.contains("SettingsActionRow"), "el menú de la sesión no usa la fila compartida")
        for (path in listOf(chatHistoryPath, chatSearchPath, assistantRailPath)) {
            val source = sinComentariosNiTextos(path)
            assertTrue(source.contains("itemsIndexed"), "$path no agrupa sus tarjetas")
            assertTrue(source.contains("shape = groupedCardShape("), "$path no pasa la forma agrupada")
        }
    }

    @Test
    fun `tag dialogs use the shared settings shell`() {
        for (path in listOf(createTagPath, editTagPath)) {
            val source = sinComentariosNiTextos(path)
            assertTrue(source.contains("SettingsDialogShell("), "$path no usa la superficie compartida")
            assertTrue(source.contains("TagColorPicker("), "$path no usa el selector agrupado")
            assertFalse(source.contains("OutlinedCard"), "$path volvió a la tarjeta con borde")
        }
    }

    @Test
    fun `the more options dialog follows the settings language`() {
        val body = functionBody(
            moreOptionsPath,
            "fun MoreOptionsDialog("
        )
        assertTrue(body.contains("SettingsDialogShell("), "el diálogo no usa la superficie compartida")
        assertTrue(body.contains("SettingsSectionHeader("), "compartir no usa la cabecera compartida")
        assertTrue(body.contains("SettingsActionRow("), "las acciones no usan las filas compartidas")
        assertFalse(body.contains("OutlinedCard("), "volvió la tarjeta con borde")
        assertFalse(body.contains("HorizontalDivider"), "volvió el divisor")
        assertFalse(body.contains("SuggestionChip("), "volvió el chip de la fecha")
    }

    @Test
    fun `the equation dialog follows the settings language`() {
        val body = functionBody(noteEditorDialogsPath, "fun EquationDialog(")
        assertTrue(body.contains("SettingsDialogShell("), "la ecuación no usa la superficie compartida")
        assertFalse(body.contains("AlertDialog("), "la ecuación volvió al AlertDialog")
        val source = sinComentariosNiTextos(noteEditorDialogsPath)
        assertTrue(source.contains("SettingsTextField("), "el campo LaTeX no usa el campo compartido")
        assertTrue(source.contains("SettingsGroupedCard("), "la vista previa no va en tarjeta agrupada")
    }

    @Test
    fun `page blocks and their icon sheet follow the settings language`() {
        val blockRow = functionBody(blockEditorPath, "private fun BlockRow(")
        assertTrue(blockRow.contains("PageBlockRow("), "los bloques de página no usan la fila común")
        val pageRow = functionBody(blockEditorPath, "private fun PageBlockRow(")
        assertTrue(pageRow.contains("groupedCardShape"), "la fila de página no usa la forma agrupada")
        assertTrue(pageRow.contains("surfaceContainer"), "la fila de página no usa la superficie compartida")
        val sheet = functionBody(pageBlockSheetPath, "fun PageBlockOptionsSheet(")
        assertFalse(sheet.contains("HorizontalDivider"), "la hoja de icono volvió al divisor")
        assertFalse(sheet.contains("13.sp"), "la hoja de icono volvió al tamaño literal")
        val upload = functionBody(pageBlockSheetPath, "private fun PageBlockUploadTab(")
        assertTrue(upload.contains("SettingsActionRow"), "la subida de icono no usa filas compartidas")
        assertTrue(upload.contains("groupedCardShape"), "la subida de icono no usa la forma agrupada")
    }

    @Test
    fun `consecutive expressive blocks share a group shape`() {
        val editor = functionBody(blockEditorPath, "fun BlockEditor(")
        assertTrue(editor.contains("blockGroupPositions("), "el editor no calcula los grupos")
        assertTrue(editor.contains("groupPosition = groupPositions[index]"), "la fila no recibe su posición")
        val blockRow = functionBody(blockEditorPath, "private fun BlockRow(")
        assertTrue(blockRow.contains("groupPosition.isFirst"), "la fila no ajusta el margen dentro del grupo")
        val pageRow = functionBody(blockEditorPath, "private fun PageBlockRow(")
        assertTrue(pageRow.contains("shape: RoundedCornerShape"), "la fila de página no recibe la forma")
        val collapsible = functionBody(collapsibleBlockPath, "fun EditableCollapsibleBlock(")
        assertTrue(collapsible.contains("shape: RoundedCornerShape"), "el desplegable no recibe la forma")
    }

    @Test
    fun `the quote and the collapsible summary keep no imposed emphasis`() {
        val editableText = sinComentariosNiTextos(editableTextPath)
        val readOnlyText = sinComentariosNiTextos(readOnlyTextPath)
        assertFalse(editableText.contains("fontStyle = FontStyle.Italic"), "el bloque de cita volvió a la cursiva")
        assertFalse(readOnlyText.contains("fontStyle = FontStyle.Italic"), "la cita inactiva volvió a la cursiva")
        val collapsible = functionBody(collapsibleBlockPath, "fun EditableCollapsibleBlock(")
        assertFalse(collapsible.contains("FontWeight.Medium"), "el resumen del desplegable volvió a la negrita")
        val readCollapsible = functionBody(
            noteContentRendererPath,
            "private fun NoteContentBlock.CollapsibleBlock.renderCollapsibleBlock("
        )
        assertFalse(readCollapsible.contains("FontWeight.Medium"), "el resumen de lectura volvió a la negrita")
    }

    @Test
    fun `read only note surfaces match the editing language`() {
        val source = sinComentariosNiTextos(readOnlyTextPath)
        assertTrue(source.contains("groupedCardShape"), "la lectura no usa la forma agrupada")
        assertFalse(source.contains("CalloutBar"), "la lectura volvió a la barra del destacado")
        assertFalse(source.contains("QuoteBar"), "la lectura volvió a la barra de la cita")
    }

    @Test
    fun `the table uses the shared text field and the bottom action group`() {
        val source = sinComentariosNiTextos(tablePath)
        // Las celdas delegan en el campo compartido, que es el que usa el estado de texto vigente:
        // si la tabla volviera a su propio BasicTextField, habría dos implementaciones que se
        // quedarían atrás por separado (spec 066).
        assertTrue(source.contains("EditableTextBlock("), "las celdas no usan el campo de texto compartido")
        assertTrue(source.contains("ButtonGroup("), "la tabla no usa el grupo inferior")
        assertFalse(
            Regex("""TableActionGroup\(\s*modifier\s*=\s*Modifier\.fillMaxWidth""")
                .containsMatchIn(source),
            "la tabla vuelve a fijar el ancho del ButtonGroup (bug de Material3 1.5.0)"
        )
        assertTrue(source.contains("textUndoController = textUndoController"), "las celdas no reciben el deshacer")
        assertFalse(source.contains("FloatingToolbar("), "la tabla volvió a la barra flotante superior")
        assertFalse(
            source.lineSequence().first().contains("Suppress(\"DEPRECATION\")"),
            "volvió la supresión de obsolescencia"
        )
    }

    @Test
    fun `the drawing block follows the settings language`() {
        val block = functionBody(drawingBlockPath, "fun EditableDrawingBlock(")
        assertTrue(block.contains("groupedCardShape"), "el dibujo no usa la forma agrupada")
        assertTrue(block.contains("surfaceContainer"), "el dibujo no usa la superficie compartida")
        assertTrue(block.contains("controlShape"), "el papel no usa la forma de control")
        assertTrue(block.contains("drawingPaper"), "el papel no usa el token compartido")
        assertTrue(block.contains("shape: RoundedCornerShape"), "el dibujo no recibe la forma del grupo")
        val toolbar = functionBody(drawingBlockPath, "private fun DrawingBlockToolbar(")
        assertTrue(toolbar.contains("drawingPalette"), "la paleta no es la compartida")
        assertTrue(toolbar.contains("SettingsSelectionRow("), "los colores no usan la fila de selección compartida")
        assertTrue(toolbar.contains("size(48.dp)"), "las herramientas no tienen objetivo de 48 dp")
        val source = sinComentariosNiTextos(drawingBlockPath)
        assertFalse(source.contains("OutlinedCard"), "volvió la tarjeta con borde")
        assertFalse(source.contains("Color.LightGray"), "volvió el color literal del borde")
        assertFalse(source.contains("Color.White"), "el papel volvió a un color literal")
    }

    @Test
    fun `the read only drawing uses the same surface`() {
        val body = functionBody(
            noteContentRendererPath,
            "private fun NoteContentBlock.DrawingBlock.renderDrawingBlock("
        )
        assertTrue(body.contains("groupedCardShape"), "la lectura no usa la forma agrupada")
        assertTrue(body.contains("surfaceContainer"), "la lectura no usa la superficie compartida")
        assertTrue(body.contains("controlShape"), "el papel de lectura no usa la forma de control")
        assertTrue(body.contains("drawingPaper"), "el papel de lectura no usa el token compartido")
        assertFalse(body.contains("Color.LightGray"), "la lectura volvió al borde literal")
        assertFalse(body.contains("Color.White"), "la lectura volvió al papel literal")
        assertFalse(body.contains("MEDIA_CARD_SHAPE_SIZE"), "la lectura volvió a la tarjeta de medios")
    }

    @Test
    fun `the image block follows the settings language`() {
        val block = functionBody(imageBlockPath, "fun EditableImageBlock(")
        assertTrue(block.contains("groupedCardShape"), "la imagen no usa la forma agrupada")
        assertTrue(block.contains("surfaceContainer"), "la imagen no usa la superficie compartida")
        assertTrue(block.contains("controlShape"), "la imagen no usa la forma de control")
        assertTrue(block.contains("ContentScale.Fit"), "la imagen no se ajusta para verse entera")
        assertTrue(block.contains("shape: RoundedCornerShape"), "la imagen no recibe la forma del grupo")
        val source = sinComentariosNiTextos(imageBlockPath)
        assertFalse(source.contains("FillWidth"), "la imagen volvió a rellenar el ancho")
        assertFalse(source.contains("surface.copy(alpha"), "volvió el color construido con alfa")
        val read = functionBody(
            noteContentRendererPath,
            "private fun NoteContentBlock.ImageBlock.renderImageBlock("
        )
        assertTrue(read.contains("groupedCardShape"), "la lectura no usa la forma agrupada")
        assertTrue(read.contains("surfaceContainer"), "la lectura no usa la superficie compartida")
        assertTrue(read.contains("ContentScale.Fit"), "la lectura no se ajusta para verse entera")
        assertFalse(read.contains("FillWidth"), "la lectura volvió a rellenar el ancho")
    }

    @Test
    fun `the video block follows the settings language`() {
        val block = functionBody(videoBlockPath, "fun EditableVideoBlock(")
        assertTrue(block.contains("groupedCardShape"), "el vídeo no usa la forma agrupada")
        assertTrue(block.contains("surfaceContainer"), "el vídeo no usa la superficie compartida")
        assertTrue(block.contains("controlShape"), "el vídeo no usa la forma de control")
        assertTrue(block.contains("aspectRatio(16f / 9f)"), "el vídeo perdió su proporción")
        assertTrue(block.contains("shape: RoundedCornerShape"), "el vídeo no recibe la forma del grupo")
        val source = sinComentariosNiTextos(videoBlockPath)
        assertFalse(source.contains("surface.copy(alpha"), "volvió el color construido con alfa")
        val read = functionBody(
            noteContentRendererPath,
            "private fun NoteContentBlock.VideoBlock.renderVideoBlock("
        )
        assertTrue(read.contains("groupedCardShape"), "la lectura no usa la forma agrupada")
        assertTrue(read.contains("surfaceContainer"), "la lectura no usa la superficie compartida")
        assertTrue(read.contains("aspectRatio(16f / 9f)"), "la lectura perdió su proporción")
    }

    @Test
    fun `the audio block follows the settings language`() {
        val block = functionBody(audioBlockPath, "fun EditableAudioBlock(")
        assertTrue(block.contains("groupedCardShape"), "el audio no usa la forma agrupada")
        assertTrue(block.contains("surfaceContainer"), "el audio no usa la superficie compartida")
        assertTrue(block.contains("shape: RoundedCornerShape"), "el audio no recibe la forma del grupo")
        val source = sinComentariosNiTextos(audioBlockPath)
        assertFalse(source.contains("surfaceVariant.copy(alpha"), "volvió el fondo translúcido")
        assertFalse(source.contains("border(2.dp"), "volvió el borde activo")
        val read = functionBody(
            noteContentRendererPath,
            "private fun NoteContentBlock.AudioBlock.renderAudioBlock("
        )
        assertTrue(read.contains("groupedCardShape"), "la lectura no usa la forma agrupada")
        assertTrue(read.contains("surfaceContainer"), "la lectura no usa la superficie compartida")
    }

    @Test
    fun `the code block and its language sheet follow the settings language`() {
        val block = functionBody(codeBlockPath, "fun WysiwygCodeBlock(")
        assertTrue(block.contains("groupedCardShape"), "el código no usa la forma agrupada")
        assertTrue(block.contains("surfaceContainer"), "el código no usa la superficie compartida")
        assertTrue(block.contains("controlShape"), "el código no usa la forma de control")
        assertTrue(block.contains("shape: RoundedCornerShape"), "el código no recibe la forma del grupo")
        assertFalse(block.contains("HorizontalDivider"), "volvió el divisor")
        assertFalse(block.contains("TextButton"), "volvió el botón de texto")
        val sheet = functionBody(codeLanguageSheetPath, "fun CodeLanguageSheet(")
        assertTrue(sheet.contains("SettingsSelectionRow"), "la hoja no usa la fila de selección compartida")
        assertTrue(sheet.contains("groupedCardShape"), "la hoja no agrupa sus filas")
        assertFalse(sheet.contains("LanguageRow"), "volvió la fila propia de la hoja")
        val source = sinComentariosNiTextos(codeBlockPath)
        assertFalse(source.contains("RoundedCornerShape(8.dp)"), "volvió la forma literal")
    }

    @Test
    fun `the file block follows the settings language`() {
        val block = functionBody(fileBlockPath, "fun EditableFileBlock(")
        assertTrue(block.contains("groupedCardShape"), "el archivo no usa la forma agrupada")
        assertTrue(block.contains("surfaceContainer"), "el archivo no usa la superficie compartida")
        assertTrue(block.contains("shape: RoundedCornerShape"), "el archivo no recibe la forma del grupo")
        val source = sinComentariosNiTextos(fileBlockPath)
        assertFalse(source.contains("border(2.dp"), "volvió el borde activo")
        assertFalse(source.contains("RoundedCornerShape(10.dp)"), "volvió la forma literal")
        val read = functionBody(
            noteContentRendererPath,
            "private fun NoteContentBlock.FileBlock.renderFileBlock("
        )
        assertTrue(read.contains("groupedCardShape"), "la lectura no usa la forma agrupada")
        assertTrue(read.contains("surfaceContainer"), "la lectura no usa la superficie compartida")
        assertFalse(read.contains("MediaActionsOverlay"), "la lectura volvió al overlay superpuesto")
    }

    @Test
    fun `the bookmark block follows the settings language`() {
        val block = functionBody(bookmarkBlockPath, "fun EditableBookmarkBlock(")
        assertTrue(block.contains("groupedCardShape"), "el marcador no usa la forma agrupada")
        assertTrue(block.contains("surfaceContainer"), "el marcador no usa la superficie compartida")
        assertTrue(block.contains("shape: RoundedCornerShape"), "el marcador no recibe la forma del grupo")
        val source = sinComentariosNiTextos(bookmarkBlockPath)
        assertFalse(source.contains("border(2.dp"), "volvió el borde activo")
        assertFalse(source.contains("RoundedCornerShape(10.dp)"), "volvió la forma literal")
        val read = functionBody(
            noteContentRendererPath,
            "private fun NoteContentBlock.BookmarkBlock.renderBookmarkBlock("
        )
        assertTrue(read.contains("groupedCardShape"), "la lectura no usa la forma agrupada")
        assertTrue(read.contains("surfaceContainer"), "la lectura no usa la superficie compartida")
        assertFalse(read.contains("MediaActionsOverlay"), "la lectura volvió al overlay superpuesto")
    }

    @Test
    fun `the model selector sheet follows the settings language`() {
        val body = functionBody(modelSelectorPath, "fun ModelSelectorSheet(")
        assertTrue(body.contains("SettingsSearchBar"), "el selector no usa el buscador compartido")
        assertTrue(body.contains("SettingsSectionHeader"), "el selector no usa la cabecera compartida")
        assertTrue(body.contains("groupedCardShape"), "el selector no agrupa sus filas")
        assertFalse(body.contains("RadioButton"), "el selector volvió al botón de radio")
        assertFalse(body.contains("OutlinedTextField"), "el selector volvió al campo con borde")
        val row = functionBody(modelSelectorPath, "private fun OnDeviceRow(")
        assertTrue(row.contains("SettingsSelectionRow"), "la fila de modelo no usa la fila compartida")
        val source = sinComentariosNiTextos(modelSelectorPath)
        assertFalse(source.contains("HorizontalDivider"), "el selector volvió al divisor")
    }

    @Test
    fun `the model info sheet follows the settings language`() {
        val source = sinComentariosNiTextos(modelInfoPath)
        assertTrue(source.contains("SettingsGroupedCard"), "la info no usa las tarjetas agrupadas")
        assertTrue(source.contains("SettingsBadge"), "la info no usa las insignias compartidas")
        val body = functionBody(modelInfoPath, "private fun ModelInfoContent(")
        assertFalse(body.contains("HorizontalDivider"), "la info volvió al divisor")
        val template = functionBody(modelInfoPath, "private fun ChatTemplateSection(")
        assertTrue(template.contains("SettingsActionRow"), "la plantilla no usa la fila de acción compartida")
        assertFalse(source.contains("RoundedCornerShape(12.dp)"), "volvió la forma literal de la plantilla")
    }

    @Test
    fun `the model manager panel follows the settings language`() {
        val body = functionBody(modelManagerPath, "fun ModelManagerPanel(")
        assertTrue(body.contains("SettingsSearchBar"), "el gestor no usa el buscador compartido")
        assertTrue(body.contains("groupedCardShape"), "el gestor no agrupa sus filas")
        assertFalse(body.contains("OutlinedTextField"), "el gestor volvió al campo con borde")
        val source = sinComentariosNiTextos(modelManagerPath)
        assertTrue(source.contains("itemsIndexed"), "el gestor no agrupa sus listas")
        assertTrue(source.contains("SettingsBadge"), "el gestor no usa las insignias compartidas")
        val row = functionBody(modelManagerPath, "private fun LocalModelRow(")
        assertTrue(row.contains("surfaceContainer"), "la fila del gestor no usa la superficie compartida")
        assertFalse(row.contains("HorizontalDivider"), "la fila del gestor volvió al divisor")
    }

    @Test
    fun `the assistant rail and drawer follow the settings language`() {
        val source = sinComentariosNiTextos(assistantRailPath)
        assertTrue(source.contains("SettingsSelectionRow"), "el rail no usa la fila de selección compartida")
        assertTrue(source.contains("SettingsActionRow"), "el rail no usa la fila de acción compartida")
        assertTrue(source.contains("SettingsSectionHeader"), "el rail no usa la cabecera compartida")
        assertFalse(source.contains("RailDivider"), "volvió el divisor del rail")
        assertFalse(source.contains("border(2.dp"), "volvió el borde de selección")
        assertFalse(source.contains("RoundedCornerShape(12.dp)"), "volvió la forma literal de la fila")
    }

    @Test
    fun `the reasoning effort sheet follows the settings language`() {
        val source = sinComentariosNiTextos(reasoningEffortPath)
        assertTrue(source.contains("SettingsSelectionRow"), "el esfuerzo no usa la fila compartida")
        assertTrue(source.contains("groupedCardShape"), "el esfuerzo no agrupa sus opciones")
        assertFalse(source.contains("EffortOptionRow"), "volvió la fila propia del esfuerzo")
    }

    @Test
    fun `the context window card follows the settings language`() {
        val source = sinComentariosNiTextos(contextDetailCardPath)
        assertTrue(source.contains("surfaceContainer"), "el contexto no usa la superficie compartida")
        assertTrue(source.contains("panelShape"), "el contexto no usa la forma de panel")
        assertTrue(source.contains("SettingsBadge"), "el contexto no usa la insignia compartida")
        assertFalse(source.contains("OutlinedCard"), "volvió la tarjeta con borde")
        assertFalse(source.contains("HorizontalDivider"), "volvió el divisor")
        assertFalse(Regex("\\d+\\.sp").containsMatchIn(source), "volvió un tamaño de fuente literal")
    }

    @Test
    fun `the note picker sheets follow the settings language`() {
        val body = functionBody(notePickerPath, "fun NotePickerSheet(")
        assertTrue(body.contains("SettingsSearchBar"), "el selector no usa el buscador compartido")
        assertTrue(body.contains("NotePickerRow("), "el selector no delega en su fila común")
        assertTrue(body.contains("itemsIndexed"), "el selector no agrupa su lista")
        val source = sinComentariosNiTextos(notePickerPath)
        assertTrue(source.contains("SettingsActionRow"), "el selector no usa las filas compartidas")
        assertTrue(source.contains("groupedCardShape"), "el selector no agrupa sus notas")
        assertTrue(source.contains("filterPickerNotes"), "el enlace inline no filtra con la función pura")
        assertTrue(source.contains("fun PageLinkNotePickerSheet("), "la hoja del enlace no vive en el archivo compartido")
        assertTrue(source.contains("fun NoteAttachmentSheet("), "la hoja del asistente no vive en el archivo compartido")
        assertFalse(source.contains("OutlinedTextField"), "el enlace inline volvió al campo con borde")
        assertFalse(source.contains("RoundedCornerShape(12.dp)"), "volvió la forma literal de la fila")
    }

    @Test
    fun `the main rail and drawer follow the settings language`() {
        val rail = functionBody(navigationRailPath, "fun NavigationRailContent(")
        assertFalse(rail.contains("HorizontalDivider"), "volvió el divisor del rail")
        assertFalse(Regex("\\d+\\.sp").containsMatchIn(rail), "volvió un tamaño de fuente literal")
        val extended = functionBody(navigationRailPath, "private fun ExtendedDestinations(")
        assertTrue(extended.contains("SettingsSelectionRow"), "el rail no usa la fila de selección compartida")
        assertTrue(extended.contains("SettingsActionRow"), "el rail no usa la fila de acción compartida")
        assertTrue(extended.contains("groupedCardShape"), "el rail no agrupa sus destinos")
        val compact = functionBody(navigationRailPath, "private fun CompactDestinations(")
        assertTrue(compact.contains("CompactRailItem"), "el rail colapsado perdió sus iconos")
        assertTrue(sinComentariosNiTextos(mainListPath).contains("topEnd = 28.dp"), "el drawer no usa la forma de panel")
    }

    @Test
    fun `the main list states and tag filters follow the settings language`() {
        val states = sinComentariosNiTextos(mainListStatesPath)
        assertFalse(states.contains("Color.LightGray"), "volvió el color literal del shimmer")
        assertFalse(Regex("\\d+\\.sp").containsMatchIn(states), "volvió un tamaño de fuente literal")
        val chip = functionBody(mainListPath, "private fun TagFilterChip(")
        assertTrue(chip.contains("secondaryContainer"), "la etiqueta no usa el contenedor compartido")
        assertFalse(chip.contains("fontSize"), "la etiqueta volvió al tamaño literal")
        assertTrue(sinComentariosNiTextos(mainListPath).contains("groupedRowShape"), "las etiquetas no usan la forma agrupada")
    }

    @Test
    fun `the note card follows the settings language`() {
        val card = functionBody(noteCardPath, "fun NoteCardItem(")
        assertTrue(card.contains("Surface("), "la tarjeta no usa la superficie compartida")
        assertTrue(card.contains("groupedCardShape"), "la tarjeta no recibe la forma agrupada")
        assertFalse(card.contains("OutlinedCard"), "volvió la tarjeta con borde")
        assertFalse(Regex("\\d+\\.sp").containsMatchIn(card), "volvió un tamaño de fuente literal")
        assertFalse(card.contains("Color(0x"), "volvió un color literal")
        assertTrue(sinComentariosNiTextos(noteCardPath).contains("SettingsBadge"), "las etiquetas no usan la insignia compartida")
    }

    @Test
    fun `the search screen follows the settings language`() {
        val source = sinComentariosNiTextos(searchScreenPath)
        assertTrue(source.contains("SettingsSearchBar"), "la búsqueda no usa el buscador compartido")
        assertTrue(source.contains("EmptySectionState"), "la búsqueda no usa los estados vacíos compartidos")
        assertTrue(source.contains("groupedRowShape"), "los filtros no usan la forma agrupada")
        assertFalse(Regex("(?<!Search)FilterChip\\(").containsMatchIn(source), "volvieron los chips de filtro antiguos")
        assertFalse(source.contains("BorderStroke"), "volvió el borde en las fichas")
    }

    private companion object {
        const val mainListPath = "src/main/java/com/example/ui/MainListScreen.kt"
        const val searchScreenPath = "src/main/java/com/example/ui/SearchScreen.kt"
        const val noteCardPath = "src/main/java/com/example/ui/NoteCardItem.kt"
        const val mainListStatesPath = "src/main/java/com/example/ui/MainListStates.kt"
        const val navigationRailPath = "src/main/java/com/example/NavigationRailContent.kt"
        const val blockOptionsPath = "src/main/java/com/example/ui/BlockOptionsSheet.kt"
        const val moreFormattingPath = "src/main/java/com/example/ui/MoreFormattingSheet.kt"
        const val noteEditorSheetsPath = "src/main/java/com/example/ui/NoteEditorSheets.kt"
        const val textBgColorSheetPath = "src/main/java/com/example/ui/TextBgColorSheet.kt"
        const val fontSizeSheetPath = "src/main/java/com/example/ui/FontSizeSheet.kt"
        const val chatHistoryPath = "src/main/java/com/example/ui/ChatHistoryScreen.kt"
        const val chatSearchPath = "src/main/java/com/example/ui/ChatSearchScreen.kt"
        const val assistantRailPath = "src/main/java/com/example/ui/chat/AssistantRail.kt"
        const val createTagPath = "src/main/java/com/example/ui/CreateTagDialog.kt"
        const val editTagPath = "src/main/java/com/example/ui/EditTagDialog.kt"
        const val blockEditorPath = "src/main/java/com/example/ui/BlockEditor.kt"
        const val pageBlockSheetPath = "src/main/java/com/example/ui/PageBlockSheet.kt"
        const val collapsibleBlockPath = "src/main/java/com/example/ui/EditableCollapsibleBlock.kt"
        const val readOnlyTextPath = "src/main/java/com/example/ui/ReadOnlyTextBlock.kt"
        const val editableTextPath = "src/main/java/com/example/ui/EditableTextBlock.kt"
        const val tablePath = "src/main/java/com/example/ui/EditableTableBlock.kt"
        const val drawingBlockPath = "src/main/java/com/example/ui/EditableDrawingBlock.kt"
        const val imageBlockPath = "src/main/java/com/example/ui/EditableImageBlock.kt"
        const val videoBlockPath = "src/main/java/com/example/ui/EditableVideoBlock.kt"
        const val audioBlockPath = "src/main/java/com/example/ui/EditableAudioBlock.kt"
        const val codeBlockPath = "src/main/java/com/example/ui/WysiwygCodeBlock.kt"
        const val fileBlockPath = "src/main/java/com/example/ui/EditableFileBlock.kt"
        const val bookmarkBlockPath = "src/main/java/com/example/ui/EditableBookmarkBlock.kt"
        const val codeLanguageSheetPath = "src/main/java/com/example/ui/CodeLanguageSheet.kt"
        const val modelSelectorPath = "src/main/java/com/example/ui/ModelSelectorSheet.kt"
        const val modelInfoPath = "src/main/java/com/example/ui/ModelInfoPanel.kt"
        const val modelManagerPath = "src/main/java/com/example/ui/ModelManagerPanel.kt"
        const val reasoningEffortPath = "src/main/java/com/example/ui/ReasoningEffortSheet.kt"
        const val contextDetailCardPath = "src/main/java/com/example/ui/chat/ContextDetailCard.kt"
        const val notePickerPath = "src/main/java/com/example/ui/NotePickerSheet.kt"
        const val noteEditorDialogsPath = "src/main/java/com/example/ui/NoteEditorDialogs.kt"
        const val moreOptionsPath = "src/main/java/com/example/ui/MoreOptionsDialog.kt"
        const val noteContentRendererPath = "src/main/java/com/example/ui/NoteContentBlockRenderer.kt"

        /** Cuerpo de la función desde su firma hasta su llave de cierre, ya sin comentarios. */
        fun functionBody(path: String, signature: String): String {
            val source = sinComentariosNiTextos(path)
            val start = source.indexOf(signature)
            assertTrue(start >= 0, "no se encontró $signature en $path")
            val bodyStart = bodyOpeningBrace(source, start)
            var depth = 0
            for (i in bodyStart until source.length) {
                when (source[i]) {
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) return source.substring(start, i + 1)
                    }
                }
            }
            return source.substring(start)
        }

        /**
         * Primera `{` fuera de la lista de parámetros: los valores por defecto pueden traer
         * lambdas `{}` y no son el cuerpo.
         */
        fun bodyOpeningBrace(source: String, start: Int): Int {
            var parens = 0
            for (i in start until source.length) {
                when (source[i]) {
                    '(' -> parens++
                    ')' -> parens--
                    '{' -> if (parens == 0) return i
                }
            }
            return start
        }

        /**
         * Quita comentarios y literales con un escáner lineal: un KDoc que explica por qué algo
         * NO está no debe contar. Un regex con `.*?` sobre archivos grandes desborda el stack.
         */
        fun sinComentariosNiTextos(path: String): String {
            val text = File(path).readText()
            val out = StringBuilder()
            var i = 0
            var inBlock = false
            var inLine = false
            var inString = false
            var escaped = false
            while (i < text.length) {
                val c = text[i]
                val next = if (i + 1 < text.length) text[i + 1] else '\u0000'
                when {
                    inBlock -> {
                        if (c == '*' && next == '/') { inBlock = false; i++ }
                        i++
                    }
                    inLine -> {
                        if (c == '\n') { inLine = false; out.append('\n') }
                        i++
                    }
                    inString -> {
                        when {
                            escaped -> escaped = false
                            c == '\\' -> escaped = true
                            c == '"' -> { inString = false; out.append("\"\"") }
                        }
                        i++
                    }
                    c == '/' && next == '*' -> { inBlock = true; i += 2 }
                    c == '/' && next == '/' -> { inLine = true; i += 2 }
                    c == '"' -> { inString = true; i++ }
                    else -> { out.append(c); i++ }
                }
            }
            return out.toString()
        }
    }
}
