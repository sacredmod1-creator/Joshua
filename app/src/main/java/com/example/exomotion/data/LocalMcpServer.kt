package com.example.exomotion.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.security.SecureRandom

const val DEFAULT_LOCAL_MCP_PORT = 38472

enum class LocalMcpServerState {
    Stopped,
    Running,
    Error,
}

data class LocalMcpConfig(
    val port: Int = DEFAULT_LOCAL_MCP_PORT,
    val allowLan: Boolean = false,
    val requireToken: Boolean = false,
    val token: String = "",
)

/**
 * Embedded on-device HTTP MCP server (JSON-RPC 2.0 Streamable HTTP) matching the
 * original ExoMotion local MCP workflow, powered directly by EmoMotion's live editor state.
 */
class LocalMcpServer(
    private val getSnapshot: () -> JsonObject?,
    private val getStatus: () -> JsonObject,
    private val onCheckUpdate: suspend () -> JsonObject,
    private val executeTool: suspend (name: String, args: JsonObject) -> Pair<Boolean, String>,
    private val onLog: (message: String, isError: Boolean) -> Unit,
) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    @Volatile
    private var activeConfig: LocalMcpConfig = LocalMcpConfig()

    @Volatile
    var isRunning: Boolean = false
        private set

    fun start(config: LocalMcpConfig): Result<String> {
        stop()
        val safePort = config.port.coerceIn(1024, 65535)
        val effectiveToken = if (config.token.isBlank() && (config.requireToken || config.allowLan)) {
            generateToken()
        } else {
            config.token.trim()
        }
        val effectiveConfig = config.copy(
            port = safePort,
            token = effectiveToken,
            requireToken = config.requireToken || (config.allowLan && effectiveToken.isNotEmpty()),
        )
        return try {
            val bindAddress = if (effectiveConfig.allowLan) {
                InetAddress.getByName("0.0.0.0")
            } else {
                InetAddress.getByName("127.0.0.1")
            }
            val socket = ServerSocket(safePort, 16, bindAddress)
            serverSocket = socket
            activeConfig = effectiveConfig
            isRunning = true

            val endpoint = buildEndpointUrl(effectiveConfig)
            acceptJob = scope.launch {
                while (isActive && !socket.isClosed) {
                    val client = try {
                        socket.accept()
                    } catch (_: Exception) {
                        break
                    }
                    launch { handleClient(client) }
                }
            }
            onLog("Local MCP started at $endpoint", false)
            Result.success(endpoint)
        } catch (e: Exception) {
            isRunning = false
            val msg = e.localizedMessage ?: "Failed to bind port $safePort"
            onLog("Local MCP error: $msg", true)
            Result.failure(e)
        }
    }

    fun stop() {
        isRunning = false
        acceptJob?.cancel()
        acceptJob = null
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
    }

    fun activeToken(): String = activeConfig.token

    private suspend fun handleClient(socket: Socket) {
        socket.use { s ->
            try {
                s.soTimeout = 10_000
                val input = BufferedInputStream(s.getInputStream())
                val request = readHttpRequest(input) ?: return
                val cfg = activeConfig
                val authRequired = cfg.requireToken && cfg.token.isNotEmpty()
                val corsOrigin = if (authRequired) null else "*"

                if (request.method == "OPTIONS") {
                    writeHttpResponse(s, 204, "No Content", "text/plain", "", corsOrigin)
                    return
                }

                // Health endpoint stays readable for quick local checks (never leaks token)
                if (request.path == "/health" || request.path == "/api/health") {
                    val payload = buildJsonObject {
                        put("ok", true)
                        put("service", "emomotion-local-mcp")
                        put("name", "EmoMotion Local MCP")
                        put("version", "1.0.0")
                        put("mode", if (cfg.allowLan) "lan" else "loopback")
                        put("port", cfg.port)
                        put("authRequired", authRequired)
                        put("toolCount", MCP_TOOLS_JSON.size)
                    }
                    writeHttpResponse(s, 200, "OK", "application/json", payload.toString(), corsOrigin)
                    return
                }

                if (request.path != "/mcp" && request.path != "/api/mcp" && request.path != "/") {
                    val err = buildJsonObject { put("error", "Not found. Use POST /mcp or GET /health.") }
                    writeHttpResponse(s, 404, "Not Found", "application/json", err.toString(), corsOrigin)
                    return
                }

                if (authRequired && !verifyBearerToken(request.headers, cfg.token)) {
                    val err = rpcError(null, -32001, "Unauthorized. Include Authorization: Bearer <token>.")
                    writeHttpResponse(s, 401, "Unauthorized", "application/json", err, corsOrigin)
                    onLog("Rejected unauthorized local MCP request", true)
                    return
                }

                if (request.method == "GET") {
                    val info = buildJsonObject {
                        put("name", "emomotion-local-mcp")
                        put("version", "1.0.0")
                        put("transport", "streamable-http")
                        put("endpoint", buildEndpointUrl(cfg))
                        put("tools", buildJsonArray { MCP_TOOLS_JSON.forEach { add(JsonPrimitive(it["name"]!!.jsonPrimitive.content)) } })
                    }
                    writeHttpResponse(s, 200, "OK", "application/json", info.toString(), corsOrigin)
                    return
                }

                if (request.method != "POST") {
                    val err = rpcError(null, -32600, "Method not allowed. Use POST /mcp.")
                    writeHttpResponse(s, 405, "Method Not Allowed", "application/json", err, corsOrigin)
                    return
                }

                val rpcObj = try {
                    json.parseToJsonElement(request.body).jsonObject
                } catch (_: Exception) {
                    writeHttpResponse(s, 400, "Bad Request", "application/json", rpcError(null, -32700, "Parse error"), corsOrigin)
                    return
                }

                val idEl = rpcObj["id"]
                val method = rpcObj["method"]?.jsonPrimitive?.content.orEmpty()
                val params = rpcObj["params"]?.jsonObject ?: JsonObject(emptyMap())

                if (method.startsWith("notifications/")) {
                    writeHttpResponse(s, 202, "Accepted", "text/plain", "", corsOrigin)
                    return
                }

                val responseJson = dispatchRpc(idEl, method, params)
                writeHttpResponse(s, 200, "OK", "application/json", responseJson, corsOrigin)
            } catch (e: Exception) {
                try {
                    writeHttpResponse(
                        s,
                        500,
                        "Internal Server Error",
                        "application/json",
                        rpcError(null, -32603, "Internal server error"),
                        null,
                    )
                } catch (_: Exception) {
                }
            }
        }
    }

    private suspend fun dispatchRpc(
        idEl: kotlinx.serialization.json.JsonElement?,
        method: String,
        params: JsonObject,
    ): String {
        return when (method) {
            "initialize" -> {
                val version = params["protocolVersion"]?.jsonPrimitive?.content ?: "2025-03-26"
                onLog("Local MCP client initialized", false)
                rpcResult(
                    idEl,
                    buildJsonObject {
                        put("protocolVersion", version)
                        put(
                            "capabilities",
                            buildJsonObject {
                                put("tools", buildJsonObject { put("listChanged", false) })
                                put("resources", buildJsonObject { put("subscribe", false); put("listChanged", false) })
                            },
                        )
                        put(
                            "serverInfo",
                            buildJsonObject {
                                put("name", "EmoMotion Local MCP Server")
                                put("version", "1.0.0")
                            },
                        )
                        put("instructions", "Direct local MCP control for the EmoMotion Android editor.")
                    },
                )
            }
            "ping" -> rpcResult(idEl, buildJsonObject {})
            "tools/list" -> rpcResult(
                idEl,
                buildJsonObject {
                    put("tools", buildJsonArray { MCP_TOOLS_JSON.forEach { add(it) } })
                },
            )
            "tools/call" -> {
                val name = params["name"]?.jsonPrimitive?.content.orEmpty()
                if (name.isBlank()) return rpcError(idEl, -32602, "Missing tool name in params.name.")
                val args = params["arguments"]?.jsonObject ?: JsonObject(emptyMap())
                when (name) {
                    "get_tunnel_status", "get_server_status" -> {
                        val status = getStatus()
                        rpcToolText(idEl, status.toString(), isError = false)
                    }
                    "check_app_update" -> {
                        val info = onCheckUpdate()
                        rpcToolText(idEl, info.toString(), isError = false)
                    }
                    "get_project_state" -> {
                        val snap = getSnapshot()
                        val text = snap?.toString()
                            ?: buildJsonObject {
                                put("connected", true)
                                put("hasProject", false)
                                put("message", "No project open in the EmoMotion editor yet.")
                            }.toString()
                        rpcToolText(idEl, text, isError = false)
                    }
                    "list_layers" -> {
                        val snap = getSnapshot()
                        val text = if (snap == null) {
                            buildJsonObject { put("layers", buildJsonArray {}) }.toString()
                        } else {
                            buildJsonObject {
                                put("projectTitle", snap["title"] ?: JsonPrimitive("Untitled"))
                                put("layers", snap["layers"] ?: buildJsonArray {})
                            }.toString()
                        }
                        rpcToolText(idEl, text, isError = false)
                    }
                    else -> {
                        val (ok, msg) = executeTool(name, args)
                        val body = buildJsonObject {
                            put("ok", ok)
                            put("tool", name)
                            put("message", msg)
                        }.toString()
                        rpcToolText(idEl, body, isError = !ok)
                    }
                }
            }
            "resources/list" -> rpcResult(
                idEl,
                buildJsonObject {
                    put(
                        "resources",
                        buildJsonArray {
                            add(
                                buildJsonObject {
                                    put("uri", "emomotion://project/active")
                                    put("name", "Active EmoMotion Project")
                                    put("description", "Live project state inside the EmoMotion Android editor.")
                                    put("mimeType", "application/json")
                                },
                            )
                        },
                    )
                },
            )
            "resources/read" -> {
                val uri = params["uri"]?.jsonPrimitive?.content.orEmpty()
                if (uri != "emomotion://project/active") {
                    rpcError(idEl, -32002, "Resource not found: $uri")
                } else {
                    val content = getSnapshot()?.toString() ?: """{"hasProject":false}"""
                    rpcResult(
                        idEl,
                        buildJsonObject {
                            put(
                                "contents",
                                buildJsonArray {
                                    add(
                                        buildJsonObject {
                                            put("uri", uri)
                                            put("mimeType", "application/json")
                                            put("text", content)
                                        },
                                    )
                                },
                            )
                        },
                    )
                }
            }
            else -> rpcError(idEl, -32601, "Method not found: $method")
        }
    }

    private fun rpcResult(idEl: kotlinx.serialization.json.JsonElement?, result: JsonObject): String {
        return buildJsonObject {
            put("jsonrpc", "2.0")
            put("id", idEl ?: kotlinx.serialization.json.JsonNull)
            put("result", result)
        }.toString()
    }

    private fun rpcToolText(idEl: kotlinx.serialization.json.JsonElement?, text: String, isError: Boolean): String {
        return rpcResult(
            idEl,
            buildJsonObject {
                put("isError", isError)
                put(
                    "content",
                    buildJsonArray {
                        add(
                            buildJsonObject {
                                put("type", "text")
                                put("text", text)
                            },
                        )
                    },
                )
            },
        )
    }

    private fun rpcError(idEl: kotlinx.serialization.json.JsonElement?, code: Int, message: String): String {
        return buildJsonObject {
            put("jsonrpc", "2.0")
            put("id", idEl ?: kotlinx.serialization.json.JsonNull)
            put(
                "error",
                buildJsonObject {
                    put("code", code)
                    put("message", message)
                },
            )
        }.toString()
    }

    private data class HttpRequest(
        val method: String,
        val path: String,
        val headers: Map<String, String>,
        val body: String,
    )

    private fun readHttpRequest(input: BufferedInputStream): HttpRequest? {
        val headerBuf = ByteArrayOutputStream()
        var state = 0
        var total = 0
        while (total < MAX_HEADER_BYTES) {
            val b = input.read()
            if (b == -1) return null
            headerBuf.write(b)
            total++
            state = when {
                state == 0 && b == '\r'.code -> 1
                state == 1 && b == '\n'.code -> 2
                state == 2 && b == '\r'.code -> 3
                state == 3 && b == '\n'.code -> 4
                b == '\r'.code -> 1
                else -> 0
            }
            if (state == 4) break
        }
        if (state != 4) return null

        val lines = headerBuf.toString(Charsets.UTF_8.name()).split("\r\n").filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null
        val startParts = lines.first().split(" ")
        if (startParts.size < 2) return null
        val method = startParts[0].uppercase()
        val path = startParts[1].substringBefore("?")

        val headers = mutableMapOf<String, String>()
        for (i in 1 until lines.size) {
            val idx = lines[i].indexOf(':')
            if (idx > 0) {
                headers[lines[i].substring(0, idx).trim().lowercase()] = lines[i].substring(idx + 1).trim()
            }
        }

        val contentLength = (headers["content-length"]?.toIntOrNull() ?: 0).coerceIn(0, MAX_BODY_BYTES)
        val bodyBytes = ByteArray(contentLength)
        var readSoFar = 0
        while (readSoFar < contentLength) {
            val read = input.read(bodyBytes, readSoFar, contentLength - readSoFar)
            if (read <= 0) break
            readSoFar += read
        }
        val body = String(bodyBytes, 0, readSoFar, Charsets.UTF_8)
        return HttpRequest(method = method, path = path, headers = headers, body = body)
    }

    private fun writeHttpResponse(
        socket: Socket,
        code: Int,
        reason: String,
        contentType: String,
        body: String,
        corsOrigin: String?,
    ) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val headers = buildString {
            append("HTTP/1.1 $code $reason\r\n")
            append("Content-Type: $contentType; charset=utf-8\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("X-Content-Type-Options: nosniff\r\n")
            append("Connection: close\r\n")
            if (corsOrigin != null) {
                append("Access-Control-Allow-Origin: $corsOrigin\r\n")
            }
            append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
            append("Access-Control-Allow-Headers: Content-Type, Authorization, X-Tunnel-Token\r\n")
            append("\r\n")
        }
        val out = socket.getOutputStream()
        out.write(headers.toByteArray(Charsets.UTF_8))
        if (bytes.isNotEmpty()) out.write(bytes)
        out.flush()
    }

    private fun verifyBearerToken(headers: Map<String, String>, expected: String): Boolean {
        val auth = headers["authorization"]
        val provided = when {
            auth != null && auth.startsWith("Bearer ", ignoreCase = true) -> auth.substring(7).trim()
            headers["x-tunnel-token"] != null -> headers["x-tunnel-token"]!!.trim()
            else -> ""
        }
        if (provided.isEmpty()) return false
        return MessageDigest.isEqual(
            expected.toByteArray(Charsets.UTF_8),
            provided.toByteArray(Charsets.UTF_8),
        )
    }

    companion object {
        private const val MAX_HEADER_BYTES = 16 * 1024
        private const val MAX_BODY_BYTES = 256 * 1024

        fun generateToken(): String {
            val bytes = ByteArray(16)
            SecureRandom().nextBytes(bytes)
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun getDeviceLanIp(): String? {
            return try {
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
                for (ni in interfaces) {
                    if (!ni.isUp || ni.isLoopback) continue
                    for (addr in ni.inetAddresses) {
                        if (!addr.isLoopbackAddress && addr is Inet4Address) {
                            return addr.hostAddress
                        }
                    }
                }
                null
            } catch (_: Exception) {
                null
            }
        }

        fun buildEndpointUrl(config: LocalMcpConfig): String {
            val host = if (config.allowLan) (getDeviceLanIp() ?: "127.0.0.1") else "127.0.0.1"
            return "http://$host:${config.port.coerceIn(1024, 65535)}/mcp"
        }

        fun buildMcpJsonConfig(config: LocalMcpConfig): String {
            val endpoint = buildEndpointUrl(config)
            val serverObj = buildJsonObject {
                put("url", endpoint)
                if (config.requireToken) {
                    put(
                        "headers",
                        buildJsonObject {
                            put("Authorization", "Bearer YOUR_LOCAL_MCP_TOKEN")
                        },
                    )
                }
            }
            val root = buildJsonObject {
                put("mcpServers", buildJsonObject { put("emomotion-local", serverObj) })
            }
            return Json { prettyPrint = true }.encodeToString(JsonObject.serializer(), root)
        }

        private fun toolDef(name: String, desc: String, required: List<String> = emptyList(), props: JsonObject = buildJsonObject {}): JsonObject =
            buildJsonObject {
                put("name", name)
                put("description", desc)
                put(
                    "inputSchema",
                    buildJsonObject {
                        put("type", "object")
                        put("properties", props)
                        if (required.isNotEmpty()) {
                            put("required", buildJsonArray { required.forEach { add(JsonPrimitive(it)) } })
                        }
                    },
                )
            }

        private val MCP_TOOLS_JSON: List<JsonObject> = listOf(
            toolDef("get_server_status", "Inspect the local EmoMotion MCP server and active project status."),
            toolDef("check_app_update", "Query update endpoint metadata served by emomotion-rho.vercel.app/api/update."),
            toolDef("get_project_state", "Get the active EmoMotion project snapshot directly from the editor."),
            toolDef("list_layers", "List all layers currently in the active EmoMotion project."),
            toolDef(
                "add_shape_layer",
                "Add a normalized shape layer to the active project.",
                required = listOf("shape"),
                props = buildJsonObject {
                    put("shape", buildJsonObject { put("type", "string") })
                    put("name", buildJsonObject { put("type", "string") })
                    put("colorHex", buildJsonObject { put("type", "string") })
                    put("x", buildJsonObject { put("type", "number") })
                    put("y", buildJsonObject { put("type", "number") })
                    put("scaleX", buildJsonObject { put("type", "number") })
                    put("scaleY", buildJsonObject { put("type", "number") })
                },
            ),
            toolDef(
                "add_text_layer",
                "Add a text layer to the active project.",
                required = listOf("text"),
                props = buildJsonObject {
                    put("text", buildJsonObject { put("type", "string") })
                    put("name", buildJsonObject { put("type", "string") })
                    put("colorHex", buildJsonObject { put("type", "string") })
                    put("textSize", buildJsonObject { put("type", "number") })
                    put("x", buildJsonObject { put("type", "number") })
                    put("y", buildJsonObject { put("type", "number") })
                },
            ),
            toolDef(
                "update_layer_transform",
                "Update position, scale, rotation, opacity, or color on a layer.",
                required = listOf("layerId"),
                props = buildJsonObject {
                    put("layerId", buildJsonObject { put("type", "string") })
                    put("x", buildJsonObject { put("type", "number") })
                    put("y", buildJsonObject { put("type", "number") })
                    put("scaleX", buildJsonObject { put("type", "number") })
                    put("scaleY", buildJsonObject { put("type", "number") })
                    put("rotation", buildJsonObject { put("type", "number") })
                    put("opacity", buildJsonObject { put("type", "number") })
                    put("colorHex", buildJsonObject { put("type", "string") })
                },
            ),
            toolDef(
                "add_keyframe",
                "Add or update a transform keyframe on a layer.",
                required = listOf("layerId", "timeSec"),
                props = buildJsonObject {
                    put("layerId", buildJsonObject { put("type", "string") })
                    put("timeSec", buildJsonObject { put("type", "number") })
                    put("x", buildJsonObject { put("type", "number") })
                    put("y", buildJsonObject { put("type", "number") })
                    put("scaleX", buildJsonObject { put("type", "number") })
                    put("scaleY", buildJsonObject { put("type", "number") })
                    put("rotation", buildJsonObject { put("type", "number") })
                    put("easing", buildJsonObject { put("type", "string") })
                },
            ),
            toolDef(
                "add_effect",
                "Attach a bundled EmoMotion effect to a layer.",
                required = listOf("layerId", "effectType"),
                props = buildJsonObject {
                    put("layerId", buildJsonObject { put("type", "string") })
                    put("effectType", buildJsonObject { put("type", "string") })
                    put("strength", buildJsonObject { put("type", "number") })
                },
            ),
            toolDef(
                "delete_layer",
                "Delete a layer by ID.",
                required = listOf("layerId"),
                props = buildJsonObject {
                    put("layerId", buildJsonObject { put("type", "string") })
                },
            ),
            toolDef(
                "set_playhead",
                "Seek the playhead to a timestamp in seconds.",
                required = listOf("seconds"),
                props = buildJsonObject {
                    put("seconds", buildJsonObject { put("type", "number") })
                },
            ),
            toolDef(
                "set_playback",
                "Play or pause the editor timeline.",
                required = listOf("playing"),
                props = buildJsonObject {
                    put("playing", buildJsonObject { put("type", "boolean") })
                },
            ),
            toolDef(
                "toggle_marker",
                "Add or remove a beat marker at the specified time in seconds.",
                required = listOf("seconds"),
                props = buildJsonObject {
                    put("seconds", buildJsonObject { put("type", "number") })
                },
            ),
        )
    }
}
