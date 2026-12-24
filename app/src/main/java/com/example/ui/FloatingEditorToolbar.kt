package com.example.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.filled.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FormatClear
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.FormatShapes
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Subscript
import androidx.compose.material.icons.filled.Superscript
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.*
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import androidx.compose.foundation.text.input.TextFieldLineLimits
import com.estrin217.tema.components.rememberSyncedTextFieldState

// Enum para controlar la vista activa de la barra flotante (Clean State)
enum class EditorToolbarMode {
    MAIN,
    TEXT_FORMAT,
    SEARCH
}

/**
 * Altura máxima de la barra flotante. Sin este límite, `HorizontalFloatingToolbar`
 * (M3 Expressive) puede inflar su `Row` hasta ocupar todo el espacio disponible,
 * p. ej. al entrar en modo SEARCH. `requiredHeightIn` (no `heightIn`) porque
 * `Constraints.constrain` puede elevar el `max` al `minHeight` entrante.
 */
val ToolbarMaxHeight = 112.dp

/** Alto que reserva el editor cuando la barra flota sobre el contenido (máximo + padding inferior). */
val ToolbarOverlaySpace = ToolbarMaxHeight + 8.dp

/**
 * Hueco flotante de la barra de formato sobre el contenido de la nota (spec 082, RF-962…RF-965).
 *
 * Se coloca abajo y centrado, como la píldora de Main. No aplica insets: quien lo aloja fija el hueco del
 * teclado una sola vez con `imePadding()`, y sumarlos aquí también lo duplicaría.
 */
@Composable
fun BoxScope.FloatingToolbarSlot(
    visible: Boolean,
    content: @Composable () -> Unit
) {
    if (!visible) return
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .testTag("floating_editor_toolbar_slot"),
        contentAlignment = Alignment.BottomCenter
    ) {
        content()
    }
}

/**
 * Contenedor compacto (móvil): envuelve el contenido en una [HorizontalFloatingToolbar] M3 Expressive.
 * En tablet/PC el contenido se coloca en el TopAppBar vía [EditorToolbarContent].
 */
@Composable
fun EditorToolbarContainer(
    modifier: Modifier = Modifier,
    activeTextStyles: Set<String>,
    mixedTextStyles: Set<String> = emptySet(),
    isSpeaking: Boolean,
    aiEnabled: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleTag: (String) -> Unit,
    onClearFormatting: () -> Unit,
    onOpenMoreFormatting: () -> Unit,
    onOpenPalette: () -> Unit,
    onTtsToggle: () -> Unit,
    onOpenDrawing: () -> Unit,
    onOpenAttachments: () -> Unit,
    onOpenAi: () -> Unit,
    onToggleKeyboard: () -> Unit,
    onOpenbgFontColor: () -> Unit,
    onOpenInlineLink: () -> Unit,
    onOpenEquation: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    matchCount: Int,
    currentMatchIndex: Int,
    onPreviousMatch: () -> Unit,
    onNextMatch: () -> Unit,
    caseSensitive: Boolean,
    onCaseSensitiveChange: (Boolean) -> Unit,
    fullWord: Boolean,
    onFullWordChange: (Boolean) -> Unit,
    decreaseIndent: () -> Unit,
    pasteFromClipboard: () -> Unit,
    insertCurrentDate: () -> Unit,
    applyTagWithVal: (String, String) -> Unit,
    onOpenFontSizeSheet: () -> Unit,
    onConvertBlock: () -> Unit,
    onDeleteBlock: () -> Unit,
    onMoveBlockUp: () -> Unit,
    onMoveBlockDown: () -> Unit
) {
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier
            .fillMaxWidth(0.95f)
            // requiredHeightIn (no heightIn): no se puede dejar clamp por el incoming.
            .requiredHeightIn(max = ToolbarMaxHeight)
            .padding(bottom = 8.dp),
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(),
        contentPadding = FloatingToolbarDefaults.ContentPadding,
    ) {
        EditorToolbarContent(
            activeTextStyles = activeTextStyles,
            mixedTextStyles = mixedTextStyles,
            isSpeaking = isSpeaking,
            aiEnabled = aiEnabled,
            canUndo = canUndo,
            canRedo = canRedo,
            onUndo = onUndo,
            onRedo = onRedo,
            onToggleTag = onToggleTag,
            onClearFormatting = onClearFormatting,
            onOpenMoreFormatting = onOpenMoreFormatting,
            onOpenPalette = onOpenPalette,
            onTtsToggle = onTtsToggle,
            onOpenDrawing = onOpenDrawing,
            onOpenAttachments = onOpenAttachments,
            onOpenAi = onOpenAi,
            onToggleKeyboard = onToggleKeyboard,
            onOpenbgFontColor = onOpenbgFontColor,
            onOpenInlineLink = onOpenInlineLink,
            onOpenEquation = onOpenEquation,
            searchQuery = searchQuery,
            onSearchQueryChange = onSearchQueryChange,
            matchCount = matchCount,
            currentMatchIndex = currentMatchIndex,
            onPreviousMatch = onPreviousMatch,
            onNextMatch = onNextMatch,
            caseSensitive = caseSensitive,
            onCaseSensitiveChange = onCaseSensitiveChange,
            fullWord = fullWord,
            onFullWordChange = onFullWordChange,
            decreaseIndent = decreaseIndent,
            pasteFromClipboard = pasteFromClipboard,
            insertCurrentDate = insertCurrentDate,
            applyTagWithVal = applyTagWithVal,
            onOpenFontSizeSheet = onOpenFontSizeSheet,
            onConvertBlock = onConvertBlock,
            onDeleteBlock = onDeleteBlock,
            onMoveBlockUp = onMoveBlockUp,
            onMoveBlockDown = onMoveBlockDown
        )
    }
}

/**
 * Contenido de la toolbar (modos MAIN/TEXT_FORMAT/SEARCH) sin contenedor flotante.
 * Se reutiliza en el [HorizontalFloatingToolbar] de móvil y en el TopAppBar de tablet/PC.
 */
@Composable
fun EditorToolbarContent(
    modifier: Modifier = Modifier,
    activeTextStyles: Set<String>,
    mixedTextStyles: Set<String> = emptySet(),
    isSpeaking: Boolean,
    aiEnabled: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleTag: (String) -> Unit,
    onClearFormatting: () -> Unit,
    onOpenMoreFormatting: () -> Unit,
    onOpenPalette: () -> Unit,
    onTtsToggle: () -> Unit,
    onOpenDrawing: () -> Unit,
    onOpenAttachments: () -> Unit,
    onOpenAi: () -> Unit,
    onToggleKeyboard: () -> Unit,
    onOpenbgFontColor: () -> Unit,
    onOpenInlineLink: () -> Unit,
    onOpenEquation: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    matchCount: Int,
    currentMatchIndex: Int,
    onPreviousMatch: () -> Unit,
    onNextMatch: () -> Unit,
    caseSensitive: Boolean,
    onCaseSensitiveChange: (Boolean) -> Unit,
    fullWord: Boolean,
    onFullWordChange: (Boolean) -> Unit,
    decreaseIndent: () -> Unit,
    pasteFromClipboard: () -> Unit,
    insertCurrentDate: () -> Unit,
    applyTagWithVal: (String, String) -> Unit,
    onOpenFontSizeSheet: () -> Unit,
    onConvertBlock: () -> Unit,
    onDeleteBlock: () -> Unit,
    onMoveBlockUp: () -> Unit,
    onMoveBlockDown: () -> Unit
) {
    var currentMode by remember { mutableStateOf(EditorToolbarMode.MAIN) }

    androidx.compose.foundation.layout.Box(modifier = modifier.fillMaxWidth()) {
        when (currentMode) {
            EditorToolbarMode.MAIN -> FloatingEditorToolbar(
                aiEnabled = aiEnabled,
                canUndo = canUndo,
                canRedo = canRedo,
                isSpeaking = isSpeaking,
                onUndo = onUndo,
                onRedo = onRedo,
                onClearFormatting = onClearFormatting,
                onOpenMoreFormatting = onOpenMoreFormatting,
                onTexto = { currentMode = EditorToolbarMode.TEXT_FORMAT },
                onOpenSearch = { currentMode = EditorToolbarMode.SEARCH },
                onOpenPalette = onOpenPalette,
                onTtsToggle = onTtsToggle,
                onOpenDrawing = onOpenDrawing,
                onOpenAttachments = onOpenAttachments,
                onOpenAi = onOpenAi,
                onToggleKeyboard = onToggleKeyboard,
                onToggleTag = onToggleTag,
                decreaseIndent = decreaseIndent,
                pasteFromClipboard = pasteFromClipboard,
                insertCurrentDate = insertCurrentDate,
                onConvertBlock = onConvertBlock,
                onDeleteBlock = onDeleteBlock,
                onMoveBlockUp = onMoveBlockUp,
                onMoveBlockDown = onMoveBlockDown
            )

            EditorToolbarMode.TEXT_FORMAT -> TextoToolbar(
                activeTextStyles = activeTextStyles,
                mixedTextStyles = mixedTextStyles,
                onToggleTag = onToggleTag,
                onBack = { currentMode = EditorToolbarMode.MAIN },
                onOpenbgFontColor = onOpenbgFontColor,
                onOpenInlineLink = onOpenInlineLink,
                onOpenEquation = onOpenEquation,
                applyTagWithVal = applyTagWithVal,
                onOpenFontSizeSheet = onOpenFontSizeSheet
            )

            EditorToolbarMode.SEARCH -> InlineSearchBar(
                onClose = { currentMode = EditorToolbarMode.MAIN },
                searchQuery = searchQuery,
                onSearchQueryChange = onSearchQueryChange,
                matchCount = matchCount,
                currentMatchIndex = currentMatchIndex,
                onPrevious = onPreviousMatch,
                onNext = onNextMatch,
                caseSensitive = caseSensitive,
                onCaseSensitiveChange = onCaseSensitiveChange,
                fullWord = fullWord,
                onFullWordChange = onFullWordChange
            )
        }
    }
}

@Composable
private fun FloatingEditorToolbar(
    aiEnabled: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    isSpeaking: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClearFormatting: () -> Unit,
    onOpenMoreFormatting: () -> Unit,
    onTexto: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPalette: () -> Unit,
    onTtsToggle: () -> Unit,
    onOpenDrawing: () -> Unit,
    onOpenAttachments: () -> Unit,
    onOpenAi: () -> Unit,
    onToggleKeyboard: () -> Unit,
    onToggleTag: (String) -> Unit,
    decreaseIndent: () -> Unit,
    pasteFromClipboard: () -> Unit,
    insertCurrentDate: () -> Unit,
    onConvertBlock: () -> Unit,
    onDeleteBlock: () -> Unit,
    onMoveBlockUp: () -> Unit,
    onMoveBlockDown: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (aiEnabled) {
                ToolbarIconButton(
                    icon = Icons.Default.AutoAwesome,
                    contentDescription = stringResource(R.string.asistente_ia),
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onOpenAi
                )
                ToolbarDivider()
            }

            ToolbarIconButton(
                icon = Icons.Default.Add,
                contentDescription = stringResource(R.string.bloques),
                onClick = onOpenMoreFormatting
            )

            ToolbarIconButton(
                icon = Icons.Default.FormatShapes,
                contentDescription = stringResource(R.string.opciones_de_texto),
                onClick = onTexto
            )

            ToolbarIconButton(
                icon = Icons.AutoMirrored.Filled.Undo,
                contentDescription = stringResource(R.string.deshacer),
                enabled = canUndo,
                onClick = onUndo
            )

            ToolbarIconButton(
                icon = Icons.AutoMirrored.Filled.Redo,
                contentDescription = stringResource(R.string.rehacer),
                enabled = canRedo,
                onClick = onRedo
            )

            ToolbarIconButton(
                icon = Icons.Default.FormatClear,
                contentDescription = stringResource(R.string.limpiar_formato),
                onClick = onClearFormatting
            )
            ToolbarIconButton(
                icon = Icons.Default.SwapHoriz,
                contentDescription = stringResource(R.string.convertir_bloque),
                onClick = onConvertBlock
            )
            ToolbarIconButton(
                icon = Icons.Default.Delete,
                contentDescription = stringResource(R.string.eliminar_bloque),
                onClick = onDeleteBlock
            )

            ToolbarIconButton(
                icon = Icons.AutoMirrored.Filled.FormatIndentIncrease,
                contentDescription = stringResource(R.string.aumentar_sangria),
                onClick = { onToggleTag("indent")}
            )

            ToolbarIconButton(
                icon = Icons.AutoMirrored.Filled.FormatIndentDecrease,
                contentDescription = stringResource(R.string.disminuir_sangria),
                onClick = { decreaseIndent()}
            )
            ToolbarIconButton(
                icon = Icons.Default.ArrowDropUp,
                contentDescription = stringResource(R.string.subir_bloque),
                onClick = onMoveBlockUp
            )
            ToolbarIconButton(
                icon = Icons.Default.ArrowDropDown,
                contentDescription = stringResource(R.string.bajar_bloque),
                onClick = onMoveBlockDown
            )

            ToolbarDivider()

            ToolbarIconButton(
                icon = Icons.Default.Palette,
                contentDescription = stringResource(R.string.estilo_de_la_nota),
                tint = MaterialTheme.colorScheme.primary,
                onClick = onOpenPalette
            )

            ToolbarIconButton(
                icon = if (isSpeaking) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = if (isSpeaking) stringResource(R.string.detener_lectura) else stringResource(R.string.leer_en_voz_alta),
                tint = if (isSpeaking) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                onClick = onTtsToggle
            )

            ToolbarIconButton(
                icon = Icons.Default.Gesture,
                contentDescription = stringResource(R.string.anadir_dibujo),
                tint = MaterialTheme.colorScheme.primary,
                onClick = onOpenDrawing
            )

            ToolbarIconButton(
                icon = Icons.Default.AttachFile,
                contentDescription = stringResource(R.string.adjuntar_archivo),
                tint = MaterialTheme.colorScheme.primary,
                onClick = onOpenAttachments
            )

            ToolbarDivider()

            ToolbarIconButton(
                icon = Icons.Default.Search,
                contentDescription = stringResource(R.string.buscar),
                onClick = onOpenSearch
            )

            ToolbarIconButton(
                icon = Icons.Default.ContentPaste,
                contentDescription = stringResource(R.string.pegar_con_formato),
                onClick = { pasteFromClipboard() }
            )

            ToolbarIconButton(
                icon = Icons.Default.Today,
                contentDescription = stringResource(R.string.insertar_fecha),
                onClick = { insertCurrentDate() }
            )
        }

        ToolbarDivider()

        ToolbarIconButton(
            icon = Icons.Default.Keyboard,
            contentDescription = stringResource(R.string.alternar_teclado),
            tint = MaterialTheme.colorScheme.primary,
            onClick = onToggleKeyboard
        )
    }
}

@Composable
private fun TextoToolbar(
    activeTextStyles: Set<String>,
    mixedTextStyles: Set<String> = emptySet(),
    onToggleTag: (String) -> Unit,
    onBack: () -> Unit,
    onOpenbgFontColor: () -> Unit,
    onOpenInlineLink: () -> Unit,
    onOpenEquation: () -> Unit,
    applyTagWithVal: (String, String) -> Unit,
    onOpenFontSizeSheet: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ToolbarIconButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.volver),
            tint = MaterialTheme.colorScheme.primary,
            onClick = onBack
        )

        ToolbarIconButton(
            icon = Icons.Default.FormatPaint,
            contentDescription = stringResource(R.string.color_de_texto_y_fondo),
            onClick = onOpenbgFontColor
        )

        FormattingToggleButton(
          checked = "b" in activeTextStyles,
          mixed = "b" in mixedTextStyles,
          onCheckedChange = { onToggleTag("b") }
        ) {
          Icon(Icons.Default.FormatBold, contentDescription = stringResource(R.string.rich_bold))
        }
                FormattingToggleButton(
                    checked = "i" in activeTextStyles,
                    mixed = "i" in mixedTextStyles,
                    onCheckedChange = { onToggleTag("i") }
                ) {
                    Icon(Icons.Default.FormatItalic, contentDescription = stringResource(R.string.rich_italic))
                }
                FormattingToggleButton(
                    checked = "u" in activeTextStyles,
                    mixed = "u" in mixedTextStyles,
                    onCheckedChange = { onToggleTag("u") }
                ) {
                    Icon(Icons.Default.FormatUnderlined, contentDescription = stringResource(R.string.subrayado))
                }
                FormattingToggleButton(
                    checked = "s" in activeTextStyles,
                    mixed = "s" in mixedTextStyles,
                    onCheckedChange = { onToggleTag("s") }
                ) {
                    Icon(Icons.Default.FormatStrikethrough, contentDescription = stringResource(R.string.tachado))
                }

        ToolbarIconButton(
            icon = Icons.Default.Link, 
            contentDescription = stringResource(R.string.enlace), 
            onClick = onOpenInlineLink
        )
        FormattingToggleButton(
            checked = "code" in activeTextStyles,
            mixed = "code" in mixedTextStyles,
            onCheckedChange = { onToggleTag("code") }
        ) {
            Icon(
                imageVector = Icons.Default.Code,
                contentDescription = stringResource(R.string.rich_inline_code),
                modifier = Modifier.size(18.dp)
            )
        }
        ToolbarIconButton(
            icon = Icons.Default.Functions, 
            contentDescription = stringResource(R.string.ecuaciones), 
            onClick = onOpenEquation
        )
        FilledTonalIconToggleButton(
            checked = "sub" in activeTextStyles,
            onCheckedChange = { onToggleTag("sub") },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(Icons.Default.Subscript, contentDescription = "")
        }

        FilledTonalIconToggleButton(
            checked = "sup" in activeTextStyles,
            onCheckedChange = { onToggleTag("sup") },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(Icons.Default.Superscript, contentDescription = "")
        }

        ToolbarDivider()

        OutlinedButton(
            onClick = onOpenFontSizeSheet,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            modifier = Modifier.height(36.dp)
        ) {
            Icon(Icons.Default.TextFields, contentDescription = "")
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun InlineSearchBar(
    onClose: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    matchCount: Int,
    currentMatchIndex: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    caseSensitive: Boolean,
    onCaseSensitiveChange: (Boolean) -> Unit,
    fullWord: Boolean,
    onFullWordChange: (Boolean) -> Unit
) {
    var showMoreOptions by remember { mutableStateOf(false) }
    val searchState = rememberSyncedTextFieldState(searchQuery, onSearchQueryChange)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 96.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )

            OutlinedTextField(
                state = searchState,
                placeholder = { Text(stringResource(R.string.label_search), fontSize = 14.sp) },
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                )
            )

            Text(
                text = stringResource(R.string.search_match_counter, if (matchCount == 0) 0 else currentMatchIndex + 1, matchCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            ToolbarIconButton(
                icon = Icons.Default.ArrowUpward,
                contentDescription = stringResource(R.string.anterior),
                enabled = searchQuery.isNotEmpty() && matchCount > 0,
                onClick = onPrevious
            )

            ToolbarIconButton(
                icon = Icons.Default.ArrowDownward,
                contentDescription = stringResource(R.string.siguiente),
                enabled = searchQuery.isNotEmpty() && matchCount > 0,
                onClick = onNext
            )

            ToolbarIconButton(
                icon = if (showMoreOptions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = stringResource(R.string.mas_opciones),
                onClick = { showMoreOptions = !showMoreOptions }
            )

            ToolbarIconButton(
                icon = Icons.Default.Close,
                contentDescription = stringResource(R.string.cerrar_busqueda),
                onClick = onClose
            )
        }

        if (showMoreOptions) {
            SearchMoreOptions(
                caseSensitive = caseSensitive,
                onCaseSensitiveChange = onCaseSensitiveChange,
                fullWord = fullWord,
                onFullWordChange = onFullWordChange
            )
        }
    }
}

@Composable
private fun SearchMoreOptions(
    caseSensitive: Boolean,
    onCaseSensitiveChange: (Boolean) -> Unit,
    fullWord: Boolean,
    onFullWordChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = caseSensitive, onCheckedChange = onCaseSensitiveChange)
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.coincidir_mayusculas), style = MaterialTheme.typography.bodySmall)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = fullWord, onCheckedChange = onFullWordChange)
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.palabra_completa), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun ToolbarIconButton(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(36.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(20.dp),
            tint = if (enabled) tint else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        )
    }
}

@Composable
fun FormattingToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    mixed: Boolean = false,
    content: @Composable () -> Unit
) {
    FilledTonalIconToggleButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = Modifier.size(36.dp)
    ) {
        if (mixed) {
            // A medias no se enciende: se tiñe a mitad, para no prometer «quítalo» cuando la
            // pulsación va a aplicarlo a todo el rango (spec 077, RF-833).
            CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            ) {
                content()
            }
        } else {
            content()
        }
    }
}

@Composable
fun ToolbarDivider() {
    VerticalDivider(
        modifier = Modifier
            .height(20.dp)
            .padding(horizontal = 4.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F5F5)
@Composable
fun TextoPreview() {
    MaterialTheme {
        TextoToolbar(
            activeTextStyles = setOf("b", "i"),
            onToggleTag = {},
            onBack = {},
            onOpenbgFontColor = {},
            onOpenInlineLink = {},
            onOpenEquation = {},
            applyTagWithVal = { _, _ -> },
            onOpenFontSizeSheet = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F5F5)
@Composable
fun FloatingToolbarContainerPreview() {
    MaterialTheme {
        EditorToolbarContainer(
            activeTextStyles = setOf("b", "i"),
            isSpeaking = false,
            aiEnabled = true,
            canUndo = true,
            canRedo = false,
            onUndo = {},
            onRedo = {},
            onToggleTag = {},
            onClearFormatting = {},
            onOpenMoreFormatting = {},
            onOpenPalette = {},
            onTtsToggle = {},
            onOpenDrawing = {},
            onOpenAttachments = {},
            onOpenAi = {},
            onToggleKeyboard = {},
            onOpenbgFontColor = {},
            onOpenInlineLink = {},
            onOpenEquation = {},
            searchQuery = "",
            onSearchQueryChange = {},
            matchCount = 0,
            currentMatchIndex = 0,
            onPreviousMatch = {},
            onNextMatch = {},
            caseSensitive = false,
            onCaseSensitiveChange = {},
            fullWord = false,
            onFullWordChange = {},
            decreaseIndent = {},
            pasteFromClipboard = {},
            insertCurrentDate = {},
            applyTagWithVal = { _, _ -> },
            onOpenFontSizeSheet = {},
            onConvertBlock = {},
            onDeleteBlock = {},
            onMoveBlockUp = {},
            onMoveBlockDown = {}
        )
    }
}

@Preview
@Composable
fun SearchInlinePreview() {
    InlineSearchBar(
        searchQuery = "nota",
        onSearchQueryChange = {},
        matchCount = 3,
        currentMatchIndex = 0,
        onPrevious = {},
        onNext = {},
        onClose = {},
        caseSensitive = false,
        onCaseSensitiveChange = {},
        fullWord = false,
        onFullWordChange = {}
    )
}

@Preview
@Composable
fun SearchMorePreview() {
    MaterialTheme {
        SearchMoreOptions(
            caseSensitive = false,
            onCaseSensitiveChange = {},
            fullWord = false,
            onFullWordChange = {}
        )
    }
}