// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Buge Studio

@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.buge.files

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.SystemClock
import android.util.LruCache
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Pending
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExpandedFullScreenContainedSearchBar
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberContainedSearchBarState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import me.zhanghai.android.appiconloader.AppIconLoader
import java.io.File
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun BugeApp(
    viewModel: BugeViewModel,
    onRequestFolder: () -> Unit,
    onRequestDirectStorage: () -> Unit,
    onRequestLocalNetwork: ((() -> Unit) -> Unit) = { it() },
    onOpenFile: (FileEntry) -> Unit,
    onPickFiles: (List<FileEntry>) -> Unit = {},
    onOpenWith: (FileEntry) -> Unit = onOpenFile,
    onOpenWithType: (FileEntry, String) -> Unit = { entry, _ -> onOpenFile(entry) },
    onOpenWithPackage: (FileEntry, String, String) -> Unit = { entry, _, _ -> onOpenFile(entry) },
    onRunScript: (FileEntry, ScriptPrivilege) -> Unit = { _, _ -> },
    onInstallApk: (FileEntry) -> Unit,
    onInstallApkWithProfiles: (List<FileEntry>, Set<Int>) -> Unit = { _, _ -> },
    onInstallApkFiles: (List<FileEntry>) -> Unit = {},
    onEditorDismiss: () -> Unit = {},
    onShareFiles: (List<FileEntry>) -> Unit,
    pickOnly: Boolean = false,
    saveIncoming: Boolean = false,
    incomingUris: List<Uri> = emptyList(),
    onSaveIncoming: suspend (Uri, Boolean) -> Unit = { _, _ -> }
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val roots by viewModel.roots.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val fileFavorites by viewModel.fileFavorites.collectAsStateWithLifecycle()
    val currentRoot by viewModel.currentRoot.collectAsStateWithLifecycle()
    val directStorageAvailable by viewModel.directStorageAvailable.collectAsStateWithLifecycle()
    val rootAvailable by viewModel.rootAvailable.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val secondaryRoot by viewModel.secondaryRoot.collectAsStateWithLifecycle()
    val secondaryEntries by viewModel.secondaryEntries.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val searchPath by viewModel.searchPath.collectAsStateWithLifecycle()
    val storage by viewModel.storage.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val language = settings.language.resolved()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
    val wide = screenWidthDp >= 600.dp
    val dualPaneAllowed = screenWidthDp >= 360.dp
    val dualPaneActive = settings.dualPane && dualPaneAllowed
    val activeSecondary = dualPaneActive && viewModel.secondaryActive
    val snackbars = remember { SnackbarHostState() }
    val clipboardManager = LocalClipboardManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val imeVisible = WindowInsets.isImeVisible
    var showRootMenu by remember { mutableStateOf(false) }
    var editingSmbRoot by remember { mutableStateOf<RootLocation?>(null) }
    var showActions by remember { mutableStateOf(false) }
    var showTasks by remember { mutableStateOf(false) }
    var fabMenuExpanded by remember { mutableStateOf(false) }
    var createFabVisible by remember { mutableStateOf(true) }
    var compactSearchExpanded by remember { mutableStateOf(!settings.compactSearchButton) }
    LaunchedEffect(settings.compactSearchButton) { compactSearchExpanded = !settings.compactSearchButton }
    LaunchedEffect(settings.alwaysShowCreateButton) {
        if (settings.alwaysShowCreateButton) createFabVisible = true
    }
    val activeTask = tasks.firstOrNull { it.id == viewModel.activeTaskId }
    val shizukuAvailable = viewModel.shizukuAvailable
    val shizukuPermission = viewModel.shizukuPermission
    var showCreateFile by remember { mutableStateOf(false) }
    var showCreateFolder by remember { mutableStateOf(false) }
    var showCompress by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FileEntry?>(null) }
    var bulkRenameRequest by remember { mutableStateOf(false) }
    var openAsTarget by remember { mutableStateOf<FileEntry?>(null) }
    var openAsMime by remember { mutableStateOf<String?>(null) }
    var deleteRequest by remember { mutableStateOf<List<FileEntry>?>(null) }
    val selected = if (activeSecondary) viewModel.secondarySelectedEntries() else viewModel.selectedEntries()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var lastExitBackPress by remember { mutableLongStateOf(0L) }
    var lastEditorDismiss by remember { mutableLongStateOf(0L) }

    LaunchedEffect(viewModel.destination, viewModel.isSearching) {
        if (viewModel.destination != AppDestination.BROWSE || viewModel.isSearching) fabMenuExpanded = false
    }

    LaunchedEffect(viewModel.smbDialogVisible) {
        if (!viewModel.smbDialogVisible) editingSmbRoot = null
    }
    LaunchedEffect(viewModel.message) {
        viewModel.message?.let {
            snackbars.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    BackHandler(enabled = true) {
        if (fabMenuExpanded) {
            fabMenuExpanded = false
            return@BackHandler
        }
        when {
            viewModel.editorTarget != null -> {
                viewModel.dismissEditor()
                onEditorDismiss()
                lastExitBackPress = 0L
                lastEditorDismiss = SystemClock.elapsedRealtime()
            }
            viewModel.selection.isNotEmpty() -> viewModel.clearSelection()
            viewModel.isSearching -> {
                viewModel.setSearchActive(false)
                if (settings.compactSearchButton) compactSearchExpanded = false
                keyboardController?.hide()
            }
            viewModel.destination != AppDestination.BROWSE -> viewModel.selectDestination(AppDestination.BROWSE)
            viewModel.isInsideArchive() -> viewModel.leaveArchive()
            viewModel.secondarySelection.isNotEmpty() -> viewModel.clearSecondarySelection()
            viewModel.navigationPath.size > 1 && !(dualPaneActive && viewModel.secondaryActive) -> viewModel.navigateUp()
            dualPaneActive && viewModel.secondaryActive && viewModel.secondaryPath.size > 1 -> viewModel.navigateSecondaryUp()
            viewModel.secondaryActive -> viewModel.setActivePane(false)
            viewModel.navigationPath.size > 1 -> viewModel.navigateUp()
            viewModel.hasReturnDestination() -> viewModel.leaveBrowseToPrevious()
            else -> {
                val now = SystemClock.elapsedRealtime()
                if (now - lastEditorDismiss <= 500L) return@BackHandler
                if (now - lastExitBackPress <= 2000L) {
                    (context as? Activity)?.finish()
                } else {
                    lastExitBackPress = now
                    Toast.makeText(context, "Press back again to exit", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    BugeTheme(settings) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxSize()) {
                if (!pickOnly && wide && !settings.pillNavigation) {
                    BugeNavigationRail(
                        destination = viewModel.destination,
                        language = language,
                        visibleDestinations = settings.visibleDestinations,
                        onSelect = viewModel::selectDestination
                    )
                }
                Scaffold(
                    modifier = Modifier.weight(1f),
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        Column {
                        BugeTopBar(
                            language = language,
                            root = if (dualPaneActive && viewModel.secondaryActive) secondaryRoot else currentRoot,
                            roots = roots,
                            selectionCount = if (activeSecondary) viewModel.secondarySelection.size else viewModel.selection.size,
                            titleText = when (viewModel.destination) {
                                AppDestination.BROWSE -> if (dualPaneActive && viewModel.secondaryActive) {
                                    if (viewModel.secondaryPath.size > 1) viewModel.secondaryPath.lastOrNull()?.label.orEmpty() else ""
                                } else if (viewModel.navigationPath.size > 1) viewModel.navigationPath.lastOrNull()?.label.orEmpty() else ""
                                AppDestination.RECENTS -> language.t("recents")
                                AppDestination.FAVORITES -> language.t("favorites")
                                AppDestination.STORAGE -> language.t("storage")
                                AppDestination.SETTINGS -> language.t("settings")
                            },
                            showBrowseControls = viewModel.destination == AppDestination.BROWSE,
                            viewMode = settings.viewMode,
                            taskCount = tasks.size,
                            onToggleRootMenu = { showRootMenu = !showRootMenu },
                            onSelectRoot = { location ->
                                val select = {
                                    if (dualPaneActive && viewModel.secondaryActive) viewModel.selectSecondaryRoot(location, reportFailure = true)
                                    else viewModel.selectRoot(location, reportFailure = true)
                                    showRootMenu = false
                                }
                                if (SmbUri.isSmb(location.uri)) onRequestLocalNetwork { select() } else select()
                            },
                            onShowTasks = { showTasks = true },
                            onShowActions = { showActions = true },
                            onRefresh = {
                                if (dualPaneActive && viewModel.secondaryActive) viewModel.refreshSecondary(reportFailure = true)
                                else viewModel.refresh(reportFailure = true)
                            },
                            onCopyPath = {
                                val path = viewModel.currentLocationPath()
                                if (path.isBlank()) viewModel.showMessage(language.t("read_failed"))
                                else {
                                    clipboardManager.setText(AnnotatedString(path))
                                    viewModel.showMessage(language.t("path_copied"))
                                }
                            },
                            onChangeView = { viewModel.setViewMode(when (settings.viewMode) { ViewMode.LIST -> ViewMode.GRID; ViewMode.GRID -> ViewMode.GRID_LARGE; ViewMode.GRID_LARGE -> ViewMode.LIST }) },
                            showSearchButton = settings.compactSearchButton && !compactSearchExpanded,
                            onSearch = { compactSearchExpanded = true },
                            sortOption = viewModel.sortOption,
                            ascending = viewModel.ascending,
                            onSort = viewModel::setSort,
                            onToggleAscending = { viewModel.updateAscending(!viewModel.ascending) },
                            onClearSelection = { if (activeSecondary) viewModel.clearSecondarySelection() else viewModel.clearSelection() },
                            onSelectAll = { if (activeSecondary) viewModel.selectAllSecondary() else viewModel.selectAll() },
                            onCopy = {
                                when {
                                    settings.paneMode == PaneMode.SWIPE -> if (activeSecondary) viewModel.copySecondarySelected(ClipboardMode.COPY) else viewModel.copySelected(ClipboardMode.COPY)
                                    activeSecondary -> viewModel.copySecondaryToPrimary(ClipboardMode.COPY)
                                    dualPaneActive -> viewModel.copySelectedToSecondary(ClipboardMode.COPY)
                                    else -> viewModel.copySelected(ClipboardMode.COPY)
                                }
                            },
                            onCut = {
                                when {
                                    settings.paneMode == PaneMode.SWIPE -> if (activeSecondary) viewModel.copySecondarySelected(ClipboardMode.MOVE) else viewModel.copySelected(ClipboardMode.MOVE)
                                    activeSecondary -> viewModel.copySecondaryToPrimary(ClipboardMode.MOVE)
                                    dualPaneActive -> viewModel.copySelectedToSecondary(ClipboardMode.MOVE)
                                    else -> viewModel.copySelected(ClipboardMode.MOVE)
                                }
                            },
                            onRename = {
                                if (selected.size == 1) renameTarget = selected.first() else bulkRenameRequest = true
                            },
                            onCompress = { showCompress = true },
                            onShare = {
                                val currentSelection = if (activeSecondary) viewModel.secondarySelectedEntries() else viewModel.selectedEntries()
                                onShareFiles(currentSelection.ifEmpty { selected })
                            },
                            onDelete = { deleteRequest = selected },
                            canFavorite = selected.any { !it.isDirectory },
                            onFavorite = { selected.filterNot { it.isDirectory }.forEach(viewModel::toggleFileFavorite) },
                            canExtract = selected.any { it.isZipContainer() },
                            onExtract = { viewModel.extractSelected(selected) },
                            canOpenWith = selected.size == 1,
                            onOpenWith = { selected.singleOrNull()?.let(onOpenWith) },
                            onOpenAs = { openAsTarget = selected.singleOrNull(); openAsMime = null },
                            canInstallApks = selected.isNotEmpty() && selected.all { !it.isDirectory && it.extension == "apk" },
                            onInstallApks = { onInstallApkFiles(selected) },
                            rootMenuExpanded = showRootMenu,
                            onAddLocation = onRequestFolder,
                            onAddSmb = { showRootMenu = false; viewModel.showSmbDialog() },
                            onRemoveRoot = viewModel::removeRoot,
                            onSetDefaultPage = {
                                viewModel.setCurrentAsDefaultPage()
                            },
                            pickMode = pickOnly,
                            onPickConfirm = {
                                val files = selected.filter { !it.isDirectory }
                                if (files.isNotEmpty()) onPickFiles(files)
                            },
                            onEditSmbRoot = { location ->
                                editingSmbRoot = location
                                viewModel.clearSmbError()
                                viewModel.showSmbDialog()
                            }
                        )
                        val minimizedProgress = viewModel.operationProgress
                        if (minimizedProgress != null && viewModel.operationMinimized) {
                            OperationProgressBar(
                                progress = minimizedProgress,
                                language = language,
                                onRestore = viewModel::restoreOperation,
                                onCancel = viewModel::cancelRunningTask
                            )
                        }
                        }
                    },
                    bottomBar = {
                        if (pickOnly) {
                        } else if (settings.pillNavigation) {
                            Box(Modifier.fillMaxWidth().height(0.dp).wrapContentHeight(align = Alignment.Bottom, unbounded = true).zIndex(10f)) {
                                BugeNavigationBar(
                                    viewModel.destination,
                                    language,
                                    settings.visibleDestinations,
                                    viewModel::selectDestination,
                                    Modifier.align(Alignment.BottomCenter),
                                    true
                                )
                            }
                        } else if (!wide) {
                            BugeNavigationBar(viewModel.destination, language, settings.visibleDestinations, viewModel::selectDestination, Modifier.zIndex(2f), false)
                        }
                    },
                    floatingActionButton = {
                        if (!pickOnly && viewModel.destination == AppDestination.BROWSE && currentRoot != null && !viewModel.isSearching) {
                            AnimatedVisibility(
                                visible = createFabVisible,
                                modifier = Modifier.zIndex(1f).padding(bottom = if (settings.pillNavigation) 84.dp else 0.dp),
                                enter = slideInVertically(animationSpec = tween(180), initialOffsetY = { it + 250 }),
                                exit = slideOutVertically(animationSpec = tween(180), targetOffsetY = { it + 250 })
                            ) {
                            when (settings.fabStyle) {
                                FabStyle.EXTENDED -> Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    ExtendedFloatingActionButton(
                                        text = { Text(language.t("new_file")) },
                                        icon = { Icon(Icons.Outlined.Description, null) },
                                        onClick = { showCreateFile = true }
                                    )
                                    ExtendedFloatingActionButton(
                                        text = { Text(language.t("new_folder")) },
                                        icon = { Icon(Icons.Rounded.CreateNewFolder, null) },
                                        onClick = { showCreateFolder = true }
                                    )
                                }
                                FabStyle.ICON -> Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    FloatingActionButton(onClick = { showCreateFile = true }) { Icon(Icons.Outlined.Description, language.t("new_file")) }
                                    FloatingActionButton(onClick = { showCreateFolder = true }) { Icon(Icons.Rounded.CreateNewFolder, language.t("new_folder")) }
                                }
                                FabStyle.MENU -> CreateFabMenu(
                                    expanded = fabMenuExpanded,
                                    language = language,
                                    onToggle = { fabMenuExpanded = !fabMenuExpanded },
                                    onNewFile = { fabMenuExpanded = false; showCreateFile = true },
                                    onNewFolder = { fabMenuExpanded = false; showCreateFolder = true }
                                )
                            }
                            }
                        }
                    }
                ) { padding ->
                    Box(Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = viewModel.destination,
                        transitionSpec = { (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith fadeOut()) },
                        label = "destination"
                    ) { destination ->
                        when (destination) {
                            AppDestination.BROWSE -> {
                                LaunchedEffect(dualPaneActive) {
                                    if (dualPaneActive && viewModel.secondaryPath.isEmpty()) {
                                        viewModel.mirrorSecondaryToPrimary()
                                    }
                                }
                                val primaryPane: @Composable (Modifier) -> Unit = { paneModifier ->
                                    BrowseScreen(
                                        viewModel = viewModel,
                                        modifier = paneModifier,
                                        language = language,
                                        root = currentRoot,
                                        directStorageAvailable = directStorageAvailable,
                                        path = viewModel.navigationPath,
                                        entries = if (viewModel.searchQuery.isBlank()) entries else searchResults,
                                        searchActive = viewModel.isSearching && viewModel.searchQuery.isNotBlank(),
                                        searchPath = searchPath,
                                        isLoading = viewModel.isLoading,
                                        viewMode = settings.viewMode,
                                        compact = settings.compactMode || settings.paneMode == PaneMode.DUAL,
                                        showThumbnails = settings.showThumbnails,
                                        showParentItem = settings.showParentItem,
                                        compactSearch = settings.compactSearchButton,
                                        compactSearchExpanded = compactSearchExpanded,
                                        onCompactSearchExpandedChange = { compactSearchExpanded = it },
                                        bottomOverlayPadding = if (settings.pillNavigation) 88.dp else 0.dp,
                                        pickMode = pickOnly,
                                        activeTask = activeTask,
                                        taskCount = tasks.size,
                                        selection = viewModel.selection,
                                        onSelectionChange = viewModel::updateSelection,
                                        isBookmarked = viewModel.navigationPath.lastOrNull()?.let(viewModel::isBookmarked) ?: false,
                                        collapseOnSearch = !settings.keepSearchOnEnter,
                                        onRequestFolder = onRequestFolder,
                                        onRequestDirectStorage = onRequestDirectStorage,
                                        selectionActive = viewModel.selection.isNotEmpty(),
                                        onOpenDirectory = viewModel::openDirectory,
                                        onOpenFile = { if (pickOnly) onOpenFile(it) else viewModel.openEntry(it, onOpenFile) },
                                        onToggleSelection = viewModel::toggleSelection,
                                        isSelected = viewModel::isSelected,
                                        onInfo = viewModel::showInfo,
                                        onToggleBookmark = { viewModel.navigationPath.lastOrNull()?.let(viewModel::toggleBookmark) },
                                        onPaste = viewModel::paste,
                                        onCancelTask = { activeTask?.let { viewModel.cancelTask(it.id) } },
                                        onNavigate = viewModel::navigateTo,
                                        saveIncoming = saveIncoming,
                                        incomingCount = incomingUris.size,
                                        onSaveIncoming = onSaveIncoming,
                                        onFabVisibilityChange = { visible -> createFabVisible = settings.alwaysShowCreateButton || visible },
                                        highlightLastVisited = settings.highlightLastVisited,
                                        lastLeftUri = viewModel.lastLeftUri,
                                        secondary = false,
                                        paneActive = !activeSecondary,
                                        onPaneActivate = { viewModel.setActivePane(false) }
                                    )
                                }
                                val secondaryPane: @Composable (Modifier) -> Unit = { paneModifier ->
                                    BrowseScreen(
                                        viewModel = viewModel,
                                        modifier = paneModifier,
                                        language = language,
                                        root = secondaryRoot,
                                        directStorageAvailable = directStorageAvailable,
                                        path = viewModel.secondaryPath,
                                        entries = secondaryEntries,
                                        searchActive = false,
                                        searchPath = null,
                                        isLoading = viewModel.secondaryLoading,
                                        viewMode = settings.viewMode,
                                        compact = settings.compactMode || settings.paneMode == PaneMode.DUAL,
                                        showThumbnails = settings.showThumbnails,
                                        showParentItem = settings.showParentItem,
                                        compactSearch = settings.compactSearchButton,
                                        compactSearchExpanded = compactSearchExpanded,
                                        onCompactSearchExpandedChange = { compactSearchExpanded = it },
                                        bottomOverlayPadding = if (settings.pillNavigation) 88.dp else 0.dp,
                                        pickMode = pickOnly,
                                        activeTask = activeTask,
                                        taskCount = tasks.size,
                                        selection = viewModel.secondarySelection,
                                        onSelectionChange = viewModel::updateSecondarySelection,
                                        isBookmarked = viewModel.secondaryPath.lastOrNull()?.let(viewModel::isBookmarked) ?: false,
                                        collapseOnSearch = !settings.keepSearchOnEnter,
                                        onRequestFolder = onRequestFolder,
                                        onRequestDirectStorage = onRequestDirectStorage,
                                        selectionActive = viewModel.secondarySelection.isNotEmpty(),
                                        onOpenDirectory = viewModel::openSecondaryDirectory,
                                        onOpenFile = { if (pickOnly) onOpenFile(it) else viewModel.openEntry(it, onOpenFile) },
                                        onToggleSelection = viewModel::toggleSecondarySelection,
                                        isSelected = { it.uri in viewModel.secondarySelection },
                                        onInfo = viewModel::showInfo,
                                        onToggleBookmark = { viewModel.secondaryPath.lastOrNull()?.let(viewModel::toggleBookmark) },
                                        onPaste = viewModel::paste,
                                        onCancelTask = { activeTask?.let { viewModel.cancelTask(it.id) } },
                                        onNavigate = viewModel::navigateSecondaryTo,
                                        saveIncoming = false,
                                        incomingCount = 0,
                                        onSaveIncoming = { _, _ -> },
                                        onFabVisibilityChange = { visible -> createFabVisible = settings.alwaysShowCreateButton || visible },
                                        highlightLastVisited = settings.highlightLastVisited,
                                        lastLeftUri = viewModel.secondaryLastLeftUri,
                                        secondary = true,
                                        paneActive = activeSecondary,
                                        onPaneActivate = { viewModel.setActivePane(true) }
                                    )
                                }
                                if (dualPaneActive) {
                                    if (settings.paneMode == PaneMode.SWIPE) {
                                        val pagerState = rememberPagerState(initialPage = if (viewModel.secondaryActive) 1 else 0, pageCount = { 2 })
                                        LaunchedEffect(pagerState.currentPage) {
                                            viewModel.setActivePane(pagerState.currentPage == 1)
                                        }
                                        LaunchedEffect(viewModel.secondaryActive) {
                                            val target = if (viewModel.secondaryActive) 1 else 0
                                            if (pagerState.currentPage != target) pagerState.animateScrollToPage(target)
                                        }
                                        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize().padding(padding)) { page ->
                                            if (page == 0) primaryPane(Modifier.fillMaxSize()) else secondaryPane(Modifier.fillMaxSize())
                                        }
                                    } else {
                                        val split = 0.5f
                                        Row(Modifier.fillMaxSize().padding(padding)) {
                                            Box(Modifier.weight(split).fillMaxHeight()) { primaryPane(Modifier.fillMaxSize()) }
                                            Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant))
                                            Box(Modifier.weight(split).fillMaxHeight()) { secondaryPane(Modifier.fillMaxSize()) }
                                        }
                                    }
                                } else {
                                    primaryPane(Modifier.padding(padding))
                                }
                            }
                            AppDestination.RECENTS -> RecentsScreen(
                                modifier = Modifier.padding(padding), language = language, items = viewModel.recents, compact = settings.compactMode,
                                bottomInset = if (settings.pillNavigation) 88.dp else 0.dp,
                                onOpen = { if (pickOnly) onOpenFile(it) else viewModel.openEntry(it, onOpenFile) }, onInfo = viewModel::showInfo
                            )
                            AppDestination.FAVORITES -> FavoritesScreen(
                                modifier = Modifier.padding(padding), language = language, items = bookmarks, fileFavorites = fileFavorites, compact = settings.compactMode,
                                bottomInset = if (settings.pillNavigation) 88.dp else 0.dp,
                                onOpen = viewModel::openBookmark, onRemove = viewModel::toggleBookmark,
                                onOpenFile = { favorite -> viewModel.openEntry(FileEntry(favorite.uri, favorite.label, null, false, 0L, 0L), onOpenFile) },
                                onRemoveFile = viewModel::toggleFileFavorite
                            )
                            AppDestination.STORAGE -> StorageScreen(
                                modifier = Modifier.padding(padding), language = language,
                                bottomInset = if (settings.pillNavigation) 88.dp else 0.dp,
                                root = if (dualPaneActive && viewModel.secondaryActive) secondaryRoot else currentRoot,
                                data = storage,
                                loading = viewModel.isStorageLoading, onRequestFolder = onRequestFolder,
                                onRefresh = viewModel::refreshStorage,
                                onOpenFile = { if (pickOnly) onOpenFile(it) else viewModel.openEntry(it, onOpenFile) },
                                onInfo = viewModel::showInfo,
                                onDeleteFile = viewModel::deleteFromStorage,
                                roots = roots,
                                onSelectRoot = { location ->
                                    if (dualPaneActive && viewModel.secondaryActive) {
                                        viewModel.selectSecondaryRoot(location, reportFailure = true)
                                    } else {
                                        viewModel.selectRoot(location, reportFailure = true)
                                    }
                                    viewModel.refreshStorage()
                                }
                            )
                            AppDestination.SETTINGS -> SettingsScreen(
                                modifier = Modifier.padding(padding), language = language, settings = settings,
                                bottomInset = if (settings.pillNavigation) 88.dp else 0.dp,
                                rootAvailable = rootAvailable, shizukuAvailable = shizukuAvailable, shizukuPermission = shizukuPermission,
                                onSettingsChange = viewModel::updateSettings, onCheckForUpdates = viewModel::checkForUpdates,
                                onRequestShizuku = viewModel::requestShizukuPermission
                            )
                        }
                    }
                    SnackbarHost(
                        hostState = snackbars,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(padding)
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = if (settings.pillNavigation) 88.dp else 12.dp)
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragEnd = { snackbars.currentSnackbarData?.dismiss() }
                                ) { _, _ -> }
                            }
                    )
                    }
                }
            }
        }

        if (showActions) {
            SortAndViewSheet(
                language = language,
                showHidden = settings.showHidden,
                onToggleHidden = viewModel::toggleHidden,
                onDismiss = { showActions = false }
            )
        }
        if (showTasks) {
            TaskListSheet(
                language = language,
                tasks = tasks,
                activeId = viewModel.activeTaskId,
                onActivate = { viewModel.setActiveTask(it); showTasks = false },
                onRemove = viewModel::removeTask,
                onClear = viewModel::clearTasks,
                onDismiss = { showTasks = false }
            )
        }
        if (showCreateFile) {
            NameDialog(language.t("new_file"), language.t("file_name"), language, initialValue = "untitled.txt", onDismiss = { showCreateFile = false }) {
                viewModel.createFile(it); showCreateFile = false
            }
        }
        if (showCompress) {
            CompressArchiveDialog(
                language = language,
                onDismiss = { showCompress = false },
                onConfirm = { name, options -> viewModel.compressSelected(name, options, selected); showCompress = false }
            )
        }
        if (showCreateFolder) {
            NameDialog(language.t("new_folder"), language.t("folder_name"), language, onDismiss = { showCreateFolder = false }) {
                viewModel.createFolder(it); showCreateFolder = false
            }
        }
        renameTarget?.let { target ->
            NameDialog(language.t("rename"), target.name, language, initialValue = target.name, confirmLabel = language.t("rename"), onDismiss = { renameTarget = null }) {
                viewModel.rename(target, it); renameTarget = null
            }
        }
        if (bulkRenameRequest) {
            NameDialog(language.t("rename_selected"), language.t("name"), language, confirmLabel = language.t("rename"), onDismiss = { bulkRenameRequest = false }) {
                viewModel.renameSelected(it); bulkRenameRequest = false
            }
        }
        openAsTarget?.let { target ->
            val mime = openAsMime
            AlertDialog(
                onDismissRequest = { openAsTarget = null; openAsMime = null },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (mime != null) {
                            IconButton(onClick = { openAsMime = null }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) }
                        }
                        Text(language.t("open_as"))
                    }
                },
                text = {
                    if (mime == null) {
                        val categories = listOf(
                            OpenAsCategory(language.t("open_as_text"), "text/plain", Icons.Outlined.Description, ""),
                            OpenAsCategory(language.t("open_as_image"), "image/*", Icons.Outlined.Image, ""),
                            OpenAsCategory(language.t("open_as_video"), "video/*", Icons.Outlined.VideoFile, ""),
                            OpenAsCategory(language.t("open_as_audio"), "audio/*", Icons.Outlined.AudioFile, ""),
                            OpenAsCategory(language.t("open_as_archive"), "application/zip", Icons.Outlined.Archive, ""),
                            OpenAsCategory(language.t("open_as_any"), "*/*", Icons.Outlined.FileOpen, "")
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            categories.forEach { category ->
                                val shape = RoundedCornerShape(16.dp)
                                Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth().clip(shape).clickable { openAsMime = category.mime }) {
                                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(40.dp)) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(category.icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(category.label, style = MaterialTheme.typography.titleMedium)
                                            if (category.description.isNotBlank()) Text(category.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val apps = remember(target.uri, mime) {
                            val manager = context.packageManager
                            val intent = Intent(Intent.ACTION_VIEW).apply { type = mime }
                            manager.queryIntentActivities(intent, 0)
                                .mapNotNull { info ->
                                    val packageName = info.activityInfo?.packageName ?: return@mapNotNull null
                                    if (packageName == context.packageName) return@mapNotNull null
                                    val icon = runCatching { info.loadIcon(manager).toBitmap(96, 96).asImageBitmap() }.getOrNull()
                                    OpenWithApp(packageName, info.loadLabel(manager).toString(), icon)
                                }
                                .distinctBy { it.packageName }
                                .sortedBy { it.label.lowercase() }
                        }
                        if (apps.isEmpty()) {
                            Text("No apps found", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.heightIn(max = 420.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(apps, key = { it.packageName }) { app ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                                            openAsTarget = null
                                            openAsMime = null
                                            onOpenWithPackage(target, app.packageName, mime)
                                        }.padding(8.dp)
                                    ) {
                                        if (app.icon != null) {
                                            androidx.compose.foundation.Image(bitmap = app.icon, contentDescription = app.label, modifier = Modifier.size(48.dp))
                                        } else {
                                            Icon(Icons.Outlined.FileOpen, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(app.label, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { openAsTarget = null; openAsMime = null }) { Text(language.t("cancel")) } }
            )
        }
        viewModel.scriptTarget?.let { target ->
            ScriptDialog(
                target = target,
                language = language,
                onDismiss = viewModel::dismissScriptDialog,
                onEdit = { viewModel.editScript(target) },
                onRun = { privilege ->
                    viewModel.dismissScriptDialog()
                    onRunScript(target, privilege)
                }
            )
        }
        deleteRequest?.let { targets ->
            if (targets.isNotEmpty()) {
                AlertDialog(
                    onDismissRequest = { deleteRequest = null },
                    icon = { Icon(Icons.Rounded.DeleteOutline, null) },
                    title = { Text(language.t("delete")) },
                    text = { Text(if (targets.size == 1) targets.first().name else "${targets.size} ${language.t("items")}") },
                    confirmButton = { TextButton(onClick = { viewModel.delete(targets); deleteRequest = null }) { Text(language.t("delete")) } },
                    dismissButton = { TextButton(onClick = { deleteRequest = null }) { Text(language.t("cancel")) } }
                )
            }
        }
        viewModel.apkTarget?.let { file ->
            ApkInspectorSheet(
                file = file,
                metadata = viewModel.apkMetadata,
                loading = viewModel.apkLoading,
                installing = viewModel.installInProgress,
                installed = viewModel.installCompleted,
                language = language,
                bundlePackages = viewModel.apkBundlePackages,
                selectedPackages = viewModel.apkSelectedPackages,
                onTogglePackage = viewModel::toggleApkPackage,
                onInstall = { onInstallApk(file) },
                onOpen = {
                    val packageName = viewModel.apkMetadata?.packageName
                    if (packageName != null) {
                        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
                        if (intent != null) runCatching { context.startActivity(intent) }
                    }
                },
                onDismiss = viewModel::dismissApk
            )
        }
        viewModel.operationProgress?.takeIf { !viewModel.operationMinimized }?.let { progress ->
            AlertDialog(
                onDismissRequest = viewModel::minimizeOperation,
                title = { Text(progress.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (progress.total > 0L) {
                            LinearProgressIndicator(
                                progress = { (progress.done.toFloat() / progress.total.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                        }
                        if (progress.detail.isNotBlank()) Text(progress.detail, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${progress.itemsDone}/${progress.itemsTotal}", style = MaterialTheme.typography.labelLarge)
                        if (progress.total > 0L) {
                            Text("${formatBytes(progress.done)} / ${formatBytes(progress.total)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = viewModel::minimizeOperation) { Text(language.t("minimize")) }
                }
            )
        }
        viewModel.pasteConflictPrompt?.let { prompt ->
            AlertDialog(
                onDismissRequest = viewModel::dismissPasteConflict,
                title = { Text("File conflicts") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${prompt.conflicts.size} file(s) already exist in the destination.")
                        LazyColumn(Modifier.heightIn(max = 220.dp)) {
                            items(prompt.conflicts) { name ->
                                Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { viewModel.resolvePasteConflict(true) }) { Text("Overwrite") } },
                dismissButton = {
                    Row {
                        TextButton(onClick = { viewModel.resolvePasteConflict(false) }) { Text("Keep both") }
                        TextButton(onClick = viewModel::dismissPasteConflict) { Text(language.t("cancel")) }
                    }
                }
            )
        }
        viewModel.apkInstallPrompt?.let { prompt ->
            var selectedProfileIds by remember(prompt) { mutableStateOf(prompt.selected) }
            AlertDialog(
                onDismissRequest = viewModel::dismissApkInstallPrompt,
                title = { Text(if (prompt.files.size > 1) "Install APKs" else "Install to profiles") },
                text = {
                    Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                        if (prompt.files.size > 1) {
                            Text("${prompt.files.size} APK files", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(6.dp))
                            prompt.files.forEach { apk ->
                                Text(apk.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                        prompt.profiles.forEach { profile ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selectedProfileIds = if (profile.id in selectedProfileIds) selectedProfileIds - profile.id else selectedProfileIds + profile.id
                                },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = profile.id in selectedProfileIds,
                                    onCheckedChange = { checked ->
                                        selectedProfileIds = if (checked) selectedProfileIds + profile.id else selectedProfileIds - profile.id
                                    }
                                )
                                Text("${profile.name} (${profile.id})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onInstallApkWithProfiles(prompt.files, selectedProfileIds)
                            viewModel.dismissApkInstallPrompt()
                        },
                        enabled = selectedProfileIds.isNotEmpty()
                    ) { Text(language.t("install")) }
                },
                dismissButton = { TextButton(onClick = viewModel::dismissApkInstallPrompt) { Text(language.t("cancel")) } }
            )
        }
        if (viewModel.smbDialogVisible) {
            val editing = editingSmbRoot
            SmbConnectionDialog(
                language = language,
                loading = viewModel.testingSmb,
                initial = editing?.let { viewModel.smbCredentialsFor(it.uri) },
                error = viewModel.smbError,
                onDismiss = viewModel::dismissSmbDialog,
                onConnect = { host, share, user, password, domain, port ->
                    onRequestLocalNetwork {
                        if (editing != null) {
                            viewModel.updateSmbRoot(editing, host, share, user, password, domain, port)
                        } else {
                            viewModel.addSmbRoot(host, share, user, password, domain, port)
                        }
                    }
                }
            )
        }
        viewModel.editorTarget?.let { file ->
            CodeEditorScreen(
                file = file,
                content = viewModel.editorText,
                format = viewModel.editorFormat,
                loading = viewModel.editorLoading,
                language = language,
                canUndo = viewModel.editorUndoStack.isNotEmpty(),
                canRedo = viewModel.editorRedoStack.isNotEmpty(),
                selectionStart = viewModel.editorSelectionStart,
                selectionEnd = viewModel.editorSelectionEnd,
                onContentChange = viewModel::updateEditorValue,
                onUndo = viewModel::undoEditor,
                onRedo = viewModel::redoEditor,
                onFormatChange = viewModel::updateEditorFormat,
                onSave = viewModel::saveEditor,
                onSaveAs = viewModel::saveEditorAs,
                onExport = viewModel::exportEditorAs,
                onDismiss = {
                    viewModel.dismissEditor()
                    onEditorDismiss()
                    lastExitBackPress = 0L
                    lastEditorDismiss = SystemClock.elapsedRealtime()
                }
            )
        }
        viewModel.imagePreview?.let { file ->
            ImageViewerScreen(
                file = file,
                language = language,
                position = viewModel.imageIndex,
                count = viewModel.imageSiblings.size,
                siblings = viewModel.imageSiblings,
                direction = viewModel.imageDirection,
                onPrevious = { viewModel.showAdjacentImage(-1) },
                onNext = { viewModel.showAdjacentImage(1) },
                onShare = { onShareFiles(listOf(file)) },
                showFavorite = AppDestination.FAVORITES in settings.visibleDestinations,
                isBookmarked = fileFavorites.any { it.uri == file.uri },
                onToggleBookmark = { viewModel.toggleFileFavorite(file) },
                onDelete = {
                    deleteRequest = listOf(file)
                    viewModel.dismissImage()
                },
                onDismiss = viewModel::dismissImage
            )
        }
        viewModel.mediaPreview?.let { file ->
            MediaViewerScreen(file = file, language = language, onDismiss = viewModel::dismissMedia)
        }
        viewModel.checksumTarget?.let { file ->
            ChecksumSheet(file = file, value = viewModel.checksumValue, loading = viewModel.checksumLoading, language = language, onDismiss = viewModel::dismissChecksum)
        }
        viewModel.pendingInfo?.let { file ->
            FileDetailsSheet(
                file = file, language = language, details = viewModel.fileInfo, loading = viewModel.fileInfoLoading,
                onDismiss = viewModel::dismissInfo,
                onOpen = { viewModel.dismissInfo(); viewModel.openEntry(file, onOpenFile) },
                onOpenTool = { viewModel.dismissInfo(); viewModel.openEntry(file, onOpenFile) },
                onChecksum = { viewModel.calculateChecksum(file); viewModel.dismissInfo() },
                onShare = { onShareFiles(listOf(file)) },
                onRename = { renameTarget = file; viewModel.dismissInfo() },
                onDelete = { deleteRequest = listOf(file); viewModel.dismissInfo() }
            )
        }
        if (viewModel.extractTargets.isNotEmpty()) {
            ExtractDestinationDialog(
                language = language,
                count = viewModel.extractTargets.size,
                currentDestination = if (dualPaneActive && viewModel.secondaryActive) {
                    viewModel.secondaryPath.lastOrNull()?.uri?.toString() ?: "Current folder"
                } else {
                    viewModel.navigationPath.lastOrNull()?.uri?.toString() ?: "Current folder"
                },
                onConfirm = { destination, intoSubdirectory, deferToTaskList -> viewModel.confirmExtract(destination, intoSubdirectory, deferToTaskList) },
                onDismiss = viewModel::cancelExtractRequest
            )
        }
        if (viewModel.archivePasswordTarget != null) {
            ArchivePasswordDialog(
                language = language,
                onDismiss = viewModel::cancelArchivePassword,
                onConfirm = viewModel::openArchiveWithPassword
            )
        }
        if (viewModel.updateDialogVisible) {
            UpdateCheckDialog(
                language = language,
                checking = viewModel.updateChecking,
                result = viewModel.updateResult,
                onDownload = { url ->
                    runCatching { uriHandler.openUri(url) }
                    viewModel.dismissUpdateDialog()
                },
                onDismiss = viewModel::dismissUpdateDialog
            )
        }
    }
}

@Composable
private fun RootMenuItem(location: RootLocation, currentRoot: RootLocation?, language: AppLanguage, onSelectRoot: (RootLocation) -> Unit, onRemoveRoot: (RootLocation) -> Unit, onEdit: (RootLocation) -> Unit = {}) {
    DropdownMenuItem(
        text = { Text(location.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(if (location.uri == currentRoot?.uri) Icons.Outlined.FolderOpen else Icons.Outlined.Folder, null) },
        trailingIcon = {
            if (location.uri.scheme == "smb") {
                Row {
                    IconButton(onClick = { onEdit(location) }) { Icon(Icons.Rounded.Edit, language.t("edit")) }
                    IconButton(onClick = { onRemoveRoot(location) }) { Icon(Icons.Rounded.Close, language.t("remove")) }
                }
            } else if (location.uri.scheme != "file") {
                IconButton(onClick = { onRemoveRoot(location) }) { Icon(Icons.Rounded.Close, language.t("remove")) }
            }
        },
        onClick = { onSelectRoot(location) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BugeTopBar(
    language: AppLanguage, root: RootLocation?, roots: List<RootLocation>, selectionCount: Int,
    titleText: String, showBrowseControls: Boolean, viewMode: ViewMode, taskCount: Int,
    onToggleRootMenu: () -> Unit, onSelectRoot: (RootLocation) -> Unit, onShowTasks: () -> Unit, onShowActions: () -> Unit,
    onRefresh: () -> Unit, onCopyPath: () -> Unit,
    onChangeView: () -> Unit, onClearSelection: () -> Unit, onSelectAll: () -> Unit,
    onCopy: () -> Unit, onCut: () -> Unit, onRename: () -> Unit, onCompress: () -> Unit, onShare: () -> Unit, onDelete: () -> Unit,
    canFavorite: Boolean, onFavorite: () -> Unit,
    canExtract: Boolean, onExtract: () -> Unit,
    canOpenWith: Boolean, onOpenWith: () -> Unit, onOpenAs: () -> Unit,
    canInstallApks: Boolean = false, onInstallApks: () -> Unit = {},
    rootMenuExpanded: Boolean, onAddLocation: () -> Unit, onAddSmb: () -> Unit, onRemoveRoot: (RootLocation) -> Unit,
    onSetDefaultPage: () -> Unit, showSearchButton: Boolean = false, onSearch: () -> Unit = {},
    sortOption: SortOption = SortOption.NAME, ascending: Boolean = true, onSort: (SortOption) -> Unit = {}, onToggleAscending: () -> Unit = {},
    pickMode: Boolean = false, onPickConfirm: () -> Unit = {}, onEditSmbRoot: (RootLocation) -> Unit = {}
) {
    val title = when { selectionCount > 0 -> "$selectionCount ${language.t("items")}"; else -> titleText }
    var selectionMenu by remember { mutableStateOf(false) }
    var overflowMenu by remember { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }
    CenterAlignedTopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            if (showBrowseControls) when {
                selectionCount > 0 -> IconButton(onClick = onClearSelection) { Icon(Icons.Rounded.Close, language.t("done")) }
                else -> Box {
                    FilledIconButton(onClick = onToggleRootMenu) { Icon(Icons.Outlined.FolderOpen, language.t("locations")) }
                    DropdownMenu(expanded = rootMenuExpanded, onDismissRequest = onToggleRootMenu, modifier = Modifier.widthIn(min = 260.dp, max = 360.dp)) {
                        Text(language.t("locations"), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                        val topRoots = roots.filter { it.uri.scheme == "file" }.sortedWith(
                            compareBy<RootLocation>(
                                {
                                    when {
                                        it.label.equals(language.t("internal_storage"), ignoreCase = true) -> 0
                                        it.uri.path == "/" -> 2
                                        else -> 1
                                    }
                                },
                                { it.label.lowercase() }
                            )
                        )
                        val addedRoots = roots.filter { it.uri.scheme != "file" }
                        topRoots.forEach { location ->
                            RootMenuItem(location, root, language, onSelectRoot, onRemoveRoot, onEditSmbRoot)
                        }
                        if (addedRoots.isNotEmpty()) {
                            HorizontalDivider()
                            addedRoots.forEach { location ->
                                RootMenuItem(location, root, language, onSelectRoot, onRemoveRoot, onEditSmbRoot)
                            }
                            HorizontalDivider()
                        } else {
                            HorizontalDivider()
                        }
                        DropdownMenuItem(text = { Text(language.t("add_location")) }, leadingIcon = { Icon(Icons.Rounded.Add, null) }, onClick = onAddLocation)
                        DropdownMenuItem(text = { Text(language.t("add_smb")) }, leadingIcon = { Icon(Icons.Rounded.Storage, null) }, onClick = onAddSmb)
                    }
                }
            }
        },
        actions = {
            if (showBrowseControls) when {
                pickMode && selectionCount > 0 -> {
                    IconButton(onClick = onPickConfirm) { Icon(Icons.Rounded.Check, language.t("done")) }
                }
                pickMode -> Unit
                selectionCount > 0 -> {
                    IconButton(onClick = onSelectAll) { Icon(Icons.Rounded.SelectAll, language.t("select_all")) }
                    IconButton(onClick = onCopy) { Icon(Icons.Rounded.ContentCopy, language.t("copy")) }
                    IconButton(onClick = onCut) { Icon(Icons.Rounded.ContentCut, language.t("cut")) }
                    if (canInstallApks) IconButton(onClick = onInstallApks) { Icon(Icons.Rounded.InstallMobile, "Install together") }
                    IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, language.t("delete")) }
                    Box {
                        IconButton(onClick = { selectionMenu = true }) { Icon(Icons.Outlined.MoreVert, language.t("details")) }
                        DropdownMenu(expanded = selectionMenu, onDismissRequest = { selectionMenu = false }) {
                            DropdownMenuItem(text = { Text(language.t("rename_selected")) }, leadingIcon = { Icon(Icons.Rounded.Edit, null) }, onClick = { selectionMenu = false; onRename() })
                            if (canOpenWith) {
                                DropdownMenuItem(text = { Text(language.t("open_with")) }, leadingIcon = { Icon(Icons.Outlined.FileOpen, null) }, onClick = { selectionMenu = false; onOpenWith() })
                                DropdownMenuItem(text = { Text(language.t("open_as")) }, leadingIcon = { Icon(Icons.Outlined.FileOpen, null) }, onClick = { selectionMenu = false; onOpenAs() })
                            }
                            if (canFavorite) DropdownMenuItem(text = { Text(language.t("favorite")) }, leadingIcon = { Icon(Icons.Rounded.Bookmark, null) }, onClick = { selectionMenu = false; onFavorite() })
                            if (canInstallApks) DropdownMenuItem(text = { Text("Install together") }, leadingIcon = { Icon(Icons.Outlined.FileOpen, null) }, onClick = { selectionMenu = false; onInstallApks() })
                            if (canExtract) DropdownMenuItem(text = { Text(language.t("extract")) }, leadingIcon = { Icon(Icons.Outlined.Archive, null) }, onClick = { selectionMenu = false; onExtract() })
                            DropdownMenuItem(text = { Text(language.t("compress")) }, leadingIcon = { Icon(Icons.Outlined.Archive, null) }, onClick = { selectionMenu = false; onCompress() })
                            DropdownMenuItem(text = { Text(language.t("share"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }, leadingIcon = { Icon(Icons.Rounded.Share, null) }, onClick = { selectionMenu = false; onShare() })
                            DropdownMenuItem(text = { Text(language.t("delete")) }, leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) }, onClick = { selectionMenu = false; onDelete() })
                        }
                    }
                }
                else -> {
                    if (showSearchButton) IconButton(onClick = onSearch) { Icon(Icons.Rounded.Search, language.t("search")) }
                    Box {
                        IconButton(onClick = { sortMenu = true }) { Icon(Icons.AutoMirrored.Rounded.Sort, language.t("sort")) }
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                            SortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(sortLabel(language, option)) },
                                    leadingIcon = if (option == sortOption) ({ Icon(Icons.Rounded.Check, null) }) else null,
                                    onClick = { sortMenu = false; onSort(option) }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(language.t("reverse_sort")) },
                                leadingIcon = { Icon(Icons.Rounded.SwapVert, null) },
                                trailingIcon = { if (!ascending) Icon(Icons.Rounded.Check, null) },
                                onClick = { sortMenu = false; onToggleAscending() }
                            )
                        }
                    }
                    IconButton(onClick = onChangeView) { Icon(when (viewMode) { ViewMode.LIST -> Icons.Rounded.GridView; ViewMode.GRID -> Icons.Rounded.ViewModule; ViewMode.GRID_LARGE -> Icons.AutoMirrored.Rounded.List }, language.t("view")) }
                    Box {
                        IconButton(onClick = { overflowMenu = true }) { Icon(Icons.Outlined.MoreVert, language.t("more")) }
                        DropdownMenu(expanded = overflowMenu, onDismissRequest = { overflowMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(language.t("task_list")) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.List, null) },
                                trailingIcon = { if (taskCount > 0) Text("$taskCount", style = MaterialTheme.typography.labelLarge) },
                                onClick = { overflowMenu = false; onShowTasks() }
                            )
                            DropdownMenuItem(text = { Text(language.t("filter")) }, leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Sort, null) }, onClick = { overflowMenu = false; onShowActions() })
                            DropdownMenuItem(text = { Text(language.t("refresh")) }, leadingIcon = { Icon(Icons.Rounded.Refresh, null) }, onClick = { overflowMenu = false; onRefresh() })
                            DropdownMenuItem(text = { Text(language.t("copy_path")) }, leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) }, onClick = { overflowMenu = false; onCopyPath() })
                            DropdownMenuItem(text = { Text(language.t("set_as_default_page")) }, leadingIcon = { Icon(Icons.Rounded.Home, null) }, onClick = { overflowMenu = false; onSetDefaultPage() })
                        }
                    }
                }
            }
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CreateFabMenu(expanded: Boolean, language: AppLanguage, onToggle: () -> Unit, onNewFile: () -> Unit, onNewFolder: () -> Unit) {
    FloatingActionButtonMenu(
        expanded = expanded,
        button = {
            ToggleFloatingActionButton(
                checked = expanded,
                onCheckedChange = { onToggle() }
            ) {
                Icon(if (checkedProgress > 0.5f) Icons.Rounded.Close else Icons.Rounded.Add, language.t("more"))
            }
        }
    ) {
        FloatingActionButtonMenuItem(
            onClick = { onToggle(); onNewFile() },
            icon = { Icon(Icons.Outlined.Description, null) },
            text = { Text(language.t("new_file"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
        )
        FloatingActionButtonMenuItem(
            onClick = { onToggle(); onNewFolder() },
            icon = { Icon(Icons.Rounded.CreateNewFolder, null) },
            text = { Text(language.t("new_folder"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BugeNavigationBar(destination: AppDestination, language: AppLanguage, visibleDestinations: Set<AppDestination>, onSelect: (AppDestination) -> Unit, modifier: Modifier = Modifier, pillStyle: Boolean = true) {
    if (!pillStyle) {
        NavigationBar(modifier = modifier) {
            navigationItems(language, visibleDestinations).forEach { item ->
                NavigationBarItem(
                    selected = destination == item.first,
                    onClick = { onSelect(item.first) },
                    icon = { NavigationIcon(item.first, destination == item.first) },
                    label = { Text(item.third, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, modifier = Modifier.basicMarquee()) }
                )
            }
        }
        return
    }
    val items = navigationItems(language, visibleDestinations)
    val rowCoordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
    val itemCoordinates = remember { mutableMapOf<String, LayoutCoordinates>() }
    val itemBounds = remember { mutableStateMapOf<String, Rect>() }
    var dragging by remember { mutableStateOf(false) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var hoveredDestination by remember { mutableStateOf<AppDestination?>(null) }

    fun updateBounds() {
        val row = rowCoordinates.value ?: return
        if (!row.isAttached) return
        itemCoordinates.forEach { (key, coords) ->
            if (!coords.isAttached) return@forEach
            val pos = row.localPositionOf(coords, Offset.Zero)
            val rect = Rect(pos.x, pos.y, pos.x + coords.size.width, pos.y + coords.size.height)
            if (itemBounds[key] != rect) itemBounds[key] = rect
        }
    }

    val selectedRect = itemBounds[destination.name]
    val targetRect = if (dragging) hoveredDestination?.let { itemBounds[it.name] } ?: selectedRect else selectedRect
    val pillLeft by animateFloatAsState(targetRect?.left ?: 0f, spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioLowBouncy), label = "navPillLeft")
    val pillTop by animateFloatAsState(targetRect?.top ?: 0f, spring(stiffness = Spring.StiffnessMediumLow), label = "navPillTop")
    val pillWidth by animateFloatAsState(targetRect?.width ?: 0f, spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioLowBouncy), label = "navPillWidth")
    val pillHeight by animateFloatAsState(targetRect?.height ?: 0f, spring(stiffness = Spring.StiffnessMediumLow), label = "navPillHeight")
    val pillColor = MaterialTheme.colorScheme.primaryContainer

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        val maxPillWidth = maxWidth
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 0.dp,
            tonalElevation = 3.dp,
            modifier = Modifier
                .widthIn(max = maxPillWidth)
                .animateContentSize(
                    animationSpec = spring(
                        stiffness = Spring.StiffnessMediumLow,
                        dampingRatio = Spring.DampingRatioMediumBouncy
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .onGloballyPositioned { rowCoordinates.value = it; updateBounds() }
                    .drawBehind {
                        if (pillWidth > 0.5f && pillHeight > 0.5f) {
                            drawRoundRect(
                                color = pillColor,
                                topLeft = Offset(pillLeft, pillTop),
                                size = Size(pillWidth, pillHeight),
                                cornerRadius = CornerRadius(pillHeight / 2f, pillHeight / 2f)
                            )
                        }
                    }
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = destination == item.first
                    val hovered = dragging && hoveredDestination == item.first
                    val dragModifier = if (selected) {
                        Modifier.pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    dragging = true
                                    dragOffset = 0f
                                    hoveredDestination = destination
                                },
                                onDragEnd = {
                                    val target = hoveredDestination ?: destination
                                    dragging = false
                                    dragOffset = 0f
                                    hoveredDestination = null
                                    if (target != destination) onSelect(target)
                                },
                                onDragCancel = {
                                    dragging = false
                                    dragOffset = 0f
                                    hoveredDestination = null
                                }
                            ) { change, dragAmount ->
                                dragOffset += dragAmount
                                change.consume()
                                val selectedCenter = itemBounds[destination.name]?.center?.x
                                if (selectedCenter != null) {
                                    val fingerX = selectedCenter + dragOffset
                                    hoveredDestination = items.minByOrNull { candidate ->
                                        val center = itemBounds[candidate.first.name]?.center?.x ?: Float.MAX_VALUE
                                        kotlin.math.abs(center - fingerX)
                                    }?.first
                                }
                            }
                        }
                    } else Modifier
                    PillNavigationItem(
                        selected = selected,
                        hovered = hovered,
                        destination = item.first,
                        label = item.third,
                        onClick = { onSelect(item.first) },
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                itemCoordinates[item.first.name] = coords
                                updateBounds()
                            }
                            .then(dragModifier)
                    )
                }
            }
        }
    }
}

@Composable
private fun PillNavigationItem(selected: Boolean, hovered: Boolean, destination: AppDestination, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val covered = selected || hovered
    val contentColor by animateColorAsState(
        targetValue = if (covered) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "pillNavContent"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 1.05f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pillNavScale"
    )
    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(50))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = if (selected) 14.dp else 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        NavigationIcon(destination, selected, label, contentColor, Modifier.size(24.dp))
        AnimatedVisibility(
            visible = selected,
            enter = expandHorizontally(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
                expandFrom = Alignment.Start
            ) + fadeIn(tween(220)),
            exit = shrinkHorizontally(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
                shrinkTowards = Alignment.Start
            ) + fadeOut(tween(160))
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BugeNavigationRail(destination: AppDestination, language: AppLanguage, visibleDestinations: Set<AppDestination>, onSelect: (AppDestination) -> Unit) {
    NavigationRail(modifier = Modifier.fillMaxHeight().width(80.dp)) {
        navigationItems(language, visibleDestinations).forEach { item ->
            NavigationRailItem(
                selected = destination == item.first,
                onClick = { onSelect(item.first) },
                icon = { NavigationIcon(item.first, destination == item.first) },
                label = { Text(item.third, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, modifier = Modifier.basicMarquee()) }
            )
        }
    }
}

@Composable
private fun NavigationIcon(destination: AppDestination, selected: Boolean, contentDescription: String? = null, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier.size(24.dp)) {
    val res = if (selected) when (destination) {
        AppDestination.BROWSE -> R.drawable.ic_nav_folder_rounded_filled
        AppDestination.RECENTS -> R.drawable.ic_nav_file_open_rounded_filled
        AppDestination.FAVORITES -> R.drawable.ic_nav_bookmark_rounded_filled
        AppDestination.STORAGE -> R.drawable.ic_nav_storage_rounded_filled
        AppDestination.SETTINGS -> R.drawable.ic_nav_settings_rounded_filled
    } else when (destination) {
        AppDestination.BROWSE -> R.drawable.ic_nav_folder_open_rounded
        AppDestination.RECENTS -> R.drawable.ic_nav_file_open_rounded
        AppDestination.FAVORITES -> R.drawable.ic_nav_bookmark_rounded
        AppDestination.STORAGE -> R.drawable.ic_nav_storage_rounded
        AppDestination.SETTINGS -> R.drawable.ic_nav_settings_rounded
    }
    Icon(painterResource(res), contentDescription, tint = tint, modifier = modifier)
}

private fun navigationItems(language: AppLanguage, visibleDestinations: Set<AppDestination>): List<Triple<AppDestination, ImageVector, String>> = listOf(
    Triple(AppDestination.BROWSE, Icons.Outlined.FolderOpen, language.t("browse")),
    Triple(AppDestination.RECENTS, Icons.Outlined.FileOpen, language.t("recents")),
    Triple(AppDestination.FAVORITES, Icons.Outlined.BookmarkBorder, language.t("favorites")),
    Triple(AppDestination.STORAGE, Icons.Outlined.Storage, language.t("storage")),
    Triple(AppDestination.SETTINGS, Icons.Outlined.Settings, language.t("settings"))
).filter { it.first == AppDestination.BROWSE || it.first == AppDestination.SETTINGS || it.first in visibleDestinations }

@Composable
private fun OperationProgressBar(progress: OperationProgress, language: AppLanguage, onRestore: () -> Unit, onCancel: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth().clickable(onClick = onRestore)) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(progress.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (progress.detail.isNotBlank()) Text(progress.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(if (progress.total > 0L) "${(progress.done * 100L / progress.total).coerceIn(0L, 100L)}%" else "${progress.itemsDone}/${progress.itemsTotal}", style = MaterialTheme.typography.labelLarge)
                IconButton(onClick = onCancel, modifier = Modifier.size(36.dp)) { Icon(Icons.Rounded.Close, language.t("cancel"), modifier = Modifier.size(20.dp)) }
            }
            if (progress.total > 0L) {
                LinearProgressIndicator(progress = { (progress.done.toFloat() / progress.total.toFloat()).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(3.dp))
            } else {
                LinearProgressIndicator(Modifier.fillMaxWidth().height(3.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
private fun BugeSearchBar(
    textFieldState: TextFieldState,
    searchBarState: SearchBarState,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    clearOnCollapse: Boolean = true,
    collapseOnSearch: Boolean = true,
    onExitSearch: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    var imeWasVisible by remember { mutableStateOf(false) }
    var searchSubmitted by remember { mutableStateOf(false) }
    val imeVisible = WindowInsets.isImeVisible
    LaunchedEffect(imeVisible) {
        if (imeVisible) {
            imeWasVisible = true
            searchSubmitted = false
        } else if (imeWasVisible) {
            imeWasVisible = false
            if (searchBarState.currentValue == SearchBarValue.Expanded) {
                searchBarState.animateToCollapsed()
                if (!searchSubmitted) onExitSearch?.invoke()
            }
        }
    }
    val inputField: @Composable (Modifier) -> Unit = { fieldModifier ->
        SearchBarDefaults.InputField(
            textFieldState = textFieldState,
            searchBarState = searchBarState,
            modifier = fieldModifier,
            colors = SearchBarDefaults.containedColors(state = searchBarState).inputFieldColors,
            onSearch = {
                if (collapseOnSearch) scope.launch { searchBarState.animateToCollapsed() }
                searchSubmitted = true
                keyboard?.hide()
            },
            placeholder = { Text(placeholder, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                if (textFieldState.text.isNotEmpty()) {
                    IconButton(onClick = { textFieldState.setTextAndPlaceCursorAtEnd("") }) { Icon(Icons.Rounded.Close, null) }
                } else if (onExitSearch != null && searchBarState.currentValue == SearchBarValue.Expanded) {
                    IconButton(onClick = onExitSearch) { Icon(Icons.Rounded.Close, "Exit search") }
                }
            }
        )
    }
    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collectLatest { onQueryChange(it) }
    }
    LaunchedEffect(searchBarState.currentValue) {
        if (clearOnCollapse && searchBarState.currentValue == SearchBarValue.Collapsed && textFieldState.text.isNotEmpty()) {
            textFieldState.setTextAndPlaceCursorAtEnd("")
            onQueryChange("")
        }
    }
    SearchBar(state = searchBarState, inputField = { inputField(Modifier) }, modifier = modifier)
    ExpandedFullScreenContainedSearchBar(
        state = searchBarState,
        inputField = { inputField(if (focusRequester != null && searchBarState.currentValue == SearchBarValue.Expanded) Modifier.focusRequester(focusRequester) else Modifier) },
        colors = SearchBarDefaults.containedColors(state = searchBarState),
        content = content
    )
}

private suspend fun AwaitPointerEventScope.awaitLongPressIgnoringConsumption(pointerId: PointerId): PointerInputChange? {
    val initial = currentEvent.changes.firstOrNull { it.id == pointerId } ?: return null
    var last: PointerInputChange? = null
    return try {
        withTimeout(viewConfiguration.longPressTimeoutMillis) {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == pointerId } ?: return@withTimeout null
                if (!change.pressed) return@withTimeout null
                if ((change.position - initial.position).getDistance() > viewConfiguration.touchSlop) return@withTimeout null
                last = change
            }
            null
        }
    } catch (_: PointerEventTimeoutCancellationException) {
        last ?: initial
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
private fun BrowseScreen(
    viewModel: BugeViewModel, modifier: Modifier, language: AppLanguage, root: RootLocation?, directStorageAvailable: Boolean, path: List<RootLocation>, entries: List<FileEntry>,
    searchActive: Boolean, searchPath: String?, isLoading: Boolean, viewMode: ViewMode, compact: Boolean, showThumbnails: Boolean, showParentItem: Boolean, compactSearch: Boolean, compactSearchExpanded: Boolean, onCompactSearchExpandedChange: (Boolean) -> Unit, bottomOverlayPadding: Dp = 0.dp, pickMode: Boolean = false, activeTask: FileTask?, taskCount: Int, isBookmarked: Boolean, collapseOnSearch: Boolean,
    selection: Set<Uri>, onSelectionChange: (Set<Uri>) -> Unit,
    onRequestFolder: () -> Unit, onRequestDirectStorage: () -> Unit, selectionActive: Boolean, onOpenDirectory: (FileEntry) -> Unit, onOpenFile: (FileEntry) -> Unit,
    onToggleSelection: (FileEntry) -> Unit, isSelected: (FileEntry) -> Boolean, onInfo: (FileEntry) -> Unit,
    onToggleBookmark: () -> Unit, onPaste: () -> Unit, onCancelTask: () -> Unit = {}, onNavigate: (Int) -> Unit,
    saveIncoming: Boolean, incomingCount: Int, onSaveIncoming: suspend (Uri, Boolean) -> Unit,
    onFabVisibilityChange: (Boolean) -> Unit,
    highlightLastVisited: Boolean,
    lastLeftUri: Uri?,
    secondary: Boolean = false,
    paneActive: Boolean = true,
    onPaneActivate: () -> Unit = {}
) {
    if (root == null && !secondary) {
        if (directStorageAvailable) EmptyLocationScreen(modifier, language, onRequestFolder)
        else DirectStoragePermissionScreen(modifier, language, onRequestDirectStorage, onRequestFolder)
        return
    }
    val pathKey = path.joinToString("/") { it.uri.toString() }
    val selectionNow = rememberUpdatedState(selection)
    var highlightUri by remember { mutableStateOf<Uri?>(null) }
    LaunchedEffect(lastLeftUri, highlightLastVisited, pathKey, entries) {
        val target = lastLeftUri
        highlightUri = if (highlightLastVisited && target != null && entries.any { it.uri == target }) target else null
    }
    val browseSearchText = rememberTextFieldState()
    val browseSearchState = rememberContainedSearchBarState()
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(compactSearch, compactSearchExpanded) {
        if (!secondary && compactSearch) {
            if (compactSearchExpanded) {
                browseSearchState.animateToExpanded()
                delay(80)
                runCatching { searchFocusRequester.requestFocus() }
                keyboardController?.show()
            } else {
                browseSearchState.animateToCollapsed()
            }
        }
    }
    LaunchedEffect(viewModel.searchQuery) {
        if (viewModel.searchQuery != browseSearchText.text.toString()) browseSearchText.setTextAndPlaceCursorAtEnd(viewModel.searchQuery)
    }
    val savedPosition = remember(pathKey) { viewModel.browseScrollPosition(path) }
    val listState = remember(pathKey) {
        LazyListState(savedPosition?.index ?: 0, savedPosition?.offset ?: 0)
    }
    LaunchedEffect(pathKey) { onFabVisibilityChange(true) }
    val gridState = rememberLazyGridState()
    val listDragSelectModifier = Modifier.pointerInput(entries, listState) {
        val edgeScrollPx = 72.dp.toPx()
        val autoScrollSpeed = 900.dp.toPx()
        coroutineScope {
            val autoScrollScope = this
            awaitPointerEventScope {
                while (true) {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val anchor = listState.layoutInfo.visibleItemsInfo.firstOrNull { down.position.y.toInt() in it.offset until it.offset + it.size }?.index ?: -1
                    if (anchor !in entries.indices) continue
                    val longPress = awaitLongPressIgnoringConsumption(down.id) ?: continue
                    val baseSelection = selectionNow.value
                    val desired = !baseSelection.contains(entries[anchor].uri)
                    var paintedRange: IntRange? = null
                    fun paintRange(index: Int) {
                        val start = minOf(anchor, index)
                        val end = maxOf(anchor, index)
                        if (paintedRange == start..end) return
                        val updated = baseSelection.toMutableSet()
                        for (i in start..end) {
                            if (i !in entries.indices) continue
                            if (desired) updated.add(entries[i].uri) else updated.remove(entries[i].uri)
                        }
                        onSelectionChange(updated)
                        paintedRange = start..end
                    }
                    var pointer = longPress.position
                    val viewportHeight = this@pointerInput.size.height
                    var autoScrollJob: Job? = null
                    var autoScrollDirection = 0
                    fun updateAutoScroll(position: Offset) {
                        pointer = position
                        val direction = when {
                            position.y < edgeScrollPx -> -1
                            position.y > viewportHeight - edgeScrollPx -> 1
                            else -> 0
                        }
                        if (direction == 0) {
                            if (autoScrollDirection != 0) {
                                autoScrollJob?.cancel()
                                autoScrollJob = null
                                autoScrollDirection = 0
                            }
                        } else if (direction != autoScrollDirection) {
                            autoScrollJob?.cancel()
                            autoScrollDirection = direction
                            autoScrollJob = autoScrollScope.launch {
                                var lastTime = SystemClock.elapsedRealtimeNanos()
                                while (isActive) {
                                    val now = SystemClock.elapsedRealtimeNanos()
                                    val deltaSeconds = ((now - lastTime) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                                    lastTime = now
                                    val consumed = listState.scrollBy(direction * autoScrollSpeed * deltaSeconds)
                                    val index = listState.layoutInfo.visibleItemsInfo.firstOrNull { pointer.y.toInt() in it.offset until it.offset + it.size }?.index
                                    if (index != null) paintRange(index)
                                    if (consumed == 0f) delay(32) else delay(8)
                                }
                            }
                        }
                    }
                    paintRange(anchor)
                    longPress.consume()
                    updateAutoScroll(longPress.position)
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val index = listState.layoutInfo.visibleItemsInfo.firstOrNull { change.position.y.toInt() in it.offset until it.offset + it.size }?.index
                        if (index != null) paintRange(index)
                        updateAutoScroll(change.position)
                        change.consume()
                    }
                    autoScrollJob?.cancel()
                    autoScrollJob = null
                }
            }
        }
    }
    val gridDragSelectModifier = Modifier.pointerInput(entries, gridState) {
        val edgeScrollPx = 72.dp.toPx()
        val autoScrollSpeed = 900.dp.toPx()
        coroutineScope {
            val autoScrollScope = this
            awaitPointerEventScope {
                while (true) {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    fun indexAt(position: Offset): Int? = gridState.layoutInfo.visibleItemsInfo.firstOrNull {
                        val px = position.x.toInt(); val py = position.y.toInt()
                        px >= it.offset.x && px < it.offset.x + it.size.width && py >= it.offset.y && py < it.offset.y + it.size.height
                    }?.index
                    val anchor = indexAt(down.position) ?: -1
                    if (anchor !in entries.indices) continue
                    val longPress = awaitLongPressIgnoringConsumption(down.id) ?: continue
                    val baseSelection = selectionNow.value
                    val desired = !baseSelection.contains(entries[anchor].uri)
                    var paintedRange: IntRange? = null
                    fun paintRange(index: Int) {
                        val start = minOf(anchor, index)
                        val end = maxOf(anchor, index)
                        if (paintedRange == start..end) return
                        val updated = baseSelection.toMutableSet()
                        for (i in start..end) {
                            if (i !in entries.indices) continue
                            if (desired) updated.add(entries[i].uri) else updated.remove(entries[i].uri)
                        }
                        onSelectionChange(updated)
                        paintedRange = start..end
                    }
                    var pointer = longPress.position
                    val viewportHeight = this@pointerInput.size.height
                    var autoScrollJob: Job? = null
                    var autoScrollDirection = 0
                    fun updateAutoScroll(position: Offset) {
                        pointer = position
                        val direction = when {
                            position.y < edgeScrollPx -> -1
                            position.y > viewportHeight - edgeScrollPx -> 1
                            else -> 0
                        }
                        if (direction == 0) {
                            if (autoScrollDirection != 0) {
                                autoScrollJob?.cancel()
                                autoScrollJob = null
                                autoScrollDirection = 0
                            }
                        } else if (direction != autoScrollDirection) {
                            autoScrollJob?.cancel()
                            autoScrollDirection = direction
                            autoScrollJob = autoScrollScope.launch {
                                var lastTime = SystemClock.elapsedRealtimeNanos()
                                while (isActive) {
                                    val now = SystemClock.elapsedRealtimeNanos()
                                    val deltaSeconds = ((now - lastTime) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                                    lastTime = now
                                    val consumed = gridState.scrollBy(direction * autoScrollSpeed * deltaSeconds)
                                    val index = indexAt(pointer)
                                    if (index != null) paintRange(index)
                                    if (consumed == 0f) delay(32) else delay(8)
                                }
                            }
                        }
                    }
                    paintRange(anchor)
                    longPress.consume()
                    updateAutoScroll(longPress.position)
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val index = indexAt(change.position)
                        if (index != null) paintRange(index)
                        updateAutoScroll(change.position)
                        change.consume()
                    }
                    autoScrollJob?.cancel()
                    autoScrollJob = null
                }
            }
        }
    }
    LaunchedEffect(listState, gridState, viewMode) {
        var previous = -1
        snapshotFlow {
            if (viewMode == ViewMode.LIST) {
                listState.firstVisibleItemIndex * 100_000 + listState.firstVisibleItemScrollOffset
            } else {
                gridState.firstVisibleItemIndex * 100_000 + gridState.firstVisibleItemScrollOffset
            }
        }.collect { current ->
            if (previous >= 0) {
                when {
                    current > previous -> onFabVisibilityChange(false)
                    current < previous -> onFabVisibilityChange(true)
                }
            }
            previous = current
        }
    }
    var restoredPosition by remember(pathKey) { mutableStateOf(savedPosition == null) }
    LaunchedEffect(pathKey, entries.size, listState) {
        if (!restoredPosition && entries.isNotEmpty()) {
            listState.scrollToItem(savedPosition!!.index.coerceAtMost((entries.size - 1).coerceAtLeast(0)), savedPosition.offset)
            restoredPosition = true
        }
    }
    LaunchedEffect(pathKey, listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collectLatest { (index, offset) ->
                if (restoredPosition) viewModel.saveBrowseScrollPosition(path, index, offset)
            }
    }
    val openDirectoryAndSavePosition: (FileEntry) -> Unit = { entry ->
        viewModel.saveBrowseScrollPosition(path, listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        onOpenDirectory(entry)
    }
    val scope = rememberCoroutineScope()
    fun exitSearch() {
        browseSearchText.setTextAndPlaceCursorAtEnd("")
        viewModel.setSearchActive(false)
        if (compactSearch) onCompactSearchExpandedChange(false)
        keyboardController?.hide()
        if (!compactSearch) scope.launch { browseSearchState.animateToCollapsed() }
    }
    if (!secondary && (searchActive || (compactSearch && compactSearchExpanded) || browseSearchState.currentValue == SearchBarValue.Expanded)) {
        BackHandler {
            if (selectionActive) {
                onSelectionChange(emptySet())
            } else {
                exitSearch()
            }
        }
    }
    val clearSearchOnOpen: () -> Unit = {
        if (searchActive) exitSearch()
    }
    val openDirectoryFromMain: (FileEntry) -> Unit = { entry ->
        clearSearchOnOpen()
        openDirectoryAndSavePosition(entry)
    }
    val openFileFromMain: (FileEntry) -> Unit = { entry ->
        clearSearchOnOpen()
        onOpenFile(entry)
    }
    var isRefreshing by remember { mutableStateOf(false) }
    val onPullRefresh: () -> Unit = {
        if (!isRefreshing) {
            isRefreshing = true
            scope.launch {
                val started = SystemClock.elapsedRealtime()
                if (secondary) viewModel.refreshSecondary(reportFailure = true) else viewModel.refresh(reportFailure = true)
                val elapsed = SystemClock.elapsedRealtime() - started
                if (elapsed < 420L) delay(420L - elapsed)
                isRefreshing = false
            }
        }
    }
    val density = LocalDensity.current
    val slideDistance = with(density) { (LocalConfiguration.current.screenWidthDp * 0.35f).dp.toPx() }
    val slideOffset = remember { Animatable(0f) }
    var slideInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(pathKey) {
        if (!slideInitialized) {
            slideInitialized = true
            return@LaunchedEffect
        }
        val forward = viewModel.navigationDirection == NavigationDirection.FORWARD
        slideOffset.snapTo(if (forward) slideDistance else -slideDistance)
        slideOffset.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
    }
    Column(modifier = modifier.fillMaxSize().graphicsLayer {
        translationX = slideOffset.value
        alpha = 1f - (kotlin.math.abs(slideOffset.value) / slideDistance.coerceAtLeast(1f)) * 0.25f
    }.then(if (paneActive) Modifier else Modifier.alpha(0.72f)).pointerInput(onPaneActivate) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            onPaneActivate()
        }
    }) {
        if (secondary && path.isEmpty()) {
            SecondaryPanePlaceholder(language, onPick = onPaneActivate)
        } else {
            if (!compactSearch || compactSearchExpanded) {
                BugeSearchBar(
                    textFieldState = browseSearchText,
                    searchBarState = browseSearchState,
                    placeholder = language.t("search"),
                    clearOnCollapse = false,
                    collapseOnSearch = collapseOnSearch,
                    onExitSearch = if (!secondary) ({ exitSearch() }) else null,
                    focusRequester = if (!secondary) searchFocusRequester else null,
                    onQueryChange = { text ->
                        if (secondary) {
                            onPaneActivate()
                        } else {
                            if (text != viewModel.searchQuery) viewModel.updateSearch(text)
                            viewModel.setSearchActive(text.isNotBlank())
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = if (compact) 2.dp else 6.dp),
                    content = {
                        val closeSearchAndOpen: (FileEntry) -> Unit = { entry ->
                            browseSearchText.setTextAndPlaceCursorAtEnd("")
                            viewModel.setSearchActive(false)
                            scope.launch { browseSearchState.animateToCollapsed() }
                            if (entry.isDirectory) onOpenDirectory(entry) else onOpenFile(entry)
                        }
                        if (viewMode == ViewMode.LIST) {
                            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = bottomOverlayPadding), verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 8.dp)) {
                                if (isLoading) {
                                    item { SearchLoadingState(language, searchPath) }
                                } else if (entries.isEmpty()) {
                                    item { Text(language.t("no_results"), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(24.dp), textAlign = TextAlign.Center) }
                                }
                                items(entries, key = { it.uri.toString() }) { entry ->
                                    FileListItem(
                                        entry = entry,
                                        language = language,
                                        compact = compact,
                                        selected = isSelected(entry),
                                        selectionActive = selectionActive,
                                        onOpenDirectory = closeSearchAndOpen,
                                        onOpenFile = closeSearchAndOpen,
                                        onToggleSelection = onToggleSelection,
                                        onInfo = onInfo,
                                        showThumbnails = showThumbnails,
                                        thumbnailSource = viewModel::thumbnailSource,
                                        onNeedThumbnail = viewModel::loadThumbnail,
                                        thumbnailVersion = viewModel.thumbnailVersion,
                                        highlighted = false,
                                        onLongPress = { onToggleSelection(it) },
                                        showInfo = !pickMode
                                    )
                                }
                            }
                        } else {
                            val largeGrid = viewMode == ViewMode.GRID_LARGE
                            LazyVerticalGrid(
                                columns = if (largeGrid) GridCells.Fixed(4) else GridCells.Adaptive(if (compact) 110.dp else 145.dp),
                                contentPadding = PaddingValues(horizontal = if (largeGrid) 8.dp else 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
                                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (isLoading) {
                                    item(span = { GridItemSpan(maxLineSpan) }) { SearchLoadingState(language, searchPath) }
                                } else if (entries.isEmpty()) {
                                    item(span = { GridItemSpan(maxLineSpan) }) { Text(language.t("no_results"), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(24.dp), textAlign = TextAlign.Center) }
                                }
                                items(entries, key = { it.uri.toString() }) { entry ->
                                    FileGridItem(
                                        entry = entry,
                                        language = language,
                                        selected = isSelected(entry),
                                        selectionActive = selectionActive,
                                        onOpenDirectory = closeSearchAndOpen,
                                        onOpenFile = closeSearchAndOpen,
                                        onToggleSelection = onToggleSelection,
                                        onInfo = onInfo,
                                        showThumbnails = showThumbnails,
                                        thumbnailSource = viewModel::thumbnailSource,
                                        onNeedThumbnail = viewModel::loadThumbnail,
                                        thumbnailVersion = viewModel.thumbnailVersion,
                                        highlighted = false,
                                        onLongPress = { onToggleSelection(it) },
                                        showInfo = !pickMode,
                                        large = largeGrid
                                    )
                                }
                            }
                        }
                    }
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = if (compact) 4.dp else 10.dp, bottom = if (compact) 0.dp else 2.dp)
            ) {
                Row(modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                    path.forEachIndexed { index, location ->
                        if (index > 0) {
                            Text(text = "/", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
                        }
                        if (index == path.lastIndex) {
                            Text(text = location.label, style = MaterialTheme.typography.labelLarge, maxLines = 1, color = MaterialTheme.colorScheme.onSurface)
                        } else {
                            Text(text = location.label, style = MaterialTheme.typography.labelLarge, maxLines = 1, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { onNavigate(index) })
                        }
                    }
                }
                IconButton(onClick = onToggleBookmark) { Icon(if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, if (isBookmarked) language.t("unfavorite") else language.t("favorite")) }
            }
            val saveDestination = path.lastOrNull()?.uri ?: root?.uri
            if (saveIncoming && saveDestination != null) {
                ElevatedCard(
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Archive, null)
                        Spacer(Modifier.width(12.dp))
                        Text("$incomingCount ${language.t("items")} ${language.t("save_as").lowercase()}", modifier = Modifier.weight(1f))
                        FilledTonalButton(onClick = { scope.launch { onSaveIncoming(saveDestination, true) } }) { Text(language.t("save_here")) }
                    }
                }
            }
            if (activeTask != null) {
                ElevatedCard(
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(taskIcon(activeTask.type), null)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(taskTitle(activeTask, language), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${activeTask.entries.size} ${language.t("items")} · ${language.t("task_list")}: $taskCount", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        FilledTonalButton(onClick = onPaste) { Text(if (activeTask.type == TaskType.COMPRESS) language.t("compress") else language.t("paste"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                        IconButton(onClick = onCancelTask) { Icon(Icons.Rounded.Close, language.t("cancel")) }
                    }
                }
            }
            if (isLoading && !isRefreshing && !searchActive) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp))
            if (showParentItem && path.size > 1 && !searchActive) {
                ParentFolderRow(
                    compact = compact,
                    modifier = Modifier.padding(horizontal = if (compact) 8.dp else 16.dp, vertical = 4.dp),
                    onOpen = { onNavigate(path.size - 2) }
                )
            }
            if (searchActive && isLoading) SearchLoadingState(language, searchPath)
            if (entries.isEmpty() && !isLoading) EmptyFolder(language, searchActive)
            if (viewMode == ViewMode.LIST) {
                PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onPullRefresh, modifier = Modifier.weight(1f)) {
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize().then(listDragSelectModifier), contentPadding = PaddingValues(start = if (compact) 8.dp else 16.dp, end = if (compact) 8.dp else 16.dp, top = 4.dp, bottom = 4.dp + bottomOverlayPadding), verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 8.dp)) {
                        items(entries, key = { it.uri.toString() }) { entry ->
                            FileListItem(entry, language, compact, isSelected(entry), selectionActive, openDirectoryFromMain, openFileFromMain, onToggleSelection, onInfo, showThumbnails = showThumbnails, thumbnailSource = viewModel::thumbnailSource, onNeedThumbnail = viewModel::loadThumbnail, thumbnailVersion = viewModel.thumbnailVersion, highlighted = highlightUri == entry.uri, showInfo = !pickMode)
                        }
                    }
                }
            } else {
                PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onPullRefresh, modifier = Modifier.weight(1f)) {
                    val largeGrid = viewMode == ViewMode.GRID_LARGE
                    LazyVerticalGrid(state = gridState, columns = if (largeGrid) GridCells.Fixed(4) else GridCells.Adaptive(if (compact) 110.dp else 145.dp), contentPadding = PaddingValues(start = if (largeGrid) 8.dp else if (compact) 8.dp else 16.dp, end = if (largeGrid) 8.dp else if (compact) 8.dp else 16.dp, top = 4.dp, bottom = 4.dp + bottomOverlayPadding), horizontalArrangement = Arrangement.spacedBy(if (largeGrid) 6.dp else if (compact) 6.dp else 10.dp), verticalArrangement = Arrangement.spacedBy(if (largeGrid) 6.dp else if (compact) 6.dp else 10.dp), modifier = Modifier.fillMaxSize().then(gridDragSelectModifier)) {
                        items(entries, key = { it.uri.toString() }) { entry ->
                            FileGridItem(entry, language, isSelected(entry), selectionActive, openDirectoryFromMain, openFileFromMain, onToggleSelection, onInfo, showThumbnails = showThumbnails, thumbnailSource = viewModel::thumbnailSource, onNeedThumbnail = viewModel::loadThumbnail, thumbnailVersion = viewModel.thumbnailVersion, highlighted = highlightUri == entry.uri, showInfo = !pickMode, large = largeGrid)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentFolderRow(compact: Boolean, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    val shape = RoundedCornerShape(if (compact) 12.dp else 18.dp)
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = modifier.fillMaxWidth().clip(shape).clickable(onClick = onOpen)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = if (compact) 8.dp else 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.FolderOpen, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text("..", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun SecondaryPanePlaceholder(language: AppLanguage, onPick: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(max = 360.dp)) {
            Icon(Icons.Outlined.FolderOpen, null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))
            Text(language.t("dual_pane_pick_folder"), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(language.t("dual_pane_pick_folder_sub"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            FilledTonalButton(onClick = onPick) { Icon(Icons.Outlined.FolderOpen, null); Spacer(Modifier.width(8.dp)); Text(language.t("dual_pane_select")) }
        }
    }
}

@Composable
private fun EmptyLocationScreen(modifier: Modifier, language: AppLanguage, onRequestFolder: () -> Unit) {
    Box(modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(max = 430.dp)) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape, modifier = Modifier.size(92.dp)) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.FolderOpen, null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer) } }
            Spacer(Modifier.height(20.dp)); Text(language.t("no_folder"), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp)); Text(language.t("choose_folder_sub"), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(24.dp)); FilledTonalButton(onClick = onRequestFolder) { Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text(language.t("add_location")) }
            Spacer(Modifier.height(18.dp)); Text(language.t("access_note"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DirectStoragePermissionScreen(modifier: Modifier, language: AppLanguage, onRequestDirectStorage: () -> Unit, onRequestSafFolder: () -> Unit) {
    Box(modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(max = 460.dp)) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape, modifier = Modifier.size(92.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Storage, null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer) }
            }
            Spacer(Modifier.height(20.dp)); Text(language.t("direct_storage"), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp)); Text(language.t("direct_storage_sub"), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(24.dp)); FilledTonalButton(onClick = onRequestDirectStorage) { Icon(Icons.Rounded.Storage, null); Spacer(Modifier.width(8.dp)); Text(language.t("enable_storage")) }
            Spacer(Modifier.height(12.dp)); TextButton(onClick = onRequestSafFolder) { Text(language.t("saf_alternative")) }
        }
    }
}

private data class OpenWithApp(val packageName: String, val label: String, val icon: ImageBitmap?)
private data class OpenAsCategory(val label: String, val mime: String, val icon: ImageVector, val description: String)

@Composable
private fun SearchLoadingState(language: AppLanguage, path: String? = null) {
    Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.material3.CircularProgressIndicator(Modifier.size(36.dp), strokeWidth = 3.dp)
        Spacer(Modifier.height(12.dp))
        Text(language.t("searching"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleMedium)
        if (!path.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                path,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
            )
        }
    }
}

@Composable
private fun EmptyFolder(language: AppLanguage, searching: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 58.dp)) {
        Icon(if (searching) Icons.Rounded.Search else Icons.Outlined.FolderOpen, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(14.dp)); Text(if (searching) language.t("no_results") else language.t("empty"), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp)); Text(if (searching) language.t("no_results_sub") else language.t("empty_sub"), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileListItem(entry: FileEntry, language: AppLanguage, compact: Boolean, selected: Boolean, selectionActive: Boolean, onOpenDirectory: (FileEntry) -> Unit, onOpenFile: (FileEntry) -> Unit, onToggleSelection: (FileEntry) -> Unit, onInfo: (FileEntry) -> Unit, showThumbnails: Boolean = false, thumbnailSource: (FileEntry) -> File? = { null }, onNeedThumbnail: (FileEntry) -> Unit = {}, thumbnailVersion: Int = 0, highlighted: Boolean = false, onLongPress: (FileEntry) -> Unit = {}, showInfo: Boolean = true) {
    val icon = iconFor(entry)
    val container = when {
        selected -> MaterialTheme.colorScheme.secondaryContainer
        highlighted -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val baseCorner = if (compact) 14.dp else 20.dp
    val selectionMorph = remember { Animatable(if (selected) 1f else 0f) }
    LaunchedEffect(selected) { selectionMorph.animateTo(if (selected) 1f else 0f, tween(220)) }
    val itemShape = (RoundedCornerShape(baseCorner).lerp(CircleShape, selectionMorph.value) as RoundedCornerShape)
    if (showThumbnails) LaunchedEffect(entry.uri, thumbnailVersion) { onNeedThumbnail(entry) }
    Surface(shape = itemShape, color = container, modifier = Modifier.fillMaxWidth().animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)).clip(itemShape).combinedClickable(onClick = { if (selectionActive || selected) onToggleSelection(entry) else if (entry.isDirectory) onOpenDirectory(entry) else onOpenFile(entry) }, onLongClick = { onLongPress(entry) })) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 3.dp else 7.dp)) {
            Box {
                FileGlyph(icon, entry.isDirectory, entry = entry, showThumbnails = showThumbnails, thumbnailFile = thumbnailSource(entry), versionKey = thumbnailVersion, size = if (compact) 20.dp else 24.dp)
                if (selected) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.BottomEnd).size(if (compact) 12.dp else 18.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Check, null, modifier = Modifier.size(if (compact) 8.dp else 12.dp), tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }
            Spacer(Modifier.width(if (compact) 8.dp else 12.dp))
            Column(Modifier.weight(1f)) {
                Text(entry.name, style = if (compact) MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 15.sp) else MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(fileSecondaryText(entry, language), style = if (compact) MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, lineHeight = 12.sp) else MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (showInfo) IconButton(onClick = { onInfo(entry) }, modifier = Modifier.size(28.dp)) { Icon(Icons.Outlined.Info, language.t("details"), modifier = Modifier.size(16.dp)) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileGridItem(entry: FileEntry, language: AppLanguage, selected: Boolean, selectionActive: Boolean, onOpenDirectory: (FileEntry) -> Unit, onOpenFile: (FileEntry) -> Unit, onToggleSelection: (FileEntry) -> Unit, onInfo: (FileEntry) -> Unit, showThumbnails: Boolean = false, thumbnailSource: (FileEntry) -> File? = { null }, onNeedThumbnail: (FileEntry) -> Unit = {}, thumbnailVersion: Int = 0, highlighted: Boolean = false, onLongPress: (FileEntry) -> Unit = {}, showInfo: Boolean = true, large: Boolean = false) {
    val selectionMorph = remember { Animatable(if (selected) 1f else 0f) }
    LaunchedEffect(selected) { selectionMorph.animateTo(if (selected) 1f else 0f, tween(220)) }
    val itemShape = (RoundedCornerShape(16.dp).lerp(CircleShape, selectionMorph.value) as RoundedCornerShape)
    if (showThumbnails) LaunchedEffect(entry.uri, thumbnailVersion) { onNeedThumbnail(entry) }
    ElevatedCard(shape = itemShape, colors = CardDefaults.elevatedCardColors(containerColor = when {
        selected -> MaterialTheme.colorScheme.secondaryContainer
        highlighted -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }), modifier = Modifier.fillMaxWidth().animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)).clip(itemShape).combinedClickable(onClick = { if (selectionActive || selected) onToggleSelection(entry) else if (entry.isDirectory) onOpenDirectory(entry) else onOpenFile(entry) }, onLongClick = { onLongPress(entry) })) {
        if (large) {
            Column(Modifier.padding(6.dp)) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    FileGlyph(iconFor(entry), entry.isDirectory, size = 42.dp, entry = entry, showThumbnails = showThumbnails, thumbnailFile = thumbnailSource(entry), versionKey = thumbnailVersion)
                    if (showInfo) Box(Modifier.align(Alignment.TopEnd).size(22.dp).clip(CircleShape).clickable { onInfo(entry) }, contentAlignment = Alignment.Center) { Icon(Icons.Outlined.MoreVert, language.t("details"), modifier = Modifier.size(16.dp)) }
                }
                Spacer(Modifier.height(6.dp)); Text(entry.name, style = MaterialTheme.typography.bodySmall, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp)); Text(fileSecondaryText(entry, language), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        } else {
            Column(Modifier.padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    FileGlyph(iconFor(entry), entry.isDirectory, size = 36.dp, entry = entry, showThumbnails = showThumbnails, thumbnailFile = thumbnailSource(entry), versionKey = thumbnailVersion)
                    if (showInfo) IconButton(onClick = { onInfo(entry) }, modifier = Modifier.size(30.dp)) { Icon(Icons.Outlined.MoreVert, language.t("details")) }
                }
                Spacer(Modifier.height(22.dp)); Text(entry.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp)); Text(fileSecondaryText(entry, language), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

private object ThumbnailLoader {
    @Volatile private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader = instance ?: synchronized(this) {
        instance ?: ImageLoader.Builder(context.applicationContext)
            .components { add(VideoFrameDecoder.Factory()) }
            .build()
            .also { instance = it }
    }
}

@Composable
private fun FileGlyph(icon: ImageVector, folder: Boolean, size: Dp = 30.dp, entry: FileEntry? = null, showThumbnails: Boolean = false, thumbnailFile: File? = null, versionKey: Int = 0) {
    val context = LocalContext.current
    val thumbnailLoader = remember(context) { ThumbnailLoader.get(context) }
    var apkIcon by remember(entry?.uri) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var packageIcon by remember(entry?.uri) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var audioArt by remember(entry?.uri, versionKey) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var thumbnailFailed by remember(entry?.uri, versionKey) { mutableStateOf(false) }
    LaunchedEffect(entry?.uri, showThumbnails, thumbnailFile?.path) {
        if (entry?.isApkPackage() == true) {
            apkIcon = ApkRepository(context).loadIcon(entry)
        } else if (entry?.isDirectory == true) {
            packageIcon = withContext(Dispatchers.IO) { loadPackageFolderIcon(context, entry) }
        }
        if (showThumbnails && entry?.isAudioFile() == true && entry?.isThumbnailSafe() == true) {
            audioArt = withContext(Dispatchers.IO) { loadAudioArtwork(context, entry, thumbnailFile) }
        }
    }
    val thumbnail = entry?.takeIf { showThumbnails && it.isThumbnailSafe() && (it.isImageFile() || it.isVideoFile()) }?.let { thumbnailFile }
    Surface(color = if (folder) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.size(size + 16.dp)) {
        Box(contentAlignment = Alignment.Center) {
            if (audioArt != null) {
                androidx.compose.foundation.Image(bitmap = audioArt!!.asImageBitmap(), contentDescription = entry?.name, modifier = Modifier.size(size + 16.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
            } else if (thumbnail != null && !thumbnailFailed) {
                AsyncImage(
                    model = thumbnail,
                    imageLoader = thumbnailLoader,
                    contentDescription = entry?.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(size + 16.dp).clip(RoundedCornerShape(12.dp)),
                    onError = { thumbnailFailed = true }
                )
            } else if (apkIcon != null) {
                androidx.compose.foundation.Image(bitmap = apkIcon!!.asImageBitmap(), contentDescription = null, modifier = Modifier.size(size + 16.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Fit)
            } else {
                Icon(icon, null, modifier = Modifier.size(size), tint = if (folder) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer)
            }
            if (packageIcon != null) {
                androidx.compose.foundation.Image(
                    bitmap = packageIcon!!.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.BottomEnd).size(28.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

private object PackageIconCache {
    @Volatile private var loader: AppIconLoader? = null
    private var applications: Map<String, ApplicationInfo>? = null
    private val cache = mutableMapOf<String, android.graphics.Bitmap?>()

    fun load(context: Context, packageName: String): android.graphics.Bitmap? = synchronized(this) {
        if (cache.containsKey(packageName)) return@synchronized cache[packageName]
        val result = runCatching {
            val manager = context.packageManager
            val flags = android.content.pm.PackageManager.MATCH_UNINSTALLED_PACKAGES or android.content.pm.PackageManager.MATCH_DISABLED_COMPONENTS
            val info = runCatching { manager.getApplicationInfo(packageName, flags) }.getOrNull()
                ?: (applications ?: manager.getInstalledApplications(flags).associateBy { it.packageName }.also { applications = it })[packageName]
                ?: return@synchronized null
            val iconSize = (28 * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)
            val iconLoader = loader ?: AppIconLoader(iconSize, true, context.applicationContext).also { loader = it }
            runCatching { iconLoader.loadIcon(info) }.getOrNull()
                ?: runCatching { manager.getApplicationIcon(info).toBitmap(iconSize, iconSize) }.getOrNull()
        }.getOrNull()
        cache[packageName] = result
        result
    }
}

private const val PACKAGE_NAME_COMPONENT_PATTERN = "[A-Za-z][0-9A-Z_a-z]*"
private const val BASE64_URL_SAFE_CHARACTER_CLASS = "[0-9A-Za-z\\-_]"
private const val BASE64_URL_SAFE_PATTERN = "(?:$BASE64_URL_SAFE_CHARACTER_CLASS{4})*(?:$BASE64_URL_SAFE_CHARACTER_CLASS{3}=|$BASE64_URL_SAFE_CHARACTER_CLASS{2}==)?"
private val APP_DIRECTORY_REGEX = Regex("($PACKAGE_NAME_COMPONENT_PATTERN(?:\\.$PACKAGE_NAME_COMPONENT_PATTERN)+)(?:-$BASE64_URL_SAFE_PATTERN)?")

private fun loadPackageFolderIcon(context: Context, entry: FileEntry): android.graphics.Bitmap? {
    if (!entry.isDirectory) return null
    val packageName = APP_DIRECTORY_REGEX.matchEntire(entry.name)?.groupValues?.get(1) ?: return null
    return PackageIconCache.load(context, packageName)
}

private object AudioArtworkCache {
    private val cache = LruCache<String, android.graphics.Bitmap>(64)
    fun get(key: String): android.graphics.Bitmap? = cache.get(key)
    fun put(key: String, bitmap: android.graphics.Bitmap) { cache.put(key, bitmap) }
}

private fun decodeSampledArtwork(bytes: ByteArray, maxSize: Int = 256): android.graphics.Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = 1
    while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) sample *= 2
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
}

private fun loadAudioArtwork(context: Context, entry: FileEntry, file: File?): android.graphics.Bitmap? {
    val key = file?.absolutePath ?: entry.uri.toString()
    AudioArtworkCache.get(key)?.let { return it }
    return runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            val path = file?.absolutePath ?: entry.uri.path
            if (path != null) retriever.setDataSource(path) else retriever.setDataSource(context, entry.uri)
            val bytes = retriever.embeddedPicture
            bytes?.let { decodeSampledArtwork(it) }
        } finally {
            runCatching { retriever.release() }
        }
    }.getOrNull()?.also { AudioArtworkCache.put(key, it) }
}

@Composable
private fun RecentsScreen(modifier: Modifier, language: AppLanguage, items: List<FileEntry>, compact: Boolean, bottomInset: Dp = 0.dp, onOpen: (FileEntry) -> Unit, onInfo: (FileEntry) -> Unit) {
    if (items.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Outlined.FileOpen, null, modifier = Modifier.size(54.dp), tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.height(14.dp)); Text(language.t("recent_empty"), style = MaterialTheme.typography.headlineSmall); Text(language.t("recent_sub"), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp)) } }
    } else {
        LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp + bottomInset), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text(language.t("recents"), style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(bottom = 6.dp)) }
            items(items, key = { it.uri.toString() }) { FileListItem(it, language, compact, false, false, {}, onOpen, {}, onInfo) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoritesScreen(modifier: Modifier, language: AppLanguage, items: List<RootLocation>, fileFavorites: List<RootLocation>, compact: Boolean, bottomInset: Dp = 0.dp, onOpen: (RootLocation) -> Unit, onRemove: (RootLocation) -> Unit, onOpenFile: (RootLocation) -> Unit, onRemoveFile: (RootLocation) -> Unit) {
    var pendingFavorite by remember { mutableStateOf<Pair<RootLocation, Boolean>?>(null) }
    pendingFavorite?.let { (favorite, isFile) ->
        AlertDialog(
            onDismissRequest = { pendingFavorite = null },
            title = { Text(favorite.label, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = { Text(favorite.uri.toString(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            confirmButton = {
                TextButton(onClick = {
                    pendingFavorite = null
                    if (isFile) onOpenFile(favorite) else onOpen(favorite)
                }) { Text(language.t("open")) }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingFavorite = null
                    if (isFile) onRemoveFile(favorite) else onRemove(favorite)
                }) { Text(language.t("unfavorite"), color = MaterialTheme.colorScheme.error) }
            }
        )
    }
    if (items.isEmpty() && fileFavorites.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp).widthIn(max = 360.dp)) {
                Icon(Icons.Rounded.BookmarkBorder, null, modifier = Modifier.size(54.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(14.dp)); Text(language.t("favorites_empty"), style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(6.dp)); Text(language.t("favorites_sub"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    } else {
        LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp + bottomInset), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text(language.t("favorites"), style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(bottom = 6.dp)) }
            items(items, key = { it.uri.toString() }) { item ->
                val itemShape = RoundedCornerShape(if (compact) 14.dp else 20.dp)
                Surface(shape = itemShape, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth().clip(itemShape).combinedClickable(onClick = { onOpen(item) }, onLongClick = { pendingFavorite = item to false })) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = if (compact) 7.dp else 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        FileGlyph(Icons.Outlined.Folder, true)
                        Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(item.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(item.uri.toString(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        IconButton(onClick = { onRemove(item) }) { Icon(Icons.Rounded.Bookmark, language.t("unfavorite")) }
                    }
                }
            }
            items(fileFavorites, key = { "file_${it.uri}" }) { item ->
                val itemShape = RoundedCornerShape(if (compact) 14.dp else 20.dp)
                val entry = remember(item.uri) { FileEntry(item.uri, item.label, null, false, 0L, 0L) }
                Surface(shape = itemShape, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth().clip(itemShape).combinedClickable(onClick = { onOpenFile(item) }, onLongClick = { pendingFavorite = item to true })) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = if (compact) 7.dp else 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        FileGlyph(iconFor(entry), false, entry = entry)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) { Text(item.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(item.uri.toString(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        IconButton(onClick = { onRemoveFile(item) }) { Icon(Icons.Rounded.Bookmark, language.t("unfavorite")) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StorageScreen(
    modifier: Modifier,
    language: AppLanguage,
    bottomInset: Dp = 0.dp,
    root: RootLocation?,
    data: StorageBreakdown,
    loading: Boolean,
    onRequestFolder: () -> Unit,
    onRefresh: () -> Unit,
    onOpenFile: (FileEntry) -> Unit,
    onInfo: (FileEntry) -> Unit,
    onDeleteFile: (FileEntry) -> Unit,
    roots: List<RootLocation>,
    onSelectRoot: (RootLocation) -> Unit
) {
    var driveMenuExpanded by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<FileEntry?>(null) }
    pendingDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(entry.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = { Text("Remove this file?") },
            confirmButton = { TextButton(onClick = { pendingDelete = null; onDeleteFile(entry) }) { Text(language.t("delete"), color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(language.t("cancel")) } }
        )
    }
    if (root == null) { EmptyLocationScreen(modifier, language, onRequestFolder); return }
    val categories = listOf(
        StorageCategory(language.t("documents"), data.documents, data.documentFiles, Color(0xFF7C4DFF), Icons.Outlined.Description),
        StorageCategory(language.t("images"), data.images, data.imageFiles, Color(0xFFFF7A00), Icons.Outlined.Image),
        StorageCategory(language.t("videos"), data.videos, data.videoFiles, Color(0xFF00C9A7), Icons.Outlined.VideoFile),
        StorageCategory(language.t("audio"), data.audio, data.audioFiles, Color(0xFFFF4D8D), Icons.Outlined.AudioFile),
        StorageCategory(language.t("archives"), data.archives, data.archiveFiles, Color(0xFF3D9BFF), Icons.Outlined.Archive),
        StorageCategory(language.t("other"), data.other, data.otherFiles, Color(0xFF8BC34A), Icons.Outlined.FileOpen)
    )
    val visibleCategories = categories.filter { it.value > 0L || it.count > 0 }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 16.dp + bottomInset), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(language.t("storage"), style = MaterialTheme.typography.headlineLarge)
                    Box {
                        OutlinedButton(onClick = { driveMenuExpanded = true }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                            Icon(Icons.Rounded.Storage, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(root.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(expanded = driveMenuExpanded, onDismissRequest = { driveMenuExpanded = false }) {
                            roots.forEach { location ->
                                DropdownMenuItem(
                                    text = { Text(location.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    leadingIcon = { Icon(if (location.uri == root.uri) Icons.Rounded.Storage else Icons.Outlined.Folder, null) },
                                    onClick = { driveMenuExpanded = false; onSelectRoot(location) }
                                )
                            }
                        }
                    }
                }
                IconButton(onClick = onRefresh) { Icon(Icons.Rounded.Refresh, null) }
            }
        }
        if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        item {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            StorageSummaryCard(visibleCategories, data, language)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StorageStatCard(formatCount(data.files), language.t("files"), Icons.Outlined.FileOpen, Color(0xFF7C4DFF), RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomEnd = 4.dp, bottomStart = 24.dp), Modifier.weight(1f))
                StorageStatCard(formatCount(data.folders), language.t("folders"), Icons.Outlined.FolderOpen, Color(0xFFFF7A00), RoundedCornerShape(4.dp), Modifier.weight(1f))
                StorageStatCard(
                    if (data.files > 0) formatBytes(data.total / data.files) else "0 B",
                    language.t("average"),
                    Icons.Rounded.Storage,
                    Color(0xFF00C9A7),
                    RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomEnd = 24.dp, bottomStart = 4.dp),
                    Modifier.weight(1f)
                )
            }
            }
        }
        if (visibleCategories.isNotEmpty()) {
            item { Text(language.t("by_type"), style = MaterialTheme.typography.titleLarge) }
            item { StorageCategoriesCard(visibleCategories, data.total, language) }
        } else if (!loading) {
            item { EmptyStorageState(language) }
        }
        if (data.largestFiles.isNotEmpty()) {
            item { Text(language.t("largest_files"), style = MaterialTheme.typography.titleLarge) }
            item {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    data.largestFiles.forEachIndexed { index, entry ->
                        LargestFileRow(entry, language, onOpenFile, onInfo, groupItemShape(index, data.largestFiles.size)) { pendingDelete = entry }
                    }
                }
            }
        }
    }
}

private data class StorageCategory(val label: String, val value: Long, val count: Int, val color: Color, val icon: ImageVector)

@Composable
private fun AnimatedProgressBar(progress: Float, color: Color, modifier: Modifier = Modifier, trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
        label = "storageProgress"
    )
    LinearProgressIndicator(progress = { animatedProgress }, modifier = modifier.clip(CircleShape), color = color, trackColor = trackColor)
}

@Composable
private fun StorageSummaryCard(categories: List<StorageCategory>, data: StorageBreakdown, language: AppLanguage) {
    val total = data.total
    val used = if (data.capacity > 0L) (data.capacity - data.free).coerceAtLeast(total) else total
    val usedFraction = if (data.capacity > 0L) (used.toFloat() / data.capacity.toFloat()).coerceIn(0f, 1f) else 0f
    ElevatedCard(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 4.dp, bottomStart = 4.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                StorageRing(categories, total, Modifier.size(190.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(formatBytes(if (data.capacity > 0L) used else total), style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(if (data.capacity > 0L) "${language.t("of")} ${formatBytes(data.capacity)}" else language.t("used"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            if (data.capacity > 0L) {
                Spacer(Modifier.height(18.dp))
                AnimatedProgressBar(usedFraction, MaterialTheme.colorScheme.primary, Modifier.fillMaxWidth().height(10.dp))
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${language.t("free")} ${formatBytes(data.free)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("${(usedFraction * 100).toInt()}% ${language.t("used")}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
    }
}

@Composable
private fun StorageRing(categories: List<StorageCategory>, total: Long, modifier: Modifier) {
    val progress by animateFloatAsState(targetValue = if (total > 0L) 1f else 0f, animationSpec = tween(700), label = "storageRing")
    Canvas(modifier) {
        val stroke = 14.dp.toPx()
        val diameter = size.minDimension - stroke
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)
        if (total <= 0L) return@Canvas
        val shown = categories.filter { it.value > 0L }
        if (shown.isEmpty()) return@Canvas
        val totalValue = shown.sumOf { it.value }.toFloat()
        if (totalValue <= 0f) return@Canvas
        val radius = diameter / 2f
        val gap = if (shown.size > 1 && radius > 0f) stroke / radius * (180f / Math.PI.toFloat()) * 1.25f else 0f
        val minSweep = if (shown.size > 1) minOf(gap + 8f, 360f / shown.size) else 360f
        val extra = (360f - minSweep * shown.size).coerceAtLeast(0f)
        var start = -90f
        shown.forEach { category ->
            val sweep = (minSweep + extra * category.value / totalValue) * progress
            if (sweep > gap) drawArc(category.color, start + gap / 2f, sweep - gap, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            start += sweep
        }
    }
}

@Composable
private fun StorageStatCard(value: String, label: String, icon: ImageVector, color: Color, shape: RoundedCornerShape, modifier: Modifier) {
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = modifier) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
            Surface(shape = CircleShape, color = color.copy(alpha = 0.16f), modifier = Modifier.size(30.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = color, modifier = Modifier.size(18.dp)) }
            }
            Spacer(Modifier.height(10.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun StorageCategoriesCard(categories: List<StorageCategory>, total: Long, language: AppLanguage) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        categories.forEachIndexed { index, category ->
            val fraction = if (total > 0L) (category.value.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
            val shape = groupItemShape(index, categories.size)
            Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth().clip(shape)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = category.color.copy(alpha = 0.16f), modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(category.icon, null, tint = category.color, modifier = Modifier.size(22.dp)) }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(category.label, style = MaterialTheme.typography.titleMedium)
                            Text(formatBytes(category.value), style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(Modifier.height(6.dp))
                        AnimatedProgressBar(fraction, category.color, Modifier.fillMaxWidth().height(8.dp))
                        Spacer(Modifier.height(4.dp))
                        Text("${category.count} ${language.t("files")} · ${(fraction * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun LargestFileRow(entry: FileEntry, language: AppLanguage, onOpen: (FileEntry) -> Unit, onInfo: (FileEntry) -> Unit, shape: RoundedCornerShape, onDelete: () -> Unit) {
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth().clip(shape).clickable { onOpen(entry) }) {
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            FileGlyph(iconFor(entry), false, 22.dp, entry = entry)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(entry.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${entry.extension.uppercase()} · ${formatDate(entry.lastModified)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(formatBytes(entry.size), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 8.dp))
            IconButton(onClick = { onInfo(entry) }) { Icon(Icons.Outlined.Info, null) }
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun EmptyStorageState(language: AppLanguage) {
    Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(72.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Storage, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(34.dp)) }
        }
        Spacer(Modifier.height(14.dp))
        Text(language.t("empty"), style = MaterialTheme.typography.titleMedium)
    }
}

private fun formatCount(count: Int): String = if (count > 9999) "${count / 1000}k" else count.toString()
private fun yesNo(value: Boolean?): String = when (value) { true -> "✓"; false -> "✗"; null -> "—" }


private enum class AppearanceDialog { THEME, COLOR, LANGUAGE }

@Composable
private fun UpdateCheckDialog(
    language: AppLanguage,
    checking: Boolean,
    result: UpdateCheckResult?,
    onDownload: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val downloadUrl = result?.downloadUrl
    val canDownload = result?.updateAvailable == true && !downloadUrl.isNullOrBlank()
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Refresh, null) },
        title = { Text(language.t("check_updates")) },
        text = {
            val state = when {
                checking -> "checking"
                result == null -> "waiting"
                result.error != null -> "error"
                result.updateAvailable -> "available"
                else -> "current"
            }
            Crossfade(
                targetState = state,
                animationSpec = tween(140),
                label = "updateCheckState"
            ) { currentState ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (currentState) {
                        "checking" -> {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                            Text(language.t("checking_updates"))
                        }
                        "waiting" -> Text(language.t("checking_updates"))
                        "error" -> {
                            Text(language.t("update_check_failed"), style = MaterialTheme.typography.titleMedium)
                            Text(result?.error.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        "available" -> {
                            Text(language.t("update_available"), style = MaterialTheme.typography.titleMedium)
                            Text("${language.t("current_version")}: ${result?.currentVersion.orEmpty()}")
                            Text("${language.t("latest_version")}: ${result?.latestVersion.orEmpty()}")
                        }
                        else -> Text(language.t("up_to_date"))
                    }
                }
            }
        },
        confirmButton = {
            if (canDownload) {
                TextButton(onClick = { onDownload(downloadUrl!!) }) { Text(language.t("download")) }
            } else {
                TextButton(onClick = onDismiss) { Text(language.t("done")) }
            }
        },
        dismissButton = {
            if (canDownload) {
                TextButton(onClick = onDismiss) { Text(language.t("cancel")) }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun SettingsScreen(modifier: Modifier, language: AppLanguage, settings: AppSettings, bottomInset: Dp = 0.dp, rootAvailable: Boolean, shizukuAvailable: Boolean, shizukuPermission: Boolean, onSettingsChange: (AppSettings) -> Unit, onCheckForUpdates: () -> Unit, onRequestShizuku: () -> Unit) {
    var appearanceDialog by remember { mutableStateOf<AppearanceDialog?>(null) }
    var rootCommandDialog by remember { mutableStateOf(false) }
    var installMethodDialog by remember { mutableStateOf(false) }
    var installerDeclarationDialog by remember { mutableStateOf(false) }
    var fabStyleDialog by remember { mutableStateOf(false) }
    var paneModeDialog by remember { mutableStateOf(false) }
    var defaultPageDialog by remember { mutableStateOf(false) }
    var navigationBarDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    Box(modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 20.dp, bottom = 20.dp + bottomInset), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text(language.t("settings"), style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(bottom = 4.dp)) }

            item { SettingsSection(language.t("appearance")) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingsActionCard(
                        title = language.t("theme"),
                        summary = themePreferenceLabel(language, settings.theme),
                        icon = Icons.Rounded.Palette,
                        index = 0,
                        count = 5,
                        onClick = { appearanceDialog = AppearanceDialog.THEME }
                    )
                    SettingsActionCard(
                        title = language.t("color"),
                        summary = colorSourceLabel(language, settings.colorSource),
                        icon = Icons.Rounded.Palette,
                        index = 1,
                        count = 5,
                        onClick = { appearanceDialog = AppearanceDialog.COLOR }
                    )
                    SettingsActionCard(
                        title = language.t("language"),
                        summary = settings.language.nativeName,
                        icon = Icons.Rounded.Language,
                        index = 2,
                        count = 5,
                        onClick = { appearanceDialog = AppearanceDialog.LANGUAGE }
                    )
                    SettingSwitch(language.t("pure_black"), settings.pureBlack, 3, 5, icon = Icons.Rounded.Settings, supportingText = language.t("pure_black_summary")) { onSettingsChange(settings.copy(pureBlack = it)) }
                    SettingSwitch(language.t("system_font"), settings.useSystemFont, 4, 5, icon = Icons.Outlined.Description, supportingText = language.t("system_font_summary")) { onSettingsChange(settings.copy(useSystemFont = it)) }
                }
            }

            item { SettingsSection(language.t("navigation")) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingsActionCard(
                        title = language.t("view"),
                        summary = paneModeLabel(language, settings.paneMode),
                        icon = Icons.AutoMirrored.Rounded.CompareArrows,
                        index = 0,
                        count = 6,
                        onClick = { paneModeDialog = true }
                    )
                    SettingsActionCard(
                        title = language.t("default_page"),
                        summary = defaultDestinationLabel(language, settings.defaultDestination),
                        icon = Icons.Rounded.Home,
                        index = 1,
                        count = 6,
                        onClick = { defaultPageDialog = true }
                    )
                    SettingsActionCard(
                        title = language.t("navigation_bar"),
                        summary = navigationBarSummary(language, settings.visibleDestinations),
                        icon = Icons.Outlined.FileOpen,
                        index = 2,
                        count = 6,
                        onClick = { navigationBarDialog = true }
                    )
                    SettingSwitch(language.t("pill_navigation"), settings.pillNavigation, 3, 6, icon = Icons.Rounded.ViewCarousel, supportingText = language.t("pill_navigation_summary")) { onSettingsChange(settings.copy(pillNavigation = it)) }
                    SettingSwitch(language.t("compact_search_button"), settings.compactSearchButton, 4, 6, icon = Icons.Rounded.Search, supportingText = language.t("compact_search_button_summary")) { onSettingsChange(settings.copy(compactSearchButton = it)) }
                    SettingSwitch(language.t("keep_search_on_enter"), settings.keepSearchOnEnter, 5, 6, icon = Icons.Rounded.Search, supportingText = language.t("keep_search_on_enter_summary")) { onSettingsChange(settings.copy(keepSearchOnEnter = it)) }
                }
            }

            item { SettingsSection(language.t("file_list")) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingSwitch(language.t("compact"), settings.compactMode, 0, 5, icon = Icons.AutoMirrored.Rounded.List, supportingText = language.t("compact_summary")) { onSettingsChange(settings.copy(compactMode = it)) }
                    SettingSwitch(language.t("thumbnails"), settings.showThumbnails, 1, 5, icon = Icons.Outlined.Image, supportingText = language.t("thumbnails_summary")) { onSettingsChange(settings.copy(showThumbnails = it)) }
                    SettingSwitch(language.t("hidden"), settings.showHidden, 2, 5, icon = Icons.Rounded.Visibility, supportingText = language.t("hidden_summary")) { onSettingsChange(settings.copy(showHidden = it)) }
                    SettingSwitch(language.t("show_parent_item"), settings.showParentItem, 3, 5, icon = Icons.Outlined.FolderOpen, supportingText = language.t("show_parent_item_summary")) { onSettingsChange(settings.copy(showParentItem = it)) }
                    SettingSwitch(language.t("highlight_last_visited"), settings.highlightLastVisited, 4, 5, icon = Icons.Rounded.Visibility, supportingText = language.t("highlight_last_visited_summary")) { onSettingsChange(settings.copy(highlightLastVisited = it)) }
                }
            }

            item { SettingsSection(language.t("controls")) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingsActionCard(
                        title = language.t("create_button_style"),
                        summary = fabStyleLabel(language, settings.fabStyle),
                        icon = Icons.Rounded.Add,
                        index = 0,
                        count = 4,
                        onClick = { fabStyleDialog = true }
                    )
                    SettingSwitch(language.t("always_show_create_button"), settings.alwaysShowCreateButton, 1, 4, icon = Icons.Rounded.Add, supportingText = language.t("always_show_create_button_summary")) { onSettingsChange(settings.copy(alwaysShowCreateButton = it)) }
                    SettingSwitch(language.t("haptics"), settings.hapticFeedback, 2, 4, icon = Icons.Rounded.Vibration, supportingText = language.t("haptics_summary")) { onSettingsChange(settings.copy(hapticFeedback = it)) }
                    SettingSwitch(language.t("show_operation_messages"), settings.showOperationMessages, 3, 4, icon = Icons.Outlined.Info, supportingText = language.t("show_operation_messages_summary")) { onSettingsChange(settings.copy(showOperationMessages = it)) }
                }
            }

            item { SettingsSection(language.t("advanced")) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingSwitch(
                        label = language.t("root_access"),
                        checked = settings.rootAccess && rootAvailable,
                        index = 0,
                        count = 4,
                        enabled = rootAvailable,
                        icon = Icons.Rounded.Security,
                        supportingText = if (rootAvailable) language.t("root_access_summary") else language.t("root_unavailable")
                    ) { onSettingsChange(settings.copy(rootAccess = it)) }
                    SettingSwitch(
                        label = language.t("shizuku_access"),
                        checked = settings.shizukuAccess && shizukuPermission,
                        index = 1,
                        count = 4,
                        enabled = shizukuAvailable,
                        icon = Icons.Rounded.Terminal,
                        supportingText = when {
                            !shizukuAvailable -> language.t("shizuku_unavailable")
                            !shizukuPermission -> language.t("shizuku_permission_required")
                            else -> language.t("shizuku_access_summary")
                        }
                    ) { enabled ->
                        if (enabled && !shizukuPermission) {
                            onRequestShizuku()
                            onSettingsChange(settings.copy(shizukuAccess = true))
                        } else {
                            onSettingsChange(settings.copy(shizukuAccess = enabled))
                        }
                    }
                    SettingsActionCard(
                        title = language.t("root_command"),
                        summary = language.t("root_command_summary"),
                        icon = Icons.Rounded.Code,
                        index = 2,
                        count = 4,
                        trailingText = settings.rootCommand,
                        onClick = { rootCommandDialog = true }
                    )
                    SettingSwitch(language.t("auto_remount"), settings.autoRemount, 3, 4, enabled = rootAvailable, icon = Icons.Rounded.Terminal, supportingText = language.t("auto_remount_summary")) { onSettingsChange(settings.copy(autoRemount = it)) }
                }
            }

            item { SettingsSection(language.t("installation")) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingSwitch(
                        label = language.t("use_app_installer"),
                        checked = settings.installEnabled,
                        index = 0,
                        count = 6,
                        icon = Icons.Rounded.Settings,
                        supportingText = language.t("use_app_installer_summary")
                    ) { onSettingsChange(settings.copy(installEnabled = it)) }
                    SettingsActionCard(
                        title = language.t("install_method"),
                        summary = installMethodLabel(language, settings.installMethod),
                        icon = Icons.Rounded.Terminal,
                        index = 1,
                        count = 6,
                        enabled = settings.installEnabled,
                        onClick = { installMethodDialog = true }
                    )
                    SettingsActionCard(
                        title = language.t("installer_declaration"),
                        summary = language.t("installer_declaration_summary"),
                        icon = Icons.Outlined.Info,
                        index = 2,
                        count = 6,
                        trailingText = settings.installerPackage.ifBlank { language.t("not_set") },
                        enabled = settings.installEnabled,
                        onClick = { installerDeclarationDialog = true }
                    )
                    SettingSwitch(language.t("allow_downgrade"), settings.allowDowngrade, 3, 6, icon = Icons.Rounded.ArrowDownward, supportingText = language.t("allow_downgrade_summary")) { onSettingsChange(settings.copy(allowDowngrade = it)) }
                    SettingSwitch(language.t("allow_test_packages"), settings.allowTestPackages, 4, 6, icon = Icons.Rounded.Code, supportingText = language.t("allow_test_packages_summary")) { onSettingsChange(settings.copy(allowTestPackages = it)) }
                    SettingSwitch(language.t("install_all_users"), settings.installAllUsers, 5, 6, icon = Icons.Rounded.People, supportingText = language.t("install_all_users_summary")) { onSettingsChange(settings.copy(installAllUsers = it)) }
                }
            }

            item { SettingsSection(language.t("about")) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingsActionCard(
                        title = language.t("check_updates"),
                        summary = language.t("check_updates_summary"),
                        icon = Icons.Rounded.Refresh,
                        index = 0,
                        count = 2,
                        onClick = onCheckForUpdates
                    )
                    val aboutInteraction = remember { MutableInteractionSource() }
                    val aboutShape = pressedGroupShape(1, 2, aboutInteraction)
                    Surface(shape = aboutShape, color = CardDefaults.elevatedCardColors().containerColor, modifier = Modifier.fillMaxWidth().clip(aboutShape).clickable(interactionSource = aboutInteraction, indication = LocalIndication.current) { showAboutDialog = true }) {
                        Column(Modifier.padding(18.dp)) {
                            Text("Buge Files", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(4.dp))
                            Text(language.t("file_manager"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            Text("${language.t("version")} ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        when (appearanceDialog) {
            AppearanceDialog.THEME -> ThemeSettingsDialog(
                language = language,
                settings = settings,
                onSettingsChange = onSettingsChange,
                onDismiss = { appearanceDialog = null }
            )
            AppearanceDialog.COLOR -> ColorSettingsDialog(
                language = language,
                settings = settings,
                onSettingsChange = onSettingsChange,
                onDismiss = { appearanceDialog = null }
            )
            AppearanceDialog.LANGUAGE -> LanguageSettingsDialog(
                language = language,
                settings = settings,
                onSettingsChange = onSettingsChange,
                onDismiss = { appearanceDialog = null }
            )
            null -> Unit
        }

        if (rootCommandDialog) {
            NameDialog(
                title = language.t("root_command"),
                hint = language.t("root_command"),
                language = language,
                initialValue = settings.rootCommand,
                confirmLabel = language.t("save"),
                onDismiss = { rootCommandDialog = false }
            ) { command ->
                onSettingsChange(settings.copy(rootCommand = command.ifBlank { "su" }))
                rootCommandDialog = false
            }
        }

        if (installMethodDialog) {
            InstallMethodDialog(
                language = language,
                selected = settings.installMethod,
                onSelect = { method -> onSettingsChange(settings.copy(installMethod = method)) },
                onDismiss = { installMethodDialog = false }
            )
        }

        if (installerDeclarationDialog) {
            NameDialog(
                title = language.t("installer_declaration"),
                hint = language.t("installer_package_hint"),
                language = language,
                initialValue = settings.installerPackage,
                confirmLabel = language.t("save"),
                allowBlank = true,
                onDismiss = { installerDeclarationDialog = false }
            ) { value ->
                onSettingsChange(settings.copy(installerPackage = value.trim()))
                installerDeclarationDialog = false
            }
        }

        if (fabStyleDialog) {
            FabStyleDialog(
                language = language,
                selected = settings.fabStyle,
                onSelect = { style -> onSettingsChange(settings.copy(fabStyle = style)) },
                onDismiss = { fabStyleDialog = false }
            )
        }

        if (paneModeDialog) {
            PaneModeDialog(
                language = language,
                selected = settings.paneMode,
                onSelect = { mode -> onSettingsChange(settings.copy(paneMode = mode)) },
                onDismiss = { paneModeDialog = false }
            )
        }

        if (defaultPageDialog) {
            DefaultDestinationDialog(
                language = language,
                selected = settings.defaultDestination,
                visibleDestinations = settings.visibleDestinations,
                onSelect = { destination -> onSettingsChange(settings.copy(defaultDestination = destination)) },
                onDismiss = { defaultPageDialog = false }
            )
        }

        if (navigationBarDialog) {
            NavigationBarOptionsDialog(
                language = language,
                selected = settings.visibleDestinations,
                onToggle = { destination, checked ->
                    val updated = (if (checked) settings.visibleDestinations + destination else settings.visibleDestinations - destination) + setOf(AppDestination.BROWSE, AppDestination.SETTINGS)
                    onSettingsChange(
                        settings.copy(
                            visibleDestinations = updated,
                            defaultDestination = if (settings.defaultDestination !in updated) AppDestination.BROWSE else settings.defaultDestination
                        )
                    )
                },
                onDismiss = { navigationBarDialog = false }
            )
        }

        if (showAboutDialog) {
            AboutDialog(language = language, onDismiss = { showAboutDialog = false })
        }
    }
}

@Composable
private fun SettingsSection(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 10.dp))
}

private fun groupCorners(index: Int, count: Int): List<Dp> {
    val outer = 24.dp
    val inner = 4.dp
    return when {
        count <= 1 -> listOf(outer, outer, outer, outer)
        index == 0 -> listOf(outer, outer, inner, inner)
        index == count - 1 -> listOf(inner, inner, outer, outer)
        else -> listOf(inner, inner, inner, inner)
    }
}

private fun groupItemShape(index: Int, count: Int): RoundedCornerShape {
    val corners = groupCorners(index, count)
    return RoundedCornerShape(corners[0], corners[1], corners[3], corners[2])
}

@Composable
private fun pressedGroupShape(index: Int, count: Int, interactionSource: MutableInteractionSource): RoundedCornerShape {
    val pressed by interactionSource.collectIsPressedAsState()
    val base = groupCorners(index, count)
    val outer = 24.dp
    val spec = spring<Dp>(stiffness = Spring.StiffnessMediumLow)
    val topStart by animateDpAsState(if (pressed) outer else base[0], spec, label = "topStart")
    val topEnd by animateDpAsState(if (pressed) outer else base[1], spec, label = "topEnd")
    val bottomEnd by animateDpAsState(if (pressed) outer else base[2], spec, label = "bottomEnd")
    val bottomStart by animateDpAsState(if (pressed) outer else base[3], spec, label = "bottomStart")
    return RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)
}

@Composable
private fun SettingsActionCard(title: String, summary: String, icon: ImageVector, index: Int, count: Int, trailingText: String? = null, enabled: Boolean = true, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = pressedGroupShape(index, count, interactionSource)
    val iconColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
    val titleColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    val summaryColor = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
    Surface(
        shape = shape,
        color = CardDefaults.elevatedCardColors().containerColor,
        modifier = Modifier.fillMaxWidth().clip(shape).clickable(interactionSource = interactionSource, indication = LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = iconColor, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = titleColor)
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = summaryColor, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            if (trailingText != null) {
                Spacer(Modifier.width(12.dp))
                Text(trailingText, style = MaterialTheme.typography.labelLarge, color = summaryColor)
            }
        }
    }
}

@Composable
private fun AboutDialog(language: AppLanguage, onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val links = listOf(
        "Website" to "https://bugestudio.website/files/",
        "GitHub" to "https://github.com/BugeStudioTeam/Buge-Files",
        "F-Droid" to "https://f-droid.org/packages/com.buge.files",
        "Telegram" to "https://t.me/bugestudio"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(language.t("about")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                links.forEach { (label, url) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                            runCatching { uriHandler.openUri(url) }
                            onDismiss()
                        }.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(language.t("done")) } }
    )
}

private fun fabStyleLabel(language: AppLanguage, style: FabStyle): String = when (style) {
    FabStyle.EXTENDED -> language.t("fab_style_extended")
    FabStyle.ICON -> language.t("fab_style_icon")
    FabStyle.MENU -> language.t("fab_style_menu")
}

@Composable
private fun FabStyleDialog(language: AppLanguage, selected: FabStyle, onSelect: (FabStyle) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(language.t("create_button_style")) },
        text = {
            Column {
                FabStyle.entries.forEach { style ->
                    AppearanceOptionRow(
                        label = fabStyleLabel(language, style),
                        selected = selected == style,
                        onSelect = { onSelect(style) }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(language.t("done")) } }
    )
}

private fun navigationBarSummary(language: AppLanguage, destinations: Set<AppDestination>): String =
    navigationItems(language, destinations).joinToString(" · ") { it.third }

@Composable
private fun NavigationBarOptionsDialog(language: AppLanguage, selected: Set<AppDestination>, onToggle: (AppDestination, Boolean) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(language.t("navigation_bar")) },
        text = {
            Column {
                navigationItems(language, AppDestination.entries.toSet()).forEach { item ->
                    val mandatory = item.first == AppDestination.BROWSE || item.first == AppDestination.SETTINGS
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(enabled = !mandatory) { onToggle(item.first, item.first !in selected) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = mandatory || item.first in selected,
                            onCheckedChange = { checked -> if (!mandatory) onToggle(item.first, checked) },
                            enabled = !mandatory
                        )
                        Icon(item.second, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        Text(item.third, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(language.t("done")) } }
    )
}

private fun defaultDestinationLabel(language: AppLanguage, destination: AppDestination): String = when (destination) {
    AppDestination.BROWSE -> language.t("browse")
    AppDestination.RECENTS -> language.t("recents")
    AppDestination.FAVORITES -> language.t("favorites")
    AppDestination.STORAGE -> language.t("storage")
    AppDestination.SETTINGS -> language.t("settings")
}

@Composable
private fun DefaultDestinationDialog(language: AppLanguage, selected: AppDestination, visibleDestinations: Set<AppDestination>, onSelect: (AppDestination) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(language.t("default_page")) },
        text = {
            Column {
                navigationItems(language, visibleDestinations).forEach { item ->
                    AppearanceOptionRow(
                        label = item.third,
                        selected = selected == item.first,
                        icon = item.second,
                        onSelect = { onSelect(item.first) }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(language.t("done")) } }
    )
}

private fun paneModeLabel(language: AppLanguage, mode: PaneMode): String = when (mode) {
    PaneMode.DEFAULT -> language.t("pane_default")
    PaneMode.DUAL -> language.t("dual_pane")
    PaneMode.SWIPE -> language.t("swipe_dual_pane")
}

@Composable
private fun PaneModeDialog(language: AppLanguage, selected: PaneMode, onSelect: (PaneMode) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(language.t("view")) },
        text = {
            Column {
                PaneMode.entries.forEach { mode ->
                    AppearanceOptionRow(
                        label = paneModeLabel(language, mode),
                        selected = selected == mode,
                        onSelect = { onSelect(mode) }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(language.t("done")) } }
    )
}

private fun installMethodLabel(language: AppLanguage, method: InstallMethod): String = when (method) {
    InstallMethod.SHIZUKU -> language.t("install_method_shizuku")
    InstallMethod.ROOT -> language.t("install_method_root")
}

@Composable
private fun InstallMethodDialog(language: AppLanguage, selected: InstallMethod, onSelect: (InstallMethod) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(language.t("install_method")) },
        text = {
            Column {
                InstallMethod.entries.forEach { method ->
                    AppearanceOptionRow(
                        label = installMethodLabel(language, method),
                        selected = selected == method,
                        onSelect = { onSelect(method) }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(language.t("done")) } }
    )
}

@Composable
private fun ThemeSettingsDialog(language: AppLanguage, settings: AppSettings, onSettingsChange: (AppSettings) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(language.t("theme")) },
        text = {
            Column {
                ThemePreference.entries.forEach { preference ->
                    AppearanceOptionRow(
                        label = themePreferenceLabel(language, preference),
                        selected = settings.theme == preference,
                        onSelect = { onSettingsChange(settings.copy(theme = preference)) }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(language.t("done")) } }
    )
}

@Composable
private fun ColorSettingsDialog(language: AppLanguage, settings: AppSettings, onSettingsChange: (AppSettings) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(language.t("color")) },
        text = {
            Column {
                ColorSource.entries.forEach { source ->
                    AppearanceOptionRow(
                        label = colorSourceLabel(language, source),
                        selected = settings.colorSource == source,
                        onSelect = { onSettingsChange(settings.copy(colorSource = source)) }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(language.t("done")) } }
    )
}

@Composable
private fun LanguageSettingsDialog(language: AppLanguage, settings: AppSettings, onSettingsChange: (AppSettings) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(language.t("language")) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 460.dp)) {
                items(AppLanguage.entries.toList(), key = { it.code }) { appLanguage ->
                    AppearanceOptionRow(
                        label = appLanguage.nativeName,
                        supportingText = appLanguage.code,
                        selected = settings.language == appLanguage,
                        onSelect = { onSettingsChange(settings.copy(language = appLanguage)) }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(language.t("done")) } }
    )
}

@Composable
private fun AppearanceOptionRow(label: String, selected: Boolean, onSelect: () -> Unit, icon: ImageVector? = null, supportingText: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (supportingText != null) Text(supportingText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        RadioButton(selected = selected, onClick = onSelect)
    }
}

private fun themePreferenceLabel(language: AppLanguage, preference: ThemePreference): String = when (preference) {
    ThemePreference.SYSTEM -> language.t("theme_system")
    ThemePreference.LIGHT -> language.t("theme_light")
    ThemePreference.DARK -> language.t("theme_dark")
}

private fun colorSourceLabel(language: AppLanguage, source: ColorSource): String = when (source) {
    ColorSource.DYNAMIC -> language.t("dynamic")
    ColorSource.INDIGO -> language.t("indigo")
    ColorSource.OCEAN -> language.t("ocean")
    ColorSource.FOREST -> language.t("forest")
    ColorSource.SUNSET -> language.t("sunset")
    ColorSource.ORCHID -> language.t("orchid")
}

@Composable
private fun <T> ChoiceRow(values: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { values.forEach { (value, label) -> FilterChip(selected = selected == value, onClick = { onSelect(value) }, label = { Text(label) }) } }
}

@Composable
private fun BugeSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, enabled: Boolean = true) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        thumbContent = {
            Icon(
                imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize)
            )
        }
    )
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, index: Int, count: Int, enabled: Boolean = true, icon: ImageVector? = null, supportingText: String? = null, onChange: (Boolean) -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = pressedGroupShape(index, count, interactionSource)
    val labelColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    val supportColor = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
    val iconColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
    Surface(shape = shape, color = CardDefaults.elevatedCardColors().containerColor, modifier = Modifier.fillMaxWidth().clip(shape).clickable(interactionSource = interactionSource, indication = LocalIndication.current, enabled = enabled, role = Role.Switch) { onChange(!checked) }) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = iconColor, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleMedium, color = labelColor)
                if (supportingText != null) Text(supportingText, style = MaterialTheme.typography.bodySmall, color = supportColor)
            }
            BugeSwitch(checked = checked, onCheckedChange = null, enabled = enabled)
        }
    }
}

private fun taskIcon(type: TaskType): ImageVector = when (type) {
    TaskType.COPY -> Icons.Rounded.ContentCopy
    TaskType.MOVE -> Icons.AutoMirrored.Rounded.DriveFileMove
    TaskType.COMPRESS -> Icons.Outlined.Archive
    TaskType.EXTRACT -> Icons.Outlined.FolderOpen
}

private fun taskTitle(task: FileTask, language: AppLanguage): String = when (task.type) {
    TaskType.COMPRESS -> task.archiveName ?: language.t("compress")
    TaskType.MOVE -> "${language.t("move")} ${task.entries.firstOrNull()?.name.orEmpty()}".trim()
    TaskType.COPY -> "${language.t("copy")} ${task.entries.firstOrNull()?.name.orEmpty()}".trim()
    TaskType.EXTRACT -> "${language.t("extract")} ${task.entries.firstOrNull()?.name.orEmpty()}".trim()
}

private fun taskStateLabel(task: FileTask, language: AppLanguage): String = when (task.state) {
    TaskState.PENDING -> language.t("task_pending")
    TaskState.RUNNING -> language.t("task_running")
    TaskState.COMPLETED -> language.t("task_completed")
    TaskState.FAILED -> task.detail ?: language.t("task_failed")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskListSheet(language: AppLanguage, tasks: List<FileTask>, activeId: Long?, onActivate: (Long) -> Unit, onRemove: (Long) -> Unit, onClear: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().heightIn(max = 640.dp).padding(horizontal = 24.dp).padding(bottom = 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(language.t("task_list"), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                if (tasks.isNotEmpty()) IconButton(onClick = onClear) { Icon(Icons.Rounded.DeleteSweep, language.t("clear_tasks")) }
            }
            if (tasks.isEmpty()) {
                Column(Modifier.fillMaxWidth().padding(vertical = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Pending, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(12.dp))
                    Text(language.t("no_tasks"), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(language.t("no_tasks_sub"), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            } else {
                Text(language.t("task_copy_hint"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(tasks, key = { it.id }) { task ->
                        val active = task.id == activeId
                        val shape = RoundedCornerShape(18.dp)
                        Surface(
                            shape = shape,
                            color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth().clip(shape).clickable { onActivate(task.id) }
                        ) {
                            Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(taskIcon(task.type), null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(taskTitle(task, language), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${task.entries.size} ${language.t("items")} · ${taskStateLabel(task, language)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (active) Text(language.t("active_task"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 8.dp))
                                IconButton(onClick = { onRemove(task.id) }) { Icon(Icons.Rounded.Close, language.t("remove_task")) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun SortAndViewSheet(language: AppLanguage, showHidden: Boolean, onToggleHidden: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(language.t("filter"), style = MaterialTheme.typography.headlineSmall)
            SettingSwitch(language.t("hidden"), showHidden, 0, 1, supportingText = language.t("hidden_summary")) { onToggleHidden() }
        }
    }
}

@Composable
private fun SortOptionRow(language: AppLanguage, option: SortOption, index: Int, count: Int, selected: Boolean, onSelect: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = pressedGroupShape(index, count, interactionSource)
    Surface(
        shape = shape,
        color = CardDefaults.elevatedCardColors().containerColor,
        modifier = Modifier.fillMaxWidth().clip(shape).clickable(interactionSource = interactionSource, indication = LocalIndication.current, role = Role.Button, onClick = onSelect)
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(sortLabel(language, option), style = MaterialTheme.typography.titleMedium, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            if (selected) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

private fun sortLabel(language: AppLanguage, option: SortOption): String = when (option) {
    SortOption.NAME -> language.t("sort_name")
    SortOption.DATE -> language.t("sort_date")
    SortOption.SIZE -> language.t("sort_size")
    SortOption.TYPE -> language.t("sort_type")
}

@Composable
private fun ExtractDestinationDialog(
    language: AppLanguage,
    count: Int,
    currentDestination: String,
    onConfirm: (Uri?, Boolean, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var createSubdirectory by remember { mutableStateOf(true) }
    var deferToTaskList by remember { mutableStateOf(false) }
    var destinationInput by remember { mutableStateOf(currentDestination) }
    val resolvedDestination = remember(destinationInput, currentDestination) {
        val text = destinationInput.trim()
        val current = currentDestination.trim()
        when {
            text.isEmpty() -> null
            text == current -> runCatching { Uri.parse(current) }.getOrNull()?.takeIf { !it.scheme.isNullOrBlank() }
            text.startsWith("content://") || text.startsWith("file://") -> runCatching { Uri.parse(text) }.getOrNull()?.takeIf { !it.scheme.isNullOrBlank() }
            text.startsWith("/") -> runCatching { Uri.fromFile(File(text)) }.getOrNull()
            else -> null
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(language.t("extract")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Choose where to place the extracted content of $count archive(s).")
                OutlinedTextField(
                    value = destinationInput,
                    onValueChange = { destinationInput = it },
                    enabled = !deferToTaskList,
                    label = { Text("Destination folder") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { deferToTaskList = !deferToTaskList },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = deferToTaskList, onCheckedChange = { deferToTaskList = it })
                    Column(Modifier.weight(1f)) {
                        Text("Add to task list", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (deferToTaskList) "Nothing is extracted now; the task waits in the task list until you start it."
                            else if (resolvedDestination == null) "The typed path is not a folder of the current storage, so the task is added to the task list."
                            else "The archive is extracted as soon as you confirm.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(Modifier.fillMaxWidth().clickable { createSubdirectory = true }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = createSubdirectory, onClick = { createSubdirectory = true })
                    Column(Modifier.weight(1f)) {
                        Text("Extract into a subdirectory", style = MaterialTheme.typography.bodyLarge)
                        Text("A new folder named after the archive is created.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(Modifier.fillMaxWidth().clickable { createSubdirectory = false }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = !createSubdirectory, onClick = { createSubdirectory = false })
                    Column(Modifier.weight(1f)) {
                        Text("Do not create a subdirectory", style = MaterialTheme.typography.bodyLarge)
                        Text("Files are extracted directly into the destination folder.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(resolvedDestination, createSubdirectory, deferToTaskList || resolvedDestination == null) },
                enabled = deferToTaskList || resolvedDestination != null || destinationInput.isBlank()
            ) { Text(language.t("extract")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CompressArchiveDialog(language: AppLanguage, onDismiss: () -> Unit, onConfirm: (String, ArchiveOptions) -> Unit) {
    var name by remember { mutableStateOf("Archive") }
    var format by remember { mutableStateOf(ArchiveFormat.SEVEN_ZIP) }
    var level by remember { mutableStateOf(5f) }
    var method by remember { mutableStateOf(ArchiveMethod.LZMA2) }
    var password by remember { mutableStateOf("") }
    var solid by remember { mutableStateOf(true) }
    var encryptNames by remember { mutableStateOf(false) }
    val methods = when (format) {
        ArchiveFormat.SEVEN_ZIP -> listOf(ArchiveMethod.LZMA2, ArchiveMethod.LZMA, ArchiveMethod.BZIP2, ArchiveMethod.COPY)
        ArchiveFormat.ZIP -> listOf(ArchiveMethod.DEFLATE, ArchiveMethod.BZIP2, ArchiveMethod.COPY)
        else -> listOf(ArchiveMethod.COPY)
    }
    LaunchedEffect(format) { if (method !in methods) method = methods.first() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(language.t("compress")) },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(language.t("archive_name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(language.t("compression_format"), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArchiveFormat.entries.forEach { option ->
                        FilterChip(selected = format == option, onClick = { format = option }, label = { Text(option.extension.uppercase()) })
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(language.t("compression_level"), style = MaterialTheme.typography.labelLarge)
                    Text(level.toInt().toString(), style = MaterialTheme.typography.labelLarge)
                }
                Slider(value = level, onValueChange = { level = it }, valueRange = 0f..9f, steps = 8)
                Text(language.t("compression_method"), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    methods.forEach { option ->
                        FilterChip(selected = method == option, onClick = { method = option }, label = { Text(option.value.uppercase()) })
                    }
                }
                if (format == ArchiveFormat.SEVEN_ZIP || format == ArchiveFormat.ZIP) {
                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text(language.t("password")) }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                }
                if (format == ArchiveFormat.SEVEN_ZIP) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(language.t("solid_archive"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        BugeSwitch(checked = solid, onCheckedChange = { solid = it })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(language.t("encrypt_file_names"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        BugeSwitch(checked = encryptNames, onCheckedChange = { encryptNames = it }, enabled = password.isNotBlank())
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name.trim(), ArchiveOptions(format, level.toInt(), method, password, encryptNames, solid)) }, enabled = name.isNotBlank()) {
                Text(language.t("create"))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(language.t("cancel")) } }
    )
}

@Composable
private fun NameDialog(title: String, hint: String, language: AppLanguage, initialValue: String = "", confirmLabel: String = language.t("create"), allowBlank: Boolean = false, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var value by remember { mutableStateOf(initialValue) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = { OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text(hint) }, singleLine = true) }, confirmButton = { TextButton(onClick = { onConfirm(value.trim()) }, enabled = allowBlank || value.trim().isNotEmpty()) { Text(confirmLabel) } }, dismissButton = { TextButton(onClick = onDismiss) { Text(language.t("cancel")) } })
}

@Composable
private fun ArchivePasswordDialog(language: AppLanguage, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("This archive is password protected", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(password) }, enabled = password.isNotEmpty()) { Text("Open") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(language.t("cancel")) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScriptDialog(
    target: FileEntry,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onRun: (ScriptPrivilege) -> Unit
) {
    var privilege by remember { mutableStateOf(ScriptPrivilege.NORMAL) }
    var menuExpanded by remember { mutableStateOf(false) }
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Terminal, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(24.dp))
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(language.t("run_script"), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            target.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.fillMaxWidth().basicMarquee()
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        target.uri.path ?: target.uri.toString(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp).basicMarquee()
                    )
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.weight(1f)) {
                        TextButton(
                            onClick = { menuExpanded = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                privilegeLabel(language, privilege),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.weight(1f).basicMarquee()
                            )
                            Icon(Icons.Rounded.ArrowDropDown, null, modifier = Modifier.size(20.dp))
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            ScriptPrivilege.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(privilegeLabel(language, option)) },
                                    onClick = { privilege = option; menuExpanded = false }
                                )
                            }
                        }
                    }
                    FilledTonalButton(
                        onClick = { onRun(privilege) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Text(
                            language.t("run"),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.basicMarquee()
                        )
                    }
                    TextButton(
                        onClick = onEdit,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Text(
                            language.t("edit"),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.basicMarquee()
                        )
                    }
                }
            }
        }
    }
}

private fun privilegeLabel(language: AppLanguage, privilege: ScriptPrivilege): String = when (privilege) {
    ScriptPrivilege.NORMAL -> language.t("privilege_normal")
    ScriptPrivilege.SHIZUKU -> language.t("privilege_shizuku")
    ScriptPrivilege.ROOT -> language.t("privilege_root")
}

@Composable
private fun SmbConnectionDialog(
    language: AppLanguage,
    loading: Boolean,
    initial: SmbCredentials? = null,
    error: String? = null,
    onDismiss: () -> Unit,
    onConnect: (String, String, String, String, String, Int) -> Unit
) {
    var host by remember { mutableStateOf(initial?.host ?: "") }
    var share by remember { mutableStateOf(initial?.share ?: "") }
    var user by remember { mutableStateOf(initial?.username ?: "") }
    var password by remember { mutableStateOf(initial?.password ?: "") }
    var domain by remember { mutableStateOf(initial?.domain ?: "") }
    var port by remember { mutableStateOf((initial?.port ?: 445).toString()) }
    val canConnect = host.isNotBlank() && !loading
    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        icon = { Icon(Icons.Rounded.Storage, null) },
        title = { Text(language.t("smb_title")) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text(language.t("smb_host")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = share, onValueChange = { share = it }, label = { Text(language.t("smb_share")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text(language.t("smb_user")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text(language.t("smb_password")) }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = domain, onValueChange = { domain = it }, label = { Text(language.t("smb_domain")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = port, onValueChange = { port = it.filter { c -> c.isDigit() } }, label = { Text(language.t("smb_port")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (!error.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConnect(host.trim(), share.trim(), user, password, domain.trim(), port.toIntOrNull() ?: 445) },
                enabled = canConnect
            ) { Text(if (loading) language.t("smb_testing") else language.t("smb_connect")) }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !loading) { Text(language.t("cancel")) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FileDetailsSheet(file: FileEntry, language: AppLanguage, details: FileInfo?, loading: Boolean, onDismiss: () -> Unit, onOpen: () -> Unit, onOpenTool: () -> Unit, onChecksum: () -> Unit, onShare: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)) {
        Column(Modifier.fillMaxWidth().heightIn(max = 500.dp).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { FileGlyph(iconFor(file), file.isDirectory, 34.dp, entry = file); Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { Text(file.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis); Text(if (file.isDirectory) language.t("folder") else file.mimeType.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
            Spacer(Modifier.height(20.dp))
            if (loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else {
                val info = details
                Text(language.t("basic_information"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                DetailLine(language.t("size"), if (file.isDirectory) "${info?.fileCount ?: file.childCount} ${language.t("files")}, ${info?.folderCount ?: 0} ${language.t("folders")} · ${formatBytes(info?.totalSize ?: 0L)}" else formatBytes(info?.exactSize ?: file.size))
                DetailLine(language.t("modified"), formatDate(info?.modifiedMillis ?: file.lastModified))
                DetailLine(language.t("type"), if (file.isDirectory) language.t("folder") else file.extension.uppercase())
                DetailLine(language.t("mime_type"), info?.mimeType ?: file.mimeType ?: "—")
                DetailLine(language.t("full_path"), info?.fullPath ?: "—")
                DetailLine(language.t("parent"), info?.parentPath ?: "—")
                DetailLine(language.t("uri"), info?.uriText ?: file.uri.toString())
                if (info != null) {
                    Spacer(Modifier.height(14.dp))
                    Text(language.t("advanced_information"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(6.dp))
                    DetailLine(language.t("exact_size"), "${info.exactSize} B")
                    val totalSize = info.totalSize
                    if (totalSize != null) DetailLine(language.t("total_size"), "$totalSize B (${formatBytes(totalSize)})")
                    if (info.fileCount != null) DetailLine(language.t("files"), info.fileCount.toString())
                    if (info.folderCount != null) DetailLine(language.t("subfolders"), info.folderCount.toString())
                    DetailLine(language.t("permissions"), info.permissions ?: "—")
                    DetailLine(language.t("readable"), yesNo(info.readable))
                    DetailLine(language.t("writable"), yesNo(info.writable))
                    DetailLine(language.t("executable"), yesNo(info.executable))
                    DetailLine(language.t("hidden_status"), yesNo(info.hidden))
                    DetailLine(language.t("canonical_path"), info.canonicalPath ?: "—")
                    DetailLine(language.t("scheme"), info.scheme.ifBlank { "—" })
                    if (info.ownerId != null) DetailLine(language.t("owner_id"), info.ownerId.toString())
                    if (info.groupId != null) DetailLine(language.t("group_id"), info.groupId.toString())
                    if (info.inode != null) DetailLine(language.t("inode"), info.inode.toString())
                    if (info.device != null) DetailLine(language.t("device"), info.device.toString())
                    if (info.links != null) DetailLine(language.t("links"), info.links.toString())
                    if (info.blockSize != null) DetailLine(language.t("block_size"), "${info.blockSize} B")
                    if (info.blocks != null) DetailLine(language.t("blocks"), info.blocks.toString())
                    val accessedMillis = info.accessedMillis
                    if (accessedMillis != null) DetailLine(language.t("accessed"), formatDate(accessedMillis))
                    val changedMillis = info.changedMillis
                    if (changedMillis != null) DetailLine(language.t("changed"), formatDate(changedMillis))
                }
            }
            Spacer(Modifier.height(18.dp)); FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!file.isDirectory) {
                    if (file.isApkPackage() || file.isImageFile() || file.isVideoFile() || file.isAudioFile() || file.isZipContainer() || file.isEditableText()) FilledTonalButton(onClick = onOpenTool) { Icon(if (file.isApkPackage() || file.isZipContainer()) Icons.Outlined.Archive else if (file.isImageFile()) Icons.Outlined.Image else if (file.isVideoFile() || file.isAudioFile()) Icons.Rounded.PlayArrow else Icons.Outlined.Description, null); Spacer(Modifier.width(6.dp)); Text(if (file.isApkPackage()) language.t("apk_package") else if (file.isImageFile()) language.t("image_preview") else if (file.isVideoFile() || file.isAudioFile()) "Play" else if (file.isZipContainer()) language.t("archive") else language.t("edit"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(onClick = onOpen) { Icon(Icons.Outlined.FileOpen, null); Spacer(Modifier.width(6.dp)); Text(language.t("open"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(onClick = onShare) { Icon(Icons.Rounded.Share, null); Spacer(Modifier.width(6.dp)); Text(language.t("share"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(onClick = onChecksum) { Icon(Icons.Outlined.Info, null); Spacer(Modifier.width(6.dp)); Text("SHA-256", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                }
                OutlinedButton(onClick = onRename) { Text(language.t("rename"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }; TextButton(onClick = onDelete) { Text(language.t("delete"), color = MaterialTheme.colorScheme.error, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
            }
        }
    }
}

@Composable
private fun ApkInspectorSheet(file: FileEntry, metadata: ApkMetadata?, loading: Boolean, installing: Boolean, installed: Boolean, language: AppLanguage, bundlePackages: List<String>, selectedPackages: Set<String>, onTogglePackage: (String) -> Unit, onInstall: () -> Unit, onOpen: () -> Unit, onDismiss: () -> Unit) {
    var showPermissions by remember { mutableStateOf(false) }
    var showSignature by remember { mutableStateOf(false) }
    var showPackages by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 3.dp,
            modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                FileGlyph(Icons.Outlined.Archive, false, 52.dp, entry = file)
                Spacer(Modifier.height(12.dp))
                Text(
                    metadata?.displayName ?: file.name,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (metadata != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        metadata.packageName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${language.t("version")} ${metadata.versionName} (${metadata.versionCode})",
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center
                    )
                    if (metadata.isInstalled) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "${metadata.installedVersionName ?: "—"} (${metadata.installedVersionCode ?: "—"}) → ${metadata.versionName} (${metadata.versionCode})",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (metadata.isNewerThanInstalled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                        ApkPill("Min: API ${metadata.minSdk}")
                        ApkPill("Target: API ${metadata.targetSdk}")
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        ApkPill("${language.t("size")}: ${formatBytes(file.size)}")
                    }
                    Spacer(Modifier.height(16.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = { showPermissions = true }, shape = CircleShape) { Text(language.t("view_all_permissions")) }
                        OutlinedButton(onClick = { showSignature = true }, shape = CircleShape) { Text(language.t("view_signature")) }
                    }
                } else if (!loading) {
                    Spacer(Modifier.height(12.dp))
                    Text("APK metadata is unavailable", color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
                if (loading) {
                    Spacer(Modifier.height(14.dp))
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                if (installing) {
                    Spacer(Modifier.height(18.dp))
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                } else {
                    Spacer(Modifier.height(18.dp))
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        FilledTonalButton(
                            onClick = { if (installed) onOpen() else onInstall() },
                            enabled = metadata != null && !loading,
                            shape = groupItemShape(0, 2),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                        ) { Text(if (installed) language.t("open") else language.t("install"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                        if (file.extension != "apk") {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                FilledTonalButton(
                                    onClick = { showPackages = true },
                                    enabled = bundlePackages.isNotEmpty(),
                                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomEnd = 4.dp, bottomStart = 24.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                                ) { Text("Select Packages", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                                FilledTonalButton(
                                    onClick = onDismiss,
                                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomEnd = 24.dp, bottomStart = 4.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                                ) { Text(language.t("cancel"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                            }
                        } else {
                            FilledTonalButton(
                                onClick = onDismiss,
                                shape = groupItemShape(1, 2),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                            ) { Text(language.t("cancel"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                        }
                    }
                }
            }
        }
    }
    if (showPackages) {
        val base = bundlePackages.firstOrNull { it.equals("base.apk", ignoreCase = true) }
            ?: bundlePackages.firstOrNull { it.contains("base", ignoreCase = true) }
            ?: bundlePackages.firstOrNull()
        AlertDialog(
            onDismissRequest = { showPackages = false },
            title = { Text("Select Packages") },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    bundlePackages.forEach { name ->
                        val isBase = name == base
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable(enabled = !isBase) { onTogglePackage(name) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = name in selectedPackages,
                                onCheckedChange = { if (!isBase) onTogglePackage(name) },
                                enabled = !isBase
                            )
                            Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPackages = false }) { Text(language.t("done")) } }
        )
    }
    if (showPermissions) {
        PermissionListDialog(title = language.t("requested_permissions"), permissions = metadata?.requestedPermissions.orEmpty(), language = language, onDismiss = { showPermissions = false })
    }
    if (showSignature) {
        SignatureDialog(title = language.t("signing_certificate"), signatures = metadata?.certificateSha256.orEmpty(), language = language, onDismiss = { showSignature = false })
    }
}

@Composable
private fun ApkPill(text: String) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Text(text, style = MaterialTheme.typography.labelMedium, maxLines = 1, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
    }
}

@Composable
private fun PermissionListDialog(title: String, permissions: List<String>, language: AppLanguage, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            if (permissions.isEmpty()) {
                Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(permissions) { permission ->
                        Text(permission, fontFamily = FontFamily.Monospace, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(language.t("done")) } }
    )
}

@Composable
private fun SignatureDialog(title: String, signatures: List<String>, language: AppLanguage, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            if (signatures.isEmpty()) {
                Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    signatures.forEach { signature ->
                        SelectionContainer {
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                Text(signature, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth().padding(12.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(language.t("done")) } }
    )
}

@Composable
private fun CodeEditorScreen(file: FileEntry, content: String, format: String, loading: Boolean, language: AppLanguage, canUndo: Boolean, canRedo: Boolean, selectionStart: Int, selectionEnd: Int, onContentChange: (String, Int, Int) -> Unit, onUndo: () -> Unit, onRedo: () -> Unit, onFormatChange: (String) -> Unit, onSave: () -> Unit, onSaveAs: (String) -> Unit, onExport: (String) -> Unit, onDismiss: () -> Unit) {
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showMore by rememberSaveable { mutableStateOf(false) }
    var showSaveAs by rememberSaveable { mutableStateOf(false) }
    var saveDialogMode by rememberSaveable { mutableStateOf(0) }
    var showFormatDialog by rememberSaveable { mutableStateOf(false) }
    var fontScale by rememberSaveable { mutableStateOf(1f) }
    BackHandler { onDismiss() }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, language.t("close")) }
                    Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(file.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("$format · ${content.count { it == '\n' } + 1} ${language.t("lines")}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onUndo, enabled = canUndo) { Icon(Icons.Rounded.Undo, "Undo") }
                    IconButton(onClick = onRedo, enabled = canRedo) { Icon(Icons.Rounded.Redo, "Redo") }
                    IconButton(onClick = onSave, enabled = !loading) { Icon(Icons.Rounded.Save, language.t("save")) }
                    IconButton(onClick = { showSearch = !showSearch }) { Icon(Icons.Rounded.Search, "Search") }
                    Box {
                        IconButton(onClick = { showMore = true }) { Icon(Icons.Outlined.MoreVert, language.t("more")) }
                        DropdownMenu(expanded = showMore, onDismissRequest = { showMore = false }) {
                            DropdownMenuItem(
                                text = { Text(language.t("save")) },
                                leadingIcon = { Icon(Icons.Rounded.Save, null) },
                                onClick = { showMore = false; onSave() }
                            )
                            DropdownMenuItem(
                                text = { Text("Save as…") },
                                leadingIcon = { Icon(Icons.Rounded.Save, null) },
                                onClick = { showMore = false; saveDialogMode = 0; showSaveAs = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Export to…") },
                                leadingIcon = { Icon(Icons.Rounded.Save, null) },
                                onClick = { showMore = false; saveDialogMode = 1; showSaveAs = true }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Format") },
                                leadingIcon = { Icon(Icons.Rounded.Code, null) },
                                trailingIcon = { Text(format, style = MaterialTheme.typography.labelMedium) },
                                onClick = { showMore = false; showFormatDialog = true }
                            )
                        }
                    }
                }
                if (showSearch) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Search") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        val matches = if (searchQuery.isBlank()) 0 else Regex(Regex.escape(searchQuery), RegexOption.IGNORE_CASE).findAll(content).count()
                        Text(if (searchQuery.isBlank()) "" else "$matches matches", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp))
                        IconButton(onClick = { showSearch = false; searchQuery = "" }) { Icon(Icons.Rounded.Close, null) }
                    }
                }
                if (loading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { androidx.compose.material3.CircularProgressIndicator() }
                } else {
                    val editorStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = (14f * fontScale).sp, lineHeight = (20f * fontScale).sp, color = MaterialTheme.colorScheme.onSurface)
                    val gutterStyle = editorStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val logicalLines = (content.count { it == '\n' } + 1).coerceAtLeast(1)
                    val gutterText = (1..logicalLines).joinToString("\n")
                    val verticalScroll = rememberScrollState()
                    val horizontalScroll = rememberScrollState()
                    val keywordColor = MaterialTheme.colorScheme.primary
                    val stringColor = MaterialTheme.colorScheme.tertiary
                    val numberColor = MaterialTheme.colorScheme.secondary
                    val commentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    val tagColor = MaterialTheme.colorScheme.primary
                    val syntaxColors = EditorSyntaxColors(keywordColor, stringColor, numberColor, commentColor, tagColor)
                    val visualTransformation = remember(format, keywordColor, stringColor, numberColor, commentColor, tagColor) {
                        object : VisualTransformation {
                            override fun filter(text: AnnotatedString): TransformedText {
                                return TransformedText(
                                    highlightEditorText(text.text, format, syntaxColors),
                                    OffsetMapping.Identity
                                )
                            }
                        }
                    }
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val lineDigits = logicalLines.toString().length.coerceAtLeast(1)
                        val gutterWidth = (28.dp + (lineDigits * 8f * fontScale).dp).coerceAtLeast(48.dp)
                        val editorMinWidth = (maxWidth - gutterWidth - 24.dp).coerceAtLeast(120.dp)
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        var pressed = true
                                        while (pressed) {
                                            val event = awaitPointerEvent()
                                            if (event.changes.size > 1) {
                                                val zoom = event.calculateZoom()
                                                if (zoom != 1f) {
                                                    fontScale = (fontScale * zoom).coerceIn(0.7f, 2.5f)
                                                    event.changes.forEach { it.consume() }
                                                }
                                            }
                                            pressed = event.changes.any { it.pressed }
                                        }
                                    }
                                }
                                .verticalScroll(verticalScroll)
                        ) {
                            Text(
                                text = gutterText,
                                modifier = Modifier.width(gutterWidth).padding(horizontal = 8.dp, vertical = 16.dp),
                                textAlign = TextAlign.End,
                                style = gutterStyle
                            )
                            val dividerColor = MaterialTheme.colorScheme.outlineVariant
                            Box(
                                modifier = Modifier.weight(1f)
                                    .drawBehind {
                                        drawLine(
                                            color = dividerColor,
                                            start = Offset(0f, 0f),
                                            end = Offset(0f, size.height),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                    }
                                    .horizontalScroll(horizontalScroll)
                            ) {
                                val maxSelection = content.length
                                val selection = TextRange(
                                    selectionStart.coerceIn(0, maxSelection),
                                    selectionEnd.coerceIn(0, maxSelection)
                                )
                                BasicTextField(
                                    value = TextFieldValue(content, selection),
                                    onValueChange = { value ->
                                        onContentChange(value.text, value.selection.start, value.selection.end)
                                    },
                                    modifier = Modifier.widthIn(min = editorMinWidth).padding(horizontal = 16.dp, vertical = 16.dp),
                                    textStyle = editorStyle,
                                    singleLine = false,
                                    visualTransformation = visualTransformation,
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    decorationBox = { innerTextField ->
                                        Box {
                                            if (content.isEmpty()) Text(language.t("code_editor"), style = editorStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            innerTextField()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    if (showFormatDialog) {
        AlertDialog(
            onDismissRequest = { showFormatDialog = false },
            title = { Text("Format") },
            text = {
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    editorFormats.forEach { option ->
                        AppearanceOptionRow(
                            label = option,
                            selected = format == option,
                            onSelect = { onFormatChange(option) }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFormatDialog = false }) { Text(language.t("done")) } }
        )
    }
    if (showSaveAs) {
        NameDialog(
            title = if (saveDialogMode == 1) "Export to" else "Save as",
            hint = language.t("file_name"),
            language = language,
            initialValue = file.name,
            confirmLabel = if (saveDialogMode == 1) "Export" else language.t("save"),
            onDismiss = { showSaveAs = false }
        ) { name ->
            if (saveDialogMode == 1) onExport(name) else onSaveAs(name)
            showSaveAs = false
        }
    }
}

private val editorFormats = listOf("Text", "Markdown", "HTML", "XML", "JSON", "Kotlin", "Java", "Python", "JavaScript", "TypeScript", "CSS", "SQL", "C/C++")

private data class EditorSyntaxColors(val keyword: Color, val string: Color, val number: Color, val comment: Color, val tag: Color)

private fun detectEditorFormat(file: FileEntry): String = when (file.extension) {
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

private fun highlightEditorText(text: String, format: String, colors: EditorSyntaxColors): AnnotatedString {
    if (format == "Text" || text.isEmpty() || text.length > 250_000) return AnnotatedString(text)
    val builder = AnnotatedString.Builder().apply { append(text) }
    fun style(regex: Regex, color: Color) {
        regex.findAll(text).forEach { match ->
            builder.addStyle(SpanStyle(color = color), match.range.first, match.range.last + 1)
        }
    }
    val keywordSets = when (format) {
        "Kotlin" -> "if|else|when|for|while|do|return|break|continue|try|catch|finally|throw|class|object|interface|fun|val|var|true|false|null|this|super|import|package|public|private|protected|internal|open|abstract|final|override|data|sealed|enum|companion|init|constructor|is|in|as|by|out"
        "Java" -> "if|else|for|while|do|return|break|continue|try|catch|finally|throw|class|interface|enum|public|private|protected|static|final|abstract|void|new|this|super|import|package|extends|implements|true|false|null|int|long|float|double|boolean|char|byte|short"
        "Python" -> "if|elif|else|for|while|def|class|return|break|continue|try|except|finally|raise|import|from|as|in|is|not|and|or|None|True|False|lambda|with|yield|pass|global|nonlocal"
        "JavaScript", "TypeScript" -> "if|else|for|while|do|return|break|continue|try|catch|finally|throw|class|function|const|let|var|new|this|super|import|export|from|default|async|await|true|false|null|undefined|interface|type|enum|extends|implements"
        "C/C++" -> "if|else|for|while|do|return|break|continue|switch|case|default|class|struct|enum|public|private|protected|static|const|void|int|long|float|double|char|bool|auto|new|delete|try|catch|throw|include|define|using|namespace|true|false|nullptr"
        "CSS" -> "important|media|keyframes|import|from|to|and|not|only|supports"
        "SQL" -> "select|from|where|insert|into|values|update|set|delete|create|table|alter|drop|index|join|left|right|inner|outer|on|group|by|order|having|limit|offset|and|or|not|null|as|distinct|union|primary|key|foreign|references"
        else -> ""
    }
    if (keywordSets.isNotEmpty()) style(Regex("\\b(?:$keywordSets)\\b"), colors.keyword)
    if (format == "HTML" || format == "XML") {
        style(Regex("<!--[\\s\\S]*?-->"), colors.comment)
        style(Regex("</?[^>]+>"), colors.tag)
    }
    if (format == "Markdown") {
        style(Regex("(?m)^#{1,6}.*$"), colors.keyword)
        style(Regex("\\*\\*[^*]+\\*\\*"), colors.keyword)
        style(Regex("`[^`]+`"), colors.string)
        style(Regex("\\[[^\\]]+\\]\\([^)]+\\)"), colors.tag)
    }
    if (format != "HTML" && format != "XML" && format != "Markdown") {
        style(Regex("\\b\\d+(?:\\.\\d+)?\\b"), colors.number)
    }
    if (format != "HTML" && format != "XML" && format != "Markdown") {
        style(Regex("\"(?:\\\\.|[^\"\\\\])*\""), colors.string)
        style(Regex("'(?:\\\\.|[^'\\\\])*'"), colors.string)
        style(Regex("//[^\\n]*"), colors.comment)
        style(Regex("/\\*[\\s\\S]*?\\*/"), colors.comment)
    }
    return builder.toAnnotatedString()
}

private fun buildGutterText(layout: TextLayoutResult, content: String): String {
    val builder = StringBuilder()
    var logical = 0
    for (index in 0 until layout.lineCount) {
        val start = layout.getLineStart(index)
        val startsLogicalLine = start == 0 || content.getOrNull(start - 1) == '\n'
        if (startsLogicalLine) logical++
        if (index > 0) builder.append('\n')
        if (startsLogicalLine) builder.append(logical)
    }
    return builder.toString()
}

@Composable
private fun ImageViewerScreen(file: FileEntry, language: AppLanguage, position: Int, count: Int, siblings: List<FileEntry>, direction: Int, onPrevious: () -> Unit, onNext: () -> Unit, onShare: () -> Unit, showFavorite: Boolean, isBookmarked: Boolean, onToggleBookmark: () -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    var scale by remember(file.uri) { mutableStateOf(1f) }
    var offset by remember(file.uri) { mutableStateOf(Offset.Zero) }
    val hasPrevious = position > 0
    val hasNext = position >= 0 && position + 1 < count
    val context = LocalContext.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val targetWidth = with(density) { configuration.screenWidthDp.dp.roundToPx() }
    val targetHeight = with(density) { configuration.screenHeightDp.dp.roundToPx() }
    val imageLoader = remember(context) { ThumbnailLoader.get(context) }
    val entrySlide = remember { Animatable(0f) }
    val swipeScope = rememberCoroutineScope()
    var dragOffsetX by remember(file.uri) { mutableFloatStateOf(0f) }
    var dragDirection by remember(file.uri) { mutableStateOf(0) }
    var suppressEntrySlide by remember { mutableStateOf(false) }
    val adjacentEntry = when {
        dragDirection > 0 -> siblings.getOrNull(position - 1)
        dragDirection < 0 -> siblings.getOrNull(position + 1)
        else -> null
    }?.takeIf { !it.isDirectory && it.isSafeImagePreview() }
    val adjacentRequest = remember(adjacentEntry?.uri, targetWidth, targetHeight) {
        adjacentEntry?.let { entry ->
            ImageRequest.Builder(context)
                .data(entry.uri)
                .size(targetWidth, targetHeight)
                .build()
        }
    }
    LaunchedEffect(siblings, position, targetWidth, targetHeight) {
        listOf(position - 1, position + 1).forEach { index ->
            val entry = siblings.getOrNull(index) ?: return@forEach
            if (entry.isDirectory || !entry.isSafeImagePreview()) return@forEach
            imageLoader.enqueue(
                ImageRequest.Builder(context)
                    .data(entry.uri)
                    .size(targetWidth, targetHeight)
                    .build()
            )
        }
    }
    val imageRequest = remember(file.uri, targetWidth, targetHeight) {
        ImageRequest.Builder(context)
            .data(file.uri)
            .size(targetWidth, targetHeight)
            .build()
    }
    LaunchedEffect(file.uri, direction) {
        if (suppressEntrySlide) {
            suppressEntrySlide = false
            entrySlide.snapTo(0f)
        } else if (direction == 0) {
            entrySlide.snapTo(0f)
        } else {
            entrySlide.snapTo(if (direction > 0) screenWidthPx * 0.32f else -screenWidthPx * 0.32f)
            entrySlide.animateTo(0f, tween(200))
        }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0E0D10)) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier.fillMaxSize().pointerInput(file.uri, position, count, screenWidthPx) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            var zoomed = false
                            var pressed = true
                            while (pressed) {
                                val event = awaitPointerEvent()
                                val zoom = event.calculateZoom()
                                val pan = event.calculatePan()
                                if (event.changes.size > 1 || zoom != 1f) {
                                    zoomed = true
                                    dragOffsetX = 0f
                                    dragDirection = 0
                                    val newScale = (scale * zoom).coerceIn(1f, 5f)
                                    scale = newScale
                                    offset = if (newScale <= 1f) Offset.Zero else offset + pan
                                } else if (scale > 1f) {
                                    offset += pan
                                } else {
                                    val proposed = dragOffsetX + pan.x
                                    dragOffsetX = when {
                                        proposed > 0f && !hasPrevious -> 0f
                                        proposed < 0f && !hasNext -> 0f
                                        else -> proposed.coerceIn(-screenWidthPx, screenWidthPx)
                                    }
                                    dragDirection = when {
                                        dragOffsetX > 4f -> 1
                                        dragOffsetX < -4f -> -1
                                        else -> 0
                                    }
                                }
                                event.changes.forEach { it.consume() }
                                pressed = event.changes.any { it.pressed }
                            }
                            if (!zoomed && scale <= 1f) {
                                val threshold = screenWidthPx * 0.22f
                                when {
                                    dragOffsetX < -threshold && hasNext -> {
                                        val start = dragOffsetX
                                        swipeScope.launch {
                                            Animatable(start).animateTo(-screenWidthPx, tween(180)) { dragOffsetX = value }
                                            suppressEntrySlide = true
                                            onNext()
                                            dragOffsetX = 0f
                                            dragDirection = 0
                                        }
                                    }
                                    dragOffsetX > threshold && hasPrevious -> {
                                        val start = dragOffsetX
                                        swipeScope.launch {
                                            Animatable(start).animateTo(screenWidthPx, tween(180)) { dragOffsetX = value }
                                            suppressEntrySlide = true
                                            onPrevious()
                                            dragOffsetX = 0f
                                            dragDirection = 0
                                        }
                                    }
                                    dragOffsetX != 0f -> {
                                        val start = dragOffsetX
                                        swipeScope.launch {
                                            Animatable(start).animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy)) { dragOffsetX = value }
                                            dragDirection = 0
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) {
                    adjacentRequest?.let { request ->
                        AsyncImage(
                            model = request,
                            imageLoader = imageLoader,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                translationX = dragOffsetX + if (dragDirection > 0) -screenWidthPx else screenWidthPx
                            }
                        )
                    }
                    AsyncImage(
                        model = imageRequest,
                        imageLoader = imageLoader,
                        contentDescription = file.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x + entrySlide.value + dragOffsetX,
                            translationY = offset.y
                        )
                    )
                }
                IconButton(
                    onClick = onPrevious,
                    enabled = hasPrevious,
                    modifier = Modifier.align(Alignment.CenterStart).padding(8.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Previous", tint = if (hasPrevious) Color.White else Color.White.copy(alpha = 0.25f))
                }
                IconButton(
                    onClick = onNext,
                    enabled = hasNext,
                    modifier = Modifier.align(Alignment.CenterEnd).padding(8.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Next", tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.25f))
                }
                Surface(color = Color(0x99000000), shape = RoundedCornerShape(24.dp), modifier = Modifier.align(Alignment.TopCenter).padding(top = 20.dp, start = 16.dp, end = 16.dp).fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, language.t("close"), tint = Color.White) }
                        Text(file.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            scale = when {
                                scale < 1.5f -> 2f
                                scale < 2.5f -> 3f
                                else -> 1f
                            }
                            if (scale == 1f) offset = Offset.Zero
                        }) { Text("${kotlin.math.round(scale).toInt()}×", color = Color.White) }
                        if (showFavorite) IconButton(onClick = onToggleBookmark) { Icon(if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder, language.t(if (isBookmarked) "unfavorite" else "favorite"), tint = Color.White) }
                        IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, language.t("delete"), tint = Color.White) }
                        IconButton(onClick = onShare) { Icon(Icons.Rounded.Share, language.t("share"), tint = Color.White) }
                    }
                }
                Surface(color = Color(0x99000000), shape = RoundedCornerShape(18.dp), modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp)) { Text("${if (count > 1 && position >= 0) "${position + 1}/$count · " else ""}${formatBytes(file.size)} · ${file.extension.uppercase()} · ${(scale * 100).toInt()}%", color = Color.White, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge) }
            }
        }
    }
}

@Composable
private fun WavyProgressSlider(progress: Float, onProgressChange: (Float) -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    val fraction = progress.coerceIn(0f, 1f)
    val activeColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    val trackColor = Color.White.copy(alpha = 0.28f)
    Canvas(
        modifier
            .height(40.dp)
            .fillMaxWidth()
            .pointerInput(enabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (enabled) onProgressChange((down.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (enabled) onProgressChange((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                        change.consume()
                        if (!change.pressed) break
                    }
                }
            }
    ) {
        val width = size.width
        val centerY = size.height / 2f
        val amplitude = 3.dp.toPx()
        val wavelength = 18.dp.toPx().coerceAtLeast(1f)
        val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        fun wavePath(maxX: Float): Path {
            val path = Path()
            if (maxX <= 0f) return path
            val step = 3f
            path.moveTo(0f, centerY)
            var x = 0f
            while (x < maxX) {
                x = (x + step).coerceAtMost(maxX)
                val y = centerY + kotlin.math.sin(x / wavelength * 2f * Math.PI.toFloat()) * amplitude
                path.lineTo(x, y)
            }
            return path
        }
        drawPath(wavePath(width), color = trackColor, style = stroke)
        val thumbX = width * fraction
        if (thumbX > 0f) drawPath(wavePath(thumbX), color = activeColor, style = stroke)
        drawCircle(activeColor, radius = 8.dp.toPx(), center = Offset(thumbX, centerY))
        drawCircle(Color.White, radius = 4.dp.toPx(), center = Offset(thumbX, centerY))
    }
}

@Composable
private fun MediaViewerScreen(file: FileEntry, language: AppLanguage, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val isVideo = file.isVideoFile()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0E0D10)) {
            Box(Modifier.fillMaxSize()) {
                if (isVideo) {
                    var videoView by remember(file.uri) { mutableStateOf<VideoView?>(null) }
                    var videoPlaying by remember(file.uri) { mutableStateOf(false) }
                    var videoPrepared by remember(file.uri) { mutableStateOf(false) }
                    var videoDuration by remember(file.uri) { mutableLongStateOf(0L) }
                    var videoPosition by remember(file.uri) { mutableLongStateOf(0L) }
                    DisposableEffect(file.uri) {
                        onDispose { runCatching { videoView?.stopPlayback() } }
                    }
                    LaunchedEffect(videoPlaying) {
                        while (videoPlaying) {
                            videoPosition = runCatching { videoView?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)
                            delay(250)
                        }
                    }
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                setOnPreparedListener { mp ->
                                    videoDuration = mp.duration.toLong()
                                    videoPrepared = true
                                    mp.isLooping = false
                                    start()
                                    videoPlaying = true
                                }
                                setOnCompletionListener {
                                    videoPlaying = false
                                    videoPosition = videoDuration
                                }
                                setOnErrorListener { _, _, _ ->
                                    videoPlaying = false
                                    true
                                }
                                runCatching {
                                    if (file.uri.scheme == "file") setVideoPath(file.uri.path.orEmpty()) else setVideoURI(file.uri)
                                }
                                videoView = this
                            }
                        },
                        update = { view -> videoView = view }
                    )
                    Surface(
                        color = Color(0x99000000),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = 20.dp).fillMaxWidth()
                    ) {
                        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val view = videoView ?: return@IconButton
                                        if (!videoPrepared) return@IconButton
                                        if (view.isPlaying) {
                                            view.pause()
                                            videoPlaying = false
                                        } else {
                                            view.start()
                                            videoPlaying = true
                                        }
                                    },
                                    enabled = videoPrepared
                                ) {
                                    Icon(if (videoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (videoPlaying) "Pause" else "Play", tint = Color.White, modifier = Modifier.size(32.dp))
                                }
                                Slider(
                                    value = if (videoDuration > 0L) videoPosition.toFloat() / videoDuration.toFloat() else 0f,
                                    onValueChange = { fraction ->
                                        if (videoPrepared && videoDuration > 0L) {
                                            val target = (fraction * videoDuration).toLong()
                                            videoPosition = target
                                            runCatching { videoView?.seekTo(target.toInt()) }
                                        }
                                    },
                                    valueRange = 0f..1f,
                                    enabled = videoPrepared,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("${formatDuration(videoPosition)} / ${formatDuration(videoDuration)}", color = Color.White, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                } else {
                    var player by remember(file.uri) { mutableStateOf<MediaPlayer?>(null) }
                    var playing by remember(file.uri) { mutableStateOf(false) }
                    var prepared by remember(file.uri) { mutableStateOf(false) }
                    var duration by remember(file.uri) { mutableLongStateOf(0L) }
                    var position by remember(file.uri) { mutableLongStateOf(0L) }
                    var failed by remember(file.uri) { mutableStateOf(false) }
                    DisposableEffect(file.uri) {
                        val mediaPlayer = MediaPlayer()
                        player = mediaPlayer
                        runCatching {
                            if (file.uri.scheme == "file") mediaPlayer.setDataSource(file.uri.path.orEmpty()) else mediaPlayer.setDataSource(context, file.uri)
                            mediaPlayer.setOnPreparedListener { mp ->
                                duration = mp.duration.toLong()
                                prepared = true
                                mp.start()
                                playing = true
                            }
                            mediaPlayer.setOnCompletionListener {
                                playing = false
                                position = duration
                            }
                            mediaPlayer.setOnErrorListener { _, _, _ ->
                                failed = true
                                playing = false
                                true
                            }
                            mediaPlayer.prepareAsync()
                        }.onFailure { failed = true }
                        onDispose {
                            runCatching { mediaPlayer.release() }
                            player = null
                        }
                    }
                    LaunchedEffect(playing) {
                        while (playing) {
                            position = runCatching { player?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)
                            delay(250)
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Outlined.AudioFile, null, tint = Color.White, modifier = Modifier.size(84.dp))
                        Spacer(Modifier.height(20.dp))
                        Text(file.name, color = Color.White, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        Text(if (failed) "Cannot play audio" else if (!prepared) "Loading…" else file.extension.uppercase(), color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(24.dp))
                        FilledIconButton(
                            onClick = {
                                val mp = player ?: return@FilledIconButton
                                if (!prepared) return@FilledIconButton
                                if (mp.isPlaying) {
                                    mp.pause()
                                    playing = false
                                } else {
                                    mp.start()
                                    playing = true
                                }
                            },
                            enabled = prepared,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playing) "Pause" else "Play", modifier = Modifier.size(38.dp))
                        }
                        Spacer(Modifier.height(24.dp))
                        WavyProgressSlider(
                            progress = if (duration > 0L) position.toFloat() / duration.toFloat() else 0f,
                            onProgressChange = { fraction ->
                                if (prepared && duration > 0L) {
                                    position = (fraction * duration).toLong()
                                    runCatching { player?.seekTo(position.toInt()) }
                                }
                            },
                            enabled = prepared,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(formatDuration(position), color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium)
                            Text(formatDuration(duration), color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Surface(color = Color(0x99000000), shape = RoundedCornerShape(24.dp), modifier = Modifier.align(Alignment.TopCenter).padding(top = 20.dp, start = 16.dp, end = 16.dp).fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, language.t("close"), tint = Color.White) }
                        Text(file.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private fun formatDuration(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChecksumSheet(file: FileEntry, value: String?, loading: Boolean, language: AppLanguage, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 28.dp)) {
            Text(language.t("checksum"), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp)); Text(file.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(18.dp))
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth()) else SelectionContainer { Text(value ?: "—", fontFamily = FontFamily.Monospace, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary) }
            Spacer(Modifier.height(18.dp)); TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text(language.t("close")) }
        }
    }
}

private fun codeLanguage(file: FileEntry): String = when (file.extension) {
    "kt", "kts" -> "Kotlin"; "java" -> "Java"; "xml" -> "XML"; "json" -> "JSON"; "js", "ts", "tsx", "jsx" -> "JavaScript"; "py" -> "Python"; "html" -> "HTML"; "css" -> "CSS"; "sql" -> "SQL"; else -> "Text"
}

@Composable
private fun DetailLine(label: String, value: String) { Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) { Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(108.dp)); Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f)) } }

private fun iconFor(entry: FileEntry): ImageVector = when {
    entry.isDirectory -> Icons.Outlined.Folder
    entry.mimeType.orEmpty().startsWith("image/") -> Icons.Outlined.Image
    entry.mimeType.orEmpty().startsWith("video/") -> Icons.Outlined.VideoFile
    entry.mimeType.orEmpty().startsWith("audio/") -> Icons.Outlined.AudioFile
    entry.extension in setOf("zip", "rar", "7z", "tar", "gz") -> Icons.Outlined.Archive
    entry.mimeType.orEmpty().contains("pdf") || entry.mimeType.orEmpty().startsWith("text/") || entry.extension in setOf("doc", "docx", "xls", "xlsx", "ppt", "pptx", "md", "json", "csv") -> Icons.Outlined.Description
    else -> Icons.Outlined.FileOpen
}

private fun fileSecondaryText(file: FileEntry, language: AppLanguage): String = if (file.isDirectory) "${directorySummary(file, language)} · ${formatDate(file.lastModified)}" else "${formatBytes(file.size)} · ${formatDate(file.lastModified)}"
private fun directorySummary(file: FileEntry, language: AppLanguage): String = if (SmbUri.isSmb(file.uri) || file.childCount < 0) "—" else "${file.childCount} ${language.t("items")}"
private fun formatBytes(bytes: Long): String { if (bytes <= 0) return "0 B"; val units = arrayOf("B", "KB", "MB", "GB", "TB"); val exponent = (kotlin.math.ln(bytes.toDouble()) / kotlin.math.ln(1024.0)).toInt().coerceIn(0, units.lastIndex); return "%.1f %s".format(bytes / 1024.0.pow(exponent), units[exponent]) }
private fun Double.pow(exponent: Int): Double = java.lang.Math.pow(this, exponent.toDouble())
private fun formatDate(millis: Long): String = if (millis <= 0L) "—" else DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(millis))
