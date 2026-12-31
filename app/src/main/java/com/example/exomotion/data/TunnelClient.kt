package com.example.exomotion.data

import com.example.exomotion.model.MotionProject
import com.example.exomotion.model.sampleAt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder

const val DEFAULT_MCP_SERVER_URL = "https://emomotion-rho.vercel.app"
const val DEFAULT_TUNNEL_SESSION_ID = "default"

private val SESSION_ID_REGEX = Regex("^[A-Za-z0-9_-]{3,64}$")

enum class TunnelConnectionState {
    Disconnected,
    Connecting,
    Connected,
    Error,
}

data class TunnelCommand(
    val id: String,
    val tool: String,
    val args: JsonObject,
    val createdAtMs: Long,
)

data class TunnelCommandResult(
    val id: String,
    val tool: String,
    val ok: Boolean,
    val message: String,
)

data class TunnelLogEntry(
    val id: String,
    val timestampLabel: String,
    val summary: String,
    val isError: Boolean = false,
)

data class HealthCheckResult(
    val ok: Boolean,
    val service: String = "",
    val version: String = "",
    val toolCount: Int = 0,
    val authRequired: Boolean = false,
    val persistentStore: Boolean = false,
    val storageMode: String = "",
    val latencyMs: Long = 0L,
    val error: String? = null,
)

data class PollResult(
    val ok: Boolean,
    val commands: List<TunnelCommand> = emptyList(),
    val hasProjectSnapshot: Boolean = false,
    val storageMode: String = "",
    val latencyMs: Long = 0L,
    val error: String? = null,
)

data class PushResult(
    val ok: Boolean,
    val layerCount: Int = 0,
    val pendingCommands: Int = 0,
    val hasProjectSnapshot: Boolean = false,
    val storageMode: String = "",
    val latencyMs: Long = 0L,
    val error: String? = null,
)

data class AppUpdateInfo(
    val ok: Boolean,
    val currentVersionCode: Int = 0,
    val currentVersionName: String = "",
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val updateAvailable: Boolean = false,
    val forceUpdate: Boolean = false,
    val releaseNotes: List<String> = emptyList(),
    val downloadUrl: String = DEFAULT_MCP_SERVER_URL,
    val publishedAt: String = "",
    val latencyMs: Long = 0L,
    val error: String? = null,
)

object TunnelClient {
    private val json = Json { ignoreUnknownKeys = true }
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 12_000
    private const val MAX_RESPONSE_CHARS = 512_000

    fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return DEFAULT_MCP_SERVER_URL
        val withScheme = if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return try {
            val uri = URI(withScheme)
            val scheme = uri.scheme?.lowercase() ?: "https"
            val authority = uri.rawAuthority ?: return withScheme
            var path = (uri.rawPath ?: "").trimEnd('/')
            for (suffix in listOf("/api/mcp", "/api/tunnel", "/api/health", "/api/update", "/mcp", "/tunnel", "/health", "/update")) {
                if (path.endsWith(suffix, ignoreCase = true)) {
                    path = path.dropLast(suffix.length).trimEnd('/')
                    break
                }
            }
            if (path.isEmpty()) "$scheme://$authority" else "$scheme://$authority$path"
        } catch (_: Exception) {
            withScheme
        }
    }

    fun validateServerUrl(raw: String): String? {
        val normalized = normalizeBaseUrl(raw)
        val uri = try {
            URI(normalized)
        } catch (_: Exception) {
            return "Enter a valid server URL (e.g. https://emomotion-rho.vercel.app)."
        }
        val scheme = uri.scheme?.lowercase() ?: return "Server URL must include https://."
        val host = uri.host?.lowercase() ?: return "Server URL is missing a valid hostname."
        val isLocal = host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2"
        if (scheme == "http" && !isLocal) {
            return "Remote MCP servers must use HTTPS."
        }
        if (scheme != "https" && scheme != "http") {
            return "Only HTTPS server URLs are supported."
        }
        return null
    }

    fun validateSessionId(raw: String): String? {
        val trimmed = raw.trim()
        return if (SESSION_ID_REGEX.matches(trimmed)) {
            null
        } else {
            "Session ID must be 3–64 characters (letters, numbers, '-' or '_')."
        }
    }

    fun buildMcpEndpointUrl(rawServerUrl: String, sessionId: String): String {
        val base = normalizeBaseUrl(rawServerUrl)
        val safeSession = URLEncoder.encode(sessionId.trim().ifEmpty { DEFAULT_TUNNEL_SESSION_ID }, "UTF-8")
        return "$base/api/mcp?session=$safeSession"
    }

    fun buildMcpJsonConfig(rawServerUrl: String, sessionId: String, hasToken: Boolean): String {
        val endpoint = buildMcpEndpointUrl(rawServerUrl, sessionId)
        val serverObj = buildJsonObject {
            put("url", endpoint)
            if (hasToken) {
                put(
                    "headers",
                    buildJsonObject {
                        put("Authorization", "Bearer YOUR_EMOMOTION_TUNNEL_TOKEN")
                    },
                )
            }
        }
        val root = buildJsonObject {
            put(
                "mcpServers",
                buildJsonObject {
                    put("emomotion", serverObj)
                },
            )
        }
        return Json { prettyPrint = true }.encodeToString(JsonObject.serializer(), root)
    }

    fun buildProjectSnapshot(
        project: MotionProject?,
        playheadSec: Float,
        playing: Boolean,
        selectedLayerId: String?,
    ): JsonObject? {
        val p = project ?: return null
        return buildJsonObject {
            put("id", p.id)
            put("title", p.title)
            put("width", p.width)
            put("height", p.height)
            put("fps", p.frameRate.numerator)
            put("durationSec", p.durationSec)
            put("playheadSec", playheadSec)
            put("playing", playing)
            if (selectedLayerId != null) put("selectedLayerId", selectedLayerId) else put("selectedLayerId", JsonNull)
            put("markers", buildJsonArray { p.markers.forEach { add(JsonPrimitive(it)) } })
            put(
                "layers",
                buildJsonArray {
                    p.layers.forEach { layer ->
                        val sampled = layer.sampleAt(playheadSec)
                        add(
                            buildJsonObject {
                                put("id", layer.id)
                                put("name", layer.name)
                                put("kind", layer.kind.name)
                                put("shape", layer.shape)
                                put("text", layer.text)
                                put("visible", layer.visible)
                                put("startSec", layer.startSec)
                                put("endSec", layer.endSec)
                                put("x", sampled.x)
                                put("y", sampled.y)
                                put("scaleX", sampled.scaleX)
                                put("scaleY", sampled.scaleY)
                                put("rotation", sampled.rotation)
                                put("opacity", sampled.opacity)
                                put("colorHex", layer.color.toHex())
                                put("keyframeCount", layer.transformKeyframes.size)
                                put(
                                    "effects",
                                    buildJsonArray {
                                        layer.effects.forEach { fx -> add(JsonPrimitive(fx.effectType)) }
                                    },
                                )
                            },
                        )
                    }
                },
            )
        }
    }

    suspend fun checkHealth(serverUrl: String, token: String = ""): HealthCheckResult = withContext(Dispatchers.IO) {
        val validationError = validateServerUrl(serverUrl)
        if (validationError != null) return@withContext HealthCheckResult(ok = false, error = validationError)
        val url = "${normalizeBaseUrl(serverUrl)}/api/health"
        val start = System.currentTimeMillis()
        try {
            val (code, body) = executeHttp(method = "GET", urlString = url, token = token)
            val latency = System.currentTimeMillis() - start
            if (code !in 200..299) {
                return@withContext HealthCheckResult(
                    ok = false,
                    latencyMs = latency,
                    error = extractErrorMessage(body) ?: "HTTP $code from server",
                )
            }
            val obj = json.parseToJsonElement(body).jsonObject
            HealthCheckResult(
                ok = obj["ok"]?.jsonPrimitive?.booleanOrNull ?: true,
                service = obj["service"]?.jsonPrimitive?.content.orEmpty(),
                version = obj["version"]?.jsonPrimitive?.content.orEmpty(),
                toolCount = obj["toolCount"]?.jsonPrimitive?.intOrNull ?: 0,
                authRequired = obj["authRequired"]?.jsonPrimitive?.booleanOrNull ?: false,
                persistentStore = obj["persistentStore"]?.jsonPrimitive?.booleanOrNull ?: false,
                storageMode = obj["storageMode"]?.jsonPrimitive?.content.orEmpty(),
                latencyMs = latency,
            )
        } catch (e: Exception) {
            HealthCheckResult(
                ok = false,
                latencyMs = System.currentTimeMillis() - start,
                error = e.localizedMessage ?: "Unable to reach server",
            )
        }
    }

    suspend fun pushProjectState(
        serverUrl: String,
        sessionId: String,
        token: String,
        snapshot: JsonObject,
    ): PushResult = withContext(Dispatchers.IO) {
        validateServerUrl(serverUrl)?.let { return@withContext PushResult(ok = false, error = it) }
        validateSessionId(sessionId)?.let { return@withContext PushResult(ok = false, error = it) }
        val url = "${normalizeBaseUrl(serverUrl)}/api/tunnel"
        val payload = buildJsonObject {
            put("action", "push_state")
            put("sessionId", sessionId.trim())
            put("clientLabel", "EmoMotion-Android")
            put("project", snapshot)
        }
        val start = System.currentTimeMillis()
        try {
            val (code, body) = executeHttp("POST", url, token, payload.toString())
            val latency = System.currentTimeMillis() - start
            if (code !in 200..299) {
                return@withContext PushResult(
                    ok = false,
                    latencyMs = latency,
                    error = extractErrorMessage(body) ?: "HTTP $code during sync",
                )
            }
            val obj = json.parseToJsonElement(body).jsonObject
            PushResult(
                ok = obj["ok"]?.jsonPrimitive?.booleanOrNull ?: true,
                layerCount = obj["layerCount"]?.jsonPrimitive?.intOrNull ?: 0,
                pendingCommands = obj["pendingCommands"]?.jsonPrimitive?.intOrNull ?: 0,
                hasProjectSnapshot = obj["hasProjectSnapshot"]?.jsonPrimitive?.booleanOrNull ?: true,
                storageMode = obj["storageMode"]?.jsonPrimitive?.content.orEmpty(),
                latencyMs = latency,
            )
        } catch (e: Exception) {
            PushResult(
                ok = false,
                latencyMs = System.currentTimeMillis() - start,
                error = e.localizedMessage ?: "Sync failed",
            )
        }
    }

    suspend fun pollCommands(
        serverUrl: String,
        sessionId: String,
        token: String,
        snapshot: JsonObject? = null,
    ): PollResult = withContext(Dispatchers.IO) {
        validateServerUrl(serverUrl)?.let { return@withContext PollResult(ok = false, error = it) }
        validateSessionId(sessionId)?.let { return@withContext PollResult(ok = false, error = it) }
        val url = "${normalizeBaseUrl(serverUrl)}/api/tunnel"
        val payload = buildJsonObject {
            put("action", "poll")
            put("sessionId", sessionId.trim())
            put("clientLabel", "EmoMotion-Android")
            if (snapshot != null) put("project", snapshot)
        }
        val start = System.currentTimeMillis()
        try {
            val (code, body) = executeHttp("POST", url, token, payload.toString())
            val latency = System.currentTimeMillis() - start
            if (code !in 200..299) {
                return@withContext PollResult(
                    ok = false,
                    latencyMs = latency,
                    error = extractErrorMessage(body) ?: "HTTP $code while polling tunnel",
                )
            }
            val obj = json.parseToJsonElement(body).jsonObject
            val arr = obj["commands"]?.jsonArray ?: JsonArray(emptyList())
            val commands = arr.mapNotNull { el -> parseCommand(el) }
            PollResult(
                ok = true,
                commands = commands,
                hasProjectSnapshot = obj["hasProjectSnapshot"]?.jsonPrimitive?.booleanOrNull ?: false,
                storageMode = obj["storageMode"]?.jsonPrimitive?.content.orEmpty(),
                latencyMs = latency,
            )
        } catch (e: Exception) {
            PollResult(
                ok = false,
                latencyMs = System.currentTimeMillis() - start,
                error = e.localizedMessage ?: "Tunnel poll failed",
            )
        }
    }

    suspend fun ackCommands(
        serverUrl: String,
        sessionId: String,
        token: String,
        results: List<TunnelCommandResult>,
    ): Boolean = withContext(Dispatchers.IO) {
        if (results.isEmpty()) return@withContext true
        if (validateServerUrl(serverUrl) != null || validateSessionId(sessionId) != null) return@withContext false
        val url = "${normalizeBaseUrl(serverUrl)}/api/tunnel"
        val payload = buildJsonObject {
            put("action", "ack")
            put("sessionId", sessionId.trim())
            put(
                "results",
                buildJsonArray {
                    results.forEach { res ->
                        add(
                            buildJsonObject {
                                put("id", res.id)
                                put("tool", res.tool)
                                put("ok", res.ok)
                                put("message", res.message)
                            },
                        )
                    }
                },
            )
        }
        try {
            val (code, _) = executeHttp("POST", url, token, payload.toString())
            code in 200..299
        } catch (_: Exception) {
            false
        }
    }

    suspend fun checkForAppUpdate(
        serverUrl: String,
        currentVersionCode: Int,
        currentVersionName: String,
    ): AppUpdateInfo = withContext(Dispatchers.IO) {
        val validationError = validateServerUrl(serverUrl)
        if (validationError != null) {
            return@withContext AppUpdateInfo(
                ok = false,
                currentVersionCode = currentVersionCode,
                currentVersionName = currentVersionName,
                error = validationError,
            )
        }
        val base = normalizeBaseUrl(serverUrl)
        val url = "$base/api/update?currentVersionCode=$currentVersionCode"
        val start = System.currentTimeMillis()
        try {
            val (code, body) = executeHttp(method = "GET", urlString = url)
            val latency = System.currentTimeMillis() - start
            if (code !in 200..299) {
                return@withContext AppUpdateInfo(
                    ok = false,
                    currentVersionCode = currentVersionCode,
                    currentVersionName = currentVersionName,
                    latencyMs = latency,
                    error = extractErrorMessage(body) ?: "HTTP $code checking updates",
                )
            }
            val obj = json.parseToJsonElement(body).jsonObject
            val latestCode = obj["latestVersionCode"]?.jsonPrimitive?.intOrNull ?: currentVersionCode
            val latestName = obj["latestVersionName"]?.jsonPrimitive?.content.orEmpty().ifBlank { currentVersionName }
            val forceUpdate = obj["forceUpdate"]?.jsonPrimitive?.booleanOrNull ?: false
            val rawUrl = obj["downloadUrl"]?.jsonPrimitive?.content.orEmpty()
            val safeDownloadUrl = try {
                val parsed = URI(rawUrl)
                if (parsed.scheme?.equals("https", ignoreCase = true) == true) rawUrl else DEFAULT_MCP_SERVER_URL
            } catch (_: Exception) {
                DEFAULT_MCP_SERVER_URL
            }
            val notes = obj["releaseNotes"]?.jsonArray?.mapNotNull { el ->
                el.jsonPrimitive.content.takeIf { it.isNotBlank() }
            } ?: emptyList()
            val publishedAt = obj["publishedAt"]?.jsonPrimitive?.content.orEmpty()
            val updateAvailable = latestCode > currentVersionCode ||
                (obj["updateAvailable"]?.jsonPrimitive?.booleanOrNull ?: false)
            AppUpdateInfo(
                ok = true,
                currentVersionCode = currentVersionCode,
                currentVersionName = currentVersionName,
                latestVersionCode = latestCode,
                latestVersionName = latestName,
                updateAvailable = updateAvailable,
                forceUpdate = forceUpdate,
                releaseNotes = notes,
                downloadUrl = safeDownloadUrl,
                publishedAt = publishedAt,
                latencyMs = latency,
            )
        } catch (e: Exception) {
            AppUpdateInfo(
                ok = false,
                currentVersionCode = currentVersionCode,
                currentVersionName = currentVersionName,
                latencyMs = System.currentTimeMillis() - start,
                error = e.localizedMessage ?: "Unable to check for updates",
            )
        }
    }

    private fun parseCommand(element: JsonElement): TunnelCommand? {
        return try {
            val obj = element.jsonObject
            val id = obj["id"]?.jsonPrimitive?.content ?: return null
            val tool = obj["tool"]?.jsonPrimitive?.content ?: return null
            val args = obj["args"]?.jsonObject ?: JsonObject(emptyMap())
            val createdAtMs = obj["createdAtMs"]?.jsonPrimitive?.content?.toLongOrNull() ?: System.currentTimeMillis()
            TunnelCommand(id = id, tool = tool, args = args, createdAtMs = createdAtMs)
        } catch (_: Exception) {
            null
        }
    }

    private fun extractErrorMessage(body: String): String? {
        return try {
            val el = json.parseToJsonElement(body).jsonObject
            el["error"]?.jsonPrimitive?.content
                ?: el["error"]?.jsonObject?.get("message")?.jsonPrimitive?.content
        } catch (_: Exception) {
            null
        }
    }

    private fun executeHttp(
        method: String,
        urlString: String,
        token: String = "",
        jsonBody: String? = null,
    ): Pair<Int, String> {
        val conn = (URI(urlString).toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "EmoMotion-Android/1.1.6")
            if (token.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer ${token.trim()}")
            }
            if (jsonBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                outputStream.use { os -> os.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            }
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { reader ->
                    val sb = StringBuilder()
                    val buf = CharArray(2048)
                    while (sb.length < MAX_RESPONSE_CHARS) {
                        val read = reader.read(buf)
                        if (read <= 0) break
                        sb.append(buf, 0, read)
                    }
                    sb.toString()
                }
            }.orEmpty()
            code to text
        } finally {
            conn.disconnect()
        }
    }
}

fun JsonObject.str(key: String): String? = this[key]?.jsonPrimitive?.content
fun JsonObject.flt(key: String): Float? = this[key]?.jsonPrimitive?.floatOrNull
fun JsonObject.dbl(key: String): Double? = this[key]?.jsonPrimitive?.doubleOrNull
fun JsonObject.bool(key: String): Boolean? = this[key]?.jsonPrimitive?.booleanOrNull
