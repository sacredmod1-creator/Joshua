package com.example.exomotion

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.exomotion.data.TunnelConnectionState
import com.example.exomotion.model.AppPage
import com.example.exomotion.model.LibrarySection
import com.example.exomotion.ui.screens.AppUpdateDialog
import com.example.exomotion.ui.screens.CreateOrEditProjectDialog
import com.example.exomotion.ui.screens.EditorScreen
import com.example.exomotion.ui.screens.ExoBottomNavigationBar
import com.example.exomotion.ui.screens.GuidedLessonModal
import com.example.exomotion.ui.screens.HomeFeedScreen
import com.example.exomotion.ui.screens.InfoModalDialog
import com.example.exomotion.ui.screens.LibraryTopBar
import com.example.exomotion.ui.screens.ProfileWorkspaceDialog
import com.example.exomotion.ui.screens.ProjectsScreen
import com.example.exomotion.ui.screens.SettingsSheetDialog
import com.example.exomotion.ui.screens.TemplatesScreen
import com.example.exomotion.ui.screens.TunnelDialog
import com.example.exomotion.ui.screens.TutorialsScreen
import com.example.exomotion.ui.theme.ExoMotionTheme
import com.example.exomotion.ui.theme.LocalExoPalette
import com.example.exomotion.ui.viewmodel.ExoMotionViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: ExoMotionViewModel = viewModel()
            val state by vm.state.collectAsStateWithLifecycle()

            ExoMotionTheme(themeMode = state.prefs.themeMode) {
                ExoMotionApp(vm)
            }
        }
    }
}

@Composable
private fun ExoMotionApp(viewModel: ExoMotionViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalExoPalette.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.addMediaLayerFromUri(uri)
        }
    }

    val importProjectPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importProjectFromUri(uri)
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeStatusMessage()
    }

    BackHandler(enabled = state.page != AppPage.Home) {
        if (state.page == AppPage.Editor) {
            if (viewModel.editorNavigateBack()) {
                viewModel.closeEditor()
            }
        } else {
            viewModel.navigateTo(AppPage.Home)
        }
    }

    Scaffold(
        containerColor = palette.outer,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.outer)
                .padding(innerPadding),
        ) {
            if (state.page == AppPage.Editor && state.activeProject != null) {
                EditorScreen(
                    state = state,
                    viewModel = viewModel,
                    onPickImage = {
                        imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onShareExport = {
                        val json = viewModel.exportActiveProjectJson() ?: return@EditorScreen
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "${state.activeProject?.title ?: "EmoMotion"}.json")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Export Project JSON"))
                    },
                    onOpenTunnel = { viewModel.toggleTunnelDialog(true) },
                    onCloseEditor = { viewModel.closeEditor() },
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 760.dp
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = palette.panel,
                                modifier = Modifier.fillMaxHeight(),
                                header = {
                                    FloatingActionButton(
                                        onClick = { viewModel.toggleCreateProjectDialog(true) },
                                        shape = CircleShape,
                                        containerColor = palette.mint,
                                        contentColor = palette.ink,
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.action_create_project))
                                    }
                                    Spacer(Modifier.height(12.dp))
                                },
                            ) {
                                NavigationRailItem(
                                    selected = state.page == AppPage.Home,
                                    onClick = { viewModel.navigateTo(AppPage.Home) },
                                    icon = { Icon(Icons.Filled.Home, null) },
                                    label = { Text(stringResource(R.string.nav_home)) },
                                )
                                NavigationRailItem(
                                    selected = state.page == AppPage.Tutorials,
                                    onClick = { viewModel.navigateTo(AppPage.Tutorials) },
                                    icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, null) },
                                    label = { Text(stringResource(R.string.nav_tutorials)) },
                                )
                                NavigationRailItem(
                                    selected = state.page == AppPage.Projects,
                                    onClick = { viewModel.navigateTo(AppPage.Projects) },
                                    icon = { Icon(Icons.Filled.Folder, null) },
                                    label = { Text(stringResource(R.string.nav_projects)) },
                                )
                                NavigationRailItem(
                                    selected = state.page == AppPage.Templates,
                                    onClick = { viewModel.navigateTo(AppPage.Templates) },
                                    icon = { Icon(Icons.Filled.GridView, null) },
                                    label = { Text(stringResource(R.string.nav_templates)) },
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            LibraryTopBar(
                                tunnelConnected = state.anyMcpLive,
                                onOpenSettings = { viewModel.toggleSettingsDrawer(true) },
                                onOpenTunnel = { viewModel.toggleTunnelDialog(true) },
                                onOpenProfile = { viewModel.toggleProfileModal(true) },
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .align(Alignment.CenterHorizontally)
                                    .widthIn(max = 960.dp),
                            ) {
                                when (state.page) {
                                    AppPage.Home -> HomeFeedScreen(
                                        state = state,
                                        onOpenTunnel = { viewModel.toggleTunnelDialog(true) },
                                        onOpenSample = { viewModel.openSampleProject(0) },
                                        onOpenLesson = { viewModel.openLesson(it) },
                                        onExploreTutorials = { viewModel.navigateTo(AppPage.Tutorials) },
                                        onViewAllProjects = {
                                            viewModel.setLibrarySection(LibrarySection.Projects)
                                            viewModel.navigateTo(AppPage.Projects)
                                        },
                                        onOpenProject = { viewModel.openProject(it) },
                                        onDuplicateProject = { viewModel.duplicateProject(it) },
                                        onToggleTemplate = { viewModel.toggleProjectTemplate(it) },
                                        onTrashProject = { viewModel.moveSingleToTrash(it) },
                                    )
                                    AppPage.Tutorials -> TutorialsScreen(
                                        state = state,
                                        onOpenLesson = { viewModel.openLesson(it) },
                                    )
                                    AppPage.Projects -> ProjectsScreen(
                                        state = state,
                                        onSearchChange = { viewModel.setSearchQuery(it) },
                                        onSectionChange = { viewModel.setLibrarySection(it) },
                                        onToggleSelectMode = { viewModel.toggleProjectSelectionMode() },
                                        onSelectAll = { viewModel.selectAllVisibleProjects() },
                                        onToggleProjectSelect = { viewModel.toggleProjectSelected(it) },
                                        onRequestTrashSelected = { viewModel.requestTrashSelected() },
                                        onRestoreSelected = { viewModel.restoreSelectedFromTrash() },
                                        onDeleteSelectedPermanently = { viewModel.deleteSelectedPermanently() },
                                        onOpenProject = { viewModel.openProject(it) },
                                        onDuplicateProject = { viewModel.duplicateProject(it) },
                                        onToggleTemplate = { viewModel.toggleProjectTemplate(it) },
                                        onTrashProject = { viewModel.moveSingleToTrash(it) },
                                    )
                                    AppPage.Templates -> TemplatesScreen(
                                        state = state,
                                        onImportFile = { importProjectPicker.launch(arrayOf("application/json", "text/*", "*/*")) },
                                        onOpenProject = { viewModel.openProject(it) },
                                        onDuplicateProject = { viewModel.duplicateProject(it) },
                                        onToggleTemplate = { viewModel.toggleProjectTemplate(it) },
                                        onTrashProject = { viewModel.moveSingleToTrash(it) },
                                    )
                                    AppPage.Editor -> Unit
                                }
                            }
                            if (!useRail) {
                                ExoBottomNavigationBar(
                                    currentPage = state.page,
                                    onNavigate = { viewModel.navigateTo(it) },
                                    onCreateClick = { viewModel.toggleCreateProjectDialog(true) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ---- Global Dialogs & Sheets ----

    if (state.createProjectDialogOpen) {
        CreateOrEditProjectDialog(
            onDismiss = { viewModel.toggleCreateProjectDialog(false) },
            onConfirm = { title, w, h, fps, dur, bg ->
                viewModel.createProject(title, w, h, fps, bg, dur)
            },
        )
    }

    val activeProj = state.activeProject
    if (state.projectSettingsOpen && activeProj != null) {
        CreateOrEditProjectDialog(
            initialTitle = activeProj.title,
            initialWidth = activeProj.width,
            initialHeight = activeProj.height,
            initialFps = activeProj.frameRate.numerator,
            initialDurationSec = activeProj.durationSec,
            initialBackground = activeProj.background,
            isEdit = true,
            onDismiss = { viewModel.toggleProjectSettings(false) },
            onConfirm = { title, w, h, fps, dur, bg ->
                viewModel.updateActiveProjectSettings(title, w, h, fps, dur, bg)
            },
        )
    }

    val lessonIndex = state.activeLessonIndex
    if (lessonIndex != null) {
        GuidedLessonModal(
            lessonIndex = lessonIndex,
            reducedMotion = state.prefs.reducedMotion,
            onSelectLesson = { viewModel.openLesson(it) },
            onOpenSample = { viewModel.openSampleProject(0) },
            onDismiss = { viewModel.openLesson(null) },
        )
    }

    if (state.settingsDrawerOpen) {
        SettingsSheetDialog(
            state = state,
            onThemeChange = { viewModel.setThemeMode(it) },
            onReducedMotionChange = { viewModel.setReducedMotion(it) },
            onSnappingChange = { viewModel.setSnapping(it) },
            onLoopingChange = { viewModel.setLooping(it) },
            onOpenTunnel = { viewModel.toggleTunnelDialog(true) },
            onCheckUpdate = { viewModel.checkForAppUpdate(openDialog = true) },
            onOpenInfo = { title -> viewModel.openInfoModal(title) },
            onDismiss = { viewModel.toggleSettingsDrawer(false) },
        )
    }

    if (state.updateDialogOpen) {
        AppUpdateDialog(
            checking = state.updateChecking,
            updateInfo = state.updateInfo,
            serverUrl = state.prefs.tunnelServerUrl,
            onRetry = { viewModel.checkForAppUpdate(openDialog = true) },
            onDismiss = { viewModel.dismissUpdateDialog() },
        )
    }

    if (state.tunnelDialogOpen) {
        TunnelDialog(
            state = state,
            onConnect = { url, sessionId, token -> viewModel.connectTunnel(url, sessionId, token) },
            onDisconnect = { viewModel.disconnectTunnel() },
            onTestConnection = { url, sessionId, token -> viewModel.testTunnelConnection(url, sessionId, token) },
            onSyncProject = { url, sessionId, token -> viewModel.syncProjectToTunnel(url, sessionId, token) },
            onStartLocalServer = { cfg -> viewModel.startLocalMcpServer(cfg) },
            onStopLocalServer = { viewModel.stopLocalMcpServer() },
            onRegenerateLocalToken = { cfg -> viewModel.regenerateLocalMcpToken(cfg) },
            onDismiss = { viewModel.toggleTunnelDialog(false) },
        )
    }

    if (state.profileModalOpen) {
        ProfileWorkspaceDialog(
            projectCount = state.projects.count { !it.inTrash },
            onOpenProjects = {
                viewModel.toggleProfileModal(false)
                viewModel.setLibrarySection(LibrarySection.Projects)
                viewModel.navigateTo(AppPage.Projects)
            },
            onImportProject = {
                viewModel.toggleProfileModal(false)
                importProjectPicker.launch(arrayOf("application/json", "text/*", "*/*"))
            },
            onOpenSettings = {
                viewModel.toggleProfileModal(false)
                viewModel.toggleSettingsDrawer(true)
            },
            onDismiss = { viewModel.toggleProfileModal(false) },
        )
    }

    val infoTitle = state.infoModalTitle
    if (infoTitle != null) {
        InfoModalDialog(
            title = infoTitle,
            projectCount = state.projects.count { !it.inTrash },
            effectCount = state.effectSpecs.size,
            onDismiss = { viewModel.openInfoModal(null) },
        )
    }

    val trashCount = state.confirmTrashCount
    if (trashCount != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissTrashConfirm() },
            containerColor = palette.panel,
            title = { Text("Move to Trash?", color = palette.text) },
            text = {
                Text(
                    "Move $trashCount selected project(s) to Trash? You can restore them later from the Trash tab.",
                    color = palette.textMuted,
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmMoveSelectedToTrash() }) {
                    Text("Move to Trash", color = palette.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissTrashConfirm() }) {
                    Text("Cancel", color = palette.textMuted)
                }
            },
        )
    }
}
