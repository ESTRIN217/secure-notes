package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.R
import com.example.data.model.DecryptedNote
import com.example.data.model.parseNoteContentAndAttachments
import com.example.data.model.parseTags
import com.estrin217.tema.components.SettingsBadge
import com.example.ui.settings.controlShape
import com.estrin217.tema.components.groupedCardShape
import com.example.util.CachedDateFormatters
import com.example.util.RichTextParser
import com.example.util.getNoteBackgroundColor

@Composable
fun NoteCardItem(
    decryptedNote: DecryptedNote,
    selected: Boolean,
    isCustomOrderActive: Boolean = false,
    isInTrash: Boolean = false,
    isGrid: Boolean = false,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onToggleFavorite: (() -> Unit)? = null,
    onToggleArchive: (() -> Unit)? = null,
    onRestore: (() -> Unit)? = null,
    onDeletePermanently: (() -> Unit)? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    dragModifier: Modifier = Modifier,
    onNavigateToDrawing: ((Int, String?) -> Unit)? = null,
    onNavigateToMediaViewer: ((type: String, src: String) -> Unit)? = null,
    onOpenMediaTab: ((type: String, src: String, noteId: Int) -> Unit)? = null,
    pageTitleById: (Int) -> String = { "" },
    shape: RoundedCornerShape = groupedCardShape(0, 1),
    modifier: Modifier = Modifier
) {
    val note = decryptedNote.note
    val cleanDateStr = remember(note.lastModified) { CachedDateFormatters.noteDate(note.lastModified) }
    val pageBlockLabel = stringResource(R.string.block_page)
    
    val tagsList = remember(note.tagsJson) { note.parseTags() }

    fun openMediaAttachment(type: String, src: String, noteId: Int) {
        val openTab = onOpenMediaTab
        if (openTab != null) {
            openTab(type, src, noteId)
            return
        }
        onNavigateToMediaViewer?.invoke(type, src)
    }

    val accentColor = note.backgroundColor
        ?.takeIf { it != 0 }
        ?.let { getNoteBackgroundColor(it) }

    Surface(
        shape = shape,
        color = when {
            selected -> MaterialTheme.colorScheme.secondaryContainer
            note.isEncrypted -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (accentColor != null) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = decryptedNote.title,
                    style = if (selected) MaterialTheme.typography.titleMediumEmphasized
                            else MaterialTheme.typography.titleMedium,
                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = if (isGrid) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val statusTint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                     else MaterialTheme.colorScheme.primary
                    if (note.isPinned) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = stringResource(R.string.pinned_label),
                            tint = statusTint,
                            modifier = Modifier
                                .size(18.dp)
                                .padding(end = 4.dp)
                        )
                    }
                    if (note.isEncrypted) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = stringResource(R.string.encrypted_label),
                            tint = statusTint,
                            modifier = Modifier
                                .size(18.dp)
                                .padding(end = 4.dp)
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = stringResource(R.string.selected_label),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val (displayText, visualAttachments) = remember(decryptedNote.content) {
                val content = decryptedNote.content
                val blocks = com.example.util.RichTextConverter.contentToBlocks(content)
                if (blocks != null) {
                    val textParts = mutableListOf<String>()
                    val attachments = mutableListOf<Triple<String, String, String>>()
                    var numberedCounter = 0
                    for (block in blocks) {
                        val blockText = com.example.util.RichTextConverter.segmentsToPlainText(block.ensureSegments())
                        when (block.type) {
                            com.example.data.model.BlockType.TEXT,
                            com.example.data.model.BlockType.CODE_BLOCK -> {
                                numberedCounter = 0
                                textParts.add(blockText)
                            }
                            com.example.data.model.BlockType.BULLET_LIST -> {
                                numberedCounter = 0
                                textParts.add("• $blockText")
                            }
                            com.example.data.model.BlockType.NUMBERED_LIST -> {
                                numberedCounter++
                                textParts.add("$numberedCounter. $blockText")
                            }
                            com.example.data.model.BlockType.QUOTE -> {
                                numberedCounter = 0
                                textParts.add("▎ $blockText")
                            }
                            com.example.data.model.BlockType.CALLOUT -> {
                                numberedCounter = 0
                                textParts.add("💡 $blockText")
                            }
                            com.example.data.model.BlockType.PAGE -> {
                                numberedCounter = 0
                                val icon = if (block.meta["iconType"] == "emoji") block.meta["iconValue"].orEmpty() else "🔗"
                                val linkedId = block.meta["noteId"]?.toIntOrNull()
                                val pageText = linkedId?.let { pageTitleById(it) }
                                    .orEmpty()
                                    .ifBlank { blockText }
                                    .ifBlank { pageBlockLabel }
                                textParts.add("$icon $pageText")
                            }
                            com.example.data.model.BlockType.PAGE_LINK -> {
                                numberedCounter = 0
                                val linkedId = block.meta["noteId"]?.toIntOrNull()
                                val pageLinkText = linkedId?.let { pageTitleById(it) }
                                    .orEmpty()
                                    .ifBlank { blockText }
                                    .ifBlank { pageBlockLabel }
                                textParts.add("🔗 $pageLinkText")
                            }
                            com.example.data.model.BlockType.CHECKLIST_ITEM -> {
                                numberedCounter = 0
                                val prefix = if (block.meta["checked"] == "true") "☑ " else "☐ "
                                textParts.add("$prefix$blockText")
                            }
                            com.example.data.model.BlockType.HEADING1,
                            com.example.data.model.BlockType.HEADING2,
                            com.example.data.model.BlockType.HEADING3 -> {
                                numberedCounter = 0
                                textParts.add(blockText)
                            }
                            com.example.data.model.BlockType.IMAGE -> attachments.add(Triple("image", block.content, ""))
                            com.example.data.model.BlockType.VIDEO -> {
                                numberedCounter = 0
                                attachments.add(Triple("video", block.content, ""))
                            }
                            com.example.data.model.BlockType.AUDIO -> {
                                numberedCounter = 0
                                attachments.add(Triple("audio", block.content, ""))
                            }
                            com.example.data.model.BlockType.DRAWING -> {
                                numberedCounter = 0
                                if (!block.isWysiwygDrawing) {
                                    val previewPath = block.meta["previewPath"] ?: ""
                                    attachments.add(Triple("drawing", block.content, previewPath))
                                }
                            }
                            com.example.data.model.BlockType.BOOKMARK -> {
                                numberedCounter = 0
                                textParts.add(blockText)
                            }
                            com.example.data.model.BlockType.MEETING -> {
                                numberedCounter = 0
                                com.example.data.model.MeetingNote
                                    .fromJson(block.meta[com.example.data.model.MeetingNote.META_KEY])
                                    .plainText()
                                    .takeIf { it.isNotBlank() }
                                    ?.let { textParts.add(it) }
                            }
                            else -> numberedCounter = 0
                        }
                    }
                    Pair(textParts.joinToString("\n"), attachments)
                } else {
                    val (cleanNoteText, allAttachments) = com.example.data.model.parseNoteContentAndAttachments(content)
                    val fromLegacy = allAttachments.filter { it.type in listOf("drawing", "image", "video") }
                    val fromMediaTags = mutableListOf<Pair<String, String>>()
                    val regex = Regex("<(img|video)\\s+src=\"([^\"]+)\"\\s*/>")
                    regex.findAll(cleanNoteText).forEach { match ->
                        val tagType = match.groupValues[1]
                        val src = match.groupValues[2]
                        val normType = when (tagType) { "img" -> "image"; else -> tagType }
                        fromMediaTags.add(normType to src)
                    }
                    val attachList = fromLegacy.map { Triple(it.type, it.path, it.name) } +
                        fromMediaTags.map { Triple(it.first, it.second, "") }
                    Pair(cleanNoteText, attachList)
                }
            }

            val formattedContent = remember(displayText) {
                com.example.util.RichTextParser.parse(displayText, hideTags = true)
            }

            Text(
                text = formattedContent,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (isGrid) 3 else 4,
                overflow = TextOverflow.Ellipsis
            )

            if (visualAttachments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    visualAttachments.forEach { (type, pathOrSrc, thumbPath) ->
                        Surface(
                            modifier = Modifier
                                .width(120.dp)
                                .height(90.dp)
                                .clickable {
                                    when (type) {
                                        "drawing" -> onNavigateToDrawing?.invoke(note.id, pathOrSrc)
                                        else -> openMediaAttachment(type, pathOrSrc, note.id)
                                    }
                                },
                            shape = controlShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                when (type) {
                                    "drawing" -> {
                                        AsyncImage(
                                            model = thumbPath,
                                            contentDescription = stringResource(R.string.attachment_drawing),
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    "image" -> {
                                        AsyncImage(
                                            model = pathOrSrc,
                                            contentDescription = stringResource(R.string.attachment_image),
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    "video" -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(MaterialTheme.colorScheme.secondaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = stringResource(id = R.string.cd_play_video),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(36.dp)
                                            )
                                        }
                                    }
                                    "audio" -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(MaterialTheme.colorScheme.secondaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.MusicNote,
                                                contentDescription = stringResource(R.string.attachment_audio),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(36.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isGrid) {
                if (tagsList.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tagsList.take(2).forEach { tag ->
                            SettingsBadge(
                                text = tag,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isInTrash) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(
                                onClick = onRestore ?: {},
                                modifier = Modifier.size(40.dp).testTag("note_restore_${note.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Restore,
                                    contentDescription = stringResource(id = R.string.action_restore),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = onDeletePermanently ?: {},
                                modifier = Modifier.size(40.dp).testTag("note_delete_perm_${note.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteForever,
                                    contentDescription = stringResource(id = R.string.action_delete_perm),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else {
                        if (isCustomOrderActive && onMoveUp != null && onMoveDown != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!isGrid) {
                                    IconButton(
                                        onClick = onMoveUp,
                                        modifier = Modifier.size(40.dp).testTag("move_up_${note.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowUpward,
                                            contentDescription = stringResource(id = R.string.action_move_up),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(2.dp))
                                    IconButton(
                                        onClick = onMoveDown,
                                        modifier = Modifier.size(40.dp).testTag("move_down_${note.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowDownward,
                                            contentDescription = stringResource(id = R.string.action_move_down),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(2.dp))
                                }
                                IconButton(
                                    onClick = {},
                                    modifier = Modifier
                                        .size(40.dp)
                                        .then(dragModifier)
                                        .testTag("drag_handle_${note.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DragHandle,
                                        contentDescription = stringResource(R.string.drag_to_reorder),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = cleanDateStr,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (onToggleFavorite != null) {
                                    IconButton(
                                        onClick = onToggleFavorite,
                                        modifier = Modifier.size(40.dp).testTag("note_favorite_${note.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (note.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = stringResource(id = R.string.nav_favorites),
                                            tint = if (note.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                if (onToggleArchive != null) {
                                    IconButton(
                                        onClick = onToggleArchive,
                                        modifier = Modifier.size(40.dp).testTag("note_archive_${note.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (note.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                                            contentDescription = stringResource(id = R.string.nav_archived),
                                            tint = if (note.isArchived) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // List of tag indicators
                    Row(modifier = Modifier.weight(1f)) {
                        tagsList.take(3).forEach { tag ->
                            SettingsBadge(
                                text = tag,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                        }
                    }

                    if (isInTrash) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onRestore ?: {},
                                modifier = Modifier.size(40.dp).testTag("note_restore_${note.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Restore,
                                    contentDescription = stringResource(id = R.string.action_restore),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = onDeletePermanently ?: {},
                                modifier = Modifier.size(40.dp).testTag("note_delete_perm_${note.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteForever,
                                    contentDescription = stringResource(id = R.string.action_delete_perm),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (onToggleFavorite != null) {
                                IconButton(
                                    onClick = onToggleFavorite,
                                    modifier = Modifier.size(40.dp).testTag("note_favorite_${note.id}")
                                ) {
                                    Icon(
                                        imageVector = if (note.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = stringResource(id = R.string.nav_favorites),
                                        tint = if (note.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (onToggleArchive != null) {
                                IconButton(
                                    onClick = onToggleArchive,
                                    modifier = Modifier.size(40.dp).testTag("note_archive_${note.id}")
                                ) {
                                    Icon(
                                        imageVector = if (note.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                                        contentDescription = stringResource(id = R.string.nav_archived),
                                        tint = if (note.isArchived) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (isCustomOrderActive && onMoveUp != null && onMoveDown != null) {
                                IconButton(
                                    onClick = onMoveUp,
                                    modifier = Modifier.size(40.dp).testTag("move_up_${note.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowUpward,
                                        contentDescription = stringResource(id = R.string.action_move_up),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(2.dp))
                                IconButton(
                                    onClick = onMoveDown,
                                    modifier = Modifier.size(40.dp).testTag("move_down_${note.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDownward,
                                        contentDescription = stringResource(id = R.string.action_move_down),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = cleanDateStr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
}
                        }
                    }
                }
            } }
        }
    }
