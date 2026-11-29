package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.CreatorToolType
import com.example.data.model.UserProfile
import com.example.data.model.VaultItem
import com.example.data.repository.StudioIntegrationRepository
import com.example.ui.components.BrandDomainPill
import com.example.ui.components.QrisSupportDialog
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.accentColor
import com.example.ui.components.icon
import com.example.ui.theme.studioBackdropTextPlateColor
import com.example.ui.theme.studioCardContainerColor
import com.example.ui.viewmodel.ProfileState
import com.example.ui.viewmodel.VaultListState
import com.example.util.SmartTypoHelper

enum class UtilityTool(
    val id: String,
    val label: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector
) {
    REVENUE_CALC(
        id = "REVENUE_CALC",
        label = "Kalkulator Cuan YT",
        subtitle = "Simulasi estimasi AdSense RPM & target 4.000 jam tayang",
        badge = "Instan",
        icon = Icons.Filled.Calculate
    ),
    TELEPROMPTER(
        id = "TELEPROMPTER",
        label = "Teleprompter YT",
        subtitle = "Baca naskah sambil rekam & cek panjang judul YouTube",
        badge = "Instan",
        icon = Icons.Filled.Subtitles
    )
}

private enum class PortalCategory(
    val id: String,
    val chipLabel: String,
    val sectionTitle: String,
    val sectionSubtitle: String,
    val icon: ImageVector
) {
    VIDEO_NGAJI(
        id = "video_ngaji",
        chipLabel = "Video & Ngaji",
        sectionTitle = "Video & Konten Religi",
        sectionSubtitle = "Produksi video AI, animasi foto & murottal Arab RTL",
        icon = Icons.Filled.MovieCreation
    ),
    MUSIC_AUDIO(
        id = "music_audio",
        chipLabel = "Musik & Audio",
        sectionTitle = "Musik & Audio AI",
        sectionSubtitle = "Generator musik AI, cover album, lirik & voiceover",
        icon = Icons.Filled.MusicNote
    ),
    YOUTUBE_SEO(
        id = "youtube_seo",
        chipLabel = "YouTube & SEO",
        sectionTitle = "Riset YouTube & Strategi SEO",
        sectionSubtitle = "Riset kompetitor, judul CTR tinggi, plan 30 hari & skrip",
        icon = Icons.AutoMirrored.Filled.TrendingUp
    ),
    VISUAL_AI(
        id = "visual_ai",
        chipLabel = "Visual & AI",
        sectionTitle = "Visual & Asisten AI",
        sectionSubtitle = "Obrolan AI, desain thumbnail & konsultan pertumbuhan",
        icon = Icons.Filled.AutoAwesome
    ),
    UTILITY_WEB(
        id = "utility_web",
        chipLabel = "Utilitas & Web",
        sectionTitle = "Utilitas, Email & Web kangbas.my.id",
        sectionSubtitle = "Portal web kangbas.my.id, email OTP, kalkulator & kunci API",
        icon = Icons.Filled.Build
    )
}

private data class GridMenuDescriptor(
    val key: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String,
    val onClick: () -> Unit
)

private data class PortalToolEntry(
    val category: PortalCategory,
    val searchKeywords: String,
    val descriptor: GridMenuDescriptor
)

@Composable
private fun buildOrganizedPortalEntries(
    integrationBadgeText: String,
    primaryColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color,
    onOpenTool: (CreatorToolType) -> Unit,
    onOpenWebTool: (StudioWebTool) -> Unit,
    onOpenAiChat: () -> Unit,
    onOpenVideoGenerator: () -> Unit,
    onOpenWebPortal: () -> Unit,
    onOpenQris: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenIntegrations: () -> Unit,
    onOpenUtility: (UtilityTool) -> Unit,
    tagPrefix: String
): List<PortalToolEntry> = remember(
    integrationBadgeText,
    primaryColor,
    secondaryColor,
    tertiaryColor
) {
    val prefix = if (tagPrefix.isBlank()) "" else "${tagPrefix}_"
    listOf(
        // 1. Video & Konten Religi
        PortalToolEntry(
            category = PortalCategory.VIDEO_NGAJI,
            searchKeywords = "text to video image to video ai kie frame suno veo seedance kling",
            descriptor = GridMenuDescriptor(
                key = "${prefix}${StudioWebTool.TEXT_TO_VIDEO.id}",
                title = StudioWebTool.TEXT_TO_VIDEO.label,
                subtitle = StudioWebTool.TEXT_TO_VIDEO.subtitle,
                badge = "Studio Web",
                icon = StudioWebTool.TEXT_TO_VIDEO.icon,
                accent = primaryColor,
                testTag = "${prefix}studio_web_card_${StudioWebTool.TEXT_TO_VIDEO.id.lowercase()}",
                onClick = { onOpenWebTool(StudioWebTool.TEXT_TO_VIDEO) }
            )
        ),
        PortalToolEntry(
            category = PortalCategory.VIDEO_NGAJI,
            searchKeywords = "animasi foto 28 efek teks otomatis subtitle 14 font musik 0 kredit",
            descriptor = GridMenuDescriptor(
                key = "${prefix}${StudioWebTool.ANIMASI_STUDIO.id}",
                title = StudioWebTool.ANIMASI_STUDIO.label,
                subtitle = StudioWebTool.ANIMASI_STUDIO.subtitle,
                badge = "0 Kredit",
                icon = StudioWebTool.ANIMASI_STUDIO.icon,
                accent = secondaryColor,
                testTag = "${prefix}studio_web_card_${StudioWebTool.ANIMASI_STUDIO.id.lowercase()}",
                onClick = { onOpenWebTool(StudioWebTool.ANIMASI_STUDIO) }
            )
        ),
        PortalToolEntry(
            category = PortalCategory.VIDEO_NGAJI,
            searchKeywords = "kangbas vidio video generator seedance 2.5 wan 3.0 kling 4.0 veo 3.1 kie.ai",
            descriptor = GridMenuDescriptor(
                key = "${prefix}video_generator",
                title = "Kangbas Vidio Generator",
                subtitle = "Seedance 2.5, Wan 3.0, Kling 4.0 & Veo 3.1 pakai key aktif",
                badge = "Video AI",
                icon = Icons.Filled.Videocam,
                accent = primaryColor,
                testTag = if (prefix.isEmpty()) "tool_card_video_generator" else "hub_video_generator_card",
                onClick = onOpenVideoGenerator
            )
        ),
        PortalToolEntry(
            category = PortalCategory.VIDEO_NGAJI,
            searchKeywords = "konten ngaji quran murottal arab rtl qori surat audio video",
            descriptor = GridMenuDescriptor(
                key = "${prefix}${StudioWebTool.KONTEN_NGAJI.id}",
                title = StudioWebTool.KONTEN_NGAJI.label,
                subtitle = StudioWebTool.KONTEN_NGAJI.subtitle,
                badge = "Konten Ngaji",
                icon = StudioWebTool.KONTEN_NGAJI.icon,
                accent = primaryColor,
                testTag = "${prefix}studio_web_card_${StudioWebTool.KONTEN_NGAJI.id.lowercase()}",
                onClick = { onOpenWebTool(StudioWebTool.KONTEN_NGAJI) }
            )
        ),

        // 2. Musik & Audio AI
        PortalToolEntry(
            category = PortalCategory.MUSIC_AUDIO,
            searchKeywords = "studio musik pro kie suno cover album offline",
            descriptor = GridMenuDescriptor(
                key = "${prefix}${StudioWebTool.MUSIC_PRO.id}",
                title = StudioWebTool.MUSIC_PRO.label,
                subtitle = StudioWebTool.MUSIC_PRO.subtitle,
                badge = "Studio Web",
                icon = StudioWebTool.MUSIC_PRO.icon,
                accent = secondaryColor,
                testTag = "${prefix}studio_web_card_${StudioWebTool.MUSIC_PRO.id.lowercase()}",
                onClick = { onOpenWebTool(StudioWebTool.MUSIC_PRO) }
            )
        ),
        PortalToolEntry(
            category = PortalCategory.MUSIC_AUDIO,
            searchKeywords = "kampung music lirik lagu prompt suno udio voiceover audio",
            descriptor = GridMenuDescriptor(
                key = "${prefix}${CreatorToolType.MUSIC.id}",
                title = CreatorToolType.MUSIC.label,
                subtitle = CreatorToolType.MUSIC.subtitle,
                badge = CreatorToolType.MUSIC.category,
                icon = CreatorToolType.MUSIC.icon(),
                accent = primaryColor,
                testTag = "${prefix}tool_card_${CreatorToolType.MUSIC.id.lowercase()}",
                onClick = { onOpenTool(CreatorToolType.MUSIC) }
            )
        ),

        // 3. Riset YouTube & Strategi SEO
        PortalToolEntry(
            category = PortalCategory.YOUTUBE_SEO,
            searchKeywords = "sniper yt riset vph anti typo kompetitor transkrip srt youtube",
            descriptor = GridMenuDescriptor(
                key = "${prefix}${StudioWebTool.SNIPER_YT.id}",
                title = StudioWebTool.SNIPER_YT.label,
                subtitle = StudioWebTool.SNIPER_YT.subtitle,
                badge = "Riset YT",
                icon = StudioWebTool.SNIPER_YT.icon,
                accent = primaryColor,
                testTag = "${prefix}studio_web_card_${StudioWebTool.SNIPER_YT.id.lowercase()}",
                onClick = { onOpenWebTool(StudioWebTool.SNIPER_YT) }
            )
        ),
        PortalToolEntry(
            category = PortalCategory.YOUTUBE_SEO,
            searchKeywords = "asisten seo yt judul viral deskripsi tag thumbnail youtube",
            descriptor = GridMenuDescriptor(
                key = "${prefix}${CreatorToolType.SEO.id}",
                title = CreatorToolType.SEO.label,
                subtitle = CreatorToolType.SEO.subtitle,
                badge = CreatorToolType.SEO.category,
                icon = CreatorToolType.SEO.icon(),
                accent = primaryColor,
                testTag = "${prefix}tool_card_${CreatorToolType.SEO.id.lowercase()}",
                onClick = { onOpenTool(CreatorToolType.SEO) }
            )
        ),
        PortalToolEntry(
            category = PortalCategory.YOUTUBE_SEO,
            searchKeywords = "plan konten jadwal 30 hari strategi angle hook harian",
            descriptor = GridMenuDescriptor(
                key = "${prefix}${CreatorToolType.PLAN.id}",
                title = CreatorToolType.PLAN.label,
                subtitle = CreatorToolType.PLAN.subtitle,
                badge = CreatorToolType.PLAN.category,
                icon = CreatorToolType.PLAN.icon(),
                accent = secondaryColor,
                testTag = "${prefix}tool_card_${CreatorToolType.PLAN.id.lowercase()}",
                onClick = { onOpenTool(CreatorToolType.PLAN) }
            )
        ),
        PortalToolEntry(
            category = PortalCategory.YOUTUBE_SEO,
            searchKeywords = "script hook kilat naskah shorts reels tiktok caption",
            descriptor = GridMenuDescriptor(
                key = "${prefix}${CreatorToolType.SCRIPT.id}",
                title = CreatorToolType.SCRIPT.label,
                subtitle = CreatorToolType.SCRIPT.subtitle,
                badge = CreatorToolType.SCRIPT.category,
                icon = CreatorToolType.SCRIPT.icon(),
                accent = secondaryColor,
                testTag = "${prefix}tool_card_${CreatorToolType.SCRIPT.id.lowercase()}",
                onClick = { onOpenTool(CreatorToolType.SCRIPT) }
            )
        ),

        // 4. Visual & Asisten AI
        PortalToolEntry(
            category = PortalCategory.VISUAL_AI,
            searchKeywords = "ai chat gpt kie.ai gpt-6.2-sol obrolan asisten kredit",
            descriptor = GridMenuDescriptor(
                key = "${prefix}ai_chat",
                title = "AI Chat",
                subtitle = "Chat interaktif Kie.ai (gpt-6.2-sol) pakai kredit aktif",
                badge = "Kie.ai",
                icon = Icons.Filled.SmartToy,
                accent = secondaryColor,
                testTag = if (prefix.isEmpty()) "tool_card_ai_chat" else "hub_ai_chat_card",
                onClick = onOpenAiChat
            )
        ),
        PortalToolEntry(
            category = PortalCategory.VISUAL_AI,
            searchKeywords = "gambarku ai gambar visual thumbnail ilustrasi",
            descriptor = GridMenuDescriptor(
                key = "${prefix}${CreatorToolType.GAMBARKU.id}",
                title = CreatorToolType.GAMBARKU.label,
                subtitle = CreatorToolType.GAMBARKU.subtitle,
                badge = CreatorToolType.GAMBARKU.category,
                icon = CreatorToolType.GAMBARKU.icon(),
                accent = tertiaryColor,
                testTag = "${prefix}tool_card_${CreatorToolType.GAMBARKU.id.lowercase()}",
                onClick = { onOpenTool(CreatorToolType.GAMBARKU) }
            )
        ),
        PortalToolEntry(
            category = PortalCategory.VISUAL_AI,
            searchKeywords = "konsultan channel brainstorming ide audit niche monetisasi",
            descriptor = GridMenuDescriptor(
                key = "${prefix}${CreatorToolType.CHAT.id}",
                title = CreatorToolType.CHAT.label,
                subtitle = CreatorToolType.CHAT.subtitle,
                badge = CreatorToolType.CHAT.category,
                icon = CreatorToolType.CHAT.icon(),
                accent = tertiaryColor,
                testTag = "${prefix}tool_card_${CreatorToolType.CHAT.id.lowercase()}",
                onClick = { onOpenTool(CreatorToolType.CHAT) }
            )
        ),

        // 5. Utilitas, Email & Web kangbas.my.id
        PortalToolEntry(
            category = PortalCategory.UTILITY_WEB,
            searchKeywords = "aplikasi web portal kangbas.my.id cloudflare pages pwa index.html",
            descriptor = GridMenuDescriptor(
                key = "${prefix}web_portal_kangbas",
                title = "Web Portal kangbas.my.id",
                subtitle = "Buka aplikasi web lengkap & pratinjau portal kangbas.my.id",
                badge = "Web App",
                icon = Icons.Filled.Language,
                accent = primaryColor,
                testTag = "${prefix}web_portal_kangbas_card",
                onClick = onOpenWebPortal
            )
        ),
        PortalToolEntry(
            category = PortalCategory.UTILITY_WEB,
            searchKeywords = "kangbas email @kangbas.my.id alias gmail otp vault",
            descriptor = GridMenuDescriptor(
                key = "${prefix}${StudioWebTool.KANGBAS_EMAIL.id}",
                title = StudioWebTool.KANGBAS_EMAIL.label,
                subtitle = StudioWebTool.KANGBAS_EMAIL.subtitle,
                badge = "Email & OTP",
                icon = StudioWebTool.KANGBAS_EMAIL.icon,
                accent = tertiaryColor,
                testTag = "${prefix}studio_web_card_${StudioWebTool.KANGBAS_EMAIL.id.lowercase()}",
                onClick = { onOpenWebTool(StudioWebTool.KANGBAS_EMAIL) }
            )
        ),
        PortalToolEntry(
            category = PortalCategory.UTILITY_WEB,
            searchKeywords = "kalkulator cuan yt adsense rpm 4000 jam tayang",
            descriptor = GridMenuDescriptor(
                key = "${prefix}${UtilityTool.REVENUE_CALC.id}",
                title = UtilityTool.REVENUE_CALC.label,
                subtitle = UtilityTool.REVENUE_CALC.subtitle,
                badge = UtilityTool.REVENUE_CALC.badge,
                icon = UtilityTool.REVENUE_CALC.icon,
                accent = secondaryColor,
                testTag = "${prefix}utility_card_${UtilityTool.REVENUE_CALC.id.lowercase()}",
                onClick = { onOpenUtility(UtilityTool.REVENUE_CALC) }
            )
        ),
        PortalToolEntry(
            category = PortalCategory.UTILITY_WEB,
            searchKeywords = "teleprompter yt baca naskah rekam cek panjang judul",
            descriptor = GridMenuDescriptor(
                key = "${prefix}${UtilityTool.TELEPROMPTER.id}",
                title = UtilityTool.TELEPROMPTER.label,
                subtitle = UtilityTool.TELEPROMPTER.subtitle,
                badge = UtilityTool.TELEPROMPTER.badge,
                icon = UtilityTool.TELEPROMPTER.icon,
                accent = secondaryColor,
                testTag = "${prefix}utility_card_${UtilityTool.TELEPROMPTER.id.lowercase()}",
                onClick = { onOpenUtility(UtilityTool.TELEPROMPTER) }
            )
        ),
        PortalToolEntry(
            category = PortalCategory.UTILITY_WEB,
            searchKeywords = "pengaturan kunci aman aja integrasi kie.ai suno fal.ai replicate aiml runway musicapi piapi elevenlabs gemini cek saldo worker",
            descriptor = GridMenuDescriptor(
                key = "${prefix}api_integrations",
                title = "Pengaturan Kunci",
                subtitle = "Kie.ai, Suno, fal.ai, Replicate, AI/ML, Runway, MusicAPI, PiAPI, ElevenLabs & total kredit",
                badge = integrationBadgeText,
                icon = Icons.Filled.VpnKey,
                accent = primaryColor,
                testTag = if (prefix.isEmpty()) "home_integrations_card" else "hub_integrations_card",
                onClick = onOpenIntegrations
            )
        ),
        PortalToolEntry(
            category = PortalCategory.UTILITY_WEB,
            searchKeywords = "qris uang kopi donasi sawer dukungan shopeepay dana ovo gopay kangbas",
            descriptor = GridMenuDescriptor(
                key = "${prefix}qris_kangbas",
                title = "QRIS Kangbas (Uang Kopi)",
                subtitle = "Tampilkan kode QRIS KANGBAS untuk scan dukungan kreator",
                badge = "QRIS",
                icon = Icons.Filled.QrCode2,
                accent = tertiaryColor,
                testTag = "${prefix}qris_kangbas_card",
                onClick = onOpenQris
            )
        ),
        PortalToolEntry(
            category = PortalCategory.UTILITY_WEB,
            searchKeywords = "pengaturan setting api key akun memori ekspor html zip apk web",
            descriptor = GridMenuDescriptor(
                key = "${prefix}pengaturan_studio",
                title = "Pengaturan & Ekspor Web",
                subtitle = "API Key global, ekspor index.html / ZIP kangbas.my.id & APK",
                badge = "Global",
                icon = Icons.Filled.Settings,
                accent = secondaryColor,
                testTag = if (prefix.isEmpty()) "tool_card_pengaturan" else "hub_pengaturan_card",
                onClick = onOpenSettings
            )
        )
    )
}

@Composable
fun HomeScreen(
    profileState: ProfileState,
    vaultState: VaultListState,
    onOpenTool: (CreatorToolType) -> Unit,
    onOpenWebTool: (StudioWebTool) -> Unit,
    onOpenAiChat: () -> Unit,
    onOpenVideoGenerator: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenIntegrations: () -> Unit,
    onOpenUtility: (UtilityTool) -> Unit,
    onOpenVault: () -> Unit,
    onOpenAcademy: () -> Unit,
    onOpenWebPortal: () -> Unit = {},
    onOpenQris: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val integrationConfig by remember(context) {
        StudioIntegrationRepository.getInstance(context)
    }.config.collectAsStateWithLifecycle()

    val profile: UserProfile? = (profileState as? ProfileState.Success)?.profile
    val vaultItems: List<VaultItem> = (vaultState as? VaultListState.Success)?.items.orEmpty()
    val pinnedCount = remember(vaultItems) { vaultItems.count { it.pinned } }
    val seoAndPlanCount = remember(vaultItems) {
        vaultItems.count { it.resolvedToolType == CreatorToolType.SEO || it.resolvedToolType == CreatorToolType.PLAN }
    }

    var selectedCategory by remember { mutableStateOf<PortalCategory?>(null) }
    var dashboardQuery by remember { mutableStateOf("") }
    var showLocalQrisDialog by remember { mutableStateOf(false) }

    val openQrisAction: () -> Unit = {
        if (onOpenQris != null) onOpenQris() else showLocalQrisDialog = true
    }

    if (showLocalQrisDialog) {
        QrisSupportDialog(onDismiss = { showLocalQrisDialog = false })
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    val totalAllCreditsHome = integrationConfig.totalKnownCredits
    val integrationBadgeText = when {
        totalAllCreditsHome != null ->
            "Kredit: ${StudioIntegrationRepository.formatCredits(totalAllCreditsHome)}"
        integrationConfig.activeKeyCount > 0 -> "${integrationConfig.activeKeyCount} Key Aktif"
        else -> "API Key"
    }

    val allEntries = buildOrganizedPortalEntries(
        integrationBadgeText = integrationBadgeText,
        primaryColor = primaryColor,
        secondaryColor = secondaryColor,
        tertiaryColor = tertiaryColor,
        onOpenTool = onOpenTool,
        onOpenWebTool = onOpenWebTool,
        onOpenAiChat = onOpenAiChat,
        onOpenVideoGenerator = onOpenVideoGenerator,
        onOpenWebPortal = onOpenWebPortal,
        onOpenQris = openQrisAction,
        onOpenSettings = onOpenSettings,
        onOpenIntegrations = onOpenIntegrations,
        onOpenUtility = onOpenUtility,
        tagPrefix = ""
    )

    val trimmedQuery = dashboardQuery.trim()
    val filteredHomeEntries = remember(allEntries, selectedCategory, trimmedQuery) {
        allEntries.filter { entry ->
            val catOk = selectedCategory == null || entry.category == selectedCategory
            if (!catOk) return@filter false
            if (trimmedQuery.isEmpty()) return@filter true
            SmartTypoHelper.scoreFuzzyMatch(
                rawQuery = trimmedQuery,
                candidateTexts = listOf(
                    entry.descriptor.title,
                    entry.descriptor.subtitle,
                    entry.category.sectionTitle,
                    entry.searchKeywords
                )
            ) > 0
        }
    }

    val visibleCategories = remember(selectedCategory) {
        if (selectedCategory == null) PortalCategory.entries else listOf(selectedCategory!!)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            val plateColor = studioBackdropTextPlateColor()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (plateColor != Color.Transparent) {
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(plateColor)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        } else {
                            Modifier
                        }
                    ),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "Bismillahirrahmanirrahim",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    BrandDomainPill(
                        domain = "kangbas.my.id",
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onOpenWebPortal() }
                            .testTag("home_domain_web_pill")
                    )
                }
                Text(
                    text = "Selamat Datang, ${profile?.displayName?.ifBlank { "Kreator" } ?: "Kreator"}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${profile?.channelName?.ifBlank { "Pusat Alat Konten Kreator" } ?: "Pusat Alat Konten Kreator"} · Konsistensi kecil setiap hari membangun karya besar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { onOpenAiChat() }
                    .testTag("hero_banner_card")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_studio),
                    contentDescription = "Banner Kangbas Creator Studio",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xF2050706),
                                    Color(0xC2050706),
                                    Color(0x5C0B3B20)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = Color(0xFF0A331C),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Text(
                            text = "DASHBOARD KREATOR · KANGBAS.MY.ID",
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "Pusat Alat AI, Riset & Audio Kreator",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Tertata rapi: Video AI, Ngaji, Musik, SEO YT, Web & QRIS.",
                            fontSize = 11.5.sp,
                            lineHeight = 14.sp,
                            color = Color(0xFFD1E0D6),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { onOpenAiChat() },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Text("AI Chat", style = MaterialTheme.typography.labelMedium)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = { onOpenWebPortal() },
                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color(0xFF4ADE80)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0x99050706),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.testTag("hero_open_web_portal_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Language,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Web", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = openQrisAction,
                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color(0xFFE11D2E)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0xCC3D0910),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.testTag("hero_qris_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalCafe,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("QRIS", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatMetricCard(
                    label = "Total Alat",
                    value = allEntries.size.toString(),
                    icon = Icons.Filled.AutoAwesome,
                    onClick = { selectedCategory = null },
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    label = "Gudang",
                    value = vaultItems.size.toString(),
                    icon = Icons.Filled.Bookmark,
                    onClick = onOpenVault,
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    label = "Disematkan",
                    value = pinnedCount.toString(),
                    icon = Icons.Filled.PushPin,
                    onClick = onOpenVault,
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    label = "SEO & Plan",
                    value = seoAndPlanCount.toString(),
                    icon = Icons.Filled.School,
                    onClick = onOpenAcademy,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            QrisDashboardCard(onShowQris = openQrisAction)
        }

        item {
            SectionHeaderRow(
                title = "Direktori Alat Kreator",
                subtitle = "Pilih kategori atau cari alat langsung dari dasbor"
            )
        }

        item {
            OutlinedTextField(
                value = dashboardQuery,
                onValueChange = { dashboardQuery = it },
                placeholder = { Text("Cari alat: Video, Ngaji, Musik, Sniper YT, SEO, QRIS...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (dashboardQuery.isNotEmpty()) {
                        IconButton(onClick = { dashboardQuery = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = studioCardContainerColor(),
                    unfocusedContainerColor = studioCardContainerColor(),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_input")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Semua (${allEntries.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = studioCardContainerColor(),
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("home_cat_all")
                    )
                }
                items(PortalCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.chipLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = studioCardContainerColor(),
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("home_cat_${cat.id}")
                    )
                }
            }
        }

        visibleCategories.forEach { category ->
            val catEntries = filteredHomeEntries.filter { it.category == category }
            if (catEntries.isNotEmpty()) {
                item(key = "header_${category.id}") {
                    PortalCategoryHeaderCard(
                        category = category,
                        count = catEntries.size
                    )
                }
                val rows = catEntries.chunked(2)
                items(rows, key = { row -> row.joinToString("_") { it.descriptor.key } }) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { entry ->
                            StudioGridMenuCard(
                                item = entry.descriptor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (filteredHomeEntries.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = studioCardContainerColor()),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = "Tidak ada alat yang cocok dengan \"$dashboardQuery\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        if (vaultItems.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeaderRow(
                        title = "Terbaru di Gudang Konten",
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Lihat Semua",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onOpenVault() }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
            items(vaultItems.take(3), key = { it.id }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenVault() },
                    colors = CardDefaults.cardColors(containerColor = studioCardContainerColor()),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(item.resolvedToolType.accentColor().copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.resolvedToolType.icon(),
                                contentDescription = null,
                                tint = item.resolvedToolType.accentColor(),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.summary.ifBlank { item.resolvedToolType.label },
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QrisDashboardCard(
    onShowQris: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onShowQris)
            .testTag("home_qris_showcase_card"),
        colors = CardDefaults.cardColors(containerColor = studioCardContainerColor()),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                modifier = Modifier.size(72.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.qris_kangbas),
                    contentDescription = "Preview QRIS Kangbas",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalCafe,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Dukungan Uang Kopi · QRIS",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Merchant KANGBAS • Scan via ShopeePay, DANA, OVO, GoPay & M-Banking.",
                    fontSize = 11.5.sp,
                    lineHeight = 14.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(7.dp))
                Button(
                    onClick = onShowQris,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier.testTag("home_qris_open_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.QrCode2,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tampilkan QRIS", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun PortalCategoryHeaderCard(
    category: PortalCategory,
    count: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        color = studioCardContainerColor(),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.sectionTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = category.sectionSubtitle,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(99.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            ) {
                Text(
                    text = "$count alat",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun StatMetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize(),
        colors = CardDefaults.cardColors(
            containerColor = studioCardContainerColor()
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                letterSpacing = (-0.1).sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StudioGridMenuCard(
    item: GridMenuDescriptor,
    modifier: Modifier = Modifier
) {
    val cardBaseColor = studioCardContainerColor()
    val highlightAccent = lerp(item.accent, Color.White, 0.45f)
    val deepAccent = lerp(item.accent, Color.Black, 0.52f)
    Card(
        modifier = modifier
            .height(108.dp)
            .clickable(onClick = item.onClick)
            .testTag(item.testTag),
        colors = CardDefaults.cardColors(
            containerColor = cardBaseColor
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
        ) {
            // Soft blurred ambient icon artwork background
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                item.accent.copy(alpha = 0.24f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = item.accent.copy(alpha = 0.34f),
                    modifier = Modifier
                        .size(84.dp)
                        .offset(x = 10.dp, y = 4.dp)
                        .rotate(-12f)
                        .blur(radius = 12.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                )
            }

            // Readability gradient scrim over blurred icon
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                cardBaseColor.copy(alpha = 0.28f),
                                cardBaseColor.copy(alpha = 0.84f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 3D extruded icon pedestal
                    Box(modifier = Modifier.size(34.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 1.5.dp, y = 2.5.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(deepAccent.copy(alpha = 0.85f))
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            highlightAccent.copy(alpha = 0.55f),
                                            item.accent.copy(alpha = 0.36f),
                                            deepAccent.copy(alpha = 0.72f)
                                        )
                                    )
                                )
                                .border(
                                    width = 1.dp,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.55f),
                                            item.accent.copy(alpha = 0.65f)
                                        )
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = Color.Black.copy(alpha = 0.42f),
                                modifier = Modifier
                                    .size(19.dp)
                                    .offset(x = 1.dp, y = 1.5.dp)
                            )
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title,
                                tint = highlightAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        modifier = Modifier.weight(1f, fill = false),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = item.badge,
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            letterSpacing = 0.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = item.title,
                        fontSize = 13.5.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.subtitle,
                        fontSize = 11.sp,
                        lineHeight = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ApiIntegrationsMenuCard(
    activeKeyCount: Int,
    totalCredits: Double?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeText = when {
        totalCredits != null -> "$activeKeyCount Kunci • ${StudioIntegrationRepository.formatCredits(totalCredits)} kredit"
        activeKeyCount > 0 -> "$activeKeyCount Kunci Aktif"
        else -> "Atur Kunci"
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize(),
        colors = CardDefaults.cardColors(containerColor = studioCardContainerColor()),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.VpnKey,
                    contentDescription = "Pengaturan Kunci API",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pengaturan Kunci",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "API Key Kie.ai, Suno API, Gemini & Cek Saldo",
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Buka Pengaturan Kunci",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun ToolsHubScreen(
    onOpenTool: (CreatorToolType) -> Unit,
    onOpenWebTool: (StudioWebTool) -> Unit,
    onOpenAiChat: () -> Unit,
    onOpenVideoGenerator: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenIntegrations: () -> Unit,
    onOpenUtility: (UtilityTool) -> Unit,
    onOpenWebPortal: () -> Unit = {},
    onOpenQris: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val integrationConfig by remember(context) {
        StudioIntegrationRepository.getInstance(context)
    }.config.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<PortalCategory?>(null) }
    var showLocalQrisDialog by remember { mutableStateOf(false) }

    val openQrisAction: () -> Unit = {
        if (onOpenQris != null) onOpenQris() else showLocalQrisDialog = true
    }

    if (showLocalQrisDialog) {
        QrisSupportDialog(onDismiss = { showLocalQrisDialog = false })
    }

    val q = query.trim().lowercase()
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    val combinedCreditsHub = integrationConfig.combinedKieAndSunoCredits ?: integrationConfig.totalKnownCredits
    val integrationBadgeText = when {
        combinedCreditsHub != null ->
            "Kie+Suno: ${StudioIntegrationRepository.formatCredits(combinedCreditsHub)}"
        integrationConfig.activeKeyCount > 0 -> "${integrationConfig.activeKeyCount} Key"
        else -> "API Key"
    }

    val allCatalogItems = buildOrganizedPortalEntries(
        integrationBadgeText = integrationBadgeText,
        primaryColor = primaryColor,
        secondaryColor = secondaryColor,
        tertiaryColor = tertiaryColor,
        onOpenTool = onOpenTool,
        onOpenWebTool = onOpenWebTool,
        onOpenAiChat = onOpenAiChat,
        onOpenVideoGenerator = onOpenVideoGenerator,
        onOpenWebPortal = onOpenWebPortal,
        onOpenQris = openQrisAction,
        onOpenSettings = onOpenSettings,
        onOpenIntegrations = onOpenIntegrations,
        onOpenUtility = onOpenUtility,
        tagPrefix = "hub"
    )

    val normalizedHint = remember(q) {
        if (q.isEmpty()) null else SmartTypoHelper.normalizePhraseLocally(query)
    }

    val filteredCatalog = remember(allCatalogItems, q, selectedCategory) {
        val matching = allCatalogItems.mapNotNull { entry ->
            val matchCat = selectedCategory == null || entry.category == selectedCategory
            if (!matchCat) return@mapNotNull null
            if (q.isEmpty()) {
                return@mapNotNull entry to 100
            }
            val score = SmartTypoHelper.scoreFuzzyMatch(
                rawQuery = query,
                candidateTexts = listOf(
                    entry.descriptor.title,
                    entry.descriptor.subtitle,
                    entry.category.sectionTitle,
                    entry.searchKeywords
                )
            )
            if (score > 0) entry to score else null
        }
        if (q.isEmpty()) {
            matching.map { it.first }
        } else {
            matching.sortedByDescending { it.second }.map { it.first }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeaderRow(
                title = "Katalog Alat Studio Kangbas",
                subtitle = "Tertata per kategori: Video & Ngaji, Musik, SEO YT, AI & Web kangbas.my.id"
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari Text to Video, Konten Ngaji, Sniper YT, Musik, Web...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = studioCardContainerColor(),
                    unfocusedContainerColor = studioCardContainerColor(),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tools_search_input")
            )
            if (normalizedHint != null && normalizedHint.wasCorrected && filteredCatalog.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "✨ Memahami ejaan: \"${normalizedHint.original}\" → \"${normalizedHint.normalized}\"",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Semua") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = studioCardContainerColor(),
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
                items(PortalCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.chipLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = studioCardContainerColor(),
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }

        if (q.isEmpty()) {
            val catsToShow = if (selectedCategory == null) PortalCategory.entries else listOf(selectedCategory!!)
            catsToShow.forEach { category ->
                val catItems = filteredCatalog.filter { it.category == category }
                if (catItems.isNotEmpty()) {
                    item(key = "hub_header_${category.id}") {
                        PortalCategoryHeaderCard(category = category, count = catItems.size)
                    }
                    val rows = catItems.chunked(2)
                    items(rows, key = { row -> row.joinToString("_") { it.descriptor.key } }) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { entry ->
                                StudioGridMenuCard(
                                    item = entry.descriptor,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        } else {
            val rows = filteredCatalog.chunked(2)
            items(rows, key = { row -> row.joinToString("_") { it.descriptor.key } }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { entry ->
                        StudioGridMenuCard(
                            item = entry.descriptor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (filteredCatalog.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = studioCardContainerColor()),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tidak ada alat yang cocok dengan \"$query\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
