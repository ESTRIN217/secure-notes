package com.example.ui.viewmodel


import android.app.Application
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.local.NoteDatabase
import com.example.data.local.TagDao
import com.example.data.model.Note
import com.example.data.model.SubtreeRules
import com.example.data.model.PageBlockRules
import com.example.data.model.DataBlock
import com.example.data.model.Tag
import com.example.data.model.parseTags
import com.example.data.backup.applyRestoredSettings
import com.example.data.backup.backupSettingsJson
import com.example.data.backup.readBackupSettings
import com.example.data.theme.supportsDynamicColors
import com.example.data.backup.restorableSettings
import com.example.data.model.toJson
import com.example.data.model.sectionFilters

import com.example.data.local.NoteDao
import com.example.data.security.CipherService
import com.example.data.security.EncryptionServiceImpl
import com.example.data.security.SecurePrefsStore
import com.example.data.security.KeyDerivation
import com.example.data.sync.CloudSyncManager
import com.example.data.sync.SyncService
import com.example.data.sync.SyncWorker
import com.example.data.sync.DriveTokenRefresher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.time.Instant
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import com.example.AppConstants
import com.example.PasswordType
import com.example.util.BiometricAuthManager
import com.example.util.BackupAttachmentHelper

import com.example.R
import com.example.data.model.DecryptedNote
import com.example.data.model.NavigationSection
import com.example.data.model.SyncStage
import com.example.data.model.SyncState

class NotesViewModel(
    application: Application,
    private val noteDatabase: NoteDatabase,
    private val cipherService: CipherService = EncryptionServiceImpl(),
    private val syncService: SyncService = com.example.data.sync.GoogleDriveSyncService()
) : AndroidViewModel(application), CloudSyncManager {
    private val noteDao: NoteDao = noteDatabase.noteDao
    private val tagDao: TagDao = noteDatabase.tagDao
    private val sharedPrefs = application.getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE)
    private var pendingRestoreContainer: JSONObject? = null
    private var pendingAttachmentRestoreDir: java.io.File? = null
    private val encryptedPrefs = SecurePrefsStore(application)

    private fun decryptNote(note: Note, password: String?): DecryptedNote {
        if (!note.isEncrypted) return DecryptedNote(note, note.title, note.content, true)
        val pass = password ?: ""
        if (pass.isEmpty()) return DecryptedNote(
            note,
            getApplication<Application>().getString(R.string.note_placeholder_encrypted),
            getApplication<Application>().getString(R.string.note_placeholder_locked),
            false
        )
        val decTitle = cipherService.decrypt(note.title, pass, note.salt, note.iv)
        val decContent = cipherService.decrypt(note.content, pass, note.salt, note.iv)
        return if (decTitle.isFailure || decContent.isFailure) {
            DecryptedNote(
                note,
                getApplication<Application>().getString(R.string.note_placeholder_corrupted),
                getApplication<Application>().getString(R.string.note_placeholder_cannot_decrypt),
                false
            )
        } else {
            DecryptedNote(note, decTitle.getOrDefault(""), decContent.getOrDefault(""), true)
        }
    }

    // Auto update check
    val autoUpdateCheck = MutableStateFlow(sharedPrefs.getBoolean(AppConstants.AUTO_UPDATE_CHECK_KEY, true))

    // Loading state for initial DB load
    val isLoading = MutableStateFlow(true)

    // Password credentials state
    private val hasPasswordInPrefs: Boolean
        get() = encryptedPrefs.contains(AppConstants.MASTER_PASSWORD_HASH_KEY) || sharedPrefs.contains(AppConstants.MASTER_PASSWORD_HASH_KEY)

    override val isPasswordSet = MutableStateFlow(hasPasswordInPrefs)
    val isUnlocked = MutableStateFlow(!hasPasswordInPrefs)
    private val masterPassword = MutableStateFlow<String?>(null)
    val masterPasswordState: StateFlow<String?> = masterPassword.asStateFlow()
    val passwordType = MutableStateFlow(
        try { PasswordType.valueOf(sharedPrefs.getString(AppConstants.PASSWORD_TYPE_KEY, PasswordType.PASSWORD.name) ?: PasswordType.PASSWORD.name) }
        catch (e: Exception) { PasswordType.PASSWORD }
    )
    val isBiometricEnabled = MutableStateFlow(sharedPrefs.getBoolean(AppConstants.BIOMETRIC_ENABLED_KEY, false))
    private val biometricAuthManager = BiometricAuthManager(getApplication())
    override val encryptBackups = MutableStateFlow(sharedPrefs.getBoolean(AppConstants.ENCRYPT_BACKUPS_KEY, hasPasswordInPrefs))

    // Screenshot / Recents (default = blocked)
    val screenshotEnabled = MutableStateFlow(sharedPrefs.getBoolean(AppConstants.SCREENSHOT_ENABLED_KEY, false))

    // Auto-lock
    val autoLockTimeout = MutableStateFlow(
        sharedPrefs.getLong(AppConstants.AUTO_LOCK_TIMEOUT_KEY, AppConstants.AUTO_LOCK_TIMEOUT_DEFAULT)
    )
    private var autoLockJob: Job? = null

    // Rate limiting
    private var failedAttempts = 0
    private var lastFailedAttemptTime = 0L
    val isRateLimited = MutableStateFlow(false)
    val rateLimitRemainingSeconds = MutableStateFlow(0L)
    override val autoBackupEnabled = MutableStateFlow(sharedPrefs.getBoolean(AppConstants.AUTO_BACKUP_ENABLED_KEY, false))
    override val autoBackupInterval = MutableStateFlow(sharedPrefs.getString(AppConstants.AUTO_BACKUP_INTERVAL_KEY, "6h") ?: "6h")
    override val lastBackupSizeCloud = MutableStateFlow(sharedPrefs.getLong(AppConstants.LAST_BACKUP_SIZE_CLOUD_KEY, 0L))
    override val lastBackupSizeLocal = MutableStateFlow(sharedPrefs.getLong(AppConstants.LAST_BACKUP_SIZE_LOCAL_KEY, 0L))

    // Navigation and Filtering state
    val currentSection = MutableStateFlow(NavigationSection.HOME)

    // Search and Tags state
    val searchQuery = MutableStateFlow("")
    val selectedTagFilter = MutableStateFlow<String?>(null)

    // Google Drive state
    override val syncState = MutableStateFlow(
        SyncState(
            isDriveLinked = sharedPrefs.getBoolean(AppConstants.DRIVE_LINKED_KEY, false),
            lastSyncTime = sharedPrefs.getString(AppConstants.LAST_SYNC_TIME_KEY, getApplication<Application>().getString(R.string.label_never)) ?: getApplication<Application>().getString(R.string.label_never)
        )
    )
    val driveAccessToken = MutableStateFlow(encryptedPrefs.getString(AppConstants.DRIVE_ACCESS_TOKEN_KEY, "") ?: "")
    override val driveAccountEmail = MutableStateFlow(encryptedPrefs.getString(AppConstants.DRIVE_ACCOUNT_EMAIL_KEY, null))
    override val driveProfilePictureUri = MutableStateFlow(encryptedPrefs.getString(AppConstants.DRIVE_PROFILE_PICTURE_KEY, null))

    // Data lists from Room
    override val availableTags: StateFlow<List<Tag>>
    override val rawNotes: StateFlow<List<Note>>

    // Main UI Decrypted Notes state
    val notesList: StateFlow<List<DecryptedNote>>
    val searchResults: StateFlow<List<DecryptedNote>>

    init {
        migrateToEncryptedPrefs()
        scheduleAutoLock()

        // Eagerly y no Lazily: la copia de seguridad y la subida a la nube leen `.value` desde
        // pantallas (Ajustes) donde nadie colecciona estos flujos. Con Lazily, `.value` se queda
        // en el emptyList inicial y la copia sale sin notas ni etiquetas.
        availableTags = tagDao.getAllTagsFlow().stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            emptyList()
        )

        rawNotes = noteDao.getAllNotesFlow().stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            emptyList()
        )

        // Mark loading done after first Room emission
        viewModelScope.launch {
            noteDao.getAllNotesFlow().first()
            isLoading.value = false
        }

        // Clean up old trashed notes on startup
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val cutoff = now - TimeUnit.DAYS.toMillis(AppConstants.TRASH_RETENTION_DAYS)
            noteDao.deleteOldTrashedNotes(cutoff)
            com.estrin217.editormarkup.MarkupEditor.fileStore(getApplication()).purgeOldTrashedFiles(now)

            if (getApplication<Application>().getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE)
                    .getBoolean(AppConstants.AUTO_CLEANUP_ENABLED_KEY, false)) {
                kotlinx.coroutines.withContext(Dispatchers.IO) {
                    val (_, items) = com.example.data.storage.StorageAnalyzer.scan(getApplication(), noteDatabase)
                    val orphans = items.filter { it.isOrphan }
                    if (orphans.isNotEmpty()) {
                        com.example.data.storage.StorageAnalyzer.deleteFiles(orphans)
                    }
                }
            }
        }

        // Combine notes processing
        notesList = combine(
            rawNotes,
            masterPassword,
            searchQuery,
            selectedTagFilter,
            currentSection
        ) { notes, password, query, tag, section ->
            val decryptedList = notes.map { decryptNote(it, password) }

            // Filter by search query, tag and section
            decryptedList.filter { decryptedNote ->
                val note = decryptedNote.note
                val sectionFilter = sectionFilters[section] ?: return@filter false
                if (!sectionFilter.matches(note)) return@filter false

                val matchesQuery = query.isEmpty() ||
                        decryptedNote.title.contains(query, ignoreCase = true) ||
                        decryptedNote.content.contains(query, ignoreCase = true)

                val matchesTag = tag == null || decryptedNote.note.parseTags().contains(tag)

                matchesQuery && matchesTag
            }
        }.flowOn(Dispatchers.IO).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        searchResults = combine(
            rawNotes,
            masterPassword
        ) { notes, password ->
            notes.map { decryptNote(it, password) }.filter { decryptedNote ->
                !decryptedNote.note.isDeleted
            }
        }.flowOn(Dispatchers.IO).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        // Seed default tags if empty
        viewModelScope.launch {
            tagDao.getAllTagsFlow().collect { tags ->
                if (tags.isEmpty()) {
                    tagDao.insertTag(Tag(getApplication<Application>().getString(R.string.tag_default_work), "#42A5F5"))
                    tagDao.insertTag(Tag(getApplication<Application>().getString(R.string.tag_default_personal), "#66BB6A"))
                    tagDao.insertTag(Tag(getApplication<Application>().getString(R.string.tag_default_private), "#EC407A"))
                }
            }
        }

        // Seed default notes if empty
        viewModelScope.launch {
            try {
                val notes = noteDao.getAllNotesFlow().first()
                if (notes.isEmpty()) {
                    val welcomeTitle = getApplication<Application>().getString(com.example.R.string.welcome_note_title)
                    val welcomeContent = getApplication<Application>().getString(com.example.R.string.welcome_note_content)
                    val welcomeNote = Note(
                        id = 0,
                        title = welcomeTitle,
                        content = welcomeContent,
                        isEncrypted = false,
                        salt = "",
                        iv = "",
                        tagsJson = "[\"Personal\"]",
                        lastModified = System.currentTimeMillis()
                    )
                    noteDao.insertNote(welcomeNote)

                    val workoutTitle = getApplication<Application>().getString(com.example.R.string.workout_note_title)
                    val workoutContent = getApplication<Application>().getString(com.example.R.string.workout_note_content)
                    val workoutNote = Note(
                        id = 0,
                        title = workoutTitle,
                        content = workoutContent,
                        isEncrypted = false,
                        salt = "",
                        iv = "",
                        tagsJson = "[\"Personal\"]",
                        lastModified = System.currentTimeMillis()
                    )
                    noteDao.insertNote(workoutNote)
                }
            } catch (e: Exception) {
                Log.e("NotesViewModel", "operation failed", e)
            }
        }
    }

    private fun setBooleanPref(flow: MutableStateFlow<Boolean>, key: String, value: Boolean) {
        flow.value = value
        sharedPrefs.edit().putBoolean(key, value).apply()
    }

    private fun setStringPref(flow: MutableStateFlow<String>, key: String, value: String) {
        flow.value = value
        sharedPrefs.edit().putString(key, value).apply()
    }

    private fun setLongPref(flow: MutableStateFlow<Long>, key: String, value: Long) {
        flow.value = value
        sharedPrefs.edit().putLong(key, value).apply()
    }

    // Signal emitted when a note is modified from a sub-screen (DrawingCanvas, etc.)
    // NoteEditorScreen observes this to reload its state with fresh data.
    private val _noteExternallyUpdated = MutableSharedFlow<Int>(extraBufferCapacity = 8)
    val noteExternallyUpdated: SharedFlow<Int> = _noteExternallyUpdated.asSharedFlow()

    fun notifyNoteExternallyUpdated(noteId: Int) {
        _noteExternallyUpdated.tryEmit(noteId)
    }

    // Set by NoteEditorScreen before navigating to DrawingCanvas (new drawing) so the
    // drawing block is inserted back at the block the user was editing. Null = no pending.
    var pendingDrawingInsertIndex: Int? = null

    fun setMasterPassword(password: String) {
        val salt = cipherService.generateSalt()
        val iv = cipherService.generateIv()
        val validationResult = cipherService.encrypt("VALID", password, salt, iv)
        if (validationResult.isFailure) {
            Log.e("NotesViewModel", "setMasterPassword: encryption failed", validationResult.exceptionOrNull())
            return
        }
        val validationHash = validationResult.getOrDefault("")

        encryptedPrefs.putString(AppConstants.MASTER_PASSWORD_HASH_KEY, validationHash)
        encryptedPrefs.putString(AppConstants.MASTER_PASSWORD_SALT_KEY, salt)
        encryptedPrefs.putString(AppConstants.MASTER_PASSWORD_IV_KEY, iv)

        masterPassword.value = password
        isPasswordSet.value = true
        isUnlocked.value = true
        if (encryptBackups.value) cacheMasterPassword()
        setBiometricEnabled(false)
    }

    fun unlockApp(password: String): Boolean {
        if (isRateLimited.value) return false

        val hash = encryptedPrefs.getString(AppConstants.MASTER_PASSWORD_HASH_KEY, "") ?: ""
        val salt = encryptedPrefs.getString(AppConstants.MASTER_PASSWORD_SALT_KEY, "") ?: ""
        val iv = encryptedPrefs.getString(AppConstants.MASTER_PASSWORD_IV_KEY, "") ?: ""

        val result = cipherService.decrypt(hash, password, salt, iv).getOrDefault("")
        if (result == "VALID") {
            failedAttempts = 0
            isRateLimited.value = false
            rateLimitRemainingSeconds.value = 0L
            masterPassword.value = password
            isUnlocked.value = true
            resetAutoLockTimer()
            if (encryptBackups.value) cacheMasterPassword()
            return true
        }
        failedAttempts++
        lastFailedAttemptTime = System.currentTimeMillis()
        applyRateLimit()
        return false
    }

    fun lockApp() {
        if (isPasswordSet.value) {
            masterPassword.value = null
            isUnlocked.value = false
            clearCachedPassword()
            KeyDerivation.clearCache()
            autoLockJob?.cancel()
            autoLockJob = null
        }
    }

    private fun applyRateLimit() {
        val delays = listOf(1L, 2L, 4L, 8L, 15L, 30L)
        val index = (failedAttempts - 1).coerceAtMost(delays.size - 1)
        val delaySeconds = delays[index]
        isRateLimited.value = true
        rateLimitRemainingSeconds.value = delaySeconds
        viewModelScope.launch {
            for (remaining in delaySeconds downTo 0) {
                rateLimitRemainingSeconds.value = remaining
                delay(1000L)
            }
            isRateLimited.value = false
        }
    }

    fun deletePassword() {
        encryptedPrefs.remove(AppConstants.MASTER_PASSWORD_HASH_KEY)
        encryptedPrefs.remove(AppConstants.MASTER_PASSWORD_SALT_KEY)
        encryptedPrefs.remove(AppConstants.MASTER_PASSWORD_IV_KEY)
        setBiometricEnabled(false)
        
        // Convert all currently encrypted notes back to plain text if unlocked,
        // or just clean up master pass
        viewModelScope.launch(Dispatchers.IO) {
            val password = masterPassword.value ?: ""
            if (password.isNotEmpty()) {
                rawNotes.value.forEach { note ->
                    if (note.isEncrypted) {
                        val decTitle = cipherService.decrypt(note.title, password, note.salt, note.iv).getOrDefault("")
                        val decContent = cipherService.decrypt(note.content, password, note.salt, note.iv).getOrDefault("")
                        if (decTitle.isNotEmpty() || decContent.isNotEmpty()) {
                            noteDao.updateNote(
                                note.copy(
                                    title = decTitle,
                                    content = decContent,
                                    isEncrypted = false,
                                    salt = "",
                                    iv = ""
                                )
                            )
                        }
                    }
                }
            }
            masterPassword.value = null
            isPasswordSet.value = false
            isUnlocked.value = true
            clearCachedPassword()
        }
    }

    // ── Migration from insecure SharedPrefs to EncryptedSharedPrefs ──
    private fun migrateToEncryptedPrefs() {
        if (sharedPrefs.getBoolean(AppConstants.MIGRATED_ENCRYPTED_PREFS, false)) return

        val keys = listOf(
            AppConstants.MASTER_PASSWORD_HASH_KEY,
            AppConstants.MASTER_PASSWORD_SALT_KEY,
            AppConstants.MASTER_PASSWORD_IV_KEY,
            AppConstants.BIOMETRIC_ENCRYPTED_PASSWORD_KEY,
            AppConstants.BIOMETRIC_IV_KEY
        )
        var migrated = false
        keys.forEach { key ->
            sharedPrefs.getString(key, null)?.let { value ->
                encryptedPrefs.putString(key, value)
                sharedPrefs.edit().remove(key).apply()
                migrated = true
            }
        }
        if (migrated) {
            sharedPrefs.edit().putBoolean(AppConstants.MIGRATED_ENCRYPTED_PREFS, true).apply()
            // Refresh state that depends on password presence
            isPasswordSet.value = hasPasswordInPrefs
            isUnlocked.value = !hasPasswordInPrefs
        }
    }

    // ── Auto-lock ──
    fun setAutoLockTimeout(minutes: Long) {
        setLongPref(autoLockTimeout, AppConstants.AUTO_LOCK_TIMEOUT_KEY, minutes)
        if (isUnlocked.value) resetAutoLockTimer()
    }

    fun resetAutoLockTimer() {
        autoLockJob?.cancel()
        val timeoutMinutes = autoLockTimeout.value
        if (timeoutMinutes < 0 || !isPasswordSet.value) return
        if (timeoutMinutes == 0L) return
        autoLockJob = viewModelScope.launch {
            delay(timeoutMinutes * 60 * 1000L)
            if (isUnlocked.value && isPasswordSet.value) {
                lockApp()
            }
        }
    }

    private fun scheduleAutoLock() {
        if (isUnlocked.value) resetAutoLockTimer()
    }

    fun onAppBackgrounded() {
        if (autoLockTimeout.value == -1L && isPasswordSet.value && isUnlocked.value) {
            lockApp()
        }
    }

    fun setPasswordType(type: PasswordType) {
        passwordType.value = type
        sharedPrefs.edit().putString(AppConstants.PASSWORD_TYPE_KEY, type.name).apply()
    }

    fun setScreenshotEnabled(enabled: Boolean) {
        setBooleanPref(screenshotEnabled, AppConstants.SCREENSHOT_ENABLED_KEY, enabled)
    }

    fun setBiometricEnabled(enabled: Boolean) {
        setBooleanPref(isBiometricEnabled, AppConstants.BIOMETRIC_ENABLED_KEY, enabled)
        if (!enabled) {
            biometricAuthManager.deleteKey(AppConstants.BIOMETRIC_KEY_ALIAS)
            encryptedPrefs.remove(AppConstants.BIOMETRIC_ENCRYPTED_PASSWORD_KEY)
            encryptedPrefs.remove(AppConstants.BIOMETRIC_IV_KEY)
        }
    }

    override fun setEncryptBackups(enabled: Boolean) {
        setBooleanPref(encryptBackups, AppConstants.ENCRYPT_BACKUPS_KEY, enabled)
        if (enabled) cacheMasterPassword() else clearCachedPassword()
    }

    override fun setAutoBackupEnabled(enabled: Boolean) {
        setBooleanPref(autoBackupEnabled, AppConstants.AUTO_BACKUP_ENABLED_KEY, enabled)
        if (enabled && syncState.value.isDriveLinked) schedulePeriodicSync() else cancelPeriodicSync()
    }

    override fun setAutoBackupInterval(interval: String) {
        setStringPref(autoBackupInterval, AppConstants.AUTO_BACKUP_INTERVAL_KEY, interval)
        if (autoBackupEnabled.value && syncState.value.isDriveLinked) {
            cancelPeriodicSync()
            schedulePeriodicSync()
        }
    }

    override fun clearCachedPassword() {
        encryptedPrefs.remove(AppConstants.CACHED_MASTER_PASSWORD_KEY)
    }

    private fun cacheMasterPassword() {
        val pass = masterPassword.value
        if (!pass.isNullOrEmpty()) {
            encryptedPrefs.putString(AppConstants.CACHED_MASTER_PASSWORD_KEY, pass)
        }
    }

    fun saveBiometricEncryptedPassword(cipher: javax.crypto.Cipher) {
        val password = masterPassword.value ?: return
        try {
            val encrypted = cipher.doFinal(password.toByteArray(Charsets.UTF_8))
            val iv = cipher.iv
            encryptedPrefs.putString(AppConstants.BIOMETRIC_ENCRYPTED_PASSWORD_KEY, android.util.Base64.encodeToString(encrypted, android.util.Base64.NO_WRAP))
            encryptedPrefs.putString(AppConstants.BIOMETRIC_IV_KEY, android.util.Base64.encodeToString(iv, android.util.Base64.NO_WRAP))
        } catch (e: Exception) {
            android.util.Log.e("NotesViewModel", "saveBiometricEncryptedPassword failed", e)
        }
    }

    fun unlockWithBiometricCipher(cipher: javax.crypto.Cipher): Boolean {
        return try {
            val encB64 = encryptedPrefs.getString(AppConstants.BIOMETRIC_ENCRYPTED_PASSWORD_KEY, "") ?: ""
            val ivB64 = encryptedPrefs.getString(AppConstants.BIOMETRIC_IV_KEY, "") ?: ""
            if (encB64.isEmpty() || ivB64.isEmpty()) return false
            val encrypted = android.util.Base64.decode(encB64, android.util.Base64.NO_WRAP)
            val decrypted = cipher.doFinal(encrypted)
            val password = String(decrypted, Charsets.UTF_8)
            unlockApp(password)
        } catch (e: Exception) {
            android.util.Log.e("NotesViewModel", "unlockWithBiometricCipher failed", e)
            false
        }
    }

    fun getBiometricIv(): String {
        return encryptedPrefs.getString(AppConstants.BIOMETRIC_IV_KEY, "") ?: ""
    }

    fun changePassword(oldPassword: String, newPassword: String): Boolean {
        if (!unlockApp(oldPassword)) return false
        viewModelScope.launch(Dispatchers.IO) {
            try {
                rawNotes.value.forEach { note ->
                    if (note.isEncrypted) {
                        val decTitle = cipherService.decrypt(note.title, oldPassword, note.salt, note.iv)
                            .getOrDefault("")
                        val decContent = cipherService.decrypt(note.content, oldPassword, note.salt, note.iv)
                            .getOrDefault("")
                        val newSalt = cipherService.generateSalt()
                        val newIv = cipherService.generateIv()
                        cipherService.encrypt(decTitle, newPassword, newSalt, newIv)
                            .getOrDefault("")
                            .takeIf { it.isNotEmpty() }
                            ?.let { encTitle ->
                                cipherService.encrypt(decContent, newPassword, newSalt, newIv)
                                    .getOrDefault("")
                                    .takeIf { it.isNotEmpty() }
                                    ?.let { encContent ->
                                        noteDao.updateNote(note.copy(
                                            title = encTitle,
                                            content = encContent,
                                            salt = newSalt,
                                            iv = newIv
                                        ))
                                    }
                            }
                    }
                }
                val salt = cipherService.generateSalt()
                val iv = cipherService.generateIv()
                cipherService.encrypt("VALID", newPassword, salt, iv)
                    .getOrDefault("")
                    .takeIf { it.isNotEmpty() }
                    ?.let { validationHash ->
                        encryptedPrefs.putString(AppConstants.MASTER_PASSWORD_HASH_KEY, validationHash)
                        encryptedPrefs.putString(AppConstants.MASTER_PASSWORD_SALT_KEY, salt)
                        encryptedPrefs.putString(AppConstants.MASTER_PASSWORD_IV_KEY, iv)
                    }
                masterPassword.value = newPassword
                if (isBiometricEnabled.value && biometricAuthManager.hasKey(AppConstants.BIOMETRIC_KEY_ALIAS)) {
                    val cipher = biometricAuthManager.getEncryptCipher(AppConstants.BIOMETRIC_KEY_ALIAS)
                    saveBiometricEncryptedPassword(cipher)
                }
            } catch (e: Exception) {
                android.util.Log.e("NotesViewModel", "changePassword failed", e)
            }
        }
        return true
    }

    override fun saveNote(
        id: Int,
        title: String,
        content: String,
        isEncrypted: Boolean,
        tagsList: List<String>,
        backgroundColor: Int?,
        backgroundImagePath: String?,
        isPinned: Boolean,
        isFavorite: Boolean,
        isArchived: Boolean,
        categoryId: String?,
        isDeleted: Boolean,
        deletedAt: Long,
        lastModified: Long,
        salt: String,
        iv: String
    ) {
        viewModelScope.launch {
            saveNoteAndGetId(id, title, content, isEncrypted, tagsList, backgroundColor, backgroundImagePath, isPinned, isFavorite, isArchived, categoryId, isDeleted, deletedAt, lastModified, salt, iv)
        }
    }

    /**
     * Restaura filas crudas de una copia: se escriben tal cual (mismo id, mismo ciphertext,
     * mismas `salt`/`iv`) y se refrescan los widgets una sola vez al final.
     */
    override suspend fun restoreRawNotes(notes: List<Note>) = withContext(Dispatchers.IO) {
        notes.forEach { noteDao.insertNote(it) }
        refreshHomeWidgets()
    }

    /**
     * Crea una nota nueva a partir del Markdown del editor de código (spec 013, RF-78).
     *
     * Delega en [saveNoteAndGetId] y **no toca `noteDao`** (RNF-33). Que sea por aquí y no por el
     * DAO tiene una razón concreta: `saveNoteAndGetId` copia los adjuntos, actualiza `lastModified` y
     * refresca los widgets. Escribir en el DAO saltándose eso deja la nota nueva sin aparecer en el
     * widget hasta reiniciar la app.
     *
     * El título sale del nombre del archivo sin directorios ni extensión. **Siempre crea una nota
     * nueva**, aunque exista otra con el mismo título: sobrescribir una que el usuario no sabía que
     * existía es peor que un duplicado visible (caso límite 3).
     *
     * El Markdown vacío crea la nota igualmente, con el bloque vacío: el usuario la pidió
     * (caso límite 2).
     */
    /**
     * Ejecuta un bloque en el ámbito del ViewModel.
     *
     * Existe para que quien recibe el sobre de traspaso no tenga que crear un `scope` propio: el del
     * ViewModel sobrevive a la rotación y se limpia con él.
     */
    fun launchInViewModelScope(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    suspend fun createNoteFromMarkdown(fileName: String, markdown: String): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                saveNoteAndGetId(
                    id = 0,
                    title = com.example.util.FileImporter.noteTitleFrom(fileName),
                    content = com.example.util.FileImporter.markdownToBlockContent(markdown),
                    isEncrypted = false,
                    tagsList = emptyList()
                )
            }
        }

    suspend fun saveNoteAndGetId(
        id: Int,
        title: String,
        content: String,
        isEncrypted: Boolean,
        tagsList: List<String>,
        backgroundColor: Int? = null,
        backgroundImagePath: String? = null,
        isPinned: Boolean = false,
        isFavorite: Boolean = false,
        isArchived: Boolean = false,
        categoryId: String? = null,
        isDeleted: Boolean = false,
        deletedAt: Long = 0,
        lastModified: Long = System.currentTimeMillis(),
        salt: String = "",
        iv: String = "",
        parentId: Int? = null,
        sortOrder: Int = 0
    ): Int = withContext(Dispatchers.IO) {
        try {
            // Copy content:// URIs to local storage
            val finalContent = run {
                val context = getApplication<Application>().applicationContext
                val nextId = if (id != 0) id else (rawNotes.value.maxOfOrNull { it.id } ?: 0) + 1
                var updatedContent = content
                var updatedBgPath = backgroundImagePath
                if (updatedContent.contains("content://")) {
                    updatedContent = com.example.util.BackupAttachmentHelper.copyUrisToLocalStorage(updatedContent, nextId, context)
                }
                if (updatedBgPath?.startsWith("content://") == true) {
                    val bgMap = com.example.util.BackupAttachmentHelper.collectAndCopyAttachments("", updatedBgPath, context, java.io.File(context.cacheDir, "tmp_attachments").also { it.mkdirs() })
                    bgMap[updatedBgPath]?.let { relPath ->
                        updatedBgPath = java.io.File(context.filesDir, relPath).absolutePath
                    }
                }
                updatedContent
            }

            val effectiveSalt = if (salt.isNotEmpty()) salt else if (isEncrypted) cipherService.generateSalt() else ""
            val effectiveIv = if (iv.isNotEmpty()) iv else if (isEncrypted) cipherService.generateIv() else ""

            val pass = if (isEncrypted) masterPassword.value ?: "" else ""
            val storedTitle = if (isEncrypted) cipherService.encrypt(title, pass, effectiveSalt, effectiveIv).getOrDefault("") else title
            val storedContent = if (isEncrypted) cipherService.encrypt(finalContent, pass, effectiveSalt, effectiveIv).getOrDefault("") else finalContent

            val tagsJson = JSONArray(tagsList).toString()

            val existing = if (id != 0) {
                noteDao.getAllNotesFlow().first().find { it.id == id }
            } else null

            val note = Note(
                id = if (id != 0) id else 0,
                title = storedTitle,
                content = storedContent,
                isEncrypted = isEncrypted,
                salt = effectiveSalt,
                iv = effectiveIv,
                tagsJson = tagsJson,
                lastModified = lastModified,
                isArchived = isArchived,
                isFavorite = isFavorite,
                isPinned = isPinned,
                isDeleted = if (id != 0) existing?.isDeleted ?: isDeleted else isDeleted,
                deletedAt = if (id != 0) (existing?.deletedAt ?: deletedAt) else deletedAt,
                backgroundColor = backgroundColor,
                backgroundImagePath = backgroundImagePath ?: existing?.backgroundImagePath,
                categoryId = categoryId ?: existing?.categoryId,
                parentId = if (id != 0) existing?.parentId ?: parentId else parentId,
                sortOrder = if (id != 0) existing?.sortOrder ?: sortOrder else sortOrder
            )

            val result = if (id == 0) {
                noteDao.insertNote(note).toInt()
            } else {
                noteDao.updateNote(note)
                id
            }
            refreshHomeWidgets()
            result
        } catch (e: Exception) {
            Log.e("NotesViewModel", "saveNoteAndGetId failed", e)
            id
        }
    }

    private suspend fun refreshHomeWidgets() {
        runCatching {
            com.example.widget.WidgetUpdater.updateAll(getApplication<Application>().applicationContext)
        }.onFailure { Log.e("NotesViewModel", "widget refresh failed", it) }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            noteDao.deleteNote(note)
        }
    }

    /**
     * Borrado definitivo por id (spec 032): lo usa el editor al salir de una nota nueva vacía cuya
     * fila creó esta sesión. Es definitivo, no papelera —la fila nunca tuvo contenido (RNF-137)—.
     */
    fun deleteNoteById(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                noteDao.getNoteById(id)?.let { noteDao.deleteNote(it) }
                refreshHomeWidgets()
            } catch (e: Exception) {
                Log.e("NotesViewModel", "deleteNoteById failed", e)
            }
        }
    }

    suspend fun getAncestors(noteId: Int): List<Note> = withContext(Dispatchers.IO) {
        val notes = noteDao.getAllNotes()
        SubtreeRules.ancestors(noteId, notes)
    }

    suspend fun getDescendants(noteId: Int): List<Note> = withContext(Dispatchers.IO) {
        val notes = noteDao.getAllNotes()
        SubtreeRules.descendants(noteId, notes)
    }

    suspend fun duplicateSubtree(noteId: Int): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val all = noteDao.getAllNotes()
            val preorder = SubtreeRules.descendants(noteId, all)
            if (preorder.isEmpty()) return@withContext Result.failure(NoSuchElementException("Note not found"))
            val oldToNew = mutableMapOf<Int, Int>()
            var newRootId = 0
            preorder.forEach { original ->
                val blocks = if (original.isEncrypted) emptyList() else DataBlock.deserialize(original.content).orEmpty()
                val parentNewId = original.parentId?.let { oldToNew[it] }
                val clone = original.copy(
                    id = 0,
                    parentId = if (original.id == noteId) original.parentId else parentNewId,
                    isDeleted = false,
                    deletedAt = 0,
                    lastModified = System.currentTimeMillis()
                )
                val newId = noteDao.insertNote(clone).toInt()
                oldToNew[original.id] = newId
                if (original.id == noteId) newRootId = newId
                if (!original.isEncrypted && blocks.isNotEmpty()) {
                    val rewritten = PageBlockRules.rewriteCloneReferences(blocks, oldToNew)
                    noteDao.updateNote(clone.copy(id = newId, content = DataBlock.serialize(rewritten)))
                }
            }
            Result.success(newRootId)
        } catch (e: Exception) {
            Log.e("NotesViewModel", "duplicateSubtree failed", e)
            Result.failure(e)
        }
    }

    suspend fun moveNote(noteId: Int, newParentId: Int?): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val notes = noteDao.getAllNotes()
            if (!SubtreeRules.canMove(noteId, newParentId, notes)) {
                return@withContext Result.failure(IllegalArgumentException("Invalid subpage move"))
            }
            val note = noteDao.getNoteById(noteId) ?: return@withContext Result.failure(NoSuchElementException("Note not found"))
            val siblings = noteDao.getChildren(newParentId)
            val nextOrder = siblings.filter { it.id != noteId }.maxOfOrNull { it.sortOrder }?.plus(1) ?: 0
            noteDao.updateNote(note.copy(parentId = newParentId, sortOrder = nextOrder, lastModified = System.currentTimeMillis()))
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("NotesViewModel", "moveNote failed", e)
            Result.failure(e)
        }
    }

    fun toggleFavorite(note: Note) {
        viewModelScope.launch {
            noteDao.updateNote(note.copy(isFavorite = !note.isFavorite, lastModified = System.currentTimeMillis()))
        }
    }

    fun batchTogglePin(noteIds: Set<Int>) {
        viewModelScope.launch {
            try {
                val allNotes = noteDao.getAllNotesFlow().first()
                val selected = allNotes.filter { it.id in noteIds }
                val hasUnpinned = selected.any { !it.isPinned }
                selected.forEach { note ->
                    noteDao.updateNote(note.copy(isPinned = hasUnpinned, lastModified = System.currentTimeMillis()))
                }
            } catch (e: Exception) {
                Log.e("NotesViewModel", "operation failed", e)
            }
        }
    }

    fun batchToggleFavorite(noteIds: Set<Int>) {
        viewModelScope.launch {
            try {
                val allNotes = noteDao.getAllNotesFlow().first()
                val selected = allNotes.filter { it.id in noteIds }
                val hasUnfav = selected.any { !it.isFavorite }
                selected.forEach { note ->
                    noteDao.updateNote(note.copy(isFavorite = hasUnfav, lastModified = System.currentTimeMillis()))
                }
            } catch (e: Exception) {
                Log.e("NotesViewModel", "operation failed", e)
            }
        }
    }

    fun batchToggleArchive(noteIds: Set<Int>) {
        viewModelScope.launch {
            try {
                val allNotes = noteDao.getAllNotesFlow().first()
                val selected = allNotes.filter { it.id in noteIds }
                val hasUnarchived = selected.any { !it.isArchived }
                selected.forEach { note ->
                    noteDao.updateNote(note.copy(isArchived = hasUnarchived, lastModified = System.currentTimeMillis()))
                }
            } catch (e: Exception) {
                Log.e("NotesViewModel", "operation failed", e)
            }
        }
    }

    fun batchUpdateTags(noteIds: Set<Int>, tagNames: List<String>) {
        viewModelScope.launch {
            try {
                val allNotes = noteDao.getAllNotesFlow().first()
                val selected = allNotes.filter { it.id in noteIds }
                val allAvailTags = availableTags.value.map { it.name }
                selected.forEach { note ->
                    val existingTags = mutableListOf<String>()
                    existingTags.addAll(note.parseTags())

                    allAvailTags.forEach { availTag ->
                        if (availTag in tagNames) {
                            if (availTag !in existingTags) {
                                existingTags.add(availTag)
                            }
                        } else {
                            existingTags.remove(availTag)
                        }
                    }

                    val updatedTagsJson = JSONArray(existingTags).toString()
                    noteDao.updateNote(note.copy(tagsJson = updatedTagsJson, lastModified = System.currentTimeMillis()))
                }
            } catch (e: Exception) {
                Log.e("NotesViewModel", "operation failed", e)
            }
        }
    }

    fun toggleArchive(note: Note) {
        viewModelScope.launch {
            noteDao.updateNote(note.copy(isArchived = !note.isArchived, lastModified = System.currentTimeMillis()))
        }
    }

    fun moveToTrash(note: Note) {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val all = noteDao.getAllNotes()
            SubtreeRules.descendants(note.id, all).forEach { item ->
                noteDao.updateNote(item.copy(isDeleted = true, deletedAt = now, lastModified = now))
            }
        }
    }

    fun restoreFromTrash(note: Note) {
        viewModelScope.launch(Dispatchers.IO) {
            val all = noteDao.getAllNotes()
            val subtree = SubtreeRules.descendants(note.id, all)
            subtree.forEach { item ->
                val parent = item.parentId?.let { parentId -> all.firstOrNull { it.id == parentId } }
                val parentId = SubtreeRules.restoreParentId(item.parentId, parent?.isDeleted == true)
                noteDao.updateNote(item.copy(isDeleted = false, parentId = parentId, lastModified = System.currentTimeMillis()))
            }
        }
    }

    fun deletePermanently(note: Note) {
        viewModelScope.launch(Dispatchers.IO) {
            val all = noteDao.getAllNotes()
            val children = all.filter { it.parentId == note.id }
            children.forEach { noteDao.updateNote(it.copy(parentId = null)) }
            noteDao.deleteNote(note)
        }
    }

    override fun createTag(name: String, colorHex: String) {
        viewModelScope.launch {
            val existing = tagDao.getAllTagsFlow().first()
            if (!existing.any { it.name == name }) {
                tagDao.insertTag(Tag(name, colorHex))
            }
        }
    }

    fun deleteTag(tag: Tag) {
        viewModelScope.launch {
            tagDao.deleteTag(tag)
            try {
                val allNotes = noteDao.getAllNotesFlow().first()
                allNotes.forEach { note ->
                    val filtered = note.parseTags().filter { it != tag.name }
                    if (filtered.size != note.parseTags().size) {
                        noteDao.updateNote(note.copy(tagsJson = JSONArray(filtered).toString(), lastModified = System.currentTimeMillis()))
                    }
                }
            } catch (e: Exception) {
                Log.e("NotesViewModel", "operation failed", e)
            }
            if (selectedTagFilter.value == tag.name) {
                selectedTagFilter.value = null
            }
        }
    }

    fun updateTag(oldTag: Tag, newName: String, newColorHex: String) {
        viewModelScope.launch {
            if (oldTag.name == newName) {
                tagDao.insertTag(Tag(newName, newColorHex))
            } else {
                tagDao.insertTag(Tag(newName, newColorHex))
                tagDao.deleteTag(oldTag)
                try {
                    val allNotes = noteDao.getAllNotesFlow().first()
                    allNotes.forEach { note ->
                        val updated = note.parseTags().map { if (it == oldTag.name) newName else it }
                        if (updated != note.parseTags()) {
                            noteDao.updateNote(note.copy(tagsJson = JSONArray(updated).toString(), lastModified = System.currentTimeMillis()))
                        }
                    }
                } catch (e: Exception) {
                    Log.e("NotesViewModel", "operation failed", e)
                }
                if (selectedTagFilter.value == oldTag.name) {
                    selectedTagFilter.value = newName
                }
            }
        }
    }

    // Periodic background sync
    private fun schedulePeriodicSync() {
        if (!com.example.BuildConfig.HAS_GOOGLE_DRIVE) return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val hours = when (autoBackupInterval.value) {
            "6h" -> 6L
            "12h" -> 12L
            "24h" -> 24L
            "weekly" -> 168L
            else -> 6L
        }
        val syncRequest = PeriodicWorkRequestBuilder<SyncWorker>(hours, java.util.concurrent.TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(getApplication())
            .enqueueUniquePeriodicWork(
                "secure_notes_cloud_sync",
                ExistingPeriodicWorkPolicy.UPDATE,
                syncRequest
            )
    }

    private fun cancelPeriodicSync() {
        WorkManager.getInstance(getApplication())
            .cancelUniqueWork("secure_notes_cloud_sync")
    }

    // Google Drive Integration
    override fun linkGoogleDrive(token: String, accountEmail: String, pictureUri: String) {
        val uri = pictureUri.ifEmpty { "https://www.google.com/s2/photos/profile/$accountEmail" }
        encryptedPrefs.putString(AppConstants.DRIVE_ACCESS_TOKEN_KEY, token)
        encryptedPrefs.putString(AppConstants.DRIVE_ACCOUNT_EMAIL_KEY, accountEmail)
        encryptedPrefs.putString(AppConstants.DRIVE_PROFILE_PICTURE_KEY, uri)
        sharedPrefs.edit()
            .putBoolean(AppConstants.DRIVE_LINKED_KEY, true)
            .apply()
        
        syncState.update { it.copy(isDriveLinked = true, syncStatusMessage = getApplication<Application>().getString(R.string.toast_drive_connected)) }
        driveAccessToken.value = token
        driveAccountEmail.value = accountEmail
        driveProfilePictureUri.value = uri
        if (autoBackupEnabled.value) schedulePeriodicSync()
    }

    override fun unlinkGoogleDrive() {
        encryptedPrefs.remove(AppConstants.DRIVE_ACCESS_TOKEN_KEY)
        encryptedPrefs.remove(AppConstants.DRIVE_ACCOUNT_EMAIL_KEY)
        encryptedPrefs.remove(AppConstants.DRIVE_PROFILE_PICTURE_KEY)
        sharedPrefs.edit()
            .putBoolean(AppConstants.DRIVE_LINKED_KEY, false)
            .apply()
        
        syncState.update { it.copy(isDriveLinked = false, syncStatusMessage = getApplication<Application>().getString(R.string.toast_drive_disconnected)) }
        driveAccessToken.value = ""
        driveAccountEmail.value = null
        driveProfilePictureUri.value = null
        cancelPeriodicSync()
    }

    override fun checkForCloudBackup(onResult: (Long?) -> Unit) {
        viewModelScope.launch {
            var token = driveAccessToken.value
            if (token.isEmpty()) {
                val newToken = refreshAccessToken()
                if (newToken == null) {
                    onResult(null)
                    return@launch
                }
                token = newToken
                driveAccessToken.value = newToken
                encryptedPrefs.putString(AppConstants.DRIVE_ACCESS_TOKEN_KEY, newToken)
            }
            val fileInfo = syncService.searchBackupFile(token).getOrNull()
                ?: refreshAccessToken()?.let { newToken ->
                    driveAccessToken.value = newToken
                    encryptedPrefs.putString(AppConstants.DRIVE_ACCESS_TOKEN_KEY, newToken)
                    syncService.searchBackupFile(newToken).getOrNull()
                }
            onResult(fileInfo?.modifiedTime)
        }
    }

    override fun getLocalBackupTime(): Long =
        sharedPrefs.getLong(AppConstants.LAST_LOCAL_BACKUP_TIME_KEY, 0L)

    private suspend fun refreshAccessToken(): String? {
        val email = encryptedPrefs.getString(AppConstants.DRIVE_ACCOUNT_EMAIL_KEY, null) ?: return null
        return DriveTokenRefresher.refresh(getApplication<Application>(), email)
    }

    private suspend fun performSyncWithTokenBytes(currentToken: String, data: ByteArray): Boolean {
        val existingFileId = syncService.searchBackupFile(currentToken).getOrNull()?.id
        return if (existingFileId != null) {
            syncService.uploadFileBytes(currentToken, existingFileId, data).getOrDefault(false)
        } else {
            val createdFileId = syncService.createBackupFile(currentToken, "placeholder").getOrNull()
            if (createdFileId != null) {
                syncService.uploadFileBytes(currentToken, createdFileId, data).getOrDefault(false)
            } else false
        }
    }

    override fun forceSyncCloud() {
        var token = driveAccessToken.value
        if (token.isEmpty()) {
            syncState.update { it.copy(syncStatusMessage = getApplication<Application>().getString(R.string.toast_drive_auth_first)) }
            return
        }

        viewModelScope.launch {
            syncState.update { it.copy(syncStage = SyncStage.ENCRYPTING, syncStatusMessage = getApplication<Application>().getString(R.string.toast_syncing)) }
            try {
                // Refresh token if expired before starting
                val newToken = refreshAccessToken()
                if (newToken != null) {
                    token = newToken
                    driveAccessToken.value = newToken
                    encryptedPrefs.putString(AppConstants.DRIVE_ACCESS_TOKEN_KEY, newToken)
                }

                val notesArray = JSONArray()
                rawNotes.value.forEach { note -> notesArray.put(note.toJson()) }

                val tagsArray = JSONArray()
                availableTags.value.forEach { tag -> tagsArray.put(tag.toJson()) }

                val settingsObj = backupSettingsJson(
                    readBackupSettings(sharedPrefs, supportsDynamicColors(Build.VERSION.SDK_INT))
                )

                val syncPayload = JSONObject().apply {
                    put("version", 4)
                    put("notes", notesArray)
                    put("tags", tagsArray)
                    put("settings", settingsObj)
                    put("timestamp", System.currentTimeMillis())
                }.toString()

                // Collect attachments and rewrite paths BEFORE encryption/ZIP
                var allPathMaps: Map<String, String> = emptyMap()
                var attachmentTempDir: File? = null

                val app = getApplication<Application>()
                val context = app.applicationContext
                val tempDir = File(context.cacheDir, "backup_attachments_${System.currentTimeMillis()}")
                tempDir.mkdirs()
                val tempAttachmentsDir = File(tempDir, "attachments")
                attachmentTempDir = tempDir

                val collectedMaps = mutableMapOf<String, String>()
                rawNotes.value.forEach { note ->
                    val pathMap = BackupAttachmentHelper.collectAndCopyAttachments(
                        note.content, note.backgroundImagePath, context, tempAttachmentsDir
                    )
                    collectedMaps.putAll(pathMap)
                }
                allPathMaps = collectedMaps

                val finalSyncPayload: String = if (allPathMaps.isNotEmpty()) {
                    val payloadObj = JSONObject(syncPayload)
                    val notesArr = payloadObj.getJSONArray("notes")
                    for (i in 0 until notesArr.length()) {
                        val noteObj = notesArr.getJSONObject(i)
                        val content = noteObj.optString("content", "")
                        if (content.isNotEmpty()) {
                            noteObj.put("content", BackupAttachmentHelper.rewriteContentPaths(content, allPathMaps))
                        }
                        val bgPath = noteObj.optString("backgroundImagePath", "")
                        if (bgPath.isNotEmpty()) {
                            noteObj.put("backgroundImagePath", BackupAttachmentHelper.rewriteContentPaths(bgPath, allPathMaps))
                        }
                    }
                    payloadObj.toString()
                } else {
                    syncPayload
                }

                val shouldEncrypt = encryptBackups.value && isPasswordSet.value && masterPassword.value != null
                val finalPayload: String = if (shouldEncrypt) {
                    val pass = masterPassword.value ?: return@launch
                    val salt = cipherService.generateSalt()
                    val iv = cipherService.generateIv()
                    val cipherPayload = cipherService.encrypt(finalSyncPayload, pass, salt, iv).getOrDefault("")
                    JSONObject().apply {
                        put("encrypted", true)
                        put("salt", salt)
                        put("iv", iv)
                        put("data", cipherPayload)
                    }.toString()
                } else {
                    JSONObject().apply {
                        put("encrypted", false)
                        put("data", finalSyncPayload)
                    }.toString()
                }

                var backupSize = 0L
                val attachmentDir = attachmentTempDir
                syncState.update { it.copy(syncStage = SyncStage.UPLOADING) }
                val success = try {
                    val zipFile = File(attachmentDir, "backup.zip")
                    BackupAttachmentHelper.buildBackupZip(finalPayload, allPathMaps, File(attachmentDir, "attachments"), zipFile)
                    val zipBytes = zipFile.readBytes()
                    backupSize = zipFile.length()
                    performSyncWithTokenBytes(token, zipBytes)
                } finally {
                    attachmentDir.deleteRecursively()
                }

                if (success) {
                    lastBackupSizeCloud.value = backupSize
                    sharedPrefs.edit().putLong(AppConstants.LAST_BACKUP_SIZE_CLOUD_KEY, backupSize).apply()

                    val timeStr = SimpleDateFormat("dd/MM/yy hh:mm a", Locale.getDefault()).format(Date())
                    sharedPrefs.edit().putString(AppConstants.LAST_SYNC_TIME_KEY, timeStr).apply()
                    syncState.update { it.copy(syncStage = SyncStage.IDLE, lastSyncTime = timeStr, syncStatusMessage = getApplication<Application>().getString(R.string.sync_success)) }
                } else {
                    syncState.update { it.copy(syncStage = SyncStage.IDLE, syncStatusMessage = getApplication<Application>().getString(R.string.toast_sync_auth_expired)) }
                    unlinkGoogleDrive()
                }
            } catch (e: Exception) {
                Log.e("NotesViewModel", "operation failed", e)
                syncState.update { it.copy(syncStage = SyncStage.IDLE, syncStatusMessage = getApplication<Application>().getString(R.string.toast_sync_error, e.localizedMessage)) }
            }
        }
    }

    override fun restoreSyncCloud() {
        var token = driveAccessToken.value
        if (token.isEmpty()) {
            syncState.update { it.copy(syncStatusMessage = getApplication<Application>().getString(R.string.toast_drive_auth_first)) }
            return
        }

        viewModelScope.launch {
            syncState.update { it.copy(syncStage = SyncStage.SEARCHING, syncStatusMessage = getApplication<Application>().getString(R.string.toast_searching_backup)) }
            try {
                var fileId = syncService.searchBackupFile(token).getOrNull()?.id

                if (fileId == null) {
                    val newToken = refreshAccessToken()
                    if (newToken != null) {
                        token = newToken
                        driveAccessToken.value = newToken
                        encryptedPrefs.putString(AppConstants.DRIVE_ACCESS_TOKEN_KEY, newToken)
                        fileId = syncService.searchBackupFile(token).getOrNull()?.id
                    }
                }

                if (fileId == null) {
                    syncState.update { it.copy(syncStage = SyncStage.IDLE, syncStatusMessage = getApplication<Application>().getString(R.string.toast_no_backup_found)) }
                    return@launch
                }

                syncState.update { it.copy(syncStage = SyncStage.DOWNLOADING) }

                // Try bytes first (ZIP format), fall back to string (JSON)
                var backupBytes = syncService.downloadFileBytes(token, fileId).getOrNull()
                if (backupBytes == null || backupBytes.isEmpty()) {
                    val newToken = refreshAccessToken()
                    if (newToken != null) {
                        token = newToken
                        driveAccessToken.value = newToken
                        encryptedPrefs.putString(AppConstants.DRIVE_ACCESS_TOKEN_KEY, newToken)
                        backupBytes = syncService.downloadFileBytes(token, fileId).getOrNull()
                    }
                }

                if (backupBytes == null || backupBytes.isEmpty()) {
                    syncState.update { it.copy(syncStage = SyncStage.IDLE, syncStatusMessage = getApplication<Application>().getString(R.string.toast_backup_download_failed)) }
                    return@launch
                }

                val app = getApplication<Application>()
                val context = app.applicationContext
                var backupContent: String
                var attachmentRestoreDir: File? = null

                if (BackupAttachmentHelper.isZipBytes(backupBytes)) {
                    val tempDir = File(context.cacheDir, "restore_attachments_${System.currentTimeMillis()}")
                    tempDir.mkdirs()
                    attachmentRestoreDir = tempDir
                    val json = BackupAttachmentHelper.extractBackupZip(backupBytes, tempDir, context)
                    if (json == null) {
                        syncState.update { it.copy(syncStage = SyncStage.IDLE, syncStatusMessage = getApplication<Application>().getString(R.string.toast_backup_download_failed)) }
                        tempDir.deleteRecursively()
                        return@launch
                    }
                    backupContent = json.toString()
                } else {
                    // Try as plain JSON string
                    backupContent = backupBytes.toString(Charsets.UTF_8)
                }

                val container = JSONObject(backupContent)
                val isBackupEncrypted = container.optBoolean("encrypted", false)

                val finalPayload: String
                if (isBackupEncrypted) {
                    val pass = masterPassword.value
                    if (pass.isNullOrEmpty()) {
                        pendingRestoreContainer = container
                        pendingAttachmentRestoreDir = attachmentRestoreDir
                        syncState.update { it.copy(syncStage = SyncStage.PASSWORD_REQUIRED, syncStatusMessage = getApplication<Application>().getString(R.string.restore_password_required)) }
                        return@launch
                    }
                    val decrypted = decryptRestoreContainer(container, pass)
                    if (decrypted == null) {
                        syncState.update { it.copy(syncStage = SyncStage.IDLE, syncStatusMessage = getApplication<Application>().getString(R.string.toast_decrypt_failed)) }
                        attachmentRestoreDir?.deleteRecursively()
                        return@launch
                    }
                    finalPayload = decrypted
                } else {
                    finalPayload = container.getString("data")
                }

                finalizeRestore(finalPayload)

                // Restore attachment files to their original locations
                if (attachmentRestoreDir != null && attachmentRestoreDir.exists()) {
                    val filesDirPath = context.filesDir.absolutePath
                    attachmentRestoreDir.listFiles()?.forEach { child ->
                        child.copyRecursively(File(context.filesDir, child.name), overwrite = true)
                    }

                    // Rewrite relative paths back to absolute paths in restored notes
                    val allNotes = noteDao.getAllNotesFlow().first()
                    allNotes.forEach { note ->
                        val rewritten = BackupAttachmentHelper.restoreRelativePaths(note.content, filesDirPath)
                        if (rewritten != note.content) {
                            val bgRewritten = note.backgroundImagePath?.let {
                                BackupAttachmentHelper.restoreRelativePaths(it, filesDirPath)
                            }
                            noteDao.updateNote(note.copy(content = rewritten, backgroundImagePath = bgRewritten))
                        }
                    }
                    attachmentRestoreDir.deleteRecursively()
                }

            } catch (e: Exception) {
                Log.e("NotesViewModel", "operation failed", e)
                syncState.update { it.copy(syncStage = SyncStage.IDLE, syncStatusMessage = getApplication<Application>().getString(R.string.toast_restore_error, e.localizedMessage)) }
            }
        }
    }

    private fun decryptRestoreContainer(container: JSONObject, password: String): String? {
        return try {
            val salt = container.getString("salt")
            val iv = container.getString("iv")
            val cipherData = container.getString("data")
            val decrypted = cipherService.decrypt(cipherData, password, salt, iv).getOrDefault("")
            if (decrypted.isEmpty()) null else decrypted
        } catch (e: Exception) {
            Log.e("NotesViewModel", "Decrypt failed", e)
            null
        }
    }

    private suspend fun finalizeRestore(decryptedPayload: String) {
        syncState.update { it.copy(syncStage = SyncStage.RESTORING) }
        val payloadObj = JSONObject(decryptedPayload)

        val localNotes = noteDao.getAllNotesFlow().first().associateBy { it.id }
        val notesArr = payloadObj.getJSONArray("notes")
        for (i in 0 until notesArr.length()) {
            val noteObj = notesArr.getJSONObject(i)
            val backupId = noteObj.optInt("id", 0)
            val backupModified = noteObj.getLong("lastModified")
            val localNote = localNotes[backupId]

            if (localNote == null || backupModified > localNote.lastModified) {
                val note = Note(
                    id = backupId,
                    title = noteObj.getString("title"),
                    content = noteObj.getString("content"),
                    isEncrypted = noteObj.getBoolean("isEncrypted"),
                    salt = noteObj.optString("salt", ""),
                    iv = noteObj.optString("iv", ""),
                    lastModified = backupModified,
                    tagsJson = noteObj.getString("tagsJson"),
                    isArchived = noteObj.optBoolean("isArchived", false),
                    isFavorite = noteObj.optBoolean("isFavorite", false),
                    isPinned = noteObj.optBoolean("isPinned", false),
                    isDeleted = noteObj.optBoolean("isDeleted", false),
                    deletedAt = noteObj.optLong("deletedAt", 0),
                    backgroundColor = if (noteObj.has("backgroundColor") && !noteObj.isNull("backgroundColor")) noteObj.optInt("backgroundColor") else null,
                    backgroundImagePath = noteObj.optString("backgroundImagePath", "").ifEmpty { null },
                    categoryId = noteObj.optString("categoryId", "").ifEmpty { null }
                )
                noteDao.insertNote(note)
            }
        }

        val localTags = tagDao.getAllTagsFlow().first().associateBy { it.name }
        val tagsArr = payloadObj.getJSONArray("tags")
        for (i in 0 until tagsArr.length()) {
            val tagObj = tagsArr.getJSONObject(i)
            val tagName = tagObj.getString("name")
            if (!localTags.containsKey(tagName)) {
                val tag = Tag(
                    name = tagName,
                    colorHex = tagObj.getString("colorHex")
                )
                tagDao.insertTag(tag)
            }
        }

        // Una copia que no trae bloque de ajustes no toca ninguna preferencia: es la de una copia
        // anterior a que estos ajustes viajaran, y seguir restaurándola tiene que ser seguro.
        if (payloadObj.has("settings")) {
            applyRestoredSettings(sharedPrefs, restorableSettings(payloadObj.getJSONObject("settings")))
        }

        val timeStr = SimpleDateFormat("dd/MM/yy hh:mm a", Locale.getDefault()).format(Date())
        sharedPrefs.edit().putString(AppConstants.LAST_SYNC_TIME_KEY, timeStr).apply()
        syncState.update { it.copy(syncStage = SyncStage.IDLE, lastSyncTime = timeStr, syncStatusMessage = getApplication<Application>().getString(R.string.toast_restore_success)) }
    }

    override fun provideRestorePassword(password: String) {
        val container = pendingRestoreContainer ?: return
        pendingRestoreContainer = null
        val attachmentDir = pendingAttachmentRestoreDir
        pendingAttachmentRestoreDir = null

        // If user has no master password yet, set it from the restore password
        if (!isPasswordSet.value && password.isNotEmpty()) {
            setMasterPassword(password)
        }

        viewModelScope.launch {
            try {
                val decrypted = decryptRestoreContainer(container, password)
                if (decrypted == null) {
                    syncState.update { it.copy(syncStage = SyncStage.IDLE, syncStatusMessage = getApplication<Application>().getString(R.string.toast_decrypt_failed)) }
                    attachmentDir?.deleteRecursively()
                    return@launch
                }
                finalizeRestore(decrypted)

                // Restore attachment files to their original locations
                if (attachmentDir != null && attachmentDir.exists()) {
                    val context = getApplication<Application>().applicationContext
                    val filesDirPath = context.filesDir.absolutePath
                    attachmentDir.listFiles()?.forEach { child ->
                        child.copyRecursively(java.io.File(context.filesDir, child.name), overwrite = true)
                    }
                    val allNotes = noteDao.getAllNotesFlow().first()
                    allNotes.forEach { note ->
                        val rewritten = BackupAttachmentHelper.restoreRelativePaths(note.content, filesDirPath)
                        if (rewritten != note.content) {
                            val bgRewritten = note.backgroundImagePath?.let {
                                BackupAttachmentHelper.restoreRelativePaths(it, filesDirPath)
                            }
                            noteDao.updateNote(note.copy(content = rewritten, backgroundImagePath = bgRewritten))
                        }
                    }
                    attachmentDir.deleteRecursively()
                }
            } catch (e: Exception) {
                Log.e("NotesViewModel", "Restore with password failed", e)
                syncState.update { it.copy(syncStage = SyncStage.IDLE, syncStatusMessage = getApplication<Application>().getString(R.string.toast_restore_error, e.localizedMessage)) }
            }
        }
    }

    override fun clearStatusMessage() {
        syncState.update { it.copy(syncStatusMessage = null) }
    }
}
