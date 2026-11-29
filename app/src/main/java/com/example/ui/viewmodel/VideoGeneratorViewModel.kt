package com.example.ui.viewmodel

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.KieVideoGenerationResult
import com.example.data.repository.KieVideoModelSpec
import com.example.data.repository.KieVideoRepository
import com.example.data.repository.KieVideoRequest
import com.example.data.repository.StudioIntegrationRepository
import com.example.util.SmartTypoHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReferenceImageItem(
    val uri: Uri,
    val thumbnail: ImageBitmap?
)

data class VideoGeneratorUiState(
    val selectedModel: KieVideoModelSpec = KieVideoModelSpec.SEEDANCE_V1_LITE,
    val referenceImages: List<ReferenceImageItem> = emptyList(),
    val prompt: String = "",
    val audioEnabled: Boolean = false,
    val durationSec: Int = 5,
    val resolution: String = "480p",
    val aspectRatio: String = "16:9",
    val isGenerating: Boolean = false,
    val progressFraction: Float = 0f,
    val progressStep: String = "",
    val activeKeyMasked: String? = null,
    val generatedVideoUrl: String? = null,
    val completedModelName: String? = null,
    val completedKeyMasked: String? = null,
    val completedCreditsUsed: Int? = null,
    val errorMessage: String? = null,
    val noKeysConfigured: Boolean = false
) {
    val estimatedCredits: Int
        get() = selectedModel.estimateCredits(
            durationSec = durationSec,
            resolution = resolution,
            audioEnabled = audioEnabled
        )
}

class VideoGeneratorViewModel(
    private val appContext: Context,
    private val videoRepo: KieVideoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(VideoGeneratorUiState())
    val uiState: StateFlow<VideoGeneratorUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun selectModel(model: KieVideoModelSpec) {
        _uiState.update { current ->
            val validDuration = if (model.supportedDurations.contains(current.durationSec)) {
                current.durationSec
            } else {
                model.supportedDurations.firstOrNull { it >= 10 } ?: model.supportedDurations.first()
            }
            val validRes = if (model.supportedResolutions.contains(current.resolution)) {
                current.resolution
            } else {
                model.supportedResolutions.first()
            }
            current.copy(
                selectedModel = model,
                durationSec = validDuration,
                resolution = validRes,
                errorMessage = null
            )
        }
    }

    fun updatePrompt(text: String) {
        val capped = if (text.length > MAX_PROMPT_CHARS) text.take(MAX_PROMPT_CHARS) else text
        _uiState.update { it.copy(prompt = capped, errorMessage = null) }
    }

    fun setAudioEnabled(enabled: Boolean) {
        _uiState.update { it.copy(audioEnabled = enabled) }
    }

    fun selectDuration(seconds: Int) {
        _uiState.update { it.copy(durationSec = seconds) }
    }

    fun selectResolution(resolution: String) {
        _uiState.update { it.copy(resolution = resolution) }
    }

    fun selectAspectRatio(ratio: String) {
        _uiState.update { it.copy(aspectRatio = ratio) }
    }

    fun addReferenceImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val existingUris = _uiState.value.referenceImages.map { it.uri }.toSet()
        val newUris = uris.filterNot { existingUris.contains(it) }
        val remainingSlots = (MAX_REFERENCE_IMAGES - _uiState.value.referenceImages.size).coerceAtLeast(0)
        val accepted = newUris.take(remainingSlots)
        if (accepted.isEmpty()) return

        viewModelScope.launch {
            val loadedItems = accepted.map { uri ->
                val thumb = decodeThumbnail(uri)
                ReferenceImageItem(uri = uri, thumbnail = thumb)
            }
            _uiState.update { state ->
                val combined = (state.referenceImages + loadedItems).take(MAX_REFERENCE_IMAGES)
                state.copy(referenceImages = combined, errorMessage = null)
            }
        }
    }

    fun removeReferenceImage(uri: Uri) {
        _uiState.update { state ->
            state.copy(referenceImages = state.referenceImages.filterNot { it.uri == uri })
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null, noKeysConfigured = false) }
    }

    fun cancelGeneration() {
        activeJob?.cancel()
        activeJob = null
        _uiState.update {
            it.copy(
                isGenerating = false,
                progressFraction = 0f,
                progressStep = "",
                errorMessage = "Pembuatan video dibatalkan."
            )
        }
    }

    fun generateVideo() {
        val snapshot = _uiState.value
        if (snapshot.isGenerating) return
        val cleanPrompt = snapshot.prompt.trim()
        if (cleanPrompt.length < 3) {
            _uiState.update {
                it.copy(errorMessage = "Tulis prompt deskripsi video minimal 3 karakter terlebih dahulu.")
            }
            return
        }

        activeJob?.cancel()
        _uiState.update {
            it.copy(
                isGenerating = true,
                progressFraction = 0.05f,
                progressStep = "Menyiapkan API Key video AI aktif...",
                activeKeyMasked = null,
                errorMessage = null,
                noKeysConfigured = false
            )
        }

        val request = KieVideoRequest(
            model = snapshot.selectedModel,
            prompt = cleanPrompt,
            referenceImageUris = snapshot.referenceImages.map { it.uri },
            audioEnabled = snapshot.audioEnabled,
            durationSec = snapshot.durationSec,
            resolution = snapshot.resolution,
            aspectRatio = snapshot.aspectRatio
        )

        activeJob = viewModelScope.launch {
            val geminiKey = StudioIntegrationRepository.getInstance(appContext).config.value.geminiCaptionKey
            val normRes = SmartTypoHelper.normalizeWithOptionalGemini(cleanPrompt, geminiKey)
            val finalRequest = if (normRes.wasCorrected && normRes.normalized.isNotBlank()) {
                _uiState.update {
                    it.copy(progressStep = "Typo dirapikan: \"${normRes.normalized.take(60)}\"...")
                }
                request.copy(prompt = normRes.normalized)
            } else {
                request
            }

            val result = videoRepo.generateVideo(finalRequest) { stepLabel, fraction, keyMasked ->
                _uiState.update {
                    it.copy(
                        progressStep = stepLabel,
                        progressFraction = fraction,
                        activeKeyMasked = keyMasked ?: it.activeKeyMasked
                    )
                }
            }

            when (result) {
                is KieVideoGenerationResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            progressFraction = 1f,
                            progressStep = "Video selesai dibuat!",
                            generatedVideoUrl = result.videoUrl,
                            completedModelName = result.modelUsed.displayName,
                            completedKeyMasked = result.keyMasked,
                            completedCreditsUsed = result.estimatedCredits,
                            errorMessage = null,
                            noKeysConfigured = false
                        )
                    }
                }
                is KieVideoGenerationResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            progressFraction = 0f,
                            progressStep = "",
                            errorMessage = result.message,
                            noKeysConfigured = result.noKeysConfigured
                        )
                    }
                }
            }
        }
    }

    private suspend fun decodeThumbnail(uri: Uri): ImageBitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            var sample = 1
            while (maxDim / sample > 360) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            appContext.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)?.asImageBitmap()
            }
        }.getOrNull()
    }

    companion object {
        const val MAX_PROMPT_CHARS = 2000
        const val MAX_REFERENCE_IMAGES = 5

        fun provideFactory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val appCtx = context.applicationContext
                    return VideoGeneratorViewModel(
                        appContext = appCtx,
                        videoRepo = KieVideoRepository(appCtx)
                    ) as T
                }
            }
    }
}
