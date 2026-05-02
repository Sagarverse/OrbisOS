package com.sagar.orbis.util

import android.util.Log
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

object GenerativeAIEngine {
    
    private var generativeModel: GenerativeModel? = null
    private var currentApiKey: String = ""
    private var currentModel: String = "gemini-1.5-flash"
    private val client = OkHttpClient()
    
    fun setApiKey(apiKey: String, modelName: String = "gemini-1.5-flash") {
        Log.d("GenerativeAIEngine", "setApiKey called with key length: ${apiKey.length}, model: $modelName")
        if (apiKey.isNotBlank()) {
            currentApiKey = apiKey
            currentModel = modelName
            generativeModel = GenerativeModel(
                modelName = modelName,
                apiKey = apiKey,
                generationConfig = generationConfig {
                    temperature = 0.7f
                    topK = 40
                    topP = 0.95f
                    maxOutputTokens = 1024
                }
            )
            Log.d("GenerativeAIEngine", "Gemini model initialized successfully. isApiKeySet: ${isApiKeySet()}")
        } else {
            Log.w("GenerativeAIEngine", "setApiKey called with blank key")
        }
    }
    
    suspend fun verifyApiKey(apiKey: String, modelName: String? = null): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(Exception("API Key is empty"))
        
        try {
            val result = fetchAvailableModels(apiKey)
            if (result.isSuccess) {
                val models = result.getOrNull()
                if (!models.isNullOrEmpty()) {
                    Result.success("Success: Found ${models.size} models")
                } else {
                    Result.failure(Exception("No models found for this key"))
                }
            } else {
                Result.failure(result.exceptionOrNull() ?: Exception("Verification failed"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    data class ModelMetadata(
        val name: String,
        val displayName: String,
        val description: String,
        val supportsGenerate: Boolean
    )

    suspend fun fetchAvailableModels(apiKey: String): Result<List<ModelMetadata>> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(Exception("API Key is required"))
        
        try {
            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models?key=$apiKey")
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                val errorBody = response.body?.string() ?: ""
                val code = response.code
                val message = when (code) {
                    400 -> "Bad Request: Check API format"
                    401 -> "Invalid API Key: Unauthorized"
                    403 -> "Forbidden: Key restricted or trial ended"
                    429 -> "Quota Exceeded: Too many requests"
                    else -> "HTTP $code: $errorBody"
                }
                return@withContext Result.failure(Exception(message))
            }

            val bodyString = response.body?.string() ?: "{}"
            val jsonResponse = JSONObject(bodyString)
            val modelsArray = jsonResponse.optJSONArray("models") ?: return@withContext Result.success(emptyList<ModelMetadata>())
            
            val modelList = mutableListOf<ModelMetadata>()
            for (i in 0 until modelsArray.length()) {
                val modelObj = modelsArray.getJSONObject(i)
                val name = modelObj.getString("name").substringAfter("models/")
                val displayName = modelObj.optString("displayName", name)
                val description = modelObj.optString("description", "")
                
                val methods = modelObj.optJSONArray("supportedGenerationMethods")
                var supportsGenerate = false
                if (methods != null) {
                    for (j in 0 until methods.length()) {
                        val method = methods.getString(j)
                        if (method == "generateContent" || method == "generateText") {
                            supportsGenerate = true
                            break
                        }
                    }
                } 
                
                if (name.contains("gemini", ignoreCase = true)) {
                    val isSupported = supportsGenerate || 
                                     name.contains("1.5") || 
                                     name.contains("2.0") || 
                                     name.contains("pro") || 
                                     name.contains("flash")
                    
                    modelList.add(ModelMetadata(name, displayName, description, isSupported))
                }
            }
            
            val sortedList = modelList.sortedWith(
                compareByDescending<ModelMetadata> { it.name.contains("2.0") }
                    .thenByDescending { it.name.contains("1.5") }
                    .thenByDescending { it.name.contains("pro") }
                    .thenByDescending { it.name.contains("flash") }
                    .thenBy { it.name }
            )
            
            Result.success(sortedList)
        } catch (e: Exception) {
            Log.e("GenerativeAIEngine", "Failed to fetch models", e)
            Result.failure(e)
        }
    }
    
    fun isApiKeySet(): Boolean = currentApiKey.isNotBlank() && generativeModel != null
    
    fun generateStreamingResponse(prompt: String): Flow<String> = flow {
        if (isApiKeySet()) {
            try {
                val systemPrompt = """You are ORBIS, an advanced AI assistant deeply integrated into Orbis OS. 
                    |Speak directly to the user in a natural, concise, and friendly tone. Start answering immediately without repetitive robotic greetings.
                    |Use **bold** for emphasis on important words, but do not use any other markdown formatting.
                    |Current user request: $prompt""".trimMargin()
                
                val response = generativeModel?.generateContentStream(systemPrompt)
                var fullText = ""
                
                response?.collect { chunk ->
                    chunk.text?.let { text ->
                        fullText += text
                        emit(text)
                    }
                }
                
                if (fullText.isEmpty()) {
                    emit("I'm having trouble responding right now. Please try again.")
                }
            } catch (e: Exception) {
                Log.e("GenerativeAIEngine", "Gemini API error: ${e.javaClass.simpleName} - ${e.message}", e)
                emitFallbackResponse(prompt, isError = true).collect { emit(it) }
            }
        } else {
            emitFallbackResponse(prompt).collect { emit(it) }
        }
    }.flowOn(Dispatchers.IO)
    
    private fun emitFallbackResponse(prompt: String, isError: Boolean = false): Flow<String> = flow {
        val lowerPrompt = prompt.lowercase()
        delay(300)
        
        val fullResponse = when {
            lowerPrompt.contains("hello") || lowerPrompt.contains("hi") || lowerPrompt.contains("hey") -> 
                "Hello! I'm ORBIS, your AI assistant. I can help you open apps, check hardware status, or answer questions. What would you like to do?"
            lowerPrompt.contains("what can you do") || lowerPrompt.contains("help") ->
                "I can help you with:\n• Opening apps\n• Hardware controls (WiFi, Bluetooth, etc.)\n• General information\n\nTip: Add a Gemini API key in Settings for smarter responses!"
            lowerPrompt.contains("who are you") || lowerPrompt.contains("your name") ->
                "I'm ORBIS, the AI core of Orbis OS. I'm here to provide a seamless, high-tech interface for your mobile experience."
            else -> 
                "I heard: \"$prompt\"\n\nFor smarter responses, add your Gemini API key in Settings → AI Assistant."
        }
        
        val errorSuffix = if (isError) "\n\n(Note: Gemini API encountered an error. Please check your key in Settings.)" else ""
        val finalResponse = fullResponse + errorSuffix
        
        val words = finalResponse.split(" ")
        for (i in words.indices) {
            emit(words[i] + if (i < words.size - 1) " " else "")
            delay((20..60).random().toLong())
        }
    }
}
