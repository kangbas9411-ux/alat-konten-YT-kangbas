package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Message
import android.provider.MediaStore
import android.util.Base64
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.ManageSearch
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.webkit.WebViewAssetLoader
import com.example.data.repository.StudioIntegrationRepository
import com.example.ui.components.KangbasTopBar
import com.example.util.HtmlExportTarget
import com.example.util.StudioHtmlExporter
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.lang.ref.WeakReference
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

private const val ASSET_ORIGIN_HOST = "appassets.androidplatform.net"

enum class StudioWebTool(
    val id: String,
    val label: String,
    val shortLabel: String,
    val category: String,
    val purposeTag: String,
    val subtitle: String,
    val assetPath: String,
    val icon: ImageVector
) {
    TEXT_TO_VIDEO(
        id = "STUDIO_VIDEO",
        label = "Kangbas Text to Video",
        shortLabel = "Text to Video",
        category = "Video & Animasi",
        purposeTag = "Video AI Multi-Provider",
        subtitle = "Buat video AI dari teks atau foto (Kie.ai & SunoAPI)",
        assetPath = "aistudio/index_a169c71e.html",
        icon = Icons.Filled.MovieCreation
    ),
    ANIMASI_STUDIO(
        id = "STUDIO_ANIMASI",
        label = "Animasi Foto & Teks",
        shortLabel = "Animasi Foto",
        category = "Video & Animasi",
        purposeTag = "28 Efek & Teks Otomatis",
        subtitle = "Animasi foto 28 efek, 14 font, musik latar & teks otomatis AI (0 kredit)",
        assetPath = "aistudio/animasi_studio.html",
        icon = Icons.Filled.AutoAwesome
    ),
    MUSIC_PRO(
        id = "STUDIO_MUSIC",
        label = "Studio Musik Pro",
        shortLabel = "Musik Pro",
        category = "Audio & Musik",
        purposeTag = "Musik AI Multi-Provider",
        subtitle = "Generator musik Kie.ai/SunoAPI, cover album & pemutar offline",
        assetPath = "aistudio/index_b65593b1.html",
        icon = Icons.Filled.LibraryMusic
    ),
    KANGBAS_EMAIL(
        id = "STUDIO_EMAIL",
        label = "Kangbas Email",
        shortLabel = "Kangbas Email",
        category = "Email & Akun",
        purposeTag = "Email Sementara & OTP",
        subtitle = "Email @kangbas.my.id, alias Gmail, penangkap OTP & vault key",
        assetPath = "aistudio/index_ae5a2b0f.html",
        icon = Icons.Filled.MarkEmailRead
    ),
    KONTEN_NGAJI(
        id = "STUDIO_NGAJI",
        label = "Konten Ngaji",
        shortLabel = "Konten Ngaji",
        category = "Konten Ngaji",
        purposeTag = "Video Ngaji & Ayat RTL",
        subtitle = "Upload gambar, pilih surat & qori A-F, sambung audio, teks Arab RTL & ekspor video",
        assetPath = "aistudio/konten_ngaji.html",
        icon = Icons.Filled.MenuBook
    ),
    SNIPER_YT(
        id = "STUDIO_SNIPER_YT",
        label = "Sniper YT",
        shortLabel = "Sniper YT",
        category = "Riset YouTube",
        purposeTag = "Riset & Analisis YouTube",
        subtitle = "Riset VPH, anti-typo, bidik kompetitor & transkrip SRT (Jalur Google Mandiri)",
        assetPath = "aistudio/sniper_yt.html",
        icon = Icons.Filled.ManageSearch
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebStudioScreen(
    tool: StudioWebTool,
    onOpenIntegrations: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val integrationRepo = remember(context) { StudioIntegrationRepository.getInstance(context) }
    val integrationConfig by integrationRepo.config.collectAsStateWithLifecycle()
    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var lastSyncedConfig by remember { mutableStateOf(integrationConfig) }

    androidx.compose.runtime.LaunchedEffect(integrationConfig) {
        if (lastSyncedConfig != integrationConfig) {
            lastSyncedConfig = integrationConfig
            webViewRef?.evaluateJavascript(integrationRepo.buildLiveSyncScript(), null)
        }
    }

    val pendingFileCallback = remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    val singleFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val callback = pendingFileCallback.value
        pendingFileCallback.value = null
        callback?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
    }

    val multiFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val callback = pendingFileCallback.value
        pendingFileCallback.value = null
        callback?.onReceiveValue(if (uris.isNotEmpty()) uris.toTypedArray() else null)
    }

    val assetLoader = remember(context) {
        WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
            .build()
    }

    BackHandler {
        val currentWebView = webViewRef
        if (currentWebView != null && currentWebView.canGoBack()) {
            currentWebView.goBack()
        } else {
            onBack()
        }
    }

    DisposableEffect(tool.id) {
        onDispose {
            pendingFileCallback.value?.onReceiveValue(null)
            pendingFileCallback.value = null
            webViewRef?.apply {
                stopLoading()
                onPause()
                destroy()
            }
            webViewRef = null
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            KangbasTopBar(
                title = tool.shortLabel,
                onBack = onBack,
                onCreditClick = onOpenIntegrations,
                actions = {
                    IconButton(
                        onClick = onOpenIntegrations,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("web_studio_keys_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VpnKey,
                            contentDescription = "Pengaturan Kunci API & Kie.ai"
                        )
                    }
                    IconButton(
                        onClick = { webViewRef?.reload() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("web_studio_reload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Muat ulang halaman"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("web_studio_webview_${tool.id.lowercase()}"),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )

                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            allowFileAccess = false
                            allowContentAccess = true
                            @Suppress("DEPRECATION")
                            allowFileAccessFromFileURLs = false
                            @Suppress("DEPRECATION")
                            allowUniversalAccessFromFileURLs = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            setSupportMultipleWindows(true)
                            javaScriptCanOpenWindowsAutomatically = true
                        }

                        val bridge = KangbasWebBridge(
                            appContext = ctx.applicationContext,
                            webViewRef = WeakReference(this),
                            onOpenGlobalSettings = onOpenIntegrations
                        )
                        addJavascriptInterface(bridge, "KangbasAndroid")

                        setDownloadListener { url, _, contentDisposition, mimeType, _ ->
                            handleHttpOrDataDownload(
                                context = ctx,
                                url = url,
                                contentDisposition = contentDisposition,
                                mimeType = mimeType
                            )
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): WebResourceResponse? {
                                val uri = request?.url ?: return null
                                if (uri.host == ASSET_ORIGIN_HOST) {
                                    val path = uri.path.orEmpty()
                                    if (path == "/quran-proxy") {
                                        val targetUrl = uri.getQueryParameter("url")
                                        return fetchProxiedQuranResource(targetUrl)
                                    }
                                    if (path == "/youtube-proxy") {
                                        val targetUrl = uri.getQueryParameter("url")
                                        return fetchProxiedYoutubeResource(targetUrl)
                                    }
                                    if (path.endsWith(".html", ignoreCase = true)) {
                                        val assetName = path.removePrefix("/assets/").trimStart('/')
                                        try {
                                            val html = context.assets.open(assetName).bufferedReader(Charsets.UTF_8).use { it.readText() }
                                            val seedPart = if (assetName == StudioWebTool.SNIPER_YT.assetPath) {
                                                ""
                                            } else {
                                                integrationRepo.buildPreSeedScript()
                                            }
                                            val earlyBridge = buildEarlyHeadBridgeScript()
                                            val injectedHeader = "$seedPart\n$earlyBridge"
                                            val patched = when {
                                                html.contains("<head>", ignoreCase = true) ->
                                                    html.replaceFirst("<head>", "<head>\n$injectedHeader", ignoreCase = true)
                                                html.contains("<head ", ignoreCase = true) -> {
                                                    val idx = html.indexOf("<head ", ignoreCase = true)
                                                    val closeIdx = html.indexOf('>', startIndex = idx)
                                                    if (closeIdx > idx) {
                                                        html.substring(0, closeIdx + 1) + "\n$injectedHeader" + html.substring(closeIdx + 1)
                                                    } else "$injectedHeader\n$html"
                                                }
                                                else -> "$injectedHeader\n$html"
                                            }
                                            return WebResourceResponse(
                                                "text/html",
                                                "UTF-8",
                                                ByteArrayInputStream(patched.toByteArray(Charsets.UTF_8))
                                            )
                                        } catch (_: Exception) {
                                            // Fall through to assetLoader
                                        }
                                    }
                                    return assetLoader.shouldInterceptRequest(uri)
                                }
                                return null
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val uri = request?.url ?: return false
                                if (uri.host == ASSET_ORIGIN_HOST) {
                                    return false
                                }
                                val host = uri.host?.lowercase().orEmpty()
                                if (request?.isForMainFrame == false && (
                                        host.endsWith("youtube.com") ||
                                            host.endsWith("youtube-nocookie.com") ||
                                            host.endsWith("googlevideo.com")
                                    )
                                ) {
                                    return false
                                }
                                return openExternalUri(ctx, uri)
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                isLoading = true
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                isLoading = false
                                injectNativeEnhancements(view)
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                                isLoading = newProgress < 100
                            }

                            override fun onShowFileChooser(
                                webView: WebView?,
                                filePathCallback: ValueCallback<Array<Uri>>?,
                                fileChooserParams: FileChooserParams?
                            ): Boolean {
                                pendingFileCallback.value?.onReceiveValue(null)
                                pendingFileCallback.value = filePathCallback

                                val mimeTypes = resolveMimeTypes(fileChooserParams?.acceptTypes)
                                val isMultiple =
                                    fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE

                                return try {
                                    if (isMultiple) {
                                        multiFileLauncher.launch(mimeTypes)
                                    } else {
                                        singleFileLauncher.launch(mimeTypes)
                                    }
                                    true
                                } catch (_: Exception) {
                                    try {
                                        if (isMultiple) {
                                            multiFileLauncher.launch(arrayOf("*/*"))
                                        } else {
                                            singleFileLauncher.launch(arrayOf("*/*"))
                                        }
                                        true
                                    } catch (_: Exception) {
                                        pendingFileCallback.value?.onReceiveValue(null)
                                        pendingFileCallback.value = null
                                        Toast.makeText(
                                            ctx,
                                            "Gagal membuka pemilih file.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        false
                                    }
                                }
                            }

                            override fun onCreateWindow(
                                view: WebView?,
                                isDialog: Boolean,
                                isUserGesture: Boolean,
                                resultMsg: Message?
                            ): Boolean {
                                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                                val tempWebView = WebView(ctx).apply {
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            v: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            request?.url?.let { openExternalUri(ctx, it) }
                                            v?.destroy()
                                            return true
                                        }
                                    }
                                }
                                transport.webView = tempWebView
                                resultMsg.sendToTarget()
                                return true
                            }
                        }

                        webViewRef = this
                        loadUrl("https://$ASSET_ORIGIN_HOST/assets/${tool.assetPath}")
                    }
                }
            )

            if (isLoading && loadProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                )
            }
        }
    }
}

private class KangbasWebBridge(
    private val appContext: Context,
    private val webViewRef: WeakReference<WebView>? = null,
    private val onOpenGlobalSettings: (() -> Unit)? = null,
    private val onPortalBackStateChanged: ((Boolean) -> Unit)? = null
) {
    private val pendingFetchResults = ConcurrentHashMap<String, String>()
    private val pendingGeminiResults = ConcurrentHashMap<String, String>()

    @JavascriptInterface
    fun openGlobalSettings() {
        CoroutineScope(Dispatchers.Main).launch {
            onOpenGlobalSettings?.invoke()
        }
    }

    @JavascriptInterface
    fun setPortalBackState(canGoBackInApp: Boolean) {
        CoroutineScope(Dispatchers.Main).launch {
            onPortalBackStateChanged?.invoke(canGoBackInApp)
        }
    }

    @JavascriptInterface
    fun copyText(text: String?) {
        if (text == null) return
        CoroutineScope(Dispatchers.Main).launch {
            val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Kangbas Studio", text))
        }
    }

    @JavascriptInterface
    fun openExternalUrl(url: String?) {
        val trimmed = url?.trim().orEmpty()
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) return
        CoroutineScope(Dispatchers.Main).launch {
            openExternalUri(appContext, Uri.parse(trimmed))
        }
    }

    @JavascriptInterface
    fun syncKeysSnapshot(
        videoPoolJson: String?,
        videoProvidersJson: String?,
        musicKeysJson: String?,
        musicBaseUrlsJson: String?,
        emailStorageJson: String?,
        geminiKey: String?,
        activeEmail: String?
    ) {
        val repo = StudioIntegrationRepository.getInstance(appContext)
        repo.syncKeysFromWeb(
            videoPoolJson = videoPoolJson,
            videoProvidersJson = videoProvidersJson,
            musicKeysJson = musicKeysJson,
            musicBaseUrlsJson = musicBaseUrlsJson,
            emailStorageJson = emailStorageJson,
            geminiKey = geminiKey,
            activeEmail = activeEmail
        )
        if (repo.config.value.hasUncheckedKeys) {
            CoroutineScope(Dispatchers.IO).launch {
                repo.refreshCreditsDebounced()
            }
        }
    }

    @JavascriptInterface
    fun notifyApiActivity() {
        CoroutineScope(Dispatchers.IO).launch {
            delay(1_500L)
            StudioIntegrationRepository.getInstance(appContext).refreshCreditsDebounced()
        }
    }

    @JavascriptInterface
    fun consumeFetchResult(callbackId: String?): String {
        if (callbackId.isNullOrBlank()) return ""
        return pendingFetchResults.remove(callbackId) ?: ""
    }

    @JavascriptInterface
    fun consumeGeminiResult(callbackId: String?): String {
        if (callbackId.isNullOrBlank()) return ""
        return pendingGeminiResults.remove(callbackId) ?: ""
    }

    @JavascriptInterface
    fun nativeFetchAsync(requestJson: String?, callbackId: String?) {
        if (callbackId.isNullOrBlank()) return
        CoroutineScope(Dispatchers.IO).launch {
            val resultJson = executeNativeHttpFetch(requestJson.orEmpty())
            pendingFetchResults[callbackId] = resultJson
            val wv = webViewRef?.get()
            wv?.post {
                val escaped = JSONObject.quote(callbackId)
                wv.evaluateJavascript("window.__kangbasResolveFetch && window.__kangbasResolveFetch($escaped);", null)
            }
        }
    }

    @JavascriptInterface
    fun callGeminiAsync(requestJson: String?, callbackId: String?) {
        if (callbackId.isNullOrBlank()) return
        CoroutineScope(Dispatchers.IO).launch {
            val resultJson = executeNativeGeminiCall(requestJson.orEmpty())
            pendingGeminiResults[callbackId] = resultJson
            val wv = webViewRef?.get()
            wv?.post {
                val escaped = JSONObject.quote(callbackId)
                wv.evaluateJavascript("window.__kangbasResolveGemini && window.__kangbasResolveGemini($escaped);", null)
            }
        }
    }

    private fun executeNativeGeminiCall(requestJson: String): String {
        return try {
            val req = JSONObject(requestJson)
            val prompt = req.optString("prompt").trim()
            if (prompt.isEmpty()) {
                return JSONObject().put("ok", false).put("error", "Prompt Gemini kosong.").toString()
            }
            val sysInst = req.optString("systemInstruction").trim()
            val mediaBase64 = req.optString("mediaBase64").trim()
            val mimeType = req.optString("mimeType").trim().ifBlank { "application/octet-stream" }
            val jsonMode = req.optBoolean("jsonMode", false)
            val temperature = req.optDouble("temperature", 0.35).toFloat()

            // Tier 1: Firebase AI Logic (gemini-3.8-flash -> gemini-2.5-flash)
            var firebaseErr = ""
            val candidateModels = listOf("gemini-3.8-flash", "gemini-2.5-flash")
            for (modelName in candidateModels) {
                try {
                    val model = Firebase.ai.generativeModel(
                        modelName = modelName,
                        systemInstruction = if (sysInst.isNotEmpty()) content { text(sysInst) } else null,
                        generationConfig = generationConfig {
                            this.temperature = temperature
                            if (jsonMode) {
                                this.responseMimeType = "application/json"
                            }
                        }
                    )
                    val inputContent = content {
                        if (mediaBase64.isNotEmpty()) {
                            val mediaBytes = Base64.decode(mediaBase64, Base64.DEFAULT)
                            inlineData(mediaBytes, mimeType)
                        }
                        text(prompt)
                    }
                    val response = kotlinx.coroutines.runBlocking {
                        model.generateContent(inputContent)
                    }
                    val text = response.text?.trim().orEmpty()
                    if (text.isNotEmpty()) {
                        return JSONObject().put("ok", true).put("text", text).toString()
                    }
                } catch (e: Exception) {
                    firebaseErr = e.localizedMessage.orEmpty()
                }
            }

            val repo = StudioIntegrationRepository.getInstance(appContext)

            // Tier 2: User's saved Gemini API Key REST (supports AIza... & AQ.... + mediaBase64)
            if (repo.config.value.geminiCaptionKey.isNotBlank()) {
                val restRes = kotlinx.coroutines.runBlocking {
                    repo.sendGeminiRestCompletion(
                        prompt = prompt,
                        systemInstruction = sysInst,
                        jsonMode = jsonMode,
                        temperature = temperature,
                        mediaBase64 = mediaBase64,
                        mimeType = mimeType
                    )
                }
                if (restRes is com.example.data.repository.KieChatCompletionResult.Success && restRes.replyText.isNotBlank()) {
                    return JSONObject().put("ok", true).put("text", restRes.replyText).toString()
                }
            }

            // Tier 3: Active Kie.ai LLM pool (for text prompts without binary media)
            if (mediaBase64.isEmpty()) {
                val kieHistory = buildList {
                    if (sysInst.isNotEmpty()) {
                        add(com.example.data.repository.KieChatMessagePayload("system", sysInst))
                    }
                    add(com.example.data.repository.KieChatMessagePayload("user", prompt))
                }
                val kieRes = kotlinx.coroutines.runBlocking {
                    repo.sendKieChatCompletion(history = kieHistory, model = "gpt-4o-mini")
                }
                if (kieRes is com.example.data.repository.KieChatCompletionResult.Success && kieRes.replyText.isNotBlank()) {
                    return JSONObject().put("ok", true).put("text", kieRes.replyText).toString()
                }
                if (kieRes is com.example.data.repository.KieChatCompletionResult.Failure && !kieRes.noKeysConfigured) {
                    return JSONObject().put("ok", false).put("error", kieRes.message).toString()
                }
            }

            JSONObject()
                .put("ok", false)
                .put("error", firebaseErr.ifBlank { "Gagal memanggil AI. Tambahkan kunci Kie.ai atau Gemini Key di Pengaturan." })
                .toString()
        } catch (e: Exception) {
            JSONObject()
                .put("ok", false)
                .put("error", e.localizedMessage ?: "Gagal memanggil Studio AI")
                .toString()
        }
    }

    private fun executeNativeHttpFetch(requestJson: String): String {
        return try {
            val req = JSONObject(requestJson)
            var currentUrl = unwrapProxyUrl(req.optString("url").trim())
            val method = req.optString("method", "GET").uppercase().ifBlank { "GET" }
            val headersObj = req.optJSONObject("headers")
            val bodyStr = if (req.has("body") && !req.isNull("body")) req.optString("body") else null
            val bodyBase64 = if (req.has("bodyBase64") && !req.isNull("bodyBase64")) req.optString("bodyBase64") else null
            val timeoutMs = req.optInt("timeoutMs", 45_000).coerceIn(5_000, 180_000)

            val parsedInitial = Uri.parse(currentUrl)
            if (parsedInitial.scheme?.lowercase() !in listOf("http", "https")) {
                return JSONObject().put("ok", false).put("error", "URL tidak didukung: $currentUrl").toString()
            }

            val bodyBytes: ByteArray? = when {
                !bodyBase64.isNullOrBlank() -> Base64.decode(bodyBase64, Base64.DEFAULT)
                bodyStr != null -> bodyStr.toByteArray(Charsets.UTF_8)
                else -> null
            }

            var conn: HttpURLConnection? = null
            var redirects = 0
            while (redirects < 5) {
                val u = URL(currentUrl)
                val hostLower = u.host?.lowercase().orEmpty()
                conn = (u.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = method
                    connectTimeout = 20_000
                    readTimeout = timeoutMs
                    setRequestProperty("Accept-Language", "id-ID,id;q=0.9,en-US;q=0.8,en;q=0.7")
                    if (headersObj != null) {
                        val keys = headersObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val v = headersObj.optString(k)
                            if (k.isNotBlank() && v.isNotBlank()) {
                                setRequestProperty(k, v)
                            }
                        }
                    }
                    if (hostLower.endsWith("youtube.com")) {
                        if (getRequestProperty("Cookie").isNullOrBlank()) {
                            setRequestProperty("Cookie", "SOCS=CAESEwgDEgk0ODE3Nzk3MjQaAmVuIAEaBgiA_LyaBg; CONSENT=YES+cb.20210328-17-p0.en+FX+678")
                        }
                        if (getRequestProperty("User-Agent").isNullOrBlank()) {
                            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36")
                        }
                    } else if (getRequestProperty("User-Agent").isNullOrBlank()) {
                        setRequestProperty("User-Agent", "KangbasStudioAndroid/2.0")
                    }
                    if (bodyBytes != null && method in listOf("POST", "PUT", "PATCH", "DELETE")) {
                        doOutput = true
                        if (getRequestProperty("Content-Type").isNullOrBlank()) {
                            setRequestProperty("Content-Type", "application/json; charset=utf-8")
                        }
                    }
                }
                if (bodyBytes != null && method in listOf("POST", "PUT", "PATCH", "DELETE")) {
                    conn.outputStream.use { os ->
                        os.write(bodyBytes)
                        os.flush()
                    }
                }
                val code = conn.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val loc = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (loc.isNullOrBlank()) break
                    val resolved = URL(u, loc).toString()
                    currentUrl = resolved
                    redirects++
                } else {
                    break
                }
            }

            val activeConn = conn ?: return JSONObject().put("ok", false).put("error", "Koneksi gagal").toString()
            val statusCode = activeConn.responseCode
            val statusMsg = activeConn.responseMessage ?: if (statusCode in 200..299) "OK" else "Error"
            val stream = if (statusCode in 200..299) activeConn.inputStream else activeConn.errorStream
            val respBytes = stream?.use { it.readBytes() } ?: ByteArray(0)

            val respHeaders = JSONObject()
            activeConn.headerFields?.forEach { (k, values) ->
                if (!k.isNullOrBlank() && !values.isNullOrEmpty()) {
                    val low = k.lowercase()
                    if (low !in listOf("transfer-encoding", "content-encoding", "content-length", "connection")) {
                        respHeaders.put(k, values.joinToString(", "))
                    }
                }
            }
            activeConn.disconnect()

            JSONObject().apply {
                put("ok", true)
                put("status", if (statusCode > 0) statusCode else 500)
                put("statusText", statusMsg)
                put("headers", respHeaders)
                put("bodyBase64", Base64.encodeToString(respBytes, Base64.NO_WRAP))
            }.toString()
        } catch (e: Exception) {
            JSONObject()
                .put("ok", false)
                .put("error", e.localizedMessage ?: "Gagal terhubung ke server")
                .toString()
        }
    }

    private fun unwrapProxyUrl(raw: String): String {
        val uri = Uri.parse(raw)
        val path = uri.path.orEmpty()
        return when {
            path == "/proxy" || raw.startsWith("/proxy?") -> uri.getQueryParameter("target") ?: raw
            path == "/quran-proxy" || raw.startsWith("/quran-proxy?") -> uri.getQueryParameter("url") ?: raw
            path == "/youtube-proxy" || raw.startsWith("/youtube-proxy?") -> uri.getQueryParameter("url") ?: raw
            else -> raw
        }
    }

    private val pendingExports = ConcurrentHashMap<String, File>()

    @JavascriptInterface
    fun startExportFile(fileName: String?, mimeType: String?): String {
        val exportId = UUID.randomUUID().toString()
        val exportTmpDir = File(appContext.cacheDir, "export_chunks").apply { mkdirs() }
        val safeName = sanitizeFileName(fileName, mimeType ?: "video/mp4")
        val tmpFile = File(exportTmpDir, "${exportId}_$safeName")
        if (tmpFile.exists()) tmpFile.delete()
        pendingExports[exportId] = tmpFile
        return exportId
    }

    @JavascriptInterface
    fun appendExportChunk(exportId: String?, base64Chunk: String?): Boolean {
        if (exportId.isNullOrBlank() || base64Chunk.isNullOrBlank()) return false
        val tmpFile = pendingExports[exportId] ?: return false
        return try {
            val bytes = Base64.decode(base64Chunk, Base64.DEFAULT)
            FileOutputStream(tmpFile, true).use { it.write(bytes) }
            true
        } catch (_: Exception) {
            false
        }
    }

    @JavascriptInterface
    fun finishExportFile(exportId: String?, fileName: String?, mimeType: String?) {
        if (exportId.isNullOrBlank()) return
        val tmpFile = pendingExports.remove(exportId) ?: return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val resolvedMime = mimeType?.takeIf { it.isNotBlank() } ?: "video/mp4"
                val safeName = sanitizeFileName(fileName, resolvedMime)
                val bytes = tmpFile.readBytes()
                tmpFile.delete()
                saveBytesToDeviceOrShare(appContext, bytes, safeName, resolvedMime)
            } catch (e: Exception) {
                tmpFile.delete()
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        appContext,
                        "Gagal menyimpan file: ${e.localizedMessage ?: "Error"}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    @JavascriptInterface
    fun saveDataUrl(dataUrl: String?, fileName: String?, mimeType: String?) {
        if (dataUrl.isNullOrBlank()) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val commaIdx = dataUrl.indexOf(',')
                if (commaIdx <= 0) return@launch
                val header = dataUrl.substring(0, commaIdx)
                val base64Body = dataUrl.substring(commaIdx + 1)
                val bytes = Base64.decode(base64Body, Base64.DEFAULT)

                val resolvedMime = mimeType?.takeIf { it.isNotBlank() }
                    ?: header.substringAfter("data:", "").substringBefore(";").ifBlank { "application/octet-stream" }
                val safeName = sanitizeFileName(fileName, resolvedMime)

                saveBytesToDeviceOrShare(appContext, bytes, safeName, resolvedMime)
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        appContext,
                        "Gagal menyimpan file: ${e.localizedMessage ?: "Error"}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
}

private fun fetchProxiedQuranResource(rawUrl: String?): WebResourceResponse? {
    if (rawUrl.isNullOrBlank()) return null
    return try {
        val parsed = Uri.parse(rawUrl)
        val host = parsed.host?.lowercase().orEmpty()
        val allowed = parsed.scheme.equals("https", ignoreCase = true) && (
            host == "api.alquran.cloud" ||
                host == "cdn.islamic.network" ||
                host == "everyayah.com" ||
                host.endsWith(".everyayah.com") ||
                host == "equran.id" ||
                host.endsWith(".equran.id") ||
                host.endsWith(".neo.id") ||
                host.endsWith("quranicaudio.com") ||
                host.endsWith(".islamic.network")
            )
        if (!allowed) {
            return WebResourceResponse(
                "text/plain",
                "UTF-8",
                403,
                "Forbidden",
                mapOf("Access-Control-Allow-Origin" to "*"),
                ByteArrayInputStream("Domain proxy tidak diizinkan".toByteArray())
            )
        }
        var currentUrl = rawUrl
        var conn: HttpURLConnection? = null
        var redirects = 0
        while (redirects < 5) {
            conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 25_000
                setRequestProperty("Accept", "*/*")
                setRequestProperty("User-Agent", "KangbasStudioAndroid/1.0")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) break
                currentUrl = loc
                redirects++
            } else {
                break
            }
        }
        val activeConn = conn ?: return null
        val code = activeConn.responseCode
        val rawMime = activeConn.contentType?.substringBefore(';')?.trim()
            ?: if (rawUrl.endsWith(".mp3", ignoreCase = true)) "audio/mpeg" else "application/json"
        val stream = if (code in 200..299) activeConn.inputStream else activeConn.errorStream
        val bytes = stream?.use { it.readBytes() } ?: ByteArray(0)
        activeConn.disconnect()
        val headers = mapOf(
            "Access-Control-Allow-Origin" to "*",
            "Cache-Control" to "public, max-age=86400"
        )
        WebResourceResponse(
            rawMime,
            if (rawMime.startsWith("text/") || rawMime.contains("json")) "UTF-8" else null,
            if (code > 0) code else 500,
            if (code in 200..299) "OK" else "Error",
            headers,
            ByteArrayInputStream(bytes)
        )
    } catch (e: Exception) {
        WebResourceResponse(
            "text/plain",
            "UTF-8",
            502,
            "Bad Gateway",
            mapOf("Access-Control-Allow-Origin" to "*"),
            ByteArrayInputStream((e.localizedMessage ?: "Proxy error").toByteArray())
        )
    }
}

private fun fetchProxiedYoutubeResource(rawUrl: String?): WebResourceResponse? {
    if (rawUrl.isNullOrBlank()) return null
    return try {
        val parsed = Uri.parse(rawUrl)
        val host = parsed.host?.lowercase().orEmpty()
        val allowed = parsed.scheme.equals("https", ignoreCase = true) && (
            host == "www.youtube.com" ||
                host == "youtube.com" ||
                host == "m.youtube.com" ||
                host == "video.google.com" ||
                host == "www.googleapis.com" ||
                host == "generativelanguage.googleapis.com" ||
                host == "aiplatform.googleapis.com"
            )
        if (!allowed) {
            return WebResourceResponse(
                "text/plain",
                "UTF-8",
                403,
                "Forbidden",
                mapOf("Access-Control-Allow-Origin" to "*"),
                ByteArrayInputStream("Domain proxy YouTube tidak diizinkan".toByteArray())
            )
        }
        val conn = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 25_000
            setRequestProperty("Accept", "text/html,application/json,application/xml;q=0.9,*/*;q=0.8")
            setRequestProperty("Accept-Language", "id-ID,id;q=0.9,en-US;q=0.8,en;q=0.7")
            setRequestProperty("Cookie", "SOCS=CAESEwgDEgk0ODE3Nzk3MjQaAmVuIAEaBgiA_LyaBg; CONSENT=YES+cb.20210328-17-p0.en+FX+678")
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
            )
        }
        val code = conn.responseCode
        val rawMime = conn.contentType?.substringBefore(';')?.trim() ?: "text/plain"
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val bytes = stream?.use { it.readBytes() } ?: ByteArray(0)
        conn.disconnect()
        WebResourceResponse(
            rawMime,
            "UTF-8",
            if (code > 0) code else 500,
            if (code in 200..299) "OK" else "Error",
            mapOf(
                "Access-Control-Allow-Origin" to "*",
                "Cache-Control" to "no-store"
            ),
            ByteArrayInputStream(bytes)
        )
    } catch (e: Exception) {
        WebResourceResponse(
            "text/plain",
            "UTF-8",
            502,
            "Bad Gateway",
            mapOf("Access-Control-Allow-Origin" to "*"),
            ByteArrayInputStream((e.localizedMessage ?: "YouTube proxy error").toByteArray())
        )
    }
}

private suspend fun saveBytesToDeviceOrShare(
    context: Context,
    bytes: ByteArray,
    fileName: String,
    mimeType: String
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/KangbasStudio")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        if (uri != null) {
            resolver.openOutputStream(uri)?.use { it.write(bytes) }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Tersimpan di Unduhan/KangbasStudio: $fileName", Toast.LENGTH_LONG).show()
            }
            return
        }
    }

    val exportDir = File(context.cacheDir, "shared_exports").apply { mkdirs() }
    val outFile = File(exportDir, fileName)
    FileOutputStream(outFile).use { it.write(bytes) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    withContext(Dispatchers.Main) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Simpan atau bagikan $fileName").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

private fun handleHttpOrDataDownload(
    context: Context,
    url: String,
    contentDisposition: String?,
    mimeType: String?
) {
    if (url.startsWith("data:", ignoreCase = true)) {
        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
        KangbasWebBridge(context.applicationContext).saveDataUrl(url, fileName, mimeType)
        return
    }
    if (url.startsWith("blob:", ignoreCase = true)) {
        Toast.makeText(context, "Memproses unduhan...", Toast.LENGTH_SHORT).show()
        return
    }

    val uri = Uri.parse(url)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && (uri.scheme == "http" || uri.scheme == "https")) {
        try {
            val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            val request = DownloadManager.Request(uri).apply {
                setMimeType(mimeType)
                setTitle(fileName)
                setDescription("Mengunduh dari Kangbas Studio")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "KangbasStudio/$fileName")
            }
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(request)
            Toast.makeText(context, "Mengunduh $fileName...", Toast.LENGTH_SHORT).show()
            return
        } catch (_: Exception) {
            // Fall through to external browser
        }
    }
    openExternalUri(context, uri)
}

private fun openExternalUri(context: Context, uri: Uri): Boolean {
    return try {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}

private fun resolveMimeTypes(acceptTypes: Array<String>?): Array<String> {
    if (acceptTypes.isNullOrEmpty()) return arrayOf("*/*")
    val mapped = acceptTypes
        .flatMap { it.split(",") }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { token ->
            when {
                token.equals(".json", ignoreCase = true) -> "application/json"
                token.equals(".mp3", ignoreCase = true) -> "audio/mpeg"
                token.equals(".wav", ignoreCase = true) -> "audio/wav"
                token.equals(".mp4", ignoreCase = true) -> "video/mp4"
                token.equals(".webm", ignoreCase = true) -> "video/webm"
                token.equals(".jpg", ignoreCase = true) || token.equals(".jpeg", ignoreCase = true) -> "image/jpeg"
                token.equals(".png", ignoreCase = true) -> "image/png"
                token.equals(".webp", ignoreCase = true) -> "image/webp"
                token.contains("/") -> token
                else -> "*/*"
            }
        }
        .distinct()
    return if (mapped.isEmpty()) arrayOf("*/*") else mapped.toTypedArray()
}

private fun sanitizeFileName(rawName: String?, mimeType: String): String {
    val cleaned = rawName?.trim()?.replace(Regex("[^a-zA-Z0-9._-]"), "_")?.takeIf { it.isNotBlank() }
        ?: "kangbas_${System.currentTimeMillis()}"
    if (cleaned.contains('.')) return cleaned
    val ext = when {
        mimeType.contains("subrip") -> "srt"
        mimeType.contains("text/plain") -> "txt"
        mimeType.contains("json") -> "json"
        mimeType.contains("mpeg") || mimeType.contains("mp3") -> "mp3"
        mimeType.contains("mp4") -> "mp4"
        mimeType.contains("webm") -> "webm"
        mimeType.contains("png") -> "png"
        mimeType.contains("jpeg") -> "jpg"
        else -> "bin"
    }
    return "$cleaned.$ext"
}

private fun injectNativeEnhancements(view: WebView?) {
    if (view == null) return
    val js = """
        (function() {
          if (window.__kangbasNativeBridgeReady) return;
          window.__kangbasNativeBridgeReady = true;

          // Reliable clipboard bridge for WebView
          if (navigator.clipboard && navigator.clipboard.writeText) {
            const origWriteText = navigator.clipboard.writeText.bind(navigator.clipboard);
            navigator.clipboard.writeText = function(text) {
              try {
                if (window.KangbasAndroid && window.KangbasAndroid.copyText) {
                  window.KangbasAndroid.copyText(String(text || ''));
                  return Promise.resolve();
                }
              } catch (e) {}
              return origWriteText(text);
            };
          } else {
            navigator.clipboard = {
              writeText: function(text) {
                if (window.KangbasAndroid && window.KangbasAndroid.copyText) {
                  window.KangbasAndroid.copyText(String(text || ''));
                }
                return Promise.resolve();
              }
            };
          }

          // Bridge blob: and data: <a download> exports directly to Android Downloads (chunked for large video files)
          function exportBlobChunked(blob, filename) {
            if (!window.KangbasAndroid || !window.KangbasAndroid.startExportFile || blob.size <= 1200000) {
              const reader = new FileReader();
              reader.onloadend = function() {
                if (typeof reader.result === 'string' && window.KangbasAndroid && window.KangbasAndroid.saveDataUrl) {
                  window.KangbasAndroid.saveDataUrl(reader.result, filename, blob.type || '');
                }
              };
              reader.readAsDataURL(blob);
              return;
            }
            const mime = blob.type || 'video/mp4';
            const exportId = window.KangbasAndroid.startExportFile(filename, mime);
            const CHUNK_SIZE = 393216; // multiple of 3 bytes for clean base64
            let offset = 0;
            function sendNext() {
              if (offset >= blob.size) {
                window.KangbasAndroid.finishExportFile(exportId, filename, mime);
                return;
              }
              const slice = blob.slice(offset, Math.min(blob.size, offset + CHUNK_SIZE));
              const reader = new FileReader();
              reader.onloadend = function() {
                const res = String(reader.result || '');
                const comma = res.indexOf(',');
                if (comma > 0) {
                  window.KangbasAndroid.appendExportChunk(exportId, res.substring(comma + 1));
                }
                offset += CHUNK_SIZE;
                setTimeout(sendNext, 0);
              };
              reader.readAsDataURL(slice);
            }
            sendNext();
          }

          function handleDownloadAnchor(el) {
            if (!el || el.tagName !== 'A') return false;
            const href = el.getAttribute('href') || el.href || '';
            const hasDownload = el.hasAttribute('download');
            if (!hasDownload && !href.startsWith('blob:') && !href.startsWith('data:')) {
              return false;
            }
            if (href.startsWith('blob:') || href.startsWith('data:')) {
              const filename = el.getAttribute('download') || 'kangbas_export';
              fetch(href)
                .then(r => r.blob())
                .then(blob => exportBlobChunked(blob, filename))
                .catch(function(){});
              return true;
            }
            return false;
          }

          const origClick = HTMLAnchorElement.prototype.click;
          HTMLAnchorElement.prototype.click = function() {
            if (handleDownloadAnchor(this)) return;
            return origClick.apply(this, arguments);
          };

          document.addEventListener('click', function(e) {
            const a = e.target && e.target.closest ? e.target.closest('a') : null;
            if (a && handleDownloadAnchor(a)) {
              e.preventDefault();
            }
          }, true);

          var isIsolatedTool = (window.location && window.location.pathname && window.location.pathname.indexOf('sniper_yt.html') !== -1);
          if (!isIsolatedTool) {
            // Sync API keys & settings saved inside Web apps back to native Android repository
            function syncWebToNative() {
              try {
                if (window.KangbasAndroid && window.KangbasAndroid.syncKeysSnapshot) {
                  window.KangbasAndroid.syncKeysSnapshot(
                    localStorage.getItem('kangbas_kie_api_key_pool_v1') || '',
                    localStorage.getItem('kangbas_key_providers_v1') || '',
                    localStorage.getItem('nk_direct_api_keys_v2') || '',
                    localStorage.getItem('nk_provider_base_urls_v1') || '',
                    localStorage.getItem('kilatmail_web_v1') || '',
                    localStorage.getItem('kangbas_gemini_api_key_v1') || '',
                    localStorage.getItem('kangbas_active_email_v1') || ''
                  );
                }
              } catch (e) {}
            }
            const origSetItem = localStorage.setItem.bind(localStorage);
            const watchedKeys = {
              'kangbas_kie_api_key_pool_v1': 1,
              'kangbas_key_providers_v1': 1,
              'nk_direct_api_keys_v2': 1,
              'nk_provider_base_urls_v1': 1,
              'kilatmail_web_v1': 1,
              'kangbas_gemini_api_key_v1': 1,
              'kangbas_active_email_v1': 1
            };
            localStorage.setItem = function(k, v) {
              origSetItem(k, v);
              if (watchedKeys[k]) {
                setTimeout(syncWebToNative, 50);
              }
            };

            // Monitor Kie.ai / SunoAPI generation calls to sync web-to-native state
            if (typeof window.fetch === 'function') {
              const origFetch = window.fetch.bind(window);
              window.fetch = function(input, init) {
                const reqUrl = (typeof input === 'string') ? input : (input && input.url ? input.url : '');
                const isStudioApi = /kie\.ai|sunoapi/i.test(reqUrl);
                const isPureCreditProbe = /\/credit|\/get_limit/i.test(reqUrl);
                const p = origFetch(input, init);
                if (isStudioApi && !isPureCreditProbe) {
                  p.then(function() {
                    setTimeout(syncWebToNative, 200);
                    if (!window.__kangbasEarlyBridgeInstalled && window.KangbasAndroid && window.KangbasAndroid.notifyApiActivity) {
                      window.KangbasAndroid.notifyApiActivity();
                    }
                  }).catch(function(){});
                }
                return p;
              };
            }

            setTimeout(syncWebToNative, 150);
          }
        })();
    """.trimIndent()
    view.evaluateJavascript(js, null)
}

private fun buildEarlyHeadBridgeScript(): String {
    val script = """
        (function() {
          if (window.__kangbasEarlyBridgeInstalled) return;
          window.__kangbasEarlyBridgeInstalled = true;

          var fetchWaiters = Object.create(null);
          var geminiWaiters = Object.create(null);
          var seq = 1;

          function b64ToUint8(b64) {
            if (!b64) return new Uint8Array(0);
            var bin = atob(b64);
            var len = bin.length;
            var arr = new Uint8Array(len);
            for (var i = 0; i < len; i++) arr[i] = bin.charCodeAt(i);
            return arr;
          }

          function bufToB64(buf) {
            var bytes = new Uint8Array(buf);
            var chunk = 0x8000;
            var parts = [];
            for (var i = 0; i < bytes.length; i += chunk) {
              parts.push(String.fromCharCode.apply(null, bytes.subarray(i, i + chunk)));
            }
            return btoa(parts.join(''));
          }

          window.__kangbasResolveFetch = function(id) {
            var w = fetchWaiters[id];
            if (!w) return;
            delete fetchWaiters[id];
            try {
              var raw = window.KangbasAndroid.consumeFetchResult(id);
              var data = JSON.parse(raw || '{}');
              if (!data.ok) {
                w.reject(new TypeError(data.error || 'Network request failed'));
                return;
              }
              var status = Number(data.status || 200);
              var bytes = b64ToUint8(data.bodyBase64 || '');
              var headersObj = data.headers || {};
              var noBody = (status === 204 || status === 205 || status === 304);
              w.resolve(new Response(noBody ? null : bytes.buffer, {
                status: status,
                statusText: data.statusText || '',
                headers: headersObj
              }));
            } catch (err) {
              w.reject(err);
            }
          };

          window.__kangbasResolveGemini = function(id) {
            var w = geminiWaiters[id];
            if (!w) return;
            delete geminiWaiters[id];
            try {
              var raw = window.KangbasAndroid.consumeGeminiResult(id);
              var data = JSON.parse(raw || '{}');
              if (!data.ok) {
                w.reject(new Error(data.error || 'Studio Gemini AI gagal'));
              } else {
                w.resolve(String(data.text || ''));
              }
            } catch (err) {
              w.reject(err);
            }
          };

          window.KangbasNativeGemini = function(opts) {
            return new Promise(function(resolve, reject) {
              if (!window.KangbasAndroid || !window.KangbasAndroid.callGeminiAsync) {
                reject(new Error('Native Gemini bridge tidak tersedia'));
                return;
              }
              var id = 'gem_' + (seq++) + '_' + Date.now();
              geminiWaiters[id] = { resolve: resolve, reject: reject };
              window.KangbasAndroid.callGeminiAsync(JSON.stringify(opts || {}), id);
            });
          };

          var origFetch = typeof window.fetch === 'function' ? window.fetch.bind(window) : null;
          if (origFetch) {
            window.fetch = async function(input, init) {
              var rawUrl = '';
              try {
                rawUrl = typeof input === 'string' ? input : (input && input.url ? String(input.url) : String(input || ''));
              } catch (e) { rawUrl = ''; }

              var resolvedUrl = rawUrl;
              if (rawUrl.indexOf('/proxy?') === 0 || rawUrl.indexOf('https://$ASSET_ORIGIN_HOST/proxy?') === 0) {
                try {
                  var pu = new URL(rawUrl, window.location.origin);
                  var target = pu.searchParams.get('target');
                  if (target) resolvedUrl = target;
                } catch (e) {}
              } else if (rawUrl.indexOf('/quran-proxy?') === 0 || rawUrl.indexOf('/youtube-proxy?') === 0) {
                try {
                  var qp = new URL(rawUrl, window.location.origin);
                  var qTarget = qp.searchParams.get('url');
                  if (qTarget) resolvedUrl = qTarget;
                } catch (e) {}
              }

              var isExternal = /^https?:\/\//i.test(resolvedUrl) &&
                resolvedUrl.indexOf('https://$ASSET_ORIGIN_HOST/assets/') !== 0 &&
                resolvedUrl.indexOf('https://$ASSET_ORIGIN_HOST/api/') !== 0;

              if (!isExternal || !window.KangbasAndroid || !window.KangbasAndroid.nativeFetchAsync) {
                return origFetch(input, init);
              }

              if (init && init.signal && init.signal.aborted) {
                throw new DOMException('Aborted', 'AbortError');
              }

              var method = ((init && init.method) || (typeof input !== 'string' && input && input.method) || 'GET').toUpperCase();
              var headersMap = {};
              try {
                var srcHeaders = (init && init.headers) || (typeof input !== 'string' && input && input.headers) || null;
                if (srcHeaders) {
                  new Headers(srcHeaders).forEach(function(v, k) { headersMap[k] = v; });
                }
              } catch (e) {}

              var bodyStr = null;
              var bodyBase64 = null;
              var rawBody = init && init.body !== undefined ? init.body : null;
              if (rawBody !== null && rawBody !== undefined) {
                var rawTag = '';
                try { rawTag = Object.prototype.toString.call(rawBody); } catch (e) {}
                if (typeof rawBody === 'string') {
                  bodyStr = rawBody;
                } else if ((typeof URLSearchParams !== 'undefined' && rawBody instanceof URLSearchParams) || rawTag === '[object URLSearchParams]') {
                  bodyStr = rawBody.toString();
                  if (!headersMap['content-type'] && !headersMap['Content-Type']) {
                    headersMap['Content-Type'] = 'application/x-www-form-urlencoded;charset=UTF-8';
                  }
                } else if ((typeof FormData !== 'undefined' && rawBody instanceof FormData) || rawTag === '[object FormData]') {
                  var tmpReq = new Response(rawBody);
                  var mCt = tmpReq.headers.get('content-type');
                  if (mCt) headersMap['Content-Type'] = mCt;
                  bodyBase64 = bufToB64(await tmpReq.arrayBuffer());
                } else if ((typeof Blob !== 'undefined' && rawBody instanceof Blob) || rawTag === '[object Blob]' || rawTag === '[object File]' || typeof rawBody.arrayBuffer === 'function') {
                  if (rawBody.type && !headersMap['content-type'] && !headersMap['Content-Type']) {
                    headersMap['Content-Type'] = rawBody.type;
                  }
                  bodyBase64 = bufToB64(await rawBody.arrayBuffer());
                } else if (rawBody instanceof ArrayBuffer || rawTag === '[object ArrayBuffer]') {
                  bodyBase64 = bufToB64(rawBody);
                } else if (ArrayBuffer.isView(rawBody)) {
                  bodyBase64 = bufToB64(rawBody.buffer.slice(rawBody.byteOffset, rawBody.byteOffset + rawBody.byteLength));
                } else {
                  bodyStr = String(rawBody);
                }
              }

              var id = 'ft_' + (seq++) + '_' + Date.now();
              return new Promise(function(resolve, reject) {
                var onAbort = null;
                if (init && init.signal) {
                  onAbort = function() {
                    delete fetchWaiters[id];
                    reject(new DOMException('Aborted', 'AbortError'));
                  };
                  init.signal.addEventListener('abort', onAbort, { once: true });
                }
                fetchWaiters[id] = {
                  resolve: function(res) {
                    if (init && init.signal && onAbort) init.signal.removeEventListener('abort', onAbort);
                    if (/kie\.ai|sunoapi/i.test(resolvedUrl) && !/\/credit|\/get_limit/i.test(resolvedUrl)) {
                      try { window.KangbasAndroid.notifyApiActivity(); } catch (e) {}
                    }
                    resolve(res);
                  },
                  reject: function(err) {
                    if (init && init.signal && onAbort) init.signal.removeEventListener('abort', onAbort);
                    reject(err);
                  }
                };
                window.KangbasAndroid.nativeFetchAsync(JSON.stringify({
                  url: resolvedUrl,
                  method: method,
                  headers: headersMap,
                  body: bodyStr,
                  bodyBase64: bodyBase64
                }), id);
              });
            };
          }
        })();
    """.trimIndent()
    return "<script>\n$script\n</script>"
}

private const val PORTAL_LOCAL_URL = "https://$ASSET_ORIGIN_HOST/kangbas-web-portal.html"
private const val KANGBAS_LIVE_URL = StudioHtmlExporter.LIVE_WEB_URL

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun KangbasWebPortalScreen(
    startWithLiveDomain: Boolean = false,
    onOpenSettings: () -> Unit,
    onOpenIntegrations: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val integrationRepo = remember(context) { StudioIntegrationRepository.getInstance(context) }
    val integrationConfig by integrationRepo.config.collectAsStateWithLifecycle()

    var useLiveMode by remember { mutableStateOf(startWithLiveDomain) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var liveLoadError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var portalHasInternalBack by remember { mutableStateOf(false) }
    var lastBackPressMs by remember { mutableStateOf(0L) }

    val pendingFileCallback = remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val singleFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val cb = pendingFileCallback.value
        pendingFileCallback.value = null
        cb?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
    }
    val multiFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val cb = pendingFileCallback.value
        pendingFileCallback.value = null
        cb?.onReceiveValue(if (uris.isNotEmpty()) uris.toTypedArray() else null)
    }

    val assetLoader = remember(context) {
        WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
            .build()
    }

    androidx.compose.runtime.LaunchedEffect(integrationConfig) {
        webViewRef?.evaluateJavascript(integrationRepo.buildLiveSyncScript(), null)
    }

    androidx.compose.runtime.LaunchedEffect(useLiveMode) {
        liveLoadError = null
        portalHasInternalBack = false
        val target = if (useLiveMode) KANGBAS_LIVE_URL else PORTAL_LOCAL_URL
        webViewRef?.loadUrl(target)
    }

    BackHandler(enabled = true) {
        val currentWebView = webViewRef
        if (currentWebView == null) {
            if (onBack != null) {
                onBack()
            } else {
                val now = android.os.SystemClock.elapsedRealtime()
                if (now - lastBackPressMs <= 2000L) {
                    (context as? android.app.Activity)?.finish()
                } else {
                    lastBackPressMs = now
                    Toast.makeText(context, "Tekan kembali sekali lagi untuk keluar", Toast.LENGTH_SHORT).show()
                }
            }
            return@BackHandler
        }
        currentWebView.evaluateJavascript(
            "(function(){try{return Boolean(window.__kangbasHandleBack && window.__kangbasHandleBack());}catch(e){return false;}})();"
        ) { rawResult ->
            val handledInPortal = rawResult?.trim()?.equals("true", ignoreCase = true) == true
            if (handledInPortal) return@evaluateJavascript
            if (portalHasInternalBack) {
                portalHasInternalBack = false
                currentWebView.evaluateJavascript("window.openView && window.openView('home', false);", null)
                return@evaluateJavascript
            }
            if (currentWebView.canGoBack()) {
                currentWebView.goBack()
            } else if (onBack != null) {
                onBack()
            } else {
                val now = android.os.SystemClock.elapsedRealtime()
                if (now - lastBackPressMs <= 2000L) {
                    (context as? android.app.Activity)?.finish()
                } else {
                    lastBackPressMs = now
                    Toast.makeText(context, "Tekan kembali sekali lagi untuk keluar", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            pendingFileCallback.value?.onReceiveValue(null)
            pendingFileCallback.value = null
            webViewRef?.apply {
                stopLoading()
                onPause()
                destroy()
            }
            webViewRef = null
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            KangbasTopBar(
                title = "Portal Web",
                onBack = onBack,
                onCreditClick = onOpenIntegrations,
                actions = {
                    IconButton(
                        onClick = {
                            openExternalUri(context, Uri.parse(KANGBAS_LIVE_URL))
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("web_portal_open_browser_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Buka kangbas.my.id di browser"
                        )
                    }
                    IconButton(
                        onClick = {
                            liveLoadError = null
                            webViewRef?.reload()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("web_portal_reload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Muat ulang web"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("web_portal_webview"),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                databaseEnabled = true
                                mediaPlaybackRequiresUserGesture = false
                                allowFileAccess = false
                                allowContentAccess = true
                                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                useWideViewPort = true
                                loadWithOverviewMode = true
                                setSupportMultipleWindows(true)
                                javaScriptCanOpenWindowsAutomatically = true
                            }
                            val bridge = KangbasWebBridge(
                                appContext = ctx.applicationContext,
                                webViewRef = WeakReference(this),
                                onOpenGlobalSettings = onOpenIntegrations,
                                onPortalBackStateChanged = { portalHasInternalBack = it }
                            )
                            addJavascriptInterface(bridge, "KangbasAndroid")

                            setDownloadListener { url, _, contentDisposition, mimeType, _ ->
                                handleHttpOrDataDownload(ctx, url, contentDisposition, mimeType)
                            }

                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    val uri = request?.url ?: return null
                                    if (uri.host == ASSET_ORIGIN_HOST) {
                                        val path = uri.path.orEmpty()
                                        if (path == "/quran-proxy") {
                                            return fetchProxiedQuranResource(uri.getQueryParameter("url"))
                                        }
                                        if (path == "/youtube-proxy") {
                                            return fetchProxiedYoutubeResource(uri.getQueryParameter("url"))
                                        }
                                        if (path == "/kangbas-web-portal.html") {
                                            return try {
                                                val rawHtml = StudioHtmlExporter.generateHtmlContent(
                                                    ctx,
                                                    HtmlExportTarget.ALL_STUDIO
                                                )
                                                val injectedHeader = "${integrationRepo.buildPreSeedScript()}\n${buildEarlyHeadBridgeScript()}"
                                                val patched = if (rawHtml.contains("<head>", ignoreCase = true)) {
                                                    rawHtml.replaceFirst("<head>", "<head>\n$injectedHeader", ignoreCase = true)
                                                } else {
                                                    "$injectedHeader\n$rawHtml"
                                                }
                                                WebResourceResponse(
                                                    "text/html",
                                                    "UTF-8",
                                                    ByteArrayInputStream(patched.toByteArray(Charsets.UTF_8))
                                                )
                                            } catch (_: Exception) {
                                                null
                                            }
                                        }
                                        return assetLoader.shouldInterceptRequest(uri)
                                    }
                                    return null
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val uri = request?.url ?: return false
                                    val host = uri.host?.lowercase().orEmpty()
                                    if (host == ASSET_ORIGIN_HOST || host == "kangbas.my.id" || host.endsWith(".kangbas.my.id")) {
                                        return false
                                    }
                                    return openExternalUri(ctx, uri)
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    super.onPageStarted(view, url, favicon)
                                    isLoading = true
                                    liveLoadError = null
                                    canGoBack = view?.canGoBack() == true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    isLoading = false
                                    canGoBack = view?.canGoBack() == true
                                    injectNativeEnhancements(view)
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    super.onReceivedError(view, request, error)
                                    if (request?.isForMainFrame == true && useLiveMode) {
                                        liveLoadError = error?.description?.toString()
                                            ?: "Domain kangbas.my.id belum merespons atau belum dideploy."
                                        isLoading = false
                                    }
                                }
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadProgress = newProgress
                                    isLoading = newProgress < 100
                                }

                                override fun onShowFileChooser(
                                    webView: WebView?,
                                    filePathCallback: ValueCallback<Array<Uri>>?,
                                    fileChooserParams: FileChooserParams?
                                ): Boolean {
                                    pendingFileCallback.value?.onReceiveValue(null)
                                    pendingFileCallback.value = filePathCallback
                                    val mimeTypes = resolveMimeTypes(fileChooserParams?.acceptTypes)
                                    val isMultiple = fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE
                                    return try {
                                        if (isMultiple) multiFileLauncher.launch(mimeTypes)
                                        else singleFileLauncher.launch(mimeTypes)
                                        true
                                    } catch (_: Exception) {
                                        pendingFileCallback.value?.onReceiveValue(null)
                                        pendingFileCallback.value = null
                                        false
                                    }
                                }
                            }

                            webViewRef = this
                            loadUrl(if (startWithLiveDomain) KANGBAS_LIVE_URL else PORTAL_LOCAL_URL)
                        }
                    }
                )

                if (isLoading && loadProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { loadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                    )
                }

                if (useLiveMode && !liveLoadError.isNullOrBlank()) {
                    Card(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "kangbas.my.id Belum Dapat Dimuat",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pastikan paket web sudah diunggah ke Cloudflare Pages untuk domain kangbas.my.id (${liveLoadError}). Anda dapat memakai Pratinjau Web App atau langsung ekspor file index.html / ZIP sekarang.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { useLiveMode = false }) {
                                    Text("Pratinjau Lokal")
                                }
                                OutlinedButton(onClick = onOpenSettings) {
                                    Text("Ekspor Web ZIP")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
