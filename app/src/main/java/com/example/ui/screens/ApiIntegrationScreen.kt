package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.repository.ApiProviderType
import com.example.data.repository.StoredApiKey
import com.example.data.repository.StudioIntegrationRepository
import com.example.ui.components.KangbasTopBar
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StudioShareUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ApiIntegrationScreen(
    onOpenEmailApp: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember(context) { StudioIntegrationRepository.getInstance(context) }
    val config by repo.config.collectAsStateWithLifecycle()

    var selectedProvider by remember { mutableStateOf(ApiProviderType.AUTO) }
    var keyLabelInput by remember { mutableStateOf("") }
    var rawKeysInput by remember { mutableStateOf("") }
    var revealKeys by remember { mutableStateOf(false) }

    var providerMode by remember(config.providerMode) { mutableStateOf(config.providerMode) }
    var kieBaseUrl by remember(config.kieBaseUrl) { mutableStateOf(config.kieBaseUrl) }
    var sunoBaseUrl by remember(config.sunoBaseUrl) { mutableStateOf(config.sunoBaseUrl) }
    var providerBaseUrls by remember(config.providerBaseUrls) { mutableStateOf(config.providerBaseUrls) }
    var showExtraEndpoints by remember { mutableStateOf(false) }

    var cfDomain by remember(config.cfDomain) { mutableStateOf(config.cfDomain) }
    var cfWorkerUrl by remember(config.cfWorkerUrl) { mutableStateOf(config.cfWorkerUrl) }
    var cfApiToken by remember(config.cfApiToken) { mutableStateOf(config.cfApiToken) }

    var activeProfileEmail by remember(config.activeProfileEmail) { mutableStateOf(config.activeProfileEmail) }
    var geminiCaptionKey by remember(config.geminiCaptionKey) { mutableStateOf(config.geminiCaptionKey) }
    var showGeminiKey by remember { mutableStateOf(false) }
    var openAiApiKey by remember(config.openAiApiKey) { mutableStateOf(config.openAiApiKey) }
    var showOpenAiKey by remember { mutableStateOf(false) }

    var isCheckingCredits by remember { mutableStateOf(false) }
    var creditStatusBanner by remember { mutableStateOf<String?>(null) }
    var isTestingWorker by remember { mutableStateOf(false) }
    var workerStatusBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(config.providerMode) { providerMode = config.providerMode }
    LaunchedEffect(config.kieBaseUrl) { kieBaseUrl = config.kieBaseUrl }
    LaunchedEffect(config.sunoBaseUrl) { sunoBaseUrl = config.sunoBaseUrl }
    LaunchedEffect(config.providerBaseUrls) { providerBaseUrls = config.providerBaseUrls }
    LaunchedEffect(config.cfDomain) { cfDomain = config.cfDomain }
    LaunchedEffect(config.cfWorkerUrl) { cfWorkerUrl = config.cfWorkerUrl }
    LaunchedEffect(config.cfApiToken) { cfApiToken = config.cfApiToken }
    LaunchedEffect(config.activeProfileEmail) { activeProfileEmail = config.activeProfileEmail }
    LaunchedEffect(config.geminiCaptionKey) { geminiCaptionKey = config.geminiCaptionKey }
    LaunchedEffect(config.openAiApiKey) { openAiApiKey = config.openAiApiKey }

    LaunchedEffect(Unit) {
        if (config.keys.isNotEmpty()) {
            repo.refreshCreditsIfStale(maxAgeMs = 15_000L)
        }
    }

    BackHandler(onBack = onBack)

    val openPortal: (String) -> Unit = { url ->
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(context, "Tidak dapat membuka tautan: $url", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            KangbasTopBar(
                title = "Pengaturan Kunci",
                onBack = onBack,
                onCreditClick = {
                    if (!isCheckingCredits && config.keys.isNotEmpty()) {
                        scope.launch {
                            isCheckingCredits = true
                            creditStatusBanner = repo.checkAllKeyCredits()
                            isCheckingCredits = false
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Ringkasan Total Kredit Semua API Key & Tautan Kuning/Oranye Buat Kunci
            item {
                val totalAllCredits = config.totalKnownCredits
                val breakdown = config.providerCreditSummaries()
                val amberGold = Color(0xFFFFB300)
                val orangeDeep = Color(0xFFFF8F00)

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VpnKey,
                                    contentDescription = null,
                                    tint = amberGold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Kolom Total Kredit & Kunci API",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Surface(
                                color = Color(0xFF1A1405),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.2.dp, amberGold),
                                modifier = Modifier.testTag("api_integration_total_credit_pill")
                            ) {
                                val creditsText = totalAllCredits?.let {
                                    "Total Kredit: ${StudioIntegrationRepository.formatCredits(it)}"
                                } ?: "${config.activeKeyCount} kunci aktif"
                                Text(
                                    text = creditsText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = amberGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Surface(
                            color = Color(0xFF171206),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, amberGold.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Jumlah Kredit Semua API Key (${config.keys.size} key)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                    Text(
                                        text = totalAllCredits?.let {
                                            "${StudioIntegrationRepository.formatCredits(it)} Kredit"
                                        } ?: if (config.keys.isEmpty()) "0 Kredit" else "Dicek otomatis...",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = amberGold
                                    )
                                }
                                if (breakdown.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        breakdown.forEach { (prov, count, sum) ->
                                            val sumText = sum?.let { StudioIntegrationRepository.formatCredits(it) } ?: "$count key"
                                            Surface(
                                                color = Color(0xFF241B08),
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(0.8.dp, orangeDeep.copy(alpha = 0.6f))
                                            ) {
                                                Text(
                                                    text = "${prov.label}: $sumText",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = amberGold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Aplikasi otomatis mendeteksi & mengambil kredit dari seluruh API Key (Kie.ai, Suno API, fal.ai, Replicate, AI/ML API, Runway, MusicAPI.ai, PiAPI, ElevenLabs). Kolom kredit di atas otomatis menjumlahkan seluruh saldo aktif.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.92f)
                        )

                        Text(
                            text = "Ketuk tulisan kuning/oranye di bawah untuk membuat API Key:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = amberGold
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple("Kie.ai ↗", "https://kie.ai/api-key", "open_kie_apikey_portal"),
                                Triple("Suno API ↗", "https://sunoapi.org", "open_suno_portal"),
                                Triple("fal.ai ↗", "https://fal.ai/dashboard/keys", "open_fal_apikey_portal"),
                                Triple("Replicate ↗", "https://replicate.com/account/api-tokens", "open_replicate_apikey_portal"),
                                Triple("AI/ML API ↗", "https://aimlapi.com/app/keys", "open_aiml_apikey_portal"),
                                Triple("Runway API ↗", "https://dev.runwayml.com", "open_runway_apikey_portal"),
                                Triple("MusicAPI.ai ↗", "https://musicapi.ai", "open_musicapi_apikey_portal"),
                                Triple("PiAPI ↗", "https://piapi.ai/workspace", "open_piapi_apikey_portal"),
                                Triple("ElevenLabs ↗", "https://elevenlabs.io/app/settings/api-keys", "open_elevenlabs_apikey_portal"),
                                Triple("Gemini API ↗", "https://aistudio.google.com/apikey", "open_gemini_apikey_portal"),
                                Triple("OpenAI / ChatGPT ↗", "https://platform.openai.com/api-keys", "open_openai_apikey_portal"),
                                Triple("YouTube Data API ↗", "https://console.cloud.google.com/apis/credentials", "open_youtube_apikey_portal"),
                                Triple("Cloudflare Token (Web/Email) ↗", "https://dash.cloudflare.com/profile/api-tokens", "open_cloudflare_token_portal")
                            ).forEach { (label, url, tag) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF1F1604),
                                    border = BorderStroke(1.dp, orangeDeep),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { openPortal(url) }
                                        .testTag(tag)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = amberGold,
                                        textDecoration = TextDecoration.Underline,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenEmailApp,
                                modifier = Modifier.testTag("open_kangbas_email_for_otp")
                            ) {
                                Icon(Icons.Filled.MarkEmailRead, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Email & OTP")
                            }
                        }
                    }
                }
            }

            // 2. Kolom Input Tambah API Key
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeaderRow(
                            title = "Masukkan API Key (Deteksi Otomatis Pintar)",
                            subtitle = "Tempel 1 atau banyak kunci sekaligus (Kie.ai, Suno, fal.ai, Replicate r8_, Runway key_, ElevenLabs sk_, AI/ML, MusicAPI, PiAPI, Gemini AIza...). Provider & kredit otomatis dicek!"
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "Kie.ai ↗" to "https://kie.ai/api-key",
                                "Suno API ↗" to "https://sunoapi.org",
                                "fal.ai ↗" to "https://fal.ai/dashboard/keys",
                                "Replicate ↗" to "https://replicate.com/account/api-tokens",
                                "AI/ML API ↗" to "https://aimlapi.com/app/keys",
                                "Runway ↗" to "https://dev.runwayml.com",
                                "MusicAPI ↗" to "https://musicapi.ai",
                                "PiAPI ↗" to "https://piapi.ai/workspace",
                                "ElevenLabs ↗" to "https://elevenlabs.io/app/settings/api-keys"
                            ).forEach { (title, url) ->
                                Text(
                                    text = title,
                                    color = Color(0xFFFFB300),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = TextDecoration.Underline,
                                    modifier = Modifier
                                        .clickable { openPortal(url) }
                                        .padding(vertical = 4.dp)
                                )
                            }
                        }

                        Text("Mode Deteksi Provider", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ApiProviderType.entries.forEach { prov ->
                                FilterChip(
                                    selected = selectedProvider == prov,
                                    onClick = { selectedProvider = prov },
                                    label = { Text(prov.label) },
                                    modifier = Modifier.testTag("provider_chip_${prov.id}")
                                )
                            }
                        }

                        OutlinedTextField(
                            value = keyLabelInput,
                            onValueChange = { keyLabelInput = it },
                            label = { Text("Label Kunci (Opsional, mis. Akun Runway #1)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("api_key_label_input")
                        )

                        OutlinedTextField(
                            value = rawKeysInput,
                            onValueChange = { rawKeysInput = it },
                            label = { Text("Kolom API Key (tempel banyak kunci sekaligus)") },
                            placeholder = { Text("Tempel API Key Kie.ai, Suno, fal.ai, Replicate (r8_), Runway (key_), ElevenLabs (sk_), AI/ML, MusicAPI, PiAPI, Gemini...") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("api_key_pool_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                enabled = !isCheckingCredits,
                                onClick = {
                                    val prevCredits = config.totalKnownCredits ?: 0.0
                                    val res = repo.addKeysSmart(rawKeysInput, selectedProvider, keyLabelInput)
                                    val gemNote = if (res.geminiSaved > 0) " + Gemini Key tersimpan." else ""
                                    if (res.added > 0) {
                                        rawKeysInput = ""
                                        keyLabelInput = ""
                                        val dupMsg = if (res.duplicates > 0) " (${res.duplicates} duplikat dilewati)" else ""
                                        creditStatusBanner = "${res.added} kunci baru disimpan$dupMsg.$gemNote Mendeteksi provider & menghitung kredit..."
                                        scope.launch {
                                            isCheckingCredits = true
                                            val summary = repo.checkAllKeyCredits(allowAutoDetect = true)
                                            val newTotal = repo.config.value.totalKnownCredits
                                            val deltaText = if (newTotal != null && newTotal > prevCredits) {
                                                " (+${StudioIntegrationRepository.formatCredits(newTotal - prevCredits)} kredit bertambah)"
                                            } else ""
                                            creditStatusBanner = "$summary$deltaText$gemNote"
                                            Toast.makeText(context, creditStatusBanner, Toast.LENGTH_SHORT).show()
                                            isCheckingCredits = false
                                        }
                                    } else if (res.geminiSaved > 0) {
                                        rawKeysInput = ""
                                        creditStatusBanner = "Gemini API Key (AIza...) terdeteksi otomatis & disimpan."
                                        Toast.makeText(context, creditStatusBanner, Toast.LENGTH_SHORT).show()
                                    } else {
                                        val msg = if (res.duplicates > 0) "Semua kunci tersebut sudah ada di daftar."
                                        else "Masukkan minimal 1 API Key yang valid terlebih dahulu."
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("save_api_keys_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Deteksi & Simpan")
                            }

                            OutlinedButton(
                                enabled = !isCheckingCredits && config.keys.isNotEmpty(),
                                onClick = {
                                    scope.launch {
                                        isCheckingCredits = true
                                        creditStatusBanner = repo.checkAllKeyCredits()
                                        isCheckingCredits = false
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("check_all_credits_button")
                            ) {
                                if (isCheckingCredits) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cek Saldo")
                            }
                        }

                        if (!creditStatusBanner.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = creditStatusBanner!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Daftar Kunci Tersimpan
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Daftar Kunci Tersimpan (${config.keys.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                            IconButton(
                                onClick = { revealKeys = !revealKeys },
                                modifier = Modifier.testTag("toggle_reveal_keys_button")
                            ) {
                                Icon(
                                    imageVector = if (revealKeys) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (revealKeys) "Sembunyikan kunci" else "Tampilkan kunci"
                                )
                            }
                        }

                        if (config.keys.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TextButton(
                                    onClick = {
                                        val allText = config.keys.joinToString("\n") { "[${it.provider.label}] ${it.key}" }
                                        StudioShareUtils.copyText(context, "Semua API Key", allText)
                                    },
                                    modifier = Modifier.testTag("copy_all_keys_button")
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Salin Semua")
                                }
                                TextButton(
                                    onClick = {
                                        val removed = repo.clearFailedOrEmptyKeys()
                                        Toast.makeText(
                                            context,
                                            if (removed > 0) "$removed kunci error/habis dihapus." else "Tidak ada kunci habis/error.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                ) {
                                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Hapus Habis/Error")
                                }
                                TextButton(
                                    onClick = {
                                        repo.clearAllKeys()
                                        creditStatusBanner = "Semua kunci dihapus."
                                    },
                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Hapus Semua")
                                }
                            }
                        } else {
                            Text(
                                text = "Belum ada API Key tersimpan. Tempel API Key Kie.ai atau Suno di atas agar semua studio AI siap dipakai.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(config.keys, key = { it.key }) { item ->
                StoredKeyRowCard(
                    item = item,
                    revealed = revealKeys,
                    onCheckSingle = {
                        scope.launch {
                            isCheckingCredits = true
                            val res = repo.checkSingleKeyCredit(item.key)
                            isCheckingCredits = false
                            res?.let { creditStatusBanner = it.statusNote }
                        }
                    },
                    onCopy = { StudioShareUtils.copyText(context, "API Key", item.key) },
                    onDelete = { repo.removeKey(item.key) }
                )
            }

            // 4. Pengaturan Endpoint Provider, Cloudflare Domain & Gemini Key
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeaderRow(
                            title = "Pengaturan Endpoint, Domain & Profil Studio",
                            subtitle = "Atur Base URL Kie.ai/Suno, Worker Email & Kunci Gemini Teks Otomatis"
                        )

                        Text("Mode Rolling Provider Musik", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "auto" to "Otomatis",
                                "kie_ai" to "Prioritas Kie.ai",
                                "suno_api" to "Prioritas Suno"
                            ).forEach { (modeId, title) ->
                                FilterChip(
                                    selected = providerMode == modeId,
                                    onClick = { providerMode = modeId },
                                    label = { Text(title) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = kieBaseUrl,
                            onValueChange = { kieBaseUrl = it },
                            label = { Text("Base URL Kie.ai") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = sunoBaseUrl,
                            onValueChange = { sunoBaseUrl = it },
                            label = { Text("Base URL Suno API") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        TextButton(
                            onClick = { showExtraEndpoints = !showExtraEndpoints }
                        ) {
                            Text(
                                text = if (showExtraEndpoints) {
                                    "▲ Sembunyikan Base URL Provider Lainnya (7 Provider)"
                                } else {
                                    "▼ Atur Base URL 7 Provider Lainnya (fal.ai, Replicate, AI/ML, Runway, MusicAPI, PiAPI, ElevenLabs)"
                                }
                            )
                        }
                        if (showExtraEndpoints) {
                            ApiProviderType.concreteProviders
                                .filter { it != ApiProviderType.KIE_AI && it != ApiProviderType.SUNO_API }
                                .forEach { prov ->
                                    val currentVal = providerBaseUrls[prov.id] ?: prov.defaultBaseUrl
                                    OutlinedTextField(
                                        value = currentVal,
                                        onValueChange = { newVal ->
                                            providerBaseUrls = providerBaseUrls.toMutableMap().apply {
                                                put(prov.id, newVal)
                                            }
                                        },
                                        label = { Text("Base URL ${prov.label}") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                        }

                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Domain Cloudflare Pribadi (Kangbas Email & Deploy Web)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Catatan: Token Cloudflare khusus untuk deploy web & Worker Email (bukan untuk membuat video atau musik AI).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = cfDomain,
                            onValueChange = { cfDomain = it },
                            label = { Text("Domain Email") },
                            placeholder = { Text("kangbas.my.id") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = cfWorkerUrl,
                            onValueChange = { cfWorkerUrl = it },
                            label = { Text("URL Cloudflare Worker") },
                            placeholder = { Text("https://kilatmail.kangbas9411.workers.dev") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = cfApiToken,
                            onValueChange = { cfApiToken = it },
                            label = { Text("API Token Cloudflare Worker (Opsional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Profil Galeri & Gemini API",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Buat Gemini API Key ↗",
                                color = Color(0xFFFFB300),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier
                                    .clickable { openPortal("https://aistudio.google.com/apikey") }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                    .testTag("gemini_create_key_link")
                            )
                        }
                        OutlinedTextField(
                            value = activeProfileEmail,
                            onValueChange = { activeProfileEmail = it },
                            label = { Text("Email Profil Galeri Video (Opsional)") },
                            placeholder = { Text("nama@gmail.com") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = geminiCaptionKey,
                            onValueChange = { geminiCaptionKey = it },
                            label = { Text("Gemini API Key (Opsional untuk Gemini AI)") },
                            placeholder = { Text("AIza...") },
                            singleLine = true,
                            visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                                    Icon(
                                        imageVector = if (showGeminiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Tampilkan/Sembunyikan Gemini Key"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "OpenAI / ChatGPT API Key (Opsional)",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Buat OpenAI Key ↗",
                                color = Color(0xFFFFB300),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier
                                    .clickable { openPortal("https://platform.openai.com/api-keys") }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                    .testTag("openai_create_key_link")
                            )
                        }
                        OutlinedTextField(
                            value = openAiApiKey,
                            onValueChange = { openAiApiKey = it },
                            label = { Text("OpenAI Key (jika kosong, ChatGPT otomatis pakai kredit Kie.ai)") },
                            placeholder = { Text("sk-... atau sk-proj-...") },
                            singleLine = true,
                            visualTransformation = if (showOpenAiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showOpenAiKey = !showOpenAiKey }) {
                                    Icon(
                                        imageVector = if (showOpenAiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Tampilkan/Sembunyikan OpenAI Key"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (!workerStatusBanner.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = workerStatusBanner!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                enabled = !isTestingWorker,
                                onClick = {
                                    repo.updateSettings(
                                        providerMode = providerMode,
                                        kieBaseUrl = kieBaseUrl,
                                        sunoBaseUrl = sunoBaseUrl,
                                        cfDomain = cfDomain,
                                        cfWorkerUrl = cfWorkerUrl,
                                        cfApiToken = cfApiToken,
                                        activeProfileEmail = activeProfileEmail,
                                        geminiCaptionKey = geminiCaptionKey,
                                        openAiApiKey = openAiApiKey,
                                        providerBaseUrls = providerBaseUrls
                                    )
                                    scope.launch {
                                        isTestingWorker = true
                                        val (_, msg) = repo.testCloudflareWorker()
                                        workerStatusBanner = msg
                                        isTestingWorker = false
                                    }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                if (isTestingWorker) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Filled.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tes Worker")
                            }

                            Button(
                                onClick = {
                                    repo.updateSettings(
                                        providerMode = providerMode,
                                        kieBaseUrl = kieBaseUrl,
                                        sunoBaseUrl = sunoBaseUrl,
                                        cfDomain = cfDomain,
                                        cfWorkerUrl = cfWorkerUrl,
                                        cfApiToken = cfApiToken,
                                        activeProfileEmail = activeProfileEmail,
                                        geminiCaptionKey = geminiCaptionKey,
                                        openAiApiKey = openAiApiKey,
                                        providerBaseUrls = providerBaseUrls
                                    )
                                    Toast.makeText(
                                        context,
                                        "Semua pengaturan kunci disimpan & disinkronkan.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("save_integration_settings_button")
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Simpan Pengaturan")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoredKeyRowCard(
    item: StoredApiKey,
    revealed: Boolean,
    onCheckSingle: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    val displayKey = if (revealed || item.key.length <= 10) {
        item.key
    } else {
        "${item.key.take(6)}••••••${item.key.takeLast(4)}"
    }
    val statusColor = if (item.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium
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
                    .clip(MaterialTheme.shapes.small)
                    .background(statusColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.VpnKey,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = item.provider.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (item.label.isNotBlank()) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = displayKey,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.statusNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    maxLines = 2
                )
            }
            IconButton(onClick = onCheckSingle) {
                Icon(Icons.Filled.Refresh, contentDescription = "Cek saldo kunci ini", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Salin kunci", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Hapus kunci",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
