package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.ChatMessage
import com.example.data.model.ContentPlanResult
import com.example.data.model.MusicStudioResult
import com.example.data.model.ScriptHookResult
import com.example.data.model.SeoPackageResult
import com.example.data.repository.CreatorAiRepository
import com.google.firebase.ai.type.AspectRatio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.UUID

sealed interface ToolUiState<out T> {
    data object Idle : ToolUiState<Nothing>
    data object Loading : ToolUiState<Nothing>
    data class Success<T>(val data: T) : ToolUiState<T>
    data class Error(val message: String) : ToolUiState<Nothing>
}

data class GambarkuResult(
    val bitmap: Bitmap,
    val promptUsed: String,
    val aspectRatioLabel: String
)

class CreatorToolsViewModel(
    private val aiRepository: CreatorAiRepository = CreatorAiRepository()
) : ViewModel() {

    private val _seoState = MutableStateFlow<ToolUiState<SeoPackageResult>>(ToolUiState.Idle)
    val seoState: StateFlow<ToolUiState<SeoPackageResult>> = _seoState.asStateFlow()

    private val _planState = MutableStateFlow<ToolUiState<ContentPlanResult>>(ToolUiState.Idle)
    val planState: StateFlow<ToolUiState<ContentPlanResult>> = _planState.asStateFlow()

    private val _gambarkuState = MutableStateFlow<ToolUiState<GambarkuResult>>(ToolUiState.Idle)
    val gambarkuState: StateFlow<ToolUiState<GambarkuResult>> = _gambarkuState.asStateFlow()

    private val _isEnhancingPrompt = MutableStateFlow(false)
    val isEnhancingPrompt: StateFlow<Boolean> = _isEnhancingPrompt.asStateFlow()

    private val _enhancedPromptText = MutableStateFlow<String?>(null)
    val enhancedPromptText: StateFlow<String?> = _enhancedPromptText.asStateFlow()

    private val _musicState = MutableStateFlow<ToolUiState<MusicStudioResult>>(ToolUiState.Idle)
    val musicState: StateFlow<ToolUiState<MusicStudioResult>> = _musicState.asStateFlow()

    private val _scriptState = MutableStateFlow<ToolUiState<ScriptHookResult>>(ToolUiState.Idle)
    val scriptState: StateFlow<ToolUiState<ScriptHookResult>> = _scriptState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                id = "welcome_msg",
                isFromUser = false,
                text = "Halo Kreator! Saya Konsultan Channel AI Kangbas Studio. Tanyakan ide konten, strategi monetisasi, atau evaluasi niche channel kamu!"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    fun generateSeo(topic: String, niche: String, language: String) {
        if (topic.isBlank()) {
            _seoState.value = ToolUiState.Error("Masukkan topik atau ide video terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            _seoState.value = ToolUiState.Loading
            try {
                val result = aiRepository.generateSeoPackage(
                    topic = topic.trim(),
                    niche = niche.trim().ifBlank { "Umum / Kreator Digital" },
                    language = language
                )
                _seoState.value = ToolUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "SEO generation timed out", e)
                _seoState.value = ToolUiState.Error("Permintaan SEO melebihi batas waktu 60 detik. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "SEO generation failed", e)
                _seoState.value = ToolUiState.Error(e.localizedMessage ?: "Gagal membuat paket SEO.")
            }
        }
    }

    fun generatePlan(
        niche: String,
        dayCount: Int,
        contentType: String,
        angle: String,
        language: String
    ) {
        if (niche.isBlank()) {
            _planState.value = ToolUiState.Error("Masukkan topik atau niche channel terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            _planState.value = ToolUiState.Loading
            try {
                val result = aiRepository.generateContentPlan(
                    niche = niche.trim(),
                    dayCount = dayCount,
                    contentType = contentType,
                    angle = angle,
                    language = language
                )
                _planState.value = ToolUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Content plan timed out", e)
                _planState.value = ToolUiState.Error("Penyusunan rencana konten melebihi 60 detik. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Content plan failed", e)
                _planState.value = ToolUiState.Error(e.localizedMessage ?: "Gagal menyusun Plan Konten.")
            }
        }
    }

    fun enhancePrompt(idea: String, style: String, onEnhanced: (String) -> Unit) {
        if (idea.isBlank()) return
        viewModelScope.launch {
            _isEnhancingPrompt.value = true
            try {
                val enhanced = aiRepository.enhanceImagePrompt(idea.trim(), style)
                _enhancedPromptText.value = enhanced
                onEnhanced(enhanced)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Enhance prompt failed", e)
                _gambarkuState.value = ToolUiState.Error(
                    e.localizedMessage ?: "Gagal menyempurnakan prompt."
                )
            } finally {
                _isEnhancingPrompt.value = false
            }
        }
    }

    fun generateImage(prompt: String, aspectRatioLabel: String, aspectRatio: AspectRatio) {
        if (prompt.isBlank()) {
            _gambarkuState.value = ToolUiState.Error("Masukkan deskripsi gambar atau thumbnail terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            _gambarkuState.value = ToolUiState.Loading
            try {
                val bitmap = aiRepository.generateImage(prompt.trim(), aspectRatio)
                _gambarkuState.value = ToolUiState.Success(
                    GambarkuResult(
                        bitmap = bitmap,
                        promptUsed = prompt.trim(),
                        aspectRatioLabel = aspectRatioLabel
                    )
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                _gambarkuState.value = ToolUiState.Error("Pembuatan gambar melebihi 60 detik. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _gambarkuState.value = ToolUiState.Error(
                    e.localizedMessage ?: "Gagal membuat gambar AI. Tambahkan API Key Kie.ai atau Gemini Key di Pengaturan."
                )
            }
        }
    }

    fun generateMusic(topic: String, genre: String, mood: String, language: String) {
        if (topic.isBlank()) {
            _musicState.value = ToolUiState.Error("Masukkan tema lagu atau cerita video terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            _musicState.value = ToolUiState.Loading
            try {
                val result = aiRepository.generateMusicConcept(
                    topic = topic.trim(),
                    genre = genre,
                    mood = mood,
                    language = language
                )
                _musicState.value = ToolUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Music generation timed out", e)
                _musicState.value = ToolUiState.Error("Pembuatan konsep musik melebihi 60 detik.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Music generation failed", e)
                _musicState.value = ToolUiState.Error(e.localizedMessage ?: "Gagal membuat konsep musik.")
            }
        }
    }

    fun generateScript(topic: String, platform: String, tone: String) {
        if (topic.isBlank()) {
            _scriptState.value = ToolUiState.Error("Masukkan topik video terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            _scriptState.value = ToolUiState.Loading
            try {
                val result = aiRepository.generateScriptAndHooks(
                    topic = topic.trim(),
                    platform = platform,
                    tone = tone
                )
                _scriptState.value = ToolUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Script generation timed out", e)
                _scriptState.value = ToolUiState.Error("Pembuatan naskah melebihi 60 detik.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Script generation failed", e)
                _scriptState.value = ToolUiState.Error(e.localizedMessage ?: "Gagal membuat naskah & hook.")
            }
        }
    }

    fun sendChatMessage(message: String) {
        val trimmed = message.trim()
        if (trimmed.isEmpty() || _isChatLoading.value) return

        val historyPairs = _chatMessages.value
            .filter { it.id != "welcome_msg" }
            .map { it.isFromUser to it.text }

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isFromUser = true,
            text = trimmed
        )
        _chatMessages.value = _chatMessages.value + userMsg
        _chatError.value = null
        _isChatLoading.value = true
        _streamingReply.value = ""

        viewModelScope.launch {
            val buffer = StringBuilder()
            try {
                withTimeout(60_000L) {
                    aiRepository.streamCreatorConsultant(historyPairs, trimmed).collect { chunk ->
                        buffer.append(chunk)
                        _streamingReply.value = buffer.toString()
                    }
                }
                val finalReply = buffer.toString().trim()
                if (finalReply.isNotEmpty()) {
                    _chatMessages.value = _chatMessages.value + ChatMessage(
                        id = UUID.randomUUID().toString(),
                        isFromUser = false,
                        text = finalReply
                    )
                } else {
                    _chatError.value = "Konsultan AI tidak mengembalikan jawaban."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat stream timed out", e)
                _chatError.value = "Respons konsultasi melebihi batas waktu 60 detik."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat stream failed", e)
                _chatError.value = e.localizedMessage ?: "Gagal menghubungi Konsultan Channel AI."
            } finally {
                _streamingReply.value = null
                _isChatLoading.value = false
            }
        }
    }

    fun clearChat() {
        _chatError.value = null
        _chatMessages.value = listOf(
            ChatMessage(
                id = "welcome_msg",
                isFromUser = false,
                text = "Sesi konsultasi baru dimulai! Ceritakan niche channel atau kendala konten kamu."
            )
        )
    }

    companion object {
        private const val TAG = "CreatorToolsVM"

        fun provideFactory(context: Context? = null): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                CreatorToolsViewModel(CreatorAiRepository(context?.applicationContext))
            }
        }
    }
}
