// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Buge Studio

package com.buge.files

import android.net.Uri
import androidx.compose.runtime.Immutable
import java.util.Locale

enum class AppDestination { BROWSE, RECENTS, FAVORITES, STORAGE, SETTINGS }
enum class ViewMode { LIST, GRID, GRID_LARGE }
enum class NavigationDirection { FORWARD, BACK }
enum class SortOption { NAME, DATE, SIZE, TYPE }
enum class ClipboardMode { COPY, MOVE }
enum class ThemePreference { SYSTEM, LIGHT, DARK }
enum class ColorSource { DYNAMIC, INDIGO, OCEAN, FOREST, SUNSET, ORCHID }
enum class TaskType { COPY, MOVE, COMPRESS, EXTRACT }
enum class PaneMode { DEFAULT, DUAL, SWIPE }
enum class TaskState { PENDING, RUNNING, COMPLETED, FAILED }
enum class ArchiveFormat(val extension: String, val sevenZipType: String) {
    SEVEN_ZIP("7z", "7z"),
    ZIP("zip", "zip"),
    TAR("tar", "tar"),
    GZIP("gz", "gzip"),
    XZ("xz", "xz"),
    BZIP2("bz2", "bzip2")
}
enum class ArchiveMethod(val value: String) {
    LZMA2("lzma2"),
    LZMA("lzma"),
    DEFLATE("deflate"),
    BZIP2("bzip2"),
    COPY("copy")
}
data class ArchiveOptions(
    val format: ArchiveFormat = ArchiveFormat.SEVEN_ZIP,
    val level: Int = 5,
    val method: ArchiveMethod = ArchiveMethod.LZMA2,
    val password: String = "",
    val encryptNames: Boolean = false,
    val solid: Boolean = true
)
enum class InstallMethod { SHIZUKU, ROOT }
enum class FabStyle { EXTENDED, ICON, MENU }
enum class AppLanguage(val code: String, val nativeName: String) {
    SYSTEM("system", "System default"),
    ENGLISH("en", "English"),
    FRENCH("fr", "Français"),
    GERMAN("de", "Deutsch"),
    RUSSIAN("ru", "Русский"),
    PORTUGUESE("pt", "Português"),
    PORTUGUESE_BRAZIL("pt-rBR", "Português (Brasil)"),
    SPANISH("es", "Español"),
    CHINESE("zh", "中文 (简体)"),
    CHINESE_TRADITIONAL("zh-rTW", "中文 (繁体)"),
    ARABIC("ar", "العربية"),
    JAPANESE("ja", "日本語"),
    KOREAN("ko", "한국어");

    companion object {
        fun fromCode(code: String?) = entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

fun AppLanguage.resolved(): AppLanguage {
    if (this != AppLanguage.SYSTEM) return this
    val locale = Locale.getDefault()
    val exact = AppLanguage.values().firstOrNull { it != AppLanguage.SYSTEM && it.code.equals(locale.toLanguageTag(), ignoreCase = true) }
    if (exact != null) return exact
    return when (locale.language.lowercase(Locale.ROOT)) {
        "fr" -> AppLanguage.FRENCH
        "de" -> AppLanguage.GERMAN
        "ru" -> AppLanguage.RUSSIAN
        "pt" -> if (locale.country.equals("BR", true)) AppLanguage.PORTUGUESE_BRAZIL else AppLanguage.PORTUGUESE
        "es" -> AppLanguage.SPANISH
        "zh" -> if (locale.country.equals("TW", true) || locale.country.equals("HK", true)) AppLanguage.CHINESE_TRADITIONAL else AppLanguage.CHINESE
        "ar" -> AppLanguage.ARABIC
        "ja" -> AppLanguage.JAPANESE
        "ko" -> AppLanguage.KOREAN
        else -> AppLanguage.ENGLISH
    }
}

@Immutable
data class FileEntry(
    val uri: Uri,
    val name: String,
    val mimeType: String?,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Long,
    val childCount: Int = 0
) {
    val extension: String get() = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
}

data class AndroidUserProfile(val id: Int, val name: String)

data class FileInfo(
    val entry: FileEntry,
    val fullPath: String?,
    val canonicalPath: String?,
    val parentPath: String?,
    val uriText: String,
    val scheme: String,
    val mimeType: String?,
    val extension: String,
    val exactSize: Long,
    val directoryDepth: Int? = null,
    val fileCount: Int? = null,
    val folderCount: Int? = null,
    val totalSize: Long? = null,
    val readable: Boolean? = null,
    val writable: Boolean? = null,
    val executable: Boolean? = null,
    val hidden: Boolean? = null,
    val permissions: String? = null,
    val ownerId: Int? = null,
    val groupId: Int? = null,
    val inode: Long? = null,
    val device: Long? = null,
    val links: Long? = null,
    val blockSize: Long? = null,
    val blocks: Long? = null,
    val modifiedMillis: Long = entry.lastModified,
    val accessedMillis: Long? = null,
    val changedMillis: Long? = null
)

@Immutable
data class StorageBreakdown(
    val documents: Long = 0,
    val images: Long = 0,
    val videos: Long = 0,
    val audio: Long = 0,
    val archives: Long = 0,
    val other: Long = 0,
    val files: Int = 0,
    val folders: Int = 0,
    val documentFiles: Int = 0,
    val imageFiles: Int = 0,
    val videoFiles: Int = 0,
    val audioFiles: Int = 0,
    val archiveFiles: Int = 0,
    val otherFiles: Int = 0,
    val capacity: Long = 0,
    val free: Long = 0,
    val largestFiles: List<FileEntry> = emptyList()
) {
    val total: Long get() = documents + images + videos + audio + archives + other
}

@Immutable
data class AppSettings(
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val colorSource: ColorSource = ColorSource.DYNAMIC,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val viewMode: ViewMode = ViewMode.LIST,
    val compactMode: Boolean = false,
    val showHidden: Boolean = false,
    val showParentItem: Boolean = true,
    val showThumbnails: Boolean = false,
    val hapticFeedback: Boolean = true,
    val rootAccess: Boolean = false,
    val rootCommand: String = "su",
    val shizukuAccess: Boolean = false,
    val installEnabled: Boolean = false,
    val installMethod: InstallMethod = InstallMethod.SHIZUKU,
    val installerPackage: String = "",
    val allowDowngrade: Boolean = true,
    val allowTestPackages: Boolean = false,
    val installAllUsers: Boolean = false,
    val visibleDestinations: Set<AppDestination> = AppDestination.entries.toSet(),
    val alwaysShowCreateButton: Boolean = false,
    val showOperationMessages: Boolean = false,
    val compactSearchButton: Boolean = false,
    val pillNavigation: Boolean = false,
    val defaultDestination: AppDestination = AppDestination.BROWSE,
    val fabStyle: FabStyle = FabStyle.MENU,
    val pureBlack: Boolean = false,
    val useSystemFont: Boolean = false,
    val autoRemount: Boolean = false,
    val sortOption: SortOption = SortOption.NAME,
    val sortAscending: Boolean = true,
    val highlightLastVisited: Boolean = false,
    val keepSearchOnEnter: Boolean = false,
    val paneMode: PaneMode = PaneMode.DEFAULT,
    val dualPaneSplit: Float = 0.5f,
    val defaultPath: List<RootLocation> = emptyList(),
    val dualLeftPath: List<RootLocation> = emptyList(),
    val dualRightPath: List<RootLocation> = emptyList(),
    val swipeLeftPath: List<RootLocation> = emptyList(),
    val swipeRightPath: List<RootLocation> = emptyList()
 ) {
    val showRecents: Boolean get() = AppDestination.RECENTS in visibleDestinations
    val dualPane: Boolean get() = paneMode != PaneMode.DEFAULT
    val swipePane: Boolean get() = paneMode == PaneMode.SWIPE
}

@Immutable
data class RootLocation(val uri: Uri, val label: String)

@Immutable
data class UpdateCheckResult(
    val currentVersion: String,
    val latestVersion: String? = null,
    val downloadUrl: String? = null,
    val updateAvailable: Boolean = false,
    val error: String? = null
)

@Immutable
data class ClipboardState(val entries: List<FileEntry>, val mode: ClipboardMode)

@Immutable
data class FileTask(
    val id: Long,
    val type: TaskType,
    val entries: List<FileEntry>,
    val archiveName: String? = null,
    val archiveOptions: ArchiveOptions? = null,
    val destination: Uri? = null,
    val intoSubdirectory: Boolean = true,
    val state: TaskState = TaskState.PENDING,
    val runs: Int = 0,
    val detail: String? = null
)

data class OperationResult(val success: Boolean, val message: String, val detail: String? = null)