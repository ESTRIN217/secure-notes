package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.estrin217.tema.components.SettingsSectionHeader
import com.estrin217.tema.components.groupedInnerRadius
import com.estrin217.tema.components.groupedOuterRadius

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreFormattingSheet(
    convertBlockMode: Boolean,
    onDismiss: () -> Unit,
    onCommandSelected: (BlockCommand) -> Unit,
    textToTableAvailable: Boolean = false
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                SettingsSectionHeader(
                    title = stringResource(
                        if (convertBlockMode) R.string.block_convert_title else R.string.block_section_basic
                    )
                )
            }

            commandItems(
                commands = BLOCK_COMMANDS.filter { it.section == BlockSection.BASIC } +
                    if (convertBlockMode && textToTableAvailable) listOf(ConvertTextToTableCommand)
                    else emptyList(),
                onCommandSelected = onCommandSelected
            )

            val blocks = BLOCK_COMMANDS.filter { it.section == BlockSection.ADVANCED }
            if (blocks.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SettingsSectionHeader(title = stringResource(R.string.block_section_advanced))
                }
                commandItems(commands = blocks, onCommandSelected = onCommandSelected)
            }

            val links = BLOCK_COMMANDS.filter { it.section == BlockSection.LINK }
            if (links.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SettingsSectionHeader(title = stringResource(R.string.block_section_link))
                }
                commandItems(commands = links, onCommandSelected = onCommandSelected)
            }

            val media = BLOCK_COMMANDS.filter { it.section == BlockSection.MEDIA }
            if (media.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SettingsSectionHeader(title = stringResource(R.string.block_section_media))
                }
                commandItems(commands = media, onCommandSelected = onCommandSelected)
            }
        }
    }
}

/** Fila a fila: las tarjetas de una misma fila comparten grupo (RF-478). */
private fun LazyGridScope.commandItems(
    commands: List<BlockCommand>,
    onCommandSelected: (BlockCommand) -> Unit
) {
    itemsIndexed(items = commands, key = { _, command -> command.labelRes }) { index, command ->
        MoreFormattingGridItem(
            command = command,
            shape = gridCardShape(index, commands.size),
            onClick = { onCommandSelected(command) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoreFormattingGridItem(
    command: BlockCommand,
    shape: RoundedCornerShape,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = command.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(command.labelRes),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Spec 053, RF-478. Forma de una tarjeta de la cuadrícula de [columns] columnas: se agrupa por
 * fila y por columna, así que una esquina solo es exterior si lo es en los dos ejes. La última
 * fila con menos elementos trata su última tarjeta como si fuera también la última columna.
 */
internal fun gridCardShape(index: Int, total: Int, columns: Int = 2): RoundedCornerShape {
    if (total <= 1) return RoundedCornerShape(groupedOuterRadius)
    val rows = (total + columns - 1) / columns
    val row = index / columns
    val column = index % columns
    val lastRowSize = total - (rows - 1) * columns
    val lastColumn = if (row == rows - 1) lastRowSize - 1 else columns - 1
    return RoundedCornerShape(
        topStart = gridCorner(atVerticalEdge = row == 0, atHorizontalEdge = column == 0),
        topEnd = gridCorner(atVerticalEdge = row == 0, atHorizontalEdge = column == lastColumn),
        bottomStart = gridCorner(atVerticalEdge = row == rows - 1, atHorizontalEdge = column == 0),
        bottomEnd = gridCorner(atVerticalEdge = row == rows - 1, atHorizontalEdge = column == lastColumn)
    )
}

private fun gridCorner(atVerticalEdge: Boolean, atHorizontalEdge: Boolean): Dp =
    if (atVerticalEdge && atHorizontalEdge) groupedOuterRadius else groupedInnerRadius
