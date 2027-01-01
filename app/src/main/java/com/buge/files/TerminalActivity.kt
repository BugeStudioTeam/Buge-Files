// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Buge Studio

package com.buge.files

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CodingErrorAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext

class TerminalActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scriptPath = intent.getStringExtra(EXTRA_PATH).orEmpty()
        val privilege = ScriptPrivilege.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_PRIVILEGE) } ?: ScriptPrivilege.NORMAL
        val rootCommand = intent.getStringExtra(EXTRA_ROOT_COMMAND) ?: "su"
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )
        setContent {
            TerminalScreen(scriptPath, privilege, rootCommand)
        }
    }

    companion object {
        private const val EXTRA_PATH = "com.buge.files.extra.SCRIPT_PATH"
        private const val EXTRA_PRIVILEGE = "com.buge.files.extra.SCRIPT_PRIVILEGE"
        private const val EXTRA_ROOT_COMMAND = "com.buge.files.extra.ROOT_COMMAND"

        fun intent(context: Context, path: String, privilege: ScriptPrivilege, rootCommand: String): Intent =
            Intent(context, TerminalActivity::class.java).apply {
                putExtra(EXTRA_PATH, path)
                putExtra(EXTRA_PRIVILEGE, privilege.name)
                putExtra(EXTRA_ROOT_COMMAND, rootCommand)
            }
    }
}

@Composable
private fun TerminalScreen(scriptPath: String, privilege: ScriptPrivilege, rootCommand: String) {
    val handler = remember { Handler(Looper.getMainLooper()) }
    val decoder = remember { Utf8StreamDecoder() }
    val scrollState = rememberScrollState()
    var output by remember { mutableStateOf("") }

    LaunchedEffect(scriptPath, privilege, rootCommand) {
        if (scriptPath.isBlank()) {
            output = "Script path is not available\n"
            return@LaunchedEffect
        }
        val command = shellCommand(scriptPath)
        output = "\$ $command\n"
        val job = coroutineContext[Job]
        val exitCode = withContext(Dispatchers.IO) {
            ScriptExecutor.run(privilege, rootCommand, command) { bytes, count ->
                val text = decoder.decode(bytes, count)
                if (text.isNotEmpty()) handler.post { output += text }
                job?.isActive != false
            }
        }
        handler.post { output += "\n[process exited with code $exitCode]\n" }
    }

    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.maxValue }.collect { scrollState.scrollTo(it) }
    }

    Box(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().navigationBarsPadding()) {
        Text(
            text = output,
            color = Color.White,
            style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp),
            modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(12.dp)
        )
    }
}

private fun shellCommand(scriptPath: String): String {
    val directory = File(scriptPath).parentFile?.absolutePath
    val quoted = shellQuote(scriptPath)
    return if (directory.isNullOrBlank()) "sh $quoted" else "cd ${shellQuote(directory)} && sh $quoted"
}

private fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

private class Utf8StreamDecoder {
    private val decoder = Charsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPLACE)
        .onUnmappableCharacter(CodingErrorAction.REPLACE)
    private var pending = ByteArray(0)

    fun decode(bytes: ByteArray, count: Int): String {
        if (count <= 0) return ""
        val input = ByteBuffer.wrap(pending + bytes.copyOf(count))
        val output = CharBuffer.allocate(input.remaining())
        decoder.decode(input, output, false)
        pending = ByteArray(input.remaining()).also { input.get(it) }
        output.flip()
        return output.toString()
    }
}
