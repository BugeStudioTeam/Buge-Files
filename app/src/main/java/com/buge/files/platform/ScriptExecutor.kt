// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Buge Studio

package com.buge.files

import java.io.File

enum class ScriptPrivilege { NORMAL, SHIZUKU, ROOT }

object ScriptExecutor {
    private val suPaths = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/vendor/bin/su")
    @Volatile private var rootMountMaster: Boolean? = null

    fun run(privilege: ScriptPrivilege, rootCommand: String, command: String, onOutput: (ByteArray, Int) -> Boolean): Int = when (privilege) {
        ScriptPrivilege.NORMAL -> runProcess(listOf("/system/bin/sh", "-c", command), onOutput)
        ScriptPrivilege.SHIZUKU -> runShizuku(command, onOutput)
        ScriptPrivilege.ROOT -> runRoot(rootCommand, command, onOutput)
    }

    private fun runProcess(command: List<String>, onOutput: (ByteArray, Int) -> Boolean): Int = runCatching {
        val process = ProcessBuilder(command).redirectErrorStream(true).start()
        pump(process, onOutput)
    }.getOrElse {
        emit(onOutput, "Shell is not available\n")
        -1
    }

    private fun runShizuku(command: String, onOutput: (ByteArray, Int) -> Boolean): Int {
        if (!ShizukuShell.hasPermission()) {
            emit(onOutput, "Shizuku permission is not granted\n")
            return -1
        }
        val result = ShizukuShell.execStream("($command) 2>&1", onOutput)
        if (result == null) emit(onOutput, "Shizuku service is not available\n")
        return result?.exitCode ?: -1
    }

    private fun runRoot(rootCommand: String, command: String, onOutput: (ByteArray, Int) -> Boolean): Int = runCatching {
        val parts = rootCommand.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.ifEmpty { listOf("su") }
        val name = parts.first()
        val executable = if (name.contains('/')) name else suPaths.firstOrNull { File(it).exists() } ?: name
        val baseArgs = parts.drop(1)
        val mountMaster = baseArgs.none { it == "-mm" || it == "--mount-master" } && supportsMountMaster(executable, baseArgs)
        val args = baseArgs + (if (mountMaster) listOf("-mm") else emptyList()) + listOf("-c", "($command) 2>&1")
        val process = ProcessBuilder(listOf(executable) + args).redirectErrorStream(true).start()
        pump(process, onOutput)
    }.getOrElse {
        emit(onOutput, "Root shell is not available\n")
        -1
    }

    private fun pump(process: Process, onOutput: (ByteArray, Int) -> Boolean): Int {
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
        return process.waitFor()
    }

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

    private fun emit(onOutput: (ByteArray, Int) -> Boolean, text: String) {
        val bytes = text.toByteArray()
        if (bytes.isNotEmpty()) onOutput(bytes, bytes.size)
    }
}
