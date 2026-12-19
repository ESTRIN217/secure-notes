package com.example.ui.viewmodel

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.PreferencesRepository
import com.example.data.ai.*
import com.example.data.ai.agent.AgentConfirmation
import com.example.data.ai.agent.AgentEvent
import com.example.data.ai.agent.AgentLoop
import com.example.data.ai.agent.AgentOutcome
import com.example.data.ai.agent.AgentOutput
import com.example.data.ai.agent.AgentStepInput
import com.example.data.ai.agent.RetrievalDocument
import com.example.data.ai.agent.agentToolCatalog
import com.example.data.ai.agent.asksForDate
import com.example.data.ai.agent.asksForTime
import com.example.data.ai.agent.filterSpecsByName
import com.example.data.ai.agent.buildAgentGrammar
import com.example.data.ai.agent.buildTfidfIndex
import com.example.data.ai.agent.confirmationSummary
import com.example.data.ai.agent.toolsForIntent
import com.example.data.ai.agent.query
import com.example.perf.DevicePerformanceProfile
import com.example.util.CachedTextFormat
import com.example.data.local.ChatSessionDao
import com.example.data.local.ChatSessionEntity
import com.example.data.local.ConversationDao
import com.example.data.local.ConversationEntity
import com.example.data.local.NoteDao
import com.example.data.model.DecryptedNote
import com.example.data.model.Note
import com.example.data.security.CipherService
import com.example.data.security.EncryptionServiceImpl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
// GgufMetadataReader es solo full (:lib); ver GgufModelMetadata en source sets.
import com.example.ui.chat.LLAMA_CPP_CONTEXT_TOKENS
import com.example.ui.chat.buildContextUsage
import com.example.ui.chat.editorContextAttachments
import com.example.ui.chat.ContextUsage
import java.io.FileInputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.util.Date
import java.util.Locale

enum class MessageStatus {
    SENT,
    DELIVERED,
    GENERATING,
    COMPLETED,
    ERROR
}

data class ConversationTurn(
    val role: String,
    val content: String,
    val processingTimeMs: Long? = null,
    val modelName: String? = null,
    val status: MessageStatus = MessageStatus.COMPLETED,
    val timestamp: Long = System.currentTimeMillis(),
    val errorMessage: String? = null,
    val id: Long = idCounter++,
    val files: List<FileAttachment> = emptyList(),
    val promptEvalCount: Int? = null,
    val promptEvalDurationMs: Long? = null,
    val evalCount: Int? = null,
    val evalDurationMs: Long? = null,
    /** Spec 041: tokens residentes en la KV-cache al entrar el turno; null = sin dato. */
    val promptCachedTokens: Int? = null,
    /** Spec 051: pasos del agente de este turno; se restauran desde Room al abrir la sesión. */
    val steps: List<com.example.data.ai.agent.AgentEvent> = emptyList()
) {
    // Antes cada mensaje pintaba su hora con un `SimpleDateFormat` NUEVO por fila y por
    // recomposición (y `"%.1fs".format()` allocaba un Formatter). Ahora hay cache por hilo.
    val formattedTime: String
        get() = CachedTextFormat.chatTime(timestamp)

    val formattedDuration: String?
        get() = processingTimeMs?.let { CachedTextFormat.seconds(it) }

    companion object {
        private var idCounter = 0L

        fun filesToJson(files: List<FileAttachment>): String {
            return JSONArray(files.map { f ->
                JSONObject().apply {
                    put("name", f.name)
                    put("content", f.content)
                    put("source", f.source)
                }
            }).toString()
        }

        fun jsonToFiles(json: String?): List<FileAttachment> {
            if (json.isNullOrBlank()) return emptyList()
            return try {
                val arr = JSONArray(json)
                (0 until arr.length()).map { i ->
                    val obj = arr.getJSONObject(i)
                    FileAttachment(
                        name = obj.optString("name", "file"),
                        content = obj.optString("content", ""),
                        source = obj.optString("source", "external")
                    )
                }
            } catch (_: Exception) { emptyList() }
        }
    }
}

sealed class ConnectionState {
    data object Unknown : ConnectionState()
    data object Testing : ConnectionState()
    data class Connected(
        val models: List<String>,
        val contextLengths: Map<String, Long> = emptyMap(),
        /** Capacidades declaradas por modelo (spec 054); vacío si `/api/show` no las trae. */
        val capabilities: Map<String, Set<ModelCapability>> = emptyMap()
    ) : ConnectionState()
    data class Failed(val error: String) : ConnectionState()
}

class AiViewModel(
    application: Application,
    private val prefsRepository: PreferencesRepository,
    private val ollamaService: OllamaService,
    private val aiModelHost: AiModelHost,
    private val modelDownloader: ModelDownloader,
    private val conversationDao: ConversationDao,
    private val chatSessionDao: ChatSessionDao,
    private val noteDao: NoteDao,
    private val cipherService: CipherService = EncryptionServiceImpl(),
    private val memoryDao: com.example.data.local.MemoryDao? = null
) : AndroidViewModel(application) {

    private val memoryManager = memoryDao?.let { MemoryManager(it) }

    private val toolRegistry = ToolRegistry().apply {
        register(
            com.example.data.ai.tools.SearchNotesTool.spec,
            { args ->
                val query = args["query"]?.toString() ?: return@register ""
                val maxResults = (args["max_results"] as? Number)?.toInt() ?: 5
                buscarNotas(query, maxResults)
            }
        )
        register(
            com.example.data.ai.tools.GetNoteTool.spec,
            { args ->
                // RF-455: el modelo puede pasar el id numérico o el título que devolvió search_notes.
                val referencia = args["note_id"] ?: args["title"]
                if (referencia == null || referencia.toString().isBlank()) {
                    // RF-456: el modelo pequeño a veces elige get_note sin argumentos; se rescata
                    // buscando con el último mensaje del usuario en vez de devolver "null".
                    val consulta = _conversationHistory.value[_currentSessionId.value]
                        ?.lastOrNull { it.role == "user" }?.content.orEmpty()
                    if (consulta.isBlank()) return@register "get_note needs an ID or title. Use search_notes first."
                    return@register "get_note needs an ID or title. Matching notes for '$consulta':\n" +
                        buscarNotas(consulta)
                }
                val note = notaPorReferencia(referencia)
                    ?: return@register "Note not found: '$referencia'. Use search_notes to get its ID or title."
                if (note.isEncrypted) {
                    val password = _masterPassword.value ?: ""
                    if (password.isEmpty()) return@register "Note #${note.id} is encrypted. Unlock to read."
                    val decTitle = cipherService.decrypt(note.title, password, note.salt, note.iv).getOrDefault("")
                    val decContent = com.example.util.RichTextConverter.contentToMarkdown(
                        cipherService.decrypt(note.content, password, note.salt, note.iv).getOrDefault("")
                    )
                    "Title: $decTitle\n\n$decContent"
                } else {
                    "Title: ${note.title}\n\n${com.example.util.RichTextConverter.contentToMarkdown(note.content)}"
                }
            }
        )
        register(
            com.example.data.ai.tools.CreateNoteTool.spec,
            { args ->
                val title = args["title"]?.toString() ?: application.getString(R.string.note_untitled)
                val content = args["content"]?.toString() ?: ""
                kotlinx.coroutines.runBlocking {
                    withContext(Dispatchers.IO) {
                        noteDao.insertNote(com.example.data.model.Note(title = title, content = content))
                    }
                }
                "Note '$title' created successfully."
            }
        )
        register(
            com.example.data.ai.tools.EditNoteTool.spec,
            { args -> editarNota(args) }
        )
        // Spec 043 (RF-310/RF-311, RF-312): dos herramientas nuevas, manejadores delgados que solo
        // recogen reloj/zona/Build/string y delegan en los formateadores puros de DateTimeToolFormat.
        register(
            com.example.data.ai.tools.GetDatetimeTool.spec,
            { getDatetimeResult(Instant.now(), ZoneId.systemDefault()) }
        )
        register(
            com.example.data.ai.tools.GetInfoTool.spec,
            {
                val llama = aiModelHost.serviceOrNull()?.llamaVersion()?.takeIf { it.isNotBlank() }
                val ollama = if (_backend.value == AiBackend.OLLAMA) ollamaService.fetchVersion() else null
                getInfoResult(
                    appName = application.getString(R.string.app_name),
                    appVersion = com.example.BuildConfig.VERSION_NAME,
                    osVersion = Build.VERSION.RELEASE,
                    api = Build.VERSION.SDK_INT,
                    llamaCppVersion = llama,
                    ollamaVersion = ollama
                )
            }
        )
    }

    /** Localiza una nota por id o título como `get_note` (spec 055, RF-536): solo notas no borradas. */
    private suspend fun notaPorReferencia(referencia: Any): Note? {
        val password = _masterPassword.value
        val referencias = withContext(Dispatchers.IO) { noteDao.getAllNotes() }
            .filter { !it.isDeleted }
            .map { nota ->
                val titulo = if (nota.isEncrypted && !password.isNullOrBlank()) {
                    cipherService.decrypt(nota.title, password, nota.salt, nota.iv).getOrDefault(nota.title)
                } else nota.title
                NoteRef(nota.id, titulo)
            }
        val noteId = findNoteId(referencia, referencias) ?: return null
        return withContext(Dispatchers.IO) { noteDao.getNoteById(noteId) }
    }

    /** Manejador de `edit_note` (spec 055): resuelve, descifra, decide y escribe. */
    private suspend fun editarNota(args: Map<String, Any>): String {
        val referencia = args["note_id"] ?: args["title"]
        if (referencia == null || referencia.toString().isBlank()) {
            return "edit_note needs a note ID or title. Use search_notes first."
        }
        val nota = notaPorReferencia(referencia)
            ?: return "Note not found: '$referencia'. Use search_notes to get its ID or title."
        val password = _masterPassword.value.orEmpty()
        if (nota.isEncrypted && password.isEmpty()) return "Note #${nota.id} is encrypted. Unlock to edit."
        val (tituloActual, contenidoActual) = textoPlano(nota, password)
            ?: return "Could not unlock note #${nota.id}."
        val cambio = proposedNoteEdit(
            currentTitle = tituloActual,
            currentContent = contenidoActual,
            newTitle = args["title"]?.toString(),
            newMarkdown = args["content"]?.toString(),
            append = args["append"]?.toString()?.toBooleanStrictOrNull() ?: false
        ) ?: return "Nothing to change in note #${nota.id}."
        return guardarEdicion(nota, cambio.first, cambio.second, password)
    }

    private fun textoPlano(nota: Note, password: String): Pair<String, String>? {
        if (!nota.isEncrypted) return nota.title to nota.content
        val titulo = cipherService.decrypt(nota.title, password, nota.salt, nota.iv).getOrNull() ?: return null
        val contenido = cipherService.decrypt(nota.content, password, nota.salt, nota.iv).getOrNull() ?: return null
        return titulo to contenido
    }

    private suspend fun guardarEdicion(nota: Note, titulo: String, contenido: String, password: String): String {
        val salt = nota.salt.ifEmpty { if (nota.isEncrypted) cipherService.generateSalt() else "" }
        val iv = nota.iv.ifEmpty { if (nota.isEncrypted) cipherService.generateIv() else "" }
        val tituloGuardado = cifrar(titulo, nota.isEncrypted, password, salt, iv)
            ?: return "Could not encrypt note #${nota.id}."
        val contenidoGuardado = cifrar(contenido, nota.isEncrypted, password, salt, iv)
            ?: return "Could not encrypt note #${nota.id}."
        withContext(Dispatchers.IO) {
            noteDao.updateNote(
                nota.copy(
                    title = tituloGuardado,
                    content = contenidoGuardado,
                    salt = salt,
                    iv = iv,
                    lastModified = System.currentTimeMillis()
                )
            )
        }
        return "Note #${nota.id} updated."
    }

    private fun cifrar(texto: String, cifrado: Boolean, password: String, salt: String, iv: String): String? =
        if (!cifrado) texto else cipherService.encrypt(texto, password, salt, iv).getOrNull()

    private val _aiEnabled = MutableStateFlow(prefsRepository.getAiEnabled())
    val aiEnabled: StateFlow<Boolean> = _aiEnabled.asStateFlow()

    private val _backend = MutableStateFlow(
        when (prefsRepository.getAiBackend()) {
            "ondevice" -> if (com.example.BuildConfig.HAS_ON_DEVICE_AI) AiBackend.ON_DEVICE else AiBackend.OLLAMA
            else -> AiBackend.OLLAMA
        }
    )
    val backend: StateFlow<AiBackend> = _backend.asStateFlow()

    private val _endpointUrl = MutableStateFlow(prefsRepository.getAiEndpointUrl())
    val endpointUrl: StateFlow<String> = _endpointUrl.asStateFlow()

    private val _modelName = MutableStateFlow(prefsRepository.getAiModelName())
    val modelName: StateFlow<String> = _modelName.asStateFlow()

    private val _onDeviceModelPath = MutableStateFlow(prefsRepository.getAiOnDeviceModelPath())

    private val _selectedOnDeviceModel = MutableStateFlow<OnDeviceModel?>(null)
    val selectedOnDeviceModel: StateFlow<OnDeviceModel?> = _selectedOnDeviceModel.asStateFlow()

    /** Catálogo + importados del almacenamiento (spec 052); lo leen selector, panel y ajustes. */
    private val _onDeviceModels = MutableStateFlow(MODEL_CATALOG)
    val onDeviceModels: StateFlow<List<OnDeviceModel>> = _onDeviceModels.asStateFlow()

    private val _importedModels = MutableStateFlow<List<OnDeviceModel>>(emptyList())
    val importedModels: StateFlow<List<OnDeviceModel>> = _importedModels.asStateFlow()

    private val modelImporter by lazy { ModelImporter(getApplication<Application>(), modelDownloader.modelsDirectory) }
    val importState: StateFlow<ImportState> get() = modelImporter.state
    private var importJob: Job? = null

    private val _systemPrompt = MutableStateFlow(prefsRepository.getAiSystemPrompt())
    val systemPrompt: StateFlow<String> = _systemPrompt.asStateFlow()

    // Herramientas del chat (spec 042, RF-305/RF-306): el conjunto deshabilitado se siembra de
    // preferencias y `toolNames` es una foto del registro, que no cambia en caliente.
    private val _disabledTools = MutableStateFlow(prefsRepository.getDisabledTools())
    val disabledTools: StateFlow<Set<String>> = _disabledTools.asStateFlow()
    val toolNames: StateFlow<List<String>> = MutableStateFlow(toolRegistry.names())

    private val _temperature = MutableStateFlow(prefsRepository.getAiTemperature())
    val temperature: StateFlow<Float> = _temperature.asStateFlow()
    private val _topK = MutableStateFlow(prefsRepository.getAiTopK())
    val topK: StateFlow<Int> = _topK.asStateFlow()
    private val _topP = MutableStateFlow(prefsRepository.getAiTopP())
    val topP: StateFlow<Float> = _topP.asStateFlow()
    private val _repetitionPenalty = MutableStateFlow(prefsRepository.getAiRepetitionPenalty())
    val repetitionPenalty: StateFlow<Float> = _repetitionPenalty.asStateFlow()
    private val _maxTokens = MutableStateFlow(prefsRepository.getAiMaxTokens())
    val maxTokens: StateFlow<Int> = _maxTokens.asStateFlow()
    /** Esfuerzo de razonamiento del chat: solo en memoria (RF-221), `DEFAULT` al arrancar el proceso. */
    private val _reasoningEffort = MutableStateFlow(ReasoningEffort.DEFAULT)
    val reasoningEffort: StateFlow<ReasoningEffort> = _reasoningEffort.asStateFlow()
    /** Favoritos del selector de modelo (RF-233): claves `gguf:<id>` / `ollama:<nombre>`, en prefs. */
    private val _favoriteModels = MutableStateFlow(prefsRepository.getFavoriteModels())
    val favoriteModels: StateFlow<Set<String>> = _favoriteModels.asStateFlow()
    /** Modelos ocultos (RF-244): fuera de los selectores del chat; claves `gguf:<id>` / `ollama:<nombre>`. */
    private val _hiddenModels = MutableStateFlow(prefsRepository.getHiddenModels())
    val hiddenModels: StateFlow<Set<String>> = _hiddenModels.asStateFlow()
    /** Caché de `context_length` por modelo on-device derivada del propio archivo GGUF (spec 033, RF-241). */
    private val _onDeviceContextLengths = MutableStateFlow(prefsRepository.getModelContextLengths())
    val onDeviceContextLengths: StateFlow<Map<String, Long>> = _onDeviceContextLengths.asStateFlow()
    /** Id del modelo que se está descargando ahora (RF-232); uno a la vez. */
    private val _downloadingModelId = MutableStateFlow<String?>(null)
    val downloadingModelId: StateFlow<String?> = _downloadingModelId.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _streamingText = MutableStateFlow<String?>(null)
    val streamingText: StateFlow<String?> = _streamingText.asStateFlow()

    private val _processingTimeMs = MutableStateFlow<Long?>(null)
    val processingTimeMs: StateFlow<Long?> = _processingTimeMs.asStateFlow()

    private val _resultText = MutableStateFlow<String?>(null)
    val resultText: StateFlow<String?> = _resultText.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    /** Spec 051: pasos del turno del agente; viven en memoria, no en Room (RF-434, RF-442). */
    private val _agentTrace = MutableStateFlow<List<AgentEvent>>(emptyList())
    val agentTrace: StateFlow<List<AgentEvent>> = _agentTrace.asStateFlow()

    private val _pendingConfirmation = MutableStateFlow<AgentConfirmation?>(null)
    val pendingConfirmation: StateFlow<AgentConfirmation?> = _pendingConfirmation.asStateFlow()

    private val _agentLimited = MutableStateFlow(false)
    val agentLimited: StateFlow<Boolean> = _agentLimited.asStateFlow()

    private var pendingDecision: CompletableDeferred<Boolean>? = null

    private val _pendingInsert = MutableStateFlow<String?>(null)
    val pendingInsert: StateFlow<String?> = _pendingInsert.asStateFlow()

    private val _pendingAttachments = MutableStateFlow<List<FileAttachment>>(emptyList())
    val pendingAttachments: StateFlow<List<FileAttachment>> = _pendingAttachments.asStateFlow()

    private val _inPlaceStreamingText = MutableStateFlow<String?>(null)
    val inPlaceStreamingText: StateFlow<String?> = _inPlaceStreamingText.asStateFlow()

    private val _inPlaceResult = MutableStateFlow<String?>(null)
    val inPlaceResult: StateFlow<String?> = _inPlaceResult.asStateFlow()

    private val _inPlaceProcessing = MutableStateFlow(false)
    val inPlaceProcessing: StateFlow<Boolean> = _inPlaceProcessing.asStateFlow()

    private val _inPlaceAction = MutableStateFlow<AiAction?>(null)
    val inPlaceAction: StateFlow<AiAction?> = _inPlaceAction.asStateFlow()

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Unknown)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    val onDeviceModelState: StateFlow<ModelState> = aiModelHost.modelState
    val onDeviceLoadedModelInfo: StateFlow<LoadedModelInfo?> = aiModelHost.loadedModelInfo

    /** IDs de los modelos presentes en disco. Evita leer el sistema de archivos en la composición. */
    private val _downloadedModelIds = MutableStateFlow<Set<String>>(emptySet())

    /** Spec 040 (RF-290, RNF-178): caché en memoria del chat template por `model.id`; una lectura como mucho por modelo y proceso. */
    private val chatTemplateCache = mutableMapOf<String, String>()
    val downloadedModelIds: StateFlow<Set<String>> = _downloadedModelIds.asStateFlow()

    val deviceInfo: DeviceInfo = DeviceInfo.detect(getApplication())

    /** Perfil de hardware del proceso: define el ritmo de publicación del streaming. */
    val performanceProfile: DevicePerformanceProfile =
        (getApplication<Application>() as? com.example.SecureNotesApplication)?.performanceProfile
            ?: DevicePerformanceProfile.Default
    val recommendedModels: List<OnDeviceModel> = MODEL_CATALOG.filterForDevice(deviceInfo)
    val bestModel: OnDeviceModel? = MODEL_CATALOG.bestForDevice(deviceInfo)
    val downloadState: StateFlow<DownloadState> = modelDownloader.state

    private val _conversationHistory = MutableStateFlow<Map<Int, List<ConversationTurn>>>(emptyMap())
    val conversationHistory: StateFlow<Map<Int, List<ConversationTurn>>> = _conversationHistory.asStateFlow()

    private val _activeMemories = MutableStateFlow<List<String>>(emptyList())
    val activeMemories: StateFlow<List<String>> = _activeMemories.asStateFlow()

    private val _currentSessionId = MutableStateFlow(0)
    val currentSessionId: StateFlow<Int> = _currentSessionId.asStateFlow()

    /** Ocupación del contexto de la conversación actual (spec 034, RF-248); `null` si no se conoce la ventana (RF-253). */
    private val _contextUsage = MutableStateFlow<ContextUsage?>(null)
    val contextUsage: StateFlow<ContextUsage?> = _contextUsage.asStateFlow()

    /** Spec 039: último conteo exacto por sesión (en memoria; viabiliza el anillo al reabrir la sesión). */
    private val lastExactContextUsageBySession = mutableMapOf<Int, OllamaContextUsage>()

    private val _sessionTitle = MutableStateFlow(application.getString(R.string.chat_new_session))
    val sessionTitle: StateFlow<String> = _sessionTitle.asStateFlow()

    private val _currentNoteId = MutableStateFlow(0)
    val currentNoteId: StateFlow<Int> = _currentNoteId.asStateFlow()

    private val _masterPassword = MutableStateFlow<String?>(null)
    val masterPassword: StateFlow<String?> = _masterPassword.asStateFlow()

    private val _availableNotes = MutableStateFlow<List<DecryptedNote>>(emptyList())
    val availableNotes: StateFlow<List<DecryptedNote>> = _availableNotes.asStateFlow()

    private var currentJob: Job? = null
    private var backgroundReleaseJob: Job? = null
    private var holdsModelRef = false

    init {
        restoreSelectedOnDeviceModel()
        aiModelHost.installLoader { service -> loadSelectedModelInto(service) }
        refreshDownloadedModels()
    }

    /** Resuelve el modelo elegido desde prefs contra catálogo + importados. NO toca el disco ni carga pesos. */
    private fun restoreSelectedOnDeviceModel() {
        val savedPath = prefsRepository.getAiOnDeviceModelPath()
        if (savedPath.isBlank()) return
        val matching = resolveModelByPath(_onDeviceModels.value, savedPath)
        if (matching != null) _selectedOnDeviceModel.value = matching
    }

    /** Carga los pesos SOLO cuando ya se está usando la IA (nunca en el arranque de la app). */
    private suspend fun loadSelectedModelInto(service: OnDeviceService): Result<Unit> {
        val model = _selectedOnDeviceModel.value
            ?: return Result.failure(IllegalStateException("no on-device model selected"))
        val path = withContext(Dispatchers.IO) { modelDownloader.getModelPath(model) }
            ?: return Result.failure(IllegalStateException("model file missing"))
        return service.loadModel(path, model).onSuccess { setOnDeviceModelPath(path) }
    }

    /** Re-lee qué modelos están en disco, siempre fuera del hilo principal. */
    /**
     * Sincroniza la caché de `context_length` con los archivos descargados: quita los que ya no están,
     * parsea los que faltan y persiste. Cada `.gguf` se lee una única vez mientras exista en disco (RF-241).
     */
    private suspend fun syncOnDeviceContextLengths(ids: Set<String>) {
        val cached = _onDeviceContextLengths.value
        val pruned = cached.keys.intersect(ids)
        val base = if (pruned.size == cached.size) cached else cached.filterKeys { it in pruned }
        val missing = ids - base.keys
        if (missing.isEmpty()) {
            if (base !== cached) _onDeviceContextLengths.value = base
            return
        }
        val loaded = withContext(Dispatchers.IO) {
            missing.mapNotNull { id ->
                val model = _onDeviceModels.value.firstOrNull { it.id == id } ?: return@mapNotNull null
                val path = modelDownloader.getModelPath(model) ?: return@mapNotNull null
                val context = GgufModelMetadata.readContextLength(path)
                if (context != null) id to context else null
            }.toMap()
        }
        val updated = (base + loaded).filterKeys { it in ids }
        _onDeviceContextLengths.value = updated
        prefsRepository.setModelContextLengths(updated)
    }

    fun refreshDownloadedModels() {
        viewModelScope.launch {
            val imported = withContext(Dispatchers.IO) { modelDownloader.importedModels(MODEL_CATALOG) }
            _importedModels.value = imported
            _onDeviceModels.value = mergeOnDeviceModels(MODEL_CATALOG, imported)
            val ids = withContext(Dispatchers.IO) {
                _onDeviceModels.value.filter { modelDownloader.isDownloaded(it) }.map { it.id }.toSet()
            }
            _downloadedModelIds.value = ids
            restoreSelectedOnDeviceModel()
            syncOnDeviceContextLengths(ids)
        }
    }

    /**
     * Lee `tokenizer.chat_template` del GGUF (solo metadatos; nunca carga pesos), fuera del hilo
     * principal. Cacheado en memoria por `model.id`. `null` si el archivo no existe, la lectura
     * falla o el template está vacío (spec 040, RF-290).
     */
    suspend fun readChatTemplate(model: OnDeviceModel): String? {
        chatTemplateCache[model.id]?.let { return it }
        val path = withContext(Dispatchers.IO) { modelDownloader.getModelPath(model) } ?: return null
        val template = withContext(Dispatchers.IO) {
            GgufModelMetadata.readChatTemplate(path)
        }
        if (template != null) chatTemplateCache[model.id] = template
        return template
    }

    /**
     * Punto de entrada del modelo por parte de la UI. Se invoca al abrir el asistente o al
     * usar una función de IA: hasta entonces no hay ni motor nativo ni pesos en memoria.
     */
    fun onAiSurfaceOpened() {
        if (_backend.value != AiBackend.ON_DEVICE) return
        // Silencioso: abrir el asistente solo precarga, no ensucia la UI con errores.
        viewModelScope.launch { ensureOnDeviceReady(reportError = false) }
    }

    /** El usuario ya no ve el asistente: suelta la referencia (el host decide cuándo liberar). */
    fun onAiSurfaceClosed() {
        if (!holdsModelRef) return
        holdsModelRef = false
        aiModelHost.release()
    }

    /** Idempotente. Devuelve `true` si hay un modelo listo para inferir. */
    private suspend fun ensureOnDeviceReady(reportError: Boolean = true): Boolean {
        if (_backend.value != AiBackend.ON_DEVICE) return true
        acquireModelRef()
        val result = aiModelHost.ensureReady()
        if (result.isSuccess) return true
        val selected = _selectedOnDeviceModel.value
        val missingOnDisk = selected != null && selected.id !in _downloadedModelIds.value
        val message = if (missingOnDisk) {
            getApplication<Application>().getString(R.string.ai_ondevice_not_downloaded)
        } else {
            result.exceptionOrNull()?.message
                ?: getApplication<Application>().getString(R.string.ai_error_load_model)
        }
        if (reportError) _errorMessage.value = message
        Log.w("AiViewModel", "on-device model not ready: $message")
        return false
    }

    /** Referencia única al modelo: abrir el asistente 5 veces no multiplica el contador. */
    private fun acquireModelRef() {
        if (holdsModelRef) return
        aiModelHost.acquire()
        holdsModelRef = true
    }

    /** Libera los pesos cuando la app pasa a segundo plano (con rebote para no penalizar rotación). */
    fun onAppBackgrounded() {
        backgroundReleaseJob?.cancel()
        backgroundReleaseJob = viewModelScope.launch {
            kotlinx.coroutines.delay(BACKGROUND_RELEASE_DELAY_MS)
            val app = getApplication<Application>()
            if (app is com.example.SecureNotesApplication && !app.hasVisibleActivity()) {
                holdsModelRef = false
                aiModelHost.releaseAll("background")
            }
        }
    }

    fun onAppForegrounded() {
        backgroundReleaseJob?.cancel()
        backgroundReleaseJob = null
    }

    override fun onCleared() {
        super.onCleared()
        currentJob?.cancel()
        backgroundReleaseJob?.cancel()
        holdsModelRef = false
        aiModelHost.releaseAll("viewmodel-cleared")
    }

    private val currentService: AIService
        get() = when (_backend.value) {
            AiBackend.ON_DEVICE -> aiModelHost.serviceOrNull() ?: NoModelService
            AiBackend.OLLAMA -> ollamaService
        }

    private fun currentModelName(): String = when (_backend.value) {
        AiBackend.OLLAMA -> _modelName.value
        AiBackend.ON_DEVICE -> _selectedOnDeviceModel.value?.displayName ?: getApplication<Application>().getString(R.string.ai_backend_on_device)
    }

    fun isAvailable(): Boolean = currentService.isAvailable

    fun getConversationHistory(sessionId: Int): List<ConversationTurn> {
        return _conversationHistory.value[sessionId] ?: emptyList()
    }

    fun setAiEnabled(enabled: Boolean) {
        _aiEnabled.value = enabled
        prefsRepository.setAiEnabled(enabled)
    }

    fun requestInsert(text: String) {
        _pendingInsert.value = text
    }

    fun clearInsertResult() {
        _pendingInsert.value = null
    }

    fun executeInPlace(
        action: AiAction,
        text: String,
        targetLanguage: String = "en"
    ) {
        currentJob?.cancel()
        _inPlaceResult.value = null
        _inPlaceStreamingText.value = ""
        _inPlaceProcessing.value = true
        _inPlaceAction.value = action

        val resolvedPrompt = _systemPrompt.value.ifBlank {
            AiPromptBuilder.resolveSystemPromptResource(getApplication(), action, "")
        }
        val request = AiRequest(
            action = action,
            selectedText = text,
            context = text,
            targetLanguage = targetLanguage,
            customSystemPrompt = resolvedPrompt,
            temperature = _temperature.value,
            topK = _topK.value,
            topP = _topP.value,
            repetitionPenalty = _repetitionPenalty.value,
            maxTokens = _maxTokens.value.coerceAtMost(512)
        )

        currentJob = viewModelScope.launch {
            if (!ensureOnDeviceReady()) {
                _inPlaceStreamingText.value = null
                _inPlaceProcessing.value = false
                return@launch
            }
            try {
                val fullText = StringBuilder()
                val pacer = TokenPacer(performanceProfile.frameBudgetMs)
                currentService.executeStreaming(request).collect { token ->
                    fullText.append(token)
                    if (pacer.shouldPublish()) _inPlaceStreamingText.value = fullText.toString()
                }
                _inPlaceResult.value = fullText.toString()
                _inPlaceStreamingText.value = null
            } catch (e: Exception) {
                _inPlaceResult.value = null
                _errorMessage.value = e.message ?: getApplication<android.app.Application>().getString(com.example.R.string.ai_error_inplace)
            } finally {
                _inPlaceStreamingText.value = null
                _inPlaceProcessing.value = false
            }
        }
    }

    fun clearInPlaceResult() {
        _inPlaceResult.value = null
        _inPlaceStreamingText.value = null
        _inPlaceProcessing.value = false
        _inPlaceAction.value = null
    }

    fun setBackend(backend: AiBackend) {
        val effective = if (backend == AiBackend.ON_DEVICE && !com.example.BuildConfig.HAS_ON_DEVICE_AI) AiBackend.OLLAMA else backend
        _backend.value = effective
        prefsRepository.setAiBackend(if (effective == AiBackend.ON_DEVICE) "ondevice" else "ollama")
        refreshContextUsage(justServed = false)
    }

    fun setEndpointUrl(url: String) {
        _endpointUrl.value = url
        prefsRepository.setAiEndpointUrl(url)
        ollamaService.updateConfig(url, _modelName.value)
        _connectionState.value = ConnectionState.Unknown
        refreshContextUsage(justServed = false)
    }

    fun setModelName(model: String) {
        _modelName.value = model
        prefsRepository.setAiModelName(model)
        ollamaService.updateConfig(_endpointUrl.value, model)
        refreshContextUsage(justServed = false)
    }

    fun setOnDeviceModelPath(path: String) {
        _onDeviceModelPath.value = path
        prefsRepository.setAiOnDeviceModelPath(path)
    }

    fun setSystemPrompt(prompt: String) {
        _systemPrompt.value = prompt
        prefsRepository.setAiSystemPrompt(prompt)
    }

    /**
     * Cambia el estado de una herramienta (spec 042, RF-305): persiste en el acto, sin paso de
     * guardado. La regla vive en [toggledDisabledTools]; aquí solo se consulta y se persiste.
     * La petición en vuelo no se toca: el cambio rige a partir de la siguiente.
     */
    fun toggleTool(name: String) {
        val quedaraHabilitada = name !in _disabledTools.value
        val nuevo = toggledDisabledTools(_disabledTools.value, name, enabled = quedaraHabilitada)
        _disabledTools.value = nuevo
        prefsRepository.setDisabledTools(nuevo)
    }

    /**
     * Checkbox maestro global (spec 043, RF-309): la decisión vive en [allToolsToggle], aquí solo se
     * consulta, se publica y se persiste en el acto. La petición en vuelo no se toca.
     */
    fun setAllTools(enabled: Boolean) {
        val nuevo = allToolsToggle(_disabledTools.value, toolRegistry.names(), enabled)
        _disabledTools.value = nuevo
        prefsRepository.setDisabledTools(nuevo)
    }

    fun setTemperature(value: Float) {
        _temperature.value = value
        prefsRepository.setAiTemperature(value)
    }

    fun setTopK(value: Int) {
        _topK.value = value
        prefsRepository.setAiTopK(value)
    }

    fun setTopP(value: Float) {
        _topP.value = value
        prefsRepository.setAiTopP(value)
    }

    fun setRepetitionPenalty(value: Float) {
        _repetitionPenalty.value = value
        prefsRepository.setAiRepetitionPenalty(value)
    }

    fun setMaxTokens(value: Int) {
        _maxTokens.value = value
        prefsRepository.setAiMaxTokens(value)
    }

    /** Fija el esfuerzo de razonamiento del chat (RF-217): solo memoria, aplica a la siguiente petición. */
    fun setReasoningEffort(effort: ReasoningEffort) {
        _reasoningEffort.value = effort
    }

    fun selectOnDeviceModel(model: OnDeviceModel) {
        // Cambiar de modelo on-device exige soltar los pesos actuales: `ensureReady()`
        // devuelve éxito tal cual si el motor está READY y serviría el modelo anterior
        // (spec 033, RF-224/RF-226). Se suelta en background; la siguiente petición carga.
        if (_selectedOnDeviceModel.value?.id != model.id) {
            aiModelHost.releaseAll("model-changed")
        }
        _selectedOnDeviceModel.value = model
        val path = modelDownloader.getModelPath(model)
        if (path != null) {
            setOnDeviceModelPath(path)
        }
        refreshContextUsage(justServed = false)
    }

    /** Marca/desmarca un modelo como favorito (RF-233). La clave lleva el origen (`gguf:`/`ollama:`). */
    fun toggleFavoriteModel(key: String) {
        val current = _favoriteModels.value
        val next = if (key in current) current - key else current + key
        _favoriteModels.value = next
        prefsRepository.setFavoriteModels(next)
    }

    /** Oculta/desoculta un modelo (RF-244): fuera de la tabla/hoja/buscador hasta que se desoculte. */
    fun toggleHiddenModel(key: String) {
        val current = _hiddenModels.value
        val next = if (key in current) current - key else current + key
        _hiddenModels.value = next
        prefsRepository.setHiddenModels(next)
    }

    /** Borra un `.gguf` descargado desde el panel (RF-243): si es el activo, suelta los pesos primero. `true` si el archivo ya no existe (spec 040, RF-291). */
    fun deleteOnDeviceModel(model: OnDeviceModel): Boolean {
        if (_selectedOnDeviceModel.value?.id == model.id) {
            holdsModelRef = false
            aiModelHost.releaseAll("model-deleted")
            _selectedOnDeviceModel.value = null
            prefsRepository.setAiOnDeviceModelPath("")
        }
        val deleted = modelDownloader.deleteModel(model)
        chatTemplateCache.remove(model.id)
        refreshDownloadedModels()
        val contextCache = _onDeviceContextLengths.value
        if (model.id in contextCache) {
            val updated = contextCache - model.id
            _onDeviceContextLengths.value = updated
            prefsRepository.setModelContextLengths(updated)
        }
        if (!deleted) {
            _errorMessage.value = getApplication<Application>().getString(com.example.R.string.ai_ondevice_delete_failed)
        }
        return deleted
    }

    /** Descarga un modelo del catálogo sin cambiar el seleccionado (RF-230/RF-232). Los importados ya están en disco. */
    fun downloadOnDeviceModel(model: OnDeviceModel) {
        if (isImportedModel(model)) return
        if (_downloadingModelId.value != null) return
        viewModelScope.launch {
            _downloadingModelId.value = model.id
            try {
                modelDownloader.download(model)
                refreshDownloadedModels()
            } finally {
                _downloadingModelId.value = null
            }
        }
    }

    fun downloadSelectedModel() {
        val model = _selectedOnDeviceModel.value ?: return
        viewModelScope.launch {
            modelDownloader.download(model)
            refreshDownloadedModels()
            if (modelDownloader.state.value is DownloadState.Completed) {
                loadSelectedModel()
            }
        }
    }

    fun cancelDownload() {
        modelDownloader.cancel()
    }

    /**
     * Importa un `.gguf` elegido con el selector del sistema (spec 052). La copia corre en IO;
     * al terminar (o fallar) se refresca la lista derivada del disco.
     */
    fun importOnDeviceModel(uri: android.net.Uri) {
        if (importJob?.isActive == true) return
        modelImporter.reset()
        importJob = viewModelScope.launch {
            val taken = withContext(Dispatchers.IO) { modelDownloader.existingFileNames() }
            modelImporter.import(uri, taken)
            refreshDownloadedModels()
        }
    }

    fun cancelImport() {
        importJob?.cancel()
        importJob = null
    }

    fun resetImportState() {
        modelImporter.reset()
    }

    fun deleteDownloadedModel() {
        val model = _selectedOnDeviceModel.value ?: return
        holdsModelRef = false
        aiModelHost.releaseAll("model-deleted")
        modelDownloader.deleteModel(model)
        modelDownloader.resetState()
        chatTemplateCache.remove(model.id)
        refreshDownloadedModels()
    }

    fun loadSelectedModel() {
        val model = _selectedOnDeviceModel.value ?: return
        viewModelScope.launch {
            val onDisk = withContext(Dispatchers.IO) { modelDownloader.getModelPath(model) }
            if (onDisk == null) {
                _errorMessage.value = getApplication<android.app.Application>().getString(com.example.R.string.ai_ondevice_not_downloaded)
                return@launch
            }
            acquireModelRef()
            val result = aiModelHost.ensureReady()
            _errorMessage.value = if (result.isSuccess) null else {
                result.exceptionOrNull()?.message
                    ?: getApplication<android.app.Application>().getString(com.example.R.string.ai_error_load_model)
            }
        }
    }

    fun unloadModel() {
        holdsModelRef = false
        aiModelHost.releaseAll("user-requested")
    }

    /** Lectura desde caché reactiva: cero I/O dentro de la composición. */
    fun getModelPath(model: OnDeviceModel): String? {
        return modelDownloader.getModelPath(model)
    }

    fun testConnection() {
        _connectionState.value = ConnectionState.Testing
        viewModelScope.launch {
            val result = ollamaService.testConnection()
            _connectionState.value = result.fold(
                onSuccess = { info -> ConnectionState.Connected(info.models, info.contextLengths, info.capabilities) },
                onFailure = { error -> ConnectionState.Failed(error.message ?: getApplication<android.app.Application>().getString(com.example.R.string.ai_error_unknown)) }
            )
            // El denominador de Ollama puede resolverse aquí (RF-253): se recalcula el anillo.
            refreshContextUsage(justServed = false)
        }
    }

    fun loadSession(sessionId: Int, noteId: Int = 0) {
        _currentSessionId.value = sessionId
        _currentNoteId.value = noteId
        if (sessionId > 0) {
            loadConversation(sessionId)
            viewModelScope.launch {
                val session = withContext(Dispatchers.IO) { chatSessionDao.getSession(sessionId) }
                if (session != null) {
                    _sessionTitle.value = session.title
                    _currentNoteId.value = session.noteId ?: 0
                    session.backend.let { backendStr ->
                        val savedBackend = if (backendStr == "ondevice" && com.example.BuildConfig.HAS_ON_DEVICE_AI) AiBackend.ON_DEVICE else AiBackend.OLLAMA
                        if (savedBackend != _backend.value) {
                            _backend.value = savedBackend
                        }
                    }
                session.modelName?.let { name ->
                    val savedBackendEnum = if (session.backend == "ondevice" && com.example.BuildConfig.HAS_ON_DEVICE_AI) AiBackend.ON_DEVICE else AiBackend.OLLAMA
                    if (savedBackendEnum == AiBackend.ON_DEVICE) {
                        val matching = _onDeviceModels.value.firstOrNull { it.displayName == name || it.id == name }
                        if (matching != null) _selectedOnDeviceModel.value = matching
                    } else {
                        if (name != _modelName.value) {
                            _modelName.value = name
                            ollamaService.updateConfig(_endpointUrl.value, name)
                        }
                    }
                }
                }
                // El backend/modelo guardados en la sesión pueden cambiar el denominador (RF-253).
                refreshContextUsage(justServed = false)
            }
        }
    }

    fun renameCurrentSession(title: String) {
        val id = _currentSessionId.value
        if (id <= 0) return
        _sessionTitle.value = title
        viewModelScope.launch {
            withContext(Dispatchers.IO) { chatSessionDao.updateTitle(id, title) }
        }
    }

    fun createAndStartSession(noteId: Int = 0, noteTitle: String? = null) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val title = if (noteTitle != null) {
                getApplication<Application>().getString(R.string.chat_title_with_note, noteTitle)
            } else {
                getApplication<Application>().getString(
                    R.string.chat_title_at_time,
                    SimpleDateFormat("dd/MM/yy hh:mm a", Locale.getDefault()).format(Date(now))
                )
            }
            val session = ChatSessionEntity(
                title = title,
                noteId = noteId.takeIf { it > 0 },
                noteTitle = noteTitle,
                backend = if (_backend.value == AiBackend.ON_DEVICE) "ondevice" else "ollama",
                modelName = currentModelName(),
                createdAt = now,
                updatedAt = now,
                messageCount = 0
            )
            val id = withContext(Dispatchers.IO) { chatSessionDao.insert(session) }.toInt()
            _currentSessionId.value = id
            _currentNoteId.value = noteId
            _sessionTitle.value = title
            refreshContextUsage(justServed = false)
        }
    }

    fun addPendingAttachment(attachment: FileAttachment) {
        _pendingAttachments.update { it + attachment }
    }

    fun removePendingAttachment(index: Int) {
        _pendingAttachments.update { it.toMutableList().apply { removeAt(index) } }
    }

    /** Adjunta solo la nota, para el selector de notas del chat. */
    fun attachNoteAsAttachment(noteId: Int, title: String, content: String) {
        val source = "note:$noteId"
        _pendingAttachments.update { list ->
            list.filterNot { it.source == source } + FileAttachment(
                name = title.ifBlank { "note" },
                content = content,
                source = source
            )
        }
    }

    /**
     * Adjunta el contexto del editor: la nota y, si hay, la selección (enmienda 050a).
     *
     * La lista resultante la decide `editorContextAttachments`, que es pura y tiene sus pruebas:
     * aquí solo se aplica al estado.
     */
    fun attachEditorContext(
        noteId: Int,
        title: String,
        content: String,
        selection: String,
        selectionLabel: String
    ) {
        _pendingAttachments.update { list ->
            editorContextAttachments(list, noteId, title, content, selection, selectionLabel)
        }
    }

    /**
     * Misma búsqueda para `search_notes` y para el rescate de `get_note` sin argumentos (RF-456,
     * RF-457). Descifra solo en memoria: el título y el contenido cifrados se buscan ya legibles, y
     * sin contraseña maestra se marca «[Encrypted]» en vez de exponer el texto cifrado al modelo.
     */
    private fun buscarNotas(query: String, maxResults: Int = 5): String {
        val password = _masterPassword.value
        val notas = kotlinx.coroutines.runBlocking {
            withContext(Dispatchers.IO) { noteDao.getAllNotes() }
        }.filter { !it.isDeleted }.map { nota ->
            if (!nota.isEncrypted) {
                SearchableNote(
                    nota.id, nota.title,
                    com.example.util.RichTextConverter.contentToPlainText(nota.content),
                    nota.lastModified
                )
            } else if (password.isNullOrBlank()) {
                SearchableNote(nota.id, "[Encrypted]", "", nota.lastModified)
            } else {
                val titulo = cipherService.decrypt(nota.title, password, nota.salt, nota.iv)
                    .getOrDefault("[Encrypted]")
                val contenido = cipherService.decrypt(nota.content, password, nota.salt, nota.iv)
                    .map { com.example.util.RichTextConverter.contentToPlainText(it) }
                    .getOrDefault("")
                SearchableNote(nota.id, titulo, contenido, nota.lastModified)
            }
        }
        return searchNotesMessage(query, notas, maxResults)
    }

    fun setMasterPassword(password: String?) {
        _masterPassword.value = password
    }

    fun loadAvailableNotes(searchQuery: String = "") {
        viewModelScope.launch {
            val notes = withContext(Dispatchers.IO) { noteDao.getAllNotes() }
            val password = _masterPassword.value
            val decrypted = notes
                .filter { !it.isDeleted }
                .map { decryptNoteForAttach(it, password) }
                .filter { searchQuery.isBlank() || it.title.contains(searchQuery, ignoreCase = true) }
            _availableNotes.value = decrypted
        }
    }

    fun attachNoteById(noteId: Int) {
        viewModelScope.launch {
            val note = withContext(Dispatchers.IO) { noteDao.getNoteById(noteId) } ?: return@launch
            val password = _masterPassword.value
            val decrypted = decryptNoteForAttach(note, password)
            if (!decrypted.isDecryptionSuccessful) return@launch
            attachNoteAsAttachment(noteId, decrypted.title, decrypted.content)
        }
    }

    private fun decryptNoteForAttach(note: Note, password: String?): DecryptedNote {
        if (!note.isEncrypted) return DecryptedNote(note, note.title, note.content, true)
        val pass = password ?: ""
        if (pass.isEmpty()) return DecryptedNote(note, "[Encrypted]", "[Unlock to read notes]", false)
        val decTitle = cipherService.decrypt(note.title, pass, note.salt, note.iv).getOrDefault("")
        val decContent = cipherService.decrypt(note.content, pass, note.salt, note.iv).getOrDefault("")
        return if (decTitle.isEmpty() && decContent.isEmpty()) {
            DecryptedNote(note, "[Corrupted / Wrong Password]", "[Cannot decrypt]", false)
        } else {
            DecryptedNote(note, decTitle, decContent, true)
        }
    }

    fun loadConversation(sessionId: Int) {
        if (_conversationHistory.value.containsKey(sessionId)) {
            // Sesión ya restaurada: RF-256 — el exacto no se reutiliza, se recalcula como estimado.
            refreshContextUsage(justServed = false)
            return
        }
        viewModelScope.launch {
            val turns = withContext(Dispatchers.IO) {
                conversationDao.getConversations(sessionId)
            }
            if (turns.isNotEmpty()) {
                _conversationHistory.update { current ->
                    current + (sessionId to turns.map { entity ->
                        ConversationTurn(
                            entity.role, entity.content, entity.processingTimeMs,
                            modelName = entity.modelName, timestamp = entity.timestamp,
                            id = entity.id.toLong(),
                            files = ConversationTurn.jsonToFiles(entity.attachmentsJson),
                            promptEvalCount = entity.promptEvalCount,
                            promptEvalDurationMs = entity.promptEvalDurationMs,
                            evalCount = entity.evalCount,
                            evalDurationMs = entity.evalDurationMs,
                            promptCachedTokens = entity.promptCachedTokens,
                            steps = com.example.data.ai.agent.decodeAgentEvents(entity.agentStepsJson)
                        )
                    })
                }
            }
            refreshContextUsage(justServed = false)
        }
    }

    /**
     * Recalcula [contextUsage] (spec 039). On-device usa el nkv real del motor en cada refresh;
     * Ollama reutiliza la última medición exacta de esta sesión si la hay (RF-256) o queda oculto.
     * Se recalcula solo en estos puntos discretos, nunca por token ni por frame (RNF-152).
     */
    private fun refreshContextUsage(justServed: Boolean) {
        val sessionId = _currentSessionId.value
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val window = contextWindowTokens()
                val backend = _backend.value
                val used = if (backend == AiBackend.ON_DEVICE) {
                    aiModelHost.serviceOrNull()?.currentNkvSize()
                } else if (justServed) {
                    ollamaService.lastContextUsage.value
                        ?.also { lastExactContextUsageBySession[sessionId] = it }?.sum
                } else {
                    lastExactContextUsageBySession[sessionId]?.sum
                }
                if (used == null) {
                    _contextUsage.value = null
                    return@withContext
                }
                _contextUsage.value = buildContextUsage(usedTokens = used, windowTokens = window, exact = true)
            }
        }
    }

    /** Ventana de contexto del modelo activo: on-device → 8192 (fijo upstream); Ollama → `context_length` cacheado (RF-253). */
    private fun contextWindowTokens(): Int? = when (_backend.value) {
        AiBackend.ON_DEVICE -> LLAMA_CPP_CONTEXT_TOKENS
        AiBackend.OLLAMA -> (_connectionState.value as? ConnectionState.Connected)
            ?.contextLengths?.get(_modelName.value)?.toInt()?.takeIf { it > 0 }
    }

    fun execute(request: AiRequest, sessionId: Int = 0) {
        currentJob?.cancel()
        _resultText.value = null
        _errorMessage.value = null
        _isProcessing.value = true
        _streamingText.value = ""
        _processingTimeMs.value = null
        _agentTrace.value = emptyList()
        _agentLimited.value = false
        _pendingConfirmation.value = null

        if (sessionId <= 0) {
            viewModelScope.launch {
                _errorMessage.value = getApplication<android.app.Application>().getString(com.example.R.string.ai_error_no_session)
                _isProcessing.value = false
            }
            return
        }

        val resolvedPrompt = _systemPrompt.value.ifBlank {
            AiPromptBuilder.resolveSystemPromptResource(getApplication(), request.action, "")
        }
        var enrichedRequest = request.copy(
            customSystemPrompt = resolvedPrompt,
            temperature = _temperature.value,
            topK = _topK.value,
            topP = _topP.value,
            repetitionPenalty = _repetitionPenalty.value,
            maxTokens = reasoningMaxTokens(_maxTokens.value, _reasoningEffort.value),
            think = reasoningThink(_reasoningEffort.value)
        )

        val currentHistory = _conversationHistory.value[sessionId] ?: emptyList()
        if (currentHistory.isNotEmpty()) {
            val chatMessages = currentHistory.takeLast(20).map { turn ->
                val filesContext = if (turn.role == "user" && turn.files.isNotEmpty()) {
                    turn.files.joinToString("\n\n") { f -> "--- ${f.name} ---\n${f.content}" } + "\n\n"
                } else ""
                ChatMessage(turn.role, "$filesContext${turn.content}")
            }
            enrichedRequest = enrichedRequest.copy(messages = chatMessages)
        }

        val app = getApplication<android.app.Application>()
        val pendingFiles = _pendingAttachments.value

        val userPrompt = when (request.action) {
            AiAction.GENERATE -> request.prompt.ifBlank { app.getString(com.example.R.string.ai_user_msg_generate) }
            AiAction.SUMMARIZE -> app.getString(com.example.R.string.ai_user_msg_summarize, request.selectedText.ifBlank { request.context })
            AiAction.FIX_GRAMMAR -> app.getString(com.example.R.string.ai_user_msg_fix_grammar, request.selectedText.ifBlank { request.context })
        }
        val userMessage = if (request.prompt.isBlank() && pendingFiles.isNotEmpty()) "" else userPrompt
        val filesJson = ConversationTurn.filesToJson(pendingFiles)

        val attachmentsContextForAi = if (pendingFiles.isNotEmpty()) {
            pendingFiles.joinToString("\n\n") { f -> "--- ${f.name} ---\n${f.content}" } + "\n\n"
        } else ""
        val memories = if (memoryManager != null && sessionId > 0) {
            val memTexts = kotlinx.coroutines.runBlocking {
                memoryManager.getRelevantMemories(sessionId)
            }
            _activeMemories.value = memTexts
            if (memTexts.isEmpty()) "" else "Relevant memories from previous conversations:\n" + memTexts.joinToString("\n") + "\n\n"
        } else ""
        // RF-446/449: solo se anuncian las herramientas que pide la intención del mensaje; un saludo
        // no anuncia ninguna y «qué hora es» no ofrece create_note a un modelo pequeño.
        val activeNamesTurno = toolsForIntent(userPrompt, toolRegistry.names().filter { it !in _disabledTools.value })
        val soloRespuesta = activeNamesTurno.isEmpty()
        val toolSpecs = filterSpecsByName(toolRegistry.getSpecsForApi(_disabledTools.value), activeNamesTurno)

        enrichedRequest = enrichedRequest.copy(
            attachments = pendingFiles,
            tools = toolSpecs,
            context = if (memories.isNotBlank()) "$memories$attachmentsContextForAi${request.context}"
                      else if (attachmentsContextForAi.isNotBlank()) "$attachmentsContextForAi${request.context}"
                      else request.context
        )

        val isFirstMessage = currentHistory.isEmpty()
        val isNewSession = _conversationHistory.value[sessionId] == null

        // Spec 036 (RF-264): el rowId del turno de usuario se necesita al completar para escribir
        // sus métricas de prompt; por eso la inserción va en un async awaiteable, no en un launch suelto.
        val userTurnDeferred = viewModelScope.async {
            withContext(Dispatchers.IO) {
                conversationDao.insert(
                    ConversationEntity(sessionId = sessionId, noteId = _currentNoteId.value, role = "user", content = userMessage, modelName = currentModelName(), attachmentsJson = filesJson.ifBlank { null })
                )
            }
        }

        _conversationHistory.update { current ->
            val updated = (current[sessionId]?.toMutableList() ?: mutableListOf()).apply {
                add(ConversationTurn("user", userMessage, status = MessageStatus.SENT, modelName = currentModelName(), files = pendingFiles))
            }
            current + (sessionId to updated)
        }

        _pendingAttachments.value = emptyList()

        viewModelScope.launch {
            // El título y el contador esperan al insert diferido (spec 034 T5, RF-264).
            userTurnDeferred.await()
            if (isFirstMessage || isNewSession) {
                val title = userMessage.trim().split(Regex("\\s+")).take(2).joinToString(" ").ifBlank {
                    pendingFiles.firstOrNull()?.name?.take(30) ?: getApplication<Application>().getString(
                        R.string.chat_title_at_time,
                        SimpleDateFormat("dd/MM/yy hh:mm a", Locale.getDefault()).format(Date(System.currentTimeMillis()))
                    )
                }
                _sessionTitle.value = title
                withContext(Dispatchers.IO) {
                    chatSessionDao.updateTitle(sessionId, title)
                    val count = conversationDao.countBySessionId(sessionId)
                    chatSessionDao.updateMetadata(sessionId, System.currentTimeMillis(), count)
                }
            }
        }

        val startTime = System.currentTimeMillis()
        currentJob = viewModelScope.launch {
            if (!ensureOnDeviceReady()) {
                _isProcessing.value = false
                return@launch
            }
            try {
                val esOnDevice = _backend.value == AiBackend.ON_DEVICE
                val activeNames = activeNamesTurno
                val catalog = agentToolCatalog(toolSpecs)
                val gramatica = buildAgentGrammar(activeNames)
                // Solo longitudes: ni el prompt ni el contenido de notas van a logs (spec 051, RNF-248).
                Log.i(TAG_AGENTE, "agent start: onDevice=$esOnDevice tools=${activeNames.size} catalog=${catalog.length} grammar=${gramatica.length}")
                val retrieved = withContext(Dispatchers.Default) {
                    val documentos = _availableNotes.value.filter { it.isDecryptionSuccessful }
                        .map { RetrievalDocument(it.note.id.toString(), "${it.title}\n${it.summary}") }
                    query(buildTfidfIndex(documentos), userPrompt, maxResults = 3)
                }
                val contextoLocal = if (retrieved.isEmpty()) "" else
                    "Relevant notes from this device:\n" +
                        retrieved.joinToString("\n") { "[${it.documentId}] ${it.text}" } + "\n\n"
                var firstToken = true
                val pacer = TokenPacer(performanceProfile.frameBudgetMs)
                val streaming = StringBuilder()
                val publicarToken: (String) -> Unit = { token ->
                    if (firstToken) {
                        _conversationHistory.update { current ->
                            val updated = (current[sessionId]?.toMutableList() ?: mutableListOf()).apply {
                                val idx = indexOfLast { it.role == "user" }
                                if (idx >= 0) set(idx, get(idx).copy(status = MessageStatus.DELIVERED))
                            }
                            current + (sessionId to updated)
                        }
                        firstToken = false
                    }
                    streaming.append(token)
                    if (pacer.shouldPublish()) _streamingText.value = streaming.toString()
                }
                val onDeviceAdapter = if (esOnDevice) OnDeviceAgentAdapter(
                    generate = { texto, tokens ->
                        val flujo = currentService.executeStreaming(
                            enrichedRequest.copy(
                                prompt = texto,
                                context = "$contextoLocal$texto",
                                maxTokens = tokens
                            )
                        )
                        // ensureReady puede haber reconstruido el sampler: la gramática se reaplica
                        // después, ya con el modelo listo y antes de empezar a muestrear.
                        val servicio = aiModelHost.serviceOrNull()
                        if (servicio != null) servicio.setGrammar(gramatica)
                        Log.i(TAG_AGENTE, "grammar reapplied before sampling (${gramatica.length} chars)")
                        flujo
                    },
                    setGrammar = { gbnf ->
                        val servicio = aiModelHost.serviceOrNull()
                        if (servicio != null) servicio.setGrammar(gbnf)
                    },
                    clearGrammar = {
                        val servicio = aiModelHost.serviceOrNull()
                        if (servicio != null) servicio.clearGrammar()
                    },
                    activeNames = activeNames,
                    onToken = publicarToken
                ) else null
                val ollamaAdapter = OllamaAgentAdapter(
                    streamStep = { peticion -> ollamaService.streamAgentStep(peticion) },
                    toolSpecs = toolSpecs,
                    onToken = publicarToken
                )
                val paso: suspend (AgentStepInput) -> AgentOutput = { entrada ->
                    val texto = if (entrada.observation == null) "${entrada.userText}\n\n$contextoLocal"
                                else entrada.userText
                    val enriquecida = entrada.copy(userText = texto)
                    if (esOnDevice) onDeviceAdapter!!.step(enriquecida) else ollamaAdapter.step(enriquecida)
                }
                val turno = AgentLoop().run(
                    AgentStepInput(userPrompt, catalog, onlyFinal = soloRespuesta),
                    step = paso,
                    execute = { llamada ->
                        withContext(Dispatchers.IO) { toolRegistry.execute(llamada.name, llamada.args) }
                    },
                    confirm = { llamada ->
                        _pendingConfirmation.value =
                            AgentConfirmation(llamada.id, llamada.name, confirmationSummary(llamada.args))
                        val espera = CompletableDeferred<Boolean>()
                        pendingDecision = espera
                        espera.await()
                    },
                    onEvent = { evento -> _agentTrace.update { traza -> traza + evento } },
                    isCancelled = { currentJob?.isCancelled == true },
                    datePattern = app.getString(R.string.agent_date_pattern),
                    timeTemplate = app.getString(R.string.agent_time_template),
                    timeOnly = asksForTime(userPrompt) && !asksForDate(userPrompt),
                    dateTimeTemplate = app.getString(R.string.agent_datetime_template),
                    combined = asksForTime(userPrompt) && asksForDate(userPrompt),
                    locale = Locale.getDefault()
                )
                val finalResult = turno.answer.ifBlank {
                    getApplication<Application>().getString(R.string.agent_empty_answer)
                }
                _agentLimited.value = turno.outcome == AgentOutcome.LIMITED
                _pendingConfirmation.value = null
                pendingDecision = null
                onDeviceAdapter?.cleanup()
                _streamingText.value = finalResult

                val elapsed = System.currentTimeMillis() - startTime
                _processingTimeMs.value = elapsed

                // Spec 039 (RF-278): métricas del turno — exactos del trozo `done` (Ollama) o del
                // CSV del motor (on-device). Nada estimado: si falta el dato, falta.
                val onDevice = _backend.value == AiBackend.ON_DEVICE
                val onDeviceService = aiModelHost.serviceOrNull()
                val exactUsage = if (onDevice) onDeviceService?.lastContextUsage?.value
                    else ollamaService.lastContextUsage.value
                // Spec 041: entrada en la KV-cache al abrir el turno; Ollama no la produce (null).
                val cachedTokens = if (onDevice) onDeviceService?.currentPromptEntryPosition() else null
                val userTokens = exactUsage?.promptTokens
                val promptMs = exactUsage?.promptEvalDurationNs?.div(1_000_000L)
                val asstTokens = exactUsage?.evalTokens
                val asstMs = exactUsage?.evalDurationNs?.div(1_000_000L) ?: elapsed
                // Spec 041 (RF-296): la copia en memoria usa el MISMO dato que se persiste —
                // sin métricas completas, el turno no ve cached ni en vivo ni en BD (cancelación/error).
                val persistedCachedTokens = if (userTokens != null && promptMs != null) cachedTokens else null

                _resultText.value = finalResult

                _conversationHistory.update { current ->
                    val updated = (current[sessionId]?.toMutableList() ?: mutableListOf()).apply {
                        // El turno de usuario lleva las métricas del prompt y su propia duración (RF-260).
                        val userIdx = indexOfLast { it.role == "user" }
                        if (userIdx >= 0) {
                            set(userIdx, get(userIdx).copy(
                                promptEvalCount = userTokens,
                                promptEvalDurationMs = promptMs,
                                processingTimeMs = promptMs,
                                promptCachedTokens = persistedCachedTokens
                            ))
                        }
                        add(ConversationTurn(
                            "assistant", finalResult, asstMs, modelName = currentModelName(),
                            status = MessageStatus.COMPLETED,
                            evalCount = asstTokens, evalDurationMs = asstMs,
                            steps = turno.events
                        ))
                    }
                    current + (sessionId to updated)
                }
                viewModelScope.launch {
                    withContext(Dispatchers.IO) {
                        // El insert del turno de usuario ya terminó (el deferred lo lleva); solo
                        // queda escribir sus métricas de prompt en la fila conocida por rowId.
                        val userTurnId = userTurnDeferred.await()
                        // Solo persistimos con métricas completas; si falta alguna, el turno queda sin dato.
                        if (userTokens != null && promptMs != null) {
                            conversationDao.updatePromptCachedMetrics(userTurnId, userTokens, promptMs, persistedCachedTokens)
                        }
                        conversationDao.insert(
                            ConversationEntity(sessionId = sessionId, noteId = _currentNoteId.value, role = "assistant", content = finalResult, processingTimeMs = asstMs, modelName = currentModelName(), evalCount = asstTokens, evalDurationMs = asstMs, agentStepsJson = com.example.data.ai.agent.encodeAgentEvents(turno.events))
                        )
                        val count = conversationDao.countBySessionId(sessionId)
                        chatSessionDao.updateMetadata(sessionId, System.currentTimeMillis(), count)
                    }
                }
                viewModelScope.launch {
                    if (memoryManager != null && memoryManager.shouldSummarize(sessionId)) {
                        val turns = _conversationHistory.value[sessionId] ?: emptyList()
                        val summaryPrompt = memoryManager.buildMemoryPrompt(turns)
                        if (summaryPrompt != null) {
                            try {
                                val summaryRequest = AiRequest(
                                    action = AiAction.SUMMARIZE,
                                    prompt = summaryPrompt,
                                    context = summaryPrompt,
                                    maxTokens = 256
                                )
                                val summary = withContext(Dispatchers.IO) {
                                    currentService.execute(summaryRequest).getOrDefault("")
                                }
                                if (summary.isNotBlank()) {
                                    memoryManager.saveSummary(sessionId, summary)
                                }
                            } catch (_: Exception) {}
                        }
                    }
                }
                _streamingText.value = null
                _isProcessing.value = false
                // El exacto acaba de escribirlo el servicio antes de que el colector volviera (spec 034, RF-250/252).
                refreshContextUsage(justServed = true)
            } catch (e: CancellationException) {
                // El usuario canceló: no es un error y no debe dejar una burbuja roja (RF-444).
                return@launch
            } catch (e: IOException) {
                if (currentJob?.isCancelled == true) return@launch
                addErrorTurn(sessionId, e.message ?: getApplication<android.app.Application>().getString(com.example.R.string.ai_error_connection))
            } catch (e: Throwable) {
                if (currentJob?.isCancelled == true) return@launch
                addErrorTurn(sessionId, e.message ?: getApplication<android.app.Application>().getString(com.example.R.string.ai_error_unexpected))
            }
        }
    }

    private fun addErrorTurn(sessionId: Int, errorMsg: String) {
        _isProcessing.value = false
        _streamingText.value = null
        _processingTimeMs.value = null
        _errorMessage.value = errorMsg
        _conversationHistory.update { current ->
            val updated = (current[sessionId]?.toMutableList() ?: mutableListOf()).apply {
                add(ConversationTurn("assistant", "", status = MessageStatus.ERROR, errorMessage = errorMsg, modelName = currentModelName()))
            }
            current + (sessionId to updated)
        }
    }

    /** Spec 051 (RF-431): el usuario autoriza la escritura pendiente. */
    fun approvePending() = resolverConfirmacion(true)

    fun rejectPending() = resolverConfirmacion(false)

    private fun resolverConfirmacion(aprobado: Boolean) {
        pendingDecision?.complete(aprobado)
        pendingDecision = null
        _pendingConfirmation.value = null
    }

    fun cancelGeneration() {
        resolverConfirmacion(false)
        currentJob?.cancel()
        _isProcessing.value = false
        _streamingText.value = null
        _errorMessage.value = null
        aiModelHost.serviceOrNull()?.clearGrammar()
    }

    fun savePinnedMemory(sessionId: Int, content: String) {
        if (memoryManager == null) return
        viewModelScope.launch {
            memoryManager.savePinnedMemory(sessionId, content)
        }
    }

    fun clearSessionMemories(sessionId: Int) {
        if (memoryManager == null) return
        _activeMemories.value = emptyList()
        viewModelScope.launch {
            memoryManager.clearSessionMemories(sessionId)
        }
    }

    fun exportConversation(context: android.content.Context, sessionId: Int): String? {
        val turns = _conversationHistory.value[sessionId] ?: return null
        if (turns.isEmpty()) return null
        val sb = StringBuilder()
        sb.appendLine("=== ${_sessionTitle.value} ===")
        sb.appendLine(getApplication<Application>().getString(
            R.string.chat_export_header,
            com.example.util.CachedDateFormatters.exportStamp(System.currentTimeMillis())
        ))
        sb.appendLine()
        for (turn in turns) {
            val time = turn.formattedTime
            val role = if (turn.role == "user") getApplication<Application>().getString(R.string.chat_role_you) else getApplication<Application>().getString(R.string.ai)
            val model = turn.modelName?.let { " ($it)" } ?: ""
            val files = if (turn.files.isNotEmpty()) {
                " [" + turn.files.joinToString(", ") { it.name } + "]"
            } else ""
            sb.appendLine("[$role$model$files · $time]")
            sb.appendLine(turn.content)
            sb.appendLine()
        }
        try {
            val fileName = "chat_${_sessionTitle.value.take(30).replace(" ", "_")}_${System.currentTimeMillis()}.txt"
            val file = java.io.File(context.getExternalFilesDir(null), fileName)
            file.parentFile?.mkdirs()
            file.writeText(sb.toString(), java.nio.charset.StandardCharsets.UTF_8)
            return file.absolutePath
        } catch (e: Exception) {
            Log.e("AiViewModel", "Export failed", e)
            return null
        }
    }

    private companion object {
        /** Rebote antes de soltar los pesos: una rotación no debe tirar el modelo. */
        const val BACKGROUND_RELEASE_DELAY_MS = 1_500L
        const val TAG_AGENTE = "AiViewModelAgent"
    }
}

/**
 * Limita a ~1 actualización por frame las emisiones de texto del streaming.
 *
 * El motor puede emitir cientos de tokens por segundo; publicar cada token en un StateFlow
 * provocaba una recomposición de la burbuja por token (texto + markdown) para pintar frames
 * que el panel no llegó a mostrar. Ahora el ritmo lo manda el presupuesto de frame del
 * dispositivo (16 ms a 60 Hz, 8 ms a 120 Hz).
 */
internal class TokenPacer(private val minIntervalMs: Long) {
    private var lastPublishMs = 0L

    fun shouldPublish(): Boolean {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastPublishMs < minIntervalMs) return false
        lastPublishMs = now
        return true
    }
}

/**
 * Sustituto de OnDeviceService mientras el grafo de IA no se ha creado. Evita que una lectura
 * accidental de `currentService` arranque el motor nativo: la creación es responsabilidad
 * exclusiva de AiModelHost.acquire() / AiModelHost.ensureReady().
 */
private object NoModelService : AIService {
    override val isAvailable: Boolean = false

    override suspend fun execute(request: AiRequest): Result<String> =
        Result.failure(IllegalStateException("on-device model not initialised"))

    override suspend fun executeStreaming(request: AiRequest): Flow<String> = flow {
        throw IllegalStateException("on-device model not initialised")
    }
}
