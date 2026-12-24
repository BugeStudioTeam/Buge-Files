// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Buge Studio

package com.buge.files

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.hzy.libp7zip.P7ZipApi
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorOutputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream
import org.apache.commons.compress.compressors.xz.XZCompressorOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val MAX_EDITOR_BYTES = 2 * 1024 * 1024
private const val MAX_ARCHIVE_ENTRIES = 10_000

data class TextLoadResult(val text: String? = null, val message: String? = null)
data class ArchiveItem(val name: String, val size: Long, val compressedSize: Long, val isDirectory: Boolean)
data class ArchiveReadResult(val items: List<ArchiveItem> = emptyList(), val message: String? = null)

/** Implements tool actions for direct file paths and persisted SAF content URIs. */
class AdvancedToolsRepository(private val context: Context) {
    private val resolver: ContentResolver = context.contentResolver

    suspend fun readText(uri: Uri): TextLoadResult = withContext(Dispatchers.IO) {
        try {
            input(uri)?.use { stream ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val count = stream.read(buffer)
                    if (count <= 0) break
                    total += count
                    if (total > MAX_EDITOR_BYTES) return@withContext TextLoadResult(message = "Files larger than 2 MB are not opened in the editor")
                    output.write(buffer, 0, count)
                }
                TextLoadResult(text = output.toString(StandardCharsets.UTF_8.name()))
            } ?: TextLoadResult(message = "File is no longer available")
        } catch (error: Exception) {
            TextLoadResult(message = "Could not read file: ${error.message.orEmpty().take(80)}")
        }
    }

    suspend fun saveText(uri: Uri, content: String): OperationResult = withContext(Dispatchers.IO) {
        try {
            if (uri.scheme == ContentResolver.SCHEME_FILE) {
                val file = uri.path?.let(::File) ?: return@withContext OperationResult(false, "File is no longer available")
                val temporary = File(file.parentFile, ".${file.name}.buge-tmp")
                FileOutputStream(temporary).bufferedWriter(StandardCharsets.UTF_8).use { it.write(content) }
                if (!temporary.renameTo(file)) {
                    temporary.delete()
                    return@withContext OperationResult(false, "Could not save changes")
                }
            } else {
                resolver.openOutputStream(uri, "wt")?.bufferedWriter(StandardCharsets.UTF_8)?.use { it.write(content) }
                    ?: return@withContext OperationResult(false, "This file cannot be written")
            }
            OperationResult(true, "Changes saved")
        } catch (error: Exception) {
            OperationResult(false, "Could not save: ${error.message.orEmpty().take(80)}")
        }
    }

    suspend fun listZip(uri: Uri): ArchiveReadResult = withContext(Dispatchers.IO) {
        try {
            val stream = input(uri) ?: return@withContext ArchiveReadResult(message = "Archive is no longer available")
            val items = mutableListOf<ArchiveItem>()
            ZipInputStream(BufferedInputStream(stream)).use { zip ->
                while (items.size < MAX_ARCHIVE_ENTRIES) {
                    val entry = zip.nextEntry ?: break
                    items += ArchiveItem(entry.name, entry.size.coerceAtLeast(0), entry.compressedSize.coerceAtLeast(0), entry.isDirectory)
                    zip.closeEntry()
                }
            }
            ArchiveReadResult(items = items.sortedWith(compareBy<ArchiveItem> { !it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) }))
        } catch (error: Exception) {
            ArchiveReadResult(message = "Could not read ZIP archive: ${error.message.orEmpty().take(90)}")
        }
    }

    /** Extracts ZIP/APK/JAR/EPUB containers and blocks directory-traversal (Zip Slip) entry names. */
    suspend fun extractZip(uri: Uri, destinationUri: Uri, intoSubdirectory: Boolean = false): OperationResult = withContext(Dispatchers.IO) {
        val stream = input(uri) ?: return@withContext OperationResult(false, "Archive is no longer available")
        val targetUri = if (intoSubdirectory) prepareSubdirectory(destinationUri, archiveStem(uri)) else destinationUri
        try {
            var extracted = 0
            ZipInputStream(BufferedInputStream(stream)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (!safeArchivePath(entry.name)) return@withContext OperationResult(false, "Unsafe archive path was blocked")
                    val result = if (targetUri.scheme == ContentResolver.SCHEME_FILE) {
                        extractToDirect(zip, entry.name, entry.isDirectory, targetUri)
                    } else {
                        extractToDocument(zip, entry.name, entry.isDirectory, targetUri)
                    }
                    if (!result) return@withContext OperationResult(false, "Could not extract ${entry.name}")
                    if (!entry.isDirectory) extracted++
                    zip.closeEntry()
                }
            }
            OperationResult(true, "Extracted $extracted file(s)")
        } catch (error: Exception) {
            OperationResult(false, "Extraction failed: ${error.message.orEmpty().take(90)}")
        }
    }

    /** Compresses the explicitly selected entries into one ZIP in the current direct-storage or SAF folder. */
    suspend fun compressToZip(entries: List<FileEntry>, destinationUri: Uri, requestedName: String): OperationResult = withContext(Dispatchers.IO) {
        if (entries.isEmpty()) return@withContext OperationResult(false, "Nothing selected")
        val zipName = requestedName.trim().let { if (it.lowercase(Locale.ROOT).endsWith(".zip")) it else "$it.zip" }
        if (zipName.isBlank() || zipName.contains('/') || zipName.contains(File.separator)) return@withContext OperationResult(false, "Enter a valid archive name")
        var directOutput: File? = null
        var documentOutput: DocumentFile? = null
        try {
            val output: OutputStream = if (destinationUri.scheme == ContentResolver.SCHEME_FILE) {
                val parent = destinationUri.path?.let(::File)?.takeIf { it.exists() && it.isDirectory }
                    ?: return@withContext OperationResult(false, "Current folder is unavailable")
                val target = File(parent, zipName)
                if (target.exists()) return@withContext OperationResult(false, "An item with that name already exists")
                directOutput = target
                FileOutputStream(target)
            } else {
                val parent = documentDirectory(destinationUri) ?: return@withContext OperationResult(false, "Current folder is unavailable")
                if (parent.findFile(zipName) != null) return@withContext OperationResult(false, "An item with that name already exists")
                val target = parent.createFile("application/zip", zipName)
                    ?: return@withContext OperationResult(false, "Could not create archive")
                documentOutput = target
                resolver.openOutputStream(target.uri, "w") ?: run {
                    target.delete()
                    return@withContext OperationResult(false, "Could not write archive")
                }
            }
            var packed = 0
            val usedRoots = mutableSetOf<String>()
            ZipOutputStream(BufferedOutputStream(output)).use { zip ->
                entries.forEach { entry ->
                    val root = uniqueArchiveRoot(entry.name, usedRoots)
                    packed += addToZip(entry, root, zip)
                }
            }
            OperationResult(true, "Compressed $packed file(s) into $zipName")
        } catch (error: Exception) {
            directOutput?.delete()
            documentOutput?.delete()
            OperationResult(false, "Compression failed: ${error.message.orEmpty().take(90)}")
        }
    }

    suspend fun extractArchive(archiveUri: Uri, destinationUri: Uri, password: String = "", intoSubdirectory: Boolean = false): OperationResult = withContext(Dispatchers.IO) {
        val (archive, temporary) = prepareArchive(archiveUri) ?: return@withContext OperationResult(false, "Archive is unavailable")
        val parent = destinationUri.path?.let(::File) ?: return@withContext OperationResult(false, "Destination is unavailable")
        val destination = if (intoSubdirectory) File(parent, uniqueDirectoryName(parent, archiveStem(archiveUri))) else parent
        destination.mkdirs()
        val args = mutableListOf("x", "-y", "-o${destination.path}", archive.path)
        if (password.isNotBlank()) args.add("-p$password")
        val code = run7z(args)
        if (temporary) archive.delete()
        if (code == 0) OperationResult(true, "Extracted archive") else OperationResult(false, "Could not extract archive")
    }

    suspend fun compressArchive(entries: List<FileEntry>, destinationUri: Uri, archiveName: String, options: ArchiveOptions): OperationResult = withContext(Dispatchers.IO) {
        val format = options.format
        val name = archiveName.trim().let { if (it.lowercase(Locale.ROOT).endsWith(".${format.extension}")) it else "$it.${format.extension}" }
        if (name.isBlank() || name.contains('/') || name.contains(File.separator)) return@withContext OperationResult(false, "Enter a valid archive name")
        val sources = entries.mapNotNull { entry -> if (entry.uri.scheme == ContentResolver.SCHEME_FILE) entry.uri.path?.let(::File)?.takeIf { it.exists() } else null }
        if (sources.isEmpty()) return@withContext OperationResult(false, "No files selected")
        if (format in setOf(ArchiveFormat.GZIP, ArchiveFormat.XZ, ArchiveFormat.BZIP2) && sources.size != 1) {
            return@withContext OperationResult(false, "This format supports one file")
        }
        if (format in setOf(ArchiveFormat.TAR, ArchiveFormat.GZIP, ArchiveFormat.XZ, ArchiveFormat.BZIP2) || (format == ArchiveFormat.ZIP && options.password.isBlank())) {
            return@withContext compressFallback(entries, destinationUri, name, options)
        }
        var temporary: File? = null
        var documentOutput: DocumentFile? = null
        try {
            val target: File = if (destinationUri.scheme == ContentResolver.SCHEME_FILE) {
                val parent = destinationUri.path?.let(::File)?.takeIf { it.isDirectory } ?: return@withContext OperationResult(false, "Current folder is unavailable")
                val file = File(parent, name)
                if (file.exists()) return@withContext OperationResult(false, "An item with that name already exists")
                file
            } else {
                val parent = documentDirectory(destinationUri) ?: return@withContext OperationResult(false, "Current folder is unavailable")
                if (parent.findFile(name) != null) return@withContext OperationResult(false, "An item with that name already exists")
                File(context.cacheDir, name).also { temporary = it }
            }
            val args = mutableListOf("a", "-t${format.sevenZipType}", "-mx=${options.level}", "-y")
            if (format == ArchiveFormat.SEVEN_ZIP || format == ArchiveFormat.ZIP) {
                args.add("-m0=${options.method.value}")
            }
            if (format == ArchiveFormat.SEVEN_ZIP) {
                args.add("-ms=${if (options.solid) "on" else "off"}")
            }
            if (options.password.isNotBlank()) {
                args.add("-p${options.password}")
                if (format == ArchiveFormat.SEVEN_ZIP && options.encryptNames) args.add("-mhe=on")
            }
            args.add(target.path)
            sources.forEach { args.add(it.path) }
            if (run7z(args) != 0) {
                target.delete()
                if (format != ArchiveFormat.SEVEN_ZIP) {
                    return@withContext compressFallback(entries, destinationUri, name, options)
                }
                return@withContext OperationResult(false, "Compression failed")
            }
            if (temporary != null) {
                val parent = documentDirectory(destinationUri) ?: return@withContext OperationResult(false, "Current folder is unavailable")
                documentOutput = parent.createFile("application/octet-stream", name) ?: return@withContext OperationResult(false, "Could not create archive")
                resolver.openOutputStream(documentOutput.uri, "w")?.use { output -> temporary!!.inputStream().use { it.copyTo(output) } }
                    ?: return@withContext OperationResult(false, "Could not write archive")
            }
            OperationResult(true, "Created $name")
        } catch (error: Exception) {
            documentOutput?.delete()
            OperationResult(false, "Compression failed: ${error.message.orEmpty().take(90)}")
        } finally {
            temporary?.delete()
        }
    }

    private fun compressFallback(entries: List<FileEntry>, destinationUri: Uri, name: String, options: ArchiveOptions): OperationResult {
        val temp = File(context.cacheDir, "fallback-${System.currentTimeMillis()}.${options.format.extension}")
        return try {
            val format = options.format
            if (format == ArchiveFormat.SEVEN_ZIP) return OperationResult(false, "Compression failed")
            if (format in setOf(ArchiveFormat.GZIP, ArchiveFormat.XZ, ArchiveFormat.BZIP2)) {
                val entry = entries.firstOrNull() ?: return OperationResult(false, "No files selected")
                if (entry.isDirectory) return OperationResult(false, "This format supports one file")
                val output = when (format) {
                    ArchiveFormat.GZIP -> GzipCompressorOutputStream(temp.outputStream())
                    ArchiveFormat.XZ -> XZCompressorOutputStream(temp.outputStream())
                    else -> BZip2CompressorOutputStream(temp.outputStream())
                }
                output.use { target -> input(entry.uri)?.use { source -> source.copyTo(target) } ?: return OperationResult(false, "Could not read file") }
            } else if (format == ArchiveFormat.TAR) {
                TarArchiveOutputStream(BufferedOutputStream(temp.outputStream())).use { tar ->
                    tar.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX)
                    addTarEntries(entries, tar, "")
                }
            } else {
                ZipArchiveOutputStream(BufferedOutputStream(temp.outputStream())).use { zip ->
                    zip.setLevel(options.level)
                    addZipEntries(entries, zip, "")
                }
            }
            if (saveArchiveTemp(temp, destinationUri, name)) OperationResult(true, "Created $name") else OperationResult(false, "Could not write archive")
        } catch (error: Exception) {
            OperationResult(false, "Compression failed: ${error.message.orEmpty().take(90)}")
        } finally {
            temp.delete()
        }
    }

    private fun addZipEntries(entries: List<FileEntry>, zip: ZipArchiveOutputStream, basePath: String) {
        entries.forEach { entry ->
            val path = if (basePath.isEmpty()) entry.name else "$basePath/${entry.name}"
            if (entry.isDirectory) {
                zip.putArchiveEntry(ZipArchiveEntry("$path/"))
                zip.closeArchiveEntry()
                addZipEntries(children(entry), zip, path)
            } else {
                zip.putArchiveEntry(ZipArchiveEntry(path))
                input(entry.uri)?.use { it.copyTo(zip) }
                zip.closeArchiveEntry()
            }
        }
    }

    private fun addTarEntries(entries: List<FileEntry>, tar: TarArchiveOutputStream, basePath: String) {
        entries.forEach { entry ->
            val path = if (basePath.isEmpty()) entry.name else "$basePath/${entry.name}"
            if (entry.isDirectory) {
                tar.putArchiveEntry(TarArchiveEntry("$path/"))
                tar.closeArchiveEntry()
                addTarEntries(children(entry), tar, path)
            } else {
                val archiveEntry = TarArchiveEntry(path)
                val sourceFile = entry.uri.path?.let(::File)
                archiveEntry.size = if (sourceFile != null && sourceFile.isFile) sourceFile.length() else entry.size
                tar.putArchiveEntry(archiveEntry)
                input(entry.uri)?.use { it.copyTo(tar) }
                tar.closeArchiveEntry()
            }
        }
    }

    private fun saveArchiveTemp(temp: File, destinationUri: Uri, name: String): Boolean {
        if (destinationUri.scheme == ContentResolver.SCHEME_FILE) {
            val parent = destinationUri.path?.let(::File)?.takeIf { it.isDirectory } ?: return false
            val target = File(parent, name)
            if (target.exists()) return false
            if (temp.renameTo(target)) return true
            return runCatching { temp.inputStream().use { input -> target.outputStream().use { output -> input.copyTo(output) } } }.isSuccess
        }
        val parent = documentDirectory(destinationUri) ?: return false
        if (parent.findFile(name) != null) return false
        val document = parent.createFile("application/octet-stream", name) ?: return false
        return runCatching {
            resolver.openOutputStream(document.uri, "w")?.use { output -> temp.inputStream().use { input -> input.copyTo(output) } } != null
        }.getOrDefault(false)
    }

    private fun prepareArchive(uri: Uri): Pair<File, Boolean>? {
        if (uri.scheme == ContentResolver.SCHEME_FILE) {
            val file = uri.path?.let(::File)?.takeIf { it.exists() } ?: return null
            return file to false
        }
        val temp = File(context.cacheDir, "archive-${System.currentTimeMillis()}")
        return runCatching {
            resolver.openInputStream(uri)?.use { input -> temp.outputStream().use { output -> input.copyTo(output) } }
            temp
        }.getOrNull()?.let { it to true }
    }

    private fun run7z(args: List<String>): Int = runCatching {
        P7ZipApi.executeCommand("7z " + args.joinToString(" ") { quote7z(it) })
    }.getOrDefault(7)

    private fun quote7z(value: String): String = "\"" + value.replace("\"", "\\\"") + "\""

    suspend fun repackArchive(directoryUri: Uri, archiveUri: Uri): OperationResult = withContext(Dispatchers.IO) {
        val root = directoryUri.path?.let(::File)?.takeIf { it.isDirectory } ?: return@withContext OperationResult(false, "Archive folder is unavailable")
        val extension = archiveUri.path?.substringAfterLast('.', "")?.lowercase(Locale.ROOT).orEmpty()
        val format = when (extension) {
            "7z" -> ArchiveFormat.SEVEN_ZIP
            "zip" -> ArchiveFormat.ZIP
            "tar" -> ArchiveFormat.TAR
            "gz", "tgz" -> ArchiveFormat.GZIP
            "xz", "txz" -> ArchiveFormat.XZ
            "bz2", "tbz", "tbz2" -> ArchiveFormat.BZIP2
            else -> ArchiveFormat.ZIP
        }
        val children = root.listFiles().orEmpty()
        if (children.isEmpty()) return@withContext OperationResult(false, "Archive folder is empty")
        if (format in setOf(ArchiveFormat.GZIP, ArchiveFormat.XZ, ArchiveFormat.BZIP2) && children.size != 1) {
            return@withContext OperationResult(false, "This format supports one file")
        }
        val archiveFile = if (archiveUri.scheme == ContentResolver.SCHEME_FILE) archiveUri.path?.let(::File) else null
        val temp = if (archiveFile != null) File(archiveFile.parentFile, ".${archiveFile.name}.repack") else File(context.cacheDir, "repack-${System.currentTimeMillis()}.${format.extension}")
        temp.delete()
        val args = mutableListOf("a", "-t${format.sevenZipType}", "-y", temp.path)
        children.forEach { args.add(it.path) }
        if (run7z(args) != 0 || !temp.exists()) {
            temp.delete()
            return@withContext OperationResult(false, "Could not update archive")
        }
        val saved = if (archiveFile != null) {
            if (archiveFile.exists()) archiveFile.delete()
            if (!temp.renameTo(archiveFile)) {
                runCatching { temp.inputStream().use { input -> archiveFile.outputStream().use { output -> input.copyTo(output) } } }.isSuccess
            } else true
        } else {
            runCatching {
                resolver.openOutputStream(archiveUri, "wt")?.use { output -> temp.inputStream().use { it.copyTo(output) } } != null
            }.getOrDefault(false)
        }
        temp.delete()
        if (saved) OperationResult(true, "Archive updated") else OperationResult(false, "Could not save archive")
    }

    private fun addDirectoryToZip(root: File, current: File, zip: ZipOutputStream, basePath: String) {
        current.listFiles().orEmpty().forEach { child ->
            val path = if (basePath.isEmpty()) child.name else "$basePath/${child.name}"
            if (child.isDirectory) {
                zip.putNextEntry(ZipEntry("$path/"))
                zip.closeEntry()
                addDirectoryToZip(root, child, zip, path)
            } else {
                zip.putNextEntry(ZipEntry(path))
                FileInputStream(child).use { input -> input.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    suspend fun sha256(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            input(uri)?.use { stream ->
                val buffer = ByteArray(32 * 1024)
                while (true) {
                    val count = stream.read(buffer)
                    if (count <= 0) break
                    digest.update(buffer, 0, count)
                }
                digest.digest().joinToString("") { "%02x".format(it) }
            }
        } catch (_: Exception) { null }
    }

    private fun input(uri: Uri): InputStream? = if (uri.scheme == ContentResolver.SCHEME_FILE) {
        uri.path?.let(::File)?.takeIf { it.exists() }?.let(::FileInputStream)
    } else resolver.openInputStream(uri)

    private fun documentDirectory(uri: Uri): DocumentFile? = (DocumentFile.fromTreeUri(context, uri) ?: DocumentFile.fromSingleUri(context, uri))
        ?.takeIf { it.exists() && it.isDirectory && it.canWrite() }

    private fun children(entry: FileEntry): List<FileEntry> = if (entry.uri.scheme == ContentResolver.SCHEME_FILE) {
        entry.uri.path?.let(::File)?.takeIf { it.exists() && it.isDirectory }?.listFiles().orEmpty().map { file ->
            FileEntry(Uri.fromFile(file), file.name, if (file.isDirectory) null else mimeForName(file.name), file.isDirectory, if (file.isFile) file.length() else 0L, file.lastModified(), if (file.isDirectory) file.listFiles()?.size ?: 0 else 0)
        }
    } else {
        (DocumentFile.fromSingleUri(context, entry.uri) ?: DocumentFile.fromTreeUri(context, entry.uri))?.takeIf { it.isDirectory }?.listFiles().orEmpty().map { file ->
            FileEntry(file.uri, file.name ?: "Untitled", file.type, file.isDirectory, file.length(), file.lastModified(), if (file.isDirectory) file.listFiles().size else 0)
        }
    }

    private fun addToZip(entry: FileEntry, archivePath: String, zip: ZipOutputStream): Int {
        val normalized = archivePath.trim('/').replace('\\', '/')
        if (normalized.isBlank() || normalized.split('/').any { it == ".." }) throw IllegalArgumentException("Unsafe file name")
        return if (entry.isDirectory) {
            zip.putNextEntry(ZipEntry("$normalized/"))
            zip.closeEntry()
            children(entry).sumOf { child -> addToZip(child, "$normalized/${child.name}", zip) }
        } else {
            zip.putNextEntry(ZipEntry(normalized))
            input(entry.uri)?.use { stream -> BufferedInputStream(stream).use { it.copyTo(zip) } }
                ?: throw IllegalStateException("Could not read ${entry.name}")
            zip.closeEntry()
            1
        }
    }

    private fun uniqueArchiveRoot(requested: String, used: MutableSet<String>): String {
        val clean = requested.replace('/', '_').replace('\\', '_').ifBlank { "Untitled" }
        if (used.add(clean)) return clean
        val stem = clean.substringBeforeLast('.', clean)
        val extension = if (clean.contains('.')) ".${clean.substringAfterLast('.')}" else ""
        var index = 1
        while (!used.add("$stem ($index)$extension")) index++
        return "$stem ($index)$extension"
    }

    private fun extractToDirect(zip: ZipInputStream, name: String, directory: Boolean, destinationUri: Uri): Boolean {
        val root = destinationUri.path?.let(::File)?.canonicalFile ?: return false
        val target = File(root, name).canonicalFile
        if (target.path != root.path && !target.path.startsWith(root.path + File.separator)) return false
        return if (directory) target.exists() || target.mkdirs() else {
            target.parentFile?.mkdirs()
            FileOutputStream(target).use { output -> BufferedOutputStream(output).use { bufferedOutput -> zip.copyTo(bufferedOutput) } }
            true
        }
    }

    private fun extractToDocument(zip: ZipInputStream, name: String, directory: Boolean, destinationUri: Uri): Boolean {
        val root = DocumentFile.fromTreeUri(context, destinationUri)?.takeIf { it.exists() && it.isDirectory } ?: return false
        val parts = name.trimEnd('/').split('/').filter { it.isNotBlank() }
        if (parts.isEmpty()) return true
        var parent = root
        val folders = if (directory) parts else parts.dropLast(1)
        folders.forEach { part -> parent = parent.findFile(part)?.takeIf { it.isDirectory } ?: parent.createDirectory(part) ?: return false }
        if (directory) return true
        val requested = parts.last()
        parent.findFile(requested)?.delete()
        val output = parent.createFile(mimeForName(requested), requested) ?: return false
        resolver.openOutputStream(output.uri, "w")?.use { stream -> BufferedOutputStream(stream).use { bufferedOutput -> zip.copyTo(bufferedOutput) } } ?: return false
        return true
    }
    private fun safeArchivePath(name: String): Boolean {
        val normalized = name.replace('\\', '/')
        return normalized.isNotBlank() && !normalized.startsWith('/') && !normalized.split('/').any { it == ".." }
    }

    private fun archiveDisplayName(uri: Uri): String {
        val name = if (uri.scheme == ContentResolver.SCHEME_FILE) {
            uri.path?.substringAfterLast('/')
        } else {
            runCatching { DocumentFile.fromSingleUri(context, uri)?.name }.getOrNull() ?: uri.lastPathSegment
        }
        return name?.takeIf { it.isNotBlank() } ?: "Archive"
    }

    private fun archiveStem(uri: Uri): String {
        val label = archiveDisplayName(uri)
        val stem = label.substringBeforeLast('.', label)
        val sanitized = stem.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().trim('.')
        return sanitized.ifBlank { "Archive" }
    }

    private fun uniqueDirectoryName(parent: File, requested: String): String {
        if (!File(parent, requested).exists()) return requested
        var index = 1
        while (File(parent, "$requested ($index)").exists()) index++
        return "$requested ($index)"
    }

    private fun prepareSubdirectory(destinationUri: Uri, requested: String): Uri {
        if (destinationUri.scheme == ContentResolver.SCHEME_FILE) {
            val parent = destinationUri.path?.let(::File) ?: return destinationUri
            val target = File(parent, uniqueDirectoryName(parent, requested))
            target.mkdirs()
            return Uri.fromFile(target)
        }
        val parent = DocumentFile.fromTreeUri(context, destinationUri)?.takeIf { it.exists() && it.isDirectory }
            ?: return destinationUri
        var name = requested
        var index = 1
        while (parent.findFile(name) != null) {
            name = "$requested (${index++})"
        }
        val created = parent.createDirectory(name) ?: return destinationUri
        return created.uri
    }

    private fun mimeForName(name: String): String = when (name.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
        "txt", "md", "log", "csv", "xml", "yaml", "yml", "kt", "java", "py", "js", "ts", "json" -> "text/plain"
        else -> "application/octet-stream"
    }
}

fun FileEntry.isImageFile(): Boolean = mimeType.orEmpty().startsWith("image/") || extension in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")
fun FileEntry.isVideoFile(): Boolean = mimeType.orEmpty().startsWith("video/") || extension in setOf("mp4", "mkv", "webm", "avi", "mov", "3gp", "m4v", "flv", "wmv")
fun FileEntry.isAudioFile(): Boolean = mimeType.orEmpty().startsWith("audio/") || extension in setOf("mp3", "wav", "flac", "aac", "ogg", "m4a", "opus", "wma")
fun FileEntry.isZipContainer(): Boolean = extension in setOf("zip", "apk", "jar", "epub", "cbz", "7z", "rar", "tar", "gz", "tgz", "xz", "txz", "bz2", "tbz", "tbz2")
fun FileEntry.detectedEditorFormat(): String = when (extension) {
    "md", "markdown" -> "Markdown"
    "html", "htm" -> "HTML"
    "xml" -> "XML"
    "json" -> "JSON"
    "kt", "kts" -> "Kotlin"
    "java" -> "Java"
    "py" -> "Python"
    "js", "jsx" -> "JavaScript"
    "ts", "tsx" -> "TypeScript"
    "css" -> "CSS"
    "sql" -> "SQL"
    "c", "cpp", "h", "hpp" -> "C/C++"
    else -> "Text"
}
fun FileEntry.isEditableText(): Boolean = mimeType.orEmpty().startsWith("text/") || extension in setOf("kt", "kts", "java", "xml", "json", "yaml", "yml", "properties", "gradle", "md", "txt", "csv", "html", "css", "js", "ts", "tsx", "jsx", "py", "sh", "sql", "c", "cpp", "h", "hpp", "go", "rs", "toml", "ini", "log")
fun FileEntry.isThumbnailSafe(): Boolean {
    if (isDirectory) return false
    if (!isImageFile() && !isVideoFile() && !isAudioFile()) return false
    if (isImageFile()) {
        if (extension in setOf("tif", "tiff")) return false
        if (size > 16L * 1024 * 1024) return false
    }
    return true
}
fun FileEntry.isSafeImagePreview(): Boolean {
    if (!isImageFile()) return false
    if (extension in setOf("tif", "tiff")) return false
    return size <= 24L * 1024 * 1024
}