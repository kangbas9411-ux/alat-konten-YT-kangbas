package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CreatorToolType
import com.example.data.model.MusicStudioResult
import com.example.ui.components.KangbasTopBar
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioLoadingBox
import com.example.ui.components.StudioShareUtils
import com.example.ui.components.ToolResultActionBar
import com.example.ui.viewmodel.CreatorToolsViewModel
import com.example.ui.viewmodel.GambarkuResult
import com.example.ui.viewmodel.ToolUiState
import com.google.firebase.ai.type.AspectRatio

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GambarkuToolScreen(
    toolsViewModel: CreatorToolsViewModel,
    onSaveToVault: (CreatorToolType, String, String?, String, List<String>) -> Unit,
    onOpenIntegrations: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val gambarkuState by toolsViewModel.gambarkuState.collectAsStateWithLifecycle()
    val isEnhancing by toolsViewModel.isEnhancingPrompt.collectAsStateWithLifecycle()
    val enhancedPromptText by toolsViewModel.enhancedPromptText.collectAsStateWithLifecycle()

    var prompt by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf("Thumbnail YouTube Dinamis") }
    var selectedRatioLabel by remember { mutableStateOf("16:9 YouTube") }

    val stylePresets = listOf(
        "Thumbnail YouTube Dinamis",
        "Ilustrasi Flat Modern",
        "Poster Sinematik",
        "Foto Produk Studio"
    )
    val aspectRatios = listOf(
        "16:9 YouTube" to AspectRatio.LANDSCAPE_16x9,
        "1:1 Persegi" to AspectRatio.SQUARE_1x1,
        "9:16 Shorts" to AspectRatio.PORTRAIT_9x16
    )

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            KangbasTopBar(
                title = "Gambarku AI",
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
                        Text("Buat Thumbnail & Aset Visual AI", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            label = { Text("Deskripsi Gambar") },
                            placeholder = { Text("Contoh: Kreator muda duduk di meja studio dengan pencahayaan amber hangat...") },
                            minLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gambarku_prompt_input")
                        )

                        Text("Contoh Cepat (Ketuk untuk isi otomatis):", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "Kreator di studio amber hangat pegang HP",
                                "Warung kopi kampung estetik pagi hari",
                                "Smartphone 3D bercahaya ikon YouTube"
                            ).forEach { sample ->
                                AssistChip(
                                    onClick = { prompt = sample },
                                    label = { Text(sample, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Text("Gaya Visual", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            stylePresets.forEach { style ->
                                FilterChip(
                                    selected = selectedStyle == style,
                                    onClick = { selectedStyle = style },
                                    label = { Text(style) }
                                )
                            }
                        }

                        Text("Rasio Aspek", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            aspectRatios.forEach { (label, _) ->
                                FilterChip(
                                    selected = selectedRatioLabel == label,
                                    onClick = { selectedRatioLabel = label },
                                    label = { Text(label) }
                                )
                            }
                        }

                        if (gambarkuState is ToolUiState.Error) {
                            val errMsg = (gambarkuState as ToolUiState.Error).message
                            StudioErrorBanner(
                                message = "$errMsg\nTips: Pastikan API Key Kie.ai (memiliki saldo kredit) atau Gemini API Key aktif di Pengaturan."
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    toolsViewModel.enhancePrompt(prompt, selectedStyle) { enhanced ->
                                        prompt = enhanced
                                    }
                                },
                                enabled = prompt.isNotBlank() && !isEnhancing && gambarkuState !is ToolUiState.Loading,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("gambarku_enhance_button"),
                                shape = MaterialTheme.shapes.small
                            ) {
                                if (isEnhancing) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(17.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Perkaya Prompt",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = {
                                    val ratio = aspectRatios.first { it.first == selectedRatioLabel }.second
                                    val finalPrompt = "$prompt. Style: $selectedStyle"
                                    toolsViewModel.generateImage(finalPrompt, selectedRatioLabel, ratio)
                                },
                                enabled = gambarkuState !is ToolUiState.Loading,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("gambarku_generate_button"),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Buat Gambar",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            enhancedPromptText?.let { conceptText ->
                if (gambarkuState !is ToolUiState.Success) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Konsep Prompt Visual Siap Pakai", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = conceptText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            StudioShareUtils.copyText(context, "Prompt Gambarku", conceptText)
                                        }
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Salin Prompt")
                                    }
                                    Button(
                                        onClick = {
                                            onSaveToVault(
                                                CreatorToolType.GAMBARKU,
                                                "Konsep Visual: ${prompt.take(48)}",
                                                "$selectedStyle • $selectedRatioLabel",
                                                "Prompt Visual Gambarku AI:\n$conceptText\n\nGaya: $selectedStyle\nRasio: $selectedRatioLabel",
                                                listOf("gambarku", "prompt", selectedRatioLabel)
                                            )
                                        }
                                    ) {
                                        Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Simpan Konsep")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            when (val state = gambarkuState) {
                is ToolUiState.Idle -> Unit
                is ToolUiState.Error -> Unit
                is ToolUiState.Loading -> item {
                    StudioLoadingBox("Gambarku AI sedang melukis visual (estimasi 30–60 detik)...")
                }
                is ToolUiState.Success<GambarkuResult> -> {
                    val result = state.data
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    bitmap = result.bitmap.asImageBitmap(),
                                    contentDescription = "Gambar hasil Gambarku AI",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                )
                                Text(
                                    text = "Rasio: ${result.aspectRatioLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = result.promptUsed,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            StudioShareUtils.shareBitmap(context, result.bitmap)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("gambarku_share_image_button"),
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Bagikan Gambar")
                                    }
                                    Button(
                                        onClick = {
                                            onSaveToVault(
                                                CreatorToolType.GAMBARKU,
                                                "Konsep Visual: ${prompt.take(50)}",
                                                "Rasio ${result.aspectRatioLabel} • $selectedStyle",
                                                "Prompt Gambarku AI:\n${result.promptUsed}\n\nGaya: $selectedStyle\nRasio: ${result.aspectRatioLabel}",
                                                listOf("gambarku", "visual", selectedRatioLabel)
                                            )
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("gambarku_save_prompt_button"),
                                        shape = MaterialTheme.shapes.small,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.secondary,
                                            contentColor = MaterialTheme.colorScheme.onSecondary
                                        )
                                    ) {
                                        Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Simpan Prompt")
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
fun MusicToolScreen(
    toolsViewModel: CreatorToolsViewModel,
    onSaveToVault: (CreatorToolType, String, String?, String, List<String>) -> Unit,
    onOpenIntegrations: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val musicState by toolsViewModel.musicState.collectAsStateWithLifecycle()

    var topic by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf("Pop Akustik") }
    var selectedMood by remember { mutableStateOf("Inspiratif") }
    var selectedLanguage by remember { mutableStateOf("Indonesia") }

    val genres = listOf("Pop Akustik", "Lo-Fi Santai", "Religi / Nasyid", "Cinematic", "Dangdut Modern")
    val moods = listOf("Inspiratif", "Santai", "Energik", "Haru & Hangat")

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            KangbasTopBar(
                title = "Kampung Music",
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
                        Text("Lirik Lagu, Prompt AI Musik & Voiceover", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = topic,
                            onValueChange = { topic = it },
                            label = { Text("Tema Lagu atau Konten Video") },
                            placeholder = { Text("Contoh: Semangat kreator desa berkarya dari rumah") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("music_topic_input")
                        )

                        Text("Contoh Cepat (Ketuk untuk isi otomatis):", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "Semangat kreator desa berkarya",
                                "Musik Lo-Fi temani edit video malam",
                                "Jingle pembuka channel kuliner ceria"
                            ).forEach { sample ->
                                AssistChip(
                                    onClick = { topic = sample },
                                    label = { Text(sample, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Text("Genre", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            genres.forEach { g ->
                                FilterChip(
                                    selected = selectedGenre == g,
                                    onClick = { selectedGenre = g },
                                    label = { Text(g) }
                                )
                            }
                        }

                        Text("Suasana (Mood)", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            moods.forEach { m ->
                                FilterChip(
                                    selected = selectedMood == m,
                                    onClick = { selectedMood = m },
                                    label = { Text(m) }
                                )
                            }
                        }

                        if (musicState is ToolUiState.Error) {
                            StudioErrorBanner((musicState as ToolUiState.Error).message)
                        }

                        Button(
                            onClick = {
                                toolsViewModel.generateMusic(topic, selectedGenre, selectedMood, selectedLanguage)
                            },
                            enabled = musicState !is ToolUiState.Loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("music_generate_button"),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Buat Konsep Musik & Voiceover")
                        }
                    }
                }
            }

            when (val state = musicState) {
                is ToolUiState.Idle -> Unit
                is ToolUiState.Error -> Unit
                is ToolUiState.Loading -> item {
                    StudioLoadingBox("Merangkai lirik, prompt instrumen & naskah voiceover...")
                }
                is ToolUiState.Success<MusicStudioResult> -> {
                    val data = state.data
                    item {
                        ToolResultActionBar(
                            onSaveToVault = {
                                onSaveToVault(
                                    CreatorToolType.MUSIC,
                                    data.songTitle,
                                    "$selectedGenre • ${data.tempoAndMood}",
                                    data.toVaultText(),
                                    listOf("music", selectedGenre, selectedMood)
                                )
                            },
                            onCopyAll = {
                                StudioShareUtils.copyText(context, "Kampung Music", data.toVaultText())
                            },
                            onShare = {
                                StudioShareUtils.shareText(context, data.songTitle, data.toVaultText())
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
                                Text(data.songTitle, style = MaterialTheme.typography.titleLarge)
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = data.tempoAndMood,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Prompt AI Musik (Suno/Udio)", style = MaterialTheme.typography.titleSmall)
                                    IconButton(onClick = {
                                        StudioShareUtils.copyText(context, "Style Prompt", data.stylePrompt)
                                    }) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Salin prompt musik")
                                    }
                                }
                                Text(
                                    text = data.stylePrompt,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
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
                                    Text("Lirik Lagu", style = MaterialTheme.typography.titleSmall)
                                    IconButton(onClick = {
                                        StudioShareUtils.copyText(context, "Lirik", data.lyrics)
                                    }) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Salin lirik")
                                    }
                                }
                                Text(data.lyrics, style = MaterialTheme.typography.bodyMedium)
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
                                Text("Naskah Voiceover Pembuka", style = MaterialTheme.typography.titleSmall)
                                Text(data.voiceoverIntro, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
