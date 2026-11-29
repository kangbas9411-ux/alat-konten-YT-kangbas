package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ContentPlanResult
import com.example.data.model.CreatorToolType
import com.example.data.model.PlanDayItem
import com.example.data.model.SeoPackageResult
import com.example.ui.components.KangbasTopBar
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioLoadingBox
import com.example.ui.components.StudioShareUtils
import com.example.ui.components.ToolResultActionBar
import com.example.ui.viewmodel.CreatorToolsViewModel
import com.example.ui.viewmodel.ToolUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SeoToolScreen(
    toolsViewModel: CreatorToolsViewModel,
    onSaveToVault: (CreatorToolType, String, String?, String, List<String>) -> Unit,
    onOpenIntegrations: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val seoState by toolsViewModel.seoState.collectAsStateWithLifecycle()

    var topic by remember { mutableStateOf("") }
    var niche by remember { mutableStateOf("") }
    var selectedLanguage by remember { mutableStateOf("Indonesia") }
    val languages = listOf("Indonesia", "Inggris", "Jawa / Santai")

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            KangbasTopBar(
                title = "Asisten SEO YT",
                onBack = onBack,
                onCreditClick = onOpenIntegrations
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Riset Judul Viral, Deskripsi & Tag",
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedTextField(
                            value = topic,
                            onValueChange = { topic = it },
                            label = { Text("Topik atau Ide Video") },
                            placeholder = { Text("Contoh: Cara mulai channel YouTube modal HP di desa") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("seo_topic_input"),
                            minLines = 2
                        )
                        Text("Contoh Cepat (Ketuk untuk isi otomatis):", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "Cara mulai YouTube modal HP" to "Edukasi Kreator",
                                "Tutorial CapCut pemula viral" to "Editing Video",
                                "Ide jualan makanan laris" to "Kuliner UMKM"
                            ).forEach { (sampleTopic, sampleNiche) ->
                                AssistChip(
                                    onClick = {
                                        topic = sampleTopic
                                        niche = sampleNiche
                                    },
                                    label = { Text(sampleTopic, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = niche,
                            onValueChange = { niche = it },
                            label = { Text("Niche Channel (Opsional)") },
                            placeholder = { Text("Contoh: Edukasi Kreator / Vlog / Kuliner") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("seo_niche_input")
                        )
                        Text("Bahasa Output", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            languages.forEach { lang ->
                                FilterChip(
                                    selected = selectedLanguage == lang,
                                    onClick = { selectedLanguage = lang },
                                    label = { Text(lang) }
                                )
                            }
                        }
                        if (seoState is ToolUiState.Error) {
                            StudioErrorBanner((seoState as ToolUiState.Error).message)
                        }
                        Button(
                            onClick = { toolsViewModel.generateSeo(topic, niche, selectedLanguage) },
                            enabled = seoState !is ToolUiState.Loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("seo_generate_button"),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Buat Paket SEO YouTube")
                        }
                    }
                }
            }

            when (val state = seoState) {
                is ToolUiState.Idle -> Unit
                is ToolUiState.Error -> Unit
                is ToolUiState.Loading -> item {
                    StudioLoadingBox("Meriset kata kunci, judul CTR tinggi & tag SEO...")
                }
                is ToolUiState.Success<SeoPackageResult> -> {
                    val data = state.data
                    item {
                        ToolResultActionBar(
                            onSaveToVault = {
                                onSaveToVault(
                                    CreatorToolType.SEO,
                                    data.titles.firstOrNull() ?: "SEO: $topic",
                                    "Kata kunci: ${data.targetKeyword}",
                                    data.toVaultText(),
                                    data.tags
                                )
                            },
                            onCopyAll = {
                                StudioShareUtils.copyText(context, "Paket SEO", data.toVaultText())
                            },
                            onShare = {
                                StudioShareUtils.shareText(
                                    context,
                                    "Paket SEO Kangbas Studio",
                                    data.toVaultText()
                                )
                            }
                        )
                    }

                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Kata Kunci & Teks Thumbnail", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Keyword: ${data.targetKeyword}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = "Teks Thumbnail: ${data.thumbnailText}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("5 Pilihan Judul Viral", style = MaterialTheme.typography.titleSmall)
                                data.titles.forEachIndexed { idx, title ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${idx + 1}. $title",
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = {
                                            StudioShareUtils.copyText(context, "Judul", title)
                                        }) {
                                            Icon(
                                                Icons.Filled.ContentCopy,
                                                contentDescription = "Salin judul",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Deskripsi SEO", style = MaterialTheme.typography.titleSmall)
                                    IconButton(onClick = {
                                        StudioShareUtils.copyText(context, "Deskripsi", data.description)
                                    }) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Salin deskripsi")
                                    }
                                }
                                Text(data.description, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Tag YouTube", style = MaterialTheme.typography.titleSmall)
                                    IconButton(onClick = {
                                        StudioShareUtils.copyText(context, "Tag", data.tags.joinToString(", "))
                                    }) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Salin semua tag")
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    data.tags.forEach { tag ->
                                        AssistChip(
                                            onClick = { StudioShareUtils.copyText(context, "Tag", tag) },
                                            label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlannerToolScreen(
    toolsViewModel: CreatorToolsViewModel,
    onSaveToVault: (CreatorToolType, String, String?, String, List<String>) -> Unit,
    onOpenIntegrations: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val planState by toolsViewModel.planState.collectAsStateWithLifecycle()

    var niche by remember { mutableStateOf("") }
    var dayCount by remember { mutableIntStateOf(7) }
    var contentType by remember { mutableStateOf("Campuran (Edukasi, Cerita, Tips)") }
    var angle by remember { mutableStateOf("Ramah Pemula & Praktis") }
    var language by remember { mutableStateOf("Indonesia") }

    val dayOptions = listOf(7, 14, 30)
    val typeOptions = listOf("Campuran (Edukasi, Cerita, Tips)", "Edukasi", "Cerita / Vlog", "Tips Kilat", "Review Produk")
    val angleOptions = listOf("Ramah Pemula & Praktis", "Studi Kasus Nyata", "Storytelling Emosional", "Opini & Analisis")

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            KangbasTopBar(
                title = "Plan Konten",
                onBack = onBack,
                onCreditClick = onOpenIntegrations
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Susun Kalender Konten Harian", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = niche,
                            onValueChange = { niche = it },
                            label = { Text("Niche atau Fokus Channel") },
                            placeholder = { Text("Contoh: Tutorial Editing CapCut HP & Konten Desa") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("plan_niche_input"),
                            minLines = 2
                        )
                        Text("Contoh Cepat:", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "Tutorial CapCut & HP",
                                "Kuliner & Resep Rumahan",
                                "Kehidupan Kampung & Kebun"
                            ).forEach { sample ->
                                AssistChip(
                                    onClick = { niche = sample },
                                    label = { Text(sample, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Text("Durasi Jadwal", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            dayOptions.forEach { d ->
                                FilterChip(
                                    selected = dayCount == d,
                                    onClick = { dayCount = d },
                                    label = { Text("$d Hari") }
                                )
                            }
                        }

                        Text("Tipe Konten", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            typeOptions.forEach { t ->
                                FilterChip(
                                    selected = contentType == t,
                                    onClick = { contentType = t },
                                    label = { Text(t) }
                                )
                            }
                        }

                        Text("Sudut Pandang (Angle)", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            angleOptions.forEach { a ->
                                FilterChip(
                                    selected = angle == a,
                                    onClick = { angle = a },
                                    label = { Text(a) }
                                )
                            }
                        }

                        if (planState is ToolUiState.Error) {
                            StudioErrorBanner((planState as ToolUiState.Error).message)
                        }

                        Button(
                            onClick = {
                                toolsViewModel.generatePlan(niche, dayCount, contentType, angle, language)
                            },
                            enabled = planState !is ToolUiState.Loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("plan_generate_button"),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Buat Plan Konten $dayCount Hari")
                        }
                    }
                }
            }

            when (val state = planState) {
                is ToolUiState.Idle -> Unit
                is ToolUiState.Error -> Unit
                is ToolUiState.Loading -> item {
                    StudioLoadingBox("Menyusun jadwal sub-topik harian, hook & CTA...")
                }
                is ToolUiState.Success<ContentPlanResult> -> {
                    val plan = state.data
                    item {
                        ToolResultActionBar(
                            onSaveToVault = {
                                onSaveToVault(
                                    CreatorToolType.PLAN,
                                    plan.campaignTitle,
                                    plan.strategySummary,
                                    plan.toVaultText(),
                                    listOf("plan", "${plan.days.size}hari", contentType.take(20))
                                )
                            },
                            onCopyAll = {
                                StudioShareUtils.copyText(context, "Plan Konten", plan.toVaultText())
                            },
                            onShare = {
                                StudioShareUtils.shareText(context, plan.campaignTitle, plan.toVaultText())
                            }
                        )
                    }

                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = plan.campaignTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = plan.strategySummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    items(plan.days, key = { it.dayNumber }) { dayItem ->
                        PlanDayCard(dayItem = dayItem)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanDayCard(dayItem: PlanDayItem) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = "HARI ${dayItem.dayNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = dayItem.contentType,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Text(dayItem.topic, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Hook: \"${dayItem.hook}\"",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Angle: ${dayItem.angle}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "CTA: ${dayItem.callToAction}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
