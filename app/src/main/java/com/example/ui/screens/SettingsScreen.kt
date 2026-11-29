package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.example.ui.components.StudioShareUtils
import com.example.util.HtmlExportTarget
import com.example.util.StudioApkExporter
import com.example.util.StudioHtmlExporter
import com.example.ui.theme.SettingsActiveRed
import com.example.ui.theme.SettingsBadgeBg
import com.example.ui.theme.SettingsBadgeBorder
import com.example.ui.theme.SettingsButtonBottom
import com.example.ui.theme.SettingsButtonTop
import com.example.ui.theme.SettingsCardBottom
import com.example.ui.theme.SettingsCardTop
import com.example.ui.theme.SettingsChipActiveBg
import com.example.ui.theme.SettingsChipInactiveText
import com.example.ui.theme.SettingsDangerPink
import com.example.ui.theme.SettingsGold
import com.example.ui.theme.SettingsGoldBg
import com.example.ui.theme.SettingsGoldBorder
import com.example.ui.theme.SettingsIconBtnBg
import com.example.ui.theme.SettingsInputBg
import com.example.ui.theme.SettingsLine
import com.example.ui.theme.SettingsRowBg
import com.example.ui.theme.SettingsSuccessGreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onOpenAdvancedIntegrations: () -> Unit,
    onOpenWebPortal: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember(context) { StudioIntegrationRepository.getInstance(context) }
    val config by repo.config.collectAsStateWithLifecycle()

    val openProviderPortal: (String) -> Unit = { url ->
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(context, "Tidak dapat membuka tautan: $url", Toast.LENGTH_SHORT).show()
        }
    }

    var emailInput by remember(config.activeProfileEmail) { mutableStateOf(config.activeProfileEmail) }
    var selectedProvider by remember { mutableStateOf(ApiProviderType.AUTO) }
    var rawKeysInput by remember { mutableStateOf("") }
    var revealAllKeys by remember { mutableStateOf(false) }
    var isCheckingCredits by remember { mutableStateOf(false) }
    var keyStatusNote by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (config.keys.isNotEmpty()) {
            repo.refreshCreditsIfStale(maxAgeMs = 15_000L)
        }
    }

    var geminiInput by remember(config.geminiCaptionKey) { mutableStateOf(config.geminiCaptionKey) }
    var revealGemini by remember { mutableStateOf(false) }

    var isExportingHtml by remember { mutableStateOf(false) }
    var htmlExportStatus by remember { mutableStateOf<String?>(null) }

    var cfDeployToken by remember(config.cfApiToken) { mutableStateOf(config.cfApiToken) }
    var cfDeployAccountId by remember(config.cfAccountId) { mutableStateOf(config.cfAccountId) }
    var cfDeployScriptName by remember(config.cfDeployScriptName) { mutableStateOf(config.cfDeployScriptName) }
    var revealCfDeployToken by remember { mutableStateOf(false) }
    var showDirectCloudflareForm by remember { mutableStateOf(true) }
    var isDeployingCloudflare by remember { mutableStateOf(false) }
    var cfDeployStatus by remember { mutableStateOf<String?>(null) }

    val apkInfo = remember(context) { StudioApkExporter.getInstalledApkInfo(context) }
    var isExportingApk by remember { mutableStateOf(false) }
    var apkExportStatus by remember { mutableStateOf<String?>(null) }

    val createHtmlDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri == null) {
            isExportingHtml = false
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isExportingHtml = true
            htmlExportStatus = "Menyiapkan 1 file index.html (semua fitur digabung)..."
            try {
                val bytesWritten = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    StudioHtmlExporter.exportToUri(context, uri, HtmlExportTarget.ALL_STUDIO)
                }
                val kbText = String.format(java.util.Locale.US, "%.1f KB", bytesWritten / 1024.0)
                val msg = "✓ 1 file index.html ($kbText) berhasil diunduh — semua modul sudah di dalamnya!"
                htmlExportStatus = msg
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                val err = "Gagal mengunduh HTML: ${e.localizedMessage ?: "Kesalahan tidak diketahui"}"
                htmlExportStatus = err
                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
            } finally {
                isExportingHtml = false
            }
        }
    }

    val createWorkerJsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/javascript")
    ) { uri ->
        if (uri == null) {
            isExportingHtml = false
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isExportingHtml = true
            htmlExportStatus = "Menyiapkan kangbas-worker.js..."
            try {
                val bytesWritten = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    StudioHtmlExporter.exportToUri(context, uri, HtmlExportTarget.CLOUDFLARE_WORKER)
                }
                val kbText = String.format(java.util.Locale.US, "%.1f KB", bytesWritten / 1024.0)
                val msg = "✓ kangbas-worker.js ($kbText) berhasil diunduh!"
                htmlExportStatus = msg
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                val err = "Gagal mengunduh worker.js: ${e.localizedMessage ?: "Kesalahan tidak diketahui"}"
                htmlExportStatus = err
                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
            } finally {
                isExportingHtml = false
            }
        }
    }

    val createApkDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        if (uri == null) {
            isExportingApk = false
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isExportingApk = true
            apkExportStatus = "Menyalin paket APK aplikasi..."
            try {
                val res = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    StudioApkExporter.exportToUri(context, uri)
                }
                val sizeLabel = StudioApkExporter.formatFileSize(res.bytesWritten)
                val splitNote = if (res.hasSplitApks) " (base APK)" else ""
                val msg = "✓ ${res.fileName} ($sizeLabel$splitNote) berhasil diunduh!"
                apkExportStatus = msg
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                val err = "Gagal mengunduh APK: ${e.localizedMessage ?: "Kesalahan tidak diketahui"}"
                apkExportStatus = err
                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
            } finally {
                isExportingApk = false
            }
        }
    }

    BackHandler(onBack = onBack)

    val refreshAllCreditsAction: () -> Unit = {
        if (!isCheckingCredits) {
            scope.launch {
                isCheckingCredits = true
                keyStatusNote = "Mengecek sisa kredit semua API key..."
                keyStatusNote = repo.checkAllKeyCredits()
                isCheckingCredits = false
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KangbasTopBar(
                title = "Pengaturan",
                onBack = onBack,
                onCreditClick = refreshAllCreditsAction,
                actions = {
                    IconButton(
                        onClick = refreshAllCreditsAction,
                        enabled = !isCheckingCredits,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_topbar_refresh_credit")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Perbarui saldo kredit",
                            tint = Color.White
                        )
                    }
                }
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
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                // CARD 1: MEMORI AKUN & RIWAYAT EMAIL
                item {
                    SettingsDarkCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Memori Akun & Riwayat Email",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = SettingsBadgeBg,
                                shape = RoundedCornerShape(99.dp),
                                border = BorderStroke(1.dp, SettingsBadgeBorder),
                                modifier = Modifier.testTag("settings_active_email_badge")
                            ) {
                                Text(
                                    text = config.activeProfileEmail.ifBlank { "default" },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Riwayat tiap email tersimpan aman di memori aplikasi. Keluar/ganti ke email lain lalu kembali lagi, riwayat sebelumnya tidak berubah atau hilang.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SettingsChipInactiveText,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Email Profil Aktif (Gmail / Email lain)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsInputField(
                                value = emailInput,
                                onValueChange = { emailInput = it },
                                placeholder = "contoh: nama@gmail.com",
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_email_input")
                            )
                            SettingsRedGradientButton(
                                text = "Masuk / Pakai",
                                onClick = {
                                    val switched = repo.switchProfileEmail(emailInput)
                                    emailInput = switched
                                    val msg = if (switched.isBlank()) {
                                        "Berpindah ke profil Tamu (Default)."
                                    } else {
                                        "Profil aktif: $switched"
                                    }
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.testTag("settings_switch_email_button")
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            val isGuestActive = config.activeProfileEmail.isBlank()
                            SettingsProfileChip(
                                label = "👤 Tamu (Default)",
                                active = isGuestActive,
                                onClick = {
                                    emailInput = ""
                                    repo.switchProfileEmail("")
                                    Toast.makeText(context, "Profil aktif: Tamu (Default)", Toast.LENGTH_SHORT).show()
                                },
                                testTag = "settings_chip_guest"
                            )
                            config.savedProfileEmails.forEach { savedEmail ->
                                val active = config.activeProfileEmail.equals(savedEmail, ignoreCase = true)
                                SettingsProfileChip(
                                    label = "📧 $savedEmail",
                                    active = active,
                                    onClick = {
                                        emailInput = savedEmail
                                        repo.switchProfileEmail(savedEmail)
                                        Toast.makeText(context, "Profil aktif: $savedEmail", Toast.LENGTH_SHORT).show()
                                    },
                                    testTag = "settings_chip_email_${savedEmail.hashCode()}"
                                )
                            }
                        }
                    }
                }

                // CARD 2: PENGATURAN API KEY & KOLOM TOTAL KREDIT
                item {
                    val providerChips = ApiProviderType.entries.map { it to it.label }
                    val totalAllCredits = config.totalKnownCredits
                    val providerBreakdown = config.providerCreditSummaries()

                    SettingsDarkCard {
                        Text(
                            text = "Pengaturan Kunci (API Key)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // Kolom Kredit Gabungan (Jumlah dari semua API Key)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SettingsGoldBg)
                                .border(1.dp, SettingsGoldBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("settings_total_credit_column")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Kolom Kredit (Total Semua API Key)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = if (isCheckingCredits) {
                                                "↻ Mengambil kredit otomatis dari semua key..."
                                            } else {
                                                "${config.activeKeyCount} dari ${config.keys.size} kunci aktif · auto-sync"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SettingsChipInactiveText,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = SettingsRowBg,
                                        border = BorderStroke(1.2.dp, SettingsGold)
                                    ) {
                                        Text(
                                            text = totalAllCredits?.let {
                                                "${StudioIntegrationRepository.formatCredits(it)} Kredit"
                                            } ?: if (config.keys.isEmpty()) "0 Kredit" else "Cek (${config.activeKeyCount})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = SettingsGold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                if (providerBreakdown.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        providerBreakdown.forEach { (prov, count, sum) ->
                                            val labelText = sum?.let {
                                                "${prov.label}: ${StudioIntegrationRepository.formatCredits(it)}"
                                            } ?: "${prov.label}: $count aktif"
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = SettingsRowBg,
                                                border = BorderStroke(1.dp, SettingsLine)
                                            ) {
                                                Text(
                                                    text = labelText,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (sum != null && sum > 0.0) SettingsSuccessGreen else SettingsGold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Ketuk teks kuning/oranye untuk membuat kunci baru, lalu tempel banyak kunci sekaligus di bawah:",
                            style = MaterialTheme.typography.bodySmall,
                            color = SettingsChipInactiveText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "Kie.ai ↗" to "https://kie.ai/api-key",
                                "Suno API ↗" to "https://sunoapi.org",
                                "fal.ai ↗" to "https://fal.ai/dashboard/keys",
                                "Replicate ↗" to "https://replicate.com/account/api-tokens",
                                "AI/ML API ↗" to "https://aimlapi.com/app/keys",
                                "Runway API ↗" to "https://dev.runwayml.com",
                                "MusicAPI.ai ↗" to "https://musicapi.ai",
                                "PiAPI ↗" to "https://piapi.ai/workspace",
                                "ElevenLabs ↗" to "https://elevenlabs.io/app/settings/api-keys",
                                "Gemini API ↗" to "https://aistudio.google.com/apikey",
                                "OpenAI / ChatGPT ↗" to "https://platform.openai.com/api-keys",
                                "YouTube Data API ↗" to "https://console.cloud.google.com/apis/credentials",
                                "Cloudflare Token (Web/Email) ↗" to "https://dash.cloudflare.com/profile/api-tokens"
                            ).forEach { (label, url) ->
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFFB300),
                                    textDecoration = TextDecoration.Underline,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { openProviderPortal(url) }
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            providerChips.forEach { (provider, label) ->
                                val isSelected = selectedProvider == provider
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = if (isSelected) SettingsChipActiveBg else SettingsRowBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) SettingsGold.copy(alpha = 0.85f) else SettingsLine
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable { selectedProvider = provider }
                                        .testTag("settings_provider_chip_${provider.id}")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) SettingsGold else SettingsChipInactiveText,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        SettingsInputField(
                            value = rawKeysInput,
                            onValueChange = { rawKeysInput = it },
                            placeholder = "Tempel banyak API Key sekaligus di sini...",
                            singleLine = false,
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_api_key_input")
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        SettingsRedGradientButton(
                            text = if (isCheckingCredits) "↻ Mendeteksi & Menghitung Kredit..." else "+ Deteksi, Tambah & Simpan",
                            fullWidth = true,
                            onClick = {
                                if (isCheckingCredits) return@SettingsRedGradientButton
                                val prevCredits = config.totalKnownCredits ?: 0.0
                                val res = repo.addKeysSmart(
                                    rawKeysInput = rawKeysInput,
                                    provider = selectedProvider,
                                    optionalLabel = ""
                                )
                                val gemNote = if (res.geminiSaved > 0) " • Gemini Key tersimpan" else ""
                                when {
                                    res.added > 0 -> {
                                        rawKeysInput = ""
                                        val dupMsg = if (res.duplicates > 0) " (${res.duplicates} duplikat dilewati)" else ""
                                        keyStatusNote = "${res.added} kunci ditambahkan$dupMsg$gemNote. Mendeteksi provider & mengecek saldo..."
                                        scope.launch {
                                            isCheckingCredits = true
                                            val summary = repo.checkAllKeyCredits(allowAutoDetect = true)
                                            val newTotal = repo.config.value.totalKnownCredits
                                            val deltaText = if (newTotal != null && newTotal > prevCredits) {
                                                " (+${StudioIntegrationRepository.formatCredits(newTotal - prevCredits)} kredit bertambah)"
                                            } else ""
                                            keyStatusNote = "$summary$deltaText$gemNote"
                                            isCheckingCredits = false
                                        }
                                    }
                                    res.geminiSaved > 0 -> {
                                        rawKeysInput = ""
                                        keyStatusNote = "Gemini API Key (AIza... / AQ....) terdeteksi otomatis & disimpan."
                                    }
                                    res.duplicates > 0 -> {
                                        keyStatusNote = "Semua kunci (${res.duplicates}) sudah tersimpan sebelumnya."
                                    }
                                    else -> {
                                        keyStatusNote = "Tempel minimal satu API key yang valid terlebih dahulu."
                                    }
                                }
                            },
                            modifier = Modifier.testTag("settings_save_key_button")
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Daftar kunci tersimpan",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (revealAllKeys) "Sembunyikan" else "Tampilkan",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SettingsGold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { revealAllKeys = !revealAllKeys }
                                        .padding(horizontal = 4.dp, vertical = 6.dp)
                                        .testTag("settings_toggle_keys_visibility")
                                )
                                Text(
                                    text = if (isCheckingCredits) "↻ Mengecek..." else "↻ Cek saldo",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCheckingCredits) SettingsChipInactiveText else SettingsGold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(enabled = !isCheckingCredits) { refreshAllCreditsAction() }
                                        .padding(horizontal = 4.dp, vertical = 6.dp)
                                        .testTag("settings_check_balance_button")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        if (config.keys.isNotEmpty()) {
                                            StudioShareUtils.copyText(
                                                context = context,
                                                label = "Semua API Key",
                                                text = config.keys.joinToString("\n") { it.key }
                                            )
                                        }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                                    .testTag("settings_copy_all_keys_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    tint = SettingsGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Salin semua",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SettingsGold
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = "Hapus semua",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SettingsDangerPink,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        if (config.keys.isNotEmpty()) {
                                            repo.clearAllKeys()
                                            keyStatusNote = "Semua API key telah dihapus."
                                        }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 6.dp)
                                    .testTag("settings_delete_all_keys_button")
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = "${config.keys.size} kunci",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = SettingsChipInactiveText
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        if (config.keys.isEmpty()) {
                            Text(
                                text = "Belum ada kunci tersimpan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SettingsChipInactiveText,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                config.keys.forEachIndexed { idx, item ->
                                    SettingsKeyListRow(
                                        index = idx + 1,
                                        item = item,
                                        revealed = revealAllKeys,
                                        onCopy = {
                                            StudioShareUtils.copyText(context, "API Key #${idx + 1}", item.key)
                                        },
                                        onDelete = {
                                            repo.removeKey(item.key)
                                            keyStatusNote = "Kunci #${idx + 1} dihapus."
                                        }
                                    )
                                }
                            }
                        }

                        if (!keyStatusNote.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = keyStatusNote!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = SettingsSuccessGreen,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = SettingsChipInactiveText,
                                modifier = Modifier
                                    .size(15.dp)
                                    .padding(top = 2.dp)
                            )
                            Text(
                                text = "Kunci yang kreditnya habis atau error otomatis dipindah ke bawah dan dilewati saat generate. Mendukung deteksi & cek kredit otomatis untuk Kie.ai, SunoAPI, fal.ai, Replicate, AI/ML API, Runway, MusicAPI.ai, PiAPI & ElevenLabs. Token Cloudflare khusus untuk deploy web/email (bukan untuk video atau musik).",
                                style = MaterialTheme.typography.bodySmall,
                                color = SettingsChipInactiveText,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                // CARD 3: PENGATURAN AI TEKS OTOMATIS (CLOUDFLARE / GEMINI)
                item {
                    SettingsDarkCard {
                        Text(
                            text = "Pengaturan AI Teks Otomatis (Cloudflare / Gemini)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (config.geminiCaptionKey.isNotBlank()) {
                                "Kunci Gemini aktif dan tersinkron ke seluruh alat studio & Text to Video."
                            } else {
                                "Terhubung ke Env/Cloudflare Worker (${config.cfDomain}) atau isi kunci Gemini lokal opsional."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (config.geminiCaptionKey.isNotBlank()) SettingsSuccessGreen else SettingsChipInactiveText
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Gemini API Key (Opsional)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Buat Gemini API Key ↗",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFFB300),
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier
                                    .clickable { openProviderPortal("https://aistudio.google.com/apikey") }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))

                        SettingsInputField(
                            value = geminiInput,
                            onValueChange = { geminiInput = it },
                            placeholder = "AIza... atau AQ.... (tersimpan lokal di perangkat Anda)",
                            singleLine = true,
                            visualTransformation = if (revealGemini) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { revealGemini = !revealGemini }) {
                                    Icon(
                                        imageVector = if (revealGemini) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = if (revealGemini) "Sembunyikan kunci" else "Tampilkan kunci",
                                        tint = SettingsChipInactiveText
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_gemini_key_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SettingsRedGradientButton(
                                text = "Simpan Kunci Gemini",
                                onClick = {
                                    repo.updateGeminiCaptionKey(geminiInput)
                                    Toast.makeText(context, "Kunci Gemini disimpan ke memori global.", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_save_gemini_button")
                            )
                            OutlinedButton(
                                onClick = {
                                    geminiInput = ""
                                    repo.updateGeminiCaptionKey("")
                                    Toast.makeText(context, "Kunci Gemini dihapus.", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(11.dp),
                                border = BorderStroke(1.dp, SettingsLine),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = SettingsIconBtnBg,
                                    contentColor = SettingsDangerPink
                                ),
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("settings_clear_gemini_button")
                            ) {
                                Text(
                                    text = "Hapus",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                // LINK TO ADVANCED INTEGRATION SETTINGS (Base URL & Cloudflare Worker)
                item {
                    OutlinedButton(
                        onClick = onOpenAdvancedIntegrations,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SettingsLine),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = SettingsCardBottom,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_open_advanced_integrations")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = null,
                            tint = SettingsActiveRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Pengaturan Lanjutan (Base URL & Cloudflare Worker)",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = SettingsGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // CARD 4: APLIKASI WEB KANGBAS.MY.ID (CLOUDFLARE)
                item {
                    SettingsDarkCard {
                        Text(
                            text = "☁️ Aplikasi Web kangbas.my.id (Cloudflare)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Cukup 1 file index.html saja yang mencakup semua alat (Video, Musik, Ngaji, Sniper YT, Email, SEO, Planner, QRIS & Pengaturan), atau deploy langsung ke Cloudflare tanpa upload file.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SettingsChipInactiveText,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        SettingsRedGradientButton(
                            text = "🌐 Pratinjau & Buka Web kangbas.my.id",
                            fullWidth = true,
                            onClick = onOpenWebPortal,
                            modifier = Modifier.testTag("settings_preview_web_portal_button")
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SettingsRowBg)
                                .border(1.dp, SettingsSuccessGreen.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showDirectCloudflareForm = !showDirectCloudflareForm },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "🚀 Deploy Langsung ke Cloudflare (Tanpa ZIP)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SettingsSuccessGreen,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (showDirectCloudflareForm) "▲" else "▼",
                                        color = SettingsGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (showDirectCloudflareForm) {
                                    Text(
                                        text = "Token Cloudflare dipakai untuk deploy web kangbas.my.id & Worker Email (bukan untuk video/musik). Buat di dash.cloudflare.com/profile/api-tokens → pilih template 'Edit Cloudflare Workers' → tempel di bawah.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SettingsChipInactiveText,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp
                                    )

                                    SettingsInputField(
                                        value = cfDeployToken,
                                        onValueChange = { cfDeployToken = it },
                                        placeholder = "API Token Cloudflare (Edit Workers)",
                                        visualTransformation = if (revealCfDeployToken) VisualTransformation.None else PasswordVisualTransformation(),
                                        trailingIcon = {
                                            IconButton(onClick = { revealCfDeployToken = !revealCfDeployToken }) {
                                                Icon(
                                                    imageVector = if (revealCfDeployToken) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                    contentDescription = "Tampilkan Token Cloudflare",
                                                    tint = SettingsChipInactiveText
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_cf_deploy_token_input")
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SettingsInputField(
                                            value = cfDeployScriptName,
                                            onValueChange = { cfDeployScriptName = it },
                                            placeholder = "Nama Worker (kangbas-studio)",
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("settings_cf_deploy_script_input")
                                        )
                                        SettingsInputField(
                                            value = cfDeployAccountId,
                                            onValueChange = { cfDeployAccountId = it },
                                            placeholder = "Account ID (opsional)",
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("settings_cf_deploy_account_input")
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            if (!isDeployingCloudflare && !isExportingHtml) {
                                                scope.launch {
                                                    isDeployingCloudflare = true
                                                    cfDeployStatus = "Mengunggah Kangbas Studio langsung ke Cloudflare..."
                                                    val scriptJs = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                        StudioHtmlExporter.buildCloudflareWorkerScript(context)
                                                    }
                                                    val res = repo.deployStudioToCloudflareWorker(
                                                        apiTokenInput = cfDeployToken,
                                                        accountIdInput = cfDeployAccountId,
                                                        scriptNameInput = cfDeployScriptName,
                                                        workerScriptJs = scriptJs
                                                    )
                                                    cfDeployStatus = res.getOrElse {
                                                        "Gagal: ${it.localizedMessage ?: "Kesalahan tidak diketahui"}"
                                                    }
                                                    isDeployingCloudflare = false
                                                }
                                            }
                                        },
                                        enabled = !isDeployingCloudflare && cfDeployToken.isNotBlank(),
                                        shape = RoundedCornerShape(11.dp),
                                        border = BorderStroke(1.dp, SettingsSuccessGreen),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = SettingsChipActiveBg,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("settings_cf_direct_deploy_button")
                                    ) {
                                        Text(
                                            text = if (isDeployingCloudflare) {
                                                "⏳ Mengirim langsung ke Cloudflare..."
                                            } else {
                                                "🚀 Deploy Langsung ke Cloudflare (Tanpa Upload File)"
                                            },
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (!cfDeployStatus.isNullOrBlank()) {
                                        Text(
                                            text = cfDeployStatus!!,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (cfDeployStatus!!.startsWith("Gagal")) SettingsDangerPink else SettingsSuccessGreen,
                                            fontWeight = FontWeight.Medium,
                                            lineHeight = 17.sp
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                if (!isExportingHtml && !isDeployingCloudflare) {
                                    createHtmlDocumentLauncher.launch(HtmlExportTarget.ALL_STUDIO.suggestedFileName)
                                }
                            },
                            enabled = !isExportingHtml && !isDeployingCloudflare,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SettingsSuccessGreen.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = SettingsChipActiveBg,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_download_full_html_button")
                        ) {
                            Text(
                                text = if (isExportingHtml) {
                                    "⏳ Menyiapkan 1 File index.html..."
                                } else {
                                    "⬇️ Unduh 1 File index.html (Semua Fitur Jadi Satu)"
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (!isExportingHtml && !isDeployingCloudflare) {
                                    createWorkerJsLauncher.launch(HtmlExportTarget.CLOUDFLARE_WORKER.suggestedFileName)
                                }
                            },
                            enabled = !isExportingHtml && !isDeployingCloudflare,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SettingsLine),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = SettingsRowBg,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_download_worker_js_button")
                        ) {
                            Text(
                                text = "⚡ Unduh kangbas-worker.js (Alternatif Cloudflare Workers)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(SettingsRowBg)
                                .border(1.dp, SettingsLine, RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "Cara pasang 1 file index.html ke kangbas.my.id lewat GitHub (tanpa ZIP):\n" +
                                    "1. Tekan 'Unduh 1 File index.html' di atas (hanya 1 file ini saja).\n" +
                                    "2. Buat repo baru di github.com lalu upload 1 file index.html tersebut.\n" +
                                    "3. Di dash.cloudflare.com → Workers & Pages → Create → 'Looking to deploy Pages? Get started' → Import an existing Git repository → pilih repo → Deploy.\n" +
                                    "4. Setelah aktif, masuk ke Custom domains → tambahkan kangbas.my.id.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SettingsChipInactiveText,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )
                        }

                        if (!htmlExportStatus.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = htmlExportStatus!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (htmlExportStatus!!.startsWith("Gagal")) SettingsDangerPink else SettingsSuccessGreen,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(thickness = 1.dp, color = SettingsLine)
                        Spacer(modifier = Modifier.height(14.dp))

                        val apkName = apkInfo?.fileName ?: "Kangbas_Studio.apk"
                        val apkSizeText = apkInfo?.let { StudioApkExporter.formatFileSize(it.sizeBytes) }
                        Text(
                            text = "📱 Unduh File APK Aplikasi ($apkName)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = if (apkSizeText != null) {
                                "Ekspor salinan file instalasi Android ($apkName • $apkSizeText) langsung dari perangkat ini untuk cadangan atau instal ulang."
                            } else {
                                "Ekspor salinan file instalasi Android ($apkName) langsung dari perangkat ini."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SettingsChipInactiveText,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!isExportingApk) {
                                        createApkDocumentLauncher.launch(apkName)
                                    }
                                },
                                enabled = !isExportingApk && apkInfo != null,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SettingsSuccessGreen.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = SettingsChipActiveBg,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_download_apk_button")
                            ) {
                                Text(
                                    text = if (isExportingApk) "⏳ Menyalin APK..." else "⬇️ Unduh APK",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    if (!isExportingApk) {
                                        scope.launch {
                                            isExportingApk = true
                                            apkExportStatus = "Menyiapkan APK untuk dibagikan..."
                                            try {
                                                val (shareIntent, res) = kotlinx.coroutines.withContext(
                                                    kotlinx.coroutines.Dispatchers.IO
                                                ) {
                                                    StudioApkExporter.prepareShareIntent(context)
                                                }
                                                val sizeLabel = StudioApkExporter.formatFileSize(res.bytesWritten)
                                                apkExportStatus = "✓ Siap membagikan ${res.fileName} ($sizeLabel)"
                                                context.startActivity(shareIntent)
                                            } catch (e: Exception) {
                                                val err = "Gagal membagikan APK: ${e.localizedMessage ?: "Kesalahan tidak diketahui"}"
                                                apkExportStatus = err
                                                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                            } finally {
                                                isExportingApk = false
                                            }
                                        }
                                    }
                                },
                                enabled = !isExportingApk && apkInfo != null,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SettingsLine),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = SettingsRowBg,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_share_apk_button")
                            ) {
                                Text(
                                    text = "📤 Bagikan",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }

                        if (!apkExportStatus.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = apkExportStatus!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (apkExportStatus!!.startsWith("Gagal")) SettingsDangerPink else SettingsSuccessGreen,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "Kangbas Studio · Sinkronisasi Global Aktif",
                        style = MaterialTheme.typography.bodySmall,
                        color = SettingsChipInactiveText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsDarkCard(
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(SettingsCardTop, SettingsCardBottom)
                )
            )
            .border(1.dp, SettingsLine, RoundedCornerShape(17.dp))
            .padding(15.dp),
        content = content
    )
}

@Composable
private fun SettingsInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                text = placeholder,
                color = SettingsChipInactiveText.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(11.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SettingsInputBg,
            unfocusedContainerColor = SettingsInputBg,
            focusedBorderColor = SettingsActiveRed,
            unfocusedBorderColor = SettingsLine,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = SettingsActiveRed
        ),
        modifier = modifier
    )
}

@Composable
private fun SettingsRedGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fullWidth: Boolean = false
) {
    val shape = RoundedCornerShape(11.dp)
    Button(
        onClick = onClick,
        shape = shape,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White
        ),
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = 46.dp)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(SettingsButtonTop, SettingsButtonBottom)))
    ) {
        Text(
            text = text,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp,
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun SettingsProfileChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = if (active) SettingsChipActiveBg else SettingsRowBg,
        border = BorderStroke(1.dp, if (active) SettingsActiveRed else SettingsLine),
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = if (active) Color.White else SettingsChipInactiveText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun SettingsKeyListRow(
    index: Int,
    item: StoredApiKey,
    revealed: Boolean,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    val displayKey = if (revealed || item.key.length <= 10) {
        item.key
    } else {
        "${item.key.take(5)}••••${item.key.takeLast(4)}"
    }

    val (balanceText, balanceColor) = when {
        item.isError -> "error" to SettingsDangerPink
        item.lastCredits != null && item.lastCredits > 0.0 ->
            "${StudioIntegrationRepository.formatCredits(item.lastCredits)} kredit" to SettingsSuccessGreen
        item.lastCredits != null -> "0 kredit" to SettingsChipInactiveText
        else -> "belum dicek" to SettingsChipInactiveText
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SettingsRowBg)
            .border(1.dp, SettingsLine, RoundedCornerShape(12.dp))
            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "#$index",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = SettingsChipInactiveText
        )

        Surface(
            shape = RoundedCornerShape(99.dp),
            color = SettingsGoldBg,
            border = BorderStroke(1.dp, SettingsGoldBorder)
        ) {
            Text(
                text = item.provider.videoCode,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = SettingsGold,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }

        Text(
            text = displayKey,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Text(
            text = balanceText,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = balanceColor,
            maxLines = 1
        )

        IconButton(
            onClick = onCopy,
            modifier = Modifier
                .size(40.dp)
                .testTag("settings_copy_key_$index")
        ) {
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = "Salin kunci #$index",
                tint = SettingsChipInactiveText,
                modifier = Modifier.size(16.dp)
            )
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .size(40.dp)
                .testTag("settings_delete_key_$index")
        ) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = "Hapus kunci #$index",
                tint = SettingsDangerPink,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
