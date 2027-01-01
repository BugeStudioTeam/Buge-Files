// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Buge Studio

package com.buge.files

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.system.Os
import android.system.StructStat
import android.webkit.MimeTypeMap
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * Handles two genuinely usable sources: direct shared-storage file paths (file://) and
 * persisted Storage Access Framework document trees (content://).
 */
class FileRepository(
    private val context: Context,
    private val rootAccessEnabled: () -> Boolean = { false },
    private val rootCommand: () -> String = { "su" },
    private val shizukuEnabled: () -> Boolean = { false },
    private val autoRemountEnabled: () -> Boolean = { false }
) {
    private val resolver: ContentResolver = context.contentResolver

    private fun isDirect(uri: Uri) = uri.scheme == ContentResolver.SCHEME_FILE
    private fun direct(uri: Uri): File? = uri.path?.let(::File)?.takeIf { isDirect(uri) && it.exists() }
    private fun documentTree(uri: Uri): DocumentFile? = DocumentFile.fromTreeUri(context, uri)?.takeIf { it.exists() && it.isDirectory }
    private fun document(uri: Uri): DocumentFile? = DocumentFile.fromSingleUri(context, uri)?.takeIf { it.exists() }

    fun canElevate(): Boolean = elevatedEnabled()
    fun needsElevation(uri: Uri): Boolean = isDirect(uri) && uri.path?.let { needsElevation(File(it)) } == true

    private fun elevatedEnabled(): Boolean =
        rootAccessEnabled() || (shizukuEnabled() && ShizukuShell.hasPermission())

    private fun partitionRoot(file: File): String? {
        val path = file.path
        return SYSTEM_PARTITIONS.firstOrNull { path == it || path.startsWith("$it/") }
    }

    private fun prepareWrite(file: File) {
        if (!autoRemountEnabled() || !rootAccessEnabled()) return
        val mountPoint = partitionRoot(file) ?: return
        runElevated("mount -o rw,remount ${shellQuote(mountPoint)} || mount -o remount,rw ${shellQuote(mountPoint)} || mount -o rw,remount /")
    }

    private fun isOwnPath(path: String): Boolean {
        if (path.contains("/Android/data/${context.packageName}")) return true
        val ownDirs = listOfNotNull(context.filesDir, context.cacheDir, context.externalCacheDir, context.getExternalFilesDir(null))
        return ownDirs.any { path == it.absolutePath || path.startsWith(it.absolutePath + File.separator) }
    }

    private fun needsElevation(file: File): Boolean {
        if (isOwnPath(file.path)) return false
        return requiresRoot(file) || requiresRoot(file.parentFile ?: file)
    }

    private fun elevatedDirect(uri: Uri): File? = uri.path?.let(::File)?.takeIf { isDirect(uri) && (it.exists() || (elevatedEnabled() && needsElevation(it))) }

    private fun runShell(command: String): ShellResult? {
        if (rootAccessEnabled()) {
            val result = runRootResult("($command) 2>&1")
            if (result != null && result.exitCode == 0) return result
        }
        if (shizukuEnabled() && ShizukuShell.hasPermission()) return ShizukuShell.exec("($command) 2>&1")
        return null
    }

    private fun runElevated(command: String): String? =
        runShell(command)?.takeIf { it.exitCode == 0 }?.output

    private fun runShellStreaming(command: String, onOutput: (ByteArray, Int) -> Boolean): Int? {
        if (rootAccessEnabled()) {
            runRootStreaming(command, onOutput)?.let { return it }
        }
        if (shizukuEnabled() && ShizukuShell.hasPermission()) {
            return ShizukuShell.execStream("($command) 2>/dev/null", onOutput)?.exitCode
        }
        return null
    }

    private fun runRootStreaming(command: String, onOutput: (ByteArray, Int) -> Boolean): Int? = runCatching {
        val parts = rootCommand().trim().split(Regex("\\s+")).filter { it.isNotBlank() }.ifEmpty { listOf("su") }
        val name = parts.first()
        val executable = if (name.contains('/')) name else listOf(
            "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/vendor/bin/su"
        ).firstOrNull { File(it).exists() } ?: name
        val baseArgs = parts.drop(1)
        val useMountMaster = baseArgs.none { it == "-mm" || it == "--mount-master" } && supportsMountMaster(executable, baseArgs)
        val args = baseArgs + (if (useMountMaster) listOf("-mm") else emptyList()) + listOf("-c", "($command) 2>/dev/null")
        val process = ProcessBuilder(listOf(executable) + args).start()
        process.inputStream.use { input ->
            val buffer = ByteArray(65536)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count > 0 && !onOutput(buffer, count)) {
                    process.destroy()
                    break
                }
            }
        }
        process.waitFor()
    }.getOrNull()

    @Volatile private var rootMountMaster: Boolean? = null

    fun resetRootCache() { rootMountMaster = null }

    private fun supportsMountMaster(executable: String, baseArgs: List<String>): Boolean {
        rootMountMaster?.let { return it }
        val supported = runCatching {
            val process = ProcessBuilder(listOf(executable) + baseArgs + listOf("-mm", "-c", "id")).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            process.waitFor() == 0 && output.contains("uid=0")
        }.getOrDefault(false)
        rootMountMaster = supported
        return supported
    }

    private fun runRootResult(command: String): ShellResult? = runCatching {
        val parts = rootCommand().trim().split(Regex("\\s+")).filter { it.isNotBlank() }.ifEmpty { listOf("su") }
        val name = parts.first()
        val executable = if (name.contains('/')) name else listOf(
            "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/vendor/bin/su"
        ).firstOrNull { File(it).exists() } ?: name
        val baseArgs = parts.drop(1)
        val useMountMaster = baseArgs.none { it == "-mm" || it == "--mount-master" } && supportsMountMaster(executable, baseArgs)
        val args = baseArgs + (if (useMountMaster) listOf("-mm") else emptyList()) + listOf("-c", command)
        val process = ProcessBuilder(listOf(executable) + args).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        ShellResult(process.waitFor(), output)
    }.getOrNull()

    private fun shellExists(path: String): Boolean =
        runElevated("if [ -e ${shellQuote(path)} ]; then echo 1; fi")?.trim() == "1"

    suspend fun copyToLocalCopy(uri: Uri, target: File): Boolean = withContext(Dispatchers.IO) {
        val source = uri.path?.let(::File) ?: return@withContext false
        target.parentFile?.mkdirs()
        val command = "cp -r ${shellQuote(source.path)} ${shellQuote(target.path)} && chmod -R a+rX ${shellQuote(target.path)}"
        val result = runElevated(command)
        result != null && target.exists()
    }

    suspend fun list(directoryUri: Uri, sort: SortOption, ascending: Boolean, showHidden: Boolean): List<FileEntry> = withContext(Dispatchers.IO) {
        val items = when {
            isDirect(directoryUri) -> {
                val directory = directoryUri.path?.let(::File)?.takeIf { it.exists() || elevatedEnabled() }
                val directItems = directory?.listFiles().orEmpty().asSequence()
                    .filter { showHidden || !it.name.startsWith('.') }
                    .map(::toEntry)
                    .toList()
                if (directory != null && (requiresRoot(directory) || directItems.isEmpty()) && elevatedEnabled()) {
                    val shellItems = listViaShell(directory, showHidden)
                    val items = if (requiresRoot(directory) && shellItems.size <= 1) {
                        listViaShellSimple(directory, showHidden).ifEmpty { shellItems }
                    } else shellItems
                    items.ifEmpty { directItems }
                } else {
                    directItems
                }
            }
            else -> documentTree(directoryUri)?.listFiles().orEmpty().asSequence()
                .filter { showHidden || !it.name.orEmpty().startsWith('.') }
                .map(::toEntry)
                .toList()
        }
        items.sortedWith(entryComparator(sort, ascending))
    }

    suspend fun search(rootUri: Uri, query: String, showHidden: Boolean, onPath: (String) -> Unit = {}, onResult: (FileEntry) -> Unit = {}, isActive: () -> Boolean = { true }): List<FileEntry> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val needle = query.trim().lowercase(Locale.ROOT)
        val results = mutableListOf<FileEntry>()
        if (isDirect(rootUri)) {
            val root = elevatedDirect(rootUri) ?: return@withContext emptyList()
            if (elevatedEnabled() && searchViaFind(root, needle, showHidden, results, onPath, onResult, isActive)) {
                return@withContext results
            }
            val queue = ArrayDeque<File>(); queue += root
            if (root.path == "/") {
                listOf("/sdcard", "/storage/emulated/0", "/storage/self/primary").map(::File)
                    .filter { it.exists() && it.canRead() }
                    .forEach { queue += it }
            }
            val visited = mutableSetOf<String>()
            while (queue.isNotEmpty()) {
                val current = queue.removeFirst()
                val key = runCatching { current.canonicalPath }.getOrDefault(current.absolutePath)
                if (!visited.add(key)) continue
                onPath(if (current.path == "/") "/" else "${current.path}/")
                val javaChildren = if (!needsElevation(current) && current.canRead()) current.listFiles() else null
                val useShell = javaChildren == null && elevatedEnabled()
                val children = if (useShell) listSearchChildren(current) else javaChildren.orEmpty().map { SearchChild(it.name, it.isDirectory) }
                children.forEach { child ->
                    if (!showHidden && child.name.startsWith('.')) return@forEach
                    val childFile = File(current, child.name)
                    if (child.name.lowercase(Locale.ROOT).contains(needle)) {
                        val entry = if (useShell) {
                            FileEntry(Uri.fromFile(childFile), child.name, if (child.isDirectory) null else mimeForName(child.name), child.isDirectory, 0L, 0L, if (child.isDirectory) -1 else 0)
                        } else {
                            toEntry(childFile)
                        }
                        results += entry
                        onResult(entry)
                    }
                    if (child.isDirectory) queue += childFile
                }
            }
        } else {
            val root = documentTree(rootUri) ?: return@withContext emptyList()
            val queue = ArrayDeque<DocumentFile>(); queue += root
            while (queue.isNotEmpty()) {
                val current = queue.removeFirst()
                onPath(current.uri.toString())
                current.listFiles().forEach { child ->
                    if (!showHidden && child.name.orEmpty().startsWith('.')) return@forEach
                    if (child.name.orEmpty().lowercase(Locale.ROOT).contains(needle)) {
                        val entry = toEntry(child)
                        results += entry
                        onResult(entry)
                    }
                    if (child.isDirectory) queue += child
                }
            }
        }
        results
    }

    private data class SearchChild(val name: String, val isDirectory: Boolean)

    private fun searchViaFind(root: File, needle: String, showHidden: Boolean, results: MutableList<FileEntry>, onPath: (String) -> Unit, onResult: (FileEntry) -> Unit, isActive: () -> Boolean): Boolean {
        val command = "find -L ${shellQuote(root.path)} -mindepth 1 -printf '%M\\0%p\\0%s\\0%T@\\0'"
        val tokens = ArrayList<String>(4)
        val token = ByteArrayOutputStream()
        var entries = 0
        var cancelled = false
        val exitCode = runShellStreaming(command) stream@{ bytes, length ->
            if (!isActive()) {
                cancelled = true
                return@stream false
            }
            var index = 0
            while (index < length) {
                val byte = bytes[index++].toInt()
                if (byte == 0) {
                    tokens += token.toString(StandardCharsets.UTF_8.name())
                    token.reset()
                    if (tokens.size == 4) {
                        val mode = tokens[0]
                        val path = tokens[1]
                        val size = tokens[2]
                        val modified = tokens[3]
                        tokens.clear()
                        entries++
                        val file = File(path)
                        val isDirectory = mode.startsWith("d")
                        val parent = file.parent ?: root.path
                        onPath(if (parent == "/") "/" else "$parent/")
                        val relative = path.removePrefix(root.path).trimStart('/')
                        val hidden = relative.split('/').any { it.startsWith('.') }
                        if ((showHidden || !hidden) && file.name.contains(needle, ignoreCase = true)) {
                            val entry = FileEntry(
                                Uri.fromFile(file),
                                file.name,
                                if (isDirectory) null else mimeForName(file.name),
                                isDirectory,
                                if (isDirectory) 0L else size.toLongOrNull() ?: 0L,
                                (modified.toDoubleOrNull()?.times(1000.0))?.toLong() ?: 0L,
                                if (isDirectory) -1 else 0
                            )
                            results += entry
                            onResult(entry)
                        }
                    }
                } else {
                    token.write(byte)
                }
            }
            true
        }
        return cancelled || (exitCode != null && (entries > 0 || exitCode == 0))
    }

    private fun listSearchChildren(directory: File): List<SearchChild> {
        val script = """
            cd ${shellQuote(directory.path)} && for f in * .[!.]* ..?*; do
              if [ -e "${'$'}f" ] || [ -L "${'$'}f" ]; then
                if [ -d "${'$'}f" ]; then printf 'd\037%s\n' "${'$'}f"; else printf 'f\037%s\n' "${'$'}f"; fi
              fi
            done
        """.trimIndent()
        val output = runElevated(script) ?: return emptyList()
        return output.lineSequence().mapNotNull { line ->
            val parts = line.split('\u001f')
            if (parts.size < 2) return@mapNotNull null
            val name = parts[1]
            if (name.isBlank() || name == "." || name == "..") return@mapNotNull null
            SearchChild(name, parts[0] == "d")
        }.toList()
    }


    suspend fun info(entry: FileEntry): FileInfo = withContext(Dispatchers.IO) {
        val uri = entry.uri
        val scheme = uri.scheme.orEmpty()
        if (scheme == ContentResolver.SCHEME_FILE) {
            val file = uri.path?.let(::File)
            val stat: StructStat? = file?.path?.let { path -> runCatching { Os.stat(path) }.getOrNull() }
            var files = 0
            var folders = 0
            var total = 0L
            if (file != null && file.isDirectory) {
                val queue = ArrayDeque<File>()
                queue += file
                var scanned = 0
                while (queue.isNotEmpty() && scanned < 50_000) {
                    val current = queue.removeFirst()
                    current.listFiles().orEmpty().forEach { child ->
                        scanned++
                        if (child.isDirectory) {
                            folders++
                            queue += child
                        } else {
                            files++
                            total += child.length()
                        }
                    }
                }
            }
            val exactSize = if (file != null && file.isDirectory) total else (file?.length() ?: entry.size)
            FileInfo(
                entry = entry,
                fullPath = file?.absolutePath,
                canonicalPath = runCatching { file?.canonicalPath }.getOrNull(),
                parentPath = file?.parent,
                uriText = uri.toString(),
                scheme = scheme,
                mimeType = entry.mimeType,
                extension = entry.extension,
                exactSize = exactSize,
                fileCount = if (file?.isDirectory == true) files else null,
                folderCount = if (file?.isDirectory == true) folders else null,
                totalSize = if (file?.isDirectory == true) total else null,
                readable = file?.canRead(),
                writable = file?.canWrite(),
                executable = file?.canExecute(),
                hidden = file?.isHidden,
                permissions = stat?.let { formatPermissions(it.st_mode) },
                ownerId = stat?.st_uid,
                groupId = stat?.st_gid,
                inode = stat?.st_ino,
                device = stat?.st_dev,
                links = stat?.st_nlink,
                blockSize = stat?.st_blksize,
                blocks = stat?.st_blocks,
                modifiedMillis = stat?.st_mtime?.times(1000L) ?: entry.lastModified,
                accessedMillis = stat?.let { it.st_atime * 1000L },
                changedMillis = stat?.let { it.st_ctime * 1000L }
            )
        } else {
            val document = DocumentFile.fromSingleUri(context, uri) ?: DocumentFile.fromTreeUri(context, uri)
            val isDirectory = entry.isDirectory || document?.isDirectory == true
            var files = 0
            var folders = 0
            if (isDirectory && document != null) {
                document.listFiles().forEach { child ->
                    if (child.isDirectory) folders++ else files++
                }
            }
            val path = if (SmbUri.isSmb(uri)) {
                val segments = SmbUri.pathSegments(uri)
                if (segments.size <= 1) "/" else "/" + segments.drop(1).joinToString("/")
            } else {
                uri.path ?: uri.toString()
            }
            FileInfo(
                entry = entry,
                fullPath = path,
                canonicalPath = null,
                parentPath = path.substringBeforeLast('/', "").ifBlank { null },
                uriText = uri.toString(),
                scheme = scheme,
                mimeType = entry.mimeType,
                extension = entry.extension,
                exactSize = entry.size,
                fileCount = if (isDirectory) files else null,
                folderCount = if (isDirectory) folders else null,
                totalSize = if (isDirectory) null else entry.size,
                readable = document?.canRead(),
                writable = document?.canWrite(),
                executable = null,
                hidden = entry.name.startsWith('.'),
                modifiedMillis = entry.lastModified
            )
        }
    }

    private fun formatPermissions(mode: Int): String {
        val chars = CharArray(9)
        val shifts = intArrayOf(6, 3, 0)
        shifts.forEachIndexed { group, shift ->
            val bits = (mode shr shift) and 7
            chars[group * 3] = if (bits and 4 != 0) 'r' else '-'
            chars[group * 3 + 1] = if (bits and 2 != 0) 'w' else '-'
            chars[group * 3 + 2] = if (bits and 1 != 0) 'x' else '-'
        }
        return Integer.toOctalString(mode and 0xFFF).padStart(4, '0') + " " + String(chars)
    }

    suspend fun calculateStorage(rootUri: Uri, showHidden: Boolean): StorageBreakdown = withContext(Dispatchers.IO) {
        var documents = 0L; var images = 0L; var videos = 0L; var audio = 0L; var archives = 0L; var other = 0L
        var files = 0; var folders = 0; var scanned = 0
        var documentFiles = 0; var imageFiles = 0; var videoFiles = 0; var audioFiles = 0; var archiveFiles = 0; var otherFiles = 0
        val largest = mutableListOf<FileEntry>()
        fun count(entry: FileEntry) {
            files++
            when (category(entry)) {
                "image" -> { images += entry.size; imageFiles++ }
                "video" -> { videos += entry.size; videoFiles++ }
                "audio" -> { audio += entry.size; audioFiles++ }
                "archive" -> { archives += entry.size; archiveFiles++ }
                "document" -> { documents += entry.size; documentFiles++ }
                else -> { other += entry.size; otherFiles++ }
            }
            if (entry.size > 0L && (largest.size < 12 || entry.size > largest.last().size)) {
                largest += entry
                largest.sortByDescending { it.size }
                if (largest.size > 12) largest.removeAt(12)
            }
        }
        if (isDirect(rootUri)) {
            val root = direct(rootUri) ?: return@withContext StorageBreakdown()
            val queue = ArrayDeque<File>(); queue += root
            while (queue.isNotEmpty() && scanned < 40_000) {
                val current = queue.removeFirst(); folders++
                current.listFiles().orEmpty().forEach { child ->
                    scanned++
                    if (!showHidden && child.name.startsWith('.')) return@forEach
                    if (child.isDirectory) queue += child else count(toEntry(child))
                }
            }
        } else {
            val root = documentTree(rootUri) ?: return@withContext StorageBreakdown()
            val queue = ArrayDeque<DocumentFile>(); queue += root
            while (queue.isNotEmpty() && scanned < 40_000) {
                val current = queue.removeFirst(); folders++
                current.listFiles().forEach { child ->
                    scanned++
                    if (!showHidden && child.name.orEmpty().startsWith('.')) return@forEach
                    if (child.isDirectory) queue += child else count(toEntry(child))
                }
            }
        }
        val statRoot = if (isDirect(rootUri)) rootUri.path else Environment.getExternalStorageDirectory()?.absolutePath
        val stat = runCatching { statRoot?.let { StatFs(it) } }.getOrNull()
        val capacity = stat?.totalBytes ?: 0L
        val free = stat?.availableBytes ?: 0L
        StorageBreakdown(
            documents = documents, images = images, videos = videos, audio = audio, archives = archives, other = other,
            files = files, folders = (folders - 1).coerceAtLeast(0),
            documentFiles = documentFiles, imageFiles = imageFiles, videoFiles = videoFiles, audioFiles = audioFiles, archiveFiles = archiveFiles, otherFiles = otherFiles,
            capacity = capacity, free = free, largestFiles = largest
        )
    }

    suspend fun createFolder(parentUri: Uri, name: String): OperationResult = withContext(Dispatchers.IO) {
        if (!validName(name)) return@withContext OperationResult(false, "Enter a valid folder name")
        if (isDirect(parentUri)) {
            val parent = elevatedDirect(parentUri) ?: return@withContext OperationResult(false, "Storage location is unavailable")
            val target = File(parent, name)
            val elevated = elevatedEnabled() && (needsElevation(parent) || !parent.canWrite())
            if (elevated) prepareWrite(target)
            when {
                target.exists() || (elevated && shellExists(target.path)) -> OperationResult(false, "An item with that name already exists")
                target.mkdir() -> OperationResult(true, "Folder created")
                elevated && runElevated("mkdir -p ${shellQuote(target.path)}") != null -> OperationResult(true, "Folder created")
                else -> OperationResult(false, "Could not create folder")
            }
        } else {
            val parent = documentTree(parentUri) ?: return@withContext OperationResult(false, "Folder access is no longer available")
            if (parent.findFile(name) != null) OperationResult(false, "An item with that name already exists")
            else if (parent.createDirectory(name) != null) OperationResult(true, "Folder created") else OperationResult(false, "Could not create folder")
        }
    }

    suspend fun createFile(parentUri: Uri, name: String): OperationResult = withContext(Dispatchers.IO) {
        if (!validName(name)) return@withContext OperationResult(false, "Enter a valid file name")
        if (isDirect(parentUri)) {
            val parent = elevatedDirect(parentUri) ?: return@withContext OperationResult(false, "Storage location is unavailable")
            val target = File(parent, name)
            val elevated = elevatedEnabled() && (needsElevation(parent) || !parent.canWrite())
            if (elevated) prepareWrite(target)
            when {
                target.exists() || (elevated && shellExists(target.path)) -> OperationResult(false, "An item with that name already exists")
                target.createNewFile() -> OperationResult(true, "File created")
                elevated && runElevated("touch ${shellQuote(target.path)}") != null -> OperationResult(true, "File created")
                else -> OperationResult(false, "Could not create file")
            }
        } else {
            val parent = documentTree(parentUri) ?: return@withContext OperationResult(false, "Folder access is no longer available")
            when {
                parent.findFile(name) != null -> OperationResult(false, "An item with that name already exists")
                parent.createFile(mimeForName(name), name) != null -> OperationResult(true, "File created")
                else -> OperationResult(false, "Could not create file")
            }
        }
    }

    private fun isSameFile(first: File, second: File): Boolean = runCatching {
        val a = Os.stat(first.path)
        val b = Os.stat(second.path)
        a.st_ino == b.st_ino && a.st_dev == b.st_dev
    }.getOrDefault(false)

    suspend fun rename(entry: FileEntry, newName: String): OperationResult = withContext(Dispatchers.IO) {
        if (!validName(newName)) return@withContext OperationResult(false, "Enter a valid name")
        if (isDirect(entry.uri)) {
            val source = elevatedDirect(entry.uri) ?: return@withContext OperationResult(false, "File is not available")
            if (newName == source.name) return@withContext OperationResult(true, "Renamed")
            val parent = source.parentFile ?: return@withContext OperationResult(false, "File is not available")
            val target = File(parent, newName)
            val caseOnly = source.name.equals(target.name, ignoreCase = true)
            val targetExists = target.exists()
            val sameFile = caseOnly || (targetExists && isSameFile(source, target))
            val elevated = elevatedEnabled() && (needsElevation(source) || parent.canWrite() == false)
            if (elevated) prepareWrite(target)
            if (targetExists && !sameFile) return@withContext OperationResult(false, "An item with that name already exists")
            if (!targetExists && elevated && shellExists(target.path)) return@withContext OperationResult(false, "An item with that name already exists")
            val temporary = File(parent, ".buge_rename_${System.nanoTime()}")
            if (elevated) {
                val command = "mv ${shellQuote(source.path)} ${shellQuote(temporary.path)} && mv ${shellQuote(temporary.path)} ${shellQuote(target.path)} || { mv ${shellQuote(temporary.path)} ${shellQuote(source.path)} 2>/dev/null; exit 1; }"
                if (runElevated(command) == null) return@withContext OperationResult(false, "Could not rename item")
                return@withContext OperationResult(true, "Renamed")
            }
            if (!source.renameTo(temporary)) return@withContext OperationResult(false, "Could not rename item")
            if (target.exists() && !isSameFile(temporary, target)) {
                temporary.renameTo(source)
                return@withContext OperationResult(false, "An item with that name already exists")
            }
            if (!temporary.renameTo(target)) {
                temporary.renameTo(source)
                return@withContext OperationResult(false, "Could not rename item")
            }
            OperationResult(true, "Renamed")
        } else {
            val source = document(entry.uri) ?: return@withContext OperationResult(false, "File is not available")
            if (source.renameTo(newName)) OperationResult(true, "Renamed") else OperationResult(false, "Could not rename item")
        }
    }

    suspend fun delete(entries: List<FileEntry>): OperationResult = withContext(Dispatchers.IO) {
        var failed = 0
        entries.forEach { entry ->
            val deleted = if (isDirect(entry.uri)) {
                val file = entry.uri.path?.let(::File)
                if (file != null && elevatedEnabled() && (needsElevation(file) || file.parentFile?.canWrite() == false)) {
                    prepareWrite(file)
                    runElevated("rm -rf ${shellQuote(file.path)}") != null
                }
                else direct(entry.uri)?.deleteRecursively() == true
            } else document(entry.uri)?.delete() == true
            if (!deleted) failed++
        }
        operationSummary(entries.size, failed, "deleted")
    }

    suspend fun paste(clipboard: ClipboardState, destinationUri: Uri, onProgress: ((Long, Long, Int, Int) -> Unit)? = null): OperationResult = withContext(Dispatchers.IO) {
        var completed = 0
        var failed = 0
        val total = clipboard.entries.size
        var bytesDone = 0L
        var bytesTotal = 0L
        clipboard.entries.forEach { entry -> bytesTotal += entrySize(entry.uri) }
        val tracker = ProgressTracker(bytesTotal)
        fun progress() = onProgress?.invoke(bytesDone + tracker.done, bytesTotal, completed + failed, total)
        clipboard.entries.forEach { entry ->
            tracker.reset()
            val sourceFile = if (isDirect(entry.uri)) entry.uri.path?.let(::File) else null
            val destinationDirectory = if (isDirect(destinationUri)) destinationUri.path?.let(::File) else null
            val viaShell = sourceFile != null && destinationDirectory != null && elevatedEnabled() &&
                (needsElevation(sourceFile) || needsElevation(destinationDirectory) ||
                    !sourceFile.canRead() || !destinationDirectory.canWrite())
            val copied = if (viaShell) {
                copyDirectViaShell(sourceFile!!, destinationDirectory!!, clipboard.mode == ClipboardMode.MOVE)
            } else if (isDirect(destinationUri)) {
                val destination = direct(destinationUri)
                when {
                    destination == null || !destination.isDirectory || sourceWouldContainDestination(entry.uri, destination) -> false
                    isDirect(entry.uri) -> direct(entry.uri)?.let { copyDirectToDirect(it, destination, tracker, ::progress) != null } ?: false
                    else -> document(entry.uri)?.let { copyDocumentToDirect(it, destination, tracker, ::progress) != null } ?: false
                }
            } else {
                val destination = documentTree(destinationUri)
                when {
                    destination == null || !destination.canWrite() || entry.uri == destination.uri -> false
                    isDirect(entry.uri) -> direct(entry.uri)?.let { copyDirectToDocument(it, destination, tracker, ::progress) != null } ?: false
                    else -> document(entry.uri)?.let { copyDocumentToDocument(it, destination, tracker, ::progress) != null } ?: false
                }
            }
            if (copied) {
                completed++
                if (clipboard.mode == ClipboardMode.MOVE && !viaShell && !deleteSource(entry.uri)) failed++
            } else failed++
            bytesDone += tracker.done
            progress()
        }
        when {
            completed == 0 -> OperationResult(false, "No items were pasted")
            failed == 0 -> OperationResult(true, if (clipboard.mode == ClipboardMode.MOVE) "Moved $completed item(s)" else "Copied $completed item(s)")
            else -> OperationResult(false, "Completed $completed item(s); $failed failed")
        }
    }

    suspend fun saveExternal(uris: List<Uri>, destinationUri: Uri, onProgress: ((Long, Long, Int, Int) -> Unit)? = null): OperationResult = withContext(Dispatchers.IO) {
        var completed = 0
        var failed = 0
        val total = uris.size
        var bytesDone = 0L
        var bytesTotal = 0L
        uris.forEach { source -> bytesTotal += externalSize(source) }
        val tracker = ProgressTracker(bytesTotal)
        fun progress() = onProgress?.invoke(bytesDone + tracker.done, bytesTotal, completed + failed, total)
        uris.forEach { source ->
            tracker.reset()
            val copied = runCatching {
                val name = externalName(source)
                val input = resolver.openInputStream(source) ?: return@runCatching false
                input.use { stream ->
                    if (isDirect(destinationUri)) {
                        val destination = direct(destinationUri) ?: return@runCatching false
                        if (!destination.isDirectory) return@runCatching false
                        val target = File(destination, uniqueDirectName(destination, name, false))
                        FileOutputStream(target).use { output -> copyStream(stream, output, tracker, ::progress) }
                        target.exists() && target.length() > 0
                    } else {
                        val destination = documentTree(destinationUri) ?: return@runCatching false
                        if (!destination.canWrite()) return@runCatching false
                        val target = destination.createFile(mimeForName(name), uniqueDocumentName(destination, name, false)) ?: return@runCatching false
                        resolver.openOutputStream(target.uri, "w")?.use { output -> copyStream(stream, output, tracker, ::progress) } ?: return@runCatching false
                        target.length() > 0
                    }
                }
            }.getOrDefault(false)
            if (copied) completed++ else failed++
            bytesDone += tracker.done
            progress()
        }
        when {
            completed == 0 -> OperationResult(false, "No items were saved")
            failed == 0 -> OperationResult(true, "Saved $completed item(s)")
            else -> OperationResult(false, "Saved $completed item(s); $failed failed")
        }
    }

    private fun externalSize(uri: Uri): Long {
        if (isDirect(uri)) return direct(uri)?.length() ?: 0L
        return runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else 0L
            } ?: 0L
        }.getOrDefault(0L)
    }

    private fun entrySize(uri: Uri): Long {
        if (isDirect(uri)) return direct(uri)?.let(::directSize) ?: 0L
        return directSizeDocument(document(uri))
    }

    private fun directSize(file: File): Long {
        if (!file.isDirectory) return file.length()
        var total = 0L
        val queue = ArrayDeque<File>(); queue += file
        var scanned = 0
        while (queue.isNotEmpty() && scanned < 40_000) {
            queue.removeFirst().listFiles().orEmpty().forEach { child ->
                scanned++
                if (child.isDirectory) queue += child else total += child.length()
            }
        }
        return total
    }

    private fun directSizeDocument(file: DocumentFile?): Long {
        if (file == null) return 0L
        if (!file.isDirectory) return file.length()
        var total = 0L
        val queue = ArrayDeque<DocumentFile>(); queue += file
        var scanned = 0
        while (queue.isNotEmpty() && scanned < 40_000) {
            queue.removeFirst().listFiles().forEach { child ->
                scanned++
                if (child.isDirectory) queue += child else total += child.length()
            }
        }
        return total
    }

    suspend fun findFileConflicts(entries: List<FileEntry>, destinationUri: Uri): List<String> = withContext(Dispatchers.IO) {
        if (destinationUri.scheme != ContentResolver.SCHEME_FILE) return@withContext emptyList()
        val destination = destinationUri.path?.let(::File)?.takeIf { it.isDirectory } ?: return@withContext emptyList()
        val conflicts = mutableListOf<String>()
        fun scan(source: File, destDir: File, prefix: String) {
            val target = File(destDir, source.name)
            val display = if (prefix.isEmpty()) source.name else "$prefix/${source.name}"
            if (source.isDirectory) {
                if (target.isDirectory) source.listFiles().orEmpty().forEach { scan(it, target, display) }
            } else if (target.exists()) {
                conflicts += display
            }
        }
        entries.forEach { entry ->
            if (entry.uri.scheme == ContentResolver.SCHEME_FILE) entry.uri.path?.let(::File)?.takeIf { it.exists() }?.let { scan(it, destination, "") }
        }
        conflicts
    }

    suspend fun deleteFileConflicts(entries: List<FileEntry>, destinationUri: Uri) = withContext(Dispatchers.IO) {
        if (destinationUri.scheme != ContentResolver.SCHEME_FILE) return@withContext
        val destination = destinationUri.path?.let(::File)?.takeIf { it.isDirectory } ?: return@withContext
        fun remove(source: File, destDir: File) {
            val target = File(destDir, source.name)
            if (source.isDirectory) {
                if (target.isDirectory) source.listFiles().orEmpty().forEach { remove(it, target) }
            } else if (target.exists()) {
                target.delete()
            }
        }
        entries.forEach { entry ->
            if (entry.uri.scheme == ContentResolver.SCHEME_FILE) entry.uri.path?.let(::File)?.takeIf { it.exists() }?.let { remove(it, destination) }
        }
    }

    private fun copyStream(input: java.io.InputStream, output: java.io.OutputStream, tracker: ProgressTracker, progress: () -> Unit) {
        val buffer = ByteArray(COPY_BUFFER_SIZE)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            if (read == 0) continue
            output.write(buffer, 0, read)
            tracker.add(read.toLong())
            progress()
        }
        output.flush()
    }

    private class ProgressTracker(private val limit: Long) {
        var done: Long = 0L
            private set

        fun reset() { done = 0L }

        fun add(delta: Long) {
            done += delta
            if (limit > 0L && done > limit) done = limit
        }
    }

    private fun externalName(uri: Uri): String {
        if (isDirect(uri)) return direct(uri)?.name ?: "shared_file"
        val displayName = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
        val fallback = uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        return displayName?.takeIf { it.isNotBlank() } ?: fallback ?: "shared_file"
    }

    private fun copyDirectToDirect(source: File, destination: File, tracker: ProgressTracker, progress: () -> Unit): File? {
        val existing = File(destination, source.name)
        val target = if (source.isDirectory && existing.isDirectory) existing else File(destination, uniqueDirectName(destination, source.name, source.isDirectory))
        return try {
            if (source.isDirectory) {
                if (!target.mkdirs()) return null
                source.listFiles().orEmpty().forEach { child -> if (copyDirectToDirect(child, target, tracker, progress) == null) return null }
            } else {
                FileInputStream(source).use { input -> FileOutputStream(target).use { output -> copyStream(input, output, tracker, progress) } }
            }
            applyLastModified(target, source.lastModified())
            target
        } catch (_: Exception) { target.deleteRecursively(); null }
    }

    private fun copyDocumentToDirect(source: DocumentFile, destination: File, tracker: ProgressTracker, progress: () -> Unit): File? {
        val sourceName = source.name ?: "Untitled"
        val existing = File(destination, sourceName)
        val target = if (source.isDirectory && existing.isDirectory) existing else File(destination, uniqueDirectName(destination, sourceName, source.isDirectory))
        return try {
            if (source.isDirectory) {
                if (!target.mkdirs()) return null
                source.listFiles().forEach { child -> if (copyDocumentToDirect(child, target, tracker, progress) == null) return null }
            } else {
                resolver.openInputStream(source.uri).use { input ->
                    if (input == null) return null
                    FileOutputStream(target).use { output -> BufferedInputStream(input).use { bufferedInput -> BufferedOutputStream(output).use { bufferedOutput -> copyStream(bufferedInput, bufferedOutput, tracker, progress) } } }
                }
            }
            applyLastModified(target, source.lastModified())
            target
        } catch (_: Exception) { target.deleteRecursively(); null }
    }

    private fun copyDirectToDocument(source: File, destination: DocumentFile, tracker: ProgressTracker, progress: () -> Unit): DocumentFile? {
        val existing = destination.findFile(source.name)
        val name = if (source.isDirectory && existing?.isDirectory == true) source.name else uniqueDocumentName(destination, source.name, source.isDirectory)
        return try {
            if (source.isDirectory) {
                val target = if (existing?.isDirectory == true) existing else destination.createDirectory(name) ?: return null
                source.listFiles().orEmpty().forEach { child -> if (copyDirectToDocument(child, target, tracker, progress) == null) return null }
                applyLastModified(target.uri, source.lastModified())
                target
            } else {
                val target = destination.createFile(mimeForName(source.name), name) ?: return null
                FileInputStream(source).use { input -> resolver.openOutputStream(target.uri, "w").use { output -> if (output == null) return null; copyStream(input, output, tracker, progress) } }
                applyLastModified(target.uri, source.lastModified())
                target
            }
        } catch (_: Exception) { null }
    }

    private fun copyDocumentToDocument(source: DocumentFile, destination: DocumentFile, tracker: ProgressTracker, progress: () -> Unit): DocumentFile? {
        val sourceName = source.name ?: "Untitled"
        val existing = destination.findFile(sourceName)
        val name = if (source.isDirectory && existing?.isDirectory == true) sourceName else uniqueDocumentName(destination, sourceName, source.isDirectory)
        return try {
            if (source.isDirectory) {
                val target = if (existing?.isDirectory == true) existing else destination.createDirectory(name) ?: return null
                source.listFiles().forEach { child -> if (copyDocumentToDocument(child, target, tracker, progress) == null) return null }
                applyLastModified(target.uri, source.lastModified())
                target
            } else {
                val target = destination.createFile(source.type ?: mimeForName(source.name.orEmpty()), name) ?: return null
                resolver.openInputStream(source.uri).use { input -> resolver.openOutputStream(target.uri, "w").use { output -> if (input == null || output == null) return null; BufferedInputStream(input).use { bufferedInput -> BufferedOutputStream(output).use { bufferedOutput -> copyStream(bufferedInput, bufferedOutput, tracker, progress) } } } }
                applyLastModified(target.uri, source.lastModified())
                target
            }
        } catch (_: Exception) { null }
    }

    private fun applyLastModified(target: File, modified: Long) {
        if (modified > 0L) target.setLastModified(modified)
    }

    private fun applyLastModified(target: Uri, modified: Long) {
        if (modified <= 0L) return
        if (isDirect(target)) {
            target.path?.let(::File)?.setLastModified(modified)
        } else {
            runCatching {
                resolver.update(target, ContentValues().apply { put(DocumentsContract.Document.COLUMN_LAST_MODIFIED, modified) }, null, null)
            }
        }
    }

    private fun copyDirectViaShell(source: File, destination: File, move: Boolean): Boolean {
        prepareWrite(destination)
        prepareWrite(source)
        val sourcePath = source.path.trimEnd('/')
        val destinationPath = destination.path.trimEnd('/')
        if (destinationPath == sourcePath || destinationPath.startsWith("$sourcePath/")) return false
        val requested = source.name
        val stem = requested.substringBeforeLast('.', requested)
        val extension = if (!source.isDirectory && requested.contains('.')) ".${requested.substringAfterLast('.')}" else ""
        var index = 0
        var name = requested
        while (shellExists(File(destination, name).path)) {
            index++
            name = "$stem ($index)$extension"
        }
        val target = File(destination, name)
        val command = if (move) "mv ${shellQuote(source.path)} ${shellQuote(target.path)}"
        else "cp -r ${shellQuote(source.path)} ${shellQuote(target.path)}"
        return runElevated(command) != null
    }

    private fun deleteSource(uri: Uri): Boolean = if (isDirect(uri)) direct(uri)?.deleteRecursively() == true else document(uri)?.delete() == true

    private fun sourceWouldContainDestination(sourceUri: Uri, destination: File): Boolean {
        if (!isDirect(sourceUri)) return false
        val source = direct(sourceUri) ?: return true
        return source.isDirectory && runCatching { destination.canonicalPath.startsWith(source.canonicalPath + File.separator) }.getOrDefault(true)
    }

    private fun validName(name: String) = name.isNotBlank() && !name.contains('/') && !name.contains(File.separator)
    private fun uniqueDirectName(parent: File, requested: String, directory: Boolean): String {
        if (!File(parent, requested).exists()) return requested
        val stem = if (directory) requested else requested.substringBeforeLast('.', requested)
        val extension = if (directory || !requested.contains('.')) "" else ".${requested.substringAfterLast('.')}"
        var index = 1
        while (File(parent, "$stem ($index)$extension").exists()) index++
        return "$stem ($index)$extension"
    }
    private fun uniqueDocumentName(parent: DocumentFile, requested: String, directory: Boolean): String {
        if (parent.findFile(requested) == null) return requested
        val stem = if (directory) requested else requested.substringBeforeLast('.', requested)
        val extension = if (directory || !requested.contains('.')) "" else ".${requested.substringAfterLast('.')}"
        var index = 1
        while (parent.findFile("$stem ($index)$extension") != null) index++
        return "$stem ($index)$extension"
    }

    private fun requiresRoot(directory: File): Boolean {
        val path = directory.path
        return path == "/" || path == "/data" || path.startsWith("/data/") ||
            path.contains("/Android/data") || path.contains("/Android/obb") ||
            SYSTEM_PARTITIONS.any { path == it || path.startsWith("$it/") }
    }

    private fun listViaShellSimple(directory: File, showHidden: Boolean): List<FileEntry> {
        val output = runElevated("ls -1Ap ${shellQuote(directory.path)}") ?: return emptyList()
        return output.lineSequence().mapNotNull { raw ->
            if (raw.isBlank()) return@mapNotNull null
            val isDirectory = raw.endsWith('/')
            val name = raw.removeSuffix("/")
            if (name.isBlank() || name == "." || name == ".." || (!showHidden && name.startsWith('.'))) return@mapNotNull null
            FileEntry(
                Uri.fromFile(File(directory, name)),
                name,
                if (isDirectory) null else mimeForName(name),
                isDirectory,
                0L,
                0L,
                -1
            )
        }.toList()
    }

    private fun listViaShell(directory: File, showHidden: Boolean): List<FileEntry> {
        val script = """
            cd ${shellQuote(directory.path)} && for f in * .[!.]* ..?*; do
              if [ -e "${'$'}f" ] || [ -L "${'$'}f" ]; then
                if [ -d "${'$'}f" ]; then c=${'$'}(ls -1A "${'$'}f" 2>/dev/null | wc -l); printf 'd\037%s\037%s\n' "${'$'}{c:-0}" "${'$'}f";
                else s=${'$'}(wc -c < "${'$'}f" 2>/dev/null); printf 'f\037%s\037%s\n' "${'$'}{s:-0}" "${'$'}f"; fi
              fi
            done
        """.trimIndent()
        val output = runElevated(script) ?: return emptyList()
        return output.lineSequence().mapNotNull { line ->
            val parts = line.split('\u001f')
            if (parts.size < 2) return@mapNotNull null
            val isDirectory = parts[0] == "d"
            val name = parts.last()
            if (name.isBlank() || (!showHidden && name.startsWith('.'))) return@mapNotNull null
            val size = if (isDirectory) 0L else parts.getOrNull(1)?.toLongOrNull() ?: 0L
            val childCount = if (isDirectory) parts.getOrNull(1)?.trim()?.toIntOrNull() ?: -1 else 0
            FileEntry(
                Uri.fromFile(File(directory, name)),
                name,
                if (isDirectory) null else mimeForName(name),
                isDirectory,
                size,
                0L,
                childCount
            )
        }.toList()
    }

    private fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

    private fun toEntry(file: File) = FileEntry(Uri.fromFile(file), file.name, if (file.isDirectory) null else mimeForName(file.name), file.isDirectory, if (file.isFile) file.length().coerceAtLeast(0) else 0, file.lastModified().coerceAtLeast(0), if (file.isDirectory) file.listFiles()?.size ?: 0 else 0)
    private fun toEntry(file: DocumentFile) = FileEntry(file.uri, file.name ?: "Untitled", file.type, file.isDirectory, file.length().coerceAtLeast(0), file.lastModified().coerceAtLeast(0), if (file.isDirectory) file.listFiles().size else 0)

    private fun entryComparator(sort: SortOption, ascending: Boolean): Comparator<FileEntry> {
        val comparator = when (sort) {
            SortOption.NAME -> compareBy<FileEntry> { !it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) }
            SortOption.DATE -> compareBy<FileEntry> { !it.isDirectory }.thenByDescending { it.lastModified }
            SortOption.SIZE -> compareBy<FileEntry> { !it.isDirectory }.thenByDescending { it.size }
            SortOption.TYPE -> compareBy<FileEntry> { !it.isDirectory }.thenBy { it.extension }.thenBy { it.name.lowercase(Locale.ROOT) }
        }
        return if (ascending) comparator else comparator.reversed()
    }

    private fun category(file: FileEntry): String {
        val type = file.mimeType.orEmpty(); val ext = file.extension
        return when {
            type.startsWith("image/") -> "image"
            type.startsWith("video/") -> "video"
            type.startsWith("audio/") -> "audio"
            ext in setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz") -> "archive"
            type.startsWith("text/") || type.contains("pdf") || ext in setOf("doc", "docx", "xls", "xlsx", "ppt", "pptx", "epub", "md", "json", "csv", "xml") -> "document"
            else -> "other"
        }
    }

    private fun mimeForName(name: String): String {
        val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: when (extension) {
            "md", "log" -> "text/plain"
            "json" -> "application/json"
            else -> "application/octet-stream"
        }
    }

    private fun operationSummary(total: Int, failed: Int, verb: String): OperationResult = when {
        total == 0 -> OperationResult(false, "Nothing selected")
        failed == 0 -> OperationResult(true, if (total == 1) "Item $verb" else "$total items $verb")
        failed == total -> OperationResult(false, "Could not $verb selected items")
        else -> OperationResult(false, "${total - failed} item(s) $verb; $failed failed")
    }

    companion object {
        private const val COPY_BUFFER_SIZE = 128 * 1024
        private val SYSTEM_PARTITIONS = listOf("/system", "/system_ext", "/product", "/vendor", "/vendor_dlkm", "/system_dlkm", "/odm")
    }
}
