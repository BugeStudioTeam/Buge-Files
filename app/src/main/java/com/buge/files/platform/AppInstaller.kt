// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Buge Studio

package com.buge.files

import android.content.ContentResolver
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipInputStream

class AppInstaller(private val context: Context) {
    private val resolver: ContentResolver = context.contentResolver

    suspend fun listProfiles(settings: AppSettings): List<AndroidUserProfile> = withContext(Dispatchers.IO) {
        val output = run(settings, "pm list users")?.output.orEmpty()
        Regex("UserInfo\\{(\\d+):([^:]*):[^}]*\\}").findAll(output).map { match ->
            AndroidUserProfile(match.groupValues[1].toIntOrNull() ?: 0, match.groupValues[2].ifBlank { "User" })
        }.distinctBy { it.id }.toList().ifEmpty {
            listOf(AndroidUserProfile(android.os.Process.myUid() / 100000, "Current user"))
        }
    }

    suspend fun install(file: FileEntry, settings: AppSettings, selectedPackages: Set<String>? = null, userIds: Set<Int>? = null): OperationResult = withContext(Dispatchers.IO) {
        val apks = prepareApks(file, selectedPackages) ?: return@withContext failure("APK is not available")
        installPrepared(apks, settings, userIds)
    }

    suspend fun installApks(files: List<FileEntry>, settings: AppSettings, userIds: Set<Int>? = null): OperationResult = withContext(Dispatchers.IO) {
        val apks = prepareApkFiles(files) ?: return@withContext failure("APK files are not available")
        installPrepared(apks, settings, userIds)
    }

    private fun installPrepared(apks: List<File>, settings: AppSettings, userIds: Set<Int>?): OperationResult {
        val stagingDir = "/data/local/tmp/buge_install_${System.currentTimeMillis()}"
        return try {
            val staged = stageAll(settings, apks, stagingDir)
            if (!staged) return failure("Could not stage APK files")
            val modules = userIds?.filter { it >= 0 }?.takeIf { it.isNotEmpty() }
            val commands = if (modules != null) {
                modules.map { userId -> installCommand(settings, userId, apks, stagingDir) }
            } else {
                listOf(installCommand(settings, null, apks, stagingDir))
            }
            val result = run(settings, commands.joinToString("\n")) ?: return failure("Installation is unavailable")
            val output = result.output.trim()
            val lowered = output.lowercase()
            val success = result.exitCode == 0 && !lowered.contains("failure") && !lowered.contains("error") && !lowered.contains("exception")
            if (success) {
                OperationResult(true, "Installed")
            } else {
                val detail = output.ifBlank { "Installation failed" }
                OperationResult(false, detail.take(220), detail)
            }
        } finally {
            run(settings, "rm -rf ${shellQuote(stagingDir)}")
            apks.forEach { apk -> apk.parentFile?.takeIf { it.name.startsWith("install_") }?.deleteRecursively() ?: apk.delete() }
        }
    }

    private fun prepareApkFiles(files: List<FileEntry>): List<File>? = runCatching {
        val baseDir = context.externalCacheDir ?: context.cacheDir
        val directory = File(baseDir, "install_${System.currentTimeMillis()}")
        directory.mkdirs()
        val ordered = files.filter { !it.isDirectory && it.extension == "apk" }
            .sortedBy { if (it.name.contains("base", ignoreCase = true)) 0 else 1 }
        val outputFiles = mutableListOf<File>()
        ordered.forEach { file ->
            val input = openStream(file) ?: return null
            var name = file.name.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "split.apk" }
            var target = File(directory, name)
            var index = 1
            while (target.exists()) {
                name = "${file.name.substringBeforeLast('.', "split").replace(Regex("[^A-Za-z0-9._-]"), "_")}_$index.apk"
                target = File(directory, name)
                index++
            }
            input.use { source -> target.outputStream().use { output -> source.copyTo(output) } }
            if (target.length() > 0L) outputFiles += target
        }
        if (outputFiles.isEmpty()) {
            directory.deleteRecursively()
            null
        } else {
            outputFiles
        }
    }.getOrNull()

    private fun installFlags(settings: AppSettings, userId: Int?): List<String> = buildList {
        add("-r")
        if (settings.allowDowngrade) add("-d")
        if (settings.allowTestPackages) add("-t")
        if (userId != null) {
            add("--user")
            add(userId.toString())
        } else if (settings.installAllUsers) {
            add("--user")
            add("all")
        }
        if (settings.installerPackage.isNotBlank()) {
            add("-i")
            add(settings.installerPackage.trim())
        }
    }

    private fun installCommand(settings: AppSettings, userId: Int?, apks: List<File>, stagingDir: String): String {
        val flags = installFlags(settings, userId).joinToString(" ")
        return if (apks.size == 1) {
            "pm install $flags ${shellQuote("$stagingDir/${apks[0].name}")} || exit 1"
        } else {
            val writes = apks.joinToString("\n") { apk ->
                "pm install-write \"\$SESSION\" ${shellQuote(apk.name)} ${shellQuote("$stagingDir/${apk.name}")} || exit 1"
            }
            """
                SESSION=${'$'}(pm install-create $flags | sed -n 's/.*\[\([0-9][0-9]*\)\].*/\1/p')
                [ -n "${'$'}SESSION" ] || { echo "install-create failed"; exit 1; }
                $writes
                pm install-commit "${'$'}SESSION" || exit 1
            """.trimIndent()
        }
    }

    private fun stageAll(settings: AppSettings, apks: List<File>, stagingDir: String): Boolean {
        val commands = buildList {
            add("mkdir -p ${shellQuote(stagingDir)}")
            apks.forEach { apk ->
                val target = "$stagingDir/${apk.name}"
                add("cp ${shellQuote(apk.path)} ${shellQuote(target)}")
                add("chmod 644 ${shellQuote(target)}")
            }
        }.joinToString(" && ")
        val result = run(settings, commands) ?: return false
        return result.exitCode == 0
    }

    private fun prepareApks(file: FileEntry, selectedPackages: Set<String>?): List<File>? = runCatching {
        val baseDir = context.externalCacheDir ?: context.cacheDir
        if (file.extension == "apk") {
            val target = File(baseDir, "install_${System.currentTimeMillis()}.apk")
            val input = openStream(file) ?: return null
            input.use { source -> target.outputStream().use { output -> source.copyTo(output) } }
            if (target.length() > 0L) listOf(target) else { target.delete(); null }
        } else {
            val directory = File(baseDir, "install_${System.currentTimeMillis()}")
            directory.mkdirs()
            val outputFiles = mutableListOf<File>()
            val input = openStream(file) ?: return null
            input.use { source ->
                ZipInputStream(source).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        val baseName = entry.name.substringAfterLast('/')
                        if (!entry.isDirectory && baseName.lowercase().endsWith(".apk") && baseName.isNotBlank() && (selectedPackages == null || baseName in selectedPackages)) {
                            var name = baseName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                            var target = File(directory, name)
                            var index = 1
                            while (target.exists()) {
                                name = "${baseName.substringBeforeLast('.')}_$index.apk"
                                target = File(directory, name)
                                index++
                            }
                            target.outputStream().use { output -> zip.copyTo(output) }
                            if (target.length() > 0L) outputFiles += target
                        }
                        zip.closeEntry()
                    }
                }
            }
            if (outputFiles.isEmpty()) {
                directory.deleteRecursively()
                null
            } else {
                outputFiles
            }
        }
    }.getOrNull()

    private fun openStream(file: FileEntry) = if (file.uri.scheme == ContentResolver.SCHEME_FILE) {
        file.uri.path?.let(::File)?.takeIf { it.exists() }?.inputStream()
    } else {
        resolver.openInputStream(file.uri)
    }

    private fun run(settings: AppSettings, command: String): ShellResult? = when (settings.installMethod) {
        InstallMethod.ROOT -> runAsRoot(settings.rootCommand, command)
        InstallMethod.SHIZUKU -> ShizukuShell.exec(command)
    }

    private fun runAsRoot(rootCommand: String, command: String): ShellResult? = runCatching {
        val parts = rootCommand.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.ifEmpty { listOf("su") }
        val name = parts.first()
        val executable = if (name.contains('/')) name else listOf(
            "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/vendor/bin/su"
        ).firstOrNull { File(it).exists() } ?: name
        val process = ProcessBuilder(listOf(executable) + parts.drop(1) + listOf("-c", command)).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        ShellResult(process.waitFor(), output)
    }.getOrNull()

    private fun failure(message: String): OperationResult = OperationResult(false, message, message)

    private fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
}
