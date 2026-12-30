package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.local.JarvisDatabase
import com.example.data.local.LocalAssistantRepository
import com.example.data.local.PreferencesRepository
import com.example.data.model.AppTab
import com.example.data.model.BriefingCategory
import com.example.data.model.BriefingRecord
import com.example.data.model.ChatMessage
import com.example.data.model.CoreState
import com.example.data.model.JarvisPreferences
import com.example.data.model.MessageRole
import com.example.data.model.QuickProtocol
import com.example.data.model.SystemTelemetry
import com.example.data.telemetry.SystemTelemetryProvider
import com.example.voice.JarvisVoiceController
import com.example.voice.VoiceState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class JarvisUiState(
    val selectedTab: AppTab = AppTab.COMMAND,
    val selectedBriefingCategory: BriefingCategory = BriefingCategory.ALL,
    val inputText: String = "",
    val attachedImageUri: String? = null,
    val isThinking: Boolean = false,
    val isGeneratingBriefing: Boolean = false,
    val streamingResponse: String = "",
    val latestAssistantMessage: ChatMessage? = null,
    val messages: List<ChatMessage> = emptyList(),
    val briefings: List<BriefingRecord> = emptyList(),
    val telemetry: SystemTelemetry = SystemTelemetry(),
    val preferences: JarvisPreferences = JarvisPreferences(),
    val voiceState: VoiceState = VoiceState(),
    val isLiveAiConnected: Boolean = false,
    val statusNotice: String? = null
) {
    val coreState: CoreState
        get() = when {
            voiceState.isListening -> CoreState.LISTENING
            isThinking || isGeneratingBriefing -> CoreState.THINKING
            voiceState.isSpeaking -> CoreState.SPEAKING
            else -> CoreState.IDLE
        }

    val filteredBriefings: List<BriefingRecord>
        get() = if (selectedBriefingCategory == BriefingCategory.ALL) {
            briefings
        } else {
            briefings.filter { it.category == selectedBriefingCategory }
        }
}

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val database = JarvisDatabase.getInstance(application)
    private val localRepo = LocalAssistantRepository(database.messageDao(), database.briefingDao())
    private val prefsRepo = PreferencesRepository(application)
    private val telemetryProvider = SystemTelemetryProvider(application)
    private val aiRepository: AiRepository = PlaceholderAiRepository()

    private val voiceController = JarvisVoiceController(application) { spokenText ->
        submitCommand(spokenText)
    }

    private val _selectedTab = MutableStateFlow(AppTab.COMMAND)
    private val _selectedBriefingCategory = MutableStateFlow(BriefingCategory.ALL)
    private val _inputText = MutableStateFlow("")
    private val _attachedImageUri = MutableStateFlow<String?>(null)
    private val _isThinking = MutableStateFlow(false)
    private val _isGeneratingBriefing = MutableStateFlow(false)
    private val _streamingResponse = MutableStateFlow("")
    private val _telemetry = MutableStateFlow(telemetryProvider.snapshot())
    private val _statusNotice = MutableStateFlow<String?>(null)

    private var activeStreamJob: Job? = null

    val uiState: StateFlow<JarvisUiState> = combine(
        combine(
            _selectedTab,
            _selectedBriefingCategory,
            _inputText,
            _attachedImageUri,
            _isThinking
        ) { tab, category, input, imageUri, thinking ->
            UiPartA(tab, category, input, imageUri, thinking)
        },
        combine(
            _isGeneratingBriefing,
            _streamingResponse,
            _telemetry,
            _statusNotice,
            voiceController.state
        ) { genBriefing, stream, telemetry, notice, voice ->
            UiPartB(genBriefing, stream, telemetry, notice, voice)
        },
        localRepo.messages,
        localRepo.briefings,
        prefsRepo.preferences
    ) { partA, partB, messages, briefings, prefs ->
        JarvisUiState(
            selectedTab = partA.tab,
            selectedBriefingCategory = partA.category,
            inputText = partA.input,
            attachedImageUri = partA.imageUri,
            isThinking = partA.thinking,
            isGeneratingBriefing = partB.isGeneratingBriefing,
            streamingResponse = partB.streamingResponse,
            latestAssistantMessage = messages.lastOrNull { it.role == MessageRole.ASSISTANT },
            messages = messages,
            briefings = briefings,
            telemetry = partB.telemetry,
            preferences = prefs,
            voiceState = partB.voiceState,
            isLiveAiConnected = aiRepository.isLiveModelConnected,
            statusNotice = partB.notice ?: partB.voiceState.lastError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = JarvisUiState(
            telemetry = _telemetry.value,
            isLiveAiConnected = aiRepository.isLiveModelConnected
        )
    )

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
        if (tab == AppTab.SYSTEMS) {
            refreshTelemetry()
        }
    }

    fun navigateBackToCommand() {
        _selectedTab.value = AppTab.COMMAND
    }

    fun selectBriefingCategory(category: BriefingCategory) {
        _selectedBriefingCategory.value = category
    }

    fun updateInputText(value: String) {
        _inputText.value = value
    }

    fun attachImage(uri: Uri?) {
        _attachedImageUri.value = uri?.toString()
        if (uri != null) {
            _statusNotice.value = "Image attached locally for multimodal preview."
        }
    }

    fun clearAttachedImage() {
        _attachedImageUri.value = null
    }

    fun refreshTelemetry() {
        _telemetry.value = telemetryProvider.snapshot()
    }

    fun runProtocol(protocol: QuickProtocol) {
        submitCommand(
            overridePrompt = protocol.prompt,
            protocolTag = protocol.code
        )
    }

    fun submitCommand(
        overridePrompt: String? = null,
        protocolTag: String? = null
    ) {
        val text = (overridePrompt ?: _inputText.value).trim()
        val imageUri = _attachedImageUri.value
        if (text.isBlank() && imageUri == null) return

        val effectivePrompt = text.ifBlank { "Analyze the attached image." }
        _inputText.value = ""
        _attachedImageUri.value = null
        refreshTelemetry()

        activeStreamJob?.cancel()
        activeStreamJob = viewModelScope.launch {
            voiceController.stopSpeaking()
            val prefs = uiState.value.preferences
            val telemetry = _telemetry.value

            localRepo.saveMessage(
                ChatMessage(
                    role = MessageRole.USER,
                    content = effectivePrompt,
                    imageUri = imageUri,
                    isSampleResponse = false,
                    protocolTag = protocolTag
                )
            )

            _isThinking.value = true
            _streamingResponse.value = ""
            val latest = StringBuilder()

            try {
                aiRepository.streamReply(
                    prompt = effectivePrompt,
                    operatorName = prefs.operatorName,
                    telemetry = telemetry,
                    hasImageAttachment = imageUri != null
                ).collect { chunk ->
                    latest.clear()
                    latest.append(chunk)
                    _streamingResponse.value = chunk
                }

                val finalReply = latest.toString().trim()
                if (finalReply.isNotEmpty()) {
                    localRepo.saveMessage(
                        ChatMessage(
                            role = MessageRole.ASSISTANT,
                            content = finalReply,
                            isSampleResponse = !aiRepository.isLiveModelConnected,
                            protocolTag = protocolTag
                        )
                    )
                    if (prefs.ttsEnabled) {
                        voiceController.speak(
                            text = finalReply,
                            rate = prefs.speechRate,
                            pitch = prefs.speechPitch
                        )
                    }
                }
            } finally {
                _isThinking.value = false
                _streamingResponse.value = ""
            }
        }
    }

    fun generateBriefing(category: BriefingCategory) {
        if (_isGeneratingBriefing.value) return
        refreshTelemetry()
        viewModelScope.launch {
            _isGeneratingBriefing.value = true
            try {
                val targetCategory = if (category == BriefingCategory.ALL) {
                    BriefingCategory.MORNING
                } else {
                    category
                }
                val record = aiRepository.generateBriefing(
                    category = targetCategory,
                    operatorName = uiState.value.preferences.operatorName,
                    telemetry = _telemetry.value
                )
                localRepo.saveBriefing(record)
                _statusNotice.value = "${targetCategory.displayName} sample briefing saved."
                if (uiState.value.preferences.ttsEnabled) {
                    voiceController.speak(
                        text = "${record.title}. ${record.summary}",
                        rate = uiState.value.preferences.speechRate,
                        pitch = uiState.value.preferences.speechPitch
                    )
                }
            } finally {
                _isGeneratingBriefing.value = false
            }
        }
    }

    fun startVoiceListening() {
        voiceController.startListening()
    }

    fun stopVoiceListening() {
        voiceController.stopListening()
    }

    fun speakText(text: String) {
        val prefs = uiState.value.preferences
        voiceController.speak(text, rate = prefs.speechRate, pitch = prefs.speechPitch)
    }

    fun stopSpeaking() {
        voiceController.stopSpeaking()
    }

    fun testVoice() {
        val prefs = uiState.value.preferences
        voiceController.speak(
            text = "Systems nominal, ${prefs.operatorName}. Audio output verified and ready.",
            rate = prefs.speechRate,
            pitch = prefs.speechPitch
        )
    }

    fun updateOperatorName(name: String) {
        viewModelScope.launch {
            prefsRepo.setOperatorName(name)
            _statusNotice.value = "Operator callsign updated."
        }
    }

    fun updateTtsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setTtsEnabled(enabled)
            if (!enabled) voiceController.stopSpeaking()
        }
    }

    fun updateSpeechRate(rate: Float) {
        viewModelScope.launch { prefsRepo.setSpeechRate(rate) }
    }

    fun updateSpeechPitch(pitch: Float) {
        viewModelScope.launch { prefsRepo.setSpeechPitch(pitch) }
    }

    fun clearMessages() {
        viewModelScope.launch {
            localRepo.clearMessages()
            _statusNotice.value = "Command conversation log cleared."
        }
    }

    fun deleteBriefing(id: Long) {
        viewModelScope.launch {
            localRepo.deleteBriefing(id)
        }
    }

    fun clearNotice() {
        _statusNotice.value = null
        voiceController.clearError()
    }

    override fun onCleared() {
        super.onCleared()
        activeStreamJob?.cancel()
        voiceController.release()
    }

    private data class UiPartA(
        val tab: AppTab,
        val category: BriefingCategory,
        val input: String,
        val imageUri: String?,
        val thinking: Boolean
    )

    private data class UiPartB(
        val isGeneratingBriefing: Boolean,
        val streamingResponse: String,
        val telemetry: SystemTelemetry,
        val notice: String?,
        val voiceState: VoiceState
    )
}
