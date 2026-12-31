package com.example.exomotion.ui.viewmodel

import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.exomotion.data.AppUpdateInfo
import com.example.exomotion.data.EffectCatalog
import com.example.exomotion.data.EffectSpec
import com.example.exomotion.data.LocalMcpConfig
import com.example.exomotion.data.LocalMcpServer
import com.example.exomotion.data.LocalMcpServerState
import com.example.exomotion.data.PreferencesRepository
import com.example.exomotion.data.ProjectRepository
import com.example.exomotion.data.TunnelClient
import com.example.exomotion.data.TunnelCommand
import com.example.exomotion.data.TunnelCommandResult
import com.example.exomotion.data.TunnelConnectionState
import com.example.exomotion.data.TunnelLogEntry
import com.example.exomotion.data.UserPreferences
import com.example.exomotion.data.bool
import com.example.exomotion.data.flt
import com.example.exomotion.data.str
import com.example.exomotion.model.AddSubTab
import com.example.exomotion.model.AppPage
import com.example.exomotion.model.DrawTool
import com.example.exomotion.model.EasingPreset
import com.example.exomotion.model.FrameRate
import com.example.exomotion.model.InspectorTab
import com.example.exomotion.model.Layer
import com.example.exomotion.model.LayerEffect
import com.example.exomotion.model.LayerKind
import com.example.exomotion.model.LayerStroke
import com.example.exomotion.model.LibrarySection
import com.example.exomotion.model.MotionCurve
import com.example.exomotion.model.MotionProject
import com.example.exomotion.model.OpacityKeyframe
import com.example.exomotion.model.RgbaColor
import com.example.exomotion.model.ThemeMode
import com.example.exomotion.model.TransformKeyframe
import com.example.exomotion.model.TransformSubTab
import com.example.exomotion.model.newId
import com.example.exomotion.model.sampleAt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class ExoMotionUiState(
    val page: AppPage = AppPage.Home,
    val projects: List<MotionProject> = emptyList(),
    val librarySection: LibrarySection = LibrarySection.Projects,
    val searchQuery: String = "",
    val selectingProjects: Boolean = false,
    val selectedProjectIds: Set<String> = emptySet(),
    val prefs: UserPreferences = UserPreferences(),
    val effectSpecs: List<EffectSpec> = emptyList(),
    // Modals & sheets
    val createProjectDialogOpen: Boolean = false,
    val projectSettingsOpen: Boolean = false,
    val settingsDrawerOpen: Boolean = false,
    val profileModalOpen: Boolean = false,
    val activeLessonIndex: Int? = null,
    val infoModalTitle: String? = null,
    val confirmTrashCount: Int? = null,
    // Editor state
    val activeProject: MotionProject? = null,
    val playheadSec: Float = 0f,
    val playing: Boolean = false,
    val selectedLayerId: String? = null,
    val inspectorOpen: Boolean = false,
    val inspectorTab: InspectorTab = InspectorTab.LayerActions,
    val addSubTab: AddSubTab = AddSubTab.Shape,
    val transformSubTab: TransformSubTab = TransformSubTab.Position,
    val curveEditorOpen: Boolean = false,
    val effectSearch: String = "",
    val effectCategory: String? = null,
    val effectFavoritesOnly: Boolean = false,
    val expandedEffectId: String? = null,
    val drawTool: DrawTool = DrawTool.Brush,
    val brushColor: RgbaColor = RgbaColor.Mint,
    val brushSize: Float = 0.018f,
    val undoStack: List<MotionProject> = emptyList(),
    val redoStack: List<MotionProject> = emptyList(),
    val statusMessage: String? = null,
    // Vercel MCP Server Tunnel state
    val tunnelDialogOpen: Boolean = false,
    val tunnelState: TunnelConnectionState = TunnelConnectionState.Disconnected,
    val tunnelStatusText: String = "Disconnected",
    val tunnelLatencyMs: Long? = null,
    val tunnelToolCount: Int = 12,
    val tunnelAuthRequired: Boolean = false,
    val tunnelBusy: Boolean = false,
    val tunnelCommandsExecuted: Int = 0,
    val tunnelLastSyncedTitle: String? = null,
    val tunnelLastSyncedLayers: Int = 0,
    val tunnelStorageMode: String = "",
    val tunnelLogs: List<TunnelLogEntry> = emptyList(),
    // Embedded Local MCP Server state (original ExoMotion style)
    val localMcpState: LocalMcpServerState = LocalMcpServerState.Stopped,
    val localMcpEndpoint: String = "",
    val localMcpStatusText: String = "Stopped",
    val localMcpActiveToken: String = "",
    // App update state (served from emomotion-rho.vercel.app/api/update)
    val updateChecking: Boolean = false,
    val updateDialogOpen: Boolean = false,
    val updateInfo: AppUpdateInfo? = null,
) {
    val anyMcpLive: Boolean
        get() = tunnelState == TunnelConnectionState.Connected || localMcpState == LocalMcpServerState.Running
    val activeProjects: List<MotionProject>
        get() = projects.filter { !it.inTrash && matchesQuery(it) }

    val trashedProjects: List<MotionProject>
        get() = projects.filter { it.inTrash && matchesQuery(it) }

    val templateProjects: List<MotionProject>
        get() = projects.filter { !it.inTrash && it.isTemplate && matchesQuery(it) }

    val selectedLayer: Layer?
        get() = activeProject?.layers?.firstOrNull { it.id == selectedLayerId }

    private fun matchesQuery(p: MotionProject): Boolean {
        val q = searchQuery.trim()
        return q.isEmpty() || p.title.contains(q, ignoreCase = true)
    }
}

class ExoMotionViewModel(application: Application) : AndroidViewModel(application) {
    private val projectRepo = ProjectRepository(application)
    private val prefsRepo = PreferencesRepository(application)

    private val _state = MutableStateFlow(ExoMotionUiState())
    val state: StateFlow<ExoMotionUiState> = _state.asStateFlow()

    private var playbackJob: Job? = null
    private var tunnelJob: Job? = null
    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.US)

    private val localMcpServer = LocalMcpServer(
        getSnapshot = { currentProjectSnapshot() },
        getStatus = {
            val st = _state.value
            val (vCode, vName) = installedAppVersion()
            buildJsonObject {
                put("localServerRunning", st.localMcpState == LocalMcpServerState.Running)
                put("endpoint", st.localMcpEndpoint)
                put("vercelTunnelConnected", st.tunnelState == TunnelConnectionState.Connected)
                put("activeProjectTitle", st.activeProject?.title ?: "")
                put("layerCount", st.activeProject?.layers?.size ?: 0)
                put("commandsExecuted", st.tunnelCommandsExecuted)
                put("appVersionCode", vCode)
                put("appVersionName", vName)
            }
        },
        onCheckUpdate = {
            val (vCode, vName) = installedAppVersion()
            val info = TunnelClient.checkForAppUpdate(
                serverUrl = _state.value.prefs.tunnelServerUrl,
                currentVersionCode = vCode,
                currentVersionName = vName,
            )
            buildJsonObject {
                put("ok", info.ok)
                put("currentVersionCode", vCode)
                put("currentVersionName", vName)
                put("latestVersionCode", info.latestVersionCode)
                put("latestVersionName", info.latestVersionName)
                put("updateAvailable", info.updateAvailable)
                put("downloadUrl", info.downloadUrl)
                if (info.error != null) put("error", info.error)
            }
        },
        executeTool = { name, args ->
            withContext(Dispatchers.Main.immediate) {
                val res = executeTunnelCommand(
                    TunnelCommand(
                        id = newId("local"),
                        tool = name,
                        args = args,
                        createdAtMs = System.currentTimeMillis(),
                    )
                )
                res.ok to res.message
            }
        },
        onLog = { message, isError ->
            appendTunnelLog(message, isError)
        },
    )

    override fun onCleared() {
        localMcpServer.stop()
        tunnelJob?.cancel()
        playbackJob?.cancel()
        super.onCleared()
    }

    init {
        viewModelScope.launch {
            prefsRepo.preferences.collect { prefs ->
                _state.update { it.copy(prefs = prefs) }
            }
        }
        viewModelScope.launch {
            val loaded = projectRepo.loadAll()
            _state.update { it.copy(projects = loaded) }
        }
        viewModelScope.launch {
            val specs = EffectCatalog.load(getApplication())
            _state.update { it.copy(effectSpecs = specs) }
        }
    }

    // ---- Navigation & Global UI ----

    fun navigateTo(page: AppPage) {
        if (page != AppPage.Editor) stopPlayback()
        _state.update {
            it.copy(
                page = page,
                searchQuery = "",
                selectingProjects = false,
                selectedProjectIds = emptySet(),
            )
        }
    }

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun setLibrarySection(section: LibrarySection) {
        _state.update {
            it.copy(
                librarySection = section,
                selectingProjects = false,
                selectedProjectIds = emptySet(),
            )
        }
    }

    fun toggleCreateProjectDialog(open: Boolean) {
        _state.update { it.copy(createProjectDialogOpen = open) }
    }

    fun toggleProjectSettings(open: Boolean) {
        _state.update { it.copy(projectSettingsOpen = open) }
    }

    fun toggleSettingsDrawer(open: Boolean) {
        _state.update { it.copy(settingsDrawerOpen = open) }
    }

    fun toggleProfileModal(open: Boolean) {
        _state.update { it.copy(profileModalOpen = open) }
    }

    fun openLesson(index: Int?) {
        _state.update { it.copy(activeLessonIndex = index) }
    }

    fun openInfoModal(title: String?) {
        _state.update { it.copy(infoModalTitle = title, settingsDrawerOpen = title == null && it.settingsDrawerOpen) }
    }

    fun toggleTunnelDialog(open: Boolean) {
        _state.update { it.copy(tunnelDialogOpen = open) }
    }

    private fun installedAppVersion(): Pair<Int, String> {
        return try {
            val app = getApplication<Application>()
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                app.packageManager.getPackageInfo(app.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                app.packageManager.getPackageInfo(app.packageName, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                info.versionCode
            }
            code to (info.versionName ?: "1.1.6")
        } catch (_: Exception) {
            20 to "1.1.6"
        }
    }

    fun checkForAppUpdate(openDialog: Boolean = true) {
        viewModelScope.launch {
            val (vCode, vName) = installedAppVersion()
            _state.update {
                it.copy(
                    updateChecking = true,
                    updateDialogOpen = openDialog || it.updateDialogOpen,
                )
            }
            val result = TunnelClient.checkForAppUpdate(
                serverUrl = _state.value.prefs.tunnelServerUrl,
                currentVersionCode = vCode,
                currentVersionName = vName,
            )
            _state.update {
                it.copy(
                    updateChecking = false,
                    updateInfo = result,
                    updateDialogOpen = openDialog || result.updateAvailable || it.updateDialogOpen,
                )
            }
            if (result.ok) {
                val msg = if (result.updateAvailable) {
                    "Update available: v${result.latestVersionName}"
                } else {
                    "You are up to date (v${result.currentVersionName})"
                }
                appendTunnelLog("Update check: $msg")
            } else {
                appendTunnelLog("Update check failed: ${result.error ?: "Server unreachable"}", isError = true)
            }
        }
    }

    fun dismissUpdateDialog() {
        _state.update { it.copy(updateDialogOpen = false) }
    }

    fun startLocalMcpServer(config: LocalMcpConfig) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { localMcpServer.start(config) }
            result.onSuccess { endpoint ->
                val effectiveToken = localMcpServer.activeToken()
                val effectiveConfig = config.copy(
                    token = effectiveToken,
                    requireToken = config.requireToken || (config.allowLan && effectiveToken.isNotEmpty()),
                )
                prefsRepo.saveLocalMcpConfig(effectiveConfig)
                _state.update {
                    it.copy(
                        localMcpState = LocalMcpServerState.Running,
                        localMcpEndpoint = endpoint,
                        localMcpActiveToken = effectiveToken,
                        localMcpStatusText = "Listening on $endpoint",
                    )
                }
                postStatus("Local MCP server started")
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        localMcpState = LocalMcpServerState.Error,
                        localMcpStatusText = err.localizedMessage ?: "Failed to start local server",
                    )
                }
                postStatus("Could not start Local MCP server")
            }
        }
    }

    fun stopLocalMcpServer() {
        localMcpServer.stop()
        _state.update {
            it.copy(
                localMcpState = LocalMcpServerState.Stopped,
                localMcpEndpoint = "",
                localMcpStatusText = "Stopped",
            )
        }
        appendTunnelLog("Local MCP server stopped")
        postStatus("Local MCP server stopped")
    }

    fun regenerateLocalMcpToken(config: LocalMcpConfig) {
        val nextToken = LocalMcpServer.generateToken()
        val updated = config.copy(token = nextToken, requireToken = true)
        viewModelScope.launch {
            prefsRepo.saveLocalMcpConfig(updated)
            _state.update { it.copy(localMcpActiveToken = nextToken) }
            appendTunnelLog("Generated new Local MCP bearer token")
            if (localMcpServer.isRunning) {
                startLocalMcpServer(updated)
            }
        }
    }

    private fun appendTunnelLog(summary: String, isError: Boolean = false) {
        val entry = TunnelLogEntry(
            id = newId("log"),
            timestampLabel = timeFormatter.format(Date()),
            summary = summary,
            isError = isError,
        )
        _state.update { it.copy(tunnelLogs = (listOf(entry) + it.tunnelLogs).take(30)) }
    }

    fun saveTunnelConfig(serverUrl: String, sessionId: String, token: String) {
        val urlErr = TunnelClient.validateServerUrl(serverUrl)
        if (urlErr != null) {
            _state.update { it.copy(tunnelState = TunnelConnectionState.Error, tunnelStatusText = urlErr) }
            appendTunnelLog(urlErr, isError = true)
            return
        }
        val sessionErr = TunnelClient.validateSessionId(sessionId)
        if (sessionErr != null) {
            _state.update { it.copy(tunnelState = TunnelConnectionState.Error, tunnelStatusText = sessionErr) }
            appendTunnelLog(sessionErr, isError = true)
            return
        }
        viewModelScope.launch {
            prefsRepo.saveTunnelConfig(serverUrl, sessionId, token)
            appendTunnelLog("Saved tunnel settings (${TunnelClient.normalizeBaseUrl(serverUrl)})")
            postStatus("MCP tunnel settings saved")
        }
    }

    fun testTunnelConnection(serverUrl: String, sessionId: String, token: String) {
        val urlErr = TunnelClient.validateServerUrl(serverUrl)
        if (urlErr != null) {
            _state.update { it.copy(tunnelState = TunnelConnectionState.Error, tunnelStatusText = urlErr) }
            appendTunnelLog(urlErr, isError = true)
            return
        }
        val sessionErr = TunnelClient.validateSessionId(sessionId)
        if (sessionErr != null) {
            _state.update { it.copy(tunnelState = TunnelConnectionState.Error, tunnelStatusText = sessionErr) }
            appendTunnelLog(sessionErr, isError = true)
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(tunnelBusy = true, tunnelStatusText = "Testing server...") }
            prefsRepo.saveTunnelConfig(serverUrl, sessionId, token)
            val health = TunnelClient.checkHealth(serverUrl, token)
            if (health.ok) {
                val mode = if (health.authRequired) "token required" else "open mode"
                val summary = "Online · ${health.toolCount} MCP tools ($mode) · ${health.latencyMs}ms"
                _state.update {
                    it.copy(
                        tunnelBusy = false,
                        tunnelLatencyMs = health.latencyMs,
                        tunnelToolCount = health.toolCount.coerceAtLeast(1),
                        tunnelAuthRequired = health.authRequired,
                        tunnelStatusText = summary,
                    )
                }
                appendTunnelLog("Health check OK (${health.latencyMs}ms, ${health.toolCount} tools)")
            } else {
                val err = health.error ?: "Server unreachable"
                _state.update {
                    it.copy(
                        tunnelBusy = false,
                        tunnelState = if (it.tunnelState == TunnelConnectionState.Connected) it.tunnelState else TunnelConnectionState.Error,
                        tunnelStatusText = err,
                    )
                }
                appendTunnelLog("Health check failed: $err", isError = true)
            }
        }
    }

    fun connectTunnel(serverUrl: String, sessionId: String, token: String) {
        val urlErr = TunnelClient.validateServerUrl(serverUrl)
        if (urlErr != null) {
            _state.update { it.copy(tunnelState = TunnelConnectionState.Error, tunnelStatusText = urlErr) }
            appendTunnelLog(urlErr, isError = true)
            return
        }
        val sessionErr = TunnelClient.validateSessionId(sessionId)
        if (sessionErr != null) {
            _state.update { it.copy(tunnelState = TunnelConnectionState.Error, tunnelStatusText = sessionErr) }
            appendTunnelLog(sessionErr, isError = true)
            return
        }
        tunnelJob?.cancel()
        val cleanUrl = TunnelClient.normalizeBaseUrl(serverUrl)
        val cleanSession = sessionId.trim()
        val cleanToken = token.trim()

        tunnelJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    tunnelState = TunnelConnectionState.Connecting,
                    tunnelBusy = true,
                    tunnelStatusText = "Connecting to $cleanUrl...",
                )
            }
            prefsRepo.saveTunnelConfig(cleanUrl, cleanSession, cleanToken)
            val health = TunnelClient.checkHealth(cleanUrl, cleanToken)
            if (!health.ok) {
                val err = health.error ?: "Could not reach MCP server"
                _state.update {
                    it.copy(
                        tunnelState = TunnelConnectionState.Error,
                        tunnelBusy = false,
                        tunnelStatusText = err,
                    )
                }
                appendTunnelLog("Connect failed: $err", isError = true)
                return@launch
            }
            if (health.authRequired && cleanToken.isBlank()) {
                val msg = "This server requires a Tunnel Token."
                _state.update {
                    it.copy(
                        tunnelState = TunnelConnectionState.Error,
                        tunnelBusy = false,
                        tunnelAuthRequired = true,
                        tunnelStatusText = msg,
                    )
                }
                appendTunnelLog(msg, isError = true)
                return@launch
            }

            // Initial project sync
            val initialSnapshot = currentProjectSnapshot()
            var syncedTitle: String? = null
            var syncedLayers = 0
            var storageMode = health.storageMode
            if (initialSnapshot != null) {
                val push = TunnelClient.pushProjectState(cleanUrl, cleanSession, cleanToken, initialSnapshot)
                if (!push.ok) {
                    val err = push.error ?: "Initial sync failed"
                    _state.update {
                        it.copy(
                            tunnelState = TunnelConnectionState.Error,
                            tunnelBusy = false,
                            tunnelStatusText = err,
                        )
                    }
                    appendTunnelLog("Initial sync failed: $err", isError = true)
                    return@launch
                }
                syncedTitle = _state.value.activeProject?.title
                syncedLayers = push.layerCount
                if (push.storageMode.isNotBlank()) storageMode = push.storageMode
            }

            _state.update {
                it.copy(
                    tunnelState = TunnelConnectionState.Connected,
                    tunnelBusy = false,
                    tunnelLatencyMs = health.latencyMs,
                    tunnelToolCount = health.toolCount.coerceAtLeast(1),
                    tunnelAuthRequired = health.authRequired,
                    tunnelLastSyncedTitle = syncedTitle,
                    tunnelLastSyncedLayers = syncedLayers,
                    tunnelStorageMode = storageMode,
                    tunnelStatusText = if (syncedTitle != null) {
                        "Live · '$cleanSession' · synced"
                    } else {
                        "Live · '$cleanSession' (no project open)"
                    },
                )
            }
            appendTunnelLog(
                if (syncedTitle != null) {
                    "Connected & synced \"$syncedTitle\" ($syncedLayers layers, session: $cleanSession)"
                } else {
                    "Connected (session: $cleanSession) — open a project to sync snapshot"
                },
            )
            postStatus(if (syncedTitle != null) "MCP tunnel connected & synced" else "MCP tunnel connected")

            var consecutiveFailures = 0
            while (_state.value.tunnelState == TunnelConnectionState.Connected) {
                val snapBeforePoll = currentProjectSnapshot()
                val titleBeforePoll = _state.value.activeProject?.title
                val layerCountBeforePoll = _state.value.activeProject?.layers?.size ?: 0
                val poll = TunnelClient.pollCommands(
                    serverUrl = cleanUrl,
                    sessionId = cleanSession,
                    token = cleanToken,
                    snapshot = snapBeforePoll,
                )
                if (!poll.ok) {
                    consecutiveFailures++
                    val err = poll.error ?: "Poll error"
                    appendTunnelLog("Poll issue ($consecutiveFailures): $err", isError = true)
                    if (consecutiveFailures >= 5) {
                        _state.update {
                            it.copy(
                                tunnelState = TunnelConnectionState.Error,
                                tunnelStatusText = "Lost connection: $err",
                            )
                        }
                        break
                    }
                } else {
                    consecutiveFailures = 0
                    val updatedTitle = if (snapBeforePoll != null && poll.hasProjectSnapshot) {
                        titleBeforePoll
                    } else {
                        _state.value.tunnelLastSyncedTitle
                    }
                    val updatedLayers = if (snapBeforePoll != null && poll.hasProjectSnapshot) {
                        layerCountBeforePoll
                    } else {
                        _state.value.tunnelLastSyncedLayers
                    }
                    _state.update {
                        it.copy(
                            tunnelLatencyMs = poll.latencyMs,
                            tunnelLastSyncedTitle = updatedTitle,
                            tunnelLastSyncedLayers = updatedLayers,
                            tunnelStorageMode = poll.storageMode.ifBlank { it.tunnelStorageMode },
                            tunnelStatusText = if (poll.hasProjectSnapshot) {
                                "Live · '$cleanSession' · ${poll.latencyMs}ms"
                            } else {
                                "Live · '$cleanSession' (no snapshot)"
                            },
                        )
                    }
                    if (poll.commands.isNotEmpty()) {
                        val results = poll.commands.map { cmd -> executeTunnelCommand(cmd) }
                        TunnelClient.ackCommands(cleanUrl, cleanSession, cleanToken, results)
                        currentProjectSnapshot()?.let { snap ->
                            TunnelClient.pushProjectState(cleanUrl, cleanSession, cleanToken, snap)
                        }
                    }
                }
                delay(2200L)
            }
        }
    }

    fun disconnectTunnel() {
        tunnelJob?.cancel()
        tunnelJob = null
        _state.update {
            it.copy(
                tunnelState = TunnelConnectionState.Disconnected,
                tunnelBusy = false,
                tunnelStatusText = "Disconnected",
            )
        }
        appendTunnelLog("Tunnel disconnected")
    }

    fun syncProjectToTunnel(
        serverUrl: String = _state.value.prefs.tunnelServerUrl,
        sessionId: String = _state.value.prefs.tunnelSessionId,
        token: String = _state.value.prefs.tunnelToken,
    ) {
        val urlErr = TunnelClient.validateServerUrl(serverUrl)
        if (urlErr != null) {
            appendTunnelLog("Sync failed: $urlErr", isError = true)
            postStatus(urlErr)
            return
        }
        val sessionErr = TunnelClient.validateSessionId(sessionId)
        if (sessionErr != null) {
            appendTunnelLog("Sync failed: $sessionErr", isError = true)
            postStatus(sessionErr)
            return
        }
        val st = _state.value
        val snapshot = currentProjectSnapshot()
        if (snapshot == null) {
            postStatus("Open a project in the editor first to sync")
            appendTunnelLog("Sync skipped: no active project open", isError = true)
            return
        }
        val cleanUrl = TunnelClient.normalizeBaseUrl(serverUrl)
        val cleanSession = sessionId.trim()
        val cleanToken = token.trim()
        viewModelScope.launch {
            _state.update { it.copy(tunnelBusy = true) }
            prefsRepo.saveTunnelConfig(cleanUrl, cleanSession, cleanToken)
            val result = TunnelClient.pushProjectState(
                serverUrl = cleanUrl,
                sessionId = cleanSession,
                token = cleanToken,
                snapshot = snapshot,
            )
            _state.update {
                it.copy(
                    tunnelBusy = false,
                    tunnelLatencyMs = result.latencyMs,
                    tunnelLastSyncedTitle = if (result.ok && result.hasProjectSnapshot) st.activeProject?.title else it.tunnelLastSyncedTitle,
                    tunnelLastSyncedLayers = if (result.ok && result.hasProjectSnapshot) result.layerCount else it.tunnelLastSyncedLayers,
                    tunnelStorageMode = result.storageMode.ifBlank { it.tunnelStorageMode },
                )
            }
            if (result.ok) {
                appendTunnelLog("Synced \"${st.activeProject?.title}\" (${result.layerCount} layers, session: $cleanSession, ${result.latencyMs}ms)")
                postStatus("Synced project to MCP server")
            } else {
                val err = result.error ?: "Sync failed"
                appendTunnelLog("Sync failed: $err", isError = true)
                postStatus(err)
            }
        }
    }

    private fun currentProjectSnapshot() = TunnelClient.buildProjectSnapshot(
        project = _state.value.activeProject,
        playheadSec = _state.value.playheadSec,
        playing = _state.value.playing,
        selectedLayerId = _state.value.selectedLayerId,
    )

    private fun executeTunnelCommand(cmd: TunnelCommand): TunnelCommandResult {
        val args = cmd.args
        val proj = _state.value.activeProject
        if (proj == null && cmd.tool !in setOf("get_tunnel_status", "get_project_state")) {
            val msg = "No active project open on device"
            appendTunnelLog("${cmd.tool}: $msg", isError = true)
            return TunnelCommandResult(cmd.id, cmd.tool, ok = false, message = msg)
        }

        return try {
            when (cmd.tool) {
                "add_shape_layer" -> {
                    val shape = args.str("shape") ?: "Circle"
                    val customName = args.str("name")
                    val color = args.str("colorHex")?.let { RgbaColor.fromHex(it, RgbaColor.Mint) } ?: RgbaColor.Mint
                    val x = (args.flt("x") ?: 0.5f).coerceIn(0f, 1f)
                    val y = (args.flt("y") ?: 0.5f).coerceIn(0f, 1f)
                    val active = proj!!
                    val scaleX = (args.flt("scaleX") ?: 0.34f).coerceIn(0.02f, 4f)
                    val scaleY = (args.flt("scaleY") ?: (0.34f * active.aspectRatio)).coerceIn(0.02f, 4f)
                    val layer = Layer(
                        id = newId("layer"),
                        name = customName ?: shape,
                        kind = LayerKind.Shape,
                        shape = shape,
                        color = color,
                        startSec = 0f,
                        endSec = active.durationSec,
                        x = x,
                        y = y,
                        scaleX = scaleX,
                        scaleY = scaleY,
                    )
                    insertLayer(layer, InspectorTab.LayerActions)
                    recordCommandSuccess(cmd, "Added shape \"$shape\"")
                }
                "add_text_layer" -> {
                    val text = args.str("text") ?: "EmoMotion"
                    val customName = args.str("name")
                    val color = args.str("colorHex")?.let { RgbaColor.fromHex(it, RgbaColor.White) } ?: RgbaColor.White
                    val textSize = (args.flt("textSize") ?: 48f).coerceIn(12f, 160f)
                    val x = (args.flt("x") ?: 0.5f).coerceIn(0f, 1f)
                    val y = (args.flt("y") ?: 0.5f).coerceIn(0f, 1f)
                    val active = proj!!
                    val layer = Layer(
                        id = newId("layer"),
                        name = customName ?: "Text",
                        kind = LayerKind.Text,
                        text = text,
                        textSize = textSize,
                        color = color,
                        startSec = 0f,
                        endSec = active.durationSec,
                        x = x,
                        y = y,
                        scaleX = 0.6f,
                        scaleY = 0.16f,
                    )
                    insertLayer(layer, InspectorTab.EditShape)
                    recordCommandSuccess(cmd, "Added text \"$text\"")
                }
                "update_layer_transform" -> {
                    val layerId = args.str("layerId") ?: return recordCommandError(cmd, "Missing layerId")
                    val active = proj!!
                    if (active.layers.none { it.id == layerId }) {
                        return recordCommandError(cmd, "Layer not found: $layerId")
                    }
                    mutateProject { project ->
                        project.copy(
                            layers = project.layers.map { l ->
                                if (l.id != layerId) l else l.copy(
                                    x = args.flt("x") ?: l.x,
                                    y = args.flt("y") ?: l.y,
                                    scaleX = args.flt("scaleX")?.coerceIn(0.02f, 4f) ?: l.scaleX,
                                    scaleY = args.flt("scaleY")?.coerceIn(0.02f, 4f) ?: l.scaleY,
                                    rotation = args.flt("rotation") ?: l.rotation,
                                    opacity = args.flt("opacity")?.coerceIn(0f, 1f) ?: l.opacity,
                                    color = args.str("colorHex")?.let { RgbaColor.fromHex(it, l.color) } ?: l.color,
                                )
                            }
                        )
                    }
                    recordCommandSuccess(cmd, "Updated layer $layerId")
                }
                "add_keyframe" -> {
                    val layerId = args.str("layerId") ?: return recordCommandError(cmd, "Missing layerId")
                    val timeSec = args.flt("timeSec") ?: return recordCommandError(cmd, "Missing timeSec")
                    val easingName = args.str("easing")
                    val preset = easingName?.let { name -> EasingPreset.entries.firstOrNull { it.name.equals(name, ignoreCase = true) } }
                    val active = proj!!
                    if (active.layers.none { it.id == layerId }) {
                        return recordCommandError(cmd, "Layer not found: $layerId")
                    }
                    val t = timeSec.coerceIn(0f, active.durationSec)
                    mutateProject { project ->
                        project.copy(
                            layers = project.layers.map { l ->
                                if (l.id != layerId) l else {
                                    val sampled = l.sampleAt(t)
                                    val curve = if (preset != null) MotionCurve(preset) else l.transformCurve
                                    val keys = l.transformKeyframes.filterNot { abs(it.timeSec - t) < 0.02f }.toMutableList()
                                    keys.add(
                                        TransformKeyframe(
                                            timeSec = t,
                                            x = args.flt("x") ?: sampled.x,
                                            y = args.flt("y") ?: sampled.y,
                                            scaleX = args.flt("scaleX")?.coerceIn(0.02f, 4f) ?: sampled.scaleX,
                                            scaleY = args.flt("scaleY")?.coerceIn(0.02f, 4f) ?: sampled.scaleY,
                                            rotation = args.flt("rotation") ?: sampled.rotation,
                                            curve = curve,
                                        )
                                    )
                                    keys.sortBy { it.timeSec }
                                    l.copy(transformKeyframes = keys, transformCurve = curve)
                                }
                            }
                        )
                    }
                    recordCommandSuccess(cmd, "Added keyframe at ${"%.2f".format(t)}s")
                }
                "add_effect" -> {
                    val layerId = args.str("layerId") ?: return recordCommandError(cmd, "Missing layerId")
                    val effectType = args.str("effectType") ?: return recordCommandError(cmd, "Missing effectType")
                    val strength = (args.flt("strength") ?: 1f).coerceIn(0f, 2f)
                    val spec = _state.value.effectSpecs.firstOrNull {
                        it.id.equals(effectType, ignoreCase = true) ||
                            it.name.equals(effectType, ignoreCase = true)
                    }
                    val fx = spec?.instantiate()?.copy(strength = strength) ?: LayerEffect(
                        effectType = effectType.lowercase(),
                        name = effectType.replaceFirstChar { it.uppercase() },
                        strength = strength,
                    )
                    mutateProject { project ->
                        project.copy(
                            layers = project.layers.map { l ->
                                if (l.id == layerId) l.copy(effects = l.effects + fx) else l
                            }
                        )
                    }
                    recordCommandSuccess(cmd, "Added effect \"${fx.name}\"")
                }
                "delete_layer" -> {
                    val layerId = args.str("layerId") ?: return recordCommandError(cmd, "Missing layerId")
                    mutateProject { project ->
                        project.copy(layers = project.layers.filterNot { it.id == layerId })
                    }
                    if (_state.value.selectedLayerId == layerId) {
                        _state.update { it.copy(selectedLayerId = null, inspectorOpen = false) }
                    }
                    recordCommandSuccess(cmd, "Deleted layer $layerId")
                }
                "set_playhead" -> {
                    val seconds = args.flt("seconds") ?: return recordCommandError(cmd, "Missing seconds")
                    seek(seconds)
                    recordCommandSuccess(cmd, "Playhead → ${"%.2f".format(seconds)}s")
                }
                "set_playback" -> {
                    val shouldPlay = args.bool("playing") ?: return recordCommandError(cmd, "Missing playing flag")
                    if (shouldPlay) startPlayback() else stopPlayback()
                    recordCommandSuccess(cmd, if (shouldPlay) "Playback started" else "Playback paused")
                }
                "toggle_marker" -> {
                    val seconds = args.flt("seconds") ?: _state.value.playheadSec
                    seek(seconds)
                    toggleMarkerAtPlayhead()
                    recordCommandSuccess(cmd, "Toggled marker at ${"%.2f".format(seconds)}s")
                }
                else -> recordCommandError(cmd, "Unsupported tool: ${cmd.tool}")
            }
        } catch (e: Exception) {
            recordCommandError(cmd, e.localizedMessage ?: "Execution error")
        }
    }

    private fun recordCommandSuccess(cmd: TunnelCommand, message: String): TunnelCommandResult {
        _state.update { it.copy(tunnelCommandsExecuted = it.tunnelCommandsExecuted + 1) }
        appendTunnelLog("MCP ${cmd.tool}: $message")
        return TunnelCommandResult(cmd.id, cmd.tool, ok = true, message = message)
    }

    private fun recordCommandError(cmd: TunnelCommand, message: String): TunnelCommandResult {
        appendTunnelLog("MCP ${cmd.tool} failed: $message", isError = true)
        return TunnelCommandResult(cmd.id, cmd.tool, ok = false, message = message)
    }

    fun consumeStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    private fun postStatus(message: String) {
        _state.update { it.copy(statusMessage = message) }
    }

    // ---- Preferences ----

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setReducedMotion(value: Boolean) {
        viewModelScope.launch { prefsRepo.setReducedMotion(value) }
    }

    fun setSnapping(value: Boolean) {
        viewModelScope.launch { prefsRepo.setSnapping(value) }
    }

    fun setLooping(value: Boolean) {
        viewModelScope.launch { prefsRepo.setLooping(value) }
    }

    fun setShowGrid(value: Boolean) {
        viewModelScope.launch { prefsRepo.setShowGrid(value) }
    }

    fun toggleFavoriteEffect(effectId: String) {
        viewModelScope.launch { prefsRepo.toggleFavoriteEffect(effectId) }
    }

    // ---- Project Library CRUD ----

    fun createProject(
        title: String,
        width: Int,
        height: Int,
        fps: Int,
        background: RgbaColor,
        durationSec: Float = 8f,
    ) {
        val project = MotionProject(
            id = newId("proj"),
            title = title.trim().ifEmpty { "Untitled Project" },
            width = width.coerceIn(270, 4096),
            height = height.coerceIn(270, 4096),
            frameRate = FrameRate(fps.coerceIn(12, 120), 1),
            durationSec = durationSec.coerceIn(1f, 120f),
            background = background,
        )
        viewModelScope.launch {
            val saved = projectRepo.save(project)
            _state.update {
                it.copy(
                    projects = listOf(saved) + it.projects,
                    createProjectDialogOpen = false,
                )
            }
            openProject(saved)
        }
    }

    fun openSampleProject(index: Int = 0) {
        val sample = projectRepo.createSampleProject(index)
        viewModelScope.launch {
            val saved = projectRepo.save(sample)
            _state.update {
                it.copy(
                    projects = listOf(saved) + it.projects,
                    activeLessonIndex = null,
                )
            }
            openProject(saved)
            postStatus("Opened sample project")
        }
    }

    fun openProject(project: MotionProject) {
        stopPlayback()
        _state.update {
            it.copy(
                page = AppPage.Editor,
                activeProject = project,
                playheadSec = 0f,
                playing = false,
                selectedLayerId = null,
                inspectorOpen = false,
                inspectorTab = InspectorTab.LayerActions,
                curveEditorOpen = false,
                undoStack = emptyList(),
                redoStack = emptyList(),
            )
        }
    }

    fun closeEditor() {
        stopPlayback()
        persistActiveProject()
        _state.update {
            it.copy(
                page = AppPage.Projects,
                inspectorOpen = false,
                curveEditorOpen = false,
                selectedLayerId = null,
            )
        }
    }

    fun duplicateProject(project: MotionProject) {
        val copy = project.copy(
            id = newId("proj"),
            title = "${project.title} copy",
            inTrash = false,
            updatedAtMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            val saved = projectRepo.save(copy)
            _state.update { it.copy(projects = listOf(saved) + it.projects) }
            postStatus("Duplicated \"${project.title}\"")
        }
    }

    fun toggleProjectTemplate(project: MotionProject) {
        val updated = project.copy(isTemplate = !project.isTemplate)
        viewModelScope.launch {
            val saved = projectRepo.save(updated)
            _state.update { st ->
                st.copy(projects = st.projects.map { if (it.id == saved.id) saved else it })
            }
            postStatus(if (saved.isTemplate) "Saved as template" else "Removed from templates")
        }
    }

    fun renameProject(project: MotionProject, newTitle: String) {
        val clean = newTitle.trim().ifEmpty { return }
        val updated = project.copy(title = clean)
        viewModelScope.launch {
            val saved = projectRepo.save(updated)
            _state.update { st ->
                st.copy(
                    projects = st.projects.map { if (it.id == saved.id) saved else it },
                    activeProject = if (st.activeProject?.id == saved.id) saved else st.activeProject,
                )
            }
        }
    }

    fun toggleProjectSelectionMode() {
        _state.update {
            it.copy(
                selectingProjects = !it.selectingProjects,
                selectedProjectIds = emptySet(),
            )
        }
    }

    fun toggleProjectSelected(projectId: String) {
        _state.update { st ->
            val next = st.selectedProjectIds.toMutableSet()
            if (!next.add(projectId)) next.remove(projectId)
            st.copy(selectedProjectIds = next, selectingProjects = true)
        }
    }

    fun selectAllVisibleProjects() {
        _state.update { st ->
            val list = if (st.librarySection == LibrarySection.Projects) st.activeProjects else st.trashedProjects
            st.copy(selectingProjects = true, selectedProjectIds = list.map { it.id }.toSet())
        }
    }

    fun requestTrashSelected() {
        val count = _state.value.selectedProjectIds.size
        if (count > 0) _state.update { it.copy(confirmTrashCount = count) }
    }

    fun dismissTrashConfirm() {
        _state.update { it.copy(confirmTrashCount = null) }
    }

    fun confirmMoveSelectedToTrash() {
        val ids = _state.value.selectedProjectIds
        viewModelScope.launch {
            val updatedList = _state.value.projects.map { p ->
                if (p.id in ids) projectRepo.save(p.copy(inTrash = true)) else p
            }
            _state.update {
                it.copy(
                    projects = updatedList,
                    selectingProjects = false,
                    selectedProjectIds = emptySet(),
                    confirmTrashCount = null,
                    statusMessage = "Moved ${ids.size} project(s) to Trash",
                )
            }
        }
    }

    fun moveSingleToTrash(project: MotionProject) {
        viewModelScope.launch {
            val saved = projectRepo.save(project.copy(inTrash = true))
            _state.update { st ->
                st.copy(
                    projects = st.projects.map { if (it.id == saved.id) saved else it },
                    statusMessage = "Moved \"${project.title}\" to Trash",
                )
            }
        }
    }

    fun restoreSelectedFromTrash() {
        val ids = _state.value.selectedProjectIds
        viewModelScope.launch {
            val updatedList = _state.value.projects.map { p ->
                if (p.id in ids) projectRepo.save(p.copy(inTrash = false)) else p
            }
            _state.update {
                it.copy(
                    projects = updatedList,
                    selectingProjects = false,
                    selectedProjectIds = emptySet(),
                    statusMessage = "Restored ${ids.size} project(s)",
                )
            }
        }
    }

    fun deleteSelectedPermanently() {
        val ids = _state.value.selectedProjectIds
        viewModelScope.launch {
            ids.forEach { projectRepo.deletePermanently(it) }
            _state.update { st ->
                st.copy(
                    projects = st.projects.filterNot { it.id in ids },
                    selectingProjects = false,
                    selectedProjectIds = emptySet(),
                    statusMessage = "Deleted ${ids.size} project(s)",
                )
            }
        }
    }

    fun importProjectFromUri(uri: Uri) {
        viewModelScope.launch {
            projectRepo.importFromUri(uri)
                .onSuccess { imported ->
                    _state.update { it.copy(projects = listOf(imported) + it.projects) }
                    openProject(imported)
                    postStatus("Imported \"${imported.title}\"")
                }
                .onFailure {
                    postStatus("Could not import project file")
                }
        }
    }

    fun exportActiveProjectJson(): String? = _state.value.activeProject?.let { projectRepo.exportJson(it) }

    fun updateActiveProjectSettings(
        title: String,
        width: Int,
        height: Int,
        fps: Int,
        durationSec: Float,
        background: RgbaColor,
    ) {
        mutateProject(recordUndo = true) { p ->
            p.copy(
                title = title.trim().ifEmpty { p.title },
                width = width.coerceIn(270, 4096),
                height = height.coerceIn(270, 4096),
                frameRate = FrameRate(fps.coerceIn(12, 120), 1),
                durationSec = durationSec.coerceIn(1f, 120f),
                background = background,
            )
        }
        _state.update { it.copy(projectSettingsOpen = false) }
    }

    // ---- Editor Core State & Undo/Redo ----

    private fun mutateProject(recordUndo: Boolean = true, transform: (MotionProject) -> MotionProject) {
        val current = _state.value.activeProject ?: return
        val next = transform(current).copy(updatedAtMs = System.currentTimeMillis())
        _state.update { st ->
            val undo = if (recordUndo) (st.undoStack + current).takeLast(40) else st.undoStack
            st.copy(
                activeProject = next,
                undoStack = undo,
                redoStack = if (recordUndo) emptyList() else st.redoStack,
                projects = st.projects.map { if (it.id == next.id) next else it },
            )
        }
        persistActiveProject()
    }

    private fun mutateSelectedLayer(recordUndo: Boolean = true, transform: (Layer) -> Layer) {
        val layerId = _state.value.selectedLayerId ?: return
        mutateProject(recordUndo = recordUndo) { project ->
            project.copy(
                layers = project.layers.map { if (it.id == layerId) transform(it) else it }
            )
        }
    }

    fun snapshotForDrag() {
        val current = _state.value.activeProject ?: return
        _state.update { st ->
            st.copy(
                undoStack = (st.undoStack + current).takeLast(40),
                redoStack = emptyList(),
            )
        }
    }

    fun undo() {
        val st = _state.value
        val previous = st.undoStack.lastOrNull() ?: return
        val current = st.activeProject ?: return
        _state.update {
            it.copy(
                activeProject = previous,
                undoStack = it.undoStack.dropLast(1),
                redoStack = (it.redoStack + current).takeLast(40),
                projects = it.projects.map { p -> if (p.id == previous.id) previous else p },
            )
        }
        persistActiveProject()
    }

    fun redo() {
        val st = _state.value
        val next = st.redoStack.lastOrNull() ?: return
        val current = st.activeProject ?: return
        _state.update {
            it.copy(
                activeProject = next,
                redoStack = it.redoStack.dropLast(1),
                undoStack = (it.undoStack + current).takeLast(40),
                projects = it.projects.map { p -> if (p.id == next.id) next else p },
            )
        }
        persistActiveProject()
    }

    private fun persistActiveProject() {
        val project = _state.value.activeProject ?: return
        viewModelScope.launch {
            projectRepo.save(project)
        }
    }

    // ---- Playback & Markers ----

    fun seek(seconds: Float) {
        val dur = _state.value.activeProject?.durationSec ?: 4f
        _state.update { it.copy(playheadSec = seconds.coerceIn(0f, dur)) }
    }

    fun togglePlayback() {
        if (_state.value.playing) stopPlayback() else startPlayback()
    }

    private fun startPlayback() {
        playbackJob?.cancel()
        val proj = _state.value.activeProject ?: return
        if (_state.value.playheadSec >= proj.durationSec - 0.01f) {
            _state.update { it.copy(playheadSec = 0f) }
        }
        _state.update { it.copy(playing = true) }
        playbackJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (_state.value.playing) {
                delay(16L)
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.1f)
                lastNs = nowNs
                val st = _state.value
                val duration = st.activeProject?.durationSec ?: 4f
                val next = st.playheadSec + dt
                if (next >= duration) {
                    if (st.prefs.looping) {
                        _state.update { it.copy(playheadSec = 0f) }
                    } else {
                        _state.update { it.copy(playheadSec = duration, playing = false) }
                        break
                    }
                } else {
                    _state.update { it.copy(playheadSec = next) }
                }
            }
        }
    }

    fun stopPlayback() {
        playbackJob?.cancel()
        playbackJob = null
        _state.update { it.copy(playing = false) }
    }

    fun toggleMarkerAtPlayhead() {
        val t = _state.value.playheadSec
        mutateProject { project ->
            val existing = project.markers.indexOfFirst { abs(it - t) < 0.06f }
            val nextMarkers = if (existing >= 0) {
                project.markers.toMutableList().apply { removeAt(existing) }
            } else {
                (project.markers + t).sorted()
            }
            project.copy(markers = nextMarkers)
        }
    }

    fun jumpMarker(forward: Boolean) {
        val st = _state.value
        val proj = st.activeProject ?: return
        val markers = proj.markers.sorted()
        val target = if (forward) {
            markers.firstOrNull { it > st.playheadSec + 0.04f } ?: proj.durationSec
        } else {
            markers.lastOrNull { it < st.playheadSec - 0.04f } ?: 0f
        }
        seek(target)
    }

    // ---- Inspector Navigation ----

    fun selectLayer(layerId: String?, openInspector: Boolean = true) {
        _state.update {
            it.copy(
                selectedLayerId = layerId,
                inspectorOpen = if (layerId == null) false else openInspector,
                inspectorTab = if (layerId != null) InspectorTab.LayerActions else it.inspectorTab,
                curveEditorOpen = false,
            )
        }
    }

    fun openAddLayerSheet() {
        _state.update {
            it.copy(
                inspectorOpen = true,
                inspectorTab = InspectorTab.Add,
                curveEditorOpen = false,
            )
        }
    }

    fun setInspectorTab(tab: InspectorTab) {
        _state.update { it.copy(inspectorTab = tab, curveEditorOpen = false) }
    }

    fun setAddSubTab(tab: AddSubTab) {
        _state.update { it.copy(addSubTab = tab) }
    }

    fun setTransformSubTab(tab: TransformSubTab) {
        _state.update { it.copy(transformSubTab = tab) }
    }

    fun toggleCurveEditor(open: Boolean) {
        _state.update { it.copy(curveEditorOpen = open) }
    }

    fun editorNavigateBack(): Boolean {
        val st = _state.value
        return when {
            st.curveEditorOpen -> {
                _state.update { it.copy(curveEditorOpen = false) }
                false
            }
            st.inspectorOpen && st.inspectorTab == InspectorTab.Browser -> {
                _state.update { it.copy(inspectorTab = InspectorTab.Effects) }
                false
            }
            st.inspectorOpen && st.inspectorTab != InspectorTab.LayerActions && st.inspectorTab != InspectorTab.Add -> {
                _state.update { it.copy(inspectorTab = InspectorTab.LayerActions) }
                false
            }
            st.inspectorOpen -> {
                _state.update { it.copy(inspectorOpen = false, selectedLayerId = null) }
                false
            }
            else -> true
        }
    }

    // ---- Layer CRUD ----

    fun addShapeLayer(shapeName: String) {
        val proj = _state.value.activeProject ?: return
        val start = _state.value.playheadSec.coerceIn(0f, (proj.durationSec - 0.5f).coerceAtLeast(0f))
        val layer = Layer(
            id = newId("layer"),
            name = shapeName,
            kind = LayerKind.Shape,
            shape = shapeName,
            color = RgbaColor.Mint,
            startSec = start,
            endSec = proj.durationSec,
            x = 0.5f,
            y = 0.5f,
            scaleX = 0.34f,
            scaleY = 0.34f * proj.aspectRatio,
        )
        insertLayer(layer, InspectorTab.LayerActions)
    }

    fun addTextLayer(text: String = "New Title") {
        val proj = _state.value.activeProject ?: return
        val layer = Layer(
            id = newId("layer"),
            name = "Text",
            kind = LayerKind.Text,
            text = text,
            color = RgbaColor.White,
            startSec = _state.value.playheadSec,
            endSec = proj.durationSec,
            x = 0.5f,
            y = 0.5f,
            scaleX = 0.6f,
            scaleY = 0.16f,
        )
        insertLayer(layer, InspectorTab.EditShape)
    }

    fun addObjectLayer(kind: LayerKind) {
        val proj = _state.value.activeProject ?: return
        val layer = Layer(
            id = newId("layer"),
            name = kind.label,
            kind = kind,
            color = when (kind) {
                LayerKind.Camera -> RgbaColor(224, 70, 114, 255)
                LayerKind.Null -> RgbaColor(100, 116, 139, 255)
                else -> RgbaColor(14, 165, 164, 255)
            },
            startSec = 0f,
            endSec = proj.durationSec,
            x = 0.5f,
            y = 0.5f,
            scaleX = 0.25f,
            scaleY = 0.25f,
        )
        insertLayer(layer, InspectorTab.LayerActions)
    }

    fun addDrawingLayer() {
        val proj = _state.value.activeProject ?: return
        val layer = Layer(
            id = newId("layer"),
            name = "Drawing",
            kind = LayerKind.Drawing,
            color = _state.value.brushColor,
            startSec = 0f,
            endSec = proj.durationSec,
            x = 0.5f,
            y = 0.5f,
            scaleX = 1f,
            scaleY = 1f,
        )
        insertLayer(layer, InspectorTab.Drawing)
    }

    fun addMediaLayerFromUri(uri: Uri) {
        val proj = _state.value.activeProject ?: return
        viewModelScope.launch {
            val localUri = projectRepo.copyMediaToLocal(uri) ?: uri.toString()
            val layer = Layer(
                id = newId("layer"),
                name = "Image",
                kind = LayerKind.Media,
                mediaUri = localUri,
                startSec = _state.value.playheadSec,
                endSec = proj.durationSec,
                x = 0.5f,
                y = 0.5f,
                scaleX = 0.65f,
                scaleY = 0.65f,
            )
            insertLayer(layer, InspectorTab.LayerActions)
        }
    }

    private fun insertLayer(layer: Layer, openTab: InspectorTab) {
        mutateProject { project ->
            project.copy(layers = listOf(layer) + project.layers)
        }
        _state.update {
            it.copy(
                selectedLayerId = layer.id,
                inspectorOpen = true,
                inspectorTab = openTab,
            )
        }
    }

    fun duplicateSelectedLayer() {
        val id = _state.value.selectedLayerId ?: return
        mutateProject { project ->
            val idx = project.layers.indexOfFirst { it.id == id }
            if (idx < 0) return@mutateProject project
            val orig = project.layers[idx]
            val copy = orig.copy(
                id = newId("layer"),
                name = "${orig.name} copy",
                x = (orig.x + 0.04f).coerceAtMost(0.95f),
                y = (orig.y + 0.04f).coerceAtMost(0.95f),
            )
            val list = project.layers.toMutableList().apply { add(idx, copy) }
            project.copy(layers = list)
        }
    }

    fun deleteSelectedLayer() {
        val id = _state.value.selectedLayerId ?: return
        mutateProject { project ->
            project.copy(layers = project.layers.filterNot { it.id == id })
        }
        _state.update { it.copy(selectedLayerId = null, inspectorOpen = false) }
    }

    fun toggleLayerVisibility(layerId: String) {
        mutateProject { project ->
            project.copy(
                layers = project.layers.map { if (it.id == layerId) it.copy(visible = !it.visible) else it }
            )
        }
    }

    fun moveLayerOrder(layerId: String, moveUp: Boolean) {
        mutateProject { project ->
            val idx = project.layers.indexOfFirst { it.id == layerId }
            val target = if (moveUp) idx - 1 else idx + 1
            if (idx < 0 || target !in project.layers.indices) return@mutateProject project
            val list = project.layers.toMutableList()
            val item = list.removeAt(idx)
            list.add(target, item)
            project.copy(layers = list)
        }
    }

    fun updateLayerTiming(layerId: String, startSec: Float, endSec: Float, recordUndo: Boolean = false) {
        val dur = _state.value.activeProject?.durationSec ?: 4f
        mutateProject(recordUndo = recordUndo) { project ->
            project.copy(
                layers = project.layers.map { l ->
                    if (l.id == layerId) {
                        val s = startSec.coerceIn(0f, dur - 0.15f)
                        val e = endSec.coerceIn(s + 0.15f, dur)
                        l.copy(startSec = s, endSec = e)
                    } else l
                }
            )
        }
    }

    // ---- Transform & Keyframes ----

    fun updateSelectedTransform(
        recordUndo: Boolean = false,
        x: Float? = null,
        y: Float? = null,
        z: Float? = null,
        scaleX: Float? = null,
        scaleY: Float? = null,
        rotation: Float? = null,
        skewX: Float? = null,
        skewY: Float? = null,
    ) {
        val st = _state.value
        val fps = st.activeProject?.frameRate?.fps ?: 30f
        val t = st.playheadSec
        val tol = 0.5f / fps
        mutateSelectedLayer(recordUndo = recordUndo) { layer ->
            val sampled = layer.sampleAt(t)
            val nx = x ?: sampled.x
            val ny = y ?: sampled.y
            val nz = z ?: sampled.z
            val nsx = (scaleX ?: sampled.scaleX).coerceIn(0.02f, 4f)
            val nsy = (scaleY ?: sampled.scaleY).coerceIn(0.02f, 4f)
            val nrot = rotation ?: sampled.rotation
            val nskx = (skewX ?: sampled.skewX).coerceIn(-75f, 75f)
            val nsky = (skewY ?: sampled.skewY).coerceIn(-75f, 75f)

            if (layer.transformKeyframes.isEmpty()) {
                layer.copy(
                    x = nx, y = ny, z = nz,
                    scaleX = nsx, scaleY = nsy,
                    rotation = nrot, skewX = nskx, skewY = nsky,
                )
            } else {
                val keys = layer.transformKeyframes.toMutableList()
                val idx = keys.indexOfFirst { abs(it.timeSec - t) <= tol }
                if (idx >= 0) {
                    val old = keys[idx]
                    keys[idx] = old.copy(
                        x = nx, y = ny, z = nz,
                        scaleX = nsx, scaleY = nsy,
                        rotation = nrot, skewX = nskx, skewY = nsky,
                    )
                } else {
                    keys.add(
                        TransformKeyframe(
                            timeSec = t,
                            x = nx, y = ny, z = nz,
                            scaleX = nsx, scaleY = nsy,
                            rotation = nrot, skewX = nskx, skewY = nsky,
                            curve = layer.transformCurve,
                        )
                    )
                    keys.sortBy { it.timeSec }
                }
                layer.copy(transformKeyframes = keys)
            }
        }
    }

    fun toggleTransformKeyframe() {
        val st = _state.value
        val fps = st.activeProject?.frameRate?.fps ?: 30f
        val t = st.playheadSec
        val tol = 0.5f / fps
        mutateSelectedLayer { layer ->
            val keys = layer.transformKeyframes.toMutableList()
            val idx = keys.indexOfFirst { abs(it.timeSec - t) <= tol }
            if (idx >= 0) {
                keys.removeAt(idx)
            } else {
                val s = layer.sampleAt(t)
                keys.add(
                    TransformKeyframe(
                        timeSec = t,
                        x = s.x, y = s.y, z = s.z,
                        scaleX = s.scaleX, scaleY = s.scaleY,
                        rotation = s.rotation, skewX = s.skewX, skewY = s.skewY,
                        curve = layer.transformCurve,
                    )
                )
                keys.sortBy { it.timeSec }
            }
            layer.copy(transformKeyframes = keys)
        }
    }

    fun setTransformCurve(curve: MotionCurve) {
        val t = _state.value.playheadSec
        mutateSelectedLayer { layer ->
            if (layer.transformKeyframes.isEmpty()) {
                layer.copy(transformCurve = curve)
            } else {
                val sorted = layer.transformKeyframes.sortedBy { it.timeSec }
                val segIdx = sorted.indexOfLast { it.timeSec <= t + 0.01f }.coerceAtLeast(0)
                val updatedKeys = sorted.mapIndexed { i, k ->
                    if (i == segIdx) k.copy(curve = curve) else k
                }
                layer.copy(transformCurve = curve, transformKeyframes = updatedKeys)
            }
        }
    }

    fun toggleOpacityKeyframe() {
        val st = _state.value
        val fps = st.activeProject?.frameRate?.fps ?: 30f
        val t = st.playheadSec
        val tol = 0.5f / fps
        mutateSelectedLayer { layer ->
            val keys = layer.opacityKeyframes.toMutableList()
            val idx = keys.indexOfFirst { abs(it.timeSec - t) <= tol }
            if (idx >= 0) {
                keys.removeAt(idx)
            } else {
                keys.add(OpacityKeyframe(t, layer.sampleAt(t).opacity))
                keys.sortBy { it.timeSec }
            }
            layer.copy(opacityKeyframes = keys)
        }
    }

    fun updateLayer(recordUndo: Boolean = true, transform: (Layer) -> Layer) {
        mutateSelectedLayer(recordUndo = recordUndo, transform = transform)
    }

    fun updateSelectedOpacity(opacity: Float) {
        val st = _state.value
        val fps = st.activeProject?.frameRate?.fps ?: 30f
        val t = st.playheadSec
        val tol = 0.5f / fps
        val clamped = opacity.coerceIn(0f, 1f)
        mutateSelectedLayer(recordUndo = false) { layer ->
            if (layer.opacityKeyframes.isEmpty()) {
                layer.copy(opacity = clamped)
            } else {
                val keys = layer.opacityKeyframes.toMutableList()
                val idx = keys.indexOfFirst { abs(it.timeSec - t) <= tol }
                if (idx >= 0) keys[idx] = keys[idx].copy(opacity = clamped)
                else {
                    keys.add(OpacityKeyframe(t, clamped))
                    keys.sortBy { it.timeSec }
                }
                layer.copy(opacity = clamped, opacityKeyframes = keys)
            }
        }
    }

    // ---- Drawing ----

    fun setDrawTool(tool: DrawTool) { _state.update { it.copy(drawTool = tool) } }
    fun setBrushColor(color: RgbaColor) { _state.update { it.copy(brushColor = color) } }
    fun setBrushSize(size: Float) { _state.update { it.copy(brushSize = size.coerceIn(0.004f, 0.08f)) } }

    fun addStrokeToSelectedLayer(stroke: LayerStroke) {
        mutateSelectedLayer { layer -> layer.copy(strokes = layer.strokes + stroke) }
    }

    fun clearDrawingStrokes() {
        mutateSelectedLayer { layer -> layer.copy(strokes = emptyList()) }
    }

    // ---- Effects Browser & Stack ----

    fun setEffectSearch(q: String) { _state.update { it.copy(effectSearch = q) } }
    fun setEffectCategory(cat: String?) { _state.update { it.copy(effectCategory = cat) } }
    fun toggleEffectFavoritesOnly() { _state.update { it.copy(effectFavoritesOnly = !it.effectFavoritesOnly) } }
    fun setExpandedEffect(id: String?) { _state.update { it.copy(expandedEffectId = if (it.expandedEffectId == id) null else id) } }

    fun addEffectToSelectedLayer(spec: EffectSpec) {
        val fx = spec.instantiate()
        mutateSelectedLayer { layer ->
            layer.copy(effects = layer.effects + fx)
        }
        _state.update {
            it.copy(
                inspectorTab = InspectorTab.Effects,
                expandedEffectId = fx.id,
            )
        }
    }

    fun removeEffect(effectId: String) {
        mutateSelectedLayer { layer ->
            layer.copy(effects = layer.effects.filterNot { it.id == effectId })
        }
    }

    fun toggleEffectEnabled(effectId: String) {
        mutateSelectedLayer { layer ->
            layer.copy(
                effects = layer.effects.map { if (it.id == effectId) it.copy(enabled = !it.enabled) else it }
            )
        }
    }

    fun updateEffect(effectId: String, recordUndo: Boolean = false, transform: (LayerEffect) -> LayerEffect) {
        mutateSelectedLayer(recordUndo = recordUndo) { layer ->
            layer.copy(
                effects = layer.effects.map { if (it.id == effectId) transform(it) else it }
            )
        }
    }
}
