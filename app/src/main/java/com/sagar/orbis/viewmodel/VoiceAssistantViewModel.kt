package com.sagar.orbis.viewmodel

import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sagar.orbis.ai.AssistantIntelligence
import com.sagar.orbis.ai.AssistantIntent
import com.sagar.orbis.ai.VoiceSpeaker
import com.sagar.orbis.data.SettingsRepository
import com.sagar.orbis.util.AppManager
import com.sagar.orbis.util.GenerativeAIEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

sealed class AssistantState {
    object Idle : AssistantState()
    object Listening : AssistantState()
    data class Processing(val text: String) : AssistantState()
    data class Generating(val partialText: String) : AssistantState()
    data class Success(val response: String, val category: String? = null) : AssistantState()
    data class Error(val message: String) : AssistantState()
}

class VoiceAssistantViewModel(application: Application) : AndroidViewModel(application) {
    private val speechRecognizer by lazy { SpeechRecognizer.createSpeechRecognizer(application) }
    private val settingsRepository by lazy { SettingsRepository(application) }
    private val voiceSpeaker by lazy { VoiceSpeaker(application) }
    
    private val _state = MutableStateFlow<AssistantState>(AssistantState.Idle)
    val state: StateFlow<AssistantState> = _state.asStateFlow()

    private val _recognizedText = MutableStateFlow("")
    val recognizedText: StateFlow<String> = _recognizedText.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()
    
    private val recognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = AssistantState.Listening
        }
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {
            _rmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
        }
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {
            _state.value = AssistantState.Processing("Analyzing...")
        }
        override fun onError(error: Int) {
            val errorMessage = when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                SpeechRecognizer.ERROR_NETWORK -> "Network error"
                SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that"
                else -> "Speech Error: $error"
            }
            Log.e("VoiceAssistant", "Speech Error: $error -> $errorMessage")
            _state.value = AssistantState.Error(errorMessage)
        }
        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull() ?: ""
            _recognizedText.value = text
            processCommand(text)
        }
        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull() ?: ""
            if (text.isNotBlank()) {
                _recognizedText.value = text
            }
        }
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    init {
        speechRecognizer.setRecognitionListener(recognitionListener)
        
        viewModelScope.launch {
            combine(
                settingsRepository.geminiApiKey,
                settingsRepository.geminiModel
            ) { apiKey, model -> apiKey to model }
                .collectLatest { (apiKey, model) ->
                    Log.d("VoiceAssistant", "Flow emitted API Key: ${apiKey.take(4)}..., Model: $model")
                    val trimmedKey = apiKey.trim()
                    if (trimmedKey.isNotBlank()) {
                        GenerativeAIEngine.setApiKey(trimmedKey, model)
                    }
                }
        }
    }

    fun handleTrigger() {
        Log.d("VoiceAssistant", "handleTrigger called. Current state: ${_state.value}")
        when (_state.value) {
            is AssistantState.Listening, 
            is AssistantState.Processing, 
            is AssistantState.Generating -> {
                stopAssistant()
            }
            else -> {
                startListening()
            }
        }
    }

    fun stopAssistant() {
        voiceSpeaker.stop()
        try {
            speechRecognizer.stopListening()
            speechRecognizer.cancel()
        } catch (e: Exception) {
            Log.e("VoiceAssistant", "Error stopping recognizer", e)
        }
        _state.value = AssistantState.Idle
        _recognizedText.value = ""
    }

    fun startListening() {
        _recognizedText.value = ""
        voiceSpeaker.stop()
        _state.value = AssistantState.Listening
        
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }

        try {
            speechRecognizer.startListening(intent)
        } catch (e: Exception) {
            Log.e("VoiceAssistant", "Failed to start listening", e)
            _state.value = AssistantState.Error("Could not start recognition")
        }
    }

    private fun processCommand(command: String) {
        viewModelScope.launch {
            _state.value = AssistantState.Processing("Thinking...")
            val intent = AssistantIntelligence.parseIntent(command)
            executeIntent(intent, command)
        }
    }

    private suspend fun executeIntent(intent: AssistantIntent, originalCommand: String) {
        when (intent) {
            is AssistantIntent.AppControl -> {
                if (intent.action == "open") {
                    launchApp(intent.app)
                }
            }
            is AssistantIntent.Answer -> {
                _state.value = AssistantState.Success(intent.text)
                voiceSpeaker.speak(intent.text)
            }
            is AssistantIntent.Productivity -> {
                handleProductivity(intent)
            }
            is AssistantIntent.HardwareControl -> {
                handleHardware(intent)
            }
            is AssistantIntent.Information -> {
                generateAIResponse(originalCommand)
            }
            else -> {
                generateAIResponse(originalCommand)
            }
        }
    }

    private fun handleProductivity(intent: AssistantIntent.Productivity) {
        val context = getApplication<Application>()
        when (intent.type) {
            "timer" -> {
                val duration = (intent.details["duration"] as? Number)?.toInt() ?: 
                              (intent.details["time"] as? String)?.filter { it.isDigit() }?.toIntOrNull() ?: 60
                
                val timerIntent = Intent(android.provider.AlarmClock.ACTION_SET_TIMER).apply {
                    putExtra(android.provider.AlarmClock.EXTRA_LENGTH, duration)
                    putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, "Orbis Timer")
                    putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, false)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                
                try {
                    context.startActivity(timerIntent)
                    val msg = "Starting a timer for $duration seconds."
                    _state.value = AssistantState.Success(msg)
                    voiceSpeaker.speak(msg)
                } catch (e: Exception) {
                    _state.value = AssistantState.Error("Could not start timer")
                }
            }
            "alarm" -> {
                // Implementation for alarm if needed
            }
        }
    }

    private fun handleHardware(intent: AssistantIntent.HardwareControl) {
        val msg = "Executing ${intent.action} on ${intent.device}"
        _state.value = AssistantState.Success(msg)
        voiceSpeaker.speak(msg)
        // Here you would add logic for WiFi, Bluetooth, Flashlight etc.
    }

    private suspend fun generateAIResponse(command: String) {
        _state.value = AssistantState.Processing("Generating...")
        try {
            var fullResponse = ""
            GenerativeAIEngine.generateStreamingResponse(command).collect { chunk ->
                fullResponse += chunk
                _state.value = AssistantState.Generating(fullResponse)
            }
            _state.value = AssistantState.Success(fullResponse)
            voiceSpeaker.speak(fullResponse)
        } catch (e: Exception) {
            Log.e("VoiceAssistant", "Generation Failed", e)
            _state.value = AssistantState.Error("Generation failed: ${e.message}")
        }
    }

    private suspend fun launchApp(appName: String) {
        val apps = AppManager.getInstalledApps(getApplication())
        val targetApp = apps.find { it.name.lowercase().contains(appName.lowercase()) }
        
        if (targetApp != null) {
            val intent = getApplication<Application>().packageManager.getLaunchIntentForPackage(targetApp.packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                getApplication<Application>().startActivity(intent)
                val msg = "Opening ${targetApp.name}"
                _state.value = AssistantState.Success(msg)
                voiceSpeaker.speak(msg)
            }
        } else {
            val msg = "I couldn't find $appName"
            _state.value = AssistantState.Error(msg)
            voiceSpeaker.speak(msg)
        }
    }

    fun resetState() {
        voiceSpeaker.stop()
        _state.value = AssistantState.Idle
        _recognizedText.value = ""
    }

    override fun onCleared() {
        super.onCleared()
        speechRecognizer.destroy()
        voiceSpeaker.shutdown()
    }
}
