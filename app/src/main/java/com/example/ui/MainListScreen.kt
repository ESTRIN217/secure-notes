package com.example.ui

import kotlinx.coroutines.launch
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.AppConstants
import com.example.NavigationRailContent
import com.example.R
import com.example.data.model.Note
import com.example.data.model.Tag
import com.example.data.model.parseNoteContentAndAttachments
import com.example.data.model.DecryptedNote
import com.example.data.model.NavigationSection
import com.example.data.model.parseTags
import com.example.data.model.sectionFilters
import com.example.data.model.visibleTagFilters
import com.example.ui.viewmodel.NotesViewModel
import com.estrin217.tema.components.groupedCardShape
import com.estrin217.tema.components.groupedRowShape
import com.estrin217.tema.components.fluentGlassSource
import com.estrin217.tema.components.fluentGlassSource
import com.example.util.CachedDateFormatters
import com.example.util.MoveDirection
import com.example.util.RichTextParser
import com.example.util.SortOption
import com.example.util.borderStrokeHelper
import com.example.util.getNoteBackgroundColor
import com.example.util.reorderNote
import com.example.util.swapNotes
import com.estrin217.editormarkup.MarkupEditor
import com.estrin217.editormarkup.data.model.CodeFile
import com.estrin217.editormarkup.data.ExternalFileOutcome
import com.estrin217.editormarkup.ui.components.FilesPanel
import com.estrin217.editormarkup.ui.components.NewFileDialog
import kotlinx.coroutines.flow.flowOf
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.util.Date
import java.util.Locale
import androidx.compose.animation.core.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MainListScreen(
    viewModel: NotesViewModel,
    aiViewModel: com.example.ui.viewmodel.AiViewModel,
    onNavigateToEditor: (Int) -> Unit,
    onNavigateToTaskList: () -> Unit = {},
    onNavigateToCloud: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToDrawing: (Int, String?) -> Unit,
    onNavigateToMediaViewer: (String, String) -> Unit,
    onOpenMediaTab: ((type: String, src: String, noteId: Int) -> Unit)? = null,
    onNavigateToSettingsHub: () -> Unit = {},
    onNavigateToBackupRestore: () -> Unit = {},
    onNavigateToUpdateInfo: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
    onNavigateToChatHistory: () -> Unit = {},
    onLaunchNewAiChat: () -> Unit = {},
    onNavigateToNewDrawing: () -> Unit = {},
    onOpenMarkupFile: (Long) -> Unit = {},
    onImportFile: () -> Unit = {},
    pendingWidgetAction: com.example.widget.QuickWidgetAction? = null,
    onWidgetActionConsumed: () -> Unit = {},
) {
    val currentSection by viewModel.currentSection.collectAsState()
    val aiEnabled by aiViewModel.aiEnabled.collectAsStateWithLifecycle()
    val notes by viewModel.notesList.collectAsState()
    val tags by viewModel.availableTags.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedTagFilter by viewModel.selectedTagFilter.collectAsState()
    val rawNotes by viewModel.rawNotes.collectAsState()
    // Notas de la sección sin búsqueda ni filtro de etiqueta: deciden si los chips de la app se ven.
    val sectionNotes = remember(rawNotes, currentSection) {
        sectionFilters[currentSection]?.let { sectionFilter -> rawNotes.filter(sectionFilter::matches) }.orEmpty()
    }
    val tagFilters = remember(tags, sectionNotes) { visibleTagFilters(tags, sectionNotes) }
    val syncState by viewModel.syncState.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isDriveLinked = syncState.isDriveLinked
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE) }
    
    var isGridView by remember { 
        mutableStateOf(prefs.getBoolean("is_grid_view", false)) 
    }
    
    var sortOption by remember {
        val savedName = prefs.getString("sort_option", SortOption.LAST_MODIFIED.name) ?: SortOption.LAST_MODIFIED.name
        mutableStateOf(try { SortOption.valueOf(savedName) } catch (e: Exception) { SortOption.LAST_MODIFIED })
    }
    
    var customOrderStr by remember {
        mutableStateOf(prefs.getString(AppConstants.CUSTOM_ORDER_KEY, "") ?: "")
    }
    
    var showSortBottomSheet by remember { mutableStateOf(false) }
    var draggedNoteId by remember { mutableStateOf<Int?>(null) }
    var dragOffsetX by remember { mutableStateOf(0f) }
    var dragOffsetY by remember { mutableStateOf(0f) }
    val configuration = LocalConfiguration.current
    val widthClass = when {
        configuration.screenWidthDp < 600 -> WindowWidthSizeClass.Compact
        configuration.screenWidthDp < 840 -> WindowWidthSizeClass.Medium
        else -> WindowWidthSizeClass.Expanded
    }
    val isLargeScreen = widthClass != WindowWidthSizeClass.Compact
    var isNavExtended by remember(isLargeScreen) { mutableStateOf(widthClass == WindowWidthSizeClass.Expanded) }
    val gridColumns = when (widthClass) {
        WindowWidthSizeClass.Compact -> 2
        WindowWidthSizeClass.Medium -> 2
        else -> 3
    }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var isFabExpanded by remember { mutableStateOf(false) }
    var selectedNoteIds by remember { mutableStateOf(emptySet<Int>()) }
    // Alias para la píldora flotante: las tarjetas deben preguntar a la regla directamente (spec 026).
    val isSelectionActive = NoteSelection.isActive(selectedNoteIds)

    // Vista de Archivos de Main (spec 081): solo se toca el almacén del editor cuando se abre la vista.
    var contentView by rememberSaveable { mutableStateOf(MainContentView.NOTES) }
    val isFilesView = contentView == MainContentView.FILES
    val appContext = context.applicationContext
    val fileStore = remember(appContext) {
        MarkupEditor.fileStore(appContext)
    }
    val filesFlow = remember(fileStore) { fileStore.files }
    val codeFiles by filesFlow.collectAsState(initial = emptyList())
    val trashedFilesFlow = remember(fileStore) { fileStore.trashedFiles }
    val trashedCodeFiles by trashedFilesFlow.collectAsState(initial = emptyList())
    val fabActions = mainFabActions(contentView, aiEnabled)
    var showNewFileDialog by rememberSaveable { mutableStateOf(false) }
    var fileToDelete by remember { mutableStateOf<CodeFile?>(null) }

    BackHandler(
        enabled = NoteSelection.isActive(selectedNoteIds) ||
            isFilesView ||
            currentSection != com.example.data.model.NavigationSection.HOME ||
            isFabExpanded ||
            drawerState.isOpen
    ) {
        if (NoteSelection.isActive(selectedNoteIds)) {
            // RF-177: el modo selección se cierra antes que la navegación; no cambia de sección ni sale
            selectedNoteIds = emptySet()
        } else if (isFilesView) {
            // RF-936: atrás vuelve a Notas sin salir de Main
            contentView = MainContentView.NOTES
            isFabExpanded = false
        } else {
            viewModel.currentSection.value = com.example.data.model.NavigationSection.HOME
            isFabExpanded = false
            scope.launch { drawerState.close() }
        }
    }

    val sortedNotes = remember(notes, sortOption, customOrderStr) {
        val currentIds = if (customOrderStr.isNotEmpty()) {
            customOrderStr.split(",").mapNotNull { it.toIntOrNull() }
        } else {
            emptyList()
        }
        val baseSorted = when (sortOption) {
            SortOption.ALPHABETICAL -> {
                notes.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            }
            SortOption.LAST_MODIFIED -> {
                notes.sortedByDescending { it.note.lastModified }
            }
            SortOption.CUSTOM -> {
                notes.sortedBy { decryptedNote ->
                    val idx = currentIds.indexOf(decryptedNote.note.id)
                    if (idx != -1) idx else Int.MAX_VALUE
                }
            }
        }
        baseSorted.sortedWith(compareByDescending { it.note.isPinned })
    }

    // Índice id->título para los sub-bloques PAGE: antes cada adjunto hacía un `find` O(n)
    // sobre todas las notas, y la lambda se recreaba en cada recomposición de cada item.
    val pageTitleById: (Int) -> String = remember(notes) {
        val byId = notes.associate { it.note.id to it.title }
        val lookup: (Int) -> String = { id -> byId[id] ?: "" }
        lookup
    }
    
    var showCreateTagDialog by remember { mutableStateOf(false) }
    var tagToEdit by remember { mutableStateOf<com.example.data.model.Tag?>(null) }
    var showManageTagsDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var showBatchTagDialog by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }
    var showEmptyTrashAlert by remember { mutableStateOf(false) }

    var showAudioRecorderSheet by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordedFile by remember { mutableStateOf<File?>(null) }
    var isPlayingRecording by remember { mutableStateOf(false) }
    var draftPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    var showImageOptionsDialog by remember { mutableStateOf(false) }
    var cameraImageUri by remember { mutableStateOf<Uri?>(null) }
    var showFloatingPermissionDialog by remember { mutableStateOf(false) }

    LaunchedEffect(pendingWidgetAction) {
        val action = pendingWidgetAction ?: return@LaunchedEffect
        when (action) {
            com.example.widget.QuickWidgetAction.AUDIO -> showAudioRecorderSheet = true
            com.example.widget.QuickWidgetAction.CAMERA -> showImageOptionsDialog = true
            else -> Unit
        }
        onWidgetActionConsumed()
    }


    val startAudioRecording: () -> Unit = {
        try {
            val file = File(context.filesDir, "voice_${System.currentTimeMillis()}.3gp")
            recordedFile = file
            val recorderContext = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                context.createAttributionContext("microphone")
            } else {
                context
            }
            val recorder = MediaRecorder(recorderContext).apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
                setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            isRecording = true
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, context.getString(R.string.toast_recording_error) + ": ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    val imageGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val takeFlags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(it, takeFlags)
            } catch (_: Exception) {}
            scope.launch {
                viewModel.saveNoteAndGetId(id = 0, title = "", content = "<img src=\"$it\" />", isEncrypted = false, tagsList = emptyList())
                Toast.makeText(context, context.getString(R.string.toast_note_created_with_image), Toast.LENGTH_SHORT).show()
            }
        }
    }

    val imageCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) {
            cameraImageUri?.let { uri ->
                scope.launch {
                    viewModel.saveNoteAndGetId(id = 0, title = "", content = "<img src=\"$uri\" />", isEncrypted = false, tagsList = emptyList())
                    Toast.makeText(context, context.getString(R.string.toast_note_created_with_image), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val launchCameraForImage: () -> Unit = {
        try {
            val tempFile = File(context.cacheDir, "img_${System.currentTimeMillis()}.jpg")
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, tempFile)
            cameraImageUri = uri
            imageCameraLauncher.launch(uri)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, context.getString(R.string.toast_camera_error) + ": ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    var pendingCameraLaunch by remember { mutableStateOf(false) }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted && pendingCameraLaunch) {
            launchCameraForImage()
        } else if (!isGranted) {
            Toast.makeText(context, context.getString(R.string.camera_permission_required), Toast.LENGTH_SHORT).show()
        }
        pendingCameraLaunch = false
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startAudioRecording()
        } else {
            Toast.makeText(context, context.getString(R.string.mic_permission_required), Toast.LENGTH_SHORT).show()
        }
    }

    // Abrir: vincula el documento externo y lo edita en su sitio (SAF), sin copiarlo (RF-945…RF-948).
    val filesOpenLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val store = fileStore
        if (uri != null && store != null) {
            scope.launch {
                when (val outcome = store.openInPlace(uri)) {
                    is ExternalFileOutcome.Opened -> onOpenMarkupFile(outcome.file.id)
                    else -> {
                        Log.e("MainListScreen", "open in place failed: ${outcome::class.simpleName}")
                        Toast.makeText(
                            context,
                            context.getString(R.string.toast_file_open_error),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    // Importar en la vista Archivos: copia el documento a code_files y lo abre (RF-952…RF-954).
    val filesImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val store = fileStore
        if (uri != null && store != null) {
            scope.launch {
                when (val outcome = store.importCopy(uri)) {
                    is ExternalFileOutcome.Opened -> onOpenMarkupFile(outcome.file.id)
                    else -> {
                        Log.e("MainListScreen", "import to files failed: ${outcome::class.simpleName}")
                        Toast.makeText(
                            context,
                            context.getString(R.string.file_open_import_error),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isLargeScreen,
        drawerContent = {
            if (!isLargeScreen) {
                ModalDrawerSheet(
                    drawerContainerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.width(280.dp),
                    drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
                ) {
                    NavigationRailContent(
                        currentSection = currentSection,
                        onSectionSelected = { section ->
                            if (section == com.example.data.model.NavigationSection.SETTINGS) {
                                scope.launch { drawerState.close() }
                                onNavigateToSettingsHub()
                            } else {
                                viewModel.currentSection.value = section
                                selectedNoteIds = emptySet()
                                contentView = MainContentView.NOTES
                                isFabExpanded = false
                                scope.launch { drawerState.close() }
                            }
                        },
                        isExtended = true,
                        onToggleExtend = {},
                        widthClass = widthClass,
                        onCreateTag = { showCreateTagDialog = true },
                        onManageTags = { showManageTagsDialog = true },
                        onNavigateToChatHistory = {
                            scope.launch { drawerState.close() }
                            onNavigateToChatHistory()
                        },
                        aiEnabled = aiEnabled
                    )
                }
            }
        }
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            if (isLargeScreen) {
                // Left side collapsible navigation rail
                NavigationRailContent(
                    currentSection = currentSection,
                    onSectionSelected = { section ->
                        if (section == com.example.data.model.NavigationSection.SETTINGS) {
                            onNavigateToSettingsHub()
                        } else {
                            viewModel.currentSection.value = section
                            selectedNoteIds = emptySet()
                            contentView = MainContentView.NOTES
                            isFabExpanded = false
                        }
                    },
                    isExtended = isNavExtended,
                    onToggleExtend = { isNavExtended = !isNavExtended },
                    widthClass = widthClass,
                    onCreateTag = { showCreateTagDialog = true },
                    onManageTags = { showManageTagsDialog = true },
                    onNavigateToChatHistory = onNavigateToChatHistory,
                    aiEnabled = aiEnabled
                )
            }

            // Right side main contents pane
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {
                                if (isFilesView) {
                                    // RF-940: la vista Archivos tiene su propio título
                                    Text(
                                        text = stringResource(id = R.string.main_view_files),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else if (NoteSelection.isActive(selectedNoteIds)) {
                                    Text(
                                            text = selectedNoteIds.size.toString(),
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                } else {
                                    when (currentSection) {
                                            com.example.data.model.NavigationSection.TRASH -> {
                                                Text(
                                                    text = stringResource(id = R.string.nav_trash_title),
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            com.example.data.model.NavigationSection.ARCHIVED -> {
                                                Text(
                                                    text = stringResource(id = R.string.nav_archived_title),
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            else -> {
                                                Surface(
                                                    modifier = Modifier
                                                        .height(52.dp)
                                                        .testTag("search_field"),
                                                    shape = RoundedCornerShape(50),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clickable { onNavigateToSearch() }
                                                            .padding(horizontal = 12.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Search,
                                                            contentDescription = stringResource(R.string.search_icon),
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier
                                                                .size(22.dp)
                                                                .testTag("search_icon_btn")
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = stringResource(id = R.string.search_placeholder),
                                                            modifier = Modifier.weight(1f),
                                                            fontSize = 15.5.sp,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            overflow = TextOverflow.Ellipsis,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        BarIconAction(
                                                            icon = if (isGridView) Icons.AutoMirrored.Filled.FormatListBulleted else Icons.Default.GridView,
                                                            contentDescription = stringResource(id = R.string.menu_toggle_view),
                                                            tag = "toggle_view_mode_btn",
                                                            onClick = {
                                                                isGridView = !isGridView
                                                                prefs.edit().putBoolean("is_grid_view", isGridView).apply()
                                                            }
                                                        )
                                                        BarIconAction(
                                                            icon = Icons.AutoMirrored.Filled.Sort,
                                                            contentDescription = stringResource(id = R.string.menu_sort_options),
                                                            tag = "sort_options_btn",
                                                            onClick = { showSortBottomSheet = true }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                }
                            },
                            navigationIcon = {
                                if (NoteSelection.isActive(selectedNoteIds)) {
                                    IconButton(
                                            onClick = { selectedNoteIds = emptySet() },
                                            modifier = Modifier.testTag("cancel_selection_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = stringResource(id = R.string.menu_cancel_selection),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                } else {
                                    IconButton(
                                            onClick = {
                                                if (isLargeScreen) {
                                                    isNavExtended = !isNavExtended
                                                } else {
                                                    scope.launch { drawerState.open() }
                                                }
                                            },
                                            modifier = Modifier.testTag("toggle_rail_btn")
                                        ) {
                                            Icon(
                                                imageVector = if (isLargeScreen && isNavExtended) Icons.AutoMirrored.Filled.MenuOpen else Icons.Default.Menu,
                                                contentDescription = stringResource(R.string.toggle_navigation_rail)
                                            )
                                        }
                                }
                            },
                            actions = {
                                if (NoteSelection.isActive(selectedNoteIds)) {
                                    IconButton(
                                            onClick = {
                                                viewModel.batchTogglePin(selectedNoteIds)
                                                selectedNoteIds = emptySet()
                                            },
                                            modifier = Modifier.testTag("batch_pin_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PushPin,
                                                contentDescription = stringResource(id = R.string.menu_batch_pin),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                viewModel.batchToggleFavorite(selectedNoteIds)
                                                selectedNoteIds = emptySet()
                                            },
                                            modifier = Modifier.testTag("batch_favorite_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Favorite,
                                                contentDescription = stringResource(id = R.string.menu_batch_favorite),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                viewModel.batchToggleArchive(selectedNoteIds)
                                                selectedNoteIds = emptySet()
                                            },
                                            modifier = Modifier.testTag("batch_archive_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Archive,
                                                contentDescription = stringResource(id = R.string.menu_batch_archive),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                showBatchTagDialog = true
                                            },
                                            modifier = Modifier.testTag("batch_tag_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Label,
                                                contentDescription = stringResource(id = R.string.menu_batch_tag),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                showShareSheet = true
                                            },
                                            modifier = Modifier.testTag("batch_share_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Share,
                                                contentDescription = stringResource(id = R.string.menu_batch_share),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        IconButton(
                                            onClick = { showDeleteConfirmation = true },
                                            modifier = Modifier.testTag("delete_selected_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = stringResource(id = R.string.menu_delete_selected),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                } else {
                                    if (!isFilesView) when (currentSection) {
                                            com.example.data.model.NavigationSection.TRASH -> {
                                                if (notes.isNotEmpty() || trashedCodeFiles.isNotEmpty()) {
                                                    OutlinedButton(
                                                        onClick = { showEmptyTrashAlert = true },
                                                        colors = ButtonDefaults.outlinedButtonColors(
                                                            contentColor = MaterialTheme.colorScheme.error
                                                        ),
                                                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error),
                                                        modifier = Modifier.testTag("empty_trash_btn")
                                                    ) {
                                                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(stringResource(id = R.string.action_empty_trash), fontSize = 12.sp)
                                                    }
                                                }
                                            }
                                            com.example.data.model.NavigationSection.ARCHIVED -> {
                                                IconButton(
                                                    onClick = onNavigateToSearch,
                                                    modifier = Modifier.testTag("archived_search_btn")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Search,
                                                        contentDescription = stringResource(R.string.search_icon),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            } 
                                      else -> {}
                                        } 
                                        val accountEmail by viewModel.driveAccountEmail.collectAsState()
                                        val profilePictureUri by viewModel.driveProfilePictureUri.collectAsState()
                                        if (accountEmail != null) {
                                            val email = accountEmail!!
                                            Surface(
                                                onClick = onNavigateToBackupRestore,
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    if (profilePictureUri != null) {
                                                        SubcomposeAsyncImage(
                                                            model = ImageRequest.Builder(LocalContext.current)
                                                                .data(profilePictureUri)
                                                                .crossfade(true)
                                                                .build(),
                                                            contentDescription = stringResource(R.string.cd_account_avatar),
                                                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                                                            contentScale = ContentScale.Crop,
                                                            error = {
                                                                Text(
                                                                    text = email.first().uppercase(),
                                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 16.sp
                                                                )
                                                            }
                                                        )
                                                    } else {
                                                        Text(
                                                            text = email.first().uppercase(),
                                                            color = MaterialTheme.colorScheme.onPrimary,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 16.sp
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            Surface(
                                                onClick = onNavigateToBackupRestore,
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Default.AccountCircle,
                                                        contentDescription = stringResource(R.string.cd_account_avatar),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            }
                                        }
                                }
                            }
                        )
                    },
                    floatingActionButton = {
                        if (!NoteSelection.isActive(selectedNoteIds) &&
                            (isFilesView || currentSection != com.example.data.model.NavigationSection.TRASH)
                        ) {
                          FloatingActionButtonMenu(
                            expanded = isFabExpanded,
                            button = {
                              ToggleFloatingActionButton(
                                checked = isFabExpanded,
                                onCheckedChange = { isFabExpanded = !isFabExpanded }
                              ) {
                                Icon(
                                  if (isFabExpanded) Icons.Default.Close else Icons.Default.Add,
                                  contentDescription = stringResource(
                                      if (isFilesView) R.string.fab_files_actions else R.string.create_note
                                  )
                                )
                              }
                            }
                          ) {
                            if (fabActions.aiAssistant) {
                              FloatingActionButtonMenuItem(
                                onClick = {
                                  isFabExpanded = false
                                  onLaunchNewAiChat()
                                },
                                icon = { Icon(Icons.Default.AutoAwesome, contentDescription = stringResource(R.string.ai_assistant)) },
                                text = { Text(stringResource(R.string.ai_assistant)) }
                              )
                            }
                            if (fabActions.image) {
                              FloatingActionButtonMenuItem(
                                onClick = {
                                  isFabExpanded = false
                                  showImageOptionsDialog = true
                                },
                                icon = { Icon(Icons.Default.Image, contentDescription = stringResource(R.string.fab_image)) },
                                text = { Text(stringResource(R.string.fab_image)) }
                              )
                            }
                            if (fabActions.drawing) {
                              FloatingActionButtonMenuItem(
                                onClick = {
                                  isFabExpanded = false
                                  onNavigateToNewDrawing()
                                },
                                icon = { Icon(Icons.Default.Gesture, contentDescription = stringResource(R.string.fab_drawing)) },
                                text = { Text(stringResource(R.string.fab_drawing)) }
                              )
                            }
                            if (fabActions.audio) {
                              FloatingActionButtonMenuItem(
                                onClick = {
                                  isFabExpanded = false
                                  showAudioRecorderSheet = true
                                },
                                icon = { Icon(Icons.Default.Mic, contentDescription = stringResource(R.string.fab_audio)) },
                                text = { Text(stringResource(R.string.fab_audio)) }
                              )
                            }
                            if (fabActions.text) {
                              FloatingActionButtonMenuItem(
                                onClick = {
                                  isFabExpanded = false
                                  onNavigateToEditor(0)
                                },
                                icon = { Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.fab_text)) },
                                text = { Text(stringResource(R.string.fab_text)) }
                              )
                            }
                            if (fabActions.taskList) {
                              FloatingActionButtonMenuItem(
                                onClick = {
                                  isFabExpanded = false
                                  onNavigateToTaskList()
                                },
                                icon = { Icon(Icons.Default.Checklist, contentDescription = stringResource(R.string.fab_task_list)) },
                                text = { Text(stringResource(R.string.fab_task_list)) }
                              )
                            }
                            if (fabActions.open) {
                              FloatingActionButtonMenuItem(
                                onClick = {
                                  isFabExpanded = false
                                  filesOpenLauncher.launch(FILES_PICKER_MIME_TYPES)
                                },
                                icon = { Icon(Icons.Default.FileOpen, contentDescription = stringResource(R.string.fab_open_file)) },
                                text = { Text(stringResource(R.string.fab_open_file)) }
                              )
                            }
                            if (fabActions.newFile) {
                              FloatingActionButtonMenuItem(
                                onClick = {
                                  isFabExpanded = false
                                  showNewFileDialog = true
                                },
                                icon = { Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = stringResource(R.string.fab_new_file)) },
                                text = { Text(stringResource(R.string.fab_new_file)) }
                              )
                            }
                            if (fabActions.importFile) {
                              FloatingActionButtonMenuItem(
                                onClick = {
                                  isFabExpanded = false
                                  if (isFilesView) filesImportLauncher.launch(FILES_PICKER_MIME_TYPES) else onImportFile()
                                },
                                icon = { Icon(Icons.Default.UploadFile, contentDescription = stringResource(R.string.fab_import_file)) },
                                text = { Text(stringResource(R.string.fab_import_file)) }
                              )
                            }
                            if (fabActions.floatingMode) {
                              FloatingActionButtonMenuItem(
                                onClick = {
                                  isFabExpanded = false
                                  if (com.example.util.FloatingBubbleManager.isOverlayPermissionGranted(context)) {
                                    com.example.util.FloatingBubbleManager.startService(context)
                                    Toast.makeText(context, context.getString(R.string.floating_mode_started), Toast.LENGTH_SHORT).show()
                                  } else {
                                    showFloatingPermissionDialog = true
                                  }
                                },
                                icon = { Icon(Icons.Default.Layers, contentDescription = stringResource(R.string.fab_floating_mode)) },
                                text = { Text(stringResource(R.string.fab_floating_mode)) }
                              )
                            }
                          }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (isFilesView) {
                            FilesPanel(
                                files = codeFiles,
                                selectedFileId = null,
                                onSelectFile = { file -> onOpenMarkupFile(file.id) },
                                onDeleteFile = { file -> fileToDelete = file },
                                onNewFile = { showNewFileDialog = true },
                                onImportFile = { filesImportLauncher.launch(FILES_PICKER_MIME_TYPES) },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = 8.dp, bottom = 76.dp)
                            )
                        } else {
                        // Tag filters row - only show on HOME or FAVORITES
                        if (currentSection == com.example.data.model.NavigationSection.HOME ||
                            currentSection == com.example.data.model.NavigationSection.FAVORITES) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item(key = "tag_filter_all") {
                                    TagFilterChip(
                                        label = stringResource(R.string.all_notes),
                                        selected = selectedTagFilter == null,
                                        shape = groupedRowShape(0, tagFilters.size + 1),
                                        tagColor = null,
                                        onClick = { viewModel.selectedTagFilter.value = null }
                                    )
                                }
                                itemsIndexed(tagFilters, key = { _, tag -> tag.name }) { index, tag ->
                                    TagFilterChip(
                                        label = tag.name,
                                        selected = selectedTagFilter == tag.name,
                                        shape = groupedRowShape(index + 1, tagFilters.size + 1),
                                        tagColor = Color(android.graphics.Color.parseColor(tag.colorHex)),
                                        onClick = { viewModel.selectedTagFilter.value = tag.name },
                                        // Una etiqueta sintética no está en la tabla: editarla la desincronizaría de las notas.
                                        onLongClick = if (tags.any { it.name == tag.name }) {
                                            { tagToEdit = tag }
                                        } else null
                                    )
                                }
                            }
                        }



                        if (currentSection == com.example.data.model.NavigationSection.TRASH && trashedCodeFiles.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.trash_files_header),
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(
                                    items = trashedCodeFiles,
                                    key = { file -> file.id },
                                    contentType = { "trashed_code_file" }
                                ) { file ->
                                    Card(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(file.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            TextButton(onClick = {
                                                scope.launch {
                                                    val result = fileStore.restoreFromTrash(file)
                                                    val message = if (result.isSuccess) R.string.toast_file_restored else R.string.toast_file_restore_failed
                                                    Toast.makeText(context, context.getString(message), Toast.LENGTH_SHORT).show()
                                                }
                                            }) { Text(stringResource(R.string.action_restore)) }
                                            TextButton(onClick = {
                                                scope.launch {
                                                    fileStore.deletePermanently(file)
                                                    Toast.makeText(context, context.getString(R.string.toast_deleted_perm), Toast.LENGTH_SHORT).show()
                                                }
                                            }) { Text(stringResource(R.string.action_delete_perm), color = MaterialTheme.colorScheme.error) }
                                        }
                                    }
                                }
                            }
                        }

                        // Notes grid/list scrollarea
                        if (isLoading) {
                            LoadingShimmer(modifier = Modifier.weight(1f))
                        } else if (notes.isEmpty() && (currentSection != com.example.data.model.NavigationSection.TRASH || trashedCodeFiles.isEmpty())) {
                            when (currentSection) {
                                com.example.data.model.NavigationSection.FAVORITES -> EmptySectionState(
                                    title = stringResource(id = R.string.status_empty_favorites),
                                    modifier = Modifier.weight(1f),
                                    badge = {
                                        Icon(
                                            imageVector = Icons.Default.FavoriteBorder,
                                            contentDescription = null,
                                            modifier = Modifier.size(48.dp)
                                        )
                                    }
                                )
                                com.example.data.model.NavigationSection.ARCHIVED -> EmptySectionState(
                                    title = stringResource(id = R.string.status_empty_archived),
                                    modifier = Modifier.weight(1f),
                                    badge = {
                                        Icon(
                                            imageVector = Icons.Default.Archive,
                                            contentDescription = null,
                                            modifier = Modifier.size(48.dp)
                                        )
                                    }
                                )
                                com.example.data.model.NavigationSection.TRASH -> EmptySectionState(
                                    title = stringResource(id = R.string.status_empty_trash),
                                    subtitle = stringResource(id = R.string.status_empty_trash_subtitle),
                                    modifier = Modifier.weight(1f),
                                    badgeColor = MaterialTheme.colorScheme.errorContainer,
                                    badgeContentColor = MaterialTheme.colorScheme.onErrorContainer,
                                    badge = {
                                        Icon(
                                            imageVector = Icons.Default.DeleteSweep,
                                            contentDescription = null,
                                            modifier = Modifier.size(48.dp)
                                        )
                                    }
                                )
                                else -> EmptySectionState(
                                    title = stringResource(id = R.string.status_empty),
                                    modifier = Modifier.weight(1f),
                                    badgeColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    badge = {
                                        AsyncImage(
                                            model = R.mipmap.ic_launcher,
                                            contentDescription = stringResource(id = R.string.cd_empty_notes_banner),
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                )
                            }
                        } else {
                            if (isGridView) {
                                LazyVerticalStaggeredGrid(
                                    columns = StaggeredGridCells.Fixed(gridColumns),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 16.dp)
                                        .fluentGlassSource(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalItemSpacing = 10.dp,
                                    contentPadding = PaddingValues(bottom = 80.dp)
                                ) {
                                    staggeredItems(
                                        items = sortedNotes,
                                        key = { it.note.id },
                                        contentType = { noteCardContentType(it) }
                                    ) { decryptedNote ->
                                        val isThisDragged = draggedNoteId == decryptedNote.note.id
                                        val isCustomOrderActive = (sortOption == SortOption.CUSTOM && currentSection == com.example.data.model.NavigationSection.HOME)
                                        
                                        val dragModifier = if (isCustomOrderActive) {
                                            Modifier.pointerInput(decryptedNote.note.id) {
                                                fun resetDrag() {
                                                    draggedNoteId = null
                                                    dragOffsetX = 0f
                                                    dragOffsetY = 0f
                                                }

                                                fun handleSwap() {
                                                    val currentIndex = sortedNotes.indexOfFirst { it.note.id == decryptedNote.note.id }
                                                    if (currentIndex == -1) return
                                                    val density = this.density
                                                    val xThreshold = with(density) { 130.dp.toPx() }
                                                    val yThreshold = with(density) { 150.dp.toPx() }

                                                    var swapped = false
                                                    if (dragOffsetX > xThreshold && currentIndex % 2 == 0 && currentIndex + 1 < sortedNotes.size) {
                                                        swapNotes(sortedNotes[currentIndex].note.id, sortedNotes[currentIndex + 1].note.id, sortedNotes, context)
                                                        dragOffsetX -= xThreshold
                                                        swapped = true
                                                    } else if (dragOffsetX < -xThreshold && currentIndex % 2 == 1 && currentIndex - 1 >= 0) {
                                                        swapNotes(sortedNotes[currentIndex].note.id, sortedNotes[currentIndex - 1].note.id, sortedNotes, context)
                                                        dragOffsetX += xThreshold
                                                        swapped = true
                                                    }

                                                    if (dragOffsetY > yThreshold && currentIndex + 2 < sortedNotes.size) {
                                                        swapNotes(sortedNotes[currentIndex].note.id, sortedNotes[currentIndex + 2].note.id, sortedNotes, context)
                                                        dragOffsetY -= yThreshold
                                                        swapped = true
                                                    } else if (dragOffsetY < -yThreshold && currentIndex - 2 >= 0) {
                                                        swapNotes(sortedNotes[currentIndex].note.id, sortedNotes[currentIndex - 2].note.id, sortedNotes, context)
                                                        dragOffsetY += yThreshold
                                                        swapped = true
                                                    }

                                                    if (swapped) {
                                                        customOrderStr = prefs.getString(AppConstants.CUSTOM_ORDER_KEY, "") ?: ""
                                                    }
                                                }

                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = {
                                                        draggedNoteId = decryptedNote.note.id
                                                        dragOffsetX = 0f
                                                        dragOffsetY = 0f
                                                    },
                                                    onDragEnd = { resetDrag() },
                                                    onDragCancel = { resetDrag() },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragOffsetX += dragAmount.x
                                                        dragOffsetY += dragAmount.y
                                                        handleSwap()
                                                    }
                                                )
                                            }
                                        } else {
                                            Modifier
                                        }

                                        // Un único graphicsLayer en lugar de scale+offset+zIndex:
                                        // una sola transformacion en GPU y, al leer el estado
                                        // dentro del bloque, el arrastre NO recompone la lista
                                        // (solo invalida la fase de dibujo).
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .zIndex(if (isThisDragged) 10f else 1f)
                                                .graphicsLayer {
                                                    if (isThisDragged) {
                                                        scaleX = 1.06f
                                                        scaleY = 1.06f
                                                        translationX = dragOffsetX
                                                        translationY = dragOffsetY
                                                    }
                                                }
                                        ) {
                                            NoteCardItem(
                                                decryptedNote = decryptedNote,
                                                selected = selectedNoteIds.contains(decryptedNote.note.id),
                                                isCustomOrderActive = isCustomOrderActive,
                                                isInTrash = currentSection == com.example.data.model.NavigationSection.TRASH,
                                                isGrid = true,
                                                onNavigateToDrawing = onNavigateToDrawing,
                                                onNavigateToMediaViewer = onNavigateToMediaViewer,
                                                onOpenMediaTab = onOpenMediaTab,
                                                pageTitleById = pageTitleById,
                                                onMoveUp = {
                                                    reorderNote(decryptedNote.note.id, MoveDirection.UP, sortedNotes, context)
                                                    customOrderStr = prefs.getString(AppConstants.CUSTOM_ORDER_KEY, "") ?: ""
                                                },
                                                onMoveDown = {
                                                    reorderNote(decryptedNote.note.id, MoveDirection.DOWN, sortedNotes, context)
                                                    customOrderStr = prefs.getString(AppConstants.CUSTOM_ORDER_KEY, "") ?: ""
                                                },
                                                onToggleFavorite = { viewModel.toggleFavorite(decryptedNote.note) },
                                                onToggleArchive = { viewModel.toggleArchive(decryptedNote.note) },
                                                onRestore = {
                                                    viewModel.restoreFromTrash(decryptedNote.note)
                                                    Toast.makeText(context, context.getString(R.string.toast_restored), Toast.LENGTH_SHORT).show()
                                                },
                                                onDeletePermanently = {
                                                    viewModel.deletePermanently(decryptedNote.note)
                                                    Toast.makeText(context, context.getString(R.string.toast_deleted_perm), Toast.LENGTH_SHORT).show()
                                                },
                                                onClick = {
                                                    if (NoteSelection.isActive(selectedNoteIds)) {
                                                        // RF-173: en modo selección el toque alterna; nunca abre la nota
                                                        selectedNoteIds = NoteSelection.toggle(selectedNoteIds, decryptedNote.note.id)
                                                    } else if (currentSection != com.example.data.model.NavigationSection.TRASH) {
                                                        onNavigateToEditor(decryptedNote.note.id)
                                                    } else {
                                                        viewModel.restoreFromTrash(decryptedNote.note)
                                                        Toast.makeText(context, context.getString(R.string.toast_restored), Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                onLongClick = {
                                                    if (currentSection != com.example.data.model.NavigationSection.TRASH) {
                                                        // RF-175: la pulsación larga alterna con la misma regla que el toque
                                                        selectedNoteIds = NoteSelection.toggle(selectedNoteIds, decryptedNote.note.id)
                                                    }
                                                },
                                                dragModifier = dragModifier
                                            )
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 16.dp)
                                        .fluentGlassSource(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 80.dp)
                                ) {
                                    itemsIndexed(
                                        items = sortedNotes,
                                        key = { _, note -> note.note.id },
                                        contentType = { _, note -> noteCardContentType(note) }
                                    ) { index, decryptedNote ->
                                        NoteCardItem(
                                            decryptedNote = decryptedNote,
                                            selected = selectedNoteIds.contains(decryptedNote.note.id),
                                            isCustomOrderActive = (sortOption == SortOption.CUSTOM && currentSection == com.example.data.model.NavigationSection.HOME),
                                            isInTrash = currentSection == com.example.data.model.NavigationSection.TRASH,
                                            isGrid = false,
                                            onNavigateToDrawing = onNavigateToDrawing,
                                            onNavigateToMediaViewer = onNavigateToMediaViewer,
                                            onOpenMediaTab = onOpenMediaTab,
                                            pageTitleById = pageTitleById,
                                            shape = groupedCardShape(index, sortedNotes.size),
                                            onMoveUp = {
                                                reorderNote(decryptedNote.note.id, MoveDirection.UP, sortedNotes, context)
                                                customOrderStr = prefs.getString(AppConstants.CUSTOM_ORDER_KEY, "") ?: ""
                                            },
                                            onMoveDown = {
                                                reorderNote(decryptedNote.note.id, MoveDirection.DOWN, sortedNotes, context)
                                                customOrderStr = prefs.getString(AppConstants.CUSTOM_ORDER_KEY, "") ?: ""
                                            },
                                            onToggleFavorite = { viewModel.toggleFavorite(decryptedNote.note) },
                                            onToggleArchive = { viewModel.toggleArchive(decryptedNote.note) },
                                            onRestore = {
                                                viewModel.restoreFromTrash(decryptedNote.note)
                                                Toast.makeText(context, context.getString(R.string.toast_restored), Toast.LENGTH_SHORT).show()
                                            },
                                            onDeletePermanently = {
                                                viewModel.deletePermanently(decryptedNote.note)
                                                Toast.makeText(context, context.getString(R.string.toast_deleted_perm), Toast.LENGTH_SHORT).show()
                                            },
                                            onClick = {
                                                if (NoteSelection.isActive(selectedNoteIds)) {
                                                    // RF-173: en modo selección el toque alterna; nunca abre la nota
                                                    selectedNoteIds = NoteSelection.toggle(selectedNoteIds, decryptedNote.note.id)
                                                } else if (currentSection != com.example.data.model.NavigationSection.TRASH) {
                                                    onNavigateToEditor(decryptedNote.note.id)
                                                } else {
                                                    viewModel.restoreFromTrash(decryptedNote.note)
                                                    Toast.makeText(context, context.getString(R.string.toast_restored), Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            onLongClick = {
                                                if (currentSection != com.example.data.model.NavigationSection.TRASH) {
                                                    // RF-175: la pulsación larga alterna con la misma regla que el toque
                                                    selectedNoteIds = NoteSelection.toggle(selectedNoteIds, decryptedNote.note.id)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        }

                    }
                    if (mainViewSwitcherVisible(isSelectionActive, currentSection)) {
                        MainViewSwitcher(
                            current = contentView,
                            onSelect = {
                                contentView = it
                                isFabExpanded = false
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = 16.dp)
                        )
                    }
                }
            }
        }
    }
    }

    if (showCreateTagDialog) {
        CreateTagDialog(
            viewModel = viewModel,
            onDismiss = { showCreateTagDialog = false }
        )
    }

    if (tagToEdit != null) {
        EditTagDialog(
            tag = tagToEdit!!,
            viewModel = viewModel,
            onDismiss = { tagToEdit = null }
        )
    }

    if (showManageTagsDialog) {
        ManageTagsDialog(
            viewModel = viewModel,
            onDismiss = { showManageTagsDialog = false }
        )
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(text = stringResource(id = R.string.confirm_delete_title)) },
            text = { Text(text = stringResource(id = R.string.confirm_delete_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        notes.forEach { decryptedNote ->
                            if (selectedNoteIds.contains(decryptedNote.note.id)) {
                                if (currentSection == com.example.data.model.NavigationSection.TRASH) {
                                    viewModel.deletePermanently(decryptedNote.note)
                                    Toast.makeText(context, context.getString(R.string.toast_deleted_perm), Toast.LENGTH_SHORT).show()
                                } else {
                                    viewModel.moveToTrash(decryptedNote.note)
                                    Toast.makeText(context, context.getString(R.string.toast_moved_trash), Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        selectedNoteIds = emptySet()
                        showDeleteConfirmation = false
                    },
                    modifier = Modifier.testTag("confirm_delete_ok")
                ) {
                    Text(text = stringResource(id = R.string.btn_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirmation = false },
                    modifier = Modifier.testTag("confirm_delete_cancel")
                ) {
                    Text(text = stringResource(id = R.string.btn_cancel))
                }
            },
            shape = RoundedCornerShape(12.dp)
        )
    }

    if (showBatchTagDialog) {
        BatchTagDialog(
            selectedNoteIds = selectedNoteIds,
            notes = notes,
            viewModel = viewModel,
            onDismiss = { showBatchTagDialog = false },
            onTagsUpdated = {
                selectedNoteIds = emptySet()
                showBatchTagDialog = false
            }
        )
    }

    if (showShareSheet) {
        val selectedNotesList = remember(notes, selectedNoteIds) {
            notes.filter { it.note.id in selectedNoteIds }
        }
        ShareFormatSheet(
            selectedNotes = selectedNotesList,
            onDismiss = { showShareSheet = false }
        )
    }

    if (showEmptyTrashAlert) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashAlert = false },
            title = { Text(stringResource(id = R.string.action_empty_trash)) },
            text = { Text(stringResource(id = R.string.alert_empty_trash_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        notes.forEach { viewModel.deletePermanently(it.note) }
                        scope.launch { fileStore.emptyTrash() }
                        showEmptyTrashAlert = false
                        selectedNoteIds = emptySet()
                    },
                    modifier = Modifier.testTag("confirm_empty_trash_ok")
                ) {
                    Text(stringResource(id = R.string.action_delete_perm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashAlert = false }) {
                    Text(stringResource(id = R.string.btn_cancel))
                }
            },
            shape = RoundedCornerShape(12.dp)
        )
    }

    if (showSortBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortBottomSheet = false },
            sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 48.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.bottom_sheet_sort_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 2.dp, bottom = 16.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SortOptionRow(
                        label = stringResource(id = R.string.sort_alphabetical),
                        selected = sortOption == SortOption.ALPHABETICAL,
                        onClick = {
                            sortOption = SortOption.ALPHABETICAL
                            prefs.edit().putString("sort_option", SortOption.ALPHABETICAL.name).apply()
                            showSortBottomSheet = false
                        },
                        icon = Icons.Default.SortByAlpha,
                        testTag = "sort_alphabetical_opt",
                        shape = groupedCardShape(0, 3)
                    )

                    SortOptionRow(
                        label = stringResource(id = R.string.sort_last_modified),
                        selected = sortOption == SortOption.LAST_MODIFIED,
                        onClick = {
                            sortOption = SortOption.LAST_MODIFIED
                            prefs.edit().putString("sort_option", SortOption.LAST_MODIFIED.name).apply()
                            showSortBottomSheet = false
                        },
                        icon = Icons.Default.DateRange,
                        testTag = "sort_last_modified_opt",
                        shape = groupedCardShape(1, 3)
                    )

                    SortOptionRow(
                        label = stringResource(id = R.string.sort_custom),
                        selected = sortOption == SortOption.CUSTOM,
                        onClick = {
                            sortOption = SortOption.CUSTOM
                            prefs.edit().putString("sort_option", SortOption.CUSTOM.name).apply()
                            showSortBottomSheet = false
                        },
                        icon = Icons.Default.DragHandle,
                        testTag = "sort_custom_opt",
                        shape = groupedCardShape(2, 3)
                    )
                }
            }
        }
    }

    if (showImageOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showImageOptionsDialog = false },
            title = { Text(stringResource(id = R.string.fab_image)) },
            text = { Text(stringResource(id = R.string.desc_insert_image)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showImageOptionsDialog = false
                        imageGalleryLauncher.launch("image/*")
                    }
                ) {
                    Text(stringResource(id = R.string.label_option_gallery))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showImageOptionsDialog = false
                        val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.CAMERA
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        if (hasPermission) {
                            launchCameraForImage()
                        } else {
                            pendingCameraLaunch = true
                            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
                        }
                    }
                ) {
                    Text(stringResource(id = R.string.label_option_camera))
                }
            },
            shape = RoundedCornerShape(12.dp)
        )
    }

    if (showAudioRecorderSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showAudioRecorderSheet = false
                mediaRecorder?.apply {
                    try { stop() } catch (_: Exception) {}
                    release()
                }
                mediaRecorder = null
                isRecording = false
            },
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
            ),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.voice_note_recorder),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (!isRecording && recordedFile == null) {
                    IconButton(
                        onClick = { recordAudioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO) },
                        modifier = Modifier
                            .size(64.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                            .testTag("start_record_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = stringResource(id = R.string.tap_to_record),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text(stringResource(id = R.string.tap_to_record), style = MaterialTheme.typography.bodySmall)
                } else if (isRecording) {
                    IconButton(
                        onClick = {
                            try {
                                mediaRecorder?.apply {
                                    stop()
                                    release()
                                }
                                mediaRecorder = null
                                isRecording = false
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        },
                        modifier = Modifier
                            .size(64.dp)
                            .background(MaterialTheme.colorScheme.errorContainer, CircleShape)
                            .testTag("stop_record_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = stringResource(id = R.string.cd_stop_recording),
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text(
                        stringResource(id = R.string.recording_tap_to_stop),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (recordedFile != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (isPlayingRecording) {
                                    draftPlayer?.stop()
                                    draftPlayer?.release()
                                    draftPlayer = null
                                    isPlayingRecording = false
                                } else {
                                    try {
                                        val player = MediaPlayer().apply {
                                            setDataSource(recordedFile!!.absolutePath)
                                            prepare()
                                            start()
                                            setOnCompletionListener {
                                                isPlayingRecording = false
                                                release()
                                            }
                                        }
                                        draftPlayer = player
                                        isPlayingRecording = true
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                        Toast.makeText(context, context.getString(R.string.toast_audio_preview_error), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(64.dp)
                                .background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape)
                        ) {
                            Icon(
                                imageVector = if (isPlayingRecording) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = stringResource(id = R.string.cd_play_pause_audio),
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                recordedFile = null
                                recordedFile?.delete()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .background(MaterialTheme.colorScheme.errorContainer, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(id = R.string.cd_discard_recording),
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            recordedFile?.let { file ->
                                scope.launch {
                                    viewModel.saveNoteAndGetId(id = 0, title = "", content = "<audio src=\"${file.absolutePath}\" />", isEncrypted = false, tagsList = emptyList())
                                }
                                Toast.makeText(context, context.getString(R.string.toast_note_created_with_audio), Toast.LENGTH_SHORT).show()
                            }
                            showAudioRecorderSheet = false
                            recordedFile = null
                        },
                        modifier = Modifier.fillMaxWidth().testTag("attach_voice_btn")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(id = R.string.create_note))
                    }
                }
            }
        }

        DisposableEffect(Unit) {
            onDispose {
                mediaRecorder?.apply {
                    try { stop() } catch (_: Exception) {}
                    release()
                }
                draftPlayer?.release()
            }
        }

        if (showFloatingPermissionDialog) {
            com.example.ui.floating.FloatingPermissionDialog(
                onConfirm = {
                    showFloatingPermissionDialog = false
                    com.example.util.FloatingBubbleManager.openOverlaySettings(context)
                },
                onDismiss = { showFloatingPermissionDialog = false }
            )
        }
    }

    if (showNewFileDialog) {
        NewFileDialog(
            onDismiss = { showNewFileDialog = false },
            onCreate = { name, language ->
                scope.launch {
                    val file = fileStore.create(name, language)
                    onOpenMarkupFile(file.id)
                }
            }
        )
    }

    fileToDelete?.let { file ->
        AlertDialog(
            onDismissRequest = { fileToDelete = null },
            title = { Text(stringResource(R.string.files_delete_confirm_title)) },
            text = { Text(stringResource(R.string.files_delete_confirm_msg, file.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        fileToDelete = null
                        scope.launch { fileStore.moveToTrash(file) }
                    },
                    modifier = Modifier.testTag("confirm_delete_file_ok")
                ) {
                    Text(stringResource(R.string.btn_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { fileToDelete = null }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            },
            shape = RoundedCornerShape(12.dp)
        )
    }
}

/**
 * `contentType` estable para LazyColumn/LazyRow: permite a Compose reutilizar el nodo de
 * composicion y el slot de dibujado entre tarjetas con la misma forma, en vez de recrearlos.
 * El valor es un Int (autoboxing cacheado), así que ni siquiera asigna por item.
 */
private fun noteCardContentType(note: com.example.data.model.DecryptedNote): Int {
    val n = note.note
    val flags =
        (if (n.isPinned) 1 else 0) or
            (if (n.isEncrypted) 2 else 0) or
            (if (n.backgroundColor != null && n.backgroundColor != 0) 4 else 0) or
            (if (note.content.isNotEmpty()) 8 else 0)
    return NOTE_CARD_BASE_TYPE + flags
}

private const val NOTE_CARD_BASE_TYPE = 1_000

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    shape: RoundedCornerShape
) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary
                       else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Spacer(modifier = Modifier.width(12.dp))
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(R.string.selected_label),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
/** Ficha del filtro de etiquetas: forma agrupada, superficies del tema y color del usuario solo en el punto. */
@Composable
private fun TagFilterChip(
    label: String,
    selected: Boolean,
    shape: RoundedCornerShape,
    tagColor: Color?,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    Surface(
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .semantics { this.selected = selected }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (tagColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(tagColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = label,
                style = if (selected) MaterialTheme.typography.labelLargeEmphasized
                        else MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

/**
 * Acción de icono de la barra falsa de búsqueda: 40 dp en vez de los 48 de `IconButton`, para que
 * el texto tenga sitio en pantallas pequeñas. El área táctil la completa la píldora de 52 dp.
 */
@Composable
private fun BarIconAction(
    icon: ImageVector,
    contentDescription: String,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}
