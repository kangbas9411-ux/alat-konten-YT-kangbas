package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CreatorToolType
import com.example.data.model.ScriptHookResult
import com.example.ui.components.KangbasTopBar
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioLoadingBox
import com.example.ui.components.StudioShareUtils
import com.example.ui.components.ToolResultActionBar
import com.example.ui.viewmodel.CreatorToolsViewModel
import com.example.ui.viewmodel.ToolUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScriptToolScreen(
    toolsViewModel: CreatorToolsViewModel,
    onSaveToVault: (CreatorToolType, String, String?, String, List<String>) -> Unit,
    onOpenIntegrations: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scriptState by toolsViewModel.scriptState.collectAsStateWithLifecycle()

    var topic by remember { mutableStateOf("") }
    var selectedPlatform by remember { mutableStateOf("YouTube Shorts") }
    var selectedTone by remember { mutableStateOf("Ramah & Mengalir") }

    val platforms = listOf("YouTube Shorts", "TikTok", "Instagram Reels", "YouTube Reguler")
    val tones = listOf("Ramah & Mengalir", "Tegas & Edukatif", "Storytelling", "Lucu & Ringan")

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            KangbasTopBar(
                title = "Script & Hook",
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
                        Text("Hook 3 Detik, Naskah & Caption", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = topic,
                            onValueChange = { topic = it },
                            label = { Text("Topik Video") },
                            placeholder = { Text("Contoh: 3 kesalahan kreator pemula saat bikin thumbnail") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("script_topic_input")
                        )

                        Text("Contoh Cepat (Ketuk untuk isi otomatis):", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "3 kesalahan thumbnail pemula",
                                "Cara edit video rapi di HP 5 menit",
                                "Rahasia hook 3 detik agar tidak di-skip"
                            ).forEach { sample ->
                                AssistChip(
                                    onClick = { topic = sample },
                                    label = { Text(sample, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Text("Platform", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            platforms.forEach { p ->
                                FilterChip(
                                    selected = selectedPlatform == p,
                                    onClick = { selectedPlatform = p },
                                    label = { Text(p) }
                                )
                            }
                        }

                        Text("Gaya Bahasa", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            tones.forEach { t ->
                                FilterChip(
                                    selected = selectedTone == t,
                                    onClick = { selectedTone = t },
                                    label = { Text(t) }
                                )
                            }
                        }

                        if (scriptState is ToolUiState.Error) {
                            StudioErrorBanner((scriptState as ToolUiState.Error).message)
                        }

                        Button(
                            onClick = { toolsViewModel.generateScript(topic, selectedPlatform, selectedTone) },
                            enabled = scriptState !is ToolUiState.Loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("script_generate_button"),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Buat Naskah & Hook")
                        }
                    }
                }
            }

            when (val state = scriptState) {
                is ToolUiState.Idle -> Unit
                is ToolUiState.Error -> Unit
                is ToolUiState.Loading -> item {
                    StudioLoadingBox("Menulis 3 hook pembuka, naskah terstruktur & hashtag...")
                }
                is ToolUiState.Success<ScriptHookResult> -> {
                    val data = state.data
                    item {
                        ToolResultActionBar(
                            onSaveToVault = {
                                onSaveToVault(
                                    CreatorToolType.SCRIPT,
                                    "Script $selectedPlatform: ${topic.take(50)}",
                                    data.hooks.firstOrNull(),
                                    data.toVaultText(),
                                    data.hashtags
                                )
                            },
                            onCopyAll = {
                                StudioShareUtils.copyText(context, "Script & Hook", data.toVaultText())
                            },
                            onShare = {
                                StudioShareUtils.shareText(context, "Script Kangbas Studio", data.toVaultText())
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
                                Text("3 Hook 3 Detik Pertama", style = MaterialTheme.typography.titleSmall)
                                data.hooks.forEachIndexed { idx, h ->
                                    Text(
                                        text = "${idx + 1}. $h",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Naskah Video", style = MaterialTheme.typography.titleSmall)
                                    IconButton(onClick = {
                                        StudioShareUtils.copyText(context, "Naskah", data.scriptBody)
                                    }) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Salin naskah")
                                    }
                                }
                                Text(data.scriptBody, style = MaterialTheme.typography.bodyMedium)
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
                                Text("Caption & Hashtag", style = MaterialTheme.typography.titleSmall)
                                Text(data.caption, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = data.hashtags.joinToString(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsultantChatScreen(
    toolsViewModel: CreatorToolsViewModel,
    onSaveToVault: (CreatorToolType, String, String?, String, List<String>) -> Unit,
    onOpenIntegrations: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val messages by toolsViewModel.chatMessages.collectAsStateWithLifecycle()
    val streamingReply by toolsViewModel.streamingReply.collectAsStateWithLifecycle()
    val isLoading by toolsViewModel.isChatLoading.collectAsStateWithLifecycle()
    val chatError by toolsViewModel.chatError.collectAsStateWithLifecycle()

    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val quickPrompts = listOf(
        "Ide niche YouTube modal HP untuk pemula",
        "Cara menaikkan jam tayang 4000 jam secara organik",
        "Evaluasi jadwal upload 3x seminggu vs tiap hari"
    )

    LaunchedEffect(messages.size, streamingReply) {
        val total = messages.size + (if (streamingReply != null) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            KangbasTopBar(
                title = "Konsultan AI",
                onBack = onBack,
                onCreditClick = onOpenIntegrations,
                actions = {
                    IconButton(onClick = { toolsViewModel.clearChat() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Mulai ulang sesi")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 840.dp)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(quickPrompts) { prompt ->
                    AssistChip(
                        onClick = { toolsViewModel.sendChatMessage(prompt) },
                        label = { Text(prompt, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (msg.isFromUser) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Surface(
                            color = if (msg.isFromUser) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.widthIn(max = 620.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isFromUser) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                if (!msg.isFromUser && msg.id != "welcome_msg") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(onClick = {
                                            StudioShareUtils.copyText(context, "Saran Konsultan", msg.text)
                                        }) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Salin", style = MaterialTheme.typography.labelSmall)
                                        }
                                        TextButton(onClick = {
                                            onSaveToVault(
                                                CreatorToolType.CHAT,
                                                "Catatan Konsultan: ${msg.text.take(48)}",
                                                "Saran strategi channel Kangbas Studio",
                                                msg.text,
                                                listOf("konsultan", "strategi")
                                            )
                                        }) {
                                            Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Simpan", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                streamingReply?.let { partial ->
                    item(key = "streaming_reply") {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.widthIn(max = 620.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = partial.ifBlank { "Mengetik strategi..." },
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            chatError?.let { err ->
                StudioErrorBanner(
                    message = err,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text("Tanya strategi channel, ide konten, monetisasi...") },
                        maxLines = 3,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            val text = input
                            input = ""
                            toolsViewModel.sendChatMessage(text)
                        },
                        enabled = input.isNotBlank() && !isLoading,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_send_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Kirim pertanyaan",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
