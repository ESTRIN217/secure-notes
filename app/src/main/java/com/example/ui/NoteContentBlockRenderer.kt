package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import coil3.video.videoFrameMillis
import com.example.R
import com.example.data.model.BlockRenderContext
import com.estrin217.visormedia.ui.AudioPlayerWidget
import com.estrin217.visormedia.util.VideoUrlHelper
import com.example.data.model.ColumnAlignment
import com.example.data.model.NoteContentBlock
import com.example.ui.drawing.drawingPaper
import com.example.ui.settings.controlShape
import com.estrin217.tema.components.groupedCardShape
import com.example.util.RichTextParser

@Composable
fun NoteContentBlock.RenderContent(
    context: BlockRenderContext,
    modifier: Modifier = Modifier
) {
    when (this) {
        is NoteContentBlock.TextBlock -> renderTextBlock(context, modifier)
        is NoteContentBlock.ChecklistItemBlock -> renderChecklistItemBlock(context, modifier)
        is NoteContentBlock.ImageBlock -> renderImageBlock(context, modifier)
        is NoteContentBlock.VideoBlock -> renderVideoBlock(context, modifier)
        is NoteContentBlock.AudioBlock -> renderAudioBlock(context, modifier)
        is NoteContentBlock.DrawingBlock -> renderDrawingBlock(context, modifier)
        is NoteContentBlock.VoiceBlock -> renderVoiceBlock(context, modifier)
        is NoteContentBlock.FileBlock -> renderFileBlock(context, modifier)
        is NoteContentBlock.BookmarkBlock -> renderBookmarkBlock(context, modifier)
        is NoteContentBlock.TableBlock -> renderTableBlock(context, modifier)
        is NoteContentBlock.HorizontalRuleBlock -> renderHorizontalRuleBlock(context, modifier)
        is NoteContentBlock.CollapsibleBlock -> renderCollapsibleBlock(context, modifier)
    }
}

private const val MEDIA_CARD_SHAPE_SIZE = 12

@Composable
private fun MediaCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(MEDIA_CARD_SHAPE_SIZE.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Box { content() }
    }
}

@Composable
private fun MediaActionsOverlay(
    onDelete: () -> Unit,
    onMore: (() -> Unit)? = null
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (onMore != null) {
                FilledIconButton(
                    onClick = onMore,
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(id = R.string.cd_block_more),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            FilledIconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(id = R.string.cd_remove),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun NoteContentBlock.TextBlock.renderTextBlock(
    context: BlockRenderContext,
    modifier: Modifier
) {
    val block = this
    if (annotatedString.isNotEmpty()) {
        Box(modifier = modifier) {
            @Suppress("DEPRECATION")
            ClickableText(
                text = annotatedString,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = textAlign ?: TextAlign.Start
                ),
                onClick = { offset ->
                    annotatedString.getStringAnnotations("URL", offset, offset)
                        .firstOrNull()?.let { annotation ->
                            val rawOffset = rawStart + parseResult.transformedToOriginal(offset)
                            context.onUrlClicked(annotation.item, rawOffset)
                        }
                }
            )
        }
    }
}

@Composable
private fun NoteContentBlock.ChecklistItemBlock.renderChecklistItemBlock(
    context: BlockRenderContext,
    modifier: Modifier
) {
    val block = this
    Box(modifier = modifier) {
        Row(
            // La casilla acompaña a la primera línea del texto (spec 079).
            verticalAlignment = Alignment.Top,
            modifier = Modifier.clickable {
                context.onChecklistToggle?.invoke(globalIndex, isChecked)
            }
        ) {
            Icon(
                imageVector = if (isChecked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                contentDescription = if (isChecked) stringResource(id = R.string.cd_checked) else stringResource(id = R.string.cd_unchecked),
                tint = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp).size(24.dp)
            )
            @Suppress("DEPRECATION")
            ClickableText(
                text = text,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = if (isChecked) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (isChecked) TextDecoration.LineThrough else null
                ),
                onClick = { offset ->
                    text.getStringAnnotations("URL", offset, offset)
                        .firstOrNull()?.let { annotation ->
                            val rawOffset = rawStart + parseResult.transformedToOriginal(offset)
                            context.onUrlClicked(annotation.item, rawOffset)
                        }
                }
            )
        }
    }
}

@Composable
private fun NoteContentBlock.ImageBlock.renderImageBlock(
    context: BlockRenderContext,
    modifier: Modifier
) {
    val block = this
    val isFullWidth = align == null || align == "center"
    val widthFraction = if (isFullWidth) 1f else 0.5f
    val horizontalAlign = when (align) {
        "left" -> Alignment.CenterStart
        "right" -> Alignment.CenterEnd
        else -> Alignment.Center
    }
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = horizontalAlign
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(widthFraction),
            shape = groupedCardShape(0, 1),
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Box {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    SubcomposeAsyncImage(
                        model = src,
                        contentDescription = stringResource(R.string.attachment_image),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .clip(controlShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable {
                                if (linkUrl != null) {
                                    context.onUrlClicked(linkUrl, 0)
                                } else {
                                    context.onNavigateToMediaViewer("image", src)
                                }
                            },
                        contentScale = ContentScale.Fit,
                        loading = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            }
                        },
                        error = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.errorContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = stringResource(R.string.note_image_load_error),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.note_image_load_error),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    )
                    if (!caption.isNullOrBlank()) {
                        Text(
                            text = caption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        )
                    }
                }
                MediaActionsOverlay(
                    onDelete = { context.onDeleteBlock(block) },
                    onMore = context.onOpenBlockMore?.let { { it(block) } }
                )
            }
        }
    }
}

@Composable
private fun NoteContentBlock.VideoBlock.renderVideoBlock(
    context: BlockRenderContext,
    modifier: Modifier
) {
    val block = this
    val isFullWidth = align == null || align == "center"
    val widthFraction = if (isFullWidth) 1f else 0.5f
    val horizontalAlign = when (align) {
        "left" -> Alignment.CenterStart
        "right" -> Alignment.CenterEnd
        else -> Alignment.Center
    }
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = horizontalAlign
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(widthFraction),
            shape = groupedCardShape(0, 1),
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(controlShape)) {
                    val contexto = LocalContext.current
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable {
                                // La misma regla que el bloque editable (spec 023, RF-149).
                                if (VideoUrlHelper.opensInApp(src)) {
                                    context.onNavigateToMediaViewer("video", src)
                                } else {
                                    abrirVideoFuera(contexto, src)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val youTubeThumb = if (VideoUrlHelper.isYouTubeUrl(src)) {
                            VideoUrlHelper.youTubeThumbnail(src)
                        } else {
                            null
                        }
                        if (youTubeThumb != null) {
                            SubcomposeAsyncImage(
                                model = youTubeThumb,
                                contentDescription = stringResource(id = R.string.cd_play_video),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                loading = {},
                                error = {}
                            )
                        } else if (!VideoUrlHelper.isWebVideoUrl(src)) {
                            SubcomposeAsyncImage(
                                model = ImageRequest.Builder(contexto)
                                    .data(src)
                                    .videoFrameMillis(0)
                                    .build(),
                                contentDescription = stringResource(id = R.string.cd_play_video),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                loading = {},
                                error = {}
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = stringResource(id = R.string.cd_play_video),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp).size(24.dp)
                            )
                        }
                    }
                    MediaActionsOverlay(
                        onDelete = { context.onDeleteBlock(block) },
                        onMore = context.onOpenBlockMore?.let { { it(block) } }
                    )
                }
                if (!caption.isNullOrBlank()) {
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteContentBlock.AudioBlock.renderAudioBlock(
    context: BlockRenderContext,
    modifier: Modifier
) {
    val block = this
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = groupedCardShape(0, 1),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Box {
            AudioPlayerWidget(path = src, modifier = Modifier.fillMaxWidth().padding(12.dp))
            MediaActionsOverlay(
                onDelete = { context.onDeleteBlock(block) },
                onMore = context.onOpenBlockMore?.let { { it(block) } }
            )
        }
    }
}

@Composable
private fun NoteContentBlock.DrawingBlock.renderDrawingBlock(
    context: BlockRenderContext,
    modifier: Modifier
) {
    val block = this
    val isFullWidth = align == null || align == "center"
    val widthFraction = if (isFullWidth) 1f else 0.5f
    val horizontalAlign = when (align) {
        "left" -> Alignment.CenterStart
        "right" -> Alignment.CenterEnd
        else -> Alignment.Center
    }
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = horizontalAlign
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(widthFraction),
            shape = groupedCardShape(0, 1),
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Box {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    if (strokes != null) {
                        DrawingStrokesView(
                            strokes = strokes,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(controlShape)
                                .background(drawingPaper)
                        )
                    } else {
                        AsyncImage(
                            model = previewPath,
                            contentDescription = stringResource(R.string.attachment_drawing),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp)
                                .clip(controlShape)
                                .background(drawingPaper)
                                .clickable { context.onNavigateToDrawing(context.noteId, jsonPath) },
                            contentScale = ContentScale.Fit
                        )
                    }
                    if (!caption.isNullOrBlank()) {
                        Text(
                            text = caption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        )
                    }
                }
                MediaActionsOverlay(
                    onDelete = { context.onDeleteBlock(block) },
                    onMore = context.onOpenBlockMore?.let { { it(block) } }
                )
            }
        }
    }
}

@Composable
private fun NoteContentBlock.VoiceBlock.renderVoiceBlock(
    context: BlockRenderContext,
    modifier: Modifier
) {
    val block = this
    MediaCard(modifier = modifier.wrapContentHeight()) {
        AudioPlayerWidget(path = path, modifier = Modifier.fillMaxWidth().padding(12.dp))
        MediaActionsOverlay(
            onDelete = { context.onDeleteBlock(block) },
            onMore = context.onOpenBlockMore?.let { { it(block) } }
        )
    }
}

@Composable
private fun NoteContentBlock.FileBlock.renderFileBlock(
    context: BlockRenderContext,
    modifier: Modifier
) {
    val block = this
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = groupedCardShape(0, 1),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = fileIconForName(name),
                contentDescription = stringResource(R.string.attachment_file),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            context.onOpenBlockMore?.let { openMore ->
                IconButton(onClick = { openMore(block) }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.cd_block_more),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            IconButton(onClick = { context.onDeleteBlock(block) }) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.cd_remove),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun NoteContentBlock.BookmarkBlock.renderBookmarkBlock(
    context: BlockRenderContext,
    modifier: Modifier
) {
    val block = this
    val host = try {
        android.net.Uri.parse(url).host?.removePrefix("www.").orEmpty()
    } catch (e: Exception) {
        ""
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = groupedCardShape(0, 1),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { context.onUrlClicked(url, 0) }
                    .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!favicon.isNullOrBlank()) {
                    AsyncImage(
                        model = favicon,
                        contentDescription = stringResource(R.string.block_bookmark_open),
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = stringResource(R.string.block_bookmark_open),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title?.takeIf { it.isNotBlank() } ?: host.ifBlank { url },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!description.isNullOrBlank()) {
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = host.ifBlank { url },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                context.onOpenBlockMore?.let { openMore ->
                    IconButton(onClick = { openMore(block) }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.cd_block_more),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                IconButton(onClick = { context.onDeleteBlock(block) }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_remove),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            if (!caption.isNullOrBlank()) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun NoteContentBlock.TableBlock.renderTableBlock(
    context: BlockRenderContext,
    modifier: Modifier
) {
    val block = this
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .clickable {
                    context.onEditTable?.invoke(block)
                }
        ) {
            if (headers.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                ) {
                    headers.forEachIndexed { colIndex, header ->
                        val align = columnAlignment.getOrNull(colIndex) ?: ColumnAlignment.Start
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = when (align) {
                                ColumnAlignment.Center -> Alignment.Center
                                ColumnAlignment.End -> Alignment.CenterEnd
                                else -> Alignment.CenterStart
                            }
                        ) {
                            Text(
                                text = header,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }

            rows.forEachIndexed { rowIndex, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (rowIndex % 2 == 1)
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
                            else Color.Transparent
                        )
                ) {
                    val cellCount = maxOf(row.size, if (headers.isNotEmpty()) headers.size else row.size)
                    for (colIndex in 0 until cellCount) {
                        val cell = row.getOrElse(colIndex) { "" }
                        val cellAlign = cellAlignment.getOrNull(rowIndex)?.getOrNull(colIndex)
                        val align = cellAlign ?: columnAlignment.getOrNull(colIndex) ?: ColumnAlignment.Start
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = when (align) {
                                ColumnAlignment.Center -> Alignment.Center
                                ColumnAlignment.End -> Alignment.CenterEnd
                                else -> Alignment.CenterStart
                            }
                        ) {
                            Text(
                                text = cell,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (rowIndex < rows.lastIndex) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun NoteContentBlock.HorizontalRuleBlock.renderHorizontalRuleBlock(
    context: BlockRenderContext,
    modifier: Modifier
) {
    val block = this
    Box(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
        // Igual que las tarjetas de media: la X solo aparece cuando el bloque está
        // seleccionado, para que una línea decorativa no esté estorbando siempre.
        if (context.isActive) {
            IconButton(
                onClick = { context.onDeleteBlock(block) },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(id = R.string.cd_remove),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun NoteContentBlock.CollapsibleBlock.renderCollapsibleBlock(
    context: BlockRenderContext,
    modifier: Modifier
) {
    val block = this
    var expanded by remember { mutableStateOf(isExpanded) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = groupedCardShape(0, 1),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = stringResource(if (expanded) R.string.cd_collapse else R.string.cd_expand),
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(if (expanded) 180f else 0f),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Box(modifier = Modifier.padding(start = 56.dp, end = 18.dp, bottom = 14.dp)) {
                    if (content.isNotBlank()) {
                        @Suppress("DEPRECATION")
                        ClickableText(
                            text = RichTextParser.parse(content, hideTags = true),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            onClick = { }
                        )
                    }
                }
            }
        }
    }
}
