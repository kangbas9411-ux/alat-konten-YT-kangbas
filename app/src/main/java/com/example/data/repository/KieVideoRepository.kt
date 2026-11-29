package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.DataOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

enum class KieVideoModelSpec(
    val id: String,
    val displayName: String,
    val badge: String,
    val description: String,
    val textModelSlug: String,
    val imageModelSlug: String,
    val creditsPerSec480p: Double,
    val creditsPerSec720p: Double,
    val creditsPerSec1080p: Double,
    val audioMultiplier: Double,
    val supportsAudioToggle: Boolean,
    val supportedDurations: List<Int>,
    val supportedResolutions: List<String>,
    val provider: ApiProviderType = ApiProviderType.KIE_AI
) {
    SEEDANCE_V1_LITE(
        id = "seedance_v1_lite",
        displayName = "Seedance V1 Lite",
        badge = "Irit 10 Kredit",
        description = "Seedance V1 Lite · Paling hemat (~10 Kredit/5s 480p) untuk saldo kunci terbatas",
        textModelSlug = "bytedance/v1-lite-text-to-video",
        imageModelSlug = "bytedance/v1-lite-image-to-video",
        creditsPerSec480p = 2.0,
        creditsPerSec720p = 4.5,
        creditsPerSec1080p = 9.0,
        audioMultiplier = 1.0,
        supportsAudioToggle = false,
        supportedDurations = listOf(5, 10),
        supportedResolutions = listOf("480p", "720p")
    ),
    SEEDANCE_2_5(
        id = "seedance_2_5",
        displayName = "Seedance 2.5",
        badge = "Utama",
        description = "Model flagship Seedance 2.5 · Multi-referensi gambar, gerakan natural & audio opsional",
        textModelSlug = "bytedance/seedance-2-5",
        imageModelSlug = "bytedance/seedance-2-5",
        creditsPerSec480p = 45.0,
        creditsPerSec720p = 63.0,
        creditsPerSec1080p = 158.0,
        audioMultiplier = 1.0,
        supportsAudioToggle = true,
        supportedDurations = listOf(5, 10, 15, 30),
        supportedResolutions = listOf("720p", "1080p")
    ),
    WAN_3_0(
        id = "wan_3_0",
        displayName = "Wan 3.0",
        badge = "Sinematik",
        description = "Alibaba Wan 3.0 · Detail tekstur tinggi, pencahayaan dramatis & gerak halus",
        textModelSlug = "wan/3-0-text-to-video",
        imageModelSlug = "wan/3-0-image-to-video",
        creditsPerSec480p = 40.0,
        creditsPerSec720p = 55.0,
        creditsPerSec1080p = 95.0,
        audioMultiplier = 1.2,
        supportsAudioToggle = true,
        supportedDurations = listOf(5, 10, 15, 30),
        supportedResolutions = listOf("720p", "1080p")
    ),
    KLING_4_0(
        id = "kling_4_0",
        displayName = "Kling 4.0",
        badge = "Pro",
        description = "Kling 4.0 · Konsistensi karakter kuat & sinematografi fisik realistis",
        textModelSlug = "kling-4.0/text-to-video",
        imageModelSlug = "kling-4.0/image-to-video",
        creditsPerSec480p = 50.0,
        creditsPerSec720p = 70.0,
        creditsPerSec1080p = 130.0,
        audioMultiplier = 1.5,
        supportsAudioToggle = true,
        supportedDurations = listOf(5, 10, 15, 30),
        supportedResolutions = listOf("720p", "1080p")
    ),
    SEEDANCE_2_0(
        id = "seedance_2_0",
        displayName = "Seedance 2.0",
        badge = "Hemat",
        description = "Seedance 2.0 · Cepat & efisien untuk konten harian & multi-gambar",
        textModelSlug = "bytedance/seedance-2-mini",
        imageModelSlug = "bytedance/seedance-2-mini",
        creditsPerSec480p = 25.0,
        creditsPerSec720p = 38.0,
        creditsPerSec1080p = 75.0,
        audioMultiplier = 1.0,
        supportsAudioToggle = true,
        supportedDurations = listOf(5, 10, 15, 30),
        supportedResolutions = listOf("720p", "1080p")
    ),
    VEO_3_1(
        id = "veo_3_1",
        displayName = "Veo 3.1",
        badge = "Veo",
        description = "Google Veo 3.1 via Kie.ai · Kualitas sinema tinggi & komposisi tajam",
        textModelSlug = "veo-3-1",
        imageModelSlug = "veo-3-1",
        creditsPerSec480p = 12.0,
        creditsPerSec720p = 12.0,
        creditsPerSec1080p = 51.0,
        audioMultiplier = 1.0,
        supportsAudioToggle = false,
        supportedDurations = listOf(5, 10, 15, 30),
        supportedResolutions = listOf("720p", "1080p")
    ),
    SEEDANCE_2_5_FLASH(
        id = "seedance_2_5_flash",
        displayName = "Seedance 2.5 Flash",
        badge = "Cepat",
        description = "Seedance 2.5 Flash · Rendering kilat untuk pratinjau cepat",
        textModelSlug = "bytedance/seedance-2-5-flash",
        imageModelSlug = "bytedance/seedance-2-5-flash",
        creditsPerSec480p = 30.0,
        creditsPerSec720p = 41.0,
        creditsPerSec1080p = 82.0,
        audioMultiplier = 1.0,
        supportsAudioToggle = true,
        supportedDurations = listOf(5, 10, 15, 30),
        supportedResolutions = listOf("720p", "1080p")
    ),
    FAL_KLING_2_1(
        id = "fal_kling_2_1",
        displayName = "fal.ai Kling 2.1",
        badge = "fal.ai",
        description = "Kling 2.1 via fal.ai Queue API · Pakai API Key fal.ai (key_id:secret)",
        textModelSlug = "fal-ai/kling-video/v2.1/standard/text-to-video",
        imageModelSlug = "fal-ai/kling-video/v2.1/standard/image-to-video",
        creditsPerSec480p = 4.0,
        creditsPerSec720p = 6.0,
        creditsPerSec1080p = 10.0,
        audioMultiplier = 1.0,
        supportsAudioToggle = false,
        supportedDurations = listOf(5, 10),
        supportedResolutions = listOf("720p", "1080p"),
        provider = ApiProviderType.FAL_AI
    ),
    RUNWAY_GEN4_TURBO(
        id = "runway_gen4_turbo",
        displayName = "Runway Gen-4 Turbo",
        badge = "Runway",
        description = "Runway ML Gen-4 Turbo · Video sinematik cepat pakai API Key Runway (key_...)",
        textModelSlug = "gen4_turbo",
        imageModelSlug = "gen4_turbo",
        creditsPerSec480p = 5.0,
        creditsPerSec720p = 5.0,
        creditsPerSec1080p = 10.0,
        audioMultiplier = 1.0,
        supportsAudioToggle = false,
        supportedDurations = listOf(5, 10),
        supportedResolutions = listOf("720p", "1080p"),
        provider = ApiProviderType.RUNWAY
    ),
    AIML_WAN_VIDEO(
        id = "aiml_wan_video",
        displayName = "AI/ML Wan 2.1 Video",
        badge = "AI/ML API",
        description = "Wan 2.1 T2V Turbo via AI/ML API · Gerak halus & multi-engine",
        textModelSlug = "alibaba/wan2.1-t2v-turbo",
        imageModelSlug = "alibaba/wan2.1-t2v-turbo",
        creditsPerSec480p = 6.0,
        creditsPerSec720p = 8.0,
        creditsPerSec1080p = 12.0,
        audioMultiplier = 1.0,
        supportsAudioToggle = false,
        supportedDurations = listOf(5, 10),
        supportedResolutions = listOf("480p", "720p"),
        provider = ApiProviderType.AIML_API
    ),
    PIAPI_KLING(
        id = "piapi_kling",
        displayName = "PiAPI Kling Video",
        badge = "PiAPI",
        description = "Kling Video via PiAPI Unified API · Pakai API Key PiAPI (X-API-Key)",
        textModelSlug = "kling",
        imageModelSlug = "kling",
        creditsPerSec480p = 4.0,
        creditsPerSec720p = 6.0,
        creditsPerSec1080p = 10.0,
        audioMultiplier = 1.0,
        supportsAudioToggle = false,
        supportedDurations = listOf(5, 10),
        supportedResolutions = listOf("720p", "1080p"),
        provider = ApiProviderType.PIAPI
    ),
    REPLICATE_MINIMAX_VIDEO(
        id = "replicate_minimax_video",
        displayName = "Replicate MiniMax Video-01",
        badge = "Replicate",
        description = "MiniMax Video-01 via Replicate API · Pakai API Token Replicate (r8_...)",
        textModelSlug = "minimax/video-01",
        imageModelSlug = "minimax/video-01",
        creditsPerSec480p = 1.0,
        creditsPerSec720p = 1.0,
        creditsPerSec1080p = 1.0,
        audioMultiplier = 1.0,
        supportsAudioToggle = false,
        supportedDurations = listOf(5, 10),
        supportedResolutions = listOf("720p"),
        provider = ApiProviderType.REPLICATE
    );

    fun estimateCredits(durationSec: Int, resolution: String, audioEnabled: Boolean): Int {
        val baseRate = when {
            resolution.equals("1080p", ignoreCase = true) -> creditsPerSec1080p
            resolution.equals("480p", ignoreCase = true) -> creditsPerSec480p
            else -> creditsPerSec720p
        }
        val audioFactor = if (supportsAudioToggle && audioEnabled) audioMultiplier else 1.0
        return (baseRate * durationSec.coerceAtLeast(1) * audioFactor).roundToInt().coerceAtLeast(1)
    }

    fun formattedOptionTitle(durationSec: Int, resolution: String, audioEnabled: Boolean): String {
        val cost = estimateCredits(durationSec, resolution, audioEnabled)
        return "$displayName — ~$cost Kredit"
    }
}

data class KieVideoRequest(
    val model: KieVideoModelSpec,
    val prompt: String,
    val referenceImageUris: List<Uri>,
    val audioEnabled: Boolean,
    val durationSec: Int,
    val resolution: String,
    val aspectRatio: String
)

sealed interface KieVideoGenerationResult {
    data class Success(
        val videoUrl: String,
        val modelUsed: KieVideoModelSpec,
        val keyMasked: String,
        val attemptedKeyCount: Int,
        val estimatedCredits: Int
    ) : KieVideoGenerationResult

    data class Failure(
        val message: String,
        val noKeysConfigured: Boolean = false
    ) : KieVideoGenerationResult
}

class KieVideoRepository(
    private val context: Context,
    private val integrationRepo: StudioIntegrationRepository = StudioIntegrationRepository.getInstance(context)
) {

    suspend fun generateVideo(
        request: KieVideoRequest,
        onProgress: (stepLabel: String, progressFraction: Float, keyMasked: String?) -> Unit
    ): KieVideoGenerationResult = withContext(Dispatchers.IO) {
        val allConfig = integrationRepo.config.value
        val targetProvider = request.model.provider
        val includeAuto = targetProvider == ApiProviderType.KIE_AI
        val totalProviderKeys = allConfig.keys.count {
            it.provider == targetProvider || (includeAuto && it.provider == ApiProviderType.AUTO)
        }

        // If user kept a Kie.ai model selected while only having fal/Runway/AI-ML/PiAPI/Replicate keys, auto-route to an active video provider key
        val videoCapableProviders = listOf(
            ApiProviderType.KIE_AI,
            ApiProviderType.FAL_AI,
            ApiProviderType.RUNWAY,
            ApiProviderType.AIML_API,
            ApiProviderType.PIAPI,
            ApiProviderType.REPLICATE
        )
        val fallbackProvider = if (targetProvider == ApiProviderType.KIE_AI && totalProviderKeys == 0) {
            videoCapableProviders.firstOrNull { prov ->
                integrationRepo.getSortedCandidatesForProvider(prov, includeAuto = false).isNotEmpty()
            }
        } else null

        val resolvedProvider = fallbackProvider ?: targetProvider
        val resolvedModel = if (fallbackProvider != null) {
            KieVideoModelSpec.entries.firstOrNull { it.provider == fallbackProvider } ?: request.model
        } else request.model

        val estimatedCost = resolvedModel.estimateCredits(
            durationSec = request.durationSec,
            resolution = request.resolution,
            audioEnabled = request.audioEnabled
        )
        val candidates = integrationRepo.getSortedCandidatesForProvider(
            provider = resolvedProvider,
            includeAuto = (resolvedProvider == ApiProviderType.KIE_AI),
            estimatedCredits = estimatedCost
        )

        val totalForResolved = allConfig.keys.count {
            it.provider == resolvedProvider || (resolvedProvider == ApiProviderType.KIE_AI && it.provider == ApiProviderType.AUTO)
        }
        if (totalForResolved == 0) {
            return@withContext KieVideoGenerationResult.Failure(
                message = "Belum ada API Key ${resolvedProvider.label} (atau Kie.ai / fal.ai / Runway / AI/ML / PiAPI / Replicate) yang tersimpan. Tambahkan kunci API di Pengaturan terlebih dahulu.",
                noKeysConfigured = true
            )
        }
        if (candidates.isEmpty()) {
            return@withContext KieVideoGenerationResult.Failure(
                message = "Semua API Key ${resolvedProvider.label} yang tersimpan berstatus error atau kreditnya habis. Cek saldo atau tambah key di Pengaturan.",
                noKeysConfigured = false
            )
        }

        if (resolvedProvider != ApiProviderType.KIE_AI) {
            return@withContext generateWithExternalVideoProvider(
                provider = resolvedProvider,
                model = resolvedModel,
                request = request.copy(model = resolvedModel),
                candidates = candidates,
                estimatedCost = estimatedCost,
                allConfig = allConfig,
                onProgress = onProgress
            )
        }

        val kieBase = allConfig.kieBaseUrl.trimEnd('/')
        var uploadedImageUrls: List<String>? = null
        val failures = mutableListOf<String>()
        var attempts = 0

        for (candidate in candidates) {
            currentCoroutineContext().ensureActive()
            attempts++
            val masked = maskKey(candidate.key)

            try {
                // Step 1: Upload reference images if provided
                val imageUrls = if (request.referenceImageUris.isEmpty()) {
                    emptyList()
                } else if (uploadedImageUrls != null && uploadedImageUrls.size == request.referenceImageUris.size) {
                    uploadedImageUrls
                } else {
                    val uploaded = mutableListOf<String>()
                    request.referenceImageUris.forEachIndexed { idx, uri ->
                        currentCoroutineContext().ensureActive()
                        onProgress(
                            "Mengunggah gambar referensi ${idx + 1}/${request.referenceImageUris.size}...",
                            0.10f + (0.15f * (idx + 1).toFloat() / request.referenceImageUris.size),
                            masked
                        )
                        val url = uploadImageToKie(uri, candidate.key)
                        uploaded.add(url)
                    }
                    uploadedImageUrls = uploaded
                    uploaded
                }

                // Step 2: Create video task on Kie.ai
                currentCoroutineContext().ensureActive()
                onProgress(
                    "Mengirim permintaan ke ${request.model.displayName}...",
                    0.30f,
                    masked
                )
                val taskId = createVideoTask(
                    kieBase = kieBase,
                    apiKey = candidate.key,
                    request = request,
                    imageUrls = imageUrls
                )

                // Step 3: Poll until completed
                val videoUrl = pollTaskUntilComplete(
                    kieBase = kieBase,
                    apiKey = candidate.key,
                    taskId = taskId,
                    modelName = request.model.displayName,
                    keyMasked = masked,
                    onProgress = onProgress
                )

                // Step 4: Refresh remaining credits in global repository so topbar Kredit updates automatically
                onProgress("Memperbarui sisa kredit...", 0.98f, masked)
                integrationRepo.refreshKeyCreditAfterUse(
                    keyValue = candidate.key,
                    usageLabel = "Video ${request.model.displayName} selesai"
                )

                return@withContext KieVideoGenerationResult.Success(
                    videoUrl = videoUrl,
                    modelUsed = request.model,
                    keyMasked = masked,
                    attemptedKeyCount = attempts,
                    estimatedCredits = estimatedCost
                )
            } catch (e: KieKeyRotationException) {
                failures.add("$masked: ${e.message}")
                integrationRepo.markKeyFailure(
                    keyValue = candidate.key,
                    errorDetail = e.message ?: "Kunci gagal / kredit habis",
                    isCreditExhausted = e.isCreditExhausted
                )
                onProgress(
                    "Kunci $masked bermasalah (${e.message}). Beralih ke kunci aktif berikutnya...",
                    0.08f,
                    masked
                )
                continue
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Terjadi kesalahan saat membuat video"
                failures.add("$masked: $msg")
                if (isQuotaOrAuthError(0, msg)) {
                    integrationRepo.markKeyFailure(
                        keyValue = candidate.key,
                        errorDetail = msg,
                        isCreditExhausted = msg.lowercase().let {
                            it.contains("credit") || it.contains("balance") || it.contains("insufficient")
                        }
                    )
                    continue
                }
                return@withContext KieVideoGenerationResult.Failure(
                    message = "Gagal membuat video dengan ${request.model.displayName}: $msg",
                    noKeysConfigured = false
                )
            }
        }

        val totalKnownPool = allConfig.totalKnownCredits ?: 0.0
        val maxSingleKey = allConfig.keys
            .filter { (it.provider == ApiProviderType.KIE_AI || it.provider == ApiProviderType.AUTO) && !it.isError }
            .mapNotNull { it.lastCredits }
            .maxOrNull() ?: 0.0

        val allCreditInsufficient = failures.isNotEmpty() && failures.all {
            val l = it.lowercase()
            l.contains("credit") || l.contains("balance") || l.contains("insufficient")
        }
        val detailMsg = if (allCreditInsufficient && totalKnownPool > 0.0) {
            "Saldo kunci terpecah: total ${StudioIntegrationRepository.formatCredits(totalKnownPool)} kredit tersebar di $totalForResolved kunci " +
                "(saldo 1 kunci maks ~${StudioIntegrationRepository.formatCredits(maxSingleKey)} kredit), sedangkan ${request.model.displayName} " +
                "butuh ~$estimatedCost kredit dalam 1 kunci. Pilih model Seedance V1 Lite (480p · 5s = ~10 Kredit) atau tambah saldo di 1 kunci."
        } else {
            "Gagal setelah mencoba $attempts kunci Kie.ai (${failures.lastOrNull() ?: "Error tidak diketahui"})."
        }

        KieVideoGenerationResult.Failure(
            message = detailMsg,
            noKeysConfigured = false
        )
    }

    private suspend fun generateWithExternalVideoProvider(
        provider: ApiProviderType,
        model: KieVideoModelSpec,
        request: KieVideoRequest,
        candidates: List<StoredApiKey>,
        estimatedCost: Int,
        allConfig: StudioIntegrationConfig,
        onProgress: (stepLabel: String, progressFraction: Float, keyMasked: String?) -> Unit
    ): KieVideoGenerationResult {
        val baseUrl = allConfig.baseUrlFor(provider)
        val failures = mutableListOf<String>()
        var attempts = 0

        for (candidate in candidates) {
            currentCoroutineContext().ensureActive()
            attempts++
            val masked = maskKey(candidate.key)
            try {
                onProgress("Mengirim tugas ke ${model.displayName} (${provider.label})...", 0.25f, masked)
                val videoUrl = when (provider) {
                    ApiProviderType.FAL_AI -> runFalVideoTask(candidate.key, model, request, masked, onProgress)
                    ApiProviderType.RUNWAY -> runRunwayVideoTask(baseUrl, candidate.key, model, request, masked, onProgress)
                    ApiProviderType.AIML_API -> runAimlVideoTask(baseUrl, candidate.key, model, request, masked, onProgress)
                    ApiProviderType.PIAPI -> runPiApiVideoTask(baseUrl, candidate.key, model, request, masked, onProgress)
                    ApiProviderType.REPLICATE -> runReplicateVideoTask(baseUrl, candidate.key, model, request, masked, onProgress)
                    else -> throw IllegalStateException("Provider ${provider.label} belum mendukung video di layar ini.")
                }
                onProgress("Memperbarui sisa kredit...", 0.98f, masked)
                integrationRepo.refreshKeyCreditAfterUse(
                    keyValue = candidate.key,
                    usageLabel = "Video ${model.displayName} selesai"
                )
                return KieVideoGenerationResult.Success(
                    videoUrl = videoUrl,
                    modelUsed = model,
                    keyMasked = masked,
                    attemptedKeyCount = attempts,
                    estimatedCredits = estimatedCost
                )
            } catch (e: KieKeyRotationException) {
                failures.add("$masked: ${e.message}")
                integrationRepo.markKeyFailure(
                    keyValue = candidate.key,
                    errorDetail = e.message ?: "Kunci gagal / kredit habis",
                    isCreditExhausted = e.isCreditExhausted
                )
                onProgress("Kunci $masked bermasalah (${e.message}). Beralih ke kunci berikutnya...", 0.10f, masked)
                continue
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Terjadi kesalahan saat membuat video"
                failures.add("$masked: $msg")
                if (isQuotaOrAuthError(0, msg)) {
                    integrationRepo.markKeyFailure(candidate.key, msg, isCreditError(0, msg))
                    continue
                }
                return KieVideoGenerationResult.Failure(
                    message = "Gagal membuat video dengan ${model.displayName}: $msg",
                    noKeysConfigured = false
                )
            }
        }
        return KieVideoGenerationResult.Failure(
            message = "Gagal setelah mencoba $attempts kunci ${provider.label} (${failures.lastOrNull() ?: "Error"}).",
            noKeysConfigured = false
        )
    }

    private suspend fun runFalVideoTask(
        apiKey: String,
        model: KieVideoModelSpec,
        request: KieVideoRequest,
        masked: String,
        onProgress: (String, Float, String?) -> Unit
    ): String {
        val headers = mapOf("Authorization" to "Key $apiKey")
        val body = JSONObject().apply {
            put("prompt", request.prompt.trim())
            put("duration", (if (request.durationSec >= 10) "10" else "5"))
            put("aspect_ratio", request.aspectRatio)
        }.toString()
        val (code, json, raw) = httpRequestJsonHeaders(
            urlStr = "https://queue.fal.run/${model.textModelSlug}",
            method = "POST",
            bodyJson = body,
            headers = headers
        )
        if (code !in 200..299 || json == null) {
            val err = extractError(json, raw, code)
            if (isQuotaOrAuthError(code, err)) throw KieKeyRotationException(err, isCreditError(code, err))
            throw IllegalStateException("fal.ai gagal: $err")
        }
        val statusUrl = json.optString("status_url").trim()
        val responseUrl = json.optString("response_url").trim()
        val directUrl = json.optJSONObject("video")?.optString("url").orEmpty()
        if (directUrl.startsWith("http")) return directUrl
        if (statusUrl.isBlank()) throw IllegalStateException("fal.ai tidak mengembalikan status_url.")

        for (i in 1..90) {
            currentCoroutineContext().ensureActive()
            onProgress("Merender video ${model.displayName}... (${i * 3} dtk)", (0.3f + i * 0.007f).coerceAtMost(0.95f), masked)
            val (sCode, sJson, _) = httpRequestJsonHeaders(statusUrl, "GET", null, headers)
            if (sCode in 200..299 && sJson != null) {
                val st = sJson.optString("status").uppercase()
                if (st == "COMPLETED") {
                    val targetUrl = responseUrl.ifBlank { statusUrl.removeSuffix("/status") }
                    val (_, rJson, rRaw) = httpRequestJsonHeaders(targetUrl, "GET", null, headers)
                    val vid = rJson?.optJSONObject("video")?.optString("url").orEmpty()
                        .ifBlank { rJson?.optJSONObject("output")?.optString("url").orEmpty() }
                    if (vid.startsWith("http")) return vid
                    throw IllegalStateException("fal.ai selesai tetapi URL video kosong ($rRaw).")
                }
                if (st == "FAILED" || st == "ERROR") {
                    throw IllegalStateException(sJson.optString("error").ifBlank { "Render video fal.ai gagal." })
                }
            }
            delay(3_000L)
        }
        throw IllegalStateException("Waktu tunggu render fal.ai habis.")
    }

    private suspend fun runRunwayVideoTask(
        baseUrl: String,
        apiKey: String,
        model: KieVideoModelSpec,
        request: KieVideoRequest,
        masked: String,
        onProgress: (String, Float, String?) -> Unit
    ): String {
        val headers = mapOf(
            "Authorization" to "Bearer $apiKey",
            "X-Runway-Version" to "2024-11-06"
        )
        val ratio = when (request.aspectRatio) {
            "9:16" -> "720:1280"
            "1:1" -> "960:960"
            else -> "1280:720"
        }
        val body = JSONObject().apply {
            put("model", model.textModelSlug)
            put("promptText", request.prompt.trim().take(1000))
            put("ratio", ratio)
            put("duration", if (request.durationSec >= 10) 10 else 5)
        }.toString()
        val (code, json, raw) = httpRequestJsonHeaders("$baseUrl/v1/text_to_video", "POST", body, headers)
        if (code !in 200..299 || json == null) {
            val err = extractError(json, raw, code)
            if (isQuotaOrAuthError(code, err)) throw KieKeyRotationException(err, isCreditError(code, err))
            throw IllegalStateException("Runway gagal: $err")
        }
        val taskId = json.optString("id").trim()
        if (taskId.isBlank()) throw IllegalStateException("Runway tidak mengembalikan task ID.")

        for (i in 1..90) {
            currentCoroutineContext().ensureActive()
            onProgress("Merender video ${model.displayName}... (${i * 3} dtk)", (0.3f + i * 0.007f).coerceAtMost(0.95f), masked)
            val (tCode, tJson, tRaw) = httpRequestJsonHeaders("$baseUrl/v1/tasks/${URLEncoder.encode(taskId, "UTF-8")}", "GET", null, headers)
            if (tCode in 200..299 && tJson != null) {
                val st = tJson.optString("status").uppercase()
                if (st == "SUCCEEDED") {
                    val outUrl = tJson.optJSONArray("output")?.optString(0)?.trim().orEmpty()
                    if (outUrl.startsWith("http")) return outUrl
                    throw IllegalStateException("Runway selesai tetapi output video kosong.")
                }
                if (st == "FAILED" || st == "CANCELED") {
                    throw IllegalStateException(tJson.optString("failure").ifBlank { extractError(tJson, tRaw, tCode) })
                }
            }
            delay(3_000L)
        }
        throw IllegalStateException("Waktu tunggu render Runway habis.")
    }

    private suspend fun runAimlVideoTask(
        baseUrl: String,
        apiKey: String,
        model: KieVideoModelSpec,
        request: KieVideoRequest,
        masked: String,
        onProgress: (String, Float, String?) -> Unit
    ): String {
        val headers = mapOf("Authorization" to "Bearer $apiKey")
        val body = JSONObject().apply {
            put("model", model.textModelSlug)
            put("prompt", request.prompt.trim())
            put("aspect_ratio", request.aspectRatio)
        }.toString()
        val (code, json, raw) = httpRequestJsonHeaders("$baseUrl/v2/video/generations", "POST", body, headers)
        if (code !in 200..299 || json == null) {
            val err = extractError(json, raw, code)
            if (isQuotaOrAuthError(code, err)) throw KieKeyRotationException(err, isCreditError(code, err))
            throw IllegalStateException("AI/ML API gagal: $err")
        }
        val genId = json.optString("id").ifBlank { json.optString("generation_id") }.trim()
        val directUrl = json.optJSONObject("video")?.optString("url").orEmpty()
        if (directUrl.startsWith("http")) return directUrl
        if (genId.isBlank()) throw IllegalStateException("AI/ML API tidak mengembalikan generation_id.")

        for (i in 1..90) {
            currentCoroutineContext().ensureActive()
            onProgress("Merender video ${model.displayName}... (${i * 3} dtk)", (0.3f + i * 0.007f).coerceAtMost(0.95f), masked)
            val (pCode, pJson, pRaw) = httpRequestJsonHeaders(
                "$baseUrl/v2/video/generations?generation_id=${URLEncoder.encode(genId, "UTF-8")}",
                "GET",
                null,
                headers
            )
            if (pCode in 200..299 && pJson != null) {
                val st = pJson.optString("status").lowercase()
                val vid = pJson.optJSONObject("video")?.optString("url").orEmpty()
                    .ifBlank { pJson.optJSONArray("output")?.optString(0).orEmpty() }
                if (vid.startsWith("http") && st !in listOf("failed", "error")) return vid
                if (st in listOf("failed", "error")) {
                    throw IllegalStateException(extractError(pJson, pRaw, pCode))
                }
            }
            delay(3_000L)
        }
        throw IllegalStateException("Waktu tunggu render AI/ML API habis.")
    }

    private suspend fun runPiApiVideoTask(
        baseUrl: String,
        apiKey: String,
        model: KieVideoModelSpec,
        request: KieVideoRequest,
        masked: String,
        onProgress: (String, Float, String?) -> Unit
    ): String {
        val headers = mapOf("X-API-Key" to apiKey)
        val body = JSONObject().apply {
            put("model", model.textModelSlug)
            put("task_type", "video_generation")
            put("input", JSONObject().apply {
                put("prompt", request.prompt.trim())
                put("aspect_ratio", request.aspectRatio)
                put("duration", if (request.durationSec >= 10) 10 else 5)
            })
        }.toString()
        val (code, json, raw) = httpRequestJsonHeaders("$baseUrl/api/v1/task", "POST", body, headers)
        if (code !in 200..299 || json == null) {
            val err = extractError(json, raw, code)
            if (isQuotaOrAuthError(code, err)) throw KieKeyRotationException(err, isCreditError(code, err))
            throw IllegalStateException("PiAPI gagal: $err")
        }
        val taskId = json.optJSONObject("data")?.optString("task_id").orEmpty()
            .ifBlank { json.optString("task_id").orEmpty() }
        if (taskId.isBlank()) throw IllegalStateException("PiAPI tidak mengembalikan task_id.")

        for (i in 1..90) {
            currentCoroutineContext().ensureActive()
            onProgress("Merender video ${model.displayName}... (${i * 3} dtk)", (0.3f + i * 0.007f).coerceAtMost(0.95f), masked)
            val (pCode, pJson, pRaw) = httpRequestJsonHeaders(
                "$baseUrl/api/v1/task/${URLEncoder.encode(taskId, "UTF-8")}",
                "GET",
                null,
                headers
            )
            if (pCode in 200..299 && pJson != null) {
                val data = pJson.optJSONObject("data") ?: pJson
                val st = data.optString("status").lowercase()
                val out = data.optJSONObject("output")
                val vid = out?.optString("video_url").orEmpty()
                    .ifBlank { out?.optJSONArray("works")?.optJSONObject(0)?.optJSONObject("video")?.optString("resource_without_watermark").orEmpty() }
                    .ifBlank { out?.optJSONArray("works")?.optJSONObject(0)?.optJSONObject("video")?.optString("resource").orEmpty() }
                if (vid.startsWith("http") && st in listOf("completed", "success", "succeeded", "")) return vid
                if (st in listOf("failed", "error")) {
                    val errMsg = data.optJSONObject("error")?.optString("message").orEmpty()
                        .ifBlank { extractError(pJson, pRaw, pCode) }
                    throw IllegalStateException(errMsg)
                }
            }
            delay(3_000L)
        }
        throw IllegalStateException("Waktu tunggu render PiAPI habis.")
    }

    private suspend fun runReplicateVideoTask(
        baseUrl: String,
        apiKey: String,
        model: KieVideoModelSpec,
        request: KieVideoRequest,
        masked: String,
        onProgress: (String, Float, String?) -> Unit
    ): String {
        val headers = mapOf("Authorization" to "Bearer $apiKey")
        val body = JSONObject().apply {
            put("input", JSONObject().apply {
                put("prompt", request.prompt.trim())
            })
        }.toString()
        val (code, json, raw) = httpRequestJsonHeaders(
            "$baseUrl/v1/models/${model.textModelSlug}/predictions",
            "POST",
            body,
            headers
        )
        if (code !in 200..299 || json == null) {
            val err = extractError(json, raw, code)
            if (isQuotaOrAuthError(code, err)) throw KieKeyRotationException(err, isCreditError(code, err))
            throw IllegalStateException("Replicate gagal: $err")
        }
        val predId = json.optString("id").trim()
        val pollUrl = json.optJSONObject("urls")?.optString("get").orEmpty()
            .ifBlank { "$baseUrl/v1/predictions/${URLEncoder.encode(predId, "UTF-8")}" }
        if (predId.isBlank() && !pollUrl.startsWith("http")) {
            throw IllegalStateException("Replicate tidak mengembalikan prediction ID.")
        }

        for (i in 1..90) {
            currentCoroutineContext().ensureActive()
            onProgress("Merender video ${model.displayName}... (${i * 3} dtk)", (0.3f + i * 0.007f).coerceAtMost(0.95f), masked)
            val (pCode, pJson, pRaw) = httpRequestJsonHeaders(pollUrl, "GET", null, headers)
            if (pCode in 200..299 && pJson != null) {
                val st = pJson.optString("status").lowercase()
                if (st == "succeeded") {
                    val outVal = pJson.opt("output")
                    val vid = when (outVal) {
                        is String -> outVal
                        is JSONArray -> outVal.optString(0)
                        else -> ""
                    }.trim()
                    if (vid.startsWith("http")) return vid
                    throw IllegalStateException("Replicate selesai tetapi output URL kosong.")
                }
                if (st in listOf("failed", "canceled")) {
                    throw IllegalStateException(pJson.optString("error").ifBlank { extractError(pJson, pRaw, pCode) })
                }
            }
            delay(3_000L)
        }
        throw IllegalStateException("Waktu tunggu render Replicate habis.")
    }

    private class KieKeyRotationException(
        message: String,
        val isCreditExhausted: Boolean
    ) : Exception(message)

    private fun uploadImageToKie(uri: Uri, apiKey: String): String {
        val resolver = context.contentResolver
        val fileBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Tidak dapat membaca file gambar referensi.")
        val fileName = resolveDisplayName(uri) ?: "ref_${System.currentTimeMillis()}.jpg"
        val mimeType = resolver.getType(uri) ?: "image/jpeg"

        val boundary = "----KangbasBoundary${System.currentTimeMillis()}"
        val lineEnd = "\r\n"
        val twoHyphens = "--"

        var conn: HttpURLConnection? = null
        try {
            conn = (URL("https://kieai.redpandaai.co/api/file-stream-upload").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doInput = true
                doOutput = true
                useCaches = false
                connectTimeout = 25_000
                readTimeout = 60_000
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            }

            DataOutputStream(conn.outputStream).use { dos ->
                // uploadPath part
                dos.writeBytes(twoHyphens + boundary + lineEnd)
                dos.writeBytes("Content-Disposition: form-data; name=\"uploadPath\"$lineEnd$lineEnd")
                dos.writeBytes("images/user-uploads$lineEnd")

                // file part
                dos.writeBytes(twoHyphens + boundary + lineEnd)
                dos.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"$fileName\"$lineEnd")
                dos.writeBytes("Content-Type: $mimeType$lineEnd$lineEnd")
                dos.write(fileBytes)
                dos.writeBytes(lineEnd)

                dos.writeBytes(twoHyphens + boundary + twoHyphens + lineEnd)
                dos.flush()
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } }.orEmpty()
            val json = runCatching { JSONObject(body) }.getOrNull()

            if (code !in 200..299) {
                val errMsg = extractError(json, body, code)
                if (isQuotaOrAuthError(code, errMsg)) {
                    throw KieKeyRotationException(errMsg, isCreditError(code, errMsg))
                }
                throw IllegalStateException("Upload gambar gagal: $errMsg")
            }

            val apiCode = json?.optInt("code", 200) ?: 200
            if (json != null && json.has("code") && apiCode != 200 && apiCode != 0) {
                val errMsg = extractError(json, body, apiCode)
                if (isQuotaOrAuthError(apiCode, errMsg)) {
                    throw KieKeyRotationException(errMsg, isCreditError(apiCode, errMsg))
                }
                throw IllegalStateException("Upload gambar ditolak: $errMsg")
            }

            val data = json?.optJSONObject("data")
            val downloadUrl = data?.optString("downloadUrl").orEmpty()
                .ifBlank { data?.optString("fileUrl").orEmpty() }
                .ifBlank { json?.optString("url").orEmpty() }
            if (downloadUrl.isBlank()) {
                throw IllegalStateException("Server upload tidak mengembalikan URL gambar.")
            }
            return downloadUrl
        } finally {
            conn?.disconnect()
        }
    }

    private fun createVideoTask(
        kieBase: String,
        apiKey: String,
        request: KieVideoRequest,
        imageUrls: List<String>
    ): String {
        val model = request.model
        val hasImages = imageUrls.isNotEmpty()
        val slugCandidates = when (model) {
            KieVideoModelSpec.WAN_3_0 -> if (hasImages) {
                listOf("wan/3-0-image-to-video", "wan/3-0-video", "wan/2-7-image-to-video", "wan/2-6-image-to-video")
            } else {
                listOf("wan/3-0-text-to-video", "wan/3-0-video", "wan/2-7-text-to-video", "wan/2-6-text-to-video")
            }
            KieVideoModelSpec.KLING_4_0 -> if (hasImages) {
                listOf("kling-4.0/image-to-video", "kling/3.0", "kling-2.6/image-to-video")
            } else {
                listOf("kling-4.0/text-to-video", "kling/3.0", "kling-2.6/text-to-video")
            }
            KieVideoModelSpec.SEEDANCE_2_0 -> listOf(
                "bytedance/seedance-2-mini",
                "bytedance/seedance-2.0",
                if (hasImages) "bytedance/v1-lite-image-to-video" else "bytedance/v1-lite-text-to-video"
            )
            KieVideoModelSpec.SEEDANCE_2_5 -> listOf("bytedance/seedance-2-5", "bytedance/seedance-2.5")
            KieVideoModelSpec.SEEDANCE_2_5_FLASH -> listOf("bytedance/seedance-2-5-flash", "bytedance/seedance-2-5")
            else -> listOf(if (hasImages) model.imageModelSlug else model.textModelSlug)
        }.distinct()

        val inputJson = JSONObject().apply {
            put("prompt", request.prompt.trim())
            when (model) {
                KieVideoModelSpec.SEEDANCE_V1_LITE -> {
                    if (hasImages) {
                        put("image_url", imageUrls.first())
                    }
                    put("aspect_ratio", request.aspectRatio)
                    put("resolution", if (request.resolution.equals("1080p", true)) "720p" else request.resolution)
                    put("duration", (if (request.durationSec >= 10) 10 else 5).toString())
                }
                KieVideoModelSpec.SEEDANCE_2_5,
                KieVideoModelSpec.SEEDANCE_2_5_FLASH,
                KieVideoModelSpec.SEEDANCE_2_0 -> {
                    if (hasImages) {
                        put("reference_image_urls", JSONArray(imageUrls))
                    }
                    put("aspect_ratio", request.aspectRatio)
                    put("resolution", request.resolution)
                    put("duration", request.durationSec)
                    put("generate_audio", request.audioEnabled)
                }
                KieVideoModelSpec.VEO_3_1 -> {
                    if (hasImages) {
                        put("image_urls", JSONArray(imageUrls))
                        put("generation_type", "FIRST_AND_LAST_FRAMES_2_VIDEO")
                    } else {
                        put("generation_type", "TEXT_2_VIDEO")
                    }
                    put("aspect_ratio", request.aspectRatio)
                    put("model", if (request.resolution.equals("1080p", true)) "veo3" else "veo3_fast")
                }
                KieVideoModelSpec.WAN_3_0,
                KieVideoModelSpec.KLING_4_0 -> {
                    if (hasImages) {
                        put("image_urls", JSONArray(imageUrls))
                    }
                    put("aspect_ratio", request.aspectRatio)
                    put("resolution", request.resolution)
                    put("duration", request.durationSec.toString())
                    put("sound", request.audioEnabled)
                    put("generate_audio", request.audioEnabled)
                }
                else -> {
                    if (hasImages) {
                        put("image_urls", JSONArray(imageUrls))
                    }
                    put("aspect_ratio", request.aspectRatio)
                    put("resolution", request.resolution)
                    put("duration", request.durationSec.toString())
                }
            }
        }

        var lastCreateError = "Gagal membuat task video di Kie.ai"
        for (slug in slugCandidates) {
            val payload = JSONObject().apply {
                put("model", slug)
                put("input", inputJson)
            }.toString()

            val (code, json, rawBody) = httpRequestJson(
                urlStr = "$kieBase/api/v1/jobs/createTask",
                method = "POST",
                bodyJson = payload,
                bearerToken = apiKey
            )

            val apiCode = json?.optInt("code", 200) ?: 200
            if (code in 200..299 && (json == null || !json.has("code") || apiCode == 200 || apiCode == 0)) {
                val taskId = json?.optJSONObject("data")?.optString("taskId").orEmpty()
                    .ifBlank { json?.optString("taskId").orEmpty() }
                if (taskId.isNotBlank()) return taskId
                lastCreateError = "Kie.ai tidak mengembalikan Task ID."
                continue
            }

            val errMsg = extractError(json, rawBody, if (code !in 200..299) code else apiCode)
            val effectiveCode = if (code !in 200..299) code else apiCode

            // Fallback to dedicated Kie.ai Veo endpoint if unified jobs/createTask does not recognize veo-3-1
            if (request.model == KieVideoModelSpec.VEO_3_1 && !isQuotaOrAuthError(effectiveCode, errMsg)) {
                val veoBody = JSONObject().apply {
                    put("prompt", request.prompt.trim())
                    put("model", if (request.resolution.equals("1080p", true)) "veo3" else "veo3_fast")
                    put("aspectRatio", request.aspectRatio)
                    put("generationType", if (imageUrls.isNotEmpty()) "FIRST_AND_LAST_FRAMES_2_VIDEO" else "TEXT_2_VIDEO")
                    if (imageUrls.isNotEmpty()) put("imageUrls", JSONArray(imageUrls))
                }.toString()
                val (vCode, vJson, vRaw) = httpRequestJson(
                    urlStr = "$kieBase/api/v1/veo/generate",
                    method = "POST",
                    bodyJson = veoBody,
                    bearerToken = apiKey
                )
                val vApiCode = vJson?.optInt("code", 200) ?: 200
                if (vCode in 200..299 && vJson != null && (!vJson.has("code") || vApiCode == 200 || vApiCode == 0)) {
                    val veoTaskId = vJson.optJSONObject("data")?.optString("taskId").orEmpty()
                        .ifBlank { vJson.optString("taskId").orEmpty() }
                    if (veoTaskId.isNotBlank()) return "VEO_DIRECT:$veoTaskId"
                } else {
                    val vErr = extractError(vJson, vRaw, if (vCode !in 200..299) vCode else vApiCode)
                    val vEff = if (vCode !in 200..299) vCode else vApiCode
                    if (isQuotaOrAuthError(vEff, vErr)) {
                        throw KieKeyRotationException(vErr, isCreditError(vEff, vErr))
                    }
                    lastCreateError = vErr
                }
            }

            if (isQuotaOrAuthError(effectiveCode, errMsg)) {
                throw KieKeyRotationException(errMsg, isCreditError(effectiveCode, errMsg))
            }
            lastCreateError = errMsg
        }

        throw IllegalStateException(lastCreateError)
    }

    private suspend fun pollTaskUntilComplete(
        kieBase: String,
        apiKey: String,
        taskId: String,
        modelName: String,
        keyMasked: String,
        onProgress: (String, Float, String?) -> Unit
    ): String {
        val isVeoDirect = taskId.startsWith("VEO_DIRECT:")
        val actualTaskId = if (isVeoDirect) taskId.removePrefix("VEO_DIRECT:") else taskId
        val maxPolls = 100 // ~5 minutes at 3s intervals
        for (attempt in 1..maxPolls) {
            currentCoroutineContext().ensureActive()
            val progress = (0.34f + (attempt.toFloat() / maxPolls) * 0.60f).coerceAtMost(0.95f)
            val elapsedSec = attempt * 3
            onProgress(
                "Merender video dengan $modelName... (${elapsedSec} dtk)",
                progress,
                keyMasked
            )

            val encodedId = URLEncoder.encode(actualTaskId, "UTF-8")
            val pollUrl = if (isVeoDirect) {
                "$kieBase/api/v1/veo/record-info?taskId=$encodedId"
            } else {
                "$kieBase/api/v1/jobs/recordInfo?taskId=$encodedId"
            }
            val (code, json, rawBody) = httpRequestJson(
                urlStr = pollUrl,
                method = "GET",
                bodyJson = null,
                bearerToken = apiKey
            )

            if (code !in 200..299) {
                val errMsg = extractError(json, rawBody, code)
                if (isQuotaOrAuthError(code, errMsg)) {
                    throw KieKeyRotationException(errMsg, isCreditError(code, errMsg))
                }
            } else if (json != null) {
                val apiCode = json.optInt("code", 200)
                if (json.has("code") && apiCode != 200 && apiCode != 0) {
                    val errMsg = extractError(json, rawBody, apiCode)
                    if (isQuotaOrAuthError(apiCode, errMsg)) {
                        throw KieKeyRotationException(errMsg, isCreditError(apiCode, errMsg))
                    }
                    throw IllegalStateException(errMsg)
                }

                val data = json.optJSONObject("data") ?: JSONObject()
                val resultObj = when (val rawRes = data.opt("resultJson")) {
                    is JSONObject -> rawRes
                    is String -> runCatching { JSONObject(rawRes) }.getOrNull() ?: JSONObject()
                    else -> JSONObject()
                }

                val videoUrl = data.optString("videoUrl").trim()
                    .ifBlank { data.optJSONArray("resultUrls")?.optString(0)?.trim().orEmpty() }
                    .ifBlank { resultObj.optJSONArray("resultUrls")?.optString(0)?.trim().orEmpty() }
                    .ifBlank { resultObj.optString("videoUrl").trim() }
                    .ifBlank { resultObj.optString("url").trim() }

                val state = data.optString("state").ifBlank { data.optString("status") }.trim().lowercase()

                if (videoUrl.isNotBlank() && (state in listOf("", "success", "succeeded", "completed") || videoUrl.startsWith("http"))) {
                    return videoUrl
                }
                if (state in listOf("fail", "failed", "error")) {
                    val failMsg = data.optString("failMsg").ifBlank { data.optString("errorMessage") }
                        .ifBlank { "Pembuatan video gagal di server Kie.ai." }
                    if (isQuotaOrAuthError(0, failMsg)) {
                        throw KieKeyRotationException(failMsg, isCreditError(0, failMsg))
                    }
                    throw IllegalStateException(failMsg)
                }
            }

            delay(3_000L)
        }
        throw IllegalStateException("Waktu tunggu render video habis. Coba lagi atau periksa riwayat di Kie.ai.")
    }

    private fun httpRequestJson(
        urlStr: String,
        method: String,
        bodyJson: String?,
        bearerToken: String
    ): Triple<Int, JSONObject?, String> {
        return httpRequestJsonHeaders(
            urlStr = urlStr,
            method = method,
            bodyJson = bodyJson,
            headers = mapOf("Authorization" to "Bearer $bearerToken")
        )
    }

    private fun httpRequestJsonHeaders(
        urlStr: String,
        method: String,
        bodyJson: String?,
        headers: Map<String, String>
    ): Triple<Int, JSONObject?, String> {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 20_000
                readTimeout = 45_000
                setRequestProperty("Accept", "application/json")
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
                if (bodyJson != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
            }
            if (bodyJson != null) {
                conn.outputStream.use { os ->
                    os.write(bodyJson.toByteArray(Charsets.UTF_8))
                    os.flush()
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } }.orEmpty()
            val json = runCatching {
                if (body.trim().startsWith("{")) JSONObject(body) else null
            }.getOrNull()
            Triple(code, json, body)
        } catch (e: Exception) {
            Triple(0, null, e.localizedMessage ?: "Jaringan bermasalah")
        } finally {
            conn?.disconnect()
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun extractError(json: JSONObject?, rawBody: String, code: Int): String {
        if (json != null) {
            val errObj = json.optJSONObject("error")?.optString("message")?.trim().orEmpty()
            if (errObj.isNotEmpty()) return errObj
            val errStr = json.optString("error").trim()
            if (errStr.isNotEmpty() && !errStr.startsWith("{")) return errStr
            val msg = json.optString("msg").trim().ifBlank { json.optString("message").trim() }
            if (msg.isNotEmpty()) return msg
        }
        return rawBody.takeIf { it.isNotBlank() && it.length < 180 } ?: "HTTP $code"
    }

    private fun isCreditError(code: Int, message: String): Boolean {
        val lower = message.lowercase()
        return code == 402 ||
            lower.contains("credit") ||
            lower.contains("balance") ||
            lower.contains("insufficient")
    }

    private fun isQuotaOrAuthError(code: Int, message: String): Boolean {
        val lower = message.lowercase()
        return code in listOf(401, 402, 403, 429) ||
            lower.contains("credit") ||
            lower.contains("balance") ||
            lower.contains("insufficient") ||
            lower.contains("quota") ||
            lower.contains("unauthorized") ||
            lower.contains("invalid") ||
            lower.contains("expired") ||
            lower.contains("limit")
    }

    private fun maskKey(raw: String): String {
        return if (raw.length <= 8) raw else "${raw.take(4)}••${raw.takeLast(4)}"
    }
}
