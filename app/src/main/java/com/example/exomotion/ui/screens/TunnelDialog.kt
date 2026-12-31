package com.example.exomotion.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.exomotion.R
import com.example.exomotion.data.DEFAULT_LOCAL_MCP_PORT
import com.example.exomotion.data.DEFAULT_MCP_SERVER_URL
import com.example.exomotion.data.LocalMcpConfig
import com.example.exomotion.data.LocalMcpServer
import com.example.exomotion.data.LocalMcpServerState
import com.example.exomotion.data.TunnelClient
import com.example.exomotion.data.TunnelConnectionState
import com.example.exomotion.ui.theme.JetBrainsMonoFontFamily
import com.example.exomotion.ui.theme.LocalExoPalette
import com.example.exomotion.ui.viewmodel.ExoMotionUiState
import java.util.UUID

@Composable
fun TunnelDialog(
    state: ExoMotionUiState,
    onConnect: (serverUrl: String, sessionId: String, token: String) -> Unit,
    onDisconnect: () -> Unit,
    onTestConnection: (serverUrl: String, sessionId: String, token: String) -> Unit,
    onSyncProject: (serverUrl: String, sessionId: String, token: String) -> Unit,
    onStartLocalServer: (LocalMcpConfig) -> Unit,
    onStopLocalServer: () -> Unit,
    onRegenerateLocalToken: (LocalMcpConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalExoPalette.current
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Vercel Tunnel, 1 = Local MCP
    var copiedLabel by remember { mutableStateOf<String?>(null) }

    // Vercel Tunnel state
    var serverUrl by remember(state.prefs.tunnelServerUrl) { mutableStateOf(state.prefs.tunnelServerUrl) }
    var sessionId by remember(state.prefs.tunnelSessionId) { mutableStateOf(state.prefs.tunnelSessionId) }
    var token by remember(state.prefs.tunnelToken) { mutableStateOf(state.prefs.tunnelToken) }
    var showToken by remember { mutableStateOf(false) }

    // Local MCP Server state
    var localPortText by remember(state.prefs.localMcpPort) { mutableStateOf(state.prefs.localMcpPort.toString()) }
    var localAllowLan by remember(state.prefs.localMcpAllowLan) { mutableStateOf(state.prefs.localMcpAllowLan) }
    var localRequireToken by remember(state.prefs.localMcpRequireToken) { mutableStateOf(state.prefs.localMcpRequireToken) }
    var showLocalToken by remember { mutableStateOf(false) }

    val activeLocalToken = state.localMcpActiveToken.ifBlank { state.prefs.localMcpToken }
    val parsedPort = localPortText.toIntOrNull()?.coerceIn(1024, 65535) ?: DEFAULT_LOCAL_MCP_PORT
    val currentLocalConfig = LocalMcpConfig(
        port = parsedPort,
        allowLan = localAllowLan,
        requireToken = localRequireToken || localAllowLan,
        token = activeLocalToken,
    )

    val isVercelLive = state.tunnelState == TunnelConnectionState.Connected
    val isVercelConnecting = state.tunnelState == TunnelConnectionState.Connecting
    val isLocalLive = state.localMcpState == LocalMcpServerState.Running

    val headerLive = if (selectedTab == 0) isVercelLive else isLocalLive
    val statusColor = when {
        selectedTab == 0 && isVercelLive -> palette.mint
        selectedTab == 0 && isVercelConnecting -> Color(255, 173, 102)
        selectedTab == 0 && state.tunnelState == TunnelConnectionState.Error -> palette.danger
        selectedTab == 1 && isLocalLive -> palette.mint
        selectedTab == 1 && state.localMcpState == LocalMcpServerState.Error -> palette.danger
        else -> palette.textMuted
    }
    val statusBadge = when {
        selectedTab == 0 && isVercelLive -> "LIVE"
        selectedTab == 0 && isVercelConnecting -> "CONNECTING"
        selectedTab == 0 && state.tunnelState == TunnelConnectionState.Error -> "ERROR"
        selectedTab == 1 && isLocalLive -> "LISTENING"
        selectedTab == 1 && state.localMcpState == LocalMcpServerState.Error -> "ERROR"
        else -> "OFFLINE"
    }
    val statusSubtitle = if (selectedTab == 0) state.tunnelStatusText else state.localMcpStatusText

    fun copyToClipboard(label: String, value: String) {
        val cm = context.getSystemService(ClipboardManager::class.java)
        cm?.setPrimaryClip(ClipData.newPlainText(label, value))
        copiedLabel = label
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.accent,
        unfocusedBorderColor = palette.border,
        focusedTextColor = palette.text,
        unfocusedTextColor = palette.text,
        focusedLabelColor = palette.accent,
        unfocusedLabelColor = palette.textMuted,
        cursorColor = palette.accent,
        focusedContainerColor = palette.inputBg,
        unfocusedContainerColor = palette.inputBg,
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.panel,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 780.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(statusColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = when {
                                selectedTab == 1 -> Icons.Filled.Dns
                                headerLive -> Icons.Filled.CloudDone
                                isVercelConnecting -> Icons.Filled.CloudSync
                                state.tunnelState == TunnelConnectionState.Error -> Icons.Filled.ErrorOutline
                                else -> Icons.Filled.CloudOff
                            },
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (selectedTab == 0) stringResource(R.string.tunnel_title) else "Local MCP Server",
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = statusColor.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = statusBadge,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = statusSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("tunnel_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = palette.textMuted,
                        )
                    }
                }

                // Mode Switcher: Vercel Tunnel | Local MCP
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.inputBg)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ModeTabButton(
                        label = "Vercel Tunnel",
                        selected = selectedTab == 0,
                        live = isVercelLive,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.weight(1f).testTag("mcp_tab_vercel"),
                    )
                    ModeTabButton(
                        label = "Local MCP",
                        selected = selectedTab == 1,
                        live = isLocalLive,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.weight(1f).testTag("mcp_tab_local"),
                    )
                }

                if (selectedTab == 0) {
                    // ---- VERCEL TUNNEL TAB ----
                    val mcpEndpoint = remember(serverUrl, sessionId) {
                        TunnelClient.buildMcpEndpointUrl(serverUrl, sessionId)
                    }
                    val mcpJsonConfig = remember(serverUrl, sessionId, token) {
                        TunnelClient.buildMcpJsonConfig(serverUrl, sessionId, hasToken = token.isNotBlank())
                    }

                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text("Vercel Server URL") },
                        placeholder = { Text(DEFAULT_MCP_SERVER_URL) },
                        singleLine = true,
                        enabled = !isVercelLive,
                        colors = textFieldColors,
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    val normalized = TunnelClient.normalizeBaseUrl(serverUrl)
                                    if (TunnelClient.validateServerUrl(normalized) == null) {
                                        try {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
                                        } catch (_: Exception) {
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NorthEast,
                                    contentDescription = "Open server in browser",
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("tunnel_server_url_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = sessionId,
                            onValueChange = { sessionId = it },
                            label = { Text("Session ID") },
                            singleLine = true,
                            enabled = !isVercelLive,
                            colors = textFieldColors,
                            modifier = Modifier.weight(1f).testTag("tunnel_session_id_input"),
                        )
                        OutlinedButton(
                            onClick = { sessionId = "emo-${UUID.randomUUID().toString().take(6)}" },
                            enabled = !isVercelLive,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.height(52.dp),
                        ) {
                            Icon(Icons.Filled.Refresh, "Generate session ID", tint = palette.textMuted, modifier = Modifier.size(18.dp))
                        }
                    }

                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it },
                        label = { Text("Tunnel Token (optional)") },
                        placeholder = { Text("EMOMOTION_TUNNEL_TOKEN") },
                        singleLine = true,
                        enabled = !isVercelLive,
                        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                        colors = textFieldColors,
                        trailingIcon = {
                            IconButton(onClick = { showToken = !showToken }) {
                                Icon(
                                    imageVector = if (showToken) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showToken) "Hide token" else "Show token",
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("tunnel_token_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                if (isVercelLive || isVercelConnecting) onDisconnect()
                                else onConnect(serverUrl, sessionId, token)
                            },
                            enabled = !state.tunnelBusy || isVercelLive || isVercelConnecting,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isVercelLive) palette.danger else palette.mint,
                                contentColor = if (isVercelLive) Color.White else palette.ink,
                            ),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("tunnel_connect_button"),
                        ) {
                            if (isVercelConnecting) {
                                CircularProgressIndicator(strokeWidth = 2.dp, color = palette.ink, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = if (isVercelLive || isVercelConnecting) stringResource(R.string.tunnel_disconnect) else stringResource(R.string.tunnel_connect),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        OutlinedButton(
                            onClick = { onTestConnection(serverUrl, sessionId, token) },
                            enabled = !state.tunnelBusy,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.height(48.dp).testTag("tunnel_test_button"),
                        ) {
                            Text(stringResource(R.string.tunnel_ping), color = palette.text)
                        }
                    }

                    // Active project sync row
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.activeProject?.title ?: "No editor project open",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = buildString {
                                        if (state.tunnelLastSyncedTitle != null) {
                                            append("Synced \"${state.tunnelLastSyncedTitle}\" (${state.tunnelLastSyncedLayers})")
                                        } else {
                                            append("Not synced yet")
                                        }
                                        append(" · ${state.tunnelCommandsExecuted} cmds")
                                        state.tunnelLatencyMs?.let { append(" · ${it}ms") }
                                        if (state.tunnelStorageMode.isNotBlank()) {
                                            append(" · ${state.tunnelStorageMode}")
                                        }
                                    },
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = if (state.tunnelLastSyncedTitle != null) palette.mint else palette.textMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            TextButton(
                                onClick = { onSyncProject(serverUrl, sessionId, token) },
                                enabled = state.activeProject != null && !state.tunnelBusy,
                                modifier = Modifier.testTag("tunnel_sync_button"),
                            ) {
                                Icon(Icons.Filled.Sync, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.tunnel_push), color = palette.accent)
                            }
                        }
                    }

                    HorizontalDivider(color = palette.border)
                    EndpointSnippetSection(
                        endpointLabel = "MCP Client Endpoint",
                        endpointUrl = mcpEndpoint,
                        configJson = mcpJsonConfig,
                        copiedLabel = copiedLabel,
                        onCopy = { label, value -> copyToClipboard(label, value) },
                    )
                } else {
                    // ---- LOCAL MCP SERVER TAB ----
                    val localEndpoint = remember(parsedPort, localAllowLan, state.localMcpEndpoint) {
                        if (isLocalLive && state.localMcpEndpoint.isNotBlank()) state.localMcpEndpoint
                        else LocalMcpServer.buildEndpointUrl(currentLocalConfig)
                    }
                    val localConfigJson = remember(parsedPort, localAllowLan, localRequireToken) {
                        LocalMcpServer.buildMcpJsonConfig(currentLocalConfig)
                    }

                    Text(
                        text = "Run an embedded HTTP MCP server directly on this device for instant local editing without the cloud.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = localPortText,
                            onValueChange = { next -> localPortText = next.filter { it.isDigit() }.take(5) },
                            label = { Text("Port") },
                            singleLine = true,
                            enabled = !isLocalLive,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = textFieldColors,
                            modifier = Modifier.weight(1f).testTag("local_mcp_port_input"),
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.inputBg,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.weight(1.2f).height(56.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text("Device IP", fontSize = 10.sp, color = palette.textMuted)
                                Text(
                                    text = if (localAllowLan) (LocalMcpServer.getDeviceLanIp() ?: "127.0.0.1") else "127.0.0.1",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    color = palette.text,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Allow LAN access", style = MaterialTheme.typography.bodyMedium, color = palette.text)
                            Text("Bind 0.0.0.0 (auto-enables Bearer token)", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                        Switch(
                            checked = localAllowLan,
                            enabled = !isLocalLive,
                            onCheckedChange = { checked ->
                                localAllowLan = checked
                                if (checked) localRequireToken = true
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = palette.ink, checkedTrackColor = palette.accent),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Require Bearer token", style = MaterialTheme.typography.bodyMedium, color = palette.text, modifier = Modifier.weight(1f))
                        Switch(
                            checked = localRequireToken || localAllowLan,
                            enabled = !isLocalLive && !localAllowLan,
                            onCheckedChange = { localRequireToken = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = palette.ink, checkedTrackColor = palette.accent),
                        )
                    }

                    if (localRequireToken || localAllowLan || activeLocalToken.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.inputBg,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.Key, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        activeLocalToken.isBlank() -> "Generated on start"
                                        showLocalToken -> activeLocalToken
                                        else -> "•".repeat(16)
                                    },
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = palette.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { showLocalToken = !showLocalToken }) {
                                    Icon(
                                        imageVector = if (showLocalToken) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Toggle local token visibility",
                                        tint = palette.textMuted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (activeLocalToken.isNotBlank()) copyToClipboard("Local Token", activeLocalToken)
                                    },
                                    enabled = activeLocalToken.isNotBlank(),
                                ) {
                                    Icon(
                                        imageVector = if (copiedLabel == "Local Token") Icons.Filled.CheckCircle else Icons.Filled.ContentCopy,
                                        contentDescription = "Copy local token",
                                        tint = palette.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onRegenerateLocalToken(currentLocalConfig) },
                                    modifier = Modifier.testTag("local_mcp_regen_token"),
                                ) {
                                    Icon(Icons.Filled.Refresh, "Regenerate token", tint = palette.textMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (isLocalLive) onStopLocalServer() else onStartLocalServer(currentLocalConfig)
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLocalLive) palette.danger else palette.mint,
                            contentColor = if (isLocalLive) Color.White else palette.ink,
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("local_mcp_toggle_button"),
                    ) {
                        Text(
                            text = if (isLocalLive) "Stop Local MCP Server" else "Start Local MCP Server",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    HorizontalDivider(color = palette.border)
                    EndpointSnippetSection(
                        endpointLabel = "Local MCP Endpoint",
                        endpointUrl = localEndpoint,
                        configJson = localConfigJson,
                        copiedLabel = copiedLabel,
                        onCopy = { label, value -> copyToClipboard(label, value) },
                    )
                }

                // Activity Log (shared between Vercel Tunnel & Local MCP)
                if (state.tunnelLogs.isNotEmpty()) {
                    HorizontalDivider(color = palette.border)
                    Text(
                        text = "MCP Activity Log",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.text,
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.inputBg,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            state.tunnelLogs.take(8).forEach { entry ->
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                    Text(
                                        text = entry.timestampLabel,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        color = palette.textDim,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = entry.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (entry.isError) palette.danger else palette.text,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeTabButton(
    label: String,
    selected: Boolean,
    live: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalExoPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (selected) palette.card else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, palette.border) else null,
        modifier = modifier.height(48.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            if (live) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(palette.mint),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) palette.text else palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EndpointSnippetSection(
    endpointLabel: String,
    endpointUrl: String,
    configJson: String,
    copiedLabel: String?,
    onCopy: (label: String, value: String) -> Unit,
) {
    val palette = LocalExoPalette.current
    Text(text = endpointLabel, style = MaterialTheme.typography.titleSmall, color = palette.text)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.inputBg,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = endpointUrl,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = palette.accent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = { onCopy(endpointLabel, endpointUrl) },
                modifier = Modifier.testTag("tunnel_copy_url_button"),
            ) {
                Icon(
                    imageVector = if (copiedLabel == endpointLabel) Icons.Filled.CheckCircle else Icons.Filled.ContentCopy,
                    contentDescription = "Copy endpoint URL",
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.inputBg,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "mcp.json config",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = palette.textMuted,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { onCopy("$endpointLabel config", configJson) },
                    modifier = Modifier.testTag("tunnel_copy_config_button"),
                ) {
                    Text(
                        text = if (copiedLabel == "$endpointLabel config") "Copied" else "Copy",
                        color = palette.accent,
                        fontSize = 12.sp,
                    )
                }
            }
            Text(
                text = configJson,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                lineHeight = 14.sp,
                color = palette.text,
            )
        }
    }
}
