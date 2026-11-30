package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

enum class ApiProviderType(
    val id: String,
    val label: String,
    val badge: String,
    val videoCode: String,
    val defaultBaseUrl: String = "",
    val portalUrl: String = ""
) {
    AUTO(
        id = "auto",
        label = "Otomatis",
        badge = "AUTO",
        videoCode = "AUTO"
    ),
    KIE_AI(
        id = "kie_ai",
        label = "Kie.ai",
        badge = "KIE.AI",
        videoCode = "KIE",
        defaultBaseUrl = StudioIntegrationConfig.DEFAULT_KIE_BASE_URL,
        portalUrl = "https://kie.ai/api-key"
    ),
    SUNO_API(
        id = "suno_api",
        label = "Suno API",
        badge = "SUNO API",
        videoCode = "SUNO",
        defaultBaseUrl = StudioIntegrationConfig.DEFAULT_SUNO_BASE_URL,
        portalUrl = "https://sunoapi.org"
    ),
    FAL_AI(
        id = "fal_ai",
        label = "fal.ai",
        badge = "FAL.AI",
        videoCode = "FAL",
        defaultBaseUrl = StudioIntegrationConfig.DEFAULT_FAL_BASE_URL,
        portalUrl = "https://fal.ai/dashboard/keys"
    ),
    REPLICATE(
        id = "replicate",
        label = "Replicate",
        badge = "REPLICATE",
        videoCode = "REP",
        defaultBaseUrl = StudioIntegrationConfig.DEFAULT_REPLICATE_BASE_URL,
        portalUrl = "https://replicate.com/account/api-tokens"
    ),
    AIML_API(
        id = "aiml_api",
        label = "AI/ML API",
        badge = "AI/ML API",
        videoCode = "AIML",
        defaultBaseUrl = StudioIntegrationConfig.DEFAULT_AIML_BASE_URL,
        portalUrl = "https://aimlapi.com/app/keys"
    ),
    RUNWAY(
        id = "runway",
        label = "Runway",
        badge = "RUNWAY",
        videoCode = "RNWY",
        defaultBaseUrl = StudioIntegrationConfig.DEFAULT_RUNWAY_BASE_URL,
        portalUrl = "https://dev.runwayml.com"
    ),
    MUSICAPI(
        id = "musicapi",
        label = "MusicAPI.ai",
        badge = "MUSICAPI",
        videoCode = "MUSAPI",
        defaultBaseUrl = StudioIntegrationConfig.DEFAULT_MUSICAPI_BASE_URL,
        portalUrl = "https://musicapi.ai"
    ),
    PIAPI(
        id = "piapi",
        label = "PiAPI",
        badge = "PIAPI",
        videoCode = "PIAPI",
        defaultBaseUrl = StudioIntegrationConfig.DEFAULT_PIAPI_BASE_URL,
        portalUrl = "https://piapi.ai/workspace"
    ),
    ELEVENLABS(
        id = "elevenlabs",
        label = "ElevenLabs",
        badge = "ELEVENLABS",
        videoCode = "11L",
        defaultBaseUrl = StudioIntegrationConfig.DEFAULT_ELEVENLABS_BASE_URL,
        portalUrl = "https://elevenlabs.io/app/settings/api-keys"
    );

    companion object {
        val concreteProviders: List<ApiProviderType>
            get() = entries.filter { it != AUTO }

        fun fromAny(raw: String?): ApiProviderType = when (raw?.trim()?.lowercase()) {
            "kie", "kie_ai", "kie.ai", "kie ai" -> KIE_AI
            "suno", "suno_api", "sunoapi", "suno.org" -> SUNO_API
            "fal", "fal_ai", "fal.ai", "falai" -> FAL_AI
            "rep", "replicate", "replicate.com" -> REPLICATE
            "aiml", "aiml_api", "aimlapi", "ai/ml", "ai/ml api", "ai_ml" -> AIML_API
            "rnwy", "runway", "runwayml", "runway_api", "runway ml" -> RUNWAY
            "musapi", "musicapi", "musicapi.ai", "music_api" -> MUSICAPI
            "piapi", "pi_api", "piapi.ai" -> PIAPI
            "11l", "elevenlabs", "eleven_labs", "elevenlabs.io", "eleven labs" -> ELEVENLABS
            else -> AUTO
        }
    }
}

data class StoredApiKey(
    val key: String,
    val provider: ApiProviderType = ApiProviderType.KIE_AI,
    val label: String = "",
    val lastCredits: Double? = null,
    val statusNote: String = "Siap digunakan",
    val isError: Boolean = false,
    val lastCheckedAtMs: Long = 0L
)

data class StudioIntegrationConfig(
    val keys: List<StoredApiKey> = emptyList(),
    val providerMode: String = "auto",
    val kieBaseUrl: String = DEFAULT_KIE_BASE_URL,
    val sunoBaseUrl: String = DEFAULT_SUNO_BASE_URL,
    val providerBaseUrls: Map<String, String> = emptyMap(),
    val cfDomain: String = DEFAULT_CF_DOMAIN,
    val cfWorkerUrl: String = DEFAULT_CF_WORKER_URL,
    val cfApiToken: String = "",
    val cfAccountId: String = "",
    val cfDeployScriptName: String = DEFAULT_CF_DEPLOY_SCRIPT,
    val activeProfileEmail: String = "",
    val savedProfileEmails: List<String> = emptyList(),
    val geminiCaptionKey: String = "",
    val openAiApiKey: String = "",
    val appThemeId: String = "kangbas_classic",
    val appBackdropMode: String = "balanced"
) {
    val activeKeyCount: Int
        get() = keys.count { !it.isError && (it.lastCredits == null || it.lastCredits > 0.0) }

    val totalKnownCredits: Double?
        get() {
            val activeNumeric = keys
                .filter { !it.isError }
                .mapNotNull { it.lastCredits }
            return if (activeNumeric.isEmpty()) null else activeNumeric.sum()
        }

    val totalAllCredits: Double?
        get() = totalKnownCredits

    val kieCreditsTotal: Double?
        get() {
            val vals = keys
                .filter { !it.isError && (it.provider == ApiProviderType.KIE_AI || it.provider == ApiProviderType.AUTO) }
                .mapNotNull { it.lastCredits }
            return if (vals.isEmpty()) null else vals.sum()
        }

    val sunoCreditsTotal: Double?
        get() {
            val vals = keys
                .filter { !it.isError && it.provider == ApiProviderType.SUNO_API }
                .mapNotNull { it.lastCredits }
            return if (vals.isEmpty()) null else vals.sum()
        }

    val combinedKieAndSunoCredits: Double?
        get() {
            val vals = keys
                .filter {
                    !it.isError && (
                        it.provider == ApiProviderType.KIE_AI ||
                            it.provider == ApiProviderType.SUNO_API ||
                            it.provider == ApiProviderType.AUTO
                        )
                }
                .mapNotNull { it.lastCredits }
            return if (vals.isEmpty()) null else vals.sum()
        }

    fun creditsForProvider(provider: ApiProviderType): Double? {
        val vals = keys
            .filter { !it.isError && it.provider == provider }
            .mapNotNull { it.lastCredits }
        return if (vals.isEmpty()) null else vals.sum()
    }

    fun providerCreditSummaries(): List<Triple<ApiProviderType, Int, Double?>> {
        return ApiProviderType.entries
            .filter { prov -> keys.any { it.provider == prov } }
            .map { prov ->
                val provKeys = keys.filter { it.provider == prov }
                val activeNumeric = provKeys.filter { !it.isError }.mapNotNull { it.lastCredits }
                val sumOrNull = if (activeNumeric.isEmpty()) null else activeNumeric.sum()
                Triple(prov, provKeys.size, sumOrNull)
            }
    }

    fun baseUrlFor(provider: ApiProviderType): String {
        return when (provider) {
            ApiProviderType.KIE_AI, ApiProviderType.AUTO ->
                kieBaseUrl.trim().trimEnd('/').ifBlank { DEFAULT_KIE_BASE_URL }
            ApiProviderType.SUNO_API ->
                sunoBaseUrl.trim().trimEnd('/').ifBlank { DEFAULT_SUNO_BASE_URL }
            else ->
                providerBaseUrls[provider.id]?.trim()?.trimEnd('/')
                    ?.ifBlank { provider.defaultBaseUrl }
                    ?: provider.defaultBaseUrl
        }
    }

    val hasUncheckedKeys: Boolean
        get() = keys.any { it.lastCheckedAtMs == 0L }

    companion object {
        const val DEFAULT_KIE_BASE_URL = "https://api.kie.ai"
        const val DEFAULT_SUNO_BASE_URL = "https://api.sunoapi.org"
        const val DEFAULT_FAL_BASE_URL = "https://api.fal.ai"
        const val DEFAULT_REPLICATE_BASE_URL = "https://api.replicate.com"
        const val DEFAULT_AIML_BASE_URL = "https://api.aimlapi.com"
        const val DEFAULT_RUNWAY_BASE_URL = "https://api.dev.runwayml.com"
        const val DEFAULT_MUSICAPI_BASE_URL = "https://api.musicapi.ai"
        const val DEFAULT_PIAPI_BASE_URL = "https://api.piapi.ai"
        const val DEFAULT_ELEVENLABS_BASE_URL = "https://api.elevenlabs.io"
        const val DEFAULT_CF_DOMAIN = "kangbas.my.id"
        const val DEFAULT_CF_WORKER_URL = "https://kilatmail.kangbas9411.workers.dev"
        const val DEFAULT_CF_DEPLOY_SCRIPT = "kangbas-studio"
    }
}

data class KieChatMessagePayload(
    val role: String,
    val content: String
)

sealed interface KieChatCompletionResult {
    data class Success(
        val replyText: String,
        val modelUsed: String,
        val keyMasked: String,
        val attemptedKeyCount: Int
    ) : KieChatCompletionResult

    data class Failure(
        val message: String,
        val noKeysConfigured: Boolean = false
    ) : KieChatCompletionResult
}

class StudioIntegrationRepository private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val creditCheckMutex = Mutex()

    private val _config = MutableStateFlow(loadConfig())
    val config: StateFlow<StudioIntegrationConfig> = _config.asStateFlow()

    @Volatile
    private var lastDebouncedRefreshMs: Long = 0L

    @Volatile
    private var lastCompletedRefreshMs: Long = 0L

    init {
        if (_config.value.keys.isNotEmpty()) {
            repoScope.launch {
                refreshCreditsDebounced()
            }
        }
    }

    data class ParsedKeyCandidate(
        val key: String,
        val providerHint: ApiProviderType,
        val isGemini: Boolean = false,
        val isOpenAi: Boolean = false
    )

    data class BulkKeyAddResult(
        val added: Int,
        val duplicates: Int,
        val geminiSaved: Int = 0,
        val openAiSaved: Int = 0
    )

    fun smartParseBulkKeys(
        rawKeysInput: String,
        defaultProvider: ApiProviderType
    ): List<ParsedKeyCandidate> = parseBulkKeys(rawKeysInput, defaultProvider)

    fun addKeysSmart(
        rawKeysInput: String,
        provider: ApiProviderType,
        optionalLabel: String
    ): BulkKeyAddResult {
        val parsed = smartParseBulkKeys(rawKeysInput, provider)
        if (parsed.isEmpty()) return BulkKeyAddResult(0, 0, 0, 0)

        val current = _config.value
        val existingSet = current.keys.map { it.key }.toMutableSet()
        val updatedKeys = current.keys.toMutableList()
        var added = 0
        var duplicates = 0
        var geminiSaved = 0
        var openAiSaved = 0
        var latestGemini = current.geminiCaptionKey
        var latestOpenAi = current.openAiApiKey

        parsed.forEach { candidate ->
            if (candidate.isGemini) {
                if (latestGemini != candidate.key) {
                    latestGemini = candidate.key
                    geminiSaved++
                } else {
                    duplicates++
                }
            } else if (candidate.isOpenAi) {
                if (latestOpenAi != candidate.key) {
                    latestOpenAi = candidate.key
                    openAiSaved++
                } else {
                    duplicates++
                }
            } else if (existingSet.contains(candidate.key)) {
                duplicates++
            } else {
                existingSet.add(candidate.key)
                updatedKeys.add(
                    0,
                    StoredApiKey(
                        key = candidate.key,
                        provider = candidate.providerHint,
                        label = optionalLabel.trim(),
                        statusNote = if (candidate.providerHint == ApiProviderType.AUTO) {
                            "Menunggu deteksi otomatis..."
                        } else {
                            "Siap digunakan (${candidate.providerHint.label})"
                        }
                    )
                )
                added++
            }
        }

        if (added > 0 || latestGemini != current.geminiCaptionKey || latestOpenAi != current.openAiApiKey) {
            saveConfig(
                current.copy(
                    keys = updatedKeys,
                    geminiCaptionKey = latestGemini,
                    openAiApiKey = latestOpenAi
                )
            )
            if (added > 0) {
                repoScope.launch {
                    refreshCreditsDebounced()
                }
            }
        }
        return BulkKeyAddResult(added = added, duplicates = duplicates, geminiSaved = geminiSaved, openAiSaved = openAiSaved)
    }

    fun addKeys(
        rawKeysInput: String,
        provider: ApiProviderType,
        optionalLabel: String
    ): Pair<Int, Int> {
        val result = addKeysSmart(rawKeysInput, provider, optionalLabel)
        return result.added to result.duplicates
    }

    fun removeKey(keyValue: String) {
        val current = _config.value
        saveConfig(current.copy(keys = current.keys.filterNot { it.key == keyValue }))
    }

    fun clearFailedOrEmptyKeys(): Int {
        val current = _config.value
        val kept = current.keys.filterNot { it.isError || (it.lastCredits != null && it.lastCredits <= 0.0) }
        val removed = current.keys.size - kept.size
        if (removed > 0) {
            saveConfig(current.copy(keys = kept))
        }
        return removed
    }

    fun clearAllKeys() {
        val current = _config.value
        saveConfig(current.copy(keys = emptyList()))
    }

    fun switchProfileEmail(rawEmail: String): String {
        val current = _config.value
        val normalized = rawEmail.trim().lowercase()
        val updatedEmails = if (normalized.isNotEmpty() && !current.savedProfileEmails.contains(normalized)) {
            listOf(normalized) + current.savedProfileEmails
        } else {
            current.savedProfileEmails
        }
        saveConfig(
            current.copy(
                activeProfileEmail = normalized,
                savedProfileEmails = updatedEmails
            )
        )
        return normalized
    }

    fun updateGeminiCaptionKey(rawKey: String) {
        val current = _config.value
        saveConfig(current.copy(geminiCaptionKey = rawKey.trim()))
    }

    fun updateOpenAiApiKey(rawKey: String) {
        val current = _config.value
        saveConfig(current.copy(openAiApiKey = rawKey.trim()))
    }

    fun updateSettings(
        providerMode: String,
        kieBaseUrl: String,
        sunoBaseUrl: String,
        cfDomain: String,
        cfWorkerUrl: String,
        cfApiToken: String,
        activeProfileEmail: String,
        geminiCaptionKey: String,
        openAiApiKey: String = _config.value.openAiApiKey,
        providerBaseUrls: Map<String, String> = _config.value.providerBaseUrls
    ) {
        val current = _config.value
        val normalizedDomain = cfDomain.trim().ifBlank { StudioIntegrationConfig.DEFAULT_CF_DOMAIN }
        val normalizedWorker = cfWorkerUrl.trim().trimEnd('/').ifBlank { StudioIntegrationConfig.DEFAULT_CF_WORKER_URL }
        val normalizedEmail = activeProfileEmail.trim().lowercase()
        val updatedEmails = if (normalizedEmail.isNotEmpty() && !current.savedProfileEmails.contains(normalizedEmail)) {
            listOf(normalizedEmail) + current.savedProfileEmails
        } else {
            current.savedProfileEmails
        }
        val cleanedExtraUrls = providerBaseUrls.mapValues { (k, v) ->
            val trimmed = v.trim().trimEnd('/')
            trimmed.ifBlank { ApiProviderType.fromAny(k).defaultBaseUrl }
        }
        saveConfig(
            current.copy(
                providerMode = providerMode.ifBlank { "auto" },
                kieBaseUrl = kieBaseUrl.trim().trimEnd('/').ifBlank { StudioIntegrationConfig.DEFAULT_KIE_BASE_URL },
                sunoBaseUrl = sunoBaseUrl.trim().trimEnd('/').ifBlank { StudioIntegrationConfig.DEFAULT_SUNO_BASE_URL },
                providerBaseUrls = cleanedExtraUrls,
                cfDomain = normalizedDomain,
                cfWorkerUrl = normalizedWorker,
                cfApiToken = cfApiToken.trim(),
                activeProfileEmail = normalizedEmail,
                savedProfileEmails = updatedEmails,
                geminiCaptionKey = geminiCaptionKey.trim(),
                openAiApiKey = openAiApiKey.trim()
            )
        )
    }

    suspend fun checkSingleKeyCredit(keyValue: String): StoredApiKey? {
        val current = _config.value
        val target = current.keys.firstOrNull { it.key == keyValue } ?: return null
        val checked = probeKeyCredit(target, current, allowAutoDetect = true)
        val latest = _config.value
        val updatedList = latest.keys.map { if (it.key == keyValue) checked else it }
        saveConfig(latest.copy(keys = sortKeysByHealth(updatedList)))
        return checked
    }

    suspend fun refreshCreditsDebounced() {
        val now = System.currentTimeMillis()
        if (now - lastDebouncedRefreshMs < 2_000L && !_config.value.hasUncheckedKeys) return
        lastDebouncedRefreshMs = now
        if (_config.value.keys.isNotEmpty()) {
            checkAllKeyCredits()
        }
    }

    suspend fun refreshCreditsIfStale(maxAgeMs: Long = 45_000L) {
        val cfg = _config.value
        if (cfg.keys.isEmpty()) return
        val now = System.currentTimeMillis()
        if (cfg.hasUncheckedKeys || now - lastCompletedRefreshMs >= maxAgeMs) {
            refreshCreditsDebounced()
        }
    }

    suspend fun checkAllKeyCredits(allowAutoDetect: Boolean = true): String = creditCheckMutex.withLock {
        val snapshot = _config.value
        if (snapshot.keys.isEmpty()) {
            return@withLock "Belum ada API Key tersimpan."
        }
        val checkedByKey = coroutineScope {
            snapshot.keys.map { item ->
                async {
                    item.key to probeKeyCredit(
                        item = item,
                        config = snapshot,
                        allowAutoDetect = allowAutoDetect || item.provider == ApiProviderType.AUTO
                    )
                }
            }.awaitAll().toMap()
        }
        // Merge safely against _config.value in case another key was added while probing
        val latest = _config.value
        val mergedList = latest.keys.map { existing ->
            checkedByKey[existing.key] ?: existing
        }
        val sorted = sortKeysByHealth(mergedList)
        saveConfig(latest.copy(keys = sorted))
        lastCompletedRefreshMs = System.currentTimeMillis()

        val activeCount = sorted.count { !it.isError && (it.lastCredits == null || it.lastCredits > 0.0) }
        val total = sorted.filter { !it.isError }.mapNotNull { it.lastCredits }.sum()
        val hasNumeric = sorted.any { !it.isError && it.lastCredits != null }
        val providerSummary = sorted
            .filter { !it.isError && it.provider != ApiProviderType.AUTO }
            .groupingBy { it.provider.label }
            .eachCount()
            .entries
            .joinToString(", ") { "${it.value} ${it.key}" }
        val provSuffix = if (providerSummary.isNotEmpty()) " ($providerSummary)" else ""
        return@withLock if (hasNumeric) {
            "$activeCount/${sorted.size} kunci aktif$provSuffix • Total kredit: ${formatCredits(total)}"
        } else {
            "$activeCount/${sorted.size} kunci berhasil dicek$provSuffix."
        }
    }

    suspend fun sendGeminiRestCompletion(
        prompt: String,
        systemInstruction: String = "",
        jsonMode: Boolean = false,
        temperature: Float = 0.4f,
        maxOutputTokens: Int = 2048,
        mediaBase64: String = "",
        mimeType: String = ""
    ): KieChatCompletionResult = withContext(Dispatchers.IO) {
        val cleanKey = _config.value.geminiCaptionKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext KieChatCompletionResult.Failure(
                message = "Gemini API Key belum diisi.",
                noKeysConfigured = true
            )
        }

        val modelsToTry = listOf("gemini-3.8-flash", "gemini-2.5-flash", "gemini-2.0-flash")
        var lastError = "Gagal menghubungi Gemini API."
        val encodedKey = java.net.URLEncoder.encode(cleanKey, "UTF-8")
        val isVertexExpressKey = cleanKey.startsWith("AQ.")

        for (modelId in modelsToTry) {
            val endpointsToTry = if (isVertexExpressKey) {
                listOf(
                    "https://aiplatform.googleapis.com/v1/publishers/google/models/$modelId:generateContent?key=$encodedKey",
                    "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$encodedKey"
                )
            } else {
                listOf(
                    "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$encodedKey",
                    "https://aiplatform.googleapis.com/v1/publishers/google/models/$modelId:generateContent?key=$encodedKey"
                )
            }

            for (endpoint in endpointsToTry) {
                var conn: HttpURLConnection? = null
                try {
                    val partsArr = JSONArray()
                    if (mediaBase64.isNotBlank()) {
                        partsArr.put(
                            JSONObject().put(
                                "inline_data",
                                JSONObject().apply {
                                    put("mime_type", mimeType.ifBlank { "application/octet-stream" })
                                    put("data", mediaBase64)
                                }
                            )
                        )
                    }
                    partsArr.put(JSONObject().put("text", prompt))

                    val payload = JSONObject().apply {
                        if (systemInstruction.isNotBlank()) {
                            put(
                                "system_instruction",
                                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
                            )
                        }
                        put("contents", JSONArray().put(JSONObject().put("parts", partsArr)))
                        put(
                            "generationConfig",
                            JSONObject().apply {
                                put("temperature", temperature.toDouble())
                                put("maxOutputTokens", maxOutputTokens)
                                if (jsonMode) {
                                    put("responseMimeType", "application/json")
                                }
                            }
                        )
                    }.toString()

                    conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        doOutput = true
                        connectTimeout = 20_000
                        readTimeout = 60_000
                        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                        setRequestProperty("Accept", "application/json")
                        setRequestProperty("x-goog-api-key", cleanKey)
                    }
                    conn.outputStream.use { os ->
                        os.write(payload.toByteArray(Charsets.UTF_8))
                        os.flush()
                    }
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val rawBody = stream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } }.orEmpty()
                    val json = runCatching { JSONObject(rawBody) }.getOrNull()

                    if (code in 200..299 && json != null) {
                        val reply = json.optJSONArray("candidates")
                            ?.optJSONObject(0)
                            ?.optJSONObject("content")
                            ?.optJSONArray("parts")
                            ?.let { pArr ->
                                buildString {
                                    for (i in 0 until pArr.length()) {
                                        append(pArr.optJSONObject(i)?.optString("text").orEmpty())
                                    }
                                }.trim()
                            }
                            .orEmpty()
                        if (reply.isNotEmpty()) {
                            return@withContext KieChatCompletionResult.Success(
                                replyText = reply,
                                modelUsed = "$modelId (Gemini Key)",
                                keyMasked = maskKey(cleanKey),
                                attemptedKeyCount = 1
                            )
                        }
                    }
                    lastError = extractApiErrorMessage(HttpResult(ok = false, code = code, json = json, error = rawBody.take(180)))
                } catch (e: Exception) {
                    lastError = e.localizedMessage ?: "Jaringan Gemini bermasalah"
                } finally {
                    conn?.disconnect()
                }
            }
        }

        KieChatCompletionResult.Failure(
            message = "Gemini Key error: $lastError",
            noKeysConfigured = false
        )
    }

    suspend fun sendGeminiStudioChatCompletion(
        history: List<KieChatMessagePayload>
    ): KieChatCompletionResult = withContext(Dispatchers.IO) {
        val systemLines = history.filter { it.role.equals("system", ignoreCase = true) }
            .joinToString("\n") { it.content }
            .ifBlank {
                "Kamu adalah asisten AI Kangbas Studio. Jawab dalam bahasa Indonesia yang jelas, akurat, terstruktur, dan langsung membantu."
            }
        val convo = history.filter { !it.role.equals("system", ignoreCase = true) }.takeLast(16)
        val promptText = buildString {
            convo.forEach { msg ->
                val speaker = if (msg.role.equals("user", ignoreCase = true)) "Pengguna" else "Asisten"
                append(speaker).append(": ").append(msg.content).append("\n\n")
            }
            append("Asisten:")
        }

        // 1. If user explicitly saved Gemini API Key (AIza... or AQ...), prioritize direct Gemini API first so behavior matches Gemini AI
        var restError = ""
        if (_config.value.geminiCaptionKey.isNotBlank()) {
            when (val restResult = sendGeminiRestCompletion(prompt = promptText, systemInstruction = systemLines)) {
                is KieChatCompletionResult.Success -> return@withContext restResult
                is KieChatCompletionResult.Failure -> restError = restResult.message
            }
        }

        // 2. Try Firebase AI Logic (built-in Gemini from app/Google auth)
        var firebaseError = ""
        for (fbModelName in listOf("gemini-3.8-flash", "gemini-2.5-flash")) {
            try {
                val model = Firebase.ai.generativeModel(
                    modelName = fbModelName,
                    systemInstruction = content { text(systemLines) }
                )
                val response = model.generateContent(promptText)
                val reply = response.text?.trim().orEmpty()
                if (reply.isNotEmpty()) {
                    return@withContext KieChatCompletionResult.Success(
                        replyText = reply,
                        modelUsed = "Gemini AI ($fbModelName)",
                        keyMasked = "Google / Firebase",
                        attemptedKeyCount = 1
                    )
                }
            } catch (e: Exception) {
                firebaseError = e.localizedMessage.orEmpty()
            }
        }

        // 3. Fallback to active Kie.ai API key pool using Gemini / GPT model
        val kieResult = sendKieChatInternal(history = history, requestedModel = "gemini-3-8-flash-openai", allowGeminiFallback = false)
        if (kieResult is KieChatCompletionResult.Success) {
            return@withContext kieResult
        }

        val kieFail = kieResult as? KieChatCompletionResult.Failure
        val errDetail = listOfNotNull(
            restError.takeIf { it.isNotBlank() },
            kieFail?.takeIf { !it.noKeysConfigured }?.message,
            firebaseError.takeIf { it.isNotBlank() }
        ).joinToString(" | ").ifBlank {
            kieFail?.message ?: "Gemini AI gagal merespons."
        }
        KieChatCompletionResult.Failure(
            message = "Gemini AI gagal: $errDetail",
            noKeysConfigured = _config.value.keys.isEmpty() && _config.value.geminiCaptionKey.isBlank()
        )
    }

    suspend fun sendOpenAiDirectChatCompletion(
        history: List<KieChatMessagePayload>,
        requestedModel: String = "gpt-4o-mini"
    ): KieChatCompletionResult = withContext(Dispatchers.IO) {
        val openAiKey = _config.value.openAiApiKey.trim()
        if (openAiKey.isEmpty()) {
            return@withContext KieChatCompletionResult.Failure(
                message = "OpenAI API Key (sk-...) belum diisi.",
                noKeysConfigured = true
            )
        }
        val cleanModel = when {
            requestedModel.contains("4o-mini", ignoreCase = true) -> "gpt-4o-mini"
            requestedModel.contains("4o", ignoreCase = true) -> "gpt-4o"
            requestedModel.contains("5", ignoreCase = true) -> "gpt-4o"
            else -> "gpt-4o-mini"
        }
        val messagesJson = JSONArray().apply {
            history.takeLast(18).forEach { msg ->
                put(JSONObject().apply {
                    put("role", msg.role)
                    put("content", msg.content)
                })
            }
        }
        val payload = JSONObject().apply {
            put("model", cleanModel)
            put("messages", messagesJson)
        }.toString()

        val res = httpPostJson(
            urlStr = "https://api.openai.com/v1/chat/completions",
            bodyJson = payload,
            bearerToken = openAiKey
        )
        val reply = if (res.ok && res.json != null) extractChatReplyText(res.json) else null
        if (!reply.isNullOrBlank()) {
            return@withContext KieChatCompletionResult.Success(
                replyText = reply,
                modelUsed = "ChatGPT ($cleanModel · OpenAI)",
                keyMasked = maskKey(openAiKey),
                attemptedKeyCount = 1
            )
        }
        KieChatCompletionResult.Failure(
            message = "OpenAI error: ${extractApiErrorMessage(res)}",
            noKeysConfigured = false
        )
    }

    suspend fun sendKieChatCompletion(
        history: List<KieChatMessagePayload>,
        model: String = "gpt-6.2-sol"
    ): KieChatCompletionResult = withContext(Dispatchers.IO) {
        val requestedModel = model.trim().ifBlank { "gpt-6.2-sol" }
        val lower = requestedModel.lowercase()
        if (lower.contains("studio ai") ||
            lower.startsWith("gemini")
        ) {
            return@withContext sendGeminiStudioChatCompletion(history)
        }
        if ((lower.contains("openai") || lower.contains("chatgpt")) && _config.value.openAiApiKey.isNotBlank()) {
            val directRes = sendOpenAiDirectChatCompletion(history = history, requestedModel = requestedModel)
            if (directRes is KieChatCompletionResult.Success) {
                return@withContext directRes
            }
        }
        val mappedModel = when {
            lower.contains("chatgpt · gpt-4o mini") -> "gpt-4o-mini"
            lower.contains("chatgpt · gpt-4o") -> "gpt-4o"
            lower.contains("chatgpt (openai)") -> "gpt-4o"
            else -> requestedModel
        }
        sendKieChatInternal(history = history, requestedModel = mappedModel, allowGeminiFallback = true)
    }

    private suspend fun sendKieChatInternal(
        history: List<KieChatMessagePayload>,
        requestedModel: String,
        allowGeminiFallback: Boolean
    ): KieChatCompletionResult = withContext(Dispatchers.IO) {
        val current = _config.value
        val kiePool = current.keys.filter {
            it.provider == ApiProviderType.KIE_AI || it.provider == ApiProviderType.AUTO
        }

        val activeCandidates = kiePool.filter {
            !it.isError && (it.lastCredits == null || it.lastCredits > 0.0)
        }.let { healthy ->
            sortKeysByHealth(healthy)
        }

        if (kiePool.isEmpty() || activeCandidates.isEmpty()) {
            if (allowGeminiFallback && current.geminiCaptionKey.isNotBlank()) {
                val systemLines = history.filter { it.role.equals("system", ignoreCase = true) }
                    .joinToString("\n") { it.content }
                val promptText = history.filter { !it.role.equals("system", ignoreCase = true) }
                    .takeLast(16)
                    .joinToString("\n\n") {
                        "${if (it.role.equals("user", true)) "Pengguna" else "Asisten"}: ${it.content}"
                    }
                val restRes = sendGeminiRestCompletion(prompt = promptText, systemInstruction = systemLines)
                if (restRes is KieChatCompletionResult.Success) return@withContext restRes
            }
            return@withContext if (kiePool.isEmpty()) {
                KieChatCompletionResult.Failure(
                    message = "Belum ada API Key Kie.ai yang tersimpan. Tambahkan kunci API di Pengaturan terlebih dahulu.",
                    noKeysConfigured = true
                )
            } else {
                KieChatCompletionResult.Failure(
                    message = "Semua API Key Kie.ai tidak aktif atau kreditnya habis. Perbarui atau cek saldo key di Pengaturan.",
                    noKeysConfigured = false
                )
            }
        }

        val base = current.kieBaseUrl.trimEnd('/')
        val messagesJson = JSONArray().apply {
            val hasSystem = history.any { it.role.equals("system", ignoreCase = true) }
            if (!hasSystem) {
                put(
                    JSONObject().apply {
                        put("role", "system")
                        put(
                            "content",
                            "Kamu adalah asisten AI Kangbas Studio. Jawab dalam bahasa Indonesia yang jelas, akurat, terstruktur, dan langsung membantu."
                        )
                    }
                )
            }
            history.takeLast(16).forEach { msg ->
                put(
                    JSONObject().apply {
                        put("role", msg.role)
                        put("content", msg.content)
                    }
                )
            }
        }

        fun chatPayload(modelName: String): String = JSONObject().apply {
            put("model", modelName)
            put("messages", messagesJson)
            put("stream", false)
        }.toString()

        val normalizedSlug = when (requestedModel.lowercase()) {
            "gpt-6.2-sol", "gpt-6-2-sol" -> "gpt-6-2-sol"
            "gpt-5.2", "gpt-5-2" -> "gpt-5-2"
            else -> requestedModel
        }

        val codexBody = JSONObject().apply {
            put("model", "gpt-6-2-sol")
            put("input", messagesJson)
            put("stream", false)
        }.toString()

        val standardFallbacks = listOf(
            "$base/gemini-3-8-flash-openai/v1/chat/completions" to chatPayload("gemini-3-8-flash-openai"),
            "$base/gemini-3-6-flash-openai/v1/chat/completions" to chatPayload("gemini-3-6-flash-openai"),
            "$base/gemini-3-flash/v1/chat/completions" to chatPayload("gemini-3-flash"),
            "$base/gemini-3-pro/v1/chat/completions" to chatPayload("gemini-3-pro"),
            "$base/gpt-5-2/v1/chat/completions" to chatPayload("gpt-5-2"),
            "$base/gemini-2.5-flash/v1/chat/completions" to chatPayload("gemini-2.5-flash"),
            "$base/codex/v1/responses" to codexBody,
            "$base/v1/chat/completions" to chatPayload("gpt-4o-mini"),
            "$base/v1/chat/completions" to chatPayload("gpt-4o"),
            "$base/v1/chat/completions" to chatPayload("deepseek-chat")
        )

        val endpointAttempts: List<Pair<String, String>> = when (normalizedSlug) {
            "gpt-6-2-sol" -> {
                listOf(
                    "$base/codex/v1/responses" to codexBody,
                    "$base/gpt-6-2-sol/v1/chat/completions" to chatPayload("gpt-6-2-sol"),
                    "$base/gpt-5-2/v1/chat/completions" to chatPayload("gpt-5-2")
                ) + standardFallbacks
            }
            "gpt-5-2" -> {
                listOf(
                    "$base/gpt-5-2/v1/chat/completions" to chatPayload("gpt-5-2"),
                    "$base/gpt-5.2/v1/chat/completions" to chatPayload("gpt-5.2"),
                    "$base/v1/chat/completions" to chatPayload("gpt-5-2")
                ) + standardFallbacks
            }
            else -> {
                listOf(
                    "$base/$normalizedSlug/v1/chat/completions" to chatPayload(normalizedSlug),
                    "$base/v1/chat/completions" to chatPayload(normalizedSlug)
                ) + standardFallbacks
            }
        }.distinctBy { "${it.first}|${it.second.take(64)}" }

        val failureNotes = mutableListOf<String>()
        var attempts = 0

        for (candidate in activeCandidates) {
            attempts++
            var lastErrForCandidate = "Gagal terhubung"
            var candidateQuotaOrAuthFailed = false
            var lastHttpCode = 0
            var lastApiCode = 200

            for ((endpoint, requestBody) in endpointAttempts) {
                val res = httpPostJson(
                    urlStr = endpoint,
                    bodyJson = requestBody,
                    bearerToken = candidate.key
                )

                val apiLevelCode = res.json?.optInt("code", 200) ?: 200
                val hasApiErrorObj = res.json?.has("error") == true && !res.json!!.isNull("error")
                val parsedReply = if (res.ok && res.json != null) {
                    extractChatReplyText(res.json)
                } else {
                    null
                }

                val isSuccess = res.ok && parsedReply != null &&
                    (res.json == null || !res.json.has("code") || apiLevelCode == 200 || apiLevelCode == 0) &&
                    !hasApiErrorObj

                if (isSuccess) {
                    val refreshed = probeKeyCredit(candidate, _config.value)
                    val latest = _config.value
                    val updatedList = latest.keys.map {
                        if (it.key == candidate.key) {
                            if (!refreshed.isError) refreshed
                            else it.copy(statusNote = "Aktif ($requestedModel)", lastCheckedAtMs = System.currentTimeMillis())
                        } else it
                    }
                    saveConfig(latest.copy(keys = sortKeysByHealth(updatedList)))

                    return@withContext KieChatCompletionResult.Success(
                        replyText = parsedReply!!,
                        modelUsed = requestedModel,
                        keyMasked = maskKey(candidate.key),
                        attemptedKeyCount = attempts
                    )
                }

                lastErrForCandidate = extractApiErrorMessage(res)
                lastHttpCode = res.code
                lastApiCode = apiLevelCode
                val lowerErr = lastErrForCandidate.lowercase()
                val isAuthOrCredit = res.code in listOf(401, 402, 403, 429) ||
                    apiLevelCode in listOf(401, 402, 403, 429) ||
                    lowerErr.contains("credit") ||
                    lowerErr.contains("balance") ||
                    lowerErr.contains("insufficient") ||
                    lowerErr.contains("quota") ||
                    lowerErr.contains("unauthorized") ||
                    lowerErr.contains("invalid api key") ||
                    lowerErr.contains("expired")
                if (isAuthOrCredit) {
                    candidateQuotaOrAuthFailed = true
                    break // Move to next candidate key!
                }
            }

            failureNotes.add("${maskKey(candidate.key)}: $lastErrForCandidate")

            if (candidateQuotaOrAuthFailed) {
                val lowerErr = lastErrForCandidate.lowercase()
                val exhaustedCredits = if (
                    lastHttpCode == 402 ||
                    lastApiCode == 402 ||
                    lowerErr.contains("credit") ||
                    lowerErr.contains("balance") ||
                    lowerErr.contains("insufficient")
                ) 0.0 else candidate.lastCredits

                val latest = _config.value
                val updatedList = latest.keys.map { item ->
                    if (item.key == candidate.key) {
                        item.copy(
                            lastCredits = exhaustedCredits,
                            statusNote = "Error Kie.ai: $lastErrForCandidate",
                            isError = true,
                            lastCheckedAtMs = System.currentTimeMillis()
                        )
                    } else item
                }
                saveConfig(latest.copy(keys = sortKeysByHealth(updatedList)))
            }
        }

        if (allowGeminiFallback && current.geminiCaptionKey.isNotBlank()) {
            val systemLines = history.filter { it.role.equals("system", ignoreCase = true) }
                .joinToString("\n") { it.content }
            val promptText = history.filter { !it.role.equals("system", ignoreCase = true) }
                .takeLast(16)
                .joinToString("\n\n") {
                    "${if (it.role.equals("user", true)) "Pengguna" else "Asisten"}: ${it.content}"
                }
            val restRes = sendGeminiRestCompletion(prompt = promptText, systemInstruction = systemLines)
            if (restRes is KieChatCompletionResult.Success) return@withContext restRes
        }

        KieChatCompletionResult.Failure(
            message = "Gagal menghubungi Kie.ai setelah mencoba $attempts kunci aktif (${failureNotes.lastOrNull() ?: "Error tidak diketahui"}).",
            noKeysConfigured = false
        )
    }

    suspend fun generateKieImageUrl(
        prompt: String,
        aspectRatio: String = "16:9"
    ): Result<String> = withContext(Dispatchers.IO) {
        val current = _config.value
        val candidates = getSortedKieCandidates(estimatedCredits = 4)
        if (candidates.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Belum ada API Key Kie.ai aktif yang memiliki saldo kredit untuk render gambar.")
            )
        }

        val base = current.kieBaseUrl.trimEnd('/')
        val gptSize = when (aspectRatio) {
            "9:16" -> "2:3"
            "16:9" -> "3:2"
            else -> "1:1"
        }

        val attempts = listOf(
            Triple(
                "$base/api/v1/jobs/createTask",
                JSONObject().apply {
                    put("model", "google/nano-banana")
                    put("input", JSONObject().apply {
                        put("prompt", prompt.take(2000))
                        put("image_size", aspectRatio)
                        put("output_format", "png")
                    })
                }.toString(),
                "jobs"
            ),
            Triple(
                "$base/api/v1/jobs/createTask",
                JSONObject().apply {
                    put("model", "flux-2/pro-text-to-image")
                    put("input", JSONObject().apply {
                        put("prompt", prompt.take(2000))
                        put("aspect_ratio", aspectRatio)
                        put("resolution", "1K")
                    })
                }.toString(),
                "jobs"
            ),
            Triple(
                "$base/api/v1/gpt4o-image/generate",
                JSONObject().apply {
                    put("prompt", prompt.take(2000))
                    put("size", gptSize)
                    put("nVariants", 1)
                }.toString(),
                "gpt4o"
            )
        )

        var lastError = "Gagal membuat gambar di Kie.ai"
        for (candidate in candidates) {
            var quotaOrAuthFailed = false
            for ((endpoint, payload, kind) in attempts) {
                val createRes = httpPostJson(endpoint, payload, candidate.key)
                val apiCode = createRes.json?.optInt("code", 200) ?: 200
                val ok = createRes.ok && createRes.json != null && (!createRes.json.has("code") || apiCode == 200 || apiCode == 0)
                if (!ok) {
                    lastError = extractApiErrorMessage(createRes)
                    val lower = lastError.lowercase()
                    val effectiveCode = if (!createRes.ok) createRes.code else apiCode
                    if (effectiveCode in listOf(401, 402, 403, 429) ||
                        lower.contains("credit") || lower.contains("balance") || lower.contains("insufficient") ||
                        lower.contains("unauthorized") || lower.contains("invalid api key")
                    ) {
                        val isCred = effectiveCode == 402 || lower.contains("credit") || lower.contains("balance") || lower.contains("insufficient")
                        markKeyFailure(candidate.key, lastError, isCred)
                        quotaOrAuthFailed = true
                        break
                    }
                    continue
                }

                val taskId = createRes.json?.optJSONObject("data")?.optString("taskId").orEmpty()
                    .ifBlank { createRes.json?.optString("taskId").orEmpty() }
                if (taskId.isBlank()) {
                    lastError = "Server gambar Kie.ai tidak mengembalikan Task ID."
                    continue
                }

                val encodedId = java.net.URLEncoder.encode(taskId, "UTF-8")
                val pollUrl = if (kind == "gpt4o") {
                    "$base/api/v1/gpt4o-image/record-info?taskId=$encodedId"
                } else {
                    "$base/api/v1/jobs/recordInfo?taskId=$encodedId"
                }

                for (pollAttempt in 1..45) {
                    kotlinx.coroutines.delay(2_500L)
                    val pollRes = httpGetJson(pollUrl, "Authorization" to "Bearer ${candidate.key}")
                    val pj = pollRes.json ?: continue
                    val pCode = pj.optInt("code", 200)
                    if (pj.has("code") && pCode != 200 && pCode != 0) {
                        lastError = extractApiErrorMessage(pollRes)
                        break
                    }
                    val data = pj.optJSONObject("data") ?: pj
                    val resJson = when (val r = data.opt("resultJson")) {
                        is JSONObject -> r
                        is String -> runCatching { JSONObject(r) }.getOrNull() ?: JSONObject()
                        else -> JSONObject()
                    }
                    val respObj = data.optJSONObject("response") ?: JSONObject()
                    val imageUrl = data.optJSONArray("resultUrls")?.optString(0).orEmpty()
                        .ifBlank { resJson.optJSONArray("resultUrls")?.optString(0).orEmpty() }
                        .ifBlank { respObj.optJSONArray("resultUrls")?.optString(0).orEmpty() }
                        .ifBlank { data.optString("imageUrl") }
                        .ifBlank { resJson.optString("url") }
                        .trim()

                    val state = data.optString("state").ifBlank { data.optString("status") }.trim().lowercase()
                    if (imageUrl.startsWith("http") && state !in listOf("fail", "failed", "error")) {
                        refreshKeyCreditAfterUse(candidate.key, "Gambar AI selesai")
                        return@withContext Result.success(imageUrl)
                    }
                    if (state in listOf("fail", "failed", "error", "generate_failed")) {
                        lastError = data.optString("failMsg").ifBlank { data.optString("errorMessage") }.ifBlank { "Render gambar gagal di Kie.ai." }
                        break
                    }
                }
            }
            if (quotaOrAuthFailed) continue
        }
        Result.failure(IllegalStateException(lastError))
    }

    fun getSortedKieCandidates(estimatedCredits: Int = 0): List<StoredApiKey> {
        return getSortedCandidatesForProvider(ApiProviderType.KIE_AI, includeAuto = true, estimatedCredits = estimatedCredits)
    }

    fun getSortedCandidatesForProvider(
        provider: ApiProviderType,
        includeAuto: Boolean = false,
        estimatedCredits: Int = 0
    ): List<StoredApiKey> {
        val current = _config.value
        val pool = current.keys.filter {
            (it.provider == provider || (includeAuto && it.provider == ApiProviderType.AUTO)) &&
                !it.isError &&
                (it.lastCredits == null || it.lastCredits > 0.0)
        }
        return pool.sortedWith(
            compareBy<StoredApiKey> { item ->
                when {
                    item.lastCredits != null && item.lastCredits >= estimatedCredits && item.lastCredits > 0.0 -> 0
                    item.lastCredits != null && item.lastCredits > 0.0 -> 1
                    item.lastCredits == null -> 2
                    else -> 3
                }
            }
        )
    }

    fun markKeyFailure(keyValue: String, errorDetail: String, isCreditExhausted: Boolean) {
        val latest = _config.value
        val updatedList = latest.keys.map { item ->
            if (item.key == keyValue) {
                val provLabel = item.provider.label
                item.copy(
                    lastCredits = if (isCreditExhausted) 0.0 else item.lastCredits,
                    statusNote = "Error $provLabel: $errorDetail",
                    isError = true,
                    lastCheckedAtMs = System.currentTimeMillis()
                )
            } else item
        }
        saveConfig(latest.copy(keys = sortKeysByHealth(updatedList)))
    }

    suspend fun refreshKeyCreditAfterUse(keyValue: String, usageLabel: String) {
        val current = _config.value
        val target = current.keys.firstOrNull { it.key == keyValue } ?: return
        val refreshed = probeKeyCredit(target, current)
        val latest = _config.value
        val updatedList = latest.keys.map {
            if (it.key == keyValue) {
                if (!refreshed.isError) refreshed
                else it.copy(statusNote = usageLabel, lastCheckedAtMs = System.currentTimeMillis())
            } else it
        }
        saveConfig(latest.copy(keys = sortKeysByHealth(updatedList)))
    }

    suspend fun testCloudflareWorker(): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val current = _config.value
        val worker = current.cfWorkerUrl.trim().trimEnd('/')
        if (worker.isBlank()) {
            return@withContext false to "URL Cloudflare Worker belum diisi."
        }
        try {
            val url = URL("$worker/")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/json,text/plain,*/*")
                if (current.cfApiToken.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${current.cfApiToken}")
                }
            }
            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..404) {
                true to "Worker merespons (HTTP $code) untuk domain ${current.cfDomain}."
            } else {
                false to "Worker merespons HTTP $code."
            }
        } catch (e: Exception) {
            false to "Gagal terhubung ke Worker: ${e.localizedMessage ?: "Jaringan bermasalah"}"
        }
    }

    suspend fun deployStudioToCloudflareWorker(
        apiTokenInput: String,
        accountIdInput: String,
        scriptNameInput: String,
        workerScriptJs: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val token = apiTokenInput.trim()
        if (token.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("API Token Cloudflare belum diisi."))
        }
        val cleanScriptName = scriptNameInput.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9-]"), "-")
            .trim('-')
            .ifBlank { StudioIntegrationConfig.DEFAULT_CF_DEPLOY_SCRIPT }

        var accountId = accountIdInput.trim()
        if (accountId.isBlank()) {
            val accRes = httpGetJson(
                "https://api.cloudflare.com/client/v4/accounts",
                "Authorization" to "Bearer $token"
            )
            if (!accRes.ok || accRes.json == null) {
                val errDetail = accRes.json?.optJSONArray("errors")?.optJSONObject(0)?.optString("message")
                    ?.takeIf { it.isNotBlank() }
                    ?: accRes.error
                    ?: "HTTP ${accRes.code}"
                return@withContext Result.failure(
                    IllegalStateException("Gagal membaca Account ID dari token Cloudflare ($errDetail). Isi Account ID secara manual atau pastikan token punya izin Account/Workers.")
                )
            }
            val resultArr = accRes.json.optJSONArray("result")
            accountId = resultArr?.optJSONObject(0)?.optString("id").orEmpty().trim()
            if (accountId.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Account ID tidak ditemukan pada token ini. Tempel Account ID Cloudflare Anda secara manual.")
                )
            }
        }

        val boundary = "----KangbasBoundary${System.currentTimeMillis()}"
        val metadataJson = JSONObject().apply {
            put("main_module", "worker.js")
            put("compatibility_date", "2026-01-01")
        }.toString()

        var conn: HttpURLConnection? = null
        try {
            val endpoint = "https://api.cloudflare.com/client/v4/accounts/$accountId/workers/scripts/$cleanScriptName"
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                doOutput = true
                connectTimeout = 25_000
                readTimeout = 90_000
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                setRequestProperty("Accept", "application/json")
            }
            conn.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write("--$boundary\r\n")
                writer.write("Content-Disposition: form-data; name=\"metadata\"\r\n")
                writer.write("Content-Type: application/json\r\n\r\n")
                writer.write(metadataJson)
                writer.write("\r\n--$boundary\r\n")
                writer.write("Content-Disposition: form-data; name=\"worker.js\"; filename=\"worker.js\"\r\n")
                writer.write("Content-Type: application/javascript+module\r\n\r\n")
                writer.write(workerScriptJs)
                writer.write("\r\n--$boundary--\r\n")
                writer.flush()
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } }.orEmpty()
            val json = runCatching { JSONObject(body) }.getOrNull()
            val cfSuccess = json?.optBoolean("success", code in 200..299) == true

            if (code !in 200..299 || !cfSuccess) {
                val errMsg = json?.optJSONArray("errors")?.optJSONObject(0)?.optString("message")
                    ?.takeIf { it.isNotBlank() }
                    ?: "HTTP $code"
                return@withContext Result.failure(
                    IllegalStateException("Deploy Cloudflare gagal: $errMsg")
                )
            }

            // Enable workers.dev subdomain best-effort and resolve live workers.dev URL
            runCatching {
                httpPostJson(
                    urlStr = "https://api.cloudflare.com/client/v4/accounts/$accountId/workers/scripts/$cleanScriptName/subdomain",
                    bodyJson = """{"enabled":true}""",
                    bearerToken = token
                )
            }
            val subRes = runCatching {
                httpGetJson(
                    urlStr = "https://api.cloudflare.com/client/v4/accounts/$accountId/workers/subdomain",
                    header = "Authorization" to "Bearer $token"
                )
            }.getOrNull()
            val subdomain = subRes?.json?.optJSONObject("result")?.optString("subdomain").orEmpty().trim()
            val workersDevUrl = if (subdomain.isNotBlank()) "https://$cleanScriptName.$subdomain.workers.dev" else null

            saveConfig(
                _config.value.copy(
                    cfApiToken = token,
                    cfAccountId = accountId,
                    cfDeployScriptName = cleanScriptName
                )
            )

            val previewInfo = if (workersDevUrl != null) " URL sementara: $workersDevUrl." else ""
            Result.success(
                "Berhasil deploy '$cleanScriptName' ke Cloudflare tanpa ZIP!$previewInfo Tinggal pasang Custom Domain 'kangbas.my.id' di menu Worker -> Settings -> Domains & Routes."
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("Gagal mengunggah ke Cloudflare: ${e.localizedMessage ?: "Koneksi terputus"}")
            )
        } finally {
            conn?.disconnect()
        }
    }

    fun syncKeysFromWeb(
        videoPoolJson: String?,
        videoProvidersJson: String?,
        musicKeysJson: String?,
        musicBaseUrlsJson: String?,
        emailStorageJson: String?,
        geminiKey: String?,
        activeEmail: String?
    ) {
        val current = _config.value
        val merged = linkedMapOf<String, StoredApiKey>()
        current.keys.forEach { merged[it.key] = it }

        // Merge from Video key pool
        if (!videoPoolJson.isNullOrBlank()) {
            try {
                val arr = JSONArray(videoPoolJson)
                val provObj = try {
                    if (!videoProvidersJson.isNullOrBlank()) JSONObject(videoProvidersJson) else JSONObject()
                } catch (_: Exception) {
                    JSONObject()
                }
                for (i in 0 until arr.length()) {
                    val k = arr.optString(i).trim()
                    if (k.isNotEmpty()) {
                        val p = ApiProviderType.fromAny(provObj.optString(k))
                        val existing = merged[k]
                        if (existing == null) {
                            merged[k] = StoredApiKey(key = k, provider = p, statusNote = "Tersinkron dari Video Studio")
                        } else if (existing.provider == ApiProviderType.AUTO && p != ApiProviderType.AUTO) {
                            merged[k] = existing.copy(provider = p)
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        // Merge from Music Studio key list (including live credit/status updates)
        if (!musicKeysJson.isNullOrBlank()) {
            try {
                val arr = JSONArray(musicKeysJson)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val k = obj.optString("key").trim()
                    if (k.isEmpty()) continue
                    val p = ApiProviderType.fromAny(obj.optString("provider"))
                    val statusStr = obj.optString("status", "ready").lowercase()
                    val hasNumericCredit = obj.has("credits") && !obj.isNull("credits")
                    val parsedCredit = if (hasNumericCredit) obj.optDouble("credits") else null
                    val existing = merged[k]
                    if (existing == null) {
                        merged[k] = StoredApiKey(
                            key = k,
                            provider = p,
                            lastCredits = parsedCredit,
                            isError = statusStr == "error",
                            statusNote = if (parsedCredit != null) "Kredit: ${formatCredits(parsedCredit)} · ${p.label}" else "Tersinkron dari Studio Musik"
                        )
                    } else if (parsedCredit != null || statusStr == "error" || statusStr == "exhausted" || (existing.provider == ApiProviderType.AUTO && p != ApiProviderType.AUTO)) {
                        val isErr = statusStr == "error"
                        val resolvedProv = if (p != ApiProviderType.AUTO) p else existing.provider
                        merged[k] = existing.copy(
                            provider = resolvedProv,
                            lastCredits = parsedCredit ?: existing.lastCredits,
                            isError = isErr,
                            statusNote = when {
                                isErr -> "Error · ${resolvedProv.label}"
                                parsedCredit != null && parsedCredit <= 0.0 -> "Kredit habis (0) · ${resolvedProv.label}"
                                parsedCredit != null -> "Kredit: ${formatCredits(parsedCredit)} · ${resolvedProv.label}"
                                else -> existing.statusNote
                            },
                            lastCheckedAtMs = System.currentTimeMillis()
                        )
                    }
                }
            } catch (_: Exception) {
            }
        }

        // Merge from Kangbas Email Kie vault
        var nextCfDomain = current.cfDomain
        var nextCfWorker = current.cfWorkerUrl
        var nextCfToken = current.cfApiToken
        if (!emailStorageJson.isNullOrBlank()) {
            try {
                val root = JSONObject(emailStorageJson)
                val cf = root.optJSONObject("cf")
                if (cf != null) {
                    cf.optString("domain").trim().takeIf { it.isNotEmpty() }?.let { nextCfDomain = it }
                    cf.optString("workerUrl").trim().trimEnd('/').takeIf { it.isNotEmpty() }?.let { nextCfWorker = it }
                    cf.optString("apiToken").trim().let { if (it.isNotEmpty()) nextCfToken = it }
                }
                val kieArr = root.optJSONArray("kieKeys")
                if (kieArr != null) {
                    for (i in 0 until kieArr.length()) {
                        val obj = kieArr.optJSONObject(i) ?: continue
                        val k = obj.optString("key").trim()
                        val lbl = obj.optString("name").trim()
                        if (k.isNotEmpty() && !merged.containsKey(k)) {
                            merged[k] = StoredApiKey(
                                key = k,
                                provider = ApiProviderType.fromAny(lbl.ifEmpty { "kie_ai" }),
                                label = lbl,
                                statusNote = "Tersinkron dari Kangbas Email"
                            )
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        var nextKieBase = current.kieBaseUrl
        var nextSunoBase = current.sunoBaseUrl
        val nextProviderBaseUrls = current.providerBaseUrls.toMutableMap()
        if (!musicBaseUrlsJson.isNullOrBlank()) {
            try {
                val obj = JSONObject(musicBaseUrlsJson)
                obj.optString("kie_ai").trim().trimEnd('/').takeIf { it.isNotEmpty() }?.let { nextKieBase = it }
                obj.optString("suno_api").trim().trimEnd('/').takeIf { it.isNotEmpty() }?.let { nextSunoBase = it }
                ApiProviderType.concreteProviders.forEach { prov ->
                    if (prov != ApiProviderType.KIE_AI && prov != ApiProviderType.SUNO_API) {
                        obj.optString(prov.id).trim().trimEnd('/').takeIf { it.isNotEmpty() }?.let {
                            nextProviderBaseUrls[prov.id] = it
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        val normalizedIncomingEmail = activeEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val nextActiveEmail = normalizedIncomingEmail ?: current.activeProfileEmail
        val nextSavedEmails = if (normalizedIncomingEmail != null && !current.savedProfileEmails.contains(normalizedIncomingEmail)) {
            listOf(normalizedIncomingEmail) + current.savedProfileEmails
        } else {
            current.savedProfileEmails
        }

        saveConfig(
            current.copy(
                keys = sortKeysByHealth(merged.values.toList()),
                cfDomain = nextCfDomain,
                cfWorkerUrl = nextCfWorker,
                cfApiToken = nextCfToken,
                kieBaseUrl = nextKieBase,
                sunoBaseUrl = nextSunoBase,
                providerBaseUrls = nextProviderBaseUrls,
                geminiCaptionKey = geminiKey?.trim()?.takeIf { it.isNotEmpty() } ?: current.geminiCaptionKey,
                activeProfileEmail = nextActiveEmail,
                savedProfileEmails = nextSavedEmails
            )
        )
    }

    fun buildLiveSyncScript(): String {
        val cfg = _config.value

        val poolArray = JSONArray()
        val providersMap = JSONObject()
        val musicKeysArray = JSONArray()
        val emailKeysArray = JSONArray()

        cfg.keys.forEach { item ->
            poolArray.put(item.key)
            providersMap.put(item.key, item.provider.videoCode)

            val musicProviderId = item.provider.id
            musicKeysArray.put(
                JSONObject().apply {
                    put("key", item.key)
                    put("provider", musicProviderId)
                    put("status", if (item.isError) "error" else "ready")
                    put("credits", item.lastCredits ?: JSONObject.NULL)
                }
            )
            emailKeysArray.put(
                JSONObject().apply {
                    put("id", "native_${item.key.hashCode()}")
                    put("name", item.label.ifBlank { item.provider.label })
                    put("key", item.key)
                    put("savedAt", item.lastCheckedAtMs.takeIf { it > 0 } ?: System.currentTimeMillis())
                }
            )
        }

        val baseUrlsObj = JSONObject().apply {
            ApiProviderType.concreteProviders.forEach { prov ->
                put(prov.id, cfg.baseUrlFor(prov))
            }
        }

        val cfObj = JSONObject().apply {
            put("domain", cfg.cfDomain)
            put("workerUrl", cfg.cfWorkerUrl)
            put("apiToken", cfg.cfApiToken)
        }

        val savedEmailsArray = JSONArray().apply {
            cfg.savedProfileEmails.forEach { put(it) }
        }

        val providerCreditsObj = JSONObject().apply {
            cfg.providerCreditSummaries().forEach { (prov, _, sum) ->
                put(prov.id, sum ?: JSONObject.NULL)
            }
        }

        val payloadJson = JSONObject().apply {
            put("pool", poolArray)
            put("providers", providersMap)
            put("musicKeys", musicKeysArray)
            put("primaryKey", cfg.keys.firstOrNull()?.key ?: "")
            put("providerMode", cfg.providerMode)
            put("baseUrls", baseUrlsObj)
            put("cf", cfObj)
            put("emailKieKeys", emailKeysArray)
            put("geminiKey", cfg.geminiCaptionKey)
            put("openAiKey", cfg.openAiApiKey)
            put("activeEmail", cfg.activeProfileEmail)
            put("savedEmails", savedEmailsArray)
            put("kieCreditsTotal", cfg.kieCreditsTotal ?: JSONObject.NULL)
            put("sunoCreditsTotal", cfg.sunoCreditsTotal ?: JSONObject.NULL)
            put("combinedKieSunoCredits", cfg.totalKnownCredits ?: JSONObject.NULL)
            put("totalAllCredits", cfg.totalKnownCredits ?: JSONObject.NULL)
            put("providerCredits", providerCreditsObj)
            put("activeKeyCount", cfg.activeKeyCount)
        }.toString()

        return """
            (function() {
              try {
                var cfg = $payloadJson;
                localStorage.setItem('kangbas_kie_api_key_pool_v1', JSON.stringify(cfg.pool || []));
                localStorage.setItem('kangbas_key_providers_v1', JSON.stringify(cfg.providers || {}));
                localStorage.setItem('nk_direct_api_keys_v2', JSON.stringify(cfg.musicKeys || []));
                if (cfg.primaryKey) {
                  localStorage.setItem('nk_direct_api_key_v1', cfg.primaryKey);
                } else {
                  localStorage.removeItem('nk_direct_api_key_v1');
                }
                localStorage.setItem('nk_provider_mode_v1', cfg.providerMode || 'auto');
                localStorage.setItem('nk_provider_base_urls_v1', JSON.stringify(cfg.baseUrls || {}));
                if (cfg.geminiKey) {
                  localStorage.setItem('kangbas_gemini_api_key_v1', cfg.geminiKey);
                } else {
                  localStorage.removeItem('kangbas_gemini_api_key_v1');
                }
                if (cfg.openAiKey) {
                  localStorage.setItem('kangbas_openai_api_key_v1', cfg.openAiKey);
                } else {
                  localStorage.removeItem('kangbas_openai_api_key_v1');
                }
                localStorage.setItem('kangbas_active_email_v1', cfg.activeEmail || '');
                localStorage.setItem('kangbas_saved_emails_v1', JSON.stringify(cfg.savedEmails || []));
                localStorage.setItem('kangbas_credit_summary_v1', JSON.stringify({
                  totalAll: cfg.totalAllCredits,
                  combined: cfg.totalAllCredits,
                  providerCredits: cfg.providerCredits || {},
                  kie: cfg.kieCreditsTotal,
                  suno: cfg.sunoCreditsTotal,
                  activeKeyCount: cfg.activeKeyCount || 0,
                  updatedAt: Date.now()
                }));
                var existingEmail = {};
                try { existingEmail = JSON.parse(localStorage.getItem('kilatmail_web_v1') || '{}') || {}; } catch (e) {}
                existingEmail.cf = Object.assign({}, existingEmail.cf || {}, cfg.cf || {});
                var byKey = {};
                var mergedEmailKeys = [];
                (cfg.emailKieKeys || []).forEach(function(item) {
                  if (item && item.key && !byKey[item.key]) {
                    byKey[item.key] = true;
                    mergedEmailKeys.push(item);
                  }
                });
                existingEmail.kieKeys = mergedEmailKeys;
                localStorage.setItem('kilatmail_web_v1', JSON.stringify(existingEmail));
                try {
                  window.dispatchEvent(new CustomEvent('kangbas-keys-updated', { detail: cfg }));
                } catch (evErr) {}
              } catch (err) {}
            })();
        """.trimIndent()
    }

    fun buildPreSeedScript(): String {
        return "<script>\n${buildLiveSyncScript()}\n</script>"
    }

    private suspend fun probeKeyCredit(
        item: StoredApiKey,
        config: StudioIntegrationConfig,
        allowAutoDetect: Boolean = true
    ): StoredApiKey = withContext(Dispatchers.IO) {
        val defaultPool = listOf(
            ApiProviderType.KIE_AI,
            ApiProviderType.SUNO_API,
            ApiProviderType.AIML_API,
            ApiProviderType.MUSICAPI,
            ApiProviderType.PIAPI,
            ApiProviderType.FAL_AI,
            ApiProviderType.RUNWAY,
            ApiProviderType.REPLICATE,
            ApiProviderType.ELEVENLABS
        )
        val formatGuessed = inferProviderFromKeyFormat(item.key)
        val order = when {
            item.provider == ApiProviderType.AUTO && formatGuessed != null ->
                (listOf(formatGuessed) + defaultPool).distinct()
            item.provider == ApiProviderType.AUTO ->
                defaultPool
            allowAutoDetect ->
                (listOfNotNull(item.provider, formatGuessed) + defaultPool).distinct()
            else ->
                listOf(item.provider)
        }

        var firstErrorMsg = ""
        var nonNumericMatch: Pair<ApiProviderType, ProbeResult>? = null
        for (provider in order) {
            val result = queryProviderCredit(provider, item.key, config)
            if (result.success) {
                if (result.credits != null) {
                    val note = result.customStatusNote ?: if (result.credits <= 0.0) {
                        "Kredit habis (0) · ${provider.label}"
                    } else {
                        "Kredit: ${formatCredits(result.credits)} · ${provider.label}"
                    }
                    return@withContext item.copy(
                        provider = provider,
                        lastCredits = result.credits,
                        statusNote = note,
                        isError = false,
                        lastCheckedAtMs = System.currentTimeMillis()
                    )
                } else if (nonNumericMatch == null) {
                    nonNumericMatch = provider to result
                    // If provider natively doesn't return numeric credit (e.g. Replicate), accept immediately
                    if (provider == ApiProviderType.REPLICATE || provider == ApiProviderType.FAL_AI) {
                        return@withContext item.copy(
                            provider = provider,
                            lastCredits = null,
                            statusNote = result.customStatusNote ?: "Aktif (${provider.label})",
                            isError = false,
                            lastCheckedAtMs = System.currentTimeMillis()
                        )
                    }
                }
            } else if (firstErrorMsg.isEmpty()) {
                firstErrorMsg = result.errorMessage
            }
        }

        if (nonNumericMatch != null) {
            val (provider, matchRes) = nonNumericMatch
            return@withContext item.copy(
                provider = provider,
                lastCredits = null,
                statusNote = matchRes.customStatusNote ?: "Aktif (${provider.label})",
                isError = false,
                lastCheckedAtMs = System.currentTimeMillis()
            )
        }

        item.copy(
            statusNote = firstErrorMsg.ifBlank { "Gagal memverifikasi kunci" },
            isError = true,
            lastCheckedAtMs = System.currentTimeMillis()
        )
    }

    private data class ProbeResult(
        val success: Boolean,
        val credits: Double? = null,
        val errorMessage: String = "",
        val customStatusNote: String? = null
    )

    private fun queryProviderCredit(
        provider: ApiProviderType,
        apiKey: String,
        config: StudioIntegrationConfig
    ): ProbeResult {
        val base = config.baseUrlFor(provider)
        return when (provider) {
            ApiProviderType.KIE_AI, ApiProviderType.AUTO -> {
                val first = httpGetJson("$base/api/v1/chat/credit", "Authorization" to "Bearer $apiKey")
                val firstParsed = parseCreditHttpResponse("Kie.ai", first)
                if (firstParsed.success && firstParsed.credits != null) {
                    return firstParsed
                }
                val second = httpGetJson("$base/api/v1/generate/credit", "Authorization" to "Bearer $apiKey")
                val secondParsed = parseCreditHttpResponse("Kie.ai", second)
                if (secondParsed.success && (secondParsed.credits != null || !firstParsed.success)) {
                    secondParsed
                } else if (firstParsed.success) {
                    firstParsed
                } else {
                    secondParsed
                }
            }
            ApiProviderType.SUNO_API -> {
                val first = httpGetJson("$base/api/v1/generate/credit", "Authorization" to "Bearer $apiKey")
                val firstParsed = parseCreditHttpResponse("Suno API", first)
                if (firstParsed.success && firstParsed.credits != null) {
                    return firstParsed
                }
                val second = httpGetJson("$base/api/get_limit", "Authorization" to "Bearer $apiKey")
                val secondParsed = parseCreditHttpResponse("Suno API", second)
                if (secondParsed.success && (secondParsed.credits != null || !firstParsed.success)) {
                    secondParsed
                } else if (firstParsed.success) {
                    firstParsed
                } else {
                    secondParsed
                }
            }
            ApiProviderType.FAL_AI -> {
                val res = httpGetJson("$base/v1/billing?expand=credits", "Authorization" to "Key $apiKey")
                val parsed = parseCreditHttpResponse("fal.ai", res)
                if (parsed.success) {
                    return parsed
                }
                // Non-admin inference keys may get 403 on billing; check token validity
                if (res.code == 403) {
                    val userRes = httpGetJson("https://rest.alpha.fal.ai/tokens/current", "Authorization" to "Key $apiKey")
                    if (userRes.ok) {
                        return ProbeResult(
                            success = true,
                            credits = null,
                            customStatusNote = "Aktif · fal.ai (butuh scope Billing untuk lihat saldo)"
                        )
                    }
                }
                parsed
            }
            ApiProviderType.REPLICATE -> {
                val res = httpGetJson("$base/v1/account", "Authorization" to "Bearer $apiKey")
                if (!res.ok) {
                    return ProbeResult(false, errorMessage = "Replicate: ${res.error ?: "HTTP ${res.code}"}")
                }
                val username = res.json?.optString("username")?.trim().orEmpty()
                ProbeResult(
                    success = true,
                    credits = null,
                    customStatusNote = if (username.isNotEmpty()) {
                        "Aktif · @$username (Replicate)"
                    } else {
                        "Aktif (Replicate)"
                    }
                )
            }
            ApiProviderType.AIML_API -> {
                val first = httpGetJson("$base/v2/billing", "Authorization" to "Bearer $apiKey")
                val firstParsed = parseCreditHttpResponse("AI/ML API", first)
                if (firstParsed.success && firstParsed.credits != null) {
                    return firstParsed
                }
                val second = httpGetJson("$base/v1/billing/balance", "Authorization" to "Bearer $apiKey")
                val secondParsed = parseCreditHttpResponse("AI/ML API", second)
                if (secondParsed.success && (secondParsed.credits != null || !firstParsed.success)) {
                    secondParsed
                } else if (firstParsed.success) {
                    firstParsed
                } else {
                    secondParsed
                }
            }
            ApiProviderType.RUNWAY -> {
                val headers = mapOf(
                    "Authorization" to "Bearer $apiKey",
                    "X-Runway-Version" to "2024-11-06"
                )
                val res = httpGetJson("$base/v1/organization", headers)
                parseCreditHttpResponse("Runway", res)
            }
            ApiProviderType.MUSICAPI -> {
                val res = httpGetJson("$base/api/v1/get-credits", "Authorization" to "Bearer $apiKey")
                if (!res.ok) {
                    return ProbeResult(false, errorMessage = "MusicAPI.ai: ${res.error ?: "HTTP ${res.code}"}")
                }
                val json = res.json
                if (json != null) {
                    val apiCode = json.optInt("code", 200)
                    if (json.has("code") && apiCode != 200 && apiCode != 0) {
                        val msg = json.optString("msg").ifBlank { json.optString("message") }.ifBlank { "Error $apiCode" }
                        return ProbeResult(false, errorMessage = "MusicAPI.ai: $msg")
                    }
                    val data = json.optJSONObject("data")
                    val totalMusicCredits = if (data != null && (data.has("credits") || data.has("extra_credits"))) {
                        data.optDouble("credits", 0.0) + data.optDouble("extra_credits", 0.0)
                    } else {
                        extractNumericCredits(json)
                    }
                    return ProbeResult(true, credits = totalMusicCredits)
                }
                ProbeResult(true, credits = null)
            }
            ApiProviderType.PIAPI -> {
                val res = httpGetJson("$base/account/info", "X-API-Key" to apiKey)
                val parsed = parseCreditHttpResponse("PiAPI", res)
                if (parsed.success) return parsed
                // Fallback if PiAPI accepts Authorization Bearer on workspace info
                val altRes = httpGetJson("$base/account/info", "Authorization" to "Bearer $apiKey")
                val altParsed = parseCreditHttpResponse("PiAPI", altRes)
                if (altParsed.success) altParsed else parsed
            }
            ApiProviderType.ELEVENLABS -> {
                val res = httpGetJson("$base/v1/user/subscription", "xi-api-key" to apiKey)
                if (!res.ok) {
                    return ProbeResult(false, errorMessage = "ElevenLabs: ${res.error ?: "HTTP ${res.code}"}")
                }
                val json = res.json
                val remainingChars = if (json != null && json.has("character_limit")) {
                    val limit = json.optDouble("character_limit", 0.0)
                    val used = json.optDouble("character_count", 0.0)
                    (limit - used).coerceAtLeast(0.0)
                } else {
                    extractNumericCredits(json)
                }
                val tier = json?.optString("tier")?.trim().orEmpty()
                val note = if (remainingChars != null) {
                    val tierPrefix = if (tier.isNotEmpty()) "$tier · " else ""
                    "Sisa ${formatCredits(remainingChars)} karakter · ${tierPrefix}ElevenLabs"
                } else null
                ProbeResult(true, credits = remainingChars, customStatusNote = note)
            }
        }
    }

    private fun parseCreditHttpResponse(providerLabel: String, res: HttpResult): ProbeResult {
        if (!res.ok) {
            return ProbeResult(false, errorMessage = "$providerLabel: ${res.error ?: "HTTP ${res.code}"}")
        }
        val json = res.json
        if (json != null) {
            val apiCode = json.optInt("code", 200)
            if (json.has("code") && apiCode != 200 && apiCode != 0) {
                val msg = json.optString("msg").ifBlank { json.optString("message") }.ifBlank { "Error $apiCode" }
                return ProbeResult(false, errorMessage = "$providerLabel: $msg")
            }
            val credits = extractNumericCredits(json)
            return ProbeResult(true, credits = credits)
        }
        return ProbeResult(true, credits = null)
    }

    private data class HttpResult(
        val ok: Boolean,
        val code: Int,
        val json: JSONObject? = null,
        val error: String? = null
    )

    private fun httpGetJson(urlStr: String, header: Pair<String, String>): HttpResult {
        return httpGetJson(urlStr, mapOf(header.first to header.second))
    }

    private fun httpGetJson(urlStr: String, headers: Map<String, String>): HttpResult {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/json")
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } }.orEmpty()
            val json = try {
                if (body.trim().startsWith("{")) JSONObject(body) else null
            } catch (_: Exception) {
                null
            }
            if (code in 200..299) {
                HttpResult(ok = true, code = code, json = json)
            } else {
                val msg = json?.optString("msg")?.ifBlank { json.optString("message") }
                    ?.ifBlank { json.optString("error") }
                    ?.ifBlank { json.optString("detail") }
                    ?: "HTTP $code"
                HttpResult(ok = false, code = code, json = json, error = msg)
            }
        } catch (e: Exception) {
            HttpResult(ok = false, code = 0, error = e.localizedMessage ?: "Jaringan gagal")
        } finally {
            conn?.disconnect()
        }
    }

    private fun httpPostJson(urlStr: String, bodyJson: String, bearerToken: String): HttpResult {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 20_000
                readTimeout = 60_000
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
            conn.outputStream.use { os ->
                os.write(bodyJson.toByteArray(Charsets.UTF_8))
                os.flush()
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } }.orEmpty()
            val json = try {
                val trimmed = body.trim()
                when {
                    trimmed.startsWith("{") -> JSONObject(trimmed)
                    trimmed.contains("data:") -> parseSseLinesToJson(trimmed)
                    else -> null
                }
            } catch (_: Exception) {
                null
            }
            if (code in 200..299) {
                HttpResult(ok = true, code = code, json = json)
            } else {
                val msg = extractApiErrorMessage(HttpResult(ok = false, code = code, json = json, error = body.take(180)))
                HttpResult(ok = false, code = code, json = json, error = msg)
            }
        } catch (e: Exception) {
            HttpResult(ok = false, code = 0, error = e.localizedMessage ?: "Jaringan gagal")
        } finally {
            conn?.disconnect()
        }
    }

    private fun parseSseLinesToJson(rawSse: String): JSONObject? {
        val fullText = StringBuilder()
        for (line in rawSse.lines()) {
            val trimmed = line.trim()
            if (!trimmed.startsWith("data:")) continue
            val dataPart = trimmed.removePrefix("data:").trim()
            if (dataPart.isEmpty() || dataPart == "[DONE]") continue
            runCatching {
                val obj = JSONObject(dataPart)
                val delta = obj.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("delta")?.optString("content").orEmpty()
                if (delta.isNotEmpty()) fullText.append(delta)
                val respDelta = obj.optString("delta")
                if (respDelta.isNotEmpty() && obj.optString("type").contains("output_text")) {
                    fullText.append(respDelta)
                }
                val directText = obj.optString("output_text")
                if (directText.isNotEmpty()) {
                    return JSONObject().put("output_text", directText)
                }
            }
        }
        val combined = fullText.toString().trim()
        return if (combined.isNotEmpty()) JSONObject().put("output_text", combined) else null
    }

    private fun extractChatReplyText(json: JSONObject): String? {
        // 1. OpenAI / Kie Codex Responses API format: output_text or output[].content[].text
        val topOutputText = json.optString("output_text").trim()
        if (topOutputText.isNotEmpty()) return topOutputText

        val outputArr = json.optJSONArray("output")
        if (outputArr != null) {
            val sb = StringBuilder()
            for (i in 0 until outputArr.length()) {
                val item = outputArr.optJSONObject(i) ?: continue
                val contentArr = item.optJSONArray("content")
                if (contentArr != null) {
                    for (j in 0 until contentArr.length()) {
                        val c = contentArr.optJSONObject(j) ?: continue
                        val txt = c.optString("text").trim().ifBlank { c.optString("output_text").trim() }
                        if (txt.isNotEmpty()) sb.append(txt)
                    }
                }
                val direct = item.optString("text").trim()
                if (direct.isNotEmpty()) sb.append(direct)
            }
            val joined = sb.toString().trim()
            if (joined.isNotEmpty()) return joined
        }

        // 2. Standard Chat Completions format: choices[0].message.content
        val choices = json.optJSONArray("choices") ?: return null
        if (choices.length() == 0) return null
        val first = choices.optJSONObject(0) ?: return null
        val msgObj = first.optJSONObject("message")
        if (msgObj != null) {
            val contentVal = msgObj.opt("content")
            when (contentVal) {
                is String -> return contentVal.trim().takeIf { it.isNotEmpty() }
                is JSONArray -> {
                    val sb = StringBuilder()
                    for (i in 0 until contentVal.length()) {
                        val part = contentVal.optJSONObject(i)
                        val txt = part?.optString("text").orEmpty()
                        if (txt.isNotEmpty()) sb.append(txt)
                    }
                    return sb.toString().trim().takeIf { it.isNotEmpty() }
                }
            }
        }
        val deltaText = first.optString("text").trim()
        return deltaText.takeIf { it.isNotEmpty() }
    }

    private fun extractApiErrorMessage(res: HttpResult): String {
        val json = res.json
        if (json != null) {
            val errObj = json.optJSONObject("error")
            val fromErrObj = errObj?.optString("message")?.trim().orEmpty()
            if (fromErrObj.isNotEmpty()) return fromErrObj
            val errStr = json.optString("error").trim()
            if (errStr.isNotEmpty() && !errStr.startsWith("{")) return errStr
            val msgStr = json.optString("msg").trim().ifBlank { json.optString("message").trim() }
            if (msgStr.isNotEmpty()) return msgStr
        }
        return res.error?.takeIf { it.isNotBlank() } ?: "HTTP ${res.code}"
    }

    private fun maskKey(raw: String): String {
        return if (raw.length <= 8) raw else "${raw.take(4)}••${raw.takeLast(4)}"
    }

    private fun extractNumericCredits(obj: Any?, depth: Int = 0): Double? {
        if (obj == null || depth > 4) return null
        if (obj is Number) return obj.toDouble()
        if (obj is JSONObject) {
            val priorityKeys = listOf(
                "credits", "credit", "creditBalance", "credit_balance",
                "current_balance", "currentBalance", "balance",
                "equivalent_in_usd", "remaining_credits", "remainingCredits",
                "credits_left", "creditsLeft", "total_credits", "totalCredits",
                "available_credits", "availableCredits",
                "left_credits", "leftCredits", "data"
            )
            for (k in priorityKeys) {
                if (!obj.has(k)) continue
                val v = obj.opt(k)
                if (v is Number) return v.toDouble()
                if (v is String) v.toDoubleOrNull()?.let { return it }
                if (v is JSONObject) extractNumericCredits(v, depth + 1)?.let { return it }
            }
        }
        return null
    }

    private fun sortKeysByHealth(list: List<StoredApiKey>): List<StoredApiKey> {
        return list.sortedWith(
            compareBy<StoredApiKey> { item ->
                when {
                    !item.isError && item.lastCredits != null && item.lastCredits > 0.0 -> 0
                    !item.isError && item.lastCredits == null -> 1
                    !item.isError && item.lastCredits != null && item.lastCredits <= 0.0 -> 2
                    else -> 3
                }
            }
        )
    }

    private fun loadConfig(): StudioIntegrationConfig {
        val raw = prefs.getString(PREF_CONFIG_JSON, null) ?: return StudioIntegrationConfig()
        return try {
            val obj = JSONObject(raw)
            val keysArr = obj.optJSONArray("keys") ?: JSONArray()
            val keysList = buildList {
                for (i in 0 until keysArr.length()) {
                    val item = keysArr.optJSONObject(i) ?: continue
                    val keyStr = item.optString("key").trim()
                    if (keyStr.isEmpty()) continue
                    add(
                        StoredApiKey(
                            key = keyStr,
                            provider = ApiProviderType.fromAny(item.optString("provider")),
                            label = item.optString("label"),
                            lastCredits = if (item.has("lastCredits") && !item.isNull("lastCredits")) {
                                item.optDouble("lastCredits")
                            } else null,
                            statusNote = item.optString("statusNote", "Siap digunakan"),
                            isError = item.optBoolean("isError", false),
                            lastCheckedAtMs = item.optLong("lastCheckedAtMs", 0L)
                        )
                    )
                }
            }
            val savedEmailsArr = obj.optJSONArray("savedProfileEmails") ?: JSONArray()
            val savedEmails = buildList {
                for (i in 0 until savedEmailsArr.length()) {
                    val em = savedEmailsArr.optString(i).trim().lowercase()
                    if (em.isNotEmpty() && !contains(em)) add(em)
                }
            }
            val extraBaseUrlsObj = obj.optJSONObject("providerBaseUrls")
            val extraBaseUrls = buildMap {
                if (extraBaseUrlsObj != null) {
                    extraBaseUrlsObj.keys().forEach { k ->
                        val v = extraBaseUrlsObj.optString(k).trim().trimEnd('/')
                        if (v.isNotEmpty()) put(k, v)
                    }
                }
            }
            StudioIntegrationConfig(
                keys = keysList,
                providerMode = obj.optString("providerMode", "auto"),
                kieBaseUrl = obj.optString("kieBaseUrl", StudioIntegrationConfig.DEFAULT_KIE_BASE_URL)
                    .ifBlank { StudioIntegrationConfig.DEFAULT_KIE_BASE_URL },
                sunoBaseUrl = obj.optString("sunoBaseUrl", StudioIntegrationConfig.DEFAULT_SUNO_BASE_URL)
                    .ifBlank { StudioIntegrationConfig.DEFAULT_SUNO_BASE_URL },
                providerBaseUrls = extraBaseUrls,
                cfDomain = obj.optString("cfDomain", StudioIntegrationConfig.DEFAULT_CF_DOMAIN)
                    .ifBlank { StudioIntegrationConfig.DEFAULT_CF_DOMAIN },
                cfWorkerUrl = obj.optString("cfWorkerUrl", StudioIntegrationConfig.DEFAULT_CF_WORKER_URL)
                    .ifBlank { StudioIntegrationConfig.DEFAULT_CF_WORKER_URL },
                cfApiToken = obj.optString("cfApiToken", ""),
                cfAccountId = obj.optString("cfAccountId", ""),
                cfDeployScriptName = obj.optString("cfDeployScriptName", StudioIntegrationConfig.DEFAULT_CF_DEPLOY_SCRIPT)
                    .ifBlank { StudioIntegrationConfig.DEFAULT_CF_DEPLOY_SCRIPT },
                activeProfileEmail = obj.optString("activeProfileEmail", ""),
                savedProfileEmails = savedEmails,
                geminiCaptionKey = obj.optString("geminiCaptionKey", ""),
                openAiApiKey = obj.optString("openAiApiKey", ""),
                appThemeId = obj.optString("appThemeId", "kangbas_classic").ifBlank { "kangbas_classic" },
                appBackdropMode = obj.optString("appBackdropMode", "balanced").ifBlank { "balanced" }
            )
        } catch (_: Exception) {
            StudioIntegrationConfig()
        }
    }

    private fun saveConfig(config: StudioIntegrationConfig) {
        _config.value = config
        val keysArr = JSONArray().apply {
            config.keys.forEach { item ->
                put(
                    JSONObject().apply {
                        put("key", item.key)
                        put("provider", item.provider.id)
                        put("label", item.label)
                        put("lastCredits", item.lastCredits ?: JSONObject.NULL)
                        put("statusNote", item.statusNote)
                        put("isError", item.isError)
                        put("lastCheckedAtMs", item.lastCheckedAtMs)
                    }
                )
            }
        }
        val savedEmailsArr = JSONArray().apply {
            config.savedProfileEmails.forEach { put(it) }
        }
        val extraUrlsObj = JSONObject().apply {
            config.providerBaseUrls.forEach { (k, v) -> put(k, v) }
        }
        val root = JSONObject().apply {
            put("keys", keysArr)
            put("providerMode", config.providerMode)
            put("kieBaseUrl", config.kieBaseUrl)
            put("sunoBaseUrl", config.sunoBaseUrl)
            put("providerBaseUrls", extraUrlsObj)
            put("cfDomain", config.cfDomain)
            put("cfWorkerUrl", config.cfWorkerUrl)
            put("cfApiToken", config.cfApiToken)
            put("cfAccountId", config.cfAccountId)
            put("cfDeployScriptName", config.cfDeployScriptName)
            put("activeProfileEmail", config.activeProfileEmail)
            put("savedProfileEmails", savedEmailsArr)
            put("geminiCaptionKey", config.geminiCaptionKey)
            put("openAiApiKey", config.openAiApiKey)
            put("appThemeId", config.appThemeId)
            put("appBackdropMode", config.appBackdropMode)
        }
        prefs.edit().putString(PREF_CONFIG_JSON, root.toString()).apply()
    }

    fun setAppTheme(themeId: String) {
        val clean = themeId.trim().ifBlank { "kangbas_classic" }
        if (_config.value.appThemeId == clean) return
        saveConfig(_config.value.copy(appThemeId = clean))
    }

    fun setAppBackdropMode(modeId: String) {
        val clean = modeId.trim().ifBlank { "balanced" }
        if (_config.value.appBackdropMode == clean) return
        saveConfig(_config.value.copy(appBackdropMode = clean))
    }

    companion object {
        private const val PREFS_NAME = "kangbas_studio_integrations_v1"
        private const val PREF_CONFIG_JSON = "config_json"

        @Volatile
        private var instance: StudioIntegrationRepository? = null

        fun getInstance(context: Context): StudioIntegrationRepository {
            return instance ?: synchronized(this) {
                instance ?: StudioIntegrationRepository(context).also { instance = it }
            }
        }

        fun formatCredits(value: Double): String {
            return if (value % 1.0 == 0.0) value.toLong().toString()
            else String.format(java.util.Locale.US, "%.1f", value)
        }

        internal fun inferProviderFromKeyFormat(token: String): ApiProviderType? {
            val clean = token.trim()
            return when {
                clean.startsWith("r8_") && clean.length >= 20 -> ApiProviderType.REPLICATE
                clean.startsWith("sk_") && !clean.startsWith("sk-") && clean.length >= 24 -> ApiProviderType.ELEVENLABS
                clean.startsWith("key_") && clean.length >= 24 -> ApiProviderType.RUNWAY
                Regex("""^[A-Za-z0-9_-]{8,}:[A-Za-z0-9_-]{8,}$""").matches(clean) -> ApiProviderType.FAL_AI
                else -> null
            }
        }

        internal fun detectLineProviderHint(line: String): ApiProviderType? {
            val lower = line.lowercase()
            return when {
                Regex("""\b(elevenlabs|eleven_labs|11labs|xi-api-key)\b""").containsMatchIn(lower) -> ApiProviderType.ELEVENLABS
                Regex("""\bmusicapi(\.ai)?\b""").containsMatchIn(lower) -> ApiProviderType.MUSICAPI
                Regex("""\bpiapi(\.ai)?\b""").containsMatchIn(lower) -> ApiProviderType.PIAPI
                Regex("""\brunway(ml)?\b""").containsMatchIn(lower) -> ApiProviderType.RUNWAY
                Regex("""\b(aimlapi|aiml|ai/ml)\b""").containsMatchIn(lower) -> ApiProviderType.AIML_API
                Regex("""\breplicate(\.com)?\b""").containsMatchIn(lower) -> ApiProviderType.REPLICATE
                Regex("""\bfal(\.ai)?\b""").containsMatchIn(lower) -> ApiProviderType.FAL_AI
                Regex("""\bsuno(api)?\b""").containsMatchIn(lower) -> ApiProviderType.SUNO_API
                Regex("""\bkie(\.ai|ai)?\b""").containsMatchIn(lower) -> ApiProviderType.KIE_AI
                else -> null
            }
        }

        internal fun extractCandidateTokensFromSegment(segment: String): List<String> {
            var cleaned = segment.trim()
            if (cleaned.isEmpty()) return emptyList()
            cleaned = cleaned
                .replace(Regex("""^\s*\d+[\.\)\-:]\s+"""), "")
                .replace(Regex("""^\s*[-*•]+\s+"""), "")
                .replace(Regex("""^\s*\[[^\]]+\]\s*"""), "")
                .replace(Regex("""(?i)\b(bearer|key)\s+"""), " ")
                .replace(
                    Regex("""(?i)^\s*(kie|suno|fal|replicate|aiml|aimlapi|runway|musicapi|piapi|elevenlabs|gemini|openai)[_a-z0-9.\-]*\s*[:=]\s*"""),
                    " "
                )
                .replace(Regex("""^\s*[A-Za-z_][A-Za-z0-9_.\-]{0,30}\s*=\s*"""), " ")
                .replace(Regex("""^\s*[A-Za-z_][A-Za-z0-9_.\-]{0,30}:\s+"""), " ")
            return cleaned
                .split(Regex("""[\s,;|\[\]{}()"'`]+"""))
                .map { it.trim() }
                .filter { token ->
                    token.length >= 14 &&
                        !token.startsWith("http", ignoreCase = true) &&
                        !token.contains("://") &&
                        !token.endsWith(":") &&
                        !token.all { ch -> ch.isDigit() } &&
                        Regex("""^[A-Za-z0-9][A-Za-z0-9._\-+/=:]{13,}$""").matches(token)
                }
        }

        fun parseBulkKeys(
            rawKeysInput: String,
            defaultProvider: ApiProviderType = ApiProviderType.AUTO
        ): List<ParsedKeyCandidate> {
            val trimmed = rawKeysInput.trim()
            if (trimmed.isEmpty()) return emptyList()

            val candidates = linkedMapOf<String, ParsedKeyCandidate>()

            fun registerToken(token: String, lineHint: ApiProviderType?) {
                val clean = token.trim()
                if (clean.isEmpty() || candidates.containsKey(clean)) return
                val isGemini = (clean.startsWith("AIza") && clean.length >= 30) ||
                    (clean.startsWith("AQ.") && clean.length >= 20)
                val isOpenAi = (clean.startsWith("sk-") && !clean.startsWith("sk-ant-") && clean.length >= 24)
                val formatHint = inferProviderFromKeyFormat(clean)
                val inferred = when {
                    isGemini -> ApiProviderType.AUTO
                    isOpenAi -> ApiProviderType.AUTO
                    lineHint != null -> lineHint
                    formatHint != null -> formatHint
                    else -> defaultProvider
                }
                candidates[clean] = ParsedKeyCandidate(
                    key = clean,
                    providerHint = inferred,
                    isGemini = isGemini,
                    isOpenAi = isOpenAi
                )
            }

            if (trimmed.startsWith("[")) {
                runCatching {
                    val arr = JSONArray(trimmed)
                    for (i in 0 until arr.length()) {
                        val el = arr.opt(i)
                        when (el) {
                            is String -> extractCandidateTokensFromSegment(el).forEach { registerToken(it, null) }
                            is JSONObject -> {
                                val keyVal = el.optString("key").ifBlank { el.optString("apiKey") }.ifBlank { el.optString("token") }.trim()
                                val provRaw = el.optString("provider").ifBlank { el.optString("type") }
                                val provHint = ApiProviderType.fromAny(provRaw).takeIf { it != ApiProviderType.AUTO }
                                extractCandidateTokensFromSegment(keyVal).forEach { registerToken(it, provHint) }
                            }
                        }
                    }
                }
            }

            trimmed.lines().forEach { line ->
                val lineHint = detectLineProviderHint(line)
                extractCandidateTokensFromSegment(line).forEach { token ->
                    registerToken(token, lineHint)
                }
            }

            return candidates.values.toList()
        }
    }
}
