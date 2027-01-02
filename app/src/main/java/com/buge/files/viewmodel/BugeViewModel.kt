// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Buge Studio

package com.buge.files

import android.Manifest
import android.app.Application
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import java.io.File
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import rikka.shizuku.Shizuku

data class BrowseScrollPosition(val index: Int, val offset: Int)
data class ApkInstallPrompt(val files: List<FileEntry>, val profiles: List<AndroidUserProfile>, val selected: Set<Int>)
data class EditorSnapshot(val text: String, val selectionStart: Int, val selectionEnd: Int)
data class OperationProgress(val title: String, val detail: String, val done: Long, val total: Long, val itemsDone: Int, val itemsTotal: Int)
data class PasteConflictPrompt(val task: FileTask, val destination: Uri, val conflicts: List<String>)

private data class ArchiveReturn(val root: RootLocation?, val path: List<RootLocation>, val archiveUri: Uri? = null, val directoryUri: Uri? = null)

class BugeViewModel(application: Application) : AndroidViewModel(application) {
    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    var shizukuAvailable by mutableStateOf(ShizukuShell.isAvailable())
        private set
    var shizukuPermission by mutableStateOf(ShizukuShell.hasPermission())
        private set

    private val shizukuBinderListener = Shizuku.OnBinderReceivedListener {
        refreshShizuku()
        updateVisibleRoots()
    }

    private val shizukuListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == ShizukuShell.REQUEST_CODE) {
            refreshShizuku()
            if (grantResult != PackageManager.PERMISSION_GRANTED) showMessage("Shizuku permission was not granted")
            updateVisibleRoots()
            refresh()
        }
    }

    private val fileRepository = FileRepository(
        application,
        { _settings.value.rootAccess },
        { _settings.value.rootCommand },
        { _settings.value.shizukuAccess },
        { _settings.value.autoRemount }
    )
    val smbRepository = SmbRepository(application)
    private val advancedToolsRepository = AdvancedToolsRepository(application)
    private val copyProgressNotifier = CopyProgressNotifier(application)
    private val apkRepository = ApkRepository(application)
    private val updateRepository = UpdateRepository()
    private val settingsRepository = SettingsRepository(application)
    private var loadingJob: Job? = null
    private var taskJob: Job? = null
    @Volatile private var searchGeneration = 0
    private var startupApplied = false
    private var startupRootUri: Uri? = null
    private var lastRootCommand: String? = "su"
    private val browseScrollPositions = mutableMapOf<String, BrowseScrollPosition>()
    private val archiveStack = ArrayDeque<ArchiveReturn>()
    private var lastLoadedPathKey: String? = null

    private val _roots = MutableStateFlow<List<RootLocation>>(emptyList())
    val roots: StateFlow<List<RootLocation>> = _roots.asStateFlow()
    private var safRoots: List<RootLocation> = emptyList()

    private val _directStorageAvailable = MutableStateFlow(false)
    val directStorageAvailable: StateFlow<Boolean> = _directStorageAvailable.asStateFlow()

    private val _rootAvailable = MutableStateFlow(false)
    val rootAvailable: StateFlow<Boolean> = _rootAvailable.asStateFlow()

    private val _bookmarks = MutableStateFlow<List<RootLocation>>(emptyList())
    val bookmarks: StateFlow<List<RootLocation>> = _bookmarks.asStateFlow()
    private val _fileFavorites = MutableStateFlow<List<RootLocation>>(emptyList())
    val fileFavorites: StateFlow<List<RootLocation>> = _fileFavorites.asStateFlow()

    private val _currentRoot = MutableStateFlow<RootLocation?>(null)
    val currentRoot: StateFlow<RootLocation?> = _currentRoot.asStateFlow()
    private val _entries = MutableStateFlow<List<FileEntry>>(emptyList())
    val entries: StateFlow<List<FileEntry>> = _entries.asStateFlow()

    private val _secondaryRoot = MutableStateFlow<RootLocation?>(null)
    val secondaryRoot: StateFlow<RootLocation?> = _secondaryRoot.asStateFlow()

    private val _secondaryEntries = MutableStateFlow<List<FileEntry>>(emptyList())
    val secondaryEntries: StateFlow<List<FileEntry>> = _secondaryEntries.asStateFlow()

    var secondaryPath by mutableStateOf<List<RootLocation>>(emptyList())
        private set
    var secondarySelection by mutableStateOf<Set<Uri>>(emptySet())
        private set
    var secondaryActive by mutableStateOf(false)
        private set
    var secondaryLoading by mutableStateOf(false)
        private set
    private var secondaryLoadingJob: Job? = null
    private var secondaryLoadedPathKey: String? = null


    private val _searchResults = MutableStateFlow<List<FileEntry>>(emptyList())
    val searchResults: StateFlow<List<FileEntry>> = _searchResults.asStateFlow()
    private val _searchPath = MutableStateFlow<String?>(null)
    val searchPath: StateFlow<String?> = _searchPath.asStateFlow()

    private val _storage = MutableStateFlow(StorageBreakdown())
    val storage: StateFlow<StorageBreakdown> = _storage.asStateFlow()

    var destination by mutableStateOf(AppDestination.BROWSE)
        private set
    var navigationDirection by mutableStateOf(NavigationDirection.FORWARD)
        private set
    var returnDestination by mutableStateOf<AppDestination?>(null)
        private set
    var lastLeftUri by mutableStateOf<Uri?>(null)
        private set
    var secondaryLastLeftUri by mutableStateOf<Uri?>(null)
        private set
    var navigationPath by mutableStateOf<List<RootLocation>>(emptyList())
        private set
    var sortOption by mutableStateOf(SortOption.NAME)
        private set
    var ascending by mutableStateOf(true)
        private set
    var searchQuery by mutableStateOf("")
        private set
    var isSearching by mutableStateOf(false)
        private set
    var isLoading by mutableStateOf(false)
        private set
    var isStorageLoading by mutableStateOf(false)
        private set
    var selection by mutableStateOf<Set<Uri>>(emptySet())
        private set
    private val _tasks = MutableStateFlow<List<FileTask>>(emptyList())
    val tasks: StateFlow<List<FileTask>> = _tasks.asStateFlow()
    var activeTaskId by mutableStateOf<Long?>(null)
        private set
    var taskRunning by mutableStateOf(false)
        private set
    var installInProgress by mutableStateOf(false)
        private set
    var installCompleted by mutableStateOf(false)
        private set
    private var nextTaskId = 1L
    var message by mutableStateOf<String?>(null)
        private set
    var pendingInfo by mutableStateOf<FileEntry?>(null)
    var archivePasswordTarget by mutableStateOf<FileEntry?>(null)
        private set
    var extractTargets by mutableStateOf<List<FileEntry>>(emptyList())
        private set

    fun browseScrollPosition(path: List<RootLocation>): BrowseScrollPosition? =
        browseScrollPositions[browsePathKey(path)]

    fun saveBrowseScrollPosition(path: List<RootLocation>, index: Int, offset: Int) {
        browseScrollPositions[browsePathKey(path)] = BrowseScrollPosition(index, offset)
    }

    private fun browsePathKey(path: List<RootLocation>): String =
        path.joinToString("/") { it.uri.toString() }

    var editorTarget by mutableStateOf<FileEntry?>(null)
        private set
    var editorText by mutableStateOf("")
        private set
    var editorLoading by mutableStateOf(false)
        private set
    var editorFormat by mutableStateOf("Text")
        private set
    var operationProgress by mutableStateOf<OperationProgress?>(null)
        private set
    var operationMinimized by mutableStateOf(false)
        private set
    var pasteConflictPrompt by mutableStateOf<PasteConflictPrompt?>(null)
        private set
    var editorSelectionStart by mutableStateOf(0)
        private set
    var editorSelectionEnd by mutableStateOf(0)
        private set
    var editorUndoStack by mutableStateOf<List<EditorSnapshot>>(emptyList())
        private set
    var editorRedoStack by mutableStateOf<List<EditorSnapshot>>(emptyList())
        private set
    var archiveTarget by mutableStateOf<FileEntry?>(null)
        private set
    var scriptTarget by mutableStateOf<FileEntry?>(null)
        private set
    var archiveItems by mutableStateOf<List<ArchiveItem>>(emptyList())
        private set
    var archiveLoading by mutableStateOf(false)
        private set
    var imagePreview by mutableStateOf<FileEntry?>(null)
        private set
    var imageSiblings by mutableStateOf<List<FileEntry>>(emptyList())
        private set
    var imageIndex by mutableStateOf(-1)
        private set
    var imageDirection by mutableStateOf(0)
        private set
    private var imageJob: Job? = null
    var mediaPreview by mutableStateOf<FileEntry?>(null)
        private set
    var fileInfo by mutableStateOf<FileInfo?>(null)
        private set
    var fileInfoLoading by mutableStateOf(false)
        private set
    private var fileInfoJob: Job? = null
    var checksumTarget by mutableStateOf<FileEntry?>(null)
        private set
    var checksumValue by mutableStateOf<String?>(null)
        private set
    var checksumLoading by mutableStateOf(false)
        private set
    var apkTarget by mutableStateOf<FileEntry?>(null)
        private set
    var apkMetadata by mutableStateOf<ApkMetadata?>(null)
        private set
    var apkLoading by mutableStateOf(false)
        private set
    var apkInstallPrompt by mutableStateOf<ApkInstallPrompt?>(null)
        private set
    var apkBundlePackages by mutableStateOf<List<String>>(emptyList())
        private set
    var apkSelectedPackages by mutableStateOf<Set<String>>(emptySet())
        private set
    var smbDialogVisible by mutableStateOf(false)
        private set
    var testingSmb by mutableStateOf(false)
        private set
    var smbError by mutableStateOf<String?>(null)
        private set
    var updateDialogVisible by mutableStateOf(false)
        private set
    var updateChecking by mutableStateOf(false)
        private set
    var updateResult by mutableStateOf<UpdateCheckResult?>(null)
        private set

    fun showSmbDialog() { smbError = null; smbDialogVisible = true }
    fun dismissSmbDialog() { smbDialogVisible = false; smbError = null }
    fun clearSmbError() { smbError = null }
    fun smbCredentialsFor(uri: Uri): SmbCredentials? = smbRepository.credentialsFor(uri)

    fun checkForUpdates() {
        if (updateChecking) return
        updateDialogVisible = true
        updateChecking = true
        updateResult = null
        viewModelScope.launch {
            updateResult = updateRepository.check(BuildConfig.VERSION_NAME)
            updateChecking = false
        }
    }

    fun dismissUpdateDialog() {
        updateDialogVisible = false
        updateResult = null
    }

    private val recentItems = mutableStateListOf<FileEntry>()
    val recents: List<FileEntry> get() = recentItems

    init {
        ShizukuShell.addBinderListener(shizukuBinderListener)
        ShizukuShell.addPermissionListener(shizukuListener)
        viewModelScope.launch {
            settingsRepository.settings.collect { newSettings ->
                _settings.value = newSettings
                if (newSettings.rootCommand != lastRootCommand) {
                    lastRootCommand = newSettings.rootCommand
                    fileRepository.resetRootCache()
                    detectRootAccess()
                }
                sortOption = newSettings.sortOption
                ascending = newSettings.sortAscending
                if (!newSettings.showRecents) recentItems.clear()
                if (destination != AppDestination.BROWSE && destination != AppDestination.SETTINGS && destination !in newSettings.visibleDestinations) {
                    destination = AppDestination.BROWSE
                }
                updateVisibleRoots()
                if (!startupApplied) {
                    startupApplied = true
                    applyStartupPath(newSettings)
                }
                refresh()
            }
        }
        viewModelScope.launch {
            settingsRepository.roots.collect { locations ->
                safRoots = locations
                updateVisibleRoots()
            }
        }
        refreshDirectStorageAccess(preferDirect = false)
        detectRootAccess()
        viewModelScope.launch { settingsRepository.bookmarks.collect { _bookmarks.value = it } }
        viewModelScope.launch { settingsRepository.fileFavorites.collect { _fileFavorites.value = it } }
        restoreEditorDraft()
    }

    fun selectDestination(value: AppDestination) {
        returnDestination = null
        destination = value
        isSearching = false
        searchQuery = ""
        clearSelection()
        if (value == AppDestination.STORAGE) refreshStorage()
    }

    fun addRoot(uri: Uri) {
        val document = DocumentFile.fromTreeUri(getApplication(), uri)
        val label = document?.name?.takeIf { it.isNotBlank() } ?: "Storage"
        viewModelScope.launch {
            settingsRepository.addRoot(RootLocation(uri, label))
            selectRoot(RootLocation(uri, label), reportFailure = true)
            showMessage("Added $label")
        }
    }

    fun addSmbRoot(host: String, share: String, username: String, password: String, domain: String, port: Int) {
        viewModelScope.launch {
            val credentials = SmbCredentials(
                host = host.trim(),
                share = share.trim().trimStart('/'),
                username = username,
                password = password,
                domain = domain.trim(),
                port = if (port > 0) port else 445
            )
            testingSmb = true
            smbError = null
            try {
                val result = smbRepository.saveCredentials(credentials)
                if (!result.success) {
                    smbError = result.message
                    return@launch
                }
                val uri = SmbUri.build(credentials.host, credentials.share, "", credentials.port)
                val label = credentials.displayLabel
                settingsRepository.addRoot(RootLocation(uri, label))
                selectRoot(RootLocation(uri, label), reportFailure = true)
                smbDialogVisible = false
                showOperationMessage("Added $label")
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                smbError = error.message?.takeIf { it.isNotBlank() } ?: error.javaClass.simpleName
            } finally {
                testingSmb = false
            }
        }
    }

    fun updateSmbRoot(old: RootLocation, host: String, share: String, username: String, password: String, domain: String, port: Int) {
        viewModelScope.launch {
            val credentials = SmbCredentials(
                host = host.trim(),
                share = share.trim().trimStart('/'),
                username = username,
                password = password,
                domain = domain.trim(),
                port = if (port > 0) port else 445
            )
            testingSmb = true
            smbError = null
            try {
                val oldCredentials = smbRepository.credentialsFor(old.uri)
                val result = smbRepository.saveCredentials(credentials)
                if (!result.success) {
                    smbError = result.message
                    return@launch
                }
                val newUri = SmbUri.build(credentials.host, credentials.share, "", credentials.port)
                if (oldCredentials != null && (oldCredentials.host != credentials.host || oldCredentials.share != credentials.share || oldCredentials.port != credentials.port)) {
                    smbRepository.forget(old.uri)
                }
                if (old.uri != newUri) settingsRepository.removeRoot(old.uri)
                val label = credentials.displayLabel
                settingsRepository.addRoot(RootLocation(newUri, label))
                selectRoot(RootLocation(newUri, label), reportFailure = true)
                smbDialogVisible = false
                smbError = null
                showOperationMessage("Updated $label")
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                smbError = error.message?.takeIf { it.isNotBlank() } ?: error.javaClass.simpleName
            } finally {
                testingSmb = false
            }
        }
    }

    fun forgetSmbRoot(location: RootLocation) = viewModelScope.launch {
        smbRepository.forget(location.uri)
        settingsRepository.removeRoot(location.uri)
        showMessage("Removed ${location.label}")
    }

    fun removeRoot(location: RootLocation) = viewModelScope.launch {
        if (location.uri.scheme == "file") return@launch
        if (SmbUri.isSmb(location.uri)) smbRepository.forget(location.uri)
        settingsRepository.removeRoot(location.uri)
        showMessage("Removed ${location.label}")
    }

    /** Refreshes the special all-files-access state after the user returns from system settings. */
    fun refreshDirectStorageAccess(preferDirect: Boolean = true) {
        val available = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            val app = getApplication<Application>()
            app.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED &&
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || app.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED)
        }
        _directStorageAvailable.value = available
        updateVisibleRoots(preferDirect)
    }

    fun refreshShizuku() {
        shizukuAvailable = ShizukuShell.isAvailable()
        shizukuPermission = ShizukuShell.hasPermission()
    }

    fun shizukuReady(): Boolean = shizukuAvailable && shizukuPermission && _settings.value.shizukuAccess

    fun requestShizukuPermission() {
        refreshShizuku()
        if (!shizukuAvailable) {
            showMessage(_settings.value.language.resolved().t("shizuku_unavailable"))
            return
        }
        ShizukuShell.requestPermission()
    }

    private fun detectRootAccess() {
        viewModelScope.launch {
            val available = withContext(Dispatchers.IO) { hasRootAccess() }
            _rootAvailable.value = available
            updateVisibleRoots()
        }
    }

    private fun hasRootAccess(): Boolean {
        val executable = _settings.value.rootCommand.trim().split(Regex("\\s+")).firstOrNull().orEmpty().ifBlank { "su" }
        val binaries = listOf(
            executable,
            "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/vendor/bin/su",
            "/data/adb/magisk", "/data/adb/ksu", "/data/adb/ap"
        ).distinct()
        if (binaries.any { runCatching { File(it).exists() }.getOrDefault(false) }) return true
        return runCatching {
            val process = ProcessBuilder("sh", "-c", "command -v ${shellQuote(executable)}").redirectErrorStream(true).start()
            process.inputStream.bufferedReader().use { it.readText() }
            process.waitFor() == 0
        }.getOrDefault(false)
    }

    private fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

    private fun rootDirectoryRoot(): RootLocation? =
        if (_rootAvailable.value && _settings.value.rootAccess) RootLocation(Uri.fromFile(File("/")), _settings.value.language.resolved().t("root_directory")) else null

    fun refreshStorageRoots() {
        updateVisibleRoots()
    }

    private fun externalRoots(): List<RootLocation> {
        val app = getApplication<Application>()
        val internal = runCatching { File("/sdcard").canonicalPath }.getOrNull()
        val manager = app.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
        val volumes = runCatching { manager?.storageVolumes.orEmpty() }.getOrDefault(emptyList())
        val descriptions = volumes.mapNotNull { volume ->
            val dir = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) volume.directory else null
            if (dir == null) null else dir.absolutePath to runCatching { volume.getDescription(app) }.getOrNull()
        }.toMap()
        val roots = LinkedHashMap<String, RootLocation>()
        app.getExternalFilesDirs(null).filterNotNull().forEach { directory ->
            val path = directory.absolutePath
            val marker = path.indexOf("/Android/")
            if (marker <= 0) return@forEach
            val rootPath = path.substring(0, marker)
            val root = File(rootPath)
            val canonical = runCatching { root.canonicalPath }.getOrNull() ?: rootPath
            if (internal != null && canonical == internal) return@forEach
            if (!root.exists()) return@forEach
            val label = descriptions[rootPath] ?: descriptions[canonical] ?: "External storage"
            roots[canonical] = RootLocation(Uri.fromFile(File(canonical)), label)
        }
        if (roots.isEmpty() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            volumes.filter { it.isRemovable }.forEach { volume ->
                val directory = volume.directory ?: return@forEach
                val canonical = runCatching { directory.canonicalPath }.getOrNull() ?: return@forEach
                if (internal != null && canonical == internal) return@forEach
                if (!directory.exists()) return@forEach
                val label = runCatching { volume.getDescription(app) }.getOrNull() ?: "External storage"
                roots[canonical] = RootLocation(Uri.fromFile(directory), label)
            }
        }
        return roots.values.toList()
    }

    private fun updateVisibleRoots(preferDirect: Boolean = false) {
        val direct = directRoot().takeIf { _directStorageAvailable.value || shizukuReady() }
        val locations = (listOfNotNull(direct, rootDirectoryRoot()) + safRoots + externalRoots()).distinctBy { it.uri }
        _roots.value = locations
        val current = _currentRoot.value
        when {
            preferDirect && direct != null -> selectRoot(direct)
            current == null && locations.isNotEmpty() -> selectRoot(locations.first())
            current != null && locations.none { it.uri == current.uri } && current.uri != startupRootUri -> {
                flushArchives()
                _currentRoot.value = locations.firstOrNull()
                navigationPath = locations.firstOrNull()?.let { listOf(it) }.orEmpty()
                refresh()
            }
        }
    }

    private fun directRoot(): RootLocation? {
        val root = runCatching { File("/sdcard").canonicalFile }.getOrNull() ?: return null
        val accessible = (root.exists() && root.isDirectory) || _directStorageAvailable.value || shizukuReady()
        return root.takeIf { accessible }?.let { RootLocation(Uri.fromFile(it), _settings.value.language.resolved().t("internal_storage")) }
    }
    private fun applyStartupPath(settings: AppSettings) {
        val defaultDestination = settings.defaultDestination
        val requested = if (
            defaultDestination != AppDestination.BROWSE &&
            defaultDestination != AppDestination.SETTINGS &&
            defaultDestination !in settings.visibleDestinations
        ) {
            AppDestination.BROWSE
        } else {
            defaultDestination
        }
        if (requested != AppDestination.BROWSE) {
            destination = requested
            if (requested == AppDestination.STORAGE) refreshStorage()
            return
        }
        destination = AppDestination.BROWSE
        when (settings.paneMode) {
            PaneMode.DEFAULT -> {
                if (settings.defaultPath.isNotEmpty()) applyPrimaryPath(settings.defaultPath)
            }
            PaneMode.DUAL -> applyPanePaths(settings.dualLeftPath, settings.dualRightPath)
            PaneMode.SWIPE -> applyPanePaths(settings.swipeLeftPath, settings.swipeRightPath)
        }
    }

    private fun applyPrimaryPath(path: List<RootLocation>) {
        if (path.isEmpty()) return
        val root = path.first()
        destination = AppDestination.BROWSE
        startupRootUri = root.uri
        _currentRoot.value = root
        navigationPath = path
        selection = emptySet()
        searchQuery = ""
        isSearching = false
        refresh()
    }

    private fun applyPanePaths(leftPath: List<RootLocation>, rightPath: List<RootLocation>) {
        destination = AppDestination.BROWSE
        val left = leftPath.ifEmpty {
            navigationPath.ifEmpty {
                (_currentRoot.value?.let { listOf(it) } ?: _roots.value.firstOrNull()?.let { listOf(it) }).orEmpty()
            }
        }
        if (left.isNotEmpty()) applyPrimaryPath(left)
        val right = rightPath.ifEmpty {
            (_roots.value.firstOrNull() ?: _currentRoot.value)?.let { listOf(it) }.orEmpty()
        }
        if (right.isNotEmpty()) {
            val root = right.first()
            _secondaryRoot.value = root
            secondaryPath = right
            secondarySelection = emptySet()
            refreshSecondary()
        }
        secondaryActive = false
    }

    fun setCurrentAsDefaultPage() {
        val settings = _settings.value
        val useSecondary = settings.paneMode != PaneMode.DEFAULT && secondaryActive && secondaryPath.isNotEmpty()
        val path = if (useSecondary) secondaryPath else navigationPath
        if (path.isEmpty()) return
        val updated = when (settings.paneMode) {
            PaneMode.DEFAULT -> settings.copy(defaultPath = path, defaultDestination = AppDestination.BROWSE)
            PaneMode.DUAL -> if (useSecondary) settings.copy(dualRightPath = path, defaultDestination = AppDestination.BROWSE) else settings.copy(dualLeftPath = path, defaultDestination = AppDestination.BROWSE)
            PaneMode.SWIPE -> if (useSecondary) settings.copy(swipeRightPath = path, defaultDestination = AppDestination.BROWSE) else settings.copy(swipeLeftPath = path, defaultDestination = AppDestination.BROWSE)
        }
        updateSettings(updated)
        showMessage(settings.language.resolved().t("default_page_set"))
    }

    fun secondarySelectedEntries(): List<FileEntry> = _secondaryEntries.value.filter { it.uri in secondarySelection }

    fun selectAllSecondary() {
        secondarySelection = _secondaryEntries.value.map { it.uri }.toSet()
    }

    fun copySecondarySelected(mode: ClipboardMode) {
        val items = secondarySelectedEntries()
        if (items.isEmpty()) return
        enqueueTask(if (mode == ClipboardMode.MOVE) TaskType.MOVE else TaskType.COPY, items)
        secondarySelection = emptySet()
    }

    fun selectRoot(location: RootLocation, reportFailure: Boolean = false) {
        startupRootUri = null
        returnDestination = null
        lastLeftUri = null
        navigationDirection = NavigationDirection.FORWARD
        flushArchives()
        _currentRoot.value = location
        navigationPath = listOf(location)
        selection = emptySet()
        searchQuery = ""
        isSearching = false
        refresh(reportFailure = reportFailure)
        if (destination == AppDestination.STORAGE) refreshStorage()
    }

    fun openBookmark(location: RootLocation) {
        returnDestination = AppDestination.FAVORITES
        lastLeftUri = null
        navigationDirection = NavigationDirection.FORWARD
        flushArchives()
        destination = AppDestination.BROWSE
        val owner = owningRoot(location.uri)
        val rootUri = owner?.uri ?: location.uri
        val rootLabel = owner?.label ?: location.label
        val segments = childSegments(rootUri, location.uri)
        _currentRoot.value = owner ?: RootLocation(rootUri, rootLabel)
        val path = mutableListOf(RootLocation(rootUri, rootLabel))
        var currentUri = rootUri
        segments.forEachIndexed { index, name ->
            currentUri = childUri(currentUri, location.uri, index, segments.size)
            path += RootLocation(currentUri, name)
        }
        navigationPath = path
        selection = emptySet()
        searchQuery = ""
        isSearching = false
        refresh(reportFailure = true)
    }

    fun openExternalFolder(uri: Uri, name: String) {
        returnDestination = null
        lastLeftUri = null
        navigationDirection = NavigationDirection.FORWARD
        flushArchives()
        destination = AppDestination.BROWSE
        val owner = owningRoot(uri)
        val rootUri = owner?.uri ?: uri
        val rootLabel = owner?.label ?: name
        _currentRoot.value = owner ?: RootLocation(rootUri, rootLabel)
        val path = mutableListOf(RootLocation(rootUri, rootLabel))
        if (uri != rootUri) {
            val segments = childSegments(rootUri, uri)
            var currentUri = rootUri
            segments.forEachIndexed { index, segment ->
                currentUri = childUri(currentUri, uri, index, segments.size)
                path += RootLocation(currentUri, segment)
            }
        }
        navigationPath = path
        selection = emptySet()
        searchQuery = ""
        isSearching = false
        refresh(reportFailure = true)
    }

    private fun owningRoot(uri: Uri): RootLocation? {
        val available = _roots.value
        if (SmbUri.isSmb(uri)) {
            val host = SmbUri.host(uri)
            val share = SmbUri.share(uri)
            return available.firstOrNull { SmbUri.isSmb(it.uri) && SmbUri.host(it.uri) == host && SmbUri.share(it.uri) == share }
        }
        if (uri.scheme == ContentResolver.SCHEME_FILE) {
            val target = runCatching { File(uri.path.orEmpty()).canonicalPath }.getOrNull() ?: return null
            return available
                .filter { it.uri.scheme == ContentResolver.SCHEME_FILE }
                .filter { root -> runCatching { File(root.uri.path.orEmpty()).canonicalPath }.getOrNull()?.let { target == it || target.startsWith("$it/") } == true }
                .maxByOrNull { it.uri.path.orEmpty().length }
        }
        if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
            val treeId = documentId(uri) ?: return null
            return available
                .filter { it.uri.scheme == ContentResolver.SCHEME_CONTENT }
                .filter { documentId(it.uri)?.let { id -> treeId == id || treeId.startsWith("$id/") } == true }
                .maxByOrNull { documentId(it.uri).orEmpty().length }
        }
        return available.firstOrNull { it.uri == uri }
    }

    private fun documentId(uri: Uri): String? = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()

    private fun childSegments(rootUri: Uri, uri: Uri): List<String> {
        if (rootUri == uri) return emptyList()
        if (SmbUri.isSmb(uri)) {
            val relative = SmbUri.relativePath(uri)
            return if (relative.isBlank()) emptyList() else relative.split('/').filter { it.isNotBlank() }
        }
        if (uri.scheme == ContentResolver.SCHEME_FILE) {
            val rootPath = rootUri.path.orEmpty()
            val childPath = uri.path.orEmpty()
            return childPath.removePrefix(rootPath).trim('/').split('/').filter { it.isNotBlank() }
        }
        val rootId = documentId(rootUri).orEmpty()
        val childId = documentId(uri).orEmpty()
        return childId.removePrefix(rootId).trim('/').split('/').filter { it.isNotBlank() }
    }

    private fun childUri(rootUri: Uri, target: Uri, index: Int, total: Int): Uri {
        if (index == total - 1) return target
        if (SmbUri.isSmb(target)) {
            return SmbUri.build(SmbUri.host(target), SmbUri.share(target), childSegments(rootUri, target).take(index + 1).joinToString("/"), SmbUri.port(target))
        }
        if (target.scheme == ContentResolver.SCHEME_FILE) {
            return Uri.fromFile(File(rootUri.path.orEmpty(), childSegments(rootUri, target).take(index + 1).joinToString("/")))
        }
        val currentId = childSegments(rootUri, target).take(index + 1).joinToString("/")
        return DocumentsContract.buildDocumentUriUsingTree(target, currentId)
    }


    fun openDirectory(entry: FileEntry) {
        if (!entry.isDirectory) return
        lastLeftUri = null
        navigationDirection = NavigationDirection.FORWARD
        navigationPath = navigationPath + RootLocation(entry.uri, entry.name)
        selection = emptySet()
        refresh(reportFailure = true)
    }

    fun navigateTo(index: Int) {
        if (index + 1 < navigationPath.size) lastLeftUri = navigationPath.lastOrNull()?.uri
        navigationDirection = if (index + 1 < navigationPath.size) NavigationDirection.BACK else NavigationDirection.FORWARD
        navigationPath = navigationPath.take(index + 1)
        selection = emptySet()
        refresh(reportFailure = true)
    }

    fun navigateUp(): Boolean {
        if (navigationPath.size <= 1) return false
        lastLeftUri = navigationPath.lastOrNull()?.uri
        navigationDirection = NavigationDirection.BACK
        navigationPath = navigationPath.dropLast(1)
        selection = emptySet()
        refresh(reportFailure = true)
        return true
    }

    fun setActivePane(secondary: Boolean) {
        if (secondaryActive == secondary) return
        secondaryActive = secondary
    }

    fun selectSecondaryRoot(location: RootLocation, reportFailure: Boolean = false) {
        secondaryLastLeftUri = null
        _secondaryRoot.value = location
        secondaryPath = listOf(location)
        secondarySelection = emptySet()
        refreshSecondary(reportFailure = reportFailure)
    }

    fun openSecondaryDirectory(entry: FileEntry) {
        if (!entry.isDirectory) return
        secondaryLastLeftUri = null
        if (secondaryPath.isEmpty()) {
            _secondaryRoot.value?.let { secondaryPath = listOf(it) }
        }
        secondaryPath = secondaryPath + RootLocation(entry.uri, entry.name)
        secondarySelection = emptySet()
        refreshSecondary(reportFailure = true)
    }

    fun navigateSecondaryTo(index: Int) {
        if (secondaryPath.isEmpty()) return
        if (index + 1 < secondaryPath.size) secondaryLastLeftUri = secondaryPath.lastOrNull()?.uri
        secondaryPath = secondaryPath.take(index + 1)
        secondarySelection = emptySet()
        refreshSecondary(reportFailure = true)
    }

    fun navigateSecondaryUp(): Boolean {
        if (secondaryPath.size <= 1) return false
        secondaryLastLeftUri = secondaryPath.lastOrNull()?.uri
        secondaryPath = secondaryPath.dropLast(1)
        secondarySelection = emptySet()
        refreshSecondary(reportFailure = true)
        return true
    }

    fun toggleSecondarySelection(entry: FileEntry) {
        secondarySelection = if (entry.uri in secondarySelection) secondarySelection - entry.uri else secondarySelection + entry.uri
    }

    fun mirrorSecondaryToPrimary() {
        val root = _currentRoot.value ?: return
        secondaryLastLeftUri = null
        _secondaryRoot.value = root
        secondaryPath = navigationPath
        secondarySelection = emptySet()
        refreshSecondary()
    }

    fun copySelectedToSecondary(mode: ClipboardMode) {
        val target = secondaryPath.lastOrNull() ?: return
        val items = selectedEntries()
        if (items.isEmpty()) return
        runDirectTransfer(items, mode, target.uri)
    }

    fun copySecondaryToPrimary(mode: ClipboardMode) {
        val target = navigationPath.lastOrNull() ?: return
        val items = _secondaryEntries.value.filter { it.uri in secondarySelection }
        if (items.isEmpty()) return
        runDirectTransfer(items, mode, target.uri)
    }

    private fun runDirectTransfer(items: List<FileEntry>, mode: ClipboardMode, destination: Uri) {
        if (taskRunning) {
            showMessage(_settings.value.language.resolved().t("task_running"))
            return
        }
        val task = FileTask(id = nextTaskId++, type = if (mode == ClipboardMode.MOVE) TaskType.MOVE else TaskType.COPY, entries = items)
        runPasteTask(task, destination)
    }

    fun clearSecondarySelection() { secondarySelection = emptySet() }

    fun updateSecondarySelection(uris: Set<Uri>) { secondarySelection = uris }

    fun toggleActivePane() {
        secondaryActive = !secondaryActive
    }

    fun refreshSecondary(reportFailure: Boolean = false) {
        val location = secondaryPath.lastOrNull() ?: run { _secondaryEntries.value = emptyList(); return }
        val pathKey = browsePathKey(secondaryPath)
        if (pathKey != secondaryLoadedPathKey) {
            secondaryLoadedPathKey = pathKey
            _secondaryEntries.value = emptyList()
        }
        secondaryLoadingJob?.cancel()
        secondaryLoadingJob = viewModelScope.launch {
            secondaryLoading = true
            val remote = SmbUri.isSmb(location.uri)
            _secondaryEntries.value = try {
                if (remote) {
                    smbRepository.list(location.uri, sortOption, ascending, _settings.value.showHidden)
                } else {
                    fileRepository.list(location.uri, sortOption, ascending, _settings.value.showHidden)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if (reportFailure) showMessage(if (remote) connectionMessage(error) else readFailureMessage(error))
                emptyList()
            }
            secondaryLoading = false
        }
    }

    fun refreshBoth(reportFailure: Boolean = false) {
        refresh(reportFailure)
        refreshSecondary(reportFailure)
    }

    fun updateSearch(query: String) {
        searchQuery = query
        val generation = ++searchGeneration
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            _searchPath.value = null
            isLoading = false
            return
        }
        val root = navigationPath.lastOrNull() ?: _currentRoot.value ?: return
        _searchResults.value = emptyList()
        _searchPath.value = root.uri.path ?: root.uri.toString()
        loadingJob?.cancel()
        loadingJob = viewModelScope.launch {
            isLoading = true
            var lastPathAt = 0L
            var lastResultAt = 0L
            val liveResults = mutableListOf<FileEntry>()
            val result = try {
                if (SmbUri.isSmb(root.uri)) {
                    smbRepository.search(root.uri, query, _settings.value.showHidden)
                } else {
                    fileRepository.search(root.uri, query, _settings.value.showHidden,
                        onPath = { path ->
                            if (generation == searchGeneration) {
                                val now = System.currentTimeMillis()
                                if (now - lastPathAt >= 100L) {
                                    lastPathAt = now
                                    _searchPath.value = path
                                }
                            }
                        },
                        onResult = { entry ->
                            if (generation == searchGeneration) {
                                liveResults += entry
                                val now = System.currentTimeMillis()
                                if (now - lastResultAt >= 100L) {
                                    lastResultAt = now
                                    _searchResults.value = liveResults.toList()
                                }
                            }
                        },
                        isActive = { generation == searchGeneration }
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if (generation == searchGeneration) showMessage(connectionMessage(error))
                emptyList()
            }
            if (generation == searchGeneration) {
                _searchResults.value = result
                _searchPath.value = null
                isLoading = false
            }
        }
    }

    fun setSearchActive(value: Boolean) {
        isSearching = value
        if (!value) {
            searchGeneration++
            searchQuery = ""
            _searchResults.value = emptyList()
            _searchPath.value = null
            isLoading = false
        }
    }

    fun toggleSelection(entry: FileEntry) {
        selection = if (entry.uri in selection) selection - entry.uri else selection + entry.uri
    }

    fun selectAll() {
        val visible = if (isSearching) _searchResults.value else _entries.value
        selection = visible.map { it.uri }.toSet()
    }
    fun clearSelection() { selection = emptySet() }
    fun isSelected(entry: FileEntry) = entry.uri in selection
    fun selectedEntries(): List<FileEntry> {
        val known = (_entries.value + _searchResults.value + recentItems).distinctBy { it.uri }.associateBy { it.uri }
        return selection.map { uri -> known[uri] ?: entryFromUri(uri) }
    }

    private fun entryFromUri(uri: Uri): FileEntry {
        val name = uri.lastPathSegment?.substringAfterLast('/').orEmpty().ifBlank { uri.toString() }
        val isDirectory = !name.contains('.')
        return FileEntry(
            uri = uri,
            name = name,
            mimeType = null,
            isDirectory = isDirectory,
            size = 0L,
            lastModified = 0L,
            childCount = 0
        )
    }

    fun setSort(option: SortOption) {
        if (option == sortOption) ascending = !ascending else { sortOption = option; ascending = true }
        viewModelScope.launch { settingsRepository.update(_settings.value.copy(sortOption = sortOption, sortAscending = ascending)) }
        refresh()
    }

    fun updateAscending(value: Boolean) {
        ascending = value
        viewModelScope.launch { settingsRepository.update(_settings.value.copy(sortOption = sortOption, sortAscending = value)) }
        refresh()
    }

    fun setViewMode(mode: ViewMode) = updateSettings(_settings.value.copy(viewMode = mode))
    fun toggleHidden() = updateSettings(_settings.value.copy(showHidden = !_settings.value.showHidden))
    fun updateSettings(value: AppSettings) = viewModelScope.launch { settingsRepository.update(value) }

    private fun isSecondaryActive(): Boolean = _settings.value.dualPane && secondaryActive && secondaryPath.isNotEmpty()

    private fun activeLocation(): RootLocation? = (if (isSecondaryActive()) secondaryPath else navigationPath).lastOrNull()

    private fun refreshActivePane() {
        if (isSecondaryActive()) refreshSecondary() else refresh()
    }

    fun createFolder(name: String) {
        val location = activeLocation() ?: return
        viewModelScope.launch {
            val result = if (SmbUri.isSmb(location.uri)) {
                smbRepository.createFolder(location.uri, name)
            } else {
                fileRepository.createFolder(location.uri, name)
            }
            if (result.success) showOperationMessage(result.message) else showMessage(result.message)
            if (result.success) refreshActivePane()
        }
    }

    fun createFile(name: String) {
        val location = activeLocation() ?: return
        viewModelScope.launch {
            val result = if (SmbUri.isSmb(location.uri)) {
                smbRepository.createFile(location.uri, name)
            } else {
                fileRepository.createFile(location.uri, name)
            }
            if (result.success) showOperationMessage(result.message) else showMessage(result.message)
            if (result.success) refreshActivePane()
        }
    }

    suspend fun saveIncoming(uris: List<Uri>, destinationUri: Uri): OperationResult? {
        if (uris.isEmpty()) return OperationResult(false, "Nothing to save")
        val language = _settings.value.language.resolved()
        val label = language.t("saving")
        copyProgressNotifier.start(label, label)
        val onProgress: (Long, Long, Int, Int) -> Unit = { done, total, itemsDone, itemsTotal ->
            copyProgressNotifier.update(label, label, done, total, itemsDone, itemsTotal)
        }
        val result = try {
            if (SmbUri.isSmb(destinationUri)) {
                smbRepository.saveExternal(uris, destinationUri, onProgress)
            } else {
                fileRepository.saveExternal(uris, destinationUri, onProgress)
            }
        } catch (error: Throwable) {
            copyProgressNotifier.finish(false, language.t("transfer_failed"), error.message.orEmpty())
            throw error
        }
        copyProgressNotifier.finish(result.success, language.t(if (result.success) "transfer_complete" else "transfer_failed"), result.message)
        if (result.success) showOperationMessage(result.message) else showMessage(result.message)
        if (result.success) refresh()
        return result
    }

    fun rename(entry: FileEntry, name: String) = viewModelScope.launch {
        val result = if (SmbUri.isSmb(entry.uri)) {
            smbRepository.rename(entry, name)
        } else {
            fileRepository.rename(entry, name)
        }
        if (result.success && name.startsWith(".") && !_settings.value.showHidden) {
            val updated = _settings.value.copy(showHidden = true)
            settingsRepository.update(updated)
            _settings.value = updated
            showOperationMessage("Renamed; hidden files are now shown")
        } else {
            if (result.success) showOperationMessage(result.message) else showMessage(result.message)
        }
        if (result.success) { clearSelection(); refresh() }
    }

    fun renameSelected(baseName: String) {
        val base = baseName.trim()
        if (base.isBlank() || base.contains('/') || base.contains(File.separator)) {
            showMessage("Enter a valid name")
            return
        }
        val items = selectedEntries()
        if (items.isEmpty()) return
        viewModelScope.launch {
            var renamed = 0
            var failed = 0
            var counter = 0
            items.forEach { entry ->
                var done = false
                var attempts = 0
                val extension = if (entry.isDirectory) "" else entry.name.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" }
                val stem = if (entry.isDirectory) base else base.substringBeforeLast('.', base)
                while (!done && attempts < 50) {
                    val candidate = (if (counter == 0) stem else "$stem ($counter)") + extension
                    if (entry.name == candidate) {
                        renamed++
                        counter++
                        done = true
                    } else {
                        val result = if (SmbUri.isSmb(entry.uri)) smbRepository.rename(entry, candidate) else fileRepository.rename(entry, candidate)
                        when {
                            result.success -> { renamed++; counter++; done = true }
                            result.message.contains("already exists", ignoreCase = true) -> { counter++; attempts++ }
                            else -> { failed++; done = true }
                        }
                    }
                }
                if (!done) failed++
            }
            val message = if (failed == 0) "Renamed $renamed item(s)" else "Renamed $renamed item(s); $failed failed"
            if (failed == 0) showOperationMessage(message) else showMessage(message)
            clearSelection()
            refresh()
        }
    }

    fun extractSelected(entries: List<FileEntry> = selectedEntries()) {
        val archives = entries.filter { it.isZipContainer() }
        if (archives.isEmpty()) return
        extractTargets = archives
    }

    fun cancelExtractRequest() { extractTargets = emptyList() }

    fun confirmExtract(destination: Uri?, intoSubdirectory: Boolean, deferToTaskList: Boolean = false) {
        val archives = extractTargets
        extractTargets = emptyList()
        if (archives.isEmpty()) return
        val target = destination ?: navigationPath.lastOrNull()?.uri ?: return
        if (deferToTaskList) {
            enqueueTask(TaskType.EXTRACT, archives, intoSubdirectory = intoSubdirectory)
        } else {
            executeExtractNow(archives, target, intoSubdirectory)
        }
    }

    fun confirmExtract(intoSubdirectory: Boolean) = confirmExtract(null, intoSubdirectory)

    private fun executeExtractNow(archives: List<FileEntry>, destination: Uri, intoSubdirectory: Boolean) {
        val placeholder = FileTask(
            id = -1L,
            type = TaskType.EXTRACT,
            entries = archives,
            destination = destination,
            intoSubdirectory = intoSubdirectory
        )
        clearSelection()
        runExtractTask(placeholder, destination)
    }

    fun compressSelected(archiveName: String, options: ArchiveOptions, entries: List<FileEntry> = selectedEntries()) {
        if (entries.isEmpty()) return
        enqueueTask(TaskType.COMPRESS, entries, archiveName, options)
    }

    private fun enqueueTask(
        type: TaskType,
        items: List<FileEntry>,
        archiveName: String? = null,
        options: ArchiveOptions? = null,
        destination: Uri? = null,
        intoSubdirectory: Boolean = true
    ) {
        val task = FileTask(
            id = nextTaskId++,
            type = type,
            entries = items,
            archiveName = archiveName,
            archiveOptions = options,
            destination = destination,
            intoSubdirectory = intoSubdirectory
        )
        _tasks.value = _tasks.value + task
        activeTaskId = task.id
        clearSelection()
        showOperationMessage(_settings.value.language.resolved().t("tasks_added"))
    }

    fun updateSelection(uris: Set<Uri>) { selection = uris }

    fun setActiveTask(id: Long) { activeTaskId = id }

    fun removeTask(id: Long) {
        _tasks.value = _tasks.value.filterNot { it.id == id }
        if (activeTaskId == id) activeTaskId = _tasks.value.lastOrNull()?.id
    }

    fun cancelTask(id: Long) {
        val task = _tasks.value.firstOrNull { it.id == id }
        if (taskRunning && (activeTaskId == id || task?.state == TaskState.RUNNING)) {
            taskJob?.cancel()
            taskJob = null
            taskRunning = false
            isLoading = false
            clearOperationProgress()
            showMessage("Task cancelled")
        }
        removeTask(id)
    }

    fun cancelRunningTask() {
        if (!taskRunning) {
            clearOperationProgress()
            return
        }
        taskJob?.cancel()
        taskJob = null
        taskRunning = false
        isLoading = false
        clearOperationProgress()
        _tasks.value.firstOrNull { it.state == TaskState.RUNNING }?.let { removeTask(it.id) }
        showMessage("Task cancelled")
    }

    fun clearTasks() {
        _tasks.value = emptyList()
        activeTaskId = null
    }

    fun minimizeOperation() { operationMinimized = true }
    fun restoreOperation() { operationMinimized = false }
    private fun clearOperationProgress() {
        operationProgress = null
        operationMinimized = false
    }

    private fun updateTask(id: Long, transform: (FileTask) -> FileTask) {
        _tasks.value = _tasks.value.map { if (it.id == id) transform(it) else it }
    }

    fun openArchive(entry: FileEntry, password: String = "") {
        viewModelScope.launch {
            archivePasswordTarget = null
            isLoading = true
            val source = materialize(entry)
            if (source == null) {
                isLoading = false
                showMessage("Archive is not available")
                return@launch
            }
            val directory = File(getApplication<Application>().cacheDir, "archives/${entry.uri.hashCode()}")
            directory.deleteRecursively()
            directory.mkdirs()
            val result = advancedToolsRepository.extractArchive(source.uri, Uri.fromFile(directory), password)
            isLoading = false
            if (!result.success) {
                if (password.isBlank()) archivePasswordTarget = entry else showMessage(result.message)
                return@launch
            }
            navigationDirection = NavigationDirection.FORWARD
            archiveStack.addLast(ArchiveReturn(_currentRoot.value, navigationPath, source.uri, Uri.fromFile(directory)))
            val location = RootLocation(Uri.fromFile(directory), entry.name)
            _currentRoot.value = location
            navigationPath = listOf(location)
            selection = emptySet()
            searchQuery = ""
            isSearching = false
            destination = AppDestination.BROWSE
            refresh()
        }
    }

    fun cancelArchivePassword() {
        archivePasswordTarget = null
    }

    fun openArchiveWithPassword(password: String) {
        val target = archivePasswordTarget ?: return
        archivePasswordTarget = null
        openArchive(target, password)
    }

    fun hasReturnDestination(): Boolean = returnDestination != null

    fun leaveBrowseToPrevious(): Boolean {
        val target = returnDestination ?: return false
        returnDestination = null
        destination = target
        return true
    }

    private fun repackArchive(state: ArchiveReturn) {
        val archiveUri = state.archiveUri ?: return
        val directoryUri = state.directoryUri ?: return
        viewModelScope.launch { advancedToolsRepository.repackArchive(directoryUri, archiveUri) }
    }

    private fun flushArchives() {
        while (archiveStack.isNotEmpty()) repackArchive(archiveStack.removeLast())
    }

    fun isInsideArchive(): Boolean = archiveStack.isNotEmpty() && navigationPath.size == 1

    fun leaveArchive(): Boolean {
        if (archiveStack.isEmpty()) return false
        navigationDirection = NavigationDirection.BACK
        val state = archiveStack.removeLast()
        repackArchive(state)
        _currentRoot.value = state.root
        navigationPath = state.path
        selection = emptySet()
        searchQuery = ""
        isSearching = false
        refresh()
        return true
    }

    fun deleteFromStorage(entry: FileEntry) = viewModelScope.launch {
        val result = if (SmbUri.isSmb(entry.uri)) smbRepository.delete(listOf(entry)) else fileRepository.delete(listOf(entry))
        showMessage(result.message)
        refresh()
        refreshStorage()
    }

    fun deleteSelected() = delete(selectedEntries())
    fun delete(entries: List<FileEntry>) = viewModelScope.launch {
        val smbEntries = entries.filter { SmbUri.isSmb(it.uri) }
        val localEntries = entries.filterNot { SmbUri.isSmb(it.uri) }
        val results = mutableListOf<OperationResult>()
        if (smbEntries.isNotEmpty()) results += smbRepository.delete(smbEntries)
        if (localEntries.isNotEmpty()) results += fileRepository.delete(localEntries)
        val result = results.firstOrNull { !it.success } ?: results.firstOrNull() ?: OperationResult(true, "Nothing to delete")
        if (results.all { it.success }) showOperationMessage(result.message) else showMessage(result.message)
        if (results.all { it.success }) {
            clearSelection()
            clearSecondarySelection()
            refreshActivePane()
        }
    }

    fun copySelected(mode: ClipboardMode) {
        val items = selectedEntries()
        if (items.isEmpty()) return
        enqueueTask(if (mode == ClipboardMode.MOVE) TaskType.MOVE else TaskType.COPY, items)
    }

    fun activeTask(): FileTask? = _tasks.value.firstOrNull { it.id == activeTaskId }

    fun runTask(id: Long) {
        val task = _tasks.value.firstOrNull { it.id == id } ?: return
        val location = activeLocation() ?: return
        if (taskRunning) return
        if (task.type == TaskType.COMPRESS) {
            runCompressTask(task, location.uri)
        } else if (task.type == TaskType.EXTRACT) {
            runExtractTask(task, location.uri)
        } else {
            runPasteTask(task, location.uri)
        }
    }

    fun paste() {
        activeTask()?.let { runTask(it.id) }
    }

    private fun runCompressTask(task: FileTask, destination: Uri) {
        taskJob = viewModelScope.launch {
            taskRunning = true
            updateTask(task.id) { it.copy(state = TaskState.RUNNING) }
            isLoading = true
            operationMinimized = false
            operationProgress = OperationProgress(_settings.value.language.resolved().t("compress"), task.archiveName.orEmpty(), 0L, 0L, 0, task.entries.size)
            val prepared = task.entries.map { entry ->
                if (fileRepository.needsElevation(entry.uri) || entry.uri.scheme == ContentResolver.SCHEME_CONTENT) materialize(entry) ?: entry else entry
            }
            val result = advancedToolsRepository.compressArchive(prepared, destination, task.archiveName.orEmpty(), task.archiveOptions ?: ArchiveOptions())
            isLoading = false
            taskRunning = false
            clearOperationProgress()
            if (result.success) showOperationMessage(result.message) else showMessage(result.message)
            if (result.success) {
                removeTask(task.id)
                refreshDestination(destination)
            } else {
                updateTask(task.id) { it.copy(state = TaskState.FAILED, detail = result.message) }
            }
        }
    }

    private fun runExtractTask(task: FileTask, destination: Uri) {
        taskJob = viewModelScope.launch {
            taskRunning = true
            updateTask(task.id) { it.copy(state = TaskState.RUNNING) }
            isLoading = true
            operationMinimized = false
            operationProgress = OperationProgress(_settings.value.language.resolved().t("extract"), "", 0L, 0L, 0, task.entries.size)
            var extracted = 0
            val failures = mutableListOf<String>()
            task.entries.forEachIndexed { index, archive ->
                operationProgress = OperationProgress(_settings.value.language.resolved().t("extract"), archive.name, 0L, 0L, index, task.entries.size)
                val local = if (needsMaterialize(archive)) materialize(archive) ?: archive else archive
                val result = advancedToolsRepository.extractArchive(
                    local.uri,
                    destination,
                    intoSubdirectory = task.intoSubdirectory
                )
                if (result.success) extracted++ else failures += result.message
            }
            isLoading = false
            taskRunning = false
            clearOperationProgress()
            val failed = failures.size
            val message = if (failed == 0) "Extracted $extracted archive(s)" else "Extracted $extracted archive(s); $failed failed"
            if (failed == 0) showOperationMessage(message) else showMessage(message)
            if (failed == 0) {
                if (task.id >= 0L) removeTask(task.id)
                refreshDestination(destination)
            } else if (task.id >= 0L) {
                updateTask(task.id) { it.copy(state = TaskState.FAILED, detail = failures.first()) }
            }
        }
    }

    fun resolvePasteConflict(overwrite: Boolean) {
        val prompt = pasteConflictPrompt ?: return
        pasteConflictPrompt = null
        runPasteTask(prompt.task, prompt.destination, overwrite)
    }

    fun dismissPasteConflict() { pasteConflictPrompt = null }

    private fun runPasteTask(task: FileTask, destination: Uri, conflictResolution: Boolean? = null) {
        val content = ClipboardState(task.entries, if (task.type == TaskType.MOVE) ClipboardMode.MOVE else ClipboardMode.COPY)
        taskJob = viewModelScope.launch {
            if (conflictResolution == null && !SmbUri.isSmb(destination)) {
                val conflicts = withContext(Dispatchers.IO) { fileRepository.findFileConflicts(task.entries, destination) }
                if (conflicts.isNotEmpty()) {
                    pasteConflictPrompt = PasteConflictPrompt(task, destination, conflicts)
                    return@launch
                }
            }
            if (conflictResolution == true) {
                withContext(Dispatchers.IO) { fileRepository.deleteFileConflicts(task.entries, destination) }
            }
            taskRunning = true
            updateTask(task.id) { it.copy(state = TaskState.RUNNING) }
            isLoading = true
            val moving = content.mode == ClipboardMode.MOVE
            val language = _settings.value.language.resolved()
            val label = language.t(if (moving) "moving" else "copying")
            copyProgressNotifier.start(label, label)
            operationMinimized = false
            operationProgress = OperationProgress(label, "", 0L, 0L, 0, content.entries.size)
            var notifierFailure: String? = null
            val onProgress: (Long, Long, Int, Int) -> Unit = { done, total, itemsDone, itemsTotal ->
                copyProgressNotifier.update(label, label, done, total, itemsDone, itemsTotal)
                operationProgress = OperationProgress(label, "", done, total, itemsDone, itemsTotal)
            }
            val smbEntries = content.entries.filter { SmbUri.isSmb(it.uri) }
            val localEntries = content.entries.filterNot { SmbUri.isSmb(it.uri) }
            val destinationIsSmb = SmbUri.isSmb(destination)
            val results = mutableListOf<OperationResult>()
            try {
                if (SmbUri.isSmb(destination) || smbEntries.isNotEmpty()) {
                    if (SmbUri.isSmb(destination)) {
                        val forSmb = smbEntries + localEntries
                        results += smbRepository.paste(content.copy(entries = forSmb), destination, onProgress)
                    } else {
                        results += smbRepository.paste(content.copy(entries = smbEntries), destination, onProgress)
                    }
                }
                if (!destinationIsSmb && localEntries.isNotEmpty()) {
                    results += fileRepository.paste(content.copy(entries = localEntries), destination, onProgress)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                notifierFailure = error.message
            }
            isLoading = false
            taskRunning = false
            clearOperationProgress()
            val result = when {
                results.isEmpty() -> OperationResult(false, "No items were pasted")
                results.any { it.success } -> OperationResult(true, results.first { it.success }.message)
                else -> results.first()
            }
            if (notifierFailure != null) {
                copyProgressNotifier.finish(false, language.t("transfer_failed"), notifierFailure)
            } else {
                copyProgressNotifier.finish(result.success, language.t(if (result.success) "transfer_complete" else "transfer_failed"), result.message)
            }
            if (result.success) showOperationMessage(result.message) else showMessage(result.message)
            if (result.success) {
                removeTask(task.id)
                refreshDestination(destination)
            } else {
                updateTask(task.id) { it.copy(state = TaskState.FAILED, detail = result.message) }
            }
        }
    }

    fun currentLocationPath(): String {
        val location = activeLocation() ?: return ""
        return if (location.uri.scheme == ContentResolver.SCHEME_FILE) location.uri.path ?: location.uri.toString()
        else location.uri.toString()
    }

    fun toggleBookmark(location: RootLocation) = viewModelScope.launch { settingsRepository.toggleBookmark(location) }
    fun toggleFileFavorite(entry: FileEntry) = viewModelScope.launch { settingsRepository.toggleFileFavorite(RootLocation(entry.uri, entry.name)) }
    fun toggleFileFavorite(location: RootLocation) = viewModelScope.launch { settingsRepository.toggleFileFavorite(location) }
    fun isFileFavorite(entry: FileEntry) = _fileFavorites.value.any { it.uri == entry.uri }
    fun isBookmarked(location: RootLocation) = _bookmarks.value.any { it.uri == location.uri }

    fun setInstalling(value: Boolean) { installInProgress = value }
    fun markInstallCompleted(value: Boolean) { installCompleted = value }
    fun showInfo(entry: FileEntry) {
        pendingInfo = entry
        fileInfo = null
        fileInfoLoading = true
        fileInfoJob?.cancel()
        fileInfoJob = viewModelScope.launch {
            val info = try {
                fileRepository.info(entry)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                null
            }
            if (pendingInfo?.uri == entry.uri) {
                fileInfo = info
                fileInfoLoading = false
            }
        }
    }

    fun dismissInfo() {
        fileInfoJob?.cancel()
        pendingInfo = null
        fileInfo = null
        fileInfoLoading = false
    }
    fun showMessage(value: String) { message = value }
    private fun showOperationMessage(value: String) {
        if (_settings.value.showOperationMessages) showMessage(value)
    }
    fun consumeMessage() { message = null }

    private fun connectionMessage(error: Throwable): String {
        val language = _settings.value.language.resolved()
        val detail = error.message?.trim().orEmpty()
        val base = language.t("connection_failed")
        return if (detail.isEmpty()) base else "$base · ${language.t("connection_failed_detail")}"
    }

    private fun readFailureMessage(error: Throwable): String {
        val language = _settings.value.language.resolved()
        val detail = error.message?.trim().orEmpty()
        return if (detail.isEmpty()) language.t("read_failed") else "$detail"
    }

    fun openBuiltInTool(entry: FileEntry): Boolean = when {
        entry.isApkPackage() -> { inspectApk(entry); recordOpened(entry); true }
        entry.isImageFile() -> showImage(entry)
        entry.isVideoFile() || entry.isAudioFile() -> { mediaPreview = entry; recordOpened(entry); true }
        entry.isZipContainer() -> { openArchive(entry); recordOpened(entry); true }
        entry.isShellScript() -> { scriptTarget = entry; recordOpened(entry); true }
        entry.isEditableText() -> { openTextEditor(entry); recordOpened(entry); true }
        else -> false
    }

    private fun needsMaterialize(entry: FileEntry): Boolean =
        SmbUri.isSmb(entry.uri) || (fileRepository.needsElevation(entry.uri) && fileRepository.canElevate())

    fun openEntry(entry: FileEntry, onOpenFile: (FileEntry) -> Unit) {
        if (!needsMaterialize(entry) || entry.isDirectory) {
            if (!openBuiltInTool(entry)) { recordOpened(entry); onOpenFile(entry) }
            return
        }
        viewModelScope.launch {
            isLoading = true
            val local = materialize(entry)
            isLoading = false
            if (local == null) { showMessage("Could not open ${entry.name}"); return@launch }
            if (!openBuiltInTool(local)) { recordOpened(entry); onOpenFile(local) }
        }
    }

    private suspend fun materialize(entry: FileEntry): FileEntry? {
        val safeName = entry.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val app = getApplication<Application>()
        if (fileRepository.needsElevation(entry.uri)) {
            if (!fileRepository.canElevate()) return null
            val directory = app.externalCacheDir ?: app.cacheDir
            val target = File(directory, "${entry.uri.hashCode()}_$safeName")
            target.delete()
            if (!fileRepository.copyToLocalCopy(entry.uri, target)) return null
            return entry.copy(uri = Uri.fromFile(target))
        }
        if (entry.uri.scheme == ContentResolver.SCHEME_CONTENT) {
            val target = File(app.cacheDir, safeName)
            val copied = runCatching {
                getApplication<Application>().contentResolver.openInputStream(entry.uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                target.exists()
            }.getOrDefault(false)
            return if (copied) entry.copy(uri = Uri.fromFile(target)) else null
        }
        if (!SmbUri.isSmb(entry.uri)) return entry
        val target = File(app.cacheDir, safeName)
        val language = _settings.value.language.resolved()
        val label = language.t("downloading")
        copyProgressNotifier.start(label, label)
        val ok = smbRepository.copyToLocal(entry.uri, target) { done, total, itemsDone, itemsTotal ->
            copyProgressNotifier.update(label, label, done, total, itemsDone, itemsTotal)
        }
        copyProgressNotifier.finish(ok, language.t(if (ok) "transfer_complete" else "transfer_failed"), entry.name)
        if (!ok || !target.exists()) return null
        return entry.copy(uri = Uri.fromFile(target))
    }

    private val thumbnailCache = mutableMapOf<String, File>()

    fun thumbnailSource(entry: FileEntry): File? {
        if (!entry.isThumbnailSafe()) return null
        if (needsMaterialize(entry)) return thumbnailCache[entry.uri.toString()]
        return entry.uri.path?.let(::File)
    }

    fun loadThumbnail(entry: FileEntry) {
        if (!entry.isThumbnailSafe()) return
        if (!needsMaterialize(entry)) return
        val key = entry.uri.toString()
        if (thumbnailCache.containsKey(key)) return
        viewModelScope.launch {
            val local = materialize(entry) ?: return@launch
            local.uri.path?.let { thumbnailCache[key] = File(it) }
            thumbnailVersion++
        }
    }

    var thumbnailVersion by mutableStateOf(0)
        private set

    private fun activeVisibleEntries(): List<FileEntry> {
        if (isSearching && searchQuery.isNotBlank()) return _searchResults.value
        return if (isSecondaryActive()) _secondaryEntries.value else _entries.value
    }

    private fun selectImage(entry: FileEntry, siblings: List<FileEntry>, index: Int) {
        imageSiblings = siblings
        imageIndex = index
        imageJob?.cancel()
        if (needsMaterialize(entry)) {
            imageJob = viewModelScope.launch {
                val local = materialize(entry)
                if (local != null) imagePreview = local
            }
        } else {
            imagePreview = entry
        }
    }

    fun showImage(entry: FileEntry): Boolean {
        if (!entry.isSafeImagePreview()) return false
        imageDirection = 0
        recordOpened(entry)
        val siblings = activeVisibleEntries().filter { !it.isDirectory && it.isSafeImagePreview() }
        val index = siblings.indexOfFirst { it.uri == entry.uri }
        if (index >= 0) selectImage(entry, siblings, index) else selectImage(entry, listOf(entry), 0)
        return true
    }

    fun showAdjacentImage(offset: Int) {
        val targetIndex = imageIndex + offset
        if (targetIndex !in imageSiblings.indices) return
        imageDirection = offset
        val target = imageSiblings[targetIndex]
        recordOpened(target)
        selectImage(target, imageSiblings, targetIndex)
    }

    fun inspectApk(entry: FileEntry) {
        apkTarget = entry
        apkMetadata = null
        apkBundlePackages = emptyList()
        apkSelectedPackages = emptySet()
        apkLoading = true
        installCompleted = false
        viewModelScope.launch {
            val local = if (needsMaterialize(entry)) materialize(entry) else entry
            if (local == null) {
                apkLoading = false
                apkTarget = null
                return@launch
            }
            apkTarget = local
            val result = apkRepository.inspect(local)
            val packages = if (local.extension != "apk") apkRepository.listBundleApks(local) else emptyList()
            val base = packages.firstOrNull { it.equals("base.apk", ignoreCase = true) }
                ?: packages.firstOrNull { it.contains("base", ignoreCase = true) }
                ?: packages.firstOrNull()
            apkBundlePackages = packages.sortedWith(compareBy<String>({ if (it == base) 0 else 1 }, { it.lowercase() }))
            apkSelectedPackages = packages.toSet()
            apkLoading = false
            apkMetadata = result.metadata
            result.message?.let(::showMessage)
            if (result.metadata == null) apkTarget = null
        }
    }

    fun toggleApkPackage(name: String) {
        val base = apkBundlePackages.firstOrNull { it.equals("base.apk", ignoreCase = true) }
            ?: apkBundlePackages.firstOrNull { it.contains("base", ignoreCase = true) }
            ?: apkBundlePackages.firstOrNull()
        if (name == base) return
        apkSelectedPackages = if (name in apkSelectedPackages) apkSelectedPackages - name else apkSelectedPackages + name
    }

    fun promptApkInstall(files: List<FileEntry>, profiles: List<AndroidUserProfile>, selected: Set<Int>) {
        apkInstallPrompt = ApkInstallPrompt(files, profiles, selected)
    }

    fun dismissApkInstallPrompt() { apkInstallPrompt = null }

    fun dismissApk() {
        apkTarget = null
        apkMetadata = null
        apkBundlePackages = emptyList()
        apkSelectedPackages = emptySet()
        apkLoading = false
        installCompleted = false
    }

    fun dismissScriptDialog() { scriptTarget = null }

    fun editScript(entry: FileEntry) {
        scriptTarget = null
        openTextEditor(entry)
    }

    private fun editorDraftFile() = File(getApplication<Application>().filesDir, "editor_draft.json")

    private fun deleteEditorDraft() {
        runCatching { editorDraftFile().delete() }
    }

    fun persistEditorDraft() {
        val target = editorTarget
        if (target == null) { deleteEditorDraft(); return }
        runCatching {
            val json = JSONObject()
            json.put("uri", target.uri.toString())
            json.put("name", target.name)
            json.put("mime", target.mimeType)
            json.put("directory", target.isDirectory)
            json.put("size", target.size)
            json.put("modified", target.lastModified)
            json.put("text", editorText)
            json.put("format", editorFormat)
            json.put("selectionStart", editorSelectionStart)
            json.put("selectionEnd", editorSelectionEnd)
            editorDraftFile().writeText(json.toString())
        }
    }

    private fun restoreEditorDraft() {
        val file = editorDraftFile()
        if (!file.exists()) return
        runCatching {
            val json = JSONObject(file.readText())
            val uri = Uri.parse(json.getString("uri"))
            val target = FileEntry(
                uri = uri,
                name = json.optString("name", uri.lastPathSegment ?: "file"),
                mimeType = if (json.has("mime") && !json.isNull("mime")) json.getString("mime") else null,
                isDirectory = false,
                size = json.optLong("size", 0L),
                lastModified = json.optLong("modified", 0L)
            )
            editorTarget = target
            editorText = json.optString("text", "")
            editorFormat = json.optString("format", target.detectedEditorFormat())
            editorSelectionStart = json.optInt("selectionStart", 0).coerceIn(0, editorText.length)
            editorSelectionEnd = json.optInt("selectionEnd", 0).coerceIn(0, editorText.length)
            editorLoading = false
        }
    }

    fun openTextEditor(entry: FileEntry) {
        deleteEditorDraft()
        editorTarget = entry
        editorText = ""
        editorFormat = entry.detectedEditorFormat()
        editorSelectionStart = 0
        editorSelectionEnd = 0
        editorUndoStack = emptyList()
        editorRedoStack = emptyList()
        editorLoading = true
        viewModelScope.launch {
            val local = if (needsMaterialize(entry)) materialize(entry) else entry
            if (local == null) {
                editorLoading = false
                editorTarget = null
                return@launch
            }
            editorTarget = local
            val result = advancedToolsRepository.readText(local.uri)
            editorLoading = false
            result.text?.let { editorText = it }
            result.message?.let(::showMessage)
            if (result.text == null) editorTarget = null
        }
    }

    fun updateEditorValue(value: String, selectionStart: Int, selectionEnd: Int) {
        if (value == editorText) {
            editorSelectionStart = selectionStart.coerceIn(0, value.length)
            editorSelectionEnd = selectionEnd.coerceIn(0, value.length)
            return
        }
        editorUndoStack = (editorUndoStack + EditorSnapshot(editorText, editorSelectionStart, editorSelectionEnd)).takeLast(100)
        editorRedoStack = emptyList()
        editorText = value
        editorSelectionStart = selectionStart.coerceIn(0, value.length)
        editorSelectionEnd = selectionEnd.coerceIn(0, value.length)
    }

    fun undoEditor() {
        val previous = editorUndoStack.lastOrNull() ?: return
        editorUndoStack = editorUndoStack.dropLast(1)
        editorRedoStack = editorRedoStack + EditorSnapshot(editorText, editorSelectionStart, editorSelectionEnd)
        editorText = previous.text
        editorSelectionStart = previous.selectionStart.coerceIn(0, previous.text.length)
        editorSelectionEnd = previous.selectionEnd.coerceIn(0, previous.text.length)
    }

    fun redoEditor() {
        val next = editorRedoStack.lastOrNull() ?: return
        editorRedoStack = editorRedoStack.dropLast(1)
        editorUndoStack = editorUndoStack + EditorSnapshot(editorText, editorSelectionStart, editorSelectionEnd)
        editorText = next.text
        editorSelectionStart = next.selectionStart.coerceIn(0, next.text.length)
        editorSelectionEnd = next.selectionEnd.coerceIn(0, next.text.length)
    }

    fun updateEditorFormat(value: String) { editorFormat = value }
    fun dismissEditor() {
        deleteEditorDraft()
        editorTarget = null
        editorText = ""
        editorFormat = "Text"
        editorSelectionStart = 0
        editorSelectionEnd = 0
        editorUndoStack = emptyList()
        editorRedoStack = emptyList()
        editorLoading = false
    }

    fun saveEditorAs(name: String) = saveEditorCopy(name, switchTarget = true)
    fun exportEditorAs(name: String) = saveEditorCopy(name, switchTarget = false)

    private fun saveEditorCopy(name: String, switchTarget: Boolean) {
        val target = editorTarget ?: return
        val clean = name.trim()
        if (clean.isBlank() || clean.contains('/') || clean.contains(File.separator)) {
            showMessage("Enter a valid file name")
            return
        }
        viewModelScope.launch {
            editorLoading = true
            var savedEntry: FileEntry? = null
            val result = try {
                if (target.uri.scheme == ContentResolver.SCHEME_FILE) {
                    val source = File(target.uri.path.orEmpty())
                    val destination = File(source.parentFile, clean)
                    if (destination.absolutePath == source.absolutePath) {
                        destination.writeText(editorText, Charsets.UTF_8)
                        OperationResult(true, "Saved as $clean")
                    } else if (destination.exists()) {
                        OperationResult(false, "An item with that name already exists")
                    } else {
                        destination.writeText(editorText, Charsets.UTF_8)
                        savedEntry = FileEntry(Uri.fromFile(destination), clean, null, false, destination.length(), destination.lastModified())
                        OperationResult(true, "Saved as $clean")
                    }
                } else {
                    OperationResult(false, "Save as is only available for local files")
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                OperationResult(false, "Could not save: ${error.message.orEmpty().take(80)}")
            }
            if (result.success && switchTarget) savedEntry?.let { editorTarget = it }
            editorLoading = false
            showMessage(result.message)
            if (result.success) refresh()
        }
    }

    fun saveEditor() {
        val target = editorTarget ?: return
        viewModelScope.launch {
            editorLoading = true
            val result = advancedToolsRepository.saveText(target.uri, editorText)
            editorLoading = false
            showMessage(result.message)
            if (result.success) refresh()
        }
    }

    fun inspectArchive(entry: FileEntry) {
        archiveTarget = entry
        archiveItems = emptyList()
        archiveLoading = true
        viewModelScope.launch {
            val local = if (needsMaterialize(entry)) materialize(entry) else entry
            if (local == null) {
                archiveLoading = false
                archiveTarget = null
                return@launch
            }
            archiveTarget = local
            val result = advancedToolsRepository.listZip(local.uri)
            archiveItems = result.items
            archiveLoading = false
            result.message?.let(::showMessage)
        }
    }

    fun dismissArchive() { archiveTarget = null; archiveItems = emptyList(); archiveLoading = false }
    fun extractArchiveToCurrentLocation() {
        val archive = archiveTarget ?: return
        extractTargets = listOf(archive)
    }

    fun confirmArchiveExtraction(intoSubdirectory: Boolean) {
        val archive = extractTargets.firstOrNull()
        extractTargets = emptyList()
        if (archive == null) return
        val destination = navigationPath.lastOrNull() ?: return
        viewModelScope.launch {
            archiveLoading = true
            val result = advancedToolsRepository.extractZip(archive.uri, destination.uri, intoSubdirectory)
            archiveLoading = false
            showMessage(result.message)
            if (result.success) refresh()
        }
    }

    fun dismissImage() {
        imageJob?.cancel()
        imagePreview = null
        imageSiblings = emptyList()
        imageIndex = -1
        imageDirection = 0
    }

    fun dismissMedia() { mediaPreview = null }

    fun calculateChecksum(entry: FileEntry) {
        checksumTarget = entry
        checksumValue = null
        checksumLoading = true
        viewModelScope.launch {
            val target = materialize(entry) ?: entry
            checksumValue = advancedToolsRepository.sha256(target.uri)
            checksumLoading = false
            if (checksumValue == null) showMessage("Could not calculate SHA-256")
        }
    }
    fun dismissChecksum() { checksumTarget = null; checksumValue = null; checksumLoading = false }

    fun recordOpened(entry: FileEntry) {
        if (!_settings.value.showRecents) return
        recentItems.removeAll { it.uri == entry.uri }
        recentItems.add(0, entry)
        while (recentItems.size > 40) recentItems.removeAt(recentItems.lastIndex)
    }

    fun refresh(reportFailure: Boolean = false) {
        val location = navigationPath.lastOrNull() ?: run { _entries.value = emptyList(); return }
        val pathKey = browsePathKey(navigationPath)
        if (pathKey != lastLoadedPathKey) {
            lastLoadedPathKey = pathKey
            _entries.value = emptyList()
        }
        loadingJob?.cancel()
        loadingJob = viewModelScope.launch {
            isLoading = true
            val remote = SmbUri.isSmb(location.uri)
            _entries.value = try {
                if (remote) {
                    smbRepository.list(location.uri, sortOption, ascending, _settings.value.showHidden)
                } else {
                    fileRepository.list(location.uri, sortOption, ascending, _settings.value.showHidden)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if (reportFailure) showMessage(if (remote) connectionMessage(error) else readFailureMessage(error))
                emptyList()
            }
            isLoading = false
        }
    }

    private fun refreshDestination(destination: Uri) {
        if (_settings.value.dualPane && secondaryPath.lastOrNull()?.uri == destination) refreshSecondary()
        else refresh()
    }

    fun refreshStorage() {
        val root = _currentRoot.value ?: return
        viewModelScope.launch {
            isStorageLoading = true
            _storage.value = if (SmbUri.isSmb(root.uri)) {
                smbRepository.calculateStorage(root.uri, _settings.value.showHidden)
            } else {
                fileRepository.calculateStorage(root.uri, _settings.value.showHidden)
            }
            isStorageLoading = false
        }
    }

    override fun onCleared() {
        ShizukuShell.removeBinderListener(shizukuBinderListener)
        ShizukuShell.removePermissionListener(shizukuListener)
        super.onCleared()
    }
}