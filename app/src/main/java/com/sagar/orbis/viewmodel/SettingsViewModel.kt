package com.sagar.orbis.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sagar.orbis.data.SettingsRepository
import com.sagar.orbis.util.GenerativeAIEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository(application)

    val geminiApiKey: StateFlow<String> = repository.geminiApiKey.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    val geminiModel: StateFlow<String> = repository.geminiModel.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "gemini-1.5-flash"
    )

    private val _apiVerificationResult = MutableStateFlow<Result<String>?>(null)
    val apiVerificationResult: StateFlow<Result<String>?> = _apiVerificationResult.asStateFlow()

    private val _availableGeminiModels = MutableStateFlow<List<GenerativeAIEngine.ModelMetadata>>(emptyList())
    val availableGeminiModels: StateFlow<List<GenerativeAIEngine.ModelMetadata>> = _availableGeminiModels.asStateFlow()

    init {
        viewModelScope.launch {
            repository.geminiApiKey.collect { key ->
                if (key.isNotBlank()) {
                    fetchModels()
                }
            }
        }
    }

    fun updateGeminiApiKey(key: String) {
        val trimmedKey = key.trim()
        _apiVerificationResult.value = null
        if (trimmedKey.isNotBlank()) {
            GenerativeAIEngine.setApiKey(trimmedKey, geminiModel.value)
        }
        viewModelScope.launch {
            repository.updateGeminiApiKey(trimmedKey)
        }
    }

    fun updateGeminiModel(model: String) {
        _apiVerificationResult.value = null
        if (geminiApiKey.value.isNotBlank()) {
            GenerativeAIEngine.setApiKey(geminiApiKey.value, model)
        }
        viewModelScope.launch {
            repository.updateGeminiModel(model)
        }
    }

    fun verifyApiKey(key: String = geminiApiKey.value, model: String? = null) {
        viewModelScope.launch {
            val targetModel = model ?: geminiModel.value
            val result = GenerativeAIEngine.verifyApiKey(key, targetModel)
            _apiVerificationResult.value = result
            if (result.isSuccess) {
                fetchModels()
            }
        }
    }

    fun fetchModels() {
        viewModelScope.launch {
            val result = GenerativeAIEngine.fetchAvailableModels(geminiApiKey.value)
            if (result.isSuccess) {
                _availableGeminiModels.value = result.getOrNull() ?: emptyList()
            }
        }
    }
}
