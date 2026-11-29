package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CreatorToolType(
    val id: String,
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val category: String
) {
    SEO(
        id = "SEO",
        label = "Asisten SEO YT",
        shortLabel = "SEO YT",
        subtitle = "Judul viral, deskripsi SEO, tag & konsep thumbnail",
        category = "YouTube & SEO"
    ),
    PLAN(
        id = "PLAN",
        label = "Plan Konten",
        shortLabel = "Plan Konten",
        subtitle = "Jadwal konten 7–30 hari, tipe, angle & hook harian",
        category = "Strategi"
    ),
    GAMBARKU(
        id = "GAMBARKU",
        label = "Gambarku AI",
        shortLabel = "Gambarku",
        subtitle = "Buat gambar visual & konsep thumbnail dengan AI",
        category = "Visual"
    ),
    MUSIC(
        id = "MUSIC",
        label = "Kampung Music",
        shortLabel = "Musik & VO",
        subtitle = "Lirik lagu, prompt AI musik & naskah voiceover",
        category = "Audio & Musik"
    ),
    SCRIPT(
        id = "SCRIPT",
        label = "Script & Hook Kilat",
        shortLabel = "Script",
        subtitle = "Hook 3 detik pertama, naskah Shorts/Reels & caption",
        category = "Naskah"
    ),
    CHAT(
        id = "CHAT",
        label = "Konsultan Channel",
        shortLabel = "Konsultan",
        subtitle = "Brainstorming ide, audit niche & strategi monetisasi",
        category = "Strategi"
    );

    companion object {
        fun fromRaw(raw: String?): CreatorToolType =
            entries.firstOrNull { it.id == raw || it.name == raw } ?: SEO
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val channelName: String = "",
    val niche: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VaultItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val toolType: String = CreatorToolType.SEO.id,
    val title: String = "",
    val summary: String = "",
    val contentBody: String = "",
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedToolType: CreatorToolType
        get() = CreatorToolType.fromRaw(toolType)
}

// Structured AI Tool Results

data class SeoPackageResult(
    val titles: List<String>,
    val description: String,
    val tags: List<String>,
    val thumbnailText: String,
    val targetKeyword: String
) {
    fun toVaultText(): String = buildString {
        appendLine("Kata Kunci Utama: $targetKeyword")
        appendLine()
        appendLine("=== PILIHAN JUDUL VIRAL ===")
        titles.forEachIndexed { idx, t -> appendLine("${idx + 1}. $t") }
        appendLine()
        appendLine("=== TEKS THUMBNAIL ===")
        appendLine(thumbnailText)
        appendLine()
        appendLine("=== DESKRIPSI SEO ===")
        appendLine(description)
        appendLine()
        appendLine("=== TAG YOUTUBE ===")
        appendLine(tags.joinToString(", "))
    }
}

data class PlanDayItem(
    val dayNumber: Int,
    val topic: String,
    val contentType: String,
    val hook: String,
    val angle: String,
    val callToAction: String
)

data class ContentPlanResult(
    val campaignTitle: String,
    val strategySummary: String,
    val days: List<PlanDayItem>
) {
    fun toVaultText(): String = buildString {
        appendLine("Rencana: $campaignTitle")
        appendLine("Strategi: $strategySummary")
        appendLine()
        days.forEach { day ->
            appendLine("--- Hari ${day.dayNumber}: ${day.topic} ---")
            appendLine("Tipe: ${day.contentType} | Angle: ${day.angle}")
            appendLine("Hook: ${day.hook}")
            appendLine("CTA: ${day.callToAction}")
            appendLine()
        }
    }
}

data class MusicStudioResult(
    val songTitle: String,
    val stylePrompt: String,
    val tempoAndMood: String,
    val lyrics: String,
    val voiceoverIntro: String
) {
    fun toVaultText(): String = buildString {
        appendLine("Judul Karya: $songTitle")
        appendLine("Tempo & Mood: $tempoAndMood")
        appendLine()
        appendLine("=== PROMPT AI MUSIK (Suno/Udio) ===")
        appendLine(stylePrompt)
        appendLine()
        appendLine("=== LIRIK LAGU ===")
        appendLine(lyrics)
        appendLine()
        appendLine("=== NASKAH VOICEOVER PEMBUKA ===")
        appendLine(voiceoverIntro)
    }
}

data class ScriptHookResult(
    val hooks: List<String>,
    val scriptBody: String,
    val caption: String,
    val hashtags: List<String>
) {
    fun toVaultText(): String = buildString {
        appendLine("=== 3 HOOK PEMBUKA (3 DETIK PERTAMA) ===")
        hooks.forEachIndexed { i, h -> appendLine("${i + 1}. $h") }
        appendLine()
        appendLine("=== NASKAH KONTEN ===")
        appendLine(scriptBody)
        appendLine()
        appendLine("=== CAPTION ===")
        appendLine(caption)
        appendLine()
        appendLine("=== HASHTAG ===")
        appendLine(hashtags.joinToString(" "))
    }
}

data class ChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String
)

// Curated Digital Creator Education Modules (Akademi Kreator Digital kangbas.my.id)

data class CreatorGuide(
    val id: String,
    val title: String,
    val category: String,
    val durationMinutes: Int,
    val summary: String,
    val keyPoints: List<String>,
    val checklist: List<String>,
    val recommendedTool: CreatorToolType
)

object CreatorAcademyCatalog {
    val guides: List<CreatorGuide> = listOf(
        CreatorGuide(
            id = "guide_seo_ctr",
            title = "Rahasia SEO YouTube & CTR Thumbnail Tinggi",
            category = "Optimasi Pencarian",
            durationMinutes = 5,
            summary = "Pelajari cara memadukan kata kunci pencarian lokal dengan judul yang memicu rasa ingin tahu tanpa clickbait berlebihan.",
            keyPoints = listOf(
                "Letakkan kata kunci utama di 40 karakter pertama judul video.",
                "Gunakan maksimal 3–4 kata besar dan kontras pada thumbnail agar terbaca di layar ponsel.",
                "Paragraf pertama deskripsi wajib mengulang kata kunci utama secara natural dalam 2 kalimat.",
                "Padukan tag spesifik (long-tail) dan tag topik umum untuk membantu sistem rekomendasi."
            ),
            checklist = listOf(
                "Riset 5 variasi judul sebelum upload",
                "Pastikan teks thumbnail tidak tertutup durasi video di pojok kanan bawah",
                "Tambahkan 3 hashtag relevan di akhir deskripsi"
            ),
            recommendedTool = CreatorToolType.SEO
        ),
        CreatorGuide(
            id = "guide_plan_30",
            title = "Strategi Konsisten 30 Hari ala Kampung Kreator",
            category = "Manajemen Konten",
            durationMinutes = 6,
            summary = "Metode pemetaan sub-topik harian agar kreator pemula tidak kehabisan ide saat membangun audiens dari nol.",
            keyPoints = listOf(
                "Bagi konten menjadi 4 pilar: Edukasi (40%), Cerita/Pengalaman (25%), Tips Kilat (25%), dan Ulasan/Studi Kasus (10%).",
                "Gunakan batching produksi: riset 7 ide di hari Minggu, rekam 3 video sekaligus.",
                "Setiap topik besar bisa dipecah menjadi 1 video panjang + 3 video Shorts/Reels."
            ),
            checklist = listOf(
                "Tetapkan jadwal tayang realistis (misal 3x seminggu)",
                "Siapkan 7 topik cadangan di Gudang Konten",
                "Evaluasi retensi 30 detik pertama tiap akhir pekan"
            ),
            recommendedTool = CreatorToolType.PLAN
        ),
        CreatorGuide(
            id = "guide_visual_gambarku",
            title = "Desain Visual & Thumbnail yang Menghentikan Scroll",
            category = "Visual & Branding",
            durationMinutes = 4,
            summary = "Prinsip komposisi visual untuk thumbnail, sampul video, dan aset ilustrasi konten menggunakan AI.",
            keyPoints = listOf(
                "Gunakan aturan sepertiga (rule of thirds): subjek utama di kanan/kiri, teks hook di sisi berlawanan.",
                "Gunakan warna kontras hangat (kuning/amber) di atas latar gelap untuk menaikkan daya tarik klik.",
                "Jaga konsistensi gaya visual agar penonton langsung mengenali channel Kangbas kamu di beranda."
            ),
            checklist = listOf(
                "Rasio 16:9 untuk YouTube reguler dan 9:16 untuk Shorts/Reels",
                "Minimalisir objek latar yang mengganggu fokus utama",
                "Uji keterbacaan thumbnail dalam ukuran kecil"
            ),
            recommendedTool = CreatorToolType.GAMBARKU
        ),
        CreatorGuide(
            id = "guide_audio_music",
            title = "Musik Latar, Voiceover & Keamanan Hak Cipta",
            category = "Audio & Musik",
            durationMinutes = 5,
            summary = "Audio menentukan 50% kenyamanan penonton. Pelajari teknik menyusun backsound dan narasi yang aman monetisasi.",
            keyPoints = listOf(
                "Hindari klaim hak cipta dengan membuat konsep musik orisinal atau audio bebas royalti.",
                "Atur volume backsound sekitar -18dB hingga -24dB di bawah suara narasi utama.",
                "Mulai voiceover dengan intonasi antusias dan jeda napas yang rapi di setiap pergantian poin."
            ),
            checklist = listOf(
                "Siapkan naskah intro 15 detik sebelum merekam",
                "Pilih tempo musik sesuai emosi konten (Lo-Fi untuk tutorial, Upbeat untuk vlog)",
                "Simpan lirik dan prompt audio di Gudang Konten"
            ),
            recommendedTool = CreatorToolType.MUSIC
        ),
        CreatorGuide(
            id = "guide_hook_shorts",
            title = "Formula Hook 3 Detik untuk Shorts, Reels & TikTok",
            category = "Pertumbuhan Cepat",
            durationMinutes = 4,
            summary = "Video pendek ditentukan oleh 3 detik pertama. Kuasai pola hook visual dan verbal untuk menjaga retensi di atas 80%.",
            keyPoints = listOf(
                "Mulai langsung dengan masalah atau hasil akhir, hindari salam pembuka yang terlalu panjang.",
                "Gunakan pola: Masalah Nyata + Janji Solusi Cepat + Bukti Visual.",
                "Akhiri video dengan pertanyaan ringan atau ajakan simpan/bagikan agar memicu interaksi organik."
            ),
            checklist = listOf(
                "Tulis minimal 3 opsi hook lalu pilih yang paling tajam",
                "Pastikan durasi kalimat pembuka di bawah 10 kata",
                "Tambahkan teks layar pada detik 0–3"
            ),
            recommendedTool = CreatorToolType.SCRIPT
        )
    )
}
