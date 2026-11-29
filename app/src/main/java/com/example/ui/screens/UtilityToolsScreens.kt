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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CreatorToolType
import com.example.ui.components.KangbasTopBar
import com.example.ui.components.StudioShareUtils
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RevenueCalculatorScreen(
    onSaveToVault: (CreatorToolType, String, String?, String, List<String>) -> Unit,
    onOpenIntegrations: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var monthlyViewsK by remember { mutableFloatStateOf(50f) } // in thousands (50K)
    var rpmIdr by remember { mutableFloatStateOf(8500f) } // IDR per 1000 views
    var avgWatchMinutes by remember { mutableFloatStateOf(4.2f) }
    var formatType by remember { mutableStateOf("Video Panjang (Long-Form)") }

    val formats = listOf("Video Panjang (Long-Form)", "YouTube Shorts")
    val views = (monthlyViewsK * 1000).roundToLong()
    val effectiveRpm = if (formatType == "YouTube Shorts") (rpmIdr * 0.12f) else rpmIdr
    val estimatedMonthlyIdr = ((views / 1000.0) * effectiveRpm).roundToLong()
    val estimatedYearlyIdr = estimatedMonthlyIdr * 12L
    val estimatedMonthlyWatchHours = ((views * avgWatchMinutes) / 60.0).roundToLong()
    val monetizationProgress = (estimatedMonthlyWatchHours / 4000f).coerceIn(0f, 1f)

    val idrFormat = remember {
        NumberFormat.getCurrencyInstance(Locale("in", "ID")).apply {
            maximumFractionDigits = 0
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            KangbasTopBar(
                title = "Kalkulator Cuan",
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
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Estimasi Penghasilan / Bulan",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = idrFormat.format(estimatedMonthlyIdr),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Proyeksi Tahunan: ${idrFormat.format(estimatedYearlyIdr)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Format Konten", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            formats.forEach { f ->
                                FilterChip(
                                    selected = formatType == f,
                                    onClick = { formatType = f },
                                    label = { Text(f) }
                                )
                            }
                        }

                        Text(
                            text = "Penayangan / Bulan: ${NumberFormat.getNumberInstance(Locale("in", "ID")).format(views)} views",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Slider(
                            value = monthlyViewsK,
                            onValueChange = { monthlyViewsK = it },
                            valueRange = 1f..1000f
                        )

                        Text(
                            text = "RPM Dasar: ${idrFormat.format(effectiveRpm.roundToLong())} / 1.000 views",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Slider(
                            value = rpmIdr,
                            onValueChange = { rpmIdr = it },
                            valueRange = 2000f..35000f
                        )

                        Text(
                            text = "Rata-rata Durasi Tonton: ${String.format(Locale.US, "%.1f", avgWatchMinutes)} menit",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Slider(
                            value = avgWatchMinutes,
                            onValueChange = { avgWatchMinutes = it },
                            valueRange = 0.5f..15f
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
                        Text("Progres Target 4.000 Jam Tayang", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${NumberFormat.getNumberInstance(Locale("in", "ID")).format(estimatedMonthlyWatchHours)} jam / bulan",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        LinearProgressIndicator(
                            progress = { monetizationProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                        )
                        Text(
                            text = if (monetizationProgress >= 1f) {
                                "Target 4.000 jam tayang tercapai dalam 1 bulan dengan performa ini!"
                            } else {
                                "Estimasi ${(4000f / estimatedMonthlyWatchHours.coerceAtLeast(1L)).roundToLong().coerceAtLeast(1)} bulan untuk mencapai 4.000 jam tayang."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                val reportText = buildString {
                    appendLine("Simulasi Pendapatan Kangbas Studio ($formatType)")
                    appendLine("Views/bulan: $views")
                    appendLine("RPM Efektif: ${idrFormat.format(effectiveRpm.roundToLong())}")
                    appendLine("Estimasi Bulanan: ${idrFormat.format(estimatedMonthlyIdr)}")
                    appendLine("Estimasi Tahunan: ${idrFormat.format(estimatedYearlyIdr)}")
                    appendLine("Jam Tayang/bulan: $estimatedMonthlyWatchHours jam")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onSaveToVault(
                                CreatorToolType.PLAN,
                                "Target Pendapatan: ${idrFormat.format(estimatedMonthlyIdr)}/bln",
                                "$formatType • $views views/bln",
                                reportText,
                                listOf("adsense", "target", "kalkulator")
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Simpan Target")
                    }
                    OutlinedButton(
                        onClick = { StudioShareUtils.copyText(context, "Estimasi AdSense", reportText) }
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Salin", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Salin")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TeleprompterAndSeoCheckerScreen(
    onOpenIntegrations: () -> Unit,
    onBack: () -> Unit
) {
    var titleInput by remember {
        mutableStateOf("Cara Mulai YouTube Modal HP Dari Desa Tanpa Kamera Mahal")
    }
    var scriptInput by remember {
        mutableStateOf(
            "Halo teman-teman kreator!\n\n" +
                "Banyak yang nanya apakah bisa mulai bikin konten YouTube cuma pakai HP biasa dari rumah?\n\n" +
                "Jawabannya: SANGAT BISA. Yang paling penting bukan kamera mahal, tapi audio yang jelas, pencahayaan alami di dekat jendela, dan judul yang tepat sasaran.\n\n" +
                "Yuk simak 3 langkah praktisnya di video ini sampai selesai!"
        )
    }
    var fontSizeSp by remember { mutableFloatStateOf(22f) }
    var isScrolling by remember { mutableStateOf(false) }
    val teleprompterScroll = rememberScrollState()

    LaunchedEffect(isScrolling) {
        while (isScrolling) {
            delay(45L)
            if (teleprompterScroll.value < teleprompterScroll.maxValue) {
                teleprompterScroll.scrollTo(teleprompterScroll.value + 2)
            } else {
                isScrolling = false
            }
        }
    }

    val titleLength = titleInput.trim().length
    val isTitleOptimal = titleLength in 30..65

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            KangbasTopBar(
                title = "Teleprompter",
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Cek Panjang Judul YouTube (Ideal 30–65 Karakter)", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = { titleInput = it },
                            label = { Text("Uji Judul Video") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isTitleOptimal) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = if (isTitleOptimal) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "$titleLength karakter • " + when {
                                    titleLength < 30 -> "Terlalu pendek, tambahkan kata kunci spesifik."
                                    titleLength <= 65 -> "Ideal! Tidak terpotong di layar HP."
                                    else -> "Terlalu panjang, berisiko terpotong di beranda."
                                },
                                style = MaterialTheme.typography.bodySmall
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Teleprompter Rekaman Naskah", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = scriptInput,
                            onValueChange = { scriptInput = it },
                            label = { Text("Tempel Naskah untuk Dibaca") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Ukuran Teks: ${fontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = fontSizeSp,
                            onValueChange = { fontSizeSp = it },
                            valueRange = 16f..34f
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { isScrolling = !isScrolling },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isScrolling) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isScrolling) "Jeda Gulir" else "Mulai Gulir")
                            }
                            OutlinedButton(
                                onClick = {
                                    isScrolling = false
                                }
                            ) {
                                Icon(Icons.Filled.RestartAlt, contentDescription = "Stop", modifier = Modifier.size(18.dp))
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.background,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(teleprompterScroll)
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = scriptInput,
                                    fontSize = fontSizeSp.sp,
                                    lineHeight = (fontSizeSp * 1.45f).sp,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(120.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
