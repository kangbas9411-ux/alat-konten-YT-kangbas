package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.data.model.ContentPlanResult
import com.example.data.model.MusicStudioResult
import com.example.data.model.PlanDayItem
import com.example.data.model.ScriptHookResult
import com.example.data.model.SeoPackageResult
import com.example.util.SmartTypoHelper
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class CreatorAiRepository(
    appContext: Context? = null
) {

    private val integrationRepo: StudioIntegrationRepository? =
        appContext?.applicationContext?.let { StudioIntegrationRepository.getInstance(it) }

    private val generalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content {
                text(
                    "Kamu adalah asisten ahli kreator konten digital untuk platform Kangbas Studio (kangbas.my.id). " +
                        "Berikan jawaban praktis, terstruktur, ramah bagi kreator pemula hingga mahir di Indonesia, dan langsung bisa dieksekusi. " +
                        SmartTypoHelper.TYPO_TOLERANT_AI_INSTRUCTION
                )
            }
        )
    }

    private val seoModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "targetKeyword" to Schema.string("Kata kunci SEO utama"),
                "titles" to Schema.array(Schema.string(), "5 judul video YouTube yang menarik klik dan ramah SEO"),
                "thumbnailText" to Schema.string("Teks singkat 2-4 kata untuk thumbnail agar CTR tinggi"),
                "description" to Schema.string("Deskripsi video YouTube teroptimasi SEO lengkap dengan hook awal dan CTA"),
                "tags" to Schema.array(Schema.string(), "10-15 tag YouTube relevan")
            )
        )
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    private val plannerModel by lazy {
        val dayItemSchema = Schema.obj(
            properties = mapOf(
                "dayNumber" to Schema.integer("Nomor hari ke-N"),
                "topic" to Schema.string("Judul atau topik konten hari tersebut"),
                "contentType" to Schema.string("Tipe konten seperti Edukasi, Cerita, Tips, atau Review"),
                "hook" to Schema.string("Kalimat pembuka 3 detik pertama yang memancing penonton"),
                "angle" to Schema.string("Sudut pandang penyampaian konten"),
                "callToAction" to Schema.string("Ajakan interaksi di akhir video")
            )
        )
        val planSchema = Schema.obj(
            properties = mapOf(
                "campaignTitle" to Schema.string("Nama kampanye atau seri konten"),
                "strategySummary" to Schema.string("Ringkasan strategi konten"),
                "days" to Schema.array(dayItemSchema, "Daftar rencana konten harian")
            )
        )
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = planSchema
            }
        )
    }

    private val musicModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "songTitle" to Schema.string("Judul lagu atau karya audio"),
                "tempoAndMood" to Schema.string("Tempo (BPM) dan suasana musik"),
                "stylePrompt" to Schema.string("Prompt bahasa Inggris siap pakai untuk generator musik AI seperti Suno atau Udio"),
                "lyrics" to Schema.string("Lirik lengkap dengan struktur [Verse], [Chorus], [Bridge]"),
                "voiceoverIntro" to Schema.string("Naskah narasi/voiceover pembuka untuk video")
            )
        )
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    private val scriptModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "hooks" to Schema.array(Schema.string(), "3 variasi hook pembuka 3 detik pertama"),
                "scriptBody" to Schema.string("Naskah lengkap terstruktur (Pembuka, Isi, Penutup)"),
                "caption" to Schema.string("Caption menarik untuk postingan"),
                "hashtags" to Schema.array(Schema.string(), "8-12 hashtag relevan diawali #")
            )
        )
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    private fun createImageModel(aspectRatio: AspectRatio) =
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(aspectRatio)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )

    private suspend fun executeTextOrJson(
        prompt: String,
        jsonInstructionPrompt: String,
        systemInstruction: String,
        firebaseBlock: suspend () -> String?
    ): String {
        var firebaseErr: Exception? = null
        try {
            val txt = firebaseBlock()?.trim().orEmpty()
            if (txt.isNotEmpty()) return txt
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            firebaseErr = e
        }

        val repo = integrationRepo
        var restErr: String? = null
        var kieErr: String? = null
        if (repo != null) {
            // Tier 2: Saved Gemini API Key REST (AIza... or AQ....)
            if (repo.config.value.geminiCaptionKey.isNotBlank()) {
                when (
                    val rest = repo.sendGeminiRestCompletion(
                        prompt = jsonInstructionPrompt,
                        systemInstruction = systemInstruction,
                        jsonMode = jsonInstructionPrompt != prompt,
                        temperature = 0.4f
                    )
                ) {
                    is KieChatCompletionResult.Success -> if (rest.replyText.isNotBlank()) return rest.replyText
                    is KieChatCompletionResult.Failure -> restErr = rest.message
                }
            }

            // Tier 3: Active Kie.ai key pool
            when (
                val kieResult = repo.sendKieChatCompletion(
                    history = listOf(
                        KieChatMessagePayload("system", systemInstruction),
                        KieChatMessagePayload("user", jsonInstructionPrompt)
                    ),
                    model = "gpt-4o-mini"
                )
            ) {
                is KieChatCompletionResult.Success -> if (kieResult.replyText.isNotBlank()) return kieResult.replyText
                is KieChatCompletionResult.Failure -> {
                    if (!kieResult.noKeysConfigured || restErr == null) {
                        kieErr = kieResult.message
                    }
                }
            }
        }

        val combined = listOfNotNull(restErr, kieErr).joinToString(" | ")
        if (combined.isNotBlank()) {
            throw IllegalStateException(formatFriendlyAiError(combined, firebaseErr))
        }
        throw IllegalStateException(
            formatFriendlyAiError(
                firebaseErr?.localizedMessage ?: "Layanan AI belum merespons. Pastikan API Key Kie.ai atau Gemini aktif di Pengaturan.",
                firebaseErr
            )
        )
    }

    private fun formatFriendlyAiError(primaryDetail: String, firebaseErr: Exception?): String {
        val fbMsg = firebaseErr?.localizedMessage.orEmpty()
        val isFreeTierUnavailable = fbMsg.contains("free tier is not available", ignoreCase = true) ||
            fbMsg.contains("project-unavailable", ignoreCase = true) ||
            primaryDetail.contains("free tier is not available", ignoreCase = true)
        return if (isFreeTierUnavailable && !primaryDetail.contains("Gemini API Key", ignoreCase = true)) {
            "Layanan bawaan Firebase Gemini memerlukan paket Blaze atau kunci cadangan. Pastikan Anda mengisi Gemini API Key (AIza.../AQ...) atau API Key Kie.ai ber-saldo di Pengaturan. Detail: $primaryDetail"
        } else {
            primaryDetail
        }
    }

    private fun extractJsonObject(raw: String): JSONObject {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val firstBrace = cleaned.indexOf('{')
        val lastBrace = cleaned.lastIndexOf('}')
        val slice = if (firstBrace >= 0 && lastBrace > firstBrace) {
            cleaned.substring(firstBrace, lastBrace + 1)
        } else {
            cleaned
        }
        return JSONObject(slice)
    }

    suspend fun generateSeoPackage(
        topic: String,
        niche: String,
        language: String
    ): SeoPackageResult = withTimeout(60_000L) {
        val cleanTopic = SmartTypoHelper.normalizePhraseLocally(topic).normalized
        val cleanNiche = SmartTypoHelper.normalizePhraseLocally(niche).normalized
        val prompt = """
            Kamu adalah Asisten SEO YouTube ahli untuk kreator digital Kangbas Studio.
            ${SmartTypoHelper.TYPO_TOLERANT_AI_INSTRUCTION}
            Buat paket optimasi SEO YouTube lengkap dalam bahasa $language untuk:
            - Topik video: $cleanTopic (input asli: $topic)
            - Niche channel: $cleanNiche (input asli: $niche)
            Berikan 5 variasi judul yang tinggi CTR, teks thumbnail singkat, deskripsi SEO lengkap, dan 12 tag relevan.
        """.trimIndent()
        val jsonPrompt = """
            $prompt

            WAJIB balas HANYA berupa 1 objek JSON valid tanpa teks tambahan dengan key persis:
            {"targetKeyword": "string", "titles": ["string", "string", "string", "string", "string"], "thumbnailText": "string", "description": "string", "tags": ["string"]}
        """.trimIndent()

        val raw = executeTextOrJson(
            prompt = prompt,
            jsonInstructionPrompt = jsonPrompt,
            systemInstruction = "Kamu asisten SEO YouTube profesional Kangbas Studio. Jawab akurat dalam JSON valid."
        ) {
            seoModel.generateContent(prompt).text
        }
        val json = extractJsonObject(raw)
        val titlesJson = json.optJSONArray("titles") ?: JSONArray()
        val tagsJson = json.optJSONArray("tags") ?: JSONArray()
        SeoPackageResult(
            titles = (0 until titlesJson.length()).map { titlesJson.optString(it) }.filter { it.isNotBlank() },
            description = json.optString("description"),
            tags = (0 until tagsJson.length()).map { tagsJson.optString(it) }.filter { it.isNotBlank() },
            thumbnailText = json.optString("thumbnailText"),
            targetKeyword = json.optString("targetKeyword", cleanTopic)
        )
    }

    suspend fun generateContentPlan(
        niche: String,
        dayCount: Int,
        contentType: String,
        angle: String,
        language: String
    ): ContentPlanResult = withTimeout(60_000L) {
        val cleanNiche = SmartTypoHelper.normalizePhraseLocally(niche).normalized
        val prompt = """
            Kamu adalah Content Strategist untuk kreator digital Indonesia.
            ${SmartTypoHelper.TYPO_TOLERANT_AI_INSTRUCTION}
            Susun Plan Konten sebanyak $dayCount hari dalam bahasa $language.
            - Niche / Topik utama: $cleanNiche (input asli: $niche)
            - Fokus tipe konten: $contentType
            - Sudut pandang (Angle): $angle
            Setiap hari harus punya topik konkret, tipe konten, hook pembuka, angle, dan CTA yang jelas.
        """.trimIndent()
        val jsonPrompt = """
            $prompt

            WAJIB balas HANYA berupa 1 objek JSON valid tanpa teks lain:
            {"campaignTitle": "string", "strategySummary": "string", "days": [{"dayNumber": 1, "topic": "string", "contentType": "string", "hook": "string", "angle": "string", "callToAction": "string"}]}
        """.trimIndent()

        val raw = executeTextOrJson(
            prompt = prompt,
            jsonInstructionPrompt = jsonPrompt,
            systemInstruction = "Kamu ahli Content Planner & Strategist Kangbas Studio. Balas JSON valid."
        ) {
            plannerModel.generateContent(prompt).text
        }
        val json = extractJsonObject(raw)
        val daysJson = json.optJSONArray("days") ?: JSONArray()
        val days = (0 until daysJson.length()).map { idx ->
            val obj = daysJson.getJSONObject(idx)
            PlanDayItem(
                dayNumber = obj.optInt("dayNumber", idx + 1),
                topic = obj.optString("topic"),
                contentType = obj.optString("contentType", contentType),
                hook = obj.optString("hook"),
                angle = obj.optString("angle", angle),
                callToAction = obj.optString("callToAction")
            )
        }
        ContentPlanResult(
            campaignTitle = json.optString("campaignTitle", "Rencana Konten $cleanNiche"),
            strategySummary = json.optString("strategySummary"),
            days = days
        )
    }

    suspend fun enhanceImagePrompt(
        idea: String,
        style: String
    ): String = withTimeout(45_000L) {
        val prompt = """
            Ubah ide visual berikut menjadi satu prompt gambar AI berbahasa Inggris yang sangat detail, hidup, dan cocok untuk generator gambar AI (fokus pada pencahayaan, komposisi, warna, dan gaya $style).
            Balas HANYA dengan teks prompt final tanpa penjelasan tambahan.
            Ide: $idea
        """.trimIndent()
        executeTextOrJson(
            prompt = prompt,
            jsonInstructionPrompt = prompt,
            systemInstruction = "Kamu adalah prompt engineer visual AI. Balas hanya prompt bahasa Inggris final."
        ) {
            generalModel.generateContent(prompt).text
        }
    }

    suspend fun generateImage(
        prompt: String,
        aspectRatio: AspectRatio
    ): Bitmap = withTimeout(120_000L) {
        // Tier 1: Firebase AI Logic
        var firstFailure: Exception? = null
        try {
            val model = createImageModel(aspectRatio)
            val response = model.generateContent(prompt)
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            if (imagePart?.image != null) {
                return@withTimeout imagePart.image
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            firstFailure = e
        }

        val ratioString = when (aspectRatio) {
            AspectRatio.PORTRAIT_9x16 -> "9:16"
            AspectRatio.SQUARE_1x1 -> "1:1"
            else -> "16:9"
        }

        // Tier 2: User Gemini REST API (if Gemini key configured)
        var tier2Err: Exception? = null
        val gemKey = integrationRepo?.config?.value?.geminiCaptionKey?.trim().orEmpty()
        if (gemKey.isNotEmpty()) {
            try {
                val gemBitmap = generateGeminiRestImage(prompt, ratioString, gemKey)
                if (gemBitmap != null) return@withTimeout gemBitmap
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                tier2Err = e
            }
        }

        // Tier 3: Kie.ai Image Generation API using active pool keys
        if (integrationRepo != null) {
            val kieUrlRes = integrationRepo.generateKieImageUrl(prompt, ratioString)
            val imageUrl = kieUrlRes.getOrNull()
            if (!imageUrl.isNullOrBlank()) {
                return@withTimeout downloadBitmapFromUrl(imageUrl)
            }
            val kieErr = kieUrlRes.exceptionOrNull()
            if (kieErr != null) {
                val msg = listOfNotNull(tier2Err?.localizedMessage, kieErr.localizedMessage)
                    .distinct()
                    .joinToString(" | ")
                throw IllegalStateException(formatFriendlyAiError(msg.ifBlank { "Gagal membuat gambar AI." }, firstFailure))
            }
        }

        val fallbackErr = tier2Err ?: firstFailure
        throw IllegalStateException(
            formatFriendlyAiError(
                fallbackErr?.localizedMessage ?: "Gagal membuat gambar AI.",
                firstFailure
            )
        )
    }

    private suspend fun generateGeminiRestImage(
        prompt: String,
        aspectRatio: String,
        geminiKey: String
    ): Bitmap? = withContext(Dispatchers.IO) {
        val cleanKey = geminiKey.trim()
        val encodedKey = URLEncoder.encode(cleanKey, "UTF-8")
        val endpoints = if (cleanKey.startsWith("AQ.")) {
            listOf(
                "https://aiplatform.googleapis.com/v1/publishers/google/models/gemini-2.5-flash-image:generateContent?key=$encodedKey",
                "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-image:generateContent?key=$encodedKey"
            )
        } else {
            listOf(
                "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-image:generateContent?key=$encodedKey",
                "https://aiplatform.googleapis.com/v1/publishers/google/models/gemini-2.5-flash-image:generateContent?key=$encodedKey"
            )
        }
        val body = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            put(
                "generationConfig",
                JSONObject().apply {
                    put("responseModalities", JSONArray().put("IMAGE"))
                    put("imageConfig", JSONObject().put("aspectRatio", aspectRatio))
                }
            )
        }.toString()

        var lastErr = "Gagal merender gambar dengan Gemini Key."
        for (url in endpoints) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 20_000
                    readTimeout = 60_000
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("x-goog-api-key", cleanKey)
                }
                conn.outputStream.use {
                    it.write(body.toByteArray(Charsets.UTF_8))
                    it.flush()
                }
                val code = conn.responseCode
                if (code in 200..299) {
                    val raw = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                    val json = JSONObject(raw)
                    val parts = json.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
                    if (parts != null) {
                        for (i in 0 until parts.length()) {
                            val inlineData = parts.optJSONObject(i)?.optJSONObject("inlineData")
                                ?: parts.optJSONObject(i)?.optJSONObject("inline_data")
                            val b64 = inlineData?.optString("data").orEmpty()
                            if (b64.isNotBlank()) {
                                val bytes = Base64.decode(b64, Base64.DEFAULT)
                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { return@withContext it }
                            }
                        }
                    }
                } else {
                    val errRaw = conn.errorStream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } }.orEmpty()
                    val errMsg = runCatching { JSONObject(errRaw).optJSONObject("error")?.optString("message") }.getOrNull()
                        ?.takeIf { !it.isNullOrBlank() } ?: "Gemini HTTP $code"
                    lastErr = errMsg
                }
            } catch (e: Exception) {
                lastErr = e.localizedMessage ?: lastErr
            } finally {
                conn?.disconnect()
            }
        }
        throw IllegalStateException("Gemini Image error: $lastErr")
    }

    private suspend fun downloadBitmapFromUrl(imageUrl: String): Bitmap = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 45_000
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Gagal mengunduh gambar (HTTP $code).")
            }
            val bytes = conn.inputStream.use { it.readBytes() }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IllegalStateException("Format gambar tidak dapat didekode.")
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun generateMusicConcept(
        topic: String,
        genre: String,
        mood: String,
        language: String
    ): MusicStudioResult = withTimeout(60_000L) {
        val cleanTopic = SmartTypoHelper.normalizePhraseLocally(topic).normalized
        val prompt = """
            Kamu adalah produser Kampung Music & Audio Studio di Kangbas Studio.
            ${SmartTypoHelper.TYPO_TOLERANT_AI_INSTRUCTION}
            Buat konsep lagu dan audio kreator untuk:
            - Tema / Cerita: $cleanTopic (input asli: $topic)
            - Genre musik: $genre
            - Suasana (Mood): $mood
            - Bahasa lirik & narasi: $language
            Sertakan judul lagu, tempo & mood, prompt gaya musik berbahasa Inggris untuk Suno/Udio, lirik lengkap [Verse]/[Chorus]/[Bridge], serta naskah voiceover pembuka video.
        """.trimIndent()
        val jsonPrompt = """
            $prompt

            WAJIB balas HANYA berupa 1 objek JSON valid tanpa teks tambahan:
            {"songTitle": "string", "tempoAndMood": "string", "stylePrompt": "string", "lyrics": "string", "voiceoverIntro": "string"}
        """.trimIndent()

        val raw = executeTextOrJson(
            prompt = prompt,
            jsonInstructionPrompt = jsonPrompt,
            systemInstruction = "Kamu produser musik AI Kangbas Studio. Jawab hanya JSON valid."
        ) {
            musicModel.generateContent(prompt).text
        }
        val json = extractJsonObject(raw)
        MusicStudioResult(
            songTitle = json.optString("songTitle", cleanTopic),
            stylePrompt = json.optString("stylePrompt"),
            tempoAndMood = json.optString("tempoAndMood", "$genre • $mood"),
            lyrics = json.optString("lyrics"),
            voiceoverIntro = json.optString("voiceoverIntro")
        )
    }

    suspend fun generateScriptAndHooks(
        topic: String,
        platform: String,
        tone: String
    ): ScriptHookResult = withTimeout(60_000L) {
        val cleanTopic = SmartTypoHelper.normalizePhraseLocally(topic).normalized
        val prompt = """
            Kamu adalah penulis naskah video viral di Kangbas Studio.
            ${SmartTypoHelper.TYPO_TOLERANT_AI_INSTRUCTION}
            Buat naskah konten dalam bahasa Indonesia untuk:
            - Platform: $platform
            - Topik: $cleanTopic (input asli: $topic)
            - Gaya bahasa: $tone
            Berikan 3 variasi hook 3 detik pertama, naskah terstruktur (Pembuka, Isi, Penutup), caption siap posting, dan 10 hashtag.
        """.trimIndent()
        val jsonPrompt = """
            $prompt

            WAJIB balas HANYA berupa 1 objek JSON valid tanpa teks tambahan:
            {"hooks": ["string", "string", "string"], "scriptBody": "string", "caption": "string", "hashtags": ["#tag1", "#tag2"]}
        """.trimIndent()

        val raw = executeTextOrJson(
            prompt = prompt,
            jsonInstructionPrompt = jsonPrompt,
            systemInstruction = "Kamu penulis naskah konten viral Kangbas Studio. Jawab hanya JSON valid."
        ) {
            scriptModel.generateContent(prompt).text
        }
        val json = extractJsonObject(raw)
        val hooksJson = json.optJSONArray("hooks") ?: JSONArray()
        val tagsJson = json.optJSONArray("hashtags") ?: JSONArray()
        ScriptHookResult(
            hooks = (0 until hooksJson.length()).map { hooksJson.optString(it) }.filter { it.isNotBlank() },
            scriptBody = json.optString("scriptBody"),
            caption = json.optString("caption"),
            hashtags = (0 until tagsJson.length()).map { tagsJson.optString(it) }.filter { it.isNotBlank() }
        )
    }

    fun streamCreatorConsultant(
        historyPairs: List<Pair<Boolean, String>>,
        userMessage: String
    ): Flow<String> = flow {
        var emitted = false
        try {
            val chatHistory = historyPairs.map { (isUser, text) ->
                content(if (isUser) "user" else "model") { text(text) }
            }
            val chat = generalModel.startChat(history = chatHistory)
            chat.sendMessageStream(userMessage).collect { chunk ->
                val txt = chunk.text
                if (!txt.isNullOrEmpty()) {
                    emitted = true
                    emit(txt)
                }
            }
            if (emitted) return@flow
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (emitted) return@flow
            val repo = integrationRepo ?: throw IllegalStateException(formatFriendlyAiError(e.localizedMessage.orEmpty(), e))
            val payload = buildList {
                add(
                    KieChatMessagePayload(
                        "system",
                        "Kamu adalah Konsultan Channel AI Kangbas Studio (kangbas.my.id). Jawab praktis, terstruktur, dan langsung membantu."
                    )
                )
                historyPairs.takeLast(14).forEach { (isUser, txt) ->
                    add(KieChatMessagePayload(if (isUser) "user" else "assistant", txt))
                }
                add(KieChatMessagePayload("user", userMessage))
            }
            when (val res = repo.sendGeminiStudioChatCompletion(payload)) {
                is KieChatCompletionResult.Success -> emit(res.replyText)
                is KieChatCompletionResult.Failure -> throw IllegalStateException(formatFriendlyAiError(res.message, e))
            }
        }
    }
}
