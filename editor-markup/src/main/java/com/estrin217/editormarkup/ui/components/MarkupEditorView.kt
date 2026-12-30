package com.estrin217.editormarkup.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.estrin217.editormarkup.R
import com.estrin217.editormarkup.syntax.SupportedLanguage
import com.estrin217.editormarkup.syntax.SyntaxHighlighter
import com.estrin217.tema.SyntaxTheme
import com.estrin217.editormarkup.ui.theme.JetBrainsMono
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Espera antes de resaltar mientras se teclea: teclas seguidas no pagan un resaltado cada una. */
private const val RESALTADO_DEBOUNCE_MS = 120L

@OptIn(ExperimentalTextApi::class)
@Composable
fun MarkupEditorView(
    textFieldValue: com.estrin217.editormarkup.ui.EditorTextState,
    onValueChange: (com.estrin217.editormarkup.ui.EditorTextState) -> Unit,
    language: SupportedLanguage,
    theme: SyntaxTheme,
    isEditable: Boolean,
    showLineNumbers: Boolean,
    wordWrap: Boolean,
    fontSizeSp: Float,
    searchQuery: String,
    modifier: Modifier = Modifier
) {
    val verticalScrollState = rememberScrollState()
    val horizontalScrollState = rememberScrollState()
    var contentWidthPx by remember { mutableIntStateOf(0) }
    val textMeasurer = rememberTextMeasurer()

    val codeText = textFieldValue.text
    val lines = remember(codeText) {
        val split = codeText.split("\n")
        if (split.isEmpty()) listOf("") else split
    }
    val lineCount = lines.size

    // Determine current active line from cursor selection
    val activeLineNumber = remember(codeText, textFieldValue.selection) {
        val cursor = textFieldValue.selection.min.coerceIn(0, codeText.length)
        val textBefore = codeText.substring(0, cursor)
        textBefore.count { it == '\n' } + 1
    }

    val lineHeight = (fontSizeSp * 1.55f).sp
    val codeTextStyle = TextStyle(
        fontFamily = JetBrainsMono,
        fontSize = fontSizeSp.sp,
        lineHeight = lineHeight,
        color = theme.text
    )

    // El resaltado se calcula FUERA del hilo principal: `filter` corre muchas veces por fotograma y
    // recorrer todo el documento con regex allí bloqueaba la app (ANR real de 8 s en este editor).
    // Mientras el nuevo resultado llega, la transformación reutiliza los estilos anteriores recortados.
    val resaltadoState = produceState<AnnotatedString?>(null, codeText, language, theme, searchQuery) {
        val previo = value
        value = withContext(Dispatchers.Default) {
            if (previo != null) delay(RESALTADO_DEBOUNCE_MS)
            SyntaxHighlighter.highlight(codeText, language, theme, searchQuery)
        }
    }

    // `OutputTransformation` se recrea con el resaltado para que el campo actualice sus spans
    // inmediatamente cuando termine el cálculo fuera del hilo principal.
    val resaltado = resaltadoState.value
    val outputTransformation = remember(resaltado) {
        object : OutputTransformation {
            override fun TextFieldBuffer.transformOutput() {
                val base = resaltado
                if (base != null) {
                    base.spanStyles.forEach { span ->
                        val start = span.start.coerceIn(0, length)
                        val end = span.end.coerceIn(start, length)
                        if (start < end) addStyle(span.item, start, end)
                    }
                }
            }
        }
    }

    val highlightedViewerText = resaltado ?: AnnotatedString(codeText)

    // Número de líneas visuales de cada línea lógica: con ajuste de línea una línea puede
    // ocupar varias, y el gutter necesita una fila (en blanco) por cada continuación.
    val visualLinesPerLine = remember(lines, wordWrap, contentWidthPx, fontSizeSp) {
        if (!wordWrap || contentWidthPx <= 0) {
            List(lines.size) { 1 }
        } else {
            lines.map { line ->
                textMeasurer.measure(
                    text = line,
                    style = codeTextStyle,
                    softWrap = true,
                    overflow = TextOverflow.Clip,
                    constraints = Constraints(maxWidth = contentWidthPx)
                ).lineCount.coerceAtLeast(1)
            }
        }
    }
    val gutterLineNumbers = remember(visualLinesPerLine) { gutterRows(visualLinesPerLine) }

    // Number of characters in lineCount for gutter width
    val gutterDigits = remember(lineCount) {
        maxOf(lineCount.toString().length, 2)
    }
    val gutterWidth = (gutterDigits * (fontSizeSp * 0.65f) + 24).dp

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(theme.background)
            .verticalScroll(verticalScrollState)
            .testTag("code_editor_container")
    ) {
        // Line Numbers Gutter
        if (showLineNumbers) {
            val gutterAnnotatedText = remember(gutterLineNumbers, activeLineNumber, theme, gutterDigits) {
                buildAnnotatedString {
                    gutterLineNumbers.forEachIndexed { index, lineNumber ->
                        val isActive = lineNumber != null && lineNumber == activeLineNumber
                        val lineStr = lineNumber?.toString()?.padStart(gutterDigits, ' ')
                            ?: " ".repeat(gutterDigits)
                        val style = SpanStyle(
                            color = if (isActive) theme.activeLineNumber else theme.lineNumber,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                        )
                        pushStyle(style)
                        append(lineStr)
                        pop()
                        if (index < gutterLineNumbers.lastIndex) append("\n")
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(gutterWidth)
                    .background(theme.gutterBackground)
                    .padding(vertical = 12.dp, horizontal = 6.dp)
            ) {
                Text(
                    text = gutterAnnotatedText,
                    style = codeTextStyle.copy(
                        color = theme.lineNumber,
                        textAlign = TextAlign.End
                    ),
                    softWrap = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("line_numbers_gutter")
                )
            }

            // Gutter divider
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(theme.gutterBackground.copy(alpha = 0.9f))
            )
        }

        // Code Content Area
        Box(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (!wordWrap) Modifier.horizontalScroll(horizontalScrollState)
                    else Modifier.fillMaxWidth()
                )
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            if (isEditable) {
                // Interactive editable text field
                val editorState = rememberTextFieldState(textFieldValue.text)
                LaunchedEffect(textFieldValue.text) {
                    if (editorState.text.toString() != textFieldValue.text) {
                        editorState.setTextAndPlaceCursorAtEnd(textFieldValue.text)
                    }
                }
                LaunchedEffect(editorState) {
                    snapshotFlow { editorState.text.toString() }.collect { newText ->
                        val selection = editorState.selection
                        onValueChange(com.estrin217.editormarkup.ui.EditorTextState(newText, androidx.compose.ui.text.TextRange(selection.start, selection.end)))
                    }
                }
                BasicTextField(
                    state = editorState,
                    textStyle = codeTextStyle,
                    cursorBrush = SolidColor(theme.function),
                    outputTransformation = outputTransformation,
                    lineLimits = TextFieldLineLimits.MultiLine(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { contentWidthPx = it.width }
                        .testTag("code_editor_input")
                )
            } else {
                // Viewer Mode (read-only, high performance, selectable text)
                SelectionContainer {
                    Text(
                        text = highlightedViewerText,
                        style = codeTextStyle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { contentWidthPx = it.width }
                            .testTag("code_viewer_text")
                    )
                }
            }
        }
    }
}
