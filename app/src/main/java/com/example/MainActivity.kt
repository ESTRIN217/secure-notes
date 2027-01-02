package com.example

import android.app.Application
import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.os.Build
import android.widget.Toast
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.scale
import kotlin.math.roundToInt
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import android.net.Uri
import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.estrin217.tema.components.FluentGlassHost
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.Note
import com.example.data.model.Tag
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.rememberSharedThemeViewModel
import com.example.ui.theme.resolvedIsDark
import com.example.ui.NoteEditorScreen
import com.example.ui.DrawingCanvasScreen
import com.example.ui.isMainEditorPair
import com.example.ui.slideDirection
import com.example.ui.settings.AboutScreen
import com.example.ui.settings.BackupRestoreScreen
import com.example.ui.settings.PrivacySettingsScreen
import com.example.ui.settings.UpdateInfoScreen
import com.example.data.model.DecryptedNote
import com.example.ui.viewmodel.NotesViewModel
import com.example.ui.viewmodel.ThemeViewModel
import com.example.ui.viewmodel.BackupViewModel
import com.example.ui.viewmodel.UpdaterViewModel
import com.example.ui.viewmodel.AiViewModel
import com.example.ui.viewmodel.StorageViewModel
import com.example.ui.viewmodel.ChatHistoryViewModel
import com.example.ui.viewmodel.aiViewModelFactory
import com.example.ui.viewmodel.backupViewModelFactory
import com.example.ui.viewmodel.chatHistoryViewModelFactory
import com.example.ui.viewmodel.notesViewModelFactory
import com.example.ui.viewmodel.storageViewModelFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.ai.OllamaService
import com.example.crash.CrashNotifier
import com.example.crash.CrashReporter
import com.example.crash.SystemExitReports
import com.example.perf.DisplayRefreshRate
import com.example.perf.FrameMetricsMonitor
import com.example.perf.ProvidePerformanceProfile


import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import com.example.ui.Screen
import com.example.ui.ScreenSaver
import com.example.ui.ejecutarDestino
import com.example.shortcut.ShortcutDestination
import com.example.shortcut.ShortcutDecision
import com.example.shortcut.ShortcutPending
import com.example.shortcut.decidir
import com.example.ui.Navigator
import com.example.ui.ScreenContext
import com.example.ui.OpenNoteTabs
import com.example.ui.TabsSaver
import com.example.ui.NoteCreationMode
import com.example.widget.QuickWidgetAction
import com.example.widget.QuickWidgetDecision
import com.example.widget.QUICK_WIDGET_ACTION_EXTRA
import com.example.widget.decidirAccionWidget
import com.example.util.MoveDirection
import com.example.util.SortOption
import com.example.util.FileImporter
import com.example.util.MarkdownHandoff
import com.example.util.ImportFileType
import com.example.util.borderStrokeHelper
import com.example.util.getColorName
import com.example.util.getNoteBackgroundColor
import com.example.data.SharedPreferencesRepository
import com.example.data.local.NoteDatabase
import com.example.util.reorderNote
import com.example.util.swapNotes
import com.example.ui.LockScreen
import com.example.ui.SearchScreen
import com.example.ui.settings.SettingsDestination
import com.example.ui.settings.launchSettings
import com.example.ui.CreateTagDialog
import com.example.ui.EditTagDialog
import com.example.ui.ManageTagsDialog
import com.example.ui.BatchTagDialog
import com.example.ui.ShareFormatSheet
import com.example.ui.MainListScreen
import com.example.ui.NoteCardItem
import com.example.ui.SortOptionRow
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    private var notesViewModel: NotesViewModel? = null
    private var frameMetricsMonitor: FrameMetricsMonitor? = null

    private val app: SecureNotesApplication get() = application as SecureNotesApplication

    companion object {
        @JvmStatic
        var intentRelay: ((Intent) -> Unit)? = null

        /**
         * Ruta del sobre de traspaso pendiente de consumir (spec 013).
         *
         * Vive en el companion porque lo escribe el `intentRelay` y lo lee un `LaunchedEffect` del
         * árbol de composición, que son sitios distintos de la misma clase.
         */
        var pendingHandoffPath: String? = null

        /**
         * El atajo del lanzador que llegó con la bóveda cerrada (spec 021, RF-127).
         *
         * Vive en el `companion` por el mismo motivo que [pendingHandoffPath]: lo escribe el `intentRelay` y lo
         * lee un `LaunchedEffect` del árbol de composición, que son sitios distintos de la misma clase.
         */
        val atajoPendiente = ShortcutPending()

        /** Acción del widget rápido que llegó con la bóveda cerrada; se drena al desbloquear. */
        val accionWidgetPendiente = com.example.widget.QuickWidgetPending()
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        notesViewModel?.resetAutoLockTimer()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intentRelay?.invoke(intent)
    }

    override fun onStart() {
        super.onStart()
        // Tras un cambio de Activity reapuntamos al modo de máxima tasa.
        DisplayRefreshRate.reapplyPeak(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        frameMetricsMonitor?.stop()
        frameMetricsMonitor = null
        intentRelay = null
        // Spec 038 (RF-274/RF-276): al destruir la app (no al rotar) se purga lo creado en este
        // proceso que no llegó a tener un turno. La composición ya murió: sin el guard de draft;
        // borra solo sesiones vacías, con el borrado en cascada del borrador manual.
        if (!isChangingConfigurations) {
            kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                kotlinx.coroutines.withTimeoutOrNull(500) {
                    val db = com.example.data.local.NoteDatabase.getDatabase(this@MainActivity)
                    val ids = db.chatSessionDao.emptySessionIdsSince(app.processStartedAt)
                    for (id in ids) {
                        db.chatSessionDao.deleteConversations(id)
                        db.chatSessionDao.deleteSession(id)
                    }
                }
            }
        }
    }

    override fun attachBaseContext(newBase: Context) {
        val prefs = newBase.getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE)
        val lang = prefs.getString(AppConstants.LANGUAGE_KEY, "") ?: ""
        val context = if (lang.isNotEmpty()) {
            val locale = java.util.Locale.forLanguageTag(lang)
            val config = Configuration(newBase.resources.configuration)
            config.setLocale(locale)
            newBase.createConfigurationContext(config)
        } else {
            newBase
        }
        super.attachBaseContext(context)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Display: pide 90/120 Hz antes de crear la jerarquía de vistas.
        DisplayRefreshRate.requestPeak(this)
        if (BuildConfig.DEBUG) {
            frameMetricsMonitor = FrameMetricsMonitor(window, app.performanceProfile).also { it.start() }
        }
        val prefs = getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(AppConstants.SCREENSHOT_ENABLED_KEY, false)) {
            window.setFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE, android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
        setContent {
            val appContext = this@MainActivity.applicationContext as android.app.Application
            val sharedNotesViewModelStoreOwner = application as SecureNotesApplication
            val cipherService = com.example.data.security.EncryptionServiceImpl()
            val viewModel: NotesViewModel = viewModel(
                viewModelStoreOwner = sharedNotesViewModelStoreOwner,
                factory = notesViewModelFactory(appContext)
            )
            notesViewModel = viewModel
            val themeViewModel: ThemeViewModel = rememberSharedThemeViewModel()
            val aiViewModel: AiViewModel = viewModel(
                factory = aiViewModelFactory(appContext, cipherService)
            )
            val darkModeOption by themeViewModel.darkModeOption.collectAsStateWithLifecycle()
            val appTheme by themeViewModel.appTheme.collectAsStateWithLifecycle()

            val isDark = appTheme.resolvedIsDark(darkModeOption, isSystemInDarkTheme())

            MyApplicationTheme(appTheme = appTheme, darkTheme = isDark) {
                ProvidePerformanceProfile(profile = app.performanceProfile) {
                    FluentGlassHost(theme = appTheme) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = if (appTheme.glass == null) MaterialTheme.colorScheme.background else Color.Transparent
                        ) {
                            AppMainContent(viewModel, themeViewModel, aiViewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppMainContent(viewModel: NotesViewModel, themeViewModel: ThemeViewModel, aiViewModel: AiViewModel) {
    val isUnlocked by viewModel.isUnlocked.collectAsState()
    val isPasswordSet by viewModel.isPasswordSet.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> aiViewModel.onAppForegrounded()
                Lifecycle.Event.ON_STOP -> {
                    viewModel.onAppBackgrounded()
                    aiViewModel.onAppBackgrounded()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val masterPassword by viewModel.masterPasswordState.collectAsState()
    LaunchedEffect(masterPassword) {
        aiViewModel.setMasterPassword(masterPassword)
    }

    var currentScreen by rememberSaveable(stateSaver = ScreenSaver) { mutableStateOf<Screen>(Screen.MainList) }
    var isBackNavigation by remember { mutableStateOf(false) }
    var pendingMainWidgetAction by remember { mutableStateOf<QuickWidgetAction?>(null) }
    val widgetScope = rememberCoroutineScope()
    val tabsManager = rememberSaveable(saver = TabsSaver) { OpenNoteTabs() }
    val context = LocalContext.current

    val activity = context as? Activity
    val screenshotEnabled by viewModel.screenshotEnabled.collectAsState()
    LaunchedEffect(screenshotEnabled) {
        activity?.window?.let { win ->
            if (screenshotEnabled) {
                win.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                win.setFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE, android.view.WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
    val backupViewModel: BackupViewModel = viewModel(
        factory = backupViewModelFactory(context.applicationContext as android.app.Application, viewModel)
    )
    val updaterViewModel: UpdaterViewModel = viewModel()
    LaunchedEffect(isUnlocked) {
        if (BuildConfig.HAS_UPDATER) {
            updaterViewModel.createNotificationChannel()
            if (isUnlocked) {
                updaterViewModel.checkForUpdatesSilently()
            }
        }
    }
    val updaterState by updaterViewModel.uiState.collectAsStateWithLifecycle()
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        updaterViewModel.onNotificationPermissionResult(granted)
        if (granted) updaterViewModel.emitUpdateNotificationIfGranted()
    }
    LaunchedEffect(updaterState.hasUpdate, updaterState.notifications) {
        if (BuildConfig.HAS_UPDATER && updaterState.hasUpdate && updaterState.notifications &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            activity?.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val storageViewModel: StorageViewModel = viewModel(
        factory = storageViewModelFactory(context.applicationContext as android.app.Application)
    )

    val navigator = remember(tabsManager) {
        Navigator(
            onNavigateTo = { screen ->
                isBackNavigation = false
                if (screen is Screen.NoteEditor) {
                    tabsManager.openNote(screen.noteId, creationMode = screen.creationMode)
                }
                currentScreen = screen
            },
            onNavigateBack = { to ->
                isBackNavigation = true
                currentScreen = to
            }
        )
    }

    val chatHistoryViewModel: ChatHistoryViewModel = viewModel(
        factory = chatHistoryViewModelFactory(context.applicationContext as Application)
    )

    var atajoCumplido by rememberSaveable { mutableStateOf<String?>(null) }

    /**
     * Cumple el atajo del lanzador que venga en [intent] (spec 021, RF-127, RF-128).
     *
     * **Una sola función para las dos entradas**: el arranque en frío la llama con `activity.intent` y
     * el `intentRelay` —que es `onNewIntent`— con el `Intent` nuevo. Si fueran dos funciones, el candado solo
     * estaría en una de las dos y el atajo funcionaría sin contraseña por la otra.
     *
     * El destino viaja en la **acción**, no en un extra: es el único atributo que la plataforma exige en un
     * `<intent>` de atajo. La primera versión lo metía en un extra que nunca llegó a declararse en el XML, y
     * los cinco atajos abrían la app sin hacer nada —con `BUILD SUCCESSFUL` y todo, porque AAPT no valida
     * `res/xml`. Solo lo usa el camino caliente; el de arranque en frío pasa por [resolverAtajoEnArranque].
     */
    fun resolverAtajo(intent: Intent?, abierta: Boolean) {
        val decision = decidir(intent?.action, abierta, MainActivity.atajoPendiente)
        if (decision is ShortcutDecision.Ejecutar) {
            ejecutarDestino(
                decision.destino,
                navigator,
                chatHistoryViewModel,
                aiViewModel.backend.value,
                context
            )
        }
    }

    /**
     * Cumple el atajo del arranque en frío, y **solo la primera vez** (RF-128).
     *
     * La marca es `rememberSaveable` y no un `var` a secas porque tiene que sobrevivir al giro: el `Intent`
     * del `Activity` también sobrevive, así que sin esta marca `LaunchedEffect(Unit)` volvería a cumplir el
     * atajo cada vez que el usuario rotaba, y con el chat de la IA eso es **una conversación nueva en cada
     * giro**. El camino caliente no lleva marca a propósito: pulsar dos veces el mismo atajo tiene que contar.
     */
    fun resolverAtajoEnArranque(intent: Intent?, abierta: Boolean) {
        val accion = intent?.action
        if (accion == null || accion == atajoCumplido) return
        resolverAtajo(intent, abierta)
        if (ShortcutDestination.desdeAccion(accion) != null) atajoCumplido = accion
    }

    fun ejecutarAccionWidget(accion: QuickWidgetAction) {
        when (accion) {
            QuickWidgetAction.TASK_LIST -> navigator.onNavigateTo(
                Screen.NoteEditor(0, NoteCreationMode.TASK_LIST)
            )
            QuickWidgetAction.DRAWING -> widgetScope.launch {
                val noteId = viewModel.saveNoteAndGetId(
                    id = 0,
                    title = "",
                    content = "",
                    isEncrypted = false,
                    tagsList = emptyList()
                )
                navigator.onNavigateTo(Screen.DrawingCanvas(noteId, null))
            }
            QuickWidgetAction.AUDIO, QuickWidgetAction.CAMERA -> {
                pendingMainWidgetAction = accion
                navigator.onNavigateTo(Screen.MainList)
            }
        }
    }

    fun resolverAccionWidget(intent: Intent?, abierta: Boolean) {
        val clave = intent?.getStringExtra(QUICK_WIDGET_ACTION_EXTRA) ?: return
        intent.removeExtra(QUICK_WIDGET_ACTION_EXTRA)
        val decision = decidirAccionWidget(
            clave,
            abierta,
            MainActivity.accionWidgetPendiente
        )
        if (decision is QuickWidgetDecision.Ejecutar) {
            ejecutarAccionWidget(decision.action)
        }
    }

    LaunchedEffect(Unit) {
        if (BuildConfig.HAS_UPDATER &&
            activity?.intent?.getBooleanExtra(UpdaterViewModel.EXTRA_OPEN_UPDATE, false) == true
        ) {
            // Spec 044, RF-324: la pantalla de actualización vive ahora en la Activity de ajustes.
            launchSettings(context, SettingsDestination.UPDATE)
            activity.intent.removeExtra(UpdaterViewModel.EXTRA_OPEN_UPDATE)
        }
        val noteId = activity?.intent?.getIntExtra("open_note_id", -1) ?: -1
        if (noteId > 0) {
            navigator.onNavigateTo(Screen.NoteEditor(noteId))
        } else if (activity?.intent?.getBooleanExtra("new_note", false) == true) {
            navigator.onNavigateTo(Screen.NoteEditor(0))
            activity.intent.removeExtra("new_note")
        }
        resolverAccionWidget(activity?.intent, isUnlocked)
        resolverAtajoEnArranque(activity?.intent, isUnlocked)
    }

    val importScope = rememberCoroutineScope()
    var pendingFile by remember { mutableStateOf<PendingFileInfo?>(null) }

    // Spec 020, RF-120: el aviso del fallo pendiente. `LaunchedEffect(Unit)` corre **una vez** por arranque, así
    // que no hay bucle aunque el informe siga ahí; la lectura va en IO porque `hayInformePendiente` toca disco.
    var avisoDeFallo by remember { mutableStateOf(false) }
    val avisoScope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        val nuevaSalida = SystemExitReports.recoger(context.applicationContext)
        if (nuevaSalida) CrashNotifier.anunciar(context.applicationContext)
        avisoDeFallo = CrashReporter.hayInformePendiente(context.applicationContext)
    }

    fun enqueueFileImport(activity: Activity?, context: Context, uri: Uri) {
        if (pendingFile != null) return
        runCatching {
            activity?.contentResolver?.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        importScope.launch {
            val name = FileImporter.queryDisplayName(context, uri)
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
            val type = FileImporter.detectFileType(name, mime)
            if (!FileImporter.isImportable(type)) {
                Toast.makeText(context, context.getString(R.string.file_open_import_error), Toast.LENGTH_SHORT).show()
            } else {
                pendingFile = PendingFileInfo(uri = uri, name = name ?: "file", mimeType = mime, type = type)
            }
        }
    }

    fun importAsNewNote(context: Context, info: PendingFileInfo) {
        pendingFile = null
        importScope.launch {
            val content = FileImporter.convertToBlockContent(context, info.uri, info.type)
            if (content == null) {
                Toast.makeText(context, context.getString(R.string.file_open_import_error), Toast.LENGTH_SHORT).show()
                return@launch
            }
            val noteId = viewModel.saveNoteAndGetId(
                id = 0,
                title = info.name,
                content = content,
                isEncrypted = false,
                tagsList = emptyList()
            )
            navigator.onNavigateTo(Screen.NoteEditor(noteId))
        }
    }

    fun openInMarkupEditor(context: Context, info: PendingFileInfo) {
        pendingFile = null
        val editorIntent = Intent(context, com.example.MarkupEditorActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            setDataAndType(info.uri, info.mimeType ?: "text/plain")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        context.startActivity(editorIntent)
    }

    fun viewPdf(context: Context, info: PendingFileInfo) {
        pendingFile = null
        context.startActivity(PdfViewerActivity.intentFor(context, info.uri))
    }

    DisposableEffect(Unit) {
        MainActivity.intentRelay = { intent ->
            intent.data?.let { enqueueFileImport(activity, context, it) }
            val noteId = intent.getIntExtra("open_note_id", -1)
            if (noteId > 0) {
                navigator.onNavigateTo(Screen.NoteEditor(noteId))
            } else if (intent.getBooleanExtra("new_note", false)) {
                navigator.onNavigateTo(Screen.NoteEditor(0))
            }
            resolverAccionWidget(intent, viewModel.isUnlocked.value)
            deliverNoteHandoff(intent, isUnlocked, viewModel, context)
            // El atajo del lanzador pasa por la **misma** función que el arranque en frío (spec 021, RF-128).
            resolverAtajo(intent, isUnlocked)
        }
        activity?.intent?.data?.let { enqueueFileImport(activity, context, it) }
        deliverNoteHandoff(activity?.intent, isUnlocked, viewModel, context)
        onDispose { MainActivity.intentRelay = null }
    }

    // Este `LaunchedEffect` cubre **solo** el caso de un sobre que llego con la bóveda bloqueada
    // (caso limite 6). El camino normal lo resuelve `deliverNoteHandoff` en el acto.
    //
    // Antes esto no funcionaba y por eso: el sobre se guardaba en una `var` estatica y la clave del
    // efecto era `isUnlocked`, que ya no cambia al llegar el Intent, asi que el efecto no volvia a
    // correr y el Markdown se quedaba esperando en `cacheDir` para siempre. El error no era la
    // guarda, era el **reloj**: un estado escrito desde `onNewIntent` no se observa desde un
    // `LaunchedEffect` sin algo que lo dispare.
    LaunchedEffect(isUnlocked) {
        if (isUnlocked) {
            drainPendingHandoff(viewModel, context) { noteId ->
                navigator.onNavigateTo(Screen.NoteEditor(noteId))
            }
            MainActivity.accionWidgetPendiente.drena()?.let { accion ->
                ejecutarAccionWidget(accion)
            }
        }
        // El atajo que llegó con la bóveda cerrada se cumple **aquí**, y no en un efecto aparte: este efecto
        // ya reacciona a `isUnlocked`, que es justo el reloj que hace falta (spec 021, RF-127). Con el candado
        // puesto no hay nada que drenar, y `drena()` sobre vacío devuelve `null` sin hacer nada.
        MainActivity.atajoPendiente.drena()?.let { destino ->
            ejecutarDestino(destino, navigator, chatHistoryViewModel, aiViewModel.backend.value, context)
        }
    }

    val screenContext = remember(viewModel, themeViewModel, backupViewModel, updaterViewModel, aiViewModel, storageViewModel, chatHistoryViewModel, navigator, currentScreen, tabsManager, pendingMainWidgetAction) {
        ScreenContext(
            viewModel = viewModel,
            themeViewModel = themeViewModel,
            backupViewModel = backupViewModel,
            updaterViewModel = updaterViewModel,
            aiViewModel = aiViewModel,
            storageViewModel = storageViewModel,
            chatHistoryViewModel = chatHistoryViewModel,
            navigator = navigator,
            currentScreen = currentScreen,
            tabsManager = tabsManager,
            onImportFile = { uri ->
                runCatching { activity?.contentResolver?.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                enqueueFileImport(activity, context, uri)
            },
            pendingWidgetAction = pendingMainWidgetAction,
            onWidgetActionConsumed = { pendingMainWidgetAction = null }
        )
    }

    if (isPasswordSet && !isUnlocked) {
        LockScreen(viewModel)
    } else {
        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
                val direction = slideDirection(isBackNavigation)
                if (isMainEditorPair(initialState, targetState)) {
                    // Shared axis X más marcado para lista ↔ editor (spec 075): la pantalla que
                    // sale se desplaza un tercio, no el ancho entero, para que las dos capas no
                    // se separen del todo.
                    val slide = tween<IntOffset>(durationMillis = 350, easing = FastOutSlowInEasing)
                    val enter = slideInHorizontally(slide) { direction * it } +
                        fadeIn(tween(durationMillis = 350, easing = FastOutSlowInEasing))
                    val exit = slideOutHorizontally(slide) { -direction * it / 3 } +
                        fadeOut(tween(durationMillis = 200))
                    enter togetherWith exit
                } else if (isBackNavigation) {
                    slideInHorizontally { -it } + fadeIn() togetherWith
                            slideOutHorizontally { it } + fadeOut()
                } else {
                    slideInHorizontally { it } + fadeIn() togetherWith
                            slideOutHorizontally { -it } + fadeOut()
                }
            },
            label = "ScreenTransition"
        ) { screen ->
            screen.render(screenContext)
        }
        pendingFile?.let { info ->
            FileImportDialog(
                info = info,
                onImportNote = { importAsNewNote(context, info) },
                onOpenMarkupEditor = { openInMarkupEditor(context, info) },
                onViewPdf = { viewPdf(context, info) },
                onDismiss = { pendingFile = null }
            )
        }
    }

    // El aviso va FUERA del if: el informe no lleva datos del usuario, así que también se ve con la bóveda
    // bloqueada (spec 020, RF-120 y caso límite 9). Adentro, con la app bloqueada, no se vería nunca justo
    // después de un fallo, que es cuando más falta hace.
    if (avisoDeFallo) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.crash_notice_title)) },
            text = { Text(stringResource(R.string.crash_notice_text)) },
            confirmButton = {
                TextButton(onClick = {
                    // **No** se consume aquí: la pantalla del informe lee el fichero al abrirse, y consumirlo
                    // antes la dejaría sin nada que enseñar. Lo consume la acción que sí se lleva el informe
                    // —copiar, compartir o enviar— o «Descartar» (decisión 9 del plan).
                    avisoDeFallo = false
                    context.startActivity(Intent(context, CrashReportActivity::class.java))
                }) { Text(stringResource(R.string.crash_notice_view)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    avisoScope.launch {
                        CrashReporter.consumir(context.applicationContext)
                        avisoDeFallo = false
                    }
                }) { Text(stringResource(R.string.crash_discard)) }
            }
        )
    }
}

/**
 * Guarda el sobre de traspaso que deja `MarkupEditorActivity` (spec 013, RF-81, RF-82).
 *
 * MIENTRAS la bóveda esté bloqueada **no se crea nada y no se borra el fichero**: el Markdown espera
 * en `cacheDir` hasta que la app se desbloquee. Borrarlo bloqueado perdería el trabajo del usuario;
 * crearlo sin contraseña maestra saltaría la bóveda (caso límite 6).
 * **Consume en el acto si la app está desbloqueada**; si no, guarda la ruta para
 * [drainPendingHandoff].
 *
 * La decisión de consumir aquí, y no solo en un efecto de composición, es lo que arregla el fallo de
 * «enviar a notas no hace nada»: el sobre llegaba por `onNewIntent`, se guardaba en una `var`
 * estática, y ningún `LaunchedEffect` la observaba —su clave era `isUnlocked`, que ya no cambiaba
 * al llegar el Intent. El Markdown se quedaba esperando en `cacheDir` para siempre.
 *
 * @param unlocked si la bóveda está abierta ahora mismo.
 */
private fun deliverNoteHandoff(intent: Intent?, unlocked: Boolean, viewModel: NotesViewModel, context: Context) {
    val path = intent?.getStringExtra(MarkupEditorActivity.EXTRA_NOTE_HANDOFF) ?: return
    if (unlocked) consumeNoteHandoff(path, viewModel, context, null)
    else MainActivity.pendingHandoffPath = path
}

/**
 * Consume el sobre y crea la nota (spec 013, RF-82).
 *
 * MIENTRAS la bóveda esté bloqueada **no se crea nada y no se borra el fichero**: el Markdown espera
 * en `cacheDir` hasta que la app se desbloquee. Borrarlo bloqueado perdería el trabajo del usuario;
 * crearlo sin contraseña maestra saltaría la bóveda (caso límite 6).
 *
 * `consume` lee y borra en un mismo paso, así que el borrado ocurre también cuando el contenido
 * venía corrupto (RNF-35): un sobre a medio consumir es un Markdown sin cifrar que se queda ahí.
 *
 * [navigateToNote] es `null` cuando el consumo viene de [deliverNoteHandoff] sin acceso al
 * navegador —la app aún está componiendo el primer frame—; en ese caso la nota se crea y se
 * abre igualmente, y el `LaunchedEffect` de más abajo la encuentra ya en la lista.
 */
private fun consumeNoteHandoff(
    path: String,
    viewModel: NotesViewModel,
    context: Context,
    navigateToNote: ((Int) -> Unit)?
) {
    MainActivity.pendingHandoffPath = null
    val pair = MarkdownHandoff.consume(path) ?: return
    val (name, markdown) = pair
    viewModel.launchInViewModelScope {
        viewModel.createNoteFromMarkdown(name, markdown)
            .onSuccess { newId ->
                navigateToNote?.invoke(newId)
                // `Toast` y no un `Snackbar`: `MainActivity` no tiene `Scaffold` donde colgarlo, y
                // añadir uno solo para esto arriesgaria el layout de la pantalla. Es el mismo
                // mecanismo que ya usa el importador de archivos de mas abajo (RF-79).
                Toast.makeText(
                    context,
                    context.getString(R.string.note_created_from, name),
                    Toast.LENGTH_SHORT
                ).show()
            }
            // Solo la clase de la excepcion: el mensaje puede llevar datos del usuario (RNF-36).
            .onFailure {
                Log.e("MainActivity", "create note from markdown failed", it)
                Toast.makeText(
                    context,
                    context.getString(R.string.note_create_failed),
                    Toast.LENGTH_SHORT
                ).show()
            }
    }
}

/**
 * Consume lo que quedó guardado por un Intent que llegó bloqueado.
 *
 * Es el único lector de [MainActivity.pendingHandoffPath], y corre desde el `LaunchedEffect` que se
 * dispara al **desbloquear**, que es justo cuando el sobre pasa a poder consumirse.
 */
private fun drainPendingHandoff(viewModel: NotesViewModel, context: Context, navigateToNote: (Int) -> Unit) {
    val path = MainActivity.pendingHandoffPath ?: return
    consumeNoteHandoff(path, viewModel, context, navigateToNote)
}


private data class PendingFileInfo(
    val uri: Uri,
    val name: String,
    val mimeType: String?,
    val type: ImportFileType
)

@Composable
private fun FileImportDialog(
    info: PendingFileInfo,
    onImportNote: () -> Unit,
    onOpenMarkupEditor: () -> Unit,
    onViewPdf: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.file_open_dialog_title, info.name))
        },
        text = {
            Text(
                stringResource(
                    if (info.type == ImportFileType.PDF) R.string.file_open_dialog_pdf
                    else R.string.file_open_dialog_text
                )
            )
        },
        confirmButton = {
            TextButton(onClick = { if (info.type == ImportFileType.PDF) onViewPdf() else onImportNote() }) {
                Text(stringResource(if (info.type == ImportFileType.PDF) R.string.file_open_view_pdf else R.string.file_open_import_note))
            }
        },
        dismissButton = {
            Row {
                if (info.type != ImportFileType.PDF) {
                    TextButton(onClick = onOpenMarkupEditor) {
                        Text(stringResource(R.string.file_open_code_editor))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    )
}

