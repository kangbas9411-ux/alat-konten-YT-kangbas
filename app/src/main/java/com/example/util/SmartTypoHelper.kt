package com.example.util

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class TypoNormalizationResult(
    val original: String,
    val normalized: String,
    val wasCorrected: Boolean,
    val usedGemini: Boolean = false
)

object SmartTypoHelper {

    const val TYPO_TOLERANT_AI_INSTRUCTION: String =
        "Penting: Pengguna sering mengetik cepat dengan salah ketik huruf (typo), huruf tertukar, huruf kurang, atau singkatan bahasa Indonesia/Inggris. " +
            "Selalu pahami maksud sebenarnya secara cerdas tanpa meminta pengguna mengulang pengetikan, dan langsung berikan jawaban relevan."

    private val SHORTHAND_MAP: Map<String, String> = mapOf(
        "yt" to "youtube",
        "ytb" to "youtube",
        "utube" to "youtube",
        "yutub" to "youtube",
        "youtub" to "youtube",
        "snper" to "sniper",
        "snpr" to "sniper",
        "snipr" to "sniper",
        "vid" to "video",
        "vdo" to "video",
        "vidio" to "video",
        "vdeo" to "video",
        "vedeo" to "video",
        "msk" to "musik",
        "msik" to "musik",
        "musk" to "musik",
        "msic" to "music",
        "ngj" to "ngaji",
        "ngaj" to "ngaji",
        "mngaji" to "mengaji",
        "qurn" to "quran",
        "qran" to "quran",
        "alqurn" to "alquran",
        "murotal" to "murottal",
        "murrotal" to "murottal",
        "cermah" to "ceramah",
        "crmh" to "ceramah",
        "ceramha" to "ceramah",
        "ustd" to "ustadz",
        "ustad" to "ustadz",
        "shlawat" to "sholawat",
        "solawat" to "sholawat",
        "eml" to "email",
        "emil" to "email",
        "imail" to "email",
        "cht" to "chat",
        "ct" to "chat",
        "pngturan" to "pengaturan",
        "pngaturan" to "pengaturan",
        "seting" to "setting",
        "settng" to "setting",
        "kntn" to "konten",
        "kontn" to "konten",
        "promter" to "teleprompter",
        "telepromter" to "teleprompter",
        "telprompter" to "teleprompter",
        "kalk" to "kalkulator",
        "kalulator" to "kalkulator",
        "kalkultor" to "kalkulator",
        "kugangan" to "keuangan",
        "keuangn" to "keuangan",
        "uang" to "keuangan",
        "gdg" to "gudang",
        "gudng" to "gudang",
        "gmbr" to "gambar",
        "gmbarku" to "gambarku",
        "gambark" to "gambarku",
        "scrpt" to "script",
        "skrip" to "script",
        "skript" to "script",
        "naskh" to "naskah",
        "plnr" to "planner",
        "planer" to "planner",
        "rencna" to "rencana",
        "hastag" to "hashtag",
        "hesteg" to "hashtag",
        "tumbnel" to "thumbnail",
        "thumbnel" to "thumbnail",
        "tmbnail" to "thumbnail",
        "tutrial" to "tutorial",
        "tutoril" to "tutorial",
        "ttr" to "tutorial",
        "rvw" to "review",
        "revw" to "review",
        "riview" to "review",
        "unbx" to "unboxing",
        "pdcst" to "podcast",
        "bsns" to "bisnis",
        "kreatr" to "kreator",
        "edting" to "editing",
        "genrtor" to "generator",
        "generatr" to "generator",
        "apik" to "api",
        "kunci" to "key",
        "kredt" to "kredit",
        "krdit" to "kredit",
        "sldo" to "saldo",
        "rzki" to "rezeki",
        "rejeki" to "rezeki",
        "pnenang" to "penenang",
        "ht" to "hati",
        "jwa" to "jiwa",
        "bgmn" to "bagaimana",
        "gmn" to "gimana",
        "utk" to "untuk",
        "dgn" to "dengan",
        "yg" to "yang",
        "krn" to "karena"
    )

    private val COMMON_WORDS: List<String> = listOf(
        "sniper", "youtube", "video", "vidio", "generator", "studio", "musik", "music",
        "konten", "ngaji", "quran", "alquran", "murottal", "ceramah", "sholawat",
        "email", "kangbas", "pengaturan", "setting", "integrasi", "kredit", "saldo",
        "chat", "gambarku", "gambar", "script", "naskah", "teleprompter", "planner",
        "rencana", "seo", "judul", "tag", "hashtag", "thumbnail", "kalkulator", "cuan",
        "keuangan", "catatan", "gudang", "vault", "qr", "kode", "kompresor", "audio",
        "suara", "animasi", "foto", "tutorial", "masak", "resep", "review", "unboxing",
        "gadget", "podcast", "bisnis", "motivasi", "penenang", "hati", "jiwa", "rezeki",
        "panjang", "umur", "stres", "susah", "sedih", "sinematik", "pantai", "gunung",
        "hujan", "malam", "pagi", "matahari", "terbenam", "terbit", "berjalan", "berlari",
        "potret", "lukisan", "anime", "realistis", "modern", "islami", "kaligrafi"
    )

    /**
     * Damerau-Levenshtein distance (supports adjacent character swaps with cost 1).
     */
    fun damerauLevenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        if (m == 0) return n
        if (n == 0) return m
        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) dp[i][0] = i
        for (j in 0..n) dp[0][j] = j
        for (i in 1..m) {
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var value = min(
                    dp[i - 1][j] + 1,
                    min(dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost)
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    value = min(value, dp[i - 2][j - 2] + cost)
                }
                dp[i][j] = value
            }
        }
        return dp[m][n]
    }

    private fun cleanToken(raw: String): String =
        raw.lowercase()
            .replace(Regex("[^a-z0-9]"), "")
            .replace(Regex("(.)\\1{2,}"), "$1$1")

    private fun isOrderedSubsequence(pattern: String, target: String): Boolean {
        if (pattern.length < 3 || pattern.length > target.length) return false
        var pi = 0
        for (ch in target) {
            if (ch == pattern[pi]) {
                pi++
                if (pi == pattern.length) return true
            }
        }
        return false
    }

    /**
     * Computes relevance score (> 0 means matched, 0 means no match).
     * Higher score = stronger/closer match.
     */
    fun scoreFuzzyMatch(rawQuery: String, candidateTexts: List<String>): Int {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return 100

        val normQuery = normalizePhraseLocally(trimmed).normalized.lowercase()
        val combinedRaw = candidateTexts.joinToString(" ").lowercase()
        val cleanCombined = combinedRaw.replace(Regex("[^a-z0-9\\s]"), " ")

        // Direct substring checks first
        if (combinedRaw.contains(trimmed.lowercase())) return 1000
        if (cleanCombined.contains(normQuery)) return 920

        val candidateWords = cleanCombined
            .split(Regex("\\s+"))
            .map { cleanToken(it) }
            .filter { it.isNotEmpty() }
            .distinct()

        val queryTokens = trimmed
            .split(Regex("\\s+"))
            .map { cleanToken(it) }
            .filter { it.isNotEmpty() }

        if (queryTokens.isEmpty()) return 100

        var totalScore = 0
        for (qtRaw in queryTokens) {
            val qtExpanded = SHORTHAND_MAP[qtRaw] ?: qtRaw
            var bestTokenScore = 0

            for (cw in candidateWords) {
                if (cw == qtRaw || cw == qtExpanded) {
                    bestTokenScore = max(bestTokenScore, 220)
                    break
                }
                if (cw.contains(qtRaw) || cw.contains(qtExpanded)) {
                    bestTokenScore = max(bestTokenScore, 170)
                    continue
                }
                // Try shorthand expansion prefix / fuzzy match
                for (qCandidate in listOf(qtRaw, qtExpanded)) {
                    val maxDist = when {
                        qCandidate.length <= 2 -> 0
                        qCandidate.length <= 5 -> 1
                        else -> 2
                    }
                    if (maxDist > 0 && abs(cw.length - qCandidate.length) <= maxDist) {
                        val d = damerauLevenshtein(qCandidate, cw)
                        if (d <= maxDist) {
                            bestTokenScore = max(bestTokenScore, 150 - d * 35)
                        }
                    }
                    // Also check prefix of candidate word against typo'd token
                    if (qCandidate.length >= 4 && cw.length >= qCandidate.length) {
                        val prefix = cw.substring(0, qCandidate.length)
                        val dPrefix = damerauLevenshtein(qCandidate, prefix)
                        if (dPrefix <= 1) {
                            bestTokenScore = max(bestTokenScore, 125 - dPrefix * 25)
                        }
                    }
                    if (isOrderedSubsequence(qCandidate, cw)) {
                        bestTokenScore = max(bestTokenScore, 95)
                    }
                }
            }

            if (bestTokenScore == 0) {
                return 0
            }
            totalScore += bestTokenScore
        }

        return totalScore
    }

    fun matchesFuzzy(rawQuery: String, candidateTexts: List<String>): Boolean =
        scoreFuzzyMatch(rawQuery, candidateTexts) > 0

    fun normalizePhraseLocally(rawInput: String): TypoNormalizationResult {
        val trimmed = rawInput.trim().replace(Regex("\\s+"), " ")
        if (trimmed.isEmpty()) {
            return TypoNormalizationResult(original = rawInput, normalized = "", wasCorrected = false)
        }

        val tokens = trimmed.split(" ")
        val out = mutableListOf<String>()
        var changed = false

        for (origToken in tokens) {
            val matchPunct = Regex("^([^a-zA-Z0-9]*)([a-zA-Z0-9]+)([^a-zA-Z0-9]*)$").find(origToken)
            if (matchPunct == null) {
                out.add(origToken)
                continue
            }
            val lead = matchPunct.groupValues[1]
            val core = matchPunct.groupValues[2]
            val trail = matchPunct.groupValues[3]
            val low = cleanToken(core)

            val shorthand = SHORTHAND_MAP[low]
            if (shorthand != null) {
                if (!shorthand.equals(core, ignoreCase = true)) changed = true
                out.add(lead + shorthand + trail)
                continue
            }

            if (low.length <= 2 || low.all { it.isDigit() } || COMMON_WORDS.contains(low)) {
                out.add(origToken)
                continue
            }

            var bestWord = core
            var bestDist = Int.MAX_VALUE
            val maxAllowed = if (low.length >= 6) 2 else 1
            for (cand in COMMON_WORDS) {
                if (abs(cand.length - low.length) > maxAllowed) continue
                val d = damerauLevenshtein(low, cand)
                if (d in 1..maxAllowed && d < bestDist) {
                    bestDist = d
                    bestWord = cand
                }
            }
            if (bestDist in 1..maxAllowed && !bestWord.equals(core, ignoreCase = true)) {
                changed = true
                out.add(lead + bestWord + trail)
            } else {
                out.add(origToken)
            }
        }

        val normalizedStr = out.joinToString(" ").trim()
        return TypoNormalizationResult(
            original = trimmed,
            normalized = normalizedStr,
            wasCorrected = changed && !normalizedStr.equals(trimmed, ignoreCase = true),
            usedGemini = false
        )
    }

    /**
     * Normalizes typos using local Damerau-Levenshtein first, and optionally calls
     * Google Gemini API (using the user's configured Gemini key if present) for complex phrases.
     */
    suspend fun normalizeWithOptionalGemini(
        rawInput: String,
        geminiApiKey: String
    ): TypoNormalizationResult = withContext(Dispatchers.IO) {
        val localResult = normalizePhraseLocally(rawInput)
        val trimmedInput = rawInput.trim()
        if (trimmedInput.length < 3 || trimmedInput.length > 1500) {
            return@withContext localResult
        }

        val instruction =
            "Perbaiki hanya salah ketik huruf (typo), huruf tertukar, huruf kurang, atau singkatan tidak jelas pada teks berikut dengan tetap mempertahankan makna, gaya bahasa, dan nama istilah pengguna. " +
                "Jika teks sudah benar atau tidak perlu diubah, kembalikan teks aslinya persis. Balas HANYA hasil teks final tanpa tanda kutip atau penjelasan:\n\n" +
                trimmedInput

        // 1. Primary: Firebase AI Logic (zero manual key needed)
        try {
            val aiModel = Firebase.ai.generativeModel(modelName = "gemini-3.8-flash")
            val fixed = aiModel.generateContent(instruction).text
                ?.trim()
                ?.trim('"', '\'', '`')
                .orEmpty()
            if (fixed.isNotEmpty() && fixed.length <= trimmedInput.length * 2 + 40) {
                return@withContext TypoNormalizationResult(
                    original = trimmedInput,
                    normalized = fixed,
                    wasCorrected = !fixed.equals(trimmedInput, ignoreCase = true),
                    usedGemini = true
                )
            }
        } catch (_: Exception) {
            // Fall through to user key REST or local normalization
        }

        val cleanKey = geminiApiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext localResult
        }

        val encodedKey = java.net.URLEncoder.encode(cleanKey, "UTF-8")
        val payload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", instruction))
                    )
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.1)
                    put("maxOutputTokens", 512)
                }
            )
        }.toString()

        val modelIds = listOf("gemini-3.8-flash", "gemini-2.5-flash")
        val isAq = cleanKey.startsWith("AQ.")
        for (modelId in modelIds) {
            val urls = if (isAq) {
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
            for (endpoint in urls) {
                var conn: HttpURLConnection? = null
                try {
                    conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 4_000
                        readTimeout = 5_000
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                        setRequestProperty("x-goog-api-key", cleanKey)
                    }
                    conn.outputStream.use { os ->
                        os.write(payload.toByteArray(Charsets.UTF_8))
                        os.flush()
                    }
                    if (conn.responseCode in 200..299) {
                        val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                        val json = JSONObject(body)
                        val fixed = json.optJSONArray("candidates")
                            ?.optJSONObject(0)
                            ?.optJSONObject("content")
                            ?.optJSONArray("parts")
                            ?.optJSONObject(0)
                            ?.optString("text")
                            ?.trim()
                            ?.trim('"', '\'', '`')
                            .orEmpty()
                        if (fixed.isNotEmpty() && fixed.length <= trimmedInput.length * 2 + 40) {
                            return@withContext TypoNormalizationResult(
                                original = trimmedInput,
                                normalized = fixed,
                                wasCorrected = !fixed.equals(trimmedInput, ignoreCase = true),
                                usedGemini = true
                            )
                        }
                    }
                } catch (_: Exception) {
                    // Try next endpoint/model
                } finally {
                    conn?.disconnect()
                }
            }
        }
        localResult
    }
}
