package com.example.exomotion.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.exomotion.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "exomotion_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.Dark,
    val reducedMotion: Boolean = false,
    val snapping: Boolean = true,
    val looping: Boolean = true,
    val showGrid: Boolean = false,
    val favoriteEffects: Set<String> = emptySet(),
    val tunnelServerUrl: String = DEFAULT_MCP_SERVER_URL,
    val tunnelSessionId: String = DEFAULT_TUNNEL_SESSION_ID,
    val tunnelToken: String = "",
    val localMcpPort: Int = DEFAULT_LOCAL_MCP_PORT,
    val localMcpAllowLan: Boolean = false,
    val localMcpRequireToken: Boolean = false,
    val localMcpToken: String = "",
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val SNAPPING = booleanPreferencesKey("snapping")
        val LOOPING = booleanPreferencesKey("looping")
        val SHOW_GRID = booleanPreferencesKey("show_grid")
        val FAVORITE_EFFECTS = stringSetPreferencesKey("favorite_effects")
        val TUNNEL_SERVER_URL = stringPreferencesKey("tunnel_server_url")
        val TUNNEL_SESSION_ID = stringPreferencesKey("tunnel_session_id")
        val TUNNEL_TOKEN = stringPreferencesKey("tunnel_token")
        val LOCAL_MCP_PORT = androidx.datastore.preferences.core.intPreferencesKey("local_mcp_port")
        val LOCAL_MCP_ALLOW_LAN = booleanPreferencesKey("local_mcp_allow_lan")
        val LOCAL_MCP_REQUIRE_TOKEN = booleanPreferencesKey("local_mcp_require_token")
        val LOCAL_MCP_TOKEN = stringPreferencesKey("local_mcp_token")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { name ->
            ThemeMode.entries.firstOrNull { it.name == name }
        } ?: ThemeMode.Dark
        UserPreferences(
            themeMode = theme,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            snapping = prefs[Keys.SNAPPING] ?: true,
            looping = prefs[Keys.LOOPING] ?: true,
            showGrid = prefs[Keys.SHOW_GRID] ?: false,
            favoriteEffects = prefs[Keys.FAVORITE_EFFECTS] ?: emptySet(),
            tunnelServerUrl = prefs[Keys.TUNNEL_SERVER_URL]?.ifBlank { DEFAULT_MCP_SERVER_URL } ?: DEFAULT_MCP_SERVER_URL,
            tunnelSessionId = prefs[Keys.TUNNEL_SESSION_ID]?.ifBlank { DEFAULT_TUNNEL_SESSION_ID } ?: DEFAULT_TUNNEL_SESSION_ID,
            tunnelToken = prefs[Keys.TUNNEL_TOKEN].orEmpty(),
            localMcpPort = (prefs[Keys.LOCAL_MCP_PORT] ?: DEFAULT_LOCAL_MCP_PORT).coerceIn(1024, 65535),
            localMcpAllowLan = prefs[Keys.LOCAL_MCP_ALLOW_LAN] ?: false,
            localMcpRequireToken = prefs[Keys.LOCAL_MCP_REQUIRE_TOKEN] ?: false,
            localMcpToken = prefs[Keys.LOCAL_MCP_TOKEN].orEmpty(),
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setReducedMotion(value: Boolean) {
        context.dataStore.edit { it[Keys.REDUCED_MOTION] = value }
    }

    suspend fun setSnapping(value: Boolean) {
        context.dataStore.edit { it[Keys.SNAPPING] = value }
    }

    suspend fun setLooping(value: Boolean) {
        context.dataStore.edit { it[Keys.LOOPING] = value }
    }

    suspend fun setShowGrid(value: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_GRID] = value }
    }

    suspend fun toggleFavoriteEffect(effectId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_EFFECTS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(effectId)) current.remove(effectId)
            prefs[Keys.FAVORITE_EFFECTS] = current
        }
    }

    suspend fun saveTunnelConfig(serverUrl: String, sessionId: String, token: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TUNNEL_SERVER_URL] = TunnelClient.normalizeBaseUrl(serverUrl)
            prefs[Keys.TUNNEL_SESSION_ID] = sessionId.trim().ifEmpty { DEFAULT_TUNNEL_SESSION_ID }
            prefs[Keys.TUNNEL_TOKEN] = token.trim()
        }
    }

    suspend fun saveLocalMcpConfig(config: LocalMcpConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LOCAL_MCP_PORT] = config.port.coerceIn(1024, 65535)
            prefs[Keys.LOCAL_MCP_ALLOW_LAN] = config.allowLan
            prefs[Keys.LOCAL_MCP_REQUIRE_TOKEN] = config.requireToken
            prefs[Keys.LOCAL_MCP_TOKEN] = config.token.trim()
        }
    }
}
