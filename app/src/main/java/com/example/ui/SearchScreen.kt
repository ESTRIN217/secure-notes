package com.example.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.AppConstants
import com.example.ui.NoteCardItem
import com.example.R
import com.example.data.model.DecryptedNote
import com.example.data.model.parseTags
import com.example.data.model.visibleTagFilters
import com.estrin217.tema.components.SettingsSectionHeader
import com.estrin217.tema.components.groupedCardShape
import com.estrin217.tema.components.groupedRowShape
import com.example.ui.viewmodel.NotesViewModel
import com.example.util.getColorName
import com.example.util.getNoteBackgroundColor
import org.json.JSONArray
import com.estrin217.tema.components.SettingsSearchBar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    viewModel: NotesViewModel,
    onNavigateToEditor: (Int) -> Unit,
    onBack: () -> Unit,
    onNavigateToDrawing: (Int, String?) -> Unit,
    onNavigateToMediaViewer: (String, String) -> Unit,
    onOpenMediaTab: ((type: String, src: String, noteId: Int) -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE) }

    val isGridView = remember { prefs.getBoolean("is_grid_view", false) }

    var recentSearches by remember {
        mutableStateOf(
            prefs.getString("recent_searches", "")?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
        )
    }

    var filterFavorite by remember { mutableStateOf(false) }
    var filterArchived by remember { mutableStateOf(false) }
    var filterTag by remember { mutableStateOf<String?>(null) }
    var filterColorId by remember { mutableStateOf<Int?>(null) }

    val allTags by viewModel.availableTags.collectAsState()
    // Mismas etiquetas de app que en la lista principal: solo mientras alguna nota las lleve.
    val tagFilters = remember(allTags, searchResults) {
        visibleTagFilters(allTags, searchResults.map { it.note })
    }

    var showTagDropdown by remember { mutableStateOf(false) }
    var showColorDropdown by remember { mutableStateOf(false) }

    val filteredResults = remember(searchResults, searchQuery, filterFavorite, filterArchived, filterTag, filterColorId) {
        searchResults.filter { decryptedNote ->
            val note = decryptedNote.note

            val matchesQuery = searchQuery.isBlank() ||
                decryptedNote.title.contains(searchQuery, ignoreCase = true) ||
                com.example.util.RichTextConverter.contentToPlainText(decryptedNote.content, context)
                    .contains(searchQuery, ignoreCase = true)

            val matchesFavorite = !filterFavorite || note.isFavorite

            val matchesArchived = !filterArchived || note.isArchived

            val matchesTag = filterTag == null || note.parseTags().contains(filterTag)

            val matchesColor = filterColorId == null || (note.backgroundColor == filterColorId)

            matchesQuery && matchesFavorite && matchesArchived && matchesTag && matchesColor
        }
    }

    val isFilteringActive = searchQuery.isNotBlank() || filterFavorite || filterArchived || filterTag != null || filterColorId != null

    val focusRequester = remember { FocusRequester() }

    fun addRecentSearch(query: String) {
        if (query.isBlank()) return
        val trimmed = query.trim()
        val updated = (listOf(trimmed) + recentSearches.filter { it != trimmed }).take(6)
        recentSearches = updated
        prefs.edit().putString("recent_searches", updated.joinToString(",")).apply()
    }

    fun removeRecentSearch(query: String) {
        val updated = recentSearches.filter { it != query }
        recentSearches = updated
        prefs.edit().putString("recent_searches", updated.joinToString(",")).apply()
    }

    fun clearAllRecentSearches() {
        recentSearches = emptyList()
        prefs.edit().remove("recent_searches").apply()
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.searchQuery.value = ""
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Scaffold(
        topBar = {
          TopAppBar(
            title = {
              SettingsSearchBar(
                        query = searchQuery,
                        onQueryChange = { viewModel.searchQuery.value = it },
                        clearContentDescription = stringResource(R.string.clear_search),
                        modifier = Modifier
                            .focusRequester(focusRequester)
                            .testTag("search_input_field"),
                        placeholder = stringResource(R.string.search_placeholder),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        onKeyboardAction = KeyboardActionHandler { addRecentSearch(searchQuery) }
                    )
            },
            navigationIcon = {
              IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
            }
          )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(id = R.string.label_filter_by),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 10.dp)
                )

                SearchFilterChip(
                    label = stringResource(id = R.string.label_favorites),
                    selected = filterFavorite,
                    shape = groupedRowShape(0, 4),
                    leadingIcon = {
                        Icon(
                            imageVector = if (filterFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = stringResource(R.string.favorite_filter),
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = { filterFavorite = !filterFavorite },
                    modifier = Modifier.testTag("filter_chip_favorite")
                )

                SearchFilterChip(
                    label = stringResource(id = R.string.label_archived),
                    selected = filterArchived,
                    shape = groupedRowShape(1, 4),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Archive,
                            contentDescription = stringResource(R.string.archive_filter),
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = { filterArchived = !filterArchived },
                    modifier = Modifier.testTag("filter_chip_archived")
                )

                Box {
                    SearchFilterChip(
                        label = if (filterTag == null) stringResource(id = R.string.label_tags_filter) else "${stringResource(id = R.string.label_tags_filter)}: $filterTag",
                        selected = filterTag != null,
                        shape = groupedRowShape(2, 4),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.LocalOffer,
                                contentDescription = stringResource(R.string.tag_filter),
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (filterTag != null) {
                                IconButton(onClick = { filterTag = null }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.clear_tag_filter),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        onClick = { showTagDropdown = true },
                        modifier = Modifier.testTag("filter_chip_tag")
                    )

                    DropdownMenu(
                        expanded = showTagDropdown,
                        onDismissRequest = { showTagDropdown = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(id = R.string.label_all)) },
                            onClick = {
                                filterTag = null
                                showTagDropdown = false
                            }
                        )
                        tagFilters.forEach { tag ->
                            DropdownMenuItem(
                                text = { Text(tag.name) },
                                onClick = {
                                    filterTag = tag.name
                                    showTagDropdown = false
                                }
                            )
                        }
                    }
                }

                Box {
                    SearchFilterChip(
                        label = if (filterColorId == null) stringResource(id = R.string.label_color_filter) else "${stringResource(id = R.string.label_color_filter)}: ${getColorName(filterColorId)}",
                        selected = filterColorId != null,
                        shape = groupedRowShape(3, 4),
                        leadingIcon = {
                            if (filterColorId != null && filterColorId != 0) {
                                val isDark = isSystemInDarkTheme()
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(getNoteBackgroundColor(filterColorId, isDark))
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = stringResource(R.string.color_filter),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        trailingIcon = {
                            if (filterColorId != null) {
                                IconButton(onClick = { filterColorId = null }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.clear_color_filter),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        onClick = { showColorDropdown = true },
                        modifier = Modifier.testTag("filter_chip_color")
                    )

                    DropdownMenu(
                        expanded = showColorDropdown,
                        onDismissRequest = { showColorDropdown = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(id = R.string.label_all)) },
                            onClick = {
                                filterColorId = null
                                showColorDropdown = false
                            }
                        )
                        (1..6).forEach { colorId ->
                            val colorLabel = when (colorId) {
                                1 -> stringResource(id = R.string.label_color_blue)
                                2 -> stringResource(id = R.string.label_color_green)
                                3 -> stringResource(id = R.string.label_color_yellow)
                                4 -> stringResource(id = R.string.label_color_pink)
                                5 -> stringResource(id = R.string.label_color_purple)
                                6 -> stringResource(id = R.string.label_color_orange)
                                else -> ""
                            }
                            val isDark = isSystemInDarkTheme()
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(getNoteBackgroundColor(colorId, isDark))
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                        )
                                        Text(colorLabel)
                                    }
                                },
                                onClick = {
                                    filterColorId = colorId
                                    showColorDropdown = false
                                }
                            )
                        }
                    }
                }
            }

            if (!isFilteringActive) {
                if (recentSearches.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsSectionHeader(stringResource(id = R.string.search_recent))
                        TextButton(onClick = { clearAllRecentSearches() }) {
                            Text(
                                text = stringResource(R.string.clear_all),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recentSearches.forEach { search ->
                            SearchSuggestionChip(
                                text = search,
                                onClick = {
                                    viewModel.searchQuery.value = search
                                    addRecentSearch(search)
                                },
                                onDelete = { removeRecentSearch(search) },
                                modifier = Modifier.testTag("recent_search_chip_$search")
                            )
                        }
                    }
                }

                EmptySectionState(
                    title = stringResource(id = R.string.search_hint),
                    modifier = Modifier.weight(1f),
                    badge = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = stringResource(R.string.search_icon_placeholder),
                            modifier = Modifier.size(48.dp)
                        )
                    }
                )
            } else {
                if (filteredResults.isEmpty()) {
                    EmptySectionState(
                        title = stringResource(id = R.string.search_no_results),
                        modifier = Modifier.weight(1f),
                        badgeColor = MaterialTheme.colorScheme.errorContainer,
                        badgeContentColor = MaterialTheme.colorScheme.onErrorContainer,
                        badge = {
                            Icon(
                                imageVector = Icons.Default.SearchOff,
                                contentDescription = stringResource(R.string.no_results_icon),
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    )
                } else {
                    Spacer(modifier = Modifier.height(16.dp))
                    if (isGridView) {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(2),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalItemSpacing = 10.dp,
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            staggeredItems(
                                items = filteredResults,
                                key = { it.note.id },
                                contentType = { SEARCH_RESULT_TYPE }
                            ) { decryptedNote ->
                                NoteCardItem(
                                    decryptedNote = decryptedNote,
                                    selected = false,
                                    isGrid = true,
                                    onNavigateToDrawing = onNavigateToDrawing,
                                    onNavigateToMediaViewer = onNavigateToMediaViewer,
                                    onOpenMediaTab = onOpenMediaTab,
                                    onClick = {
                                        addRecentSearch(searchQuery)
                                        onNavigateToEditor(decryptedNote.note.id)
                                    },
                                    onLongClick = {}
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            itemsIndexed(
                                items = filteredResults,
                                key = { _, note -> note.note.id },
                                contentType = { _, _ -> SEARCH_RESULT_TYPE }
                            ) { index, decryptedNote ->
                                NoteCardItem(
                                    decryptedNote = decryptedNote,
                                    selected = false,
                                    isGrid = false,
                                    onNavigateToDrawing = onNavigateToDrawing,
                                    onNavigateToMediaViewer = onNavigateToMediaViewer,
                                    onOpenMediaTab = onOpenMediaTab,
                                    shape = groupedCardShape(index, filteredResults.size),
                                    onClick = {
                                        addRecentSearch(searchQuery)
                                        onNavigateToEditor(decryptedNote.note.id)
                                    },
                                    onLongClick = {}
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Ficha de filtro del lenguaje de ajustes: superficie agrupada, sin borde y con semántica de selección. */
@Composable
private fun SearchFilterChip(
    label: String,
    selected: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.semantics { this.selected = selected }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            leadingIcon?.invoke()
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            trailingIcon?.invoke()
        }
    }
}

@Composable
fun SearchSuggestionChip(
    text: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = groupedCardShape(0, 1),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.remove_recent_search),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// contentType estable para reutilizar el nodo de la tarjeta entre resultados de búsqueda.
private const val SEARCH_RESULT_TYPE = 2_000
