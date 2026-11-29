package com.example.ui.screens

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.repository.KieVideoModelSpec
import com.example.data.repository.StudioIntegrationRepository
import com.example.ui.components.KangbasTopBar
import com.example.ui.components.StudioErrorBanner
import com.example.ui.theme.SettingsActiveRed
import com.example.ui.theme.SettingsBadgeBg
import com.example.ui.theme.SettingsBadgeBorder
import com.example.ui.theme.SettingsButtonBottom
import com.example.ui.theme.SettingsButtonTop
import com.example.ui.theme.SettingsCardBottom
import com.example.ui.theme.SettingsCardTop
import com.example.ui.theme.SettingsChipActiveBg
import com.example.ui.theme.SettingsChipInactiveText
import com.example.ui.theme.SettingsGold
import com.example.ui.theme.SettingsGoldBg
import com.example.ui.theme.SettingsGoldBorder
import com.example.ui.theme.SettingsInputBg
import com.example.ui.theme.SettingsLine
import com.example.ui.theme.SettingsRowBg
import com.example.ui.theme.SettingsSuccessGreen
import com.example.ui.viewmodel.VideoGeneratorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoGeneratorScreen(
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewModel: VideoGeneratorViewModel = viewModel(
        factory = VideoGeneratorViewModel.provideFactory(context)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val integrationConfig by remember(context) {
        StudioIntegrationRepository.getInstance(context)
    }.config.collectAsStateWithLifecycle()

    var showModelPickerSheet by remember { mutableStateOf(false) }
    var showFullscreenPlayer by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    val fallbackDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addReferenceImages(uris)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(VideoGeneratorViewModel.MAX_REFERENCE_IMAGES)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addReferenceImages(uris)
    }

    val launchImagePicker: () -> Unit = {
        try {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: Exception) {
            try {
                fallbackDocLauncher.launch(arrayOf("image/*"))
            } catch (_: Exception) {
                Toast.makeText(context, "Tidak dapat membuka pemilih gambar.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(uiState.generatedVideoUrl) {
        if (!uiState.generatedVideoUrl.isNullOrBlank()) {
            listState.animateScrollToItem(index = 4)
        }
    }

    BackHandler(onBack = onBack)

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KangbasTopBar(
                title = "Kangbas Vidio Generator",
                onBack = onBack,
                onCreditClick = onOpenSettings
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. PILIHAN MODEL VIDEO & ESTIMASI KREDIT
                item {
                    VideoGenCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "1. Model AI Video",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Surface(
                                color = SettingsBadgeBg,
                                shape = RoundedCornerShape(99.dp),
                                border = BorderStroke(1.dp, SettingsBadgeBorder)
                            ) {
                                Text(
                                    text = if (integrationConfig.activeKeyCount > 0) {
                                        "${integrationConfig.activeKeyCount} Key Aktif"
                                    } else {
                                        "Belum Ada Key"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Pilih engine video (Kie.ai, fal.ai, Runway, AI/ML API, PiAPI, Replicate). Estimasi kredit menyesuaikan durasi & resolusi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SettingsChipInactiveText
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Main Model Selector Box
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = SettingsInputBg,
                            border = BorderStroke(1.5.dp, SettingsActiveRed),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .clickable(enabled = !uiState.isGenerating) { showModelPickerSheet = true }
                                .testTag("video_gen_model_selector")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SettingsChipActiveBg)
                                        .border(1.dp, SettingsActiveRed, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MovieCreation,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = SettingsGoldBg,
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(1.dp, SettingsGoldBorder)
                                        ) {
                                            Text(
                                                text = uiState.selectedModel.badge,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = SettingsGold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = uiState.selectedModel.formattedOptionTitle(
                                                durationSec = uiState.durationSec,
                                                resolution = uiState.resolution,
                                                audioEnabled = uiState.audioEnabled
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = uiState.selectedModel.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SettingsChipInactiveText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Pilih model video",
                                    tint = SettingsGold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Quick Horizontal Model Chips with live credit suffix
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KieVideoModelSpec.entries.forEach { model ->
                                val selected = uiState.selectedModel == model
                                val label = model.formattedOptionTitle(
                                    durationSec = uiState.durationSec,
                                    resolution = uiState.resolution,
                                    audioEnabled = uiState.audioEnabled
                                )
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = if (selected) SettingsChipActiveBg else SettingsRowBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) SettingsActiveRed else SettingsLine
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable(enabled = !uiState.isGenerating) {
                                            viewModel.selectModel(model)
                                        }
                                        .testTag("video_gen_model_chip_${model.id}")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else SettingsChipInactiveText,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. UPLOAD GAMBAR REFERENSI & INPUT PROMPT
                item {
                    VideoGenCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "2. Gambar Referensi & Prompt",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Opsional: unggah hingga ${VideoGeneratorViewModel.MAX_REFERENCE_IMAGES} gambar referensi (Image-to-Video).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SettingsChipInactiveText
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = launchImagePicker,
                                enabled = !uiState.isGenerating &&
                                    uiState.referenceImages.size < VideoGeneratorViewModel.MAX_REFERENCE_IMAGES,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, SettingsActiveRed),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = SettingsChipActiveBg,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("video_gen_upload_ref_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "+ Gambar (${uiState.referenceImages.size}/5)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        if (uiState.referenceImages.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                itemsIndexed(
                                    items = uiState.referenceImages,
                                    key = { _, item -> item.uri.toString() }
                                ) { idx, item ->
                                    Box(
                                        modifier = Modifier
                                            .size(92.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(SettingsInputBg)
                                            .border(1.dp, SettingsActiveRed.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                    ) {
                                        if (item.thumbnail != null) {
                                            Image(
                                                bitmap = item.thumbnail,
                                                contentDescription = "Gambar referensi ${idx + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.removeReferenceImage(item.uri) },
                                            enabled = !uiState.isGenerating,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xCC09090B))
                                                .border(1.dp, SettingsActiveRed, CircleShape)
                                                .testTag("video_gen_remove_ref_$idx")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Hapus gambar referensi ${idx + 1}",
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Surface(
                                            color = Color(0xBA09090B),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(5.dp)
                                        ) {
                                            Text(
                                                text = "#${idx + 1}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Prompt Deskripsi Video",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = uiState.prompt,
                            onValueChange = { viewModel.updatePrompt(it) },
                            enabled = !uiState.isGenerating,
                            placeholder = {
                                Text(
                                    text = "Tulis prompt video secara detail (subjek, aksi, gerakan kamera, pencahayaan sinematik, suasana)...",
                                    color = SettingsChipInactiveText.copy(alpha = 0.7f)
                                )
                            },
                            minLines = 4,
                            maxLines = 9,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SettingsInputBg,
                                unfocusedContainerColor = SettingsInputBg,
                                focusedBorderColor = SettingsActiveRed,
                                unfocusedBorderColor = SettingsLine,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = SettingsActiveRed
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("video_gen_prompt_input")
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (uiState.referenceImages.isEmpty()) "Mode: Text-to-Video" else "Mode: Multi-Referensi Image-to-Video",
                                style = MaterialTheme.typography.labelSmall,
                                color = SettingsGold
                            )
                            Text(
                                text = "${uiState.prompt.length} / ${VideoGeneratorViewModel.MAX_PROMPT_CHARS} karakter",
                                style = MaterialTheme.typography.labelSmall,
                                color = SettingsChipInactiveText,
                                modifier = Modifier.testTag("video_gen_char_count")
                            )
                        }
                    }
                }

                // 3. PENGATURAN KHUSUS VIDEO
                item {
                    VideoGenCard {
                        Text(
                            text = "3. Pengaturan Video",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        // Audio Toggle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SettingsRowBg)
                                .border(1.dp, SettingsLine, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (uiState.audioEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                contentDescription = null,
                                tint = if (uiState.audioEnabled) SettingsActiveRed else SettingsChipInactiveText,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Audio Video",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = if (!uiState.selectedModel.supportsAudioToggle) {
                                        "Diatur otomatis oleh ${uiState.selectedModel.displayName}"
                                    } else if (uiState.audioEnabled) {
                                        "Aktif · Suara & efek audio otomatis"
                                    } else {
                                        "Nonaktif · Video tanpa audio"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SettingsChipInactiveText
                                )
                            }
                            Switch(
                                checked = uiState.audioEnabled,
                                onCheckedChange = { viewModel.setAudioEnabled(it) },
                                enabled = !uiState.isGenerating && uiState.selectedModel.supportsAudioToggle,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = SettingsActiveRed,
                                    uncheckedThumbColor = SettingsChipInactiveText,
                                    uncheckedTrackColor = SettingsInputBg
                                ),
                                modifier = Modifier.testTag("video_gen_audio_switch")
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Duration Selector
                        SettingSectionLabel(
                            icon = Icons.Filled.Schedule,
                            label = "Durasi Video"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.selectedModel.supportedDurations.forEach { sec ->
                                val active = uiState.durationSec == sec
                                SettingOptionChip(
                                    text = "${sec}s",
                                    selected = active,
                                    enabled = !uiState.isGenerating,
                                    onClick = { viewModel.selectDuration(sec) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("video_gen_dur_$sec")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Resolution Selector
                        SettingSectionLabel(
                            icon = Icons.Filled.HighQuality,
                            label = "Resolusi Output"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.selectedModel.supportedResolutions.forEach { res ->
                                val active = uiState.resolution == res
                                SettingOptionChip(
                                    text = res.uppercase(),
                                    selected = active,
                                    enabled = !uiState.isGenerating,
                                    onClick = { viewModel.selectResolution(res) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("video_gen_res_$res")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Aspect Ratio Selector
                        SettingSectionLabel(
                            icon = Icons.Filled.AspectRatio,
                            label = "Rasio Aspek"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val ratios = listOf(
                            "16:9" to "16:9 Lanskap",
                            "9:16" to "9:16 Vertikal",
                            "1:1" to "1:1 Persegi"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ratios.forEach { (ratioVal, ratioLabel) ->
                                val active = uiState.aspectRatio == ratioVal
                                SettingOptionChip(
                                    text = ratioLabel,
                                    selected = active,
                                    enabled = !uiState.isGenerating,
                                    onClick = { viewModel.selectAspectRatio(ratioVal) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("video_gen_ratio_${ratioVal.replace(':', '_')}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SettingsGoldBg,
                            border = BorderStroke(1.dp, SettingsGoldBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = SettingsGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Perkiraan biaya: ~${uiState.estimatedCredits} Kredit (${uiState.selectedModel.displayName} · ${uiState.durationSec}s · ${uiState.resolution})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SettingsGold
                                )
                            }
                        }
                    }
                }

                // GENERATE BUTTON, PROGRESS & ERROR/RETRY
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val shape = RoundedCornerShape(13.dp)
                        Button(
                            onClick = { viewModel.generateVideo() },
                            enabled = !uiState.isGenerating,
                            shape = shape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White,
                                disabledContainerColor = SettingsRowBg,
                                disabledContentColor = SettingsChipInactiveText
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(shape)
                                .background(
                                    if (!uiState.isGenerating) {
                                        Brush.horizontalGradient(listOf(SettingsButtonTop, SettingsButtonBottom))
                                    } else {
                                        Brush.horizontalGradient(listOf(SettingsRowBg, SettingsRowBg))
                                    }
                                )
                                .testTag("video_gen_submit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MovieCreation,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (uiState.isGenerating) {
                                    "Sedang Membuat Video..."
                                } else {
                                    "Generate Video (${uiState.selectedModel.displayName} · ~${uiState.estimatedCredits} Kredit)"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (uiState.isGenerating) {
                            VideoGenCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = uiState.progressStep.ifBlank { "Memproses permintaan..." },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${(uiState.progressFraction * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SettingsGold
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { uiState.progressFraction.coerceIn(0f, 1f) },
                                    color = SettingsActiveRed,
                                    trackColor = SettingsLine,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = uiState.activeKeyMasked?.let { "Key aktif: $it" } ?: "Memilih kunci video AI...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SettingsChipInactiveText
                                    )
                                    TextButton(
                                        onClick = { viewModel.cancelGeneration() },
                                        modifier = Modifier.testTag("video_gen_cancel_button")
                                    ) {
                                        Text("Batalkan", color = Color(0xFFFF7B85), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        if (!uiState.errorMessage.isNullOrBlank()) {
                            StudioErrorBanner(message = uiState.errorMessage!!)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.generateVideo() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SettingsActiveRed,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("video_gen_retry_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Coba Lagi", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onOpenSettings,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, SettingsLine),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("video_gen_open_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.VpnKey,
                                        contentDescription = null,
                                        tint = SettingsGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Atur API Key", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // 4. HASIL VIDEO, PEMUTAR VIDEO (TERMASUK LAYAR PENUH) & TOMBOL UNDUH
                if (!uiState.generatedVideoUrl.isNullOrBlank()) {
                    item {
                        val videoUrl = uiState.generatedVideoUrl!!
                        val playerRatio = when (uiState.aspectRatio) {
                            "9:16" -> 9f / 16f
                            "1:1" -> 1f
                            else -> 16f / 9f
                        }

                        VideoGenCard(highlighted = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = SettingsSuccessGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Hasil Video",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                                Surface(
                                    color = SettingsGoldBg,
                                    shape = RoundedCornerShape(99.dp),
                                    border = BorderStroke(1.dp, SettingsGoldBorder)
                                ) {
                                    Text(
                                        text = uiState.completedModelName ?: uiState.selectedModel.displayName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SettingsGold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (!uiState.completedKeyMasked.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Diproses dengan Key ${uiState.completedKeyMasked} · Kredit bar atas diperbarui otomatis",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SettingsSuccessGreen
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            KangbasVideoPlayerBox(
                                videoUrl = videoUrl,
                                aspectRatio = playerRatio,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 210.dp, max = 420.dp)
                                    .testTag("video_gen_result_player")
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showFullscreenPlayer = true },
                                    shape = RoundedCornerShape(11.dp),
                                    border = BorderStroke(1.dp, SettingsLine),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = SettingsRowBg,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("video_gen_fullscreen_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Fullscreen,
                                        contentDescription = "Putar layar penuh",
                                        tint = SettingsGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Layar Penuh", fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        if (!isDownloading) {
                                            isDownloading = true
                                            scope.launch {
                                                downloadGeneratedVideo(context, videoUrl)
                                                isDownloading = false
                                            }
                                        }
                                    },
                                    enabled = !isDownloading,
                                    shape = RoundedCornerShape(11.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SettingsActiveRed,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("video_gen_download_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Download,
                                        contentDescription = "Unduh video",
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isDownloading) "Mengunduh..." else "Unduh Video",
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // MODEL PICKER MODAL SHEET
    if (showModelPickerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showModelPickerSheet = false },
            sheetState = sheetState,
            containerColor = SettingsCardTop,
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Pilih Model Video Kie.ai",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = "Estimasi kredit dihitung otomatis untuk ${uiState.durationSec}s · ${uiState.resolution}" +
                        if (uiState.audioEnabled) " · Audio Aktif" else " · Tanpa Audio",
                    style = MaterialTheme.typography.bodySmall,
                    color = SettingsGold
                )

                KieVideoModelSpec.entries.forEach { model ->
                    val isSelected = uiState.selectedModel == model
                    val titleWithCredits = model.formattedOptionTitle(
                        durationSec = uiState.durationSec,
                        resolution = uiState.resolution,
                        audioEnabled = uiState.audioEnabled
                    )
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = if (isSelected) SettingsChipActiveBg else SettingsRowBg,
                        border = BorderStroke(1.dp, if (isSelected) SettingsActiveRed else SettingsLine),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .clickable {
                                viewModel.selectModel(model)
                                showModelPickerSheet = false
                            }
                            .testTag("video_gen_sheet_model_${model.id}")
                    ) {
                        Column(modifier = Modifier.padding(13.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = titleWithCredits,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = SettingsGoldBg,
                                    shape = RoundedCornerShape(99.dp),
                                    border = BorderStroke(1.dp, SettingsGoldBorder)
                                ) {
                                    Text(
                                        text = model.badge,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SettingsGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = model.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = SettingsChipInactiveText
                            )
                        }
                    }
                }
            }
        }
    }

    // FULLSCREEN VIDEO PLAYER DIALOG
    if (showFullscreenPlayer && !uiState.generatedVideoUrl.isNullOrBlank()) {
        Dialog(
            onDismissRequest = { showFullscreenPlayer = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            BackHandler { showFullscreenPlayer = false }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                KangbasVideoPlayerBox(
                    videoUrl = uiState.generatedVideoUrl!!,
                    aspectRatio = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .align(Alignment.Center)
                )
                IconButton(
                    onClick = { showFullscreenPlayer = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(18.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC17171B))
                        .border(1.dp, SettingsActiveRed, CircleShape)
                        .testTag("video_gen_close_fullscreen_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Tutup layar penuh",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun KangbasVideoPlayerBox(
    videoUrl: String,
    aspectRatio: Float?,
    modifier: Modifier = Modifier
) {
    var isBuffering by remember(videoUrl) { mutableStateOf(true) }
    var playbackError by remember(videoUrl) { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .then(if (aspectRatio != null) Modifier.aspectRatio(aspectRatio, matchHeightConstraintsFirst = true) else Modifier)
            .clip(RoundedCornerShape(13.dp))
            .background(Color.Black)
            .border(1.dp, SettingsLine, RoundedCornerShape(13.dp)),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                VideoView(ctx).apply {
                    val controller = MediaController(ctx)
                    controller.setAnchorView(this)
                    setMediaController(controller)
                    setOnPreparedListener { mp ->
                        isBuffering = false
                        playbackError = null
                        mp.isLooping = true
                        start()
                    }
                    setOnInfoListener { _, what, _ ->
                        if (what == MediaPlayer.MEDIA_INFO_BUFFERING_START) isBuffering = true
                        if (what == MediaPlayer.MEDIA_INFO_BUFFERING_END || what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                            isBuffering = false
                        }
                        false
                    }
                    setOnErrorListener { _, what, extra ->
                        isBuffering = false
                        playbackError = "Pemutar tidak dapat memutar pratinjau ($what/$extra). Gunakan tombol Unduh Video."
                        true
                    }
                    setVideoURI(Uri.parse(videoUrl))
                }
            },
            update = { view ->
                if (view.tag != videoUrl) {
                    view.tag = videoUrl
                    isBuffering = true
                    playbackError = null
                    view.setVideoURI(Uri.parse(videoUrl))
                }
            }
        )

        if (isBuffering && playbackError == null) {
            CircularProgressIndicator(
                color = SettingsActiveRed,
                strokeWidth = 3.dp,
                modifier = Modifier.size(36.dp)
            )
        }

        if (playbackError != null) {
            Text(
                text = playbackError!!,
                color = Color(0xFFFF949C),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Composable
private fun VideoGenCard(
    highlighted: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(Brush.linearGradient(listOf(SettingsCardTop, SettingsCardBottom)))
            .border(1.dp, if (highlighted) SettingsActiveRed else SettingsLine, RoundedCornerShape(17.dp))
            .padding(15.dp),
        content = content
    )
}

@Composable
private fun SettingSectionLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SettingsActiveRed,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@Composable
private fun SettingOptionChip(
    text: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) SettingsChipActiveBg else SettingsRowBg,
        border = BorderStroke(1.dp, if (selected) SettingsActiveRed else SettingsLine),
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else SettingsChipInactiveText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private suspend fun downloadGeneratedVideo(context: Context, videoUrl: String) {
    val fileName = "kangbas_video_${System.currentTimeMillis()}.mp4"
    val dmSuccess = runCatching {
        val request = DownloadManager.Request(Uri.parse(videoUrl)).apply {
            setMimeType("video/mp4")
            setTitle(fileName)
            setDescription("Mengunduh video dari Kangbas Vidio Generator")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "KangbasStudio/$fileName")
        }
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        dm.enqueue(request)
    }.isSuccess

    if (dmSuccess) {
        withContext(Dispatchers.Main) {
            Toast.makeText(context, "Mengunduh $fileName ke Unduhan/KangbasStudio...", Toast.LENGTH_LONG).show()
        }
        return
    }

    // Fallback direct download into MediaStore Downloads
    val ok = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(videoUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 60_000
            }
            val bytes = conn.inputStream.use { it.readBytes() }
            conn.disconnect()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "video/mp4")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/KangbasStudio")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
                resolver.openOutputStream(uri)?.use { it.write(bytes) }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    withContext(Dispatchers.Main) {
        val msg = if (ok) "Video tersimpan di Unduhan/KangbasStudio/$fileName" else "Gagal mengunduh video. Periksa koneksi."
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
    }
}
