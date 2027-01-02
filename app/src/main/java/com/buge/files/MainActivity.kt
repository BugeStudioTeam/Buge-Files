// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Buge Studio

package com.buge.files

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {
    private val viewModel: BugeViewModel by viewModels()
    private val appInstaller by lazy { AppInstaller(applicationContext) }
    private var awaitingAllFilesAccess = false
    private var selectMode = false
    private var saveMode = false
    private var pendingLocalNetworkAction: (() -> Unit)? = null
    private var localNetworkPromptChecked = false
    private var externalViewMode = false

    private val mediaReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            viewModel.refreshStorageRoots()
        }
    }

    private val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri ?: return@registerForActivityResult
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            viewModel.addRoot(uri)
        } catch (_: SecurityException) {
            Toast.makeText(this, "Folder access could not be saved", Toast.LENGTH_LONG).show()
        }
    }

    private val legacyStoragePermission = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        if (permissions.values.all { it }) viewModel.refreshDirectStorageAccess(preferDirect = true)
        else Toast.makeText(this, "Storage permission is required to manage internal storage", Toast.LENGTH_LONG).show()
    }

    private val localNetworkPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val action = pendingLocalNetworkAction
        pendingLocalNetworkAction = null
        if (granted) action?.invoke()
        else Toast.makeText(this, "Local network permission is required to connect to SMB shares", Toast.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        I18n.initialize(applicationContext)
        val mediaFilter = IntentFilter().apply {
            addAction(Intent.ACTION_MEDIA_MOUNTED)
            addAction(Intent.ACTION_MEDIA_UNMOUNTED)
            addAction(Intent.ACTION_MEDIA_EJECT)
            addAction(Intent.ACTION_MEDIA_REMOVED)
            addDataScheme("file")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(mediaReceiver, mediaFilter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(mediaReceiver, mediaFilter)
        }
        selectMode = intent?.action == Intent.ACTION_GET_CONTENT || intent?.action == Intent.ACTION_OPEN_DOCUMENT
        saveMode = intent?.action == Intent.ACTION_SEND || intent?.action == Intent.ACTION_SEND_MULTIPLE
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            BugeApp(
                viewModel = viewModel,
                onRequestFolder = { folderPicker.launch(null) },
                onRequestDirectStorage = ::requestDirectStorageAccess,
                onRequestLocalNetwork = ::withLocalNetworkPermission,
                onOpenFile = ::openFile,
                onPickFiles = ::deliverSelections,
                onOpenWith = ::openWith,
                onOpenWithType = ::openWithType,
                onOpenWithPackage = ::openWithPackage,
                onRunScript = ::runScript,
                onEditorDismiss = { if (externalViewMode) finish() },
                onInstallApk = ::installApk,
                onInstallApkWithProfiles = ::installApkWithProfiles,
                onInstallApkFiles = ::installApkFiles,
                onShareFiles = ::shareFiles,
                pickOnly = selectMode,
                saveIncoming = saveMode,
                incomingUris = if (saveMode) collectIncomingUris(intent) else emptyList(),
                onSaveIncoming = { destination, finishAfter ->
                    val result = viewModel.saveIncoming(collectIncomingUris(intent), destination)
                    result?.let {
                        Toast.makeText(this, it.message, Toast.LENGTH_SHORT).show()
                        if (it.success && finishAfter) finish()
                    }
                }
            )
        }
        externalViewMode = intent?.action == Intent.ACTION_VIEW
        if (savedInstanceState == null) handleViewIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        externalViewMode = intent.action == Intent.ACTION_VIEW
        handleViewIntent(intent)
    }

    private fun handleViewIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        val name = displayName(uri)
        val mime = contentResolver.getType(uri)
        val directory = isDirectoryUri(uri, mime)
        window.decorView.post {
            if (directory) {
                viewModel.openExternalFolder(uri, name)
            } else {
                val entry = FileEntry(uri, name, mime, false, 0L, 0L)
                viewModel.openEntry(entry) { openFile(it) }
            }
        }
    }

    private fun isDirectoryUri(uri: Uri, mime: String?): Boolean {
        if (mime in setOf("inode/directory", "resource/folder", "vnd.android.document/directory")) return true
        if (uri.scheme == ContentResolver.SCHEME_FILE) {
            return runCatching { File(uri.path.orEmpty()).isDirectory }.getOrDefault(false)
        }
        val document = DocumentFile.fromSingleUri(this, uri) ?: DocumentFile.fromTreeUri(this, uri)
        return document?.isDirectory == true
    }

    private fun displayName(uri: Uri): String {
        if (uri.scheme == ContentResolver.SCHEME_FILE) return uri.path?.let { File(it).name } ?: "file"
        val name = runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
        return name?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "file"
    }

    private fun collectIncomingUris(source: Intent?): List<Uri> {
        source ?: return emptyList()
        return when (source.action) {
            Intent.ACTION_SEND -> listOfNotNull(source.parcelableExtra<Uri>(Intent.EXTRA_STREAM))
            Intent.ACTION_SEND_MULTIPLE -> source.parcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
            else -> emptyList()
        }
    }

    private inline fun <reified T : android.os.Parcelable> Intent.parcelableExtra(key: String): T? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) getParcelableExtra(key, T::class.java)
        else @Suppress("DEPRECATION") getParcelableExtra(key) as? T

    private inline fun <reified T : android.os.Parcelable> Intent.parcelableArrayListExtra(key: String): ArrayList<T>? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) getParcelableArrayListExtra(key, T::class.java)
        else @Suppress("DEPRECATION") getParcelableArrayListExtra(key)



    override fun onStop() {
        viewModel.persistEditorDraft()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        if (!localNetworkPromptChecked && Build.VERSION.SDK_INT >= 37 && viewModel.roots.value.any { SmbUri.isSmb(it.uri) }) {
            localNetworkPromptChecked = true
            withLocalNetworkPermission { }
        }
        viewModel.refreshShizuku()
        viewModel.refreshStorageRoots()
        viewModel.refresh()
        if (awaitingAllFilesAccess) {
            awaitingAllFilesAccess = false
            viewModel.refreshDirectStorageAccess(preferDirect = true)
        }
    }

    private fun withLocalNetworkPermission(action: () -> Unit) {
        val permission = "android.permission.ACCESS_LOCAL_NETWORK"
        if (Build.VERSION.SDK_INT < 37 || checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) {
            action()
        } else {
            pendingLocalNetworkAction = action
            localNetworkPermission.launch(permission)
        }
    }

    private fun requestDirectStorageAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            awaitingAllFilesAccess = true
            val appUri = Uri.parse("package:$packageName")
            runCatching {
                startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, appUri))
            }.onFailure {
                startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
        } else {
            val needed = buildList {
                if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.READ_EXTERNAL_STORAGE)
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
            if (needed.isEmpty()) viewModel.refreshDirectStorageAccess(preferDirect = true)
            else legacyStoragePermission.launch(needed.toTypedArray())
        }
    }

    private fun openWith(file: FileEntry) {
        val uri = safeUri(file) ?: run {
            Toast.makeText(this, "The selected file is no longer available", Toast.LENGTH_SHORT).show()
            return
        }
        val mime = file.mimeType ?: contentResolver.getType(uri) ?: "*/*"
        openWithType(file, mime)
    }

    private fun openWithType(file: FileEntry, mime: String) {
        val uri = safeUri(file) ?: run {
            Toast.makeText(this, "The selected file is no longer available", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(Intent.createChooser(intent, "Open with")) }
            .onFailure { Toast.makeText(this, "No compatible app found", Toast.LENGTH_SHORT).show() }
    }

    private fun openWithPackage(file: FileEntry, packageName: String, mime: String) {
        val uri = safeUri(file) ?: run {
            Toast.makeText(this, "The selected file is no longer available", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            setPackage(packageName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(intent) }
            .onFailure { Toast.makeText(this, "No compatible app found", Toast.LENGTH_SHORT).show() }
    }

    private fun runScript(file: FileEntry, privilege: ScriptPrivilege) {
        val path = file.uri.path
        if (file.uri.scheme != ContentResolver.SCHEME_FILE || path.isNullOrBlank()) {
            Toast.makeText(this, getString(R.string.script_unavailable), Toast.LENGTH_LONG).show()
            return
        }
        startActivity(TerminalActivity.intent(this, path, privilege, viewModel.settings.value.rootCommand))
    }

    private fun openFile(file: FileEntry) {
        if (selectMode) {
            deliverSelection(file)
            return
        }
        val uri = safeUri(file) ?: run {
            Toast.makeText(this, "The selected file is no longer available", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, file.mimeType ?: contentResolver.getType(uri) ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(Intent.createChooser(intent, "Open with")) }
            .onFailure { Toast.makeText(this, "No compatible app found", Toast.LENGTH_SHORT).show() }
    }

    private fun deliverSelection(file: FileEntry) = deliverSelections(listOf(file))

    private fun deliverSelections(files: List<FileEntry>) {
        val entries = files.filter { !it.isDirectory }
        if (entries.isEmpty()) return
        val uris = entries.mapNotNull { safeUri(it) }
        if (uris.isEmpty()) {
            Toast.makeText(this, "The selected files are no longer available", Toast.LENGTH_SHORT).show()
            return
        }
        val caller = referrer?.authority ?: callingPackage
        uris.filter { it.scheme == ContentResolver.SCHEME_CONTENT }.forEach { uri ->
            if (caller != null) {
                runCatching { grantUriPermission(caller, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            }
        }
        val result = Intent().apply {
            data = uris.first()
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (uris.size > 1) {
            val clip = ClipData.newUri(contentResolver, "files", uris.first())
            uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
            result.clipData = clip
        }
        setResult(RESULT_OK, result)
        finish()
    }

    private fun installApkFiles(files: List<FileEntry>) {
        val apks = files.filter { !it.isDirectory && it.extension == "apk" }
        if (apks.isEmpty()) {
            Toast.makeText(this, "Select APK files to install", Toast.LENGTH_LONG).show()
            return
        }
        val settings = viewModel.settings.value
        if (!settings.installEnabled) {
            Toast.makeText(this, "Enable app installer to install split APKs", Toast.LENGTH_LONG).show()
            return
        }
        lifecycleScope.launch {
            val profiles = appInstaller.listProfiles(settings)
            val currentUser = android.os.Process.myUid() / 100000
            val defaultSelection = profiles.firstOrNull { it.id == currentUser }?.let { setOf(it.id) }
                ?: profiles.firstOrNull()?.let { setOf(it.id) }.orEmpty()
            viewModel.promptApkInstall(apks, profiles, defaultSelection)
        }
    }

    private fun installApkWithProfiles(files: List<FileEntry>, userIds: Set<Int>) {
        val file = files.firstOrNull() ?: return
        val settings = viewModel.settings.value
        viewModel.dismissApkInstallPrompt()
        lifecycleScope.launch {
            viewModel.setInstalling(true)
            try {
                Toast.makeText(this@MainActivity, "Installing…", Toast.LENGTH_SHORT).show()
                val selection = if (files.size == 1 && file.extension != "apk") viewModel.apkSelectedPackages.takeIf { it.isNotEmpty() } else null
                val result = if (files.size > 1) {
                    appInstaller.installApks(files, settings, userIds)
                } else {
                    appInstaller.install(file, settings, selection, userIds)
                }
                if (result.success) viewModel.markInstallCompleted(true)
                if (!result.success) {
                    runCatching {
                        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Buge Files installation error", result.detail ?: result.message))
                    }
                }
                val text = if (result.success) result.message else "${result.message}\nFailure details copied to clipboard"
                Toast.makeText(this@MainActivity, text, Toast.LENGTH_LONG).show()
            } finally {
                viewModel.setInstalling(false)
            }
        }
    }

    private fun installApk(file: FileEntry) {
        val settings = viewModel.settings.value
        if (settings.installEnabled) {
            lifecycleScope.launch {
                val profiles = appInstaller.listProfiles(settings)
                if (profiles.size > 1) {
                    val currentUser = android.os.Process.myUid() / 100000
                    val defaultSelection = profiles.firstOrNull { it.id == currentUser }?.let { setOf(it.id) }
                        ?: setOf(profiles.first().id)
                    viewModel.promptApkInstall(listOf(file), profiles, defaultSelection)
                } else {
                    installApkWithProfiles(listOf(file), profiles.map { it.id }.toSet())
                }
            }
            return
        }
        if (file.extension != "apk") {
            Toast.makeText(this, "Enable app installer to install ${file.extension.uppercase()} bundles", Toast.LENGTH_LONG).show()
            return
        }
        val uri = safeUri(file) ?: run {
            Toast.makeText(this, "The APK is no longer available", Toast.LENGTH_SHORT).show()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !packageManager.canRequestPackageInstalls()) {
            Toast.makeText(this, "Allow Buge Files to install unknown apps, then tap Install again", Toast.LENGTH_LONG).show()
            runCatching { startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))) }
                .onFailure { Toast.makeText(this, "This device does not expose the install-source setting", Toast.LENGTH_LONG).show() }
            return
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            putExtra(Intent.EXTRA_RETURN_RESULT, true)
        }
        runCatching { startActivity(intent) }
            .onFailure { Toast.makeText(this, "No system package installer is available", Toast.LENGTH_LONG).show() }
    }

    private fun shareFiles(files: List<FileEntry>) {
        if (files.isEmpty()) return
        val uris = files.mapNotNull(::safeUri)
        if (uris.isEmpty()) {
            Toast.makeText(this, "No selected files are available", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = files.first().mimeType ?: contentResolver.getType(uris.first()) ?: "*/*"
                putExtra(Intent.EXTRA_STREAM, uris.first())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            }
        }.apply {
            clipData = ClipData.newUri(contentResolver, "files", uris.first()).apply {
                uris.drop(1).forEach { addItem(ClipData.Item(it)) }
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val targets = runCatching {
            packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrDefault(emptyList())
        targets.forEach { info ->
            val packageName = info.activityInfo?.packageName ?: return@forEach
            uris.forEach { uri ->
                runCatching { grantUriPermission(packageName, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            }
        }
        runCatching { startActivity(Intent.createChooser(intent, "Share with")) }
            .onFailure { Toast.makeText(this, "No compatible sharing app found", Toast.LENGTH_SHORT).show() }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(mediaReceiver) }
        super.onDestroy()
    }

    private fun safeUri(file: FileEntry): Uri? = if (file.uri.scheme == "file") {
        val local = file.uri.path?.let(::File)?.takeIf { it.exists() } ?: return null
        FileProvider.getUriForFile(this, "$packageName.fileprovider", local)
    } else file.uri
}
