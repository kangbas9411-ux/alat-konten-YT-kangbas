package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.KieChatCompletionResult
import com.example.data.repository.KieChatMessagePayload
import com.example.data.repository.StudioIntegrationRepository
import com.example.util.SmartTypoHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class KieChatUiMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isFromUser: Boolean,
    val modelUsed: String? = null,
    val keyMasked: String? = null,
    val isWelcome: Boolean = false
)

data class KieChatErrorState(
    val message: String,
    val noKeysConfigured: Boolean,
    val failedPrompt: String
)

class KieAiChatViewModel(
    private val integrationRepo: StudioIntegrationRepository
) : ViewModel() {

    private val welcomeMessage = KieChatUiMessage(
        id = "kie_chat_welcome",
        text = "Halo! Pilih mode Gemini AI (pakai Gemini Key / Google Studio AI) atau ChatGPT / GPT (otomatis pakai kredit Kie.ai atau OpenAI API Key) di bar model atas.",
        isFromUser = false,
        modelUsed = DEFAULT_MODEL,
        isWelcome = true
    )

    private val _messages = MutableStateFlow(listOf(welcomeMessage))
    val messages: StateFlow<List<KieChatUiMessage>> = _messages.asStateFlow()

    private val _selectedModel = MutableStateFlow(DEFAULT_MODEL)
    val selectedModel: StateFlow<String> = _selectedModel.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorState = MutableStateFlow<KieChatErrorState?>(null)
    val errorState: StateFlow<KieChatErrorState?> = _errorState.asStateFlow()

    val availableModels: List<String> = listOf(
        "Gemini AI",
        "ChatGPT · GPT-4o",
        "ChatGPT · GPT-4o Mini",
        "gpt-6.2-sol",
        "gpt-5.2",
        "deepseek-chat"
    )

    fun selectModel(model: String) {
        _selectedModel.value = model
    }

    fun sendMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _isLoading.value) return

        val userMsg = KieChatUiMessage(
            text = prompt,
            isFromUser = true
        )
        _messages.value = _messages.value + userMsg
        executeCompletion(promptForRetry = prompt, forceStudioAi = false)
    }

    fun retryLastMessage(useStudioAi: Boolean = false) {
        val err = _errorState.value ?: return
        if (_isLoading.value) return
        executeCompletion(promptForRetry = err.failedPrompt, forceStudioAi = useStudioAi)
    }

    fun clearChat() {
        _messages.value = listOf(welcomeMessage)
        _errorState.value = null
    }

    private fun executeCompletion(promptForRetry: String, forceStudioAi: Boolean) {
        _errorState.value = null
        _isLoading.value = true

        val rawHistory = _messages.value
            .filter { !it.isWelcome }
            .map { msg ->
                KieChatMessagePayload(
                    role = if (msg.isFromUser) "user" else "assistant",
                    content = msg.text
                )
            }

        val model = if (forceStudioAi) "Gemini AI" else _selectedModel.value
        val isGeminiMode = model.startsWith("Gemini", ignoreCase = true)
        val personaInstruction = if (isGeminiMode) {
            "Kamu adalah Gemini AI yang cerdas, ramah, terstruktur, dan membantu pengguna dalam Bahasa Indonesia untuk segala topik (riset, penulisan, coding, ide konten, dan sehari-hari). ${SmartTypoHelper.TYPO_TOLERANT_AI_INSTRUCTION}"
        } else {
            "Kamu adalah asisten ChatGPT yang akurat, responsif, dan terstruktur dalam Bahasa Indonesia untuk menjawab pertanyaan apa pun, menulis naskah, coding, maupun ide kreatif. ${SmartTypoHelper.TYPO_TOLERANT_AI_INSTRUCTION}"
        }

        viewModelScope.launch {
            val geminiKey = integrationRepo.config.value.geminiCaptionKey
            val fixedLastPrompt = if (rawHistory.isNotEmpty() && rawHistory.last().role == "user") {
                SmartTypoHelper.normalizeWithOptionalGemini(rawHistory.last().content, geminiKey).normalized
            } else null

            val normalizedHistory = if (fixedLastPrompt != null && rawHistory.isNotEmpty()) {
                rawHistory.dropLast(1) + rawHistory.last().copy(content = fixedLastPrompt)
            } else {
                rawHistory
            }

            val historyWithSystem = listOf(
                KieChatMessagePayload(
                    role = "system",
                    content = personaInstruction
                )
            ) + normalizedHistory

            val initialResult = integrationRepo.sendKieChatCompletion(history = historyWithSystem, model = model)
            val finalResult = if (initialResult is KieChatCompletionResult.Failure && initialResult.noKeysConfigured && !isGeminiMode) {
                integrationRepo.sendGeminiStudioChatCompletion(historyWithSystem)
            } else {
                initialResult
            }

            when (finalResult) {
                is KieChatCompletionResult.Success -> {
                    _messages.value = _messages.value + KieChatUiMessage(
                        text = finalResult.replyText,
                        isFromUser = false,
                        modelUsed = finalResult.modelUsed,
                        keyMasked = finalResult.keyMasked
                    )
                    _errorState.value = null
                }
                is KieChatCompletionResult.Failure -> {
                    _errorState.value = KieChatErrorState(
                        message = finalResult.message,
                        noKeysConfigured = finalResult.noKeysConfigured,
                        failedPrompt = promptForRetry
                    )
                }
            }
            _isLoading.value = false
        }
    }

    companion object {
        const val DEFAULT_MODEL = "Gemini AI"

        fun provideFactory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return KieAiChatViewModel(
                        StudioIntegrationRepository.getInstance(context.applicationContext)
                    ) as T
                }
            }
    }
}
