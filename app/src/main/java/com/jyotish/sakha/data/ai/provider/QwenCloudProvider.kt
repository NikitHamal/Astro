package com.jyotish.sakha.data.ai.provider

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * QwenCloud (qwencloud.com try-ai playground) — anonymous Alibaba chat.
 * Ported from Neb's qwencloud_proxy: per-turn RPC handshake
 * (create session -> create tab -> access token -> SSE predict).
 *
 * Auth needs a `bx-umidtoken` risk token minted from a desktop browser
 * (open try-ai, send one chat, copy the header from any /data/api.json call).
 * The token is pasted once in the model sheet and stored in app prefs;
 * without it the provider yields a clear refresh error instead of hanging.
 */
@Singleton
class QwenCloudProvider @Inject constructor(
    @ApplicationContext private val appContext: Context
) : BaseProxyProvider(
    id = AiProvider.QWENCLOUD,
    name = "QwenCloud",
    isThinkingSupported = true
) {
    companion object {
        private const val TAG = "QwenCloud"
        private const val DATA_BASE = "https://cs-data.qwencloud.com"
        private const val STREAM_BASE = "https://cs-stream.qwencloud.com"
        private const val PAGE_URL = "https://www.qwencloud.com/try-ai?scene=chat"
        private const val UA_126 = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
        const val DEFAULT_MODEL = "qwen3.8-max"

        private const val PREDICT_API = "zeldaEasy.bmp.agentPredictRpcService.predict"
        private const val SESSION_CREATE_API = "zeldaEasy.bmp.agentSessionRpcService.createApi"
        private const val TAB_CREATE_API = "zeldaEasy.bmp.agentSessionTabRpcService.create"
        private const val TOKEN_API = "zeldaEasy.cornerstoneStreamGateway.streamGatewayConsoleService.generateAccessToken"
        private const val UMID_API = "zeldaEasy.cornerstoneStreamGateway.streamGatewayConsoleService.getXUmidNumber"

        val MODELS = listOf(
            ProviderModel("qwen3.8-max", "Qwen3.8 Max", AiProvider.QWENCLOUD),
            ProviderModel("qwen3.7-max", "Qwen3.7 Max", AiProvider.QWENCLOUD),
            ProviderModel("qwen3.6-plus", "Qwen3.6 Plus", AiProvider.QWENCLOUD),
            ProviderModel("qwen3.6-plus-2026-04-02", "Qwen3.6 Plus (2026-04-02)", AiProvider.QWENCLOUD),
            ProviderModel("qwen3.7-plus", "Qwen3.7 Plus", AiProvider.QWENCLOUD),
            ProviderModel("qwen3.5-plus", "Qwen3.5 Plus", AiProvider.QWENCLOUD),
            ProviderModel("qwen3-max", "Qwen3 Max", AiProvider.QWENCLOUD),
            ProviderModel("qwen-plus", "Qwen Plus", AiProvider.QWENCLOUD),
            ProviderModel("qwen-flash", "Qwen Flash", AiProvider.QWENCLOUD),
            ProviderModel("qwen3-coder-plus", "Qwen3 Coder Plus", AiProvider.QWENCLOUD),
            ProviderModel("qwen3-coder-flash", "Qwen3 Coder Flash", AiProvider.QWENCLOUD)
        )

        private val KNOWN_IDS = MODELS.map { it.id }.toSet()
        private const val PREFS = "ai_provider_prefs"
        private const val KEY_RISK_TOKEN = "qwencloud_umidtoken"

        val MISSING_TOKEN_MESSAGE =
            "QwenCloud needs a risk token: open qwencloud.com/try-ai in a browser, " +
                "send one chat, copy the bx-umidtoken request header from any " +
                "/data/api.json call, and paste it in the model sheet."

        @Volatile private var cookieJarReady = false

        /** HttpURLConnection has no cookie store by default; Neb warms up page cookies. */
        private fun ensureCookieJar() {
            if (cookieJarReady) return
            synchronized(this) {
                if (!cookieJarReady) {
                    if (java.net.CookieHandler.getDefault() == null) {
                        java.net.CookieHandler.setDefault(
                            java.net.CookieManager(null, java.net.CookiePolicy.ACCEPT_ALL)
                        )
                    }
                    cookieJarReady = true
                }
            }
        }
    }

    override suspend fun getModels(): List<ProviderModel> = MODELS

    fun getRiskToken(): String {
        return appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_RISK_TOKEN, "").orEmpty()
    }

    fun setRiskToken(token: String) {
        appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_RISK_TOKEN, token.trim()).apply()
    }

    override suspend fun streamProxy(
        messages: List<AiMessage>,
        model: String,
        config: ProviderConfig?
    ): Flow<StreamEvent> = flow {
        val resolved = if (model.isBlank() || model !in KNOWN_IDS) DEFAULT_MODEL else model
        val token = (config as? ProviderConfig.QwenCloudConfig)?.token?.ifBlank { null }
            ?: getRiskToken().ifBlank { null }
        if (token.isNullOrBlank()) {
            emit(StreamEvent(type = "error", error = MISSING_TOKEN_MESSAGE))
            return@flow
        }
        val (system, turns) = splitMessages(messages)
        val prompt = flattenTranscript(turns)
        if (prompt.isBlank()) {
            emit(StreamEvent(type = "error", error = "QwenCloud: no user content to send"))
            return@flow
        }
        try {
            ensureCookieJar()
            val anon = randomAnonId()
            warmup(token, anon)
            val label = turns.lastOrNull { it.first == "user" }?.second?.take(256)
                ?: prompt.take(256)
            val (sessionId, tabCode) = openTab(token, anon, resolved, label)
            var sawAny = false
            streamPredict(token, anon, resolved, sessionId, tabCode, prompt, system) { kind, text ->
                sawAny = true
                emit(if (kind == "thinking") StreamEvent(type = "thinking", text = text)
                else StreamEvent(type = "content", text = text))
            }
            if (!sawAny) {
                val quotaHint = try {
                    quota(token, anon)?.let { (used, limit) -> " (trial usage $used/$limit)" }.orEmpty()
                } catch (_: Exception) {
                    ""
                }
                emit(StreamEvent(type = "error", error = "QwenCloud returned no content$quotaHint (risk token may be stale)"))
                return@flow
            }
            emit(StreamEvent(type = "finish", finishReason = "stop"))
        } catch (e: Exception) {
            Log.w(TAG, "QwenCloud call failed", e)
            emit(StreamEvent(type = "error", error = "QwenCloud: ${e.message}"))
        }
    }.flowOn(Dispatchers.IO)

    private fun randomAnonId(): String {
        val chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        return (1..16).map { chars.random() }.joinToString("")
    }

    private fun cornerstone(anon: String): JSONObject {
        return JSONObject()
            .put("domain", "www.qwencloud.com")
            .put("consoleSite", "QWENCLOUD")
            .put("console", "ONE_CONSOLE")
            .put("xsp_lang", "en-US")
            .put("protocol", "V2")
            .put("productCode", "p_efm")
            .put("X-Anonymous-Id", anon)
    }

    private fun rpc(riskToken: String, anon: String, api: String, data: JSONObject): JSONObject {
        val params = JSONObject()
            .put("Api", api)
            .put("Data", JSONObject(data.toString()).put("cornerstoneParam", cornerstone(anon)))
            .put("V", "1.0")
        val fields = mapOf(
            "product" to "sfm_bailian",
            "action" to "IntlBroadScopeAspnGateway",
            "sec_token" to "",
            "region" to "ap-southeast-1",
            "params" to params.toString()
        )
        // Query params mirror the form body (same as the web playground).
        val query = "product=sfm_bailian&action=IntlBroadScopeAspnGateway&api=" +
            java.net.URLEncoder.encode(api, "UTF-8")
        val headers = mapOf(
            "Origin" to "https://www.qwencloud.com",
            "Referer" to PAGE_URL,
            "Accept" to "application/json, text/plain, */*",
            "User-Agent" to UA_126,
            "bx-umidtoken" to riskToken,
            "x-anonymous-id" to anon
        )
        val connection = ProxyHttp.postForm("$DATA_BASE/data/api.json?$query", fields, headers)
        try {
            val code = connection.responseCode
            if (code != 200) {
                val body = connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText()?.take(200)
                throw RuntimeException("RPC $api HTTP $code: $body")
            }
            val outer = JSONObject(connection.inputStream.bufferedReader(Charsets.UTF_8).readText())
            val inner = outer.optJSONObject("data")?.optJSONObject("DataV2")?.optJSONObject("data")
                ?: throw RuntimeException("RPC $api bad envelope")
            if (inner.optString("codeEnum").isNotBlank() && inner.optString("codeEnum") != "SUCCESS") {
                throw RuntimeException("RPC $api error ${inner.optString("codeEnum")}: ${inner.optString("message").take(200)}")
            }
            val payload = inner.optJSONObject("data") ?: inner
            if (payload.optBoolean("success", true).not()) {
                throw RuntimeException("RPC $api failed")
            }
            return payload
        } finally {
            connection.disconnect()
        }
    }

    /** Cookie warmup: GET the playground page like a browser (mirrors Neb). */
    private fun warmup(riskToken: String, anon: String) {
        var connection: HttpURLConnection? = null
        try {
            connection = URL(PAGE_URL).openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 30000
            connection.readTimeout = 30000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", UA_126)
            connection.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            connection.setRequestProperty("Origin", "https://www.qwencloud.com")
            connection.setRequestProperty("Referer", PAGE_URL)
            connection.setRequestProperty("bx-umidtoken", riskToken)
            connection.setRequestProperty("x-anonymous-id", anon)
            try {
                connection.inputStream.use { it.readBytes() }
            } catch (_: Exception) {
                try { connection.errorStream?.close() } catch (_: Exception) { }
            }
        } catch (e: Exception) {
            Log.w(TAG, "QwenCloud warmup failed", e)
        } finally {
            try { connection?.disconnect() } catch (_: Exception) { }
        }
    }

    /** Trial quota (used/limit), or null when unreachable — mirrors Neb quota(). */
    private fun quota(riskToken: String, anon: String): Pair<Int, Int>? {
        return try {
            val info = rpc(riskToken, anon, UMID_API, JSONObject())
            val data = info.optJSONObject("data") ?: info
            Pair(data.optInt("xUmidNumber", -1), data.optInt("limit", -1))
        } catch (_: Exception) {
            null
        }
    }

    private fun openTab(riskToken: String, anon: String, model: String, label: String): Pair<String, String> {
        val sess = rpc(
            riskToken, anon, SESSION_CREATE_API,
            JSONObject().put("session", JSONObject().put("bizId", "").put("label", label).put("bizType", "TextGeneration"))
        )
        val sessionId = sess.optString("sessionId").ifBlank {
            sess.optJSONObject("data")?.optString("sessionId").orEmpty()
        }
        val tab = rpc(
            riskToken, anon, TAB_CREATE_API,
            JSONObject().put("sessionTabDTO", JSONObject().put("sessionId", sessionId).put("modelId", model))
        )
        val tabCode = tab.optString("code").ifBlank {
            tab.optJSONObject("data")?.optString("code").orEmpty()
        }
        if (sessionId.isBlank() || tabCode.isBlank()) throw RuntimeException("could not open chat tab")
        return sessionId to tabCode
    }

    private suspend fun streamPredict(
        riskToken: String,
        anon: String,
        model: String,
        sessionId: String,
        tabCode: String,
        prompt: String,
        systemPrompt: String,
        onDelta: suspend (String, String) -> Unit
    ) {
        val tok = rpc(riskToken, anon, TOKEN_API, JSONObject().put("source", ""))
        val accessToken = tok.optString("accessToken").ifBlank {
            tok.optJSONObject("data")?.optString("accessToken").orEmpty()
        }
        if (accessToken.isBlank()) throw RuntimeException("could not mint access token")
        val thinking = model != "qwen-flash" && model != "qwen3-coder-flash"
        val modelParam = JSONObject()
            .put("top_p", 0.8)
            .put("temperature", 0.7)
            .put("enable_search", false)
            .put("enable_thinking", thinking)
            .put("thinking_budget", 4000)
            .put("result_format", "message")
        if (systemPrompt.isNotBlank()) modelParam.put("systemMessage", systemPrompt.take(8000))
        val typeIds = org.json.JSONArray()
        if (model == "qwen3.8-max") typeIds.put("Reasoning").put("VU").put("TG")
        else {
            if (thinking) typeIds.put("Reasoning")
            typeIds.put("TG")
        }
        val predictRequest = JSONObject()
            .put("modelId", model)
            .put("sessionId", sessionId)
            .put("tabCode", tabCode)
            .put("contentList", org.json.JSONArray().put(JSONObject().put("type", "text").put("content", prompt)))
            .put("predictConfig", JSONObject().put("modelParam", modelParam).put("chatType", "t2t"))
            .put("reGenerate", false)
            .put("chatLogCode", UUID.randomUUID().toString().replace("-", ""))
            .put("modelTypeIds", typeIds)
            .put("isAiCenterRequest", false)
        val inner = JSONObject()
            .put("Api", PREDICT_API)
            .put("Data", JSONObject().put("predictRequest", predictRequest).put("cornerstoneParam", cornerstone(anon)))
            .put("V", "1.0")
        val body = JSONObject()
            .put("messageId", UUID.randomUUID().toString().replace("-", ""))
            .put("data", org.json.JSONArray().put(JSONObject().put("type", "JSON_TEXT").put("value", inner.toString())))

        val url = URL("$STREAM_BASE/sse/console4Json/$accessToken")
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.connectTimeout = 30000
        connection.readTimeout = 180000
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("Accept", "text/event-stream")
        connection.setRequestProperty("Origin", "https://www.qwencloud.com")
        connection.setRequestProperty("Referer", PAGE_URL)
        connection.setRequestProperty("User-Agent", UA_126)
        connection.setRequestProperty("bx-umidtoken", riskToken)
        connection.setRequestProperty("x-anonymous-id", anon)
        connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(body.toString()) }
        try {
            if (connection.responseCode == 401) throw RuntimeException("access token rejected (401)")
            if (connection.responseCode != 200) throw RuntimeException("SSE HTTP ${connection.responseCode}")
            var prevAnswer = ""
            var prevReasoning = ""
            val reader = connection.inputStream.bufferedReader(Charsets.UTF_8)
            try {
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val trimmed = (line ?: continue).trim()
                    if (!trimmed.startsWith("data:")) continue
                    val raw = trimmed.removePrefix("data:").trim()
                    if (raw.isEmpty()) continue
                    if (raw == "[DONE]") break
                    val outerEv = try { JSONObject(raw) } catch (_: Exception) { continue }
                    val arr = outerEv.optJSONArray("data") ?: continue
                    if (arr.length() == 0) continue
                    val frame = try {
                        JSONObject(arr.optJSONObject(0)?.optString("value").orEmpty())
                    } catch (_: Exception) {
                        continue
                    }
                    if (!frame.optBoolean("success", true)) {
                        val msg = frame.optString("message", frame.optString("error", "predict failed")).take(200)
                        throw RuntimeException("QwenCloud predict error: $msg")
                    }
                    val messageList = frame.optJSONObject("data")?.optJSONArray("messageList") ?: continue
                    for (i in 0 until messageList.length()) {
                        val msg = messageList.optJSONObject(i) ?: continue
                        if (msg.optString("role") != "assistant") continue
                        val contentList = msg.optJSONArray("contentList") ?: continue
                        // Index parts by jsonPath, resolve each part's type.
                        val parts = mutableMapOf<Int, JSONObject>()
                        for (j in 0 until contentList.length()) {
                            val p = contentList.optJSONObject(j) ?: continue
                            val segs = p.optString("jsonPath").trim('/').split("/")
                            if (segs.size == 3 && segs[0] == "contentList" && segs[1].toIntOrNull() != null) {
                                val idx = segs[1].toInt()
                                val holder = parts.getOrPut(idx) { JSONObject() }
                                holder.put(segs[2], p.optString("content"))
                            }
                        }
                        val types = mutableMapOf<Int, String>()
                        for (j in 0 until contentList.length()) {
                            val p = contentList.optJSONObject(j) ?: continue
                            val m = Regex("/contentList/(\\d+)/type").find(p.optString("jsonPath"))
                            if (m != null) types[m.groupValues[1].toInt()] = p.optString("content")
                        }
                        for (idx in parts.keys.sorted()) {
                            val textVal = parts[idx]?.optString("content").orEmpty()
                            val ptype = types[idx].orEmpty()
                            if (idx == 0 && ptype == "DeepThink") {
                                val delta = if (textVal.startsWith(prevReasoning)) textVal.removePrefix(prevReasoning) else textVal
                                prevReasoning = textVal
                                if (delta.isBlank()) continue
                                onDelta("thinking", delta)
                            } else if (ptype == "Text" || ptype == "text" || ptype.isEmpty()) {
                                val delta = if (textVal.startsWith(prevAnswer)) textVal.removePrefix(prevAnswer) else textVal
                                prevAnswer = textVal
                                if (delta.isBlank()) continue
                                onDelta("text", delta)
                            }
                        }
                    }
                }
            } finally {
                try { reader.close() } catch (_: Exception) { }
            }
        } finally {
            connection.disconnect()
        }
    }
}
