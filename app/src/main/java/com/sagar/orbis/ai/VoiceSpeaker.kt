package com.sagar.orbis.ai

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.util.Log
import java.util.*

class VoiceSpeaker(context: Context) {
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    
    private val speechQueue = LinkedList<String>()
    
    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isInitialized = true
                configureVoice()
                Log.d("VoiceSpeaker", "TTS Initialized Successfully")
                while (speechQueue.isNotEmpty()) {
                    speak(speechQueue.poll() ?: "")
                }
            } else {
                Log.e("VoiceSpeaker", "TTS Initialization Failed")
            }
        }
    }
    
    private fun configureVoice() {
        val currentTts = tts ?: return
        
        val result = currentTts.setLanguage(Locale.US)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.e("VoiceSpeaker", "Language not supported or missing data")
        }
        
        try {
            val voices = currentTts.voices
            if (voices != null) {
                val preferredVoice = voices.firstOrNull { 
                    it.name.contains("network", ignoreCase = true) && 
                    it.locale.language == "en" && 
                    !it.isNetworkConnectionRequired 
                } ?: voices.firstOrNull { 
                    it.name.contains("en-us-x-sfg", ignoreCase = true) || 
                    it.name.contains("en-gb-x-rjs", ignoreCase = true) 
                } ?: voices.firstOrNull { it.locale.language == "en" && it.quality > Voice.QUALITY_NORMAL }
                
                if (preferredVoice != null) {
                    currentTts.voice = preferredVoice
                }
            }
        } catch (e: Exception) {
            Log.e("VoiceSpeaker", "Failed to configure specific voice, falling back to default", e)
        }
        
        currentTts.setSpeechRate(1.05f) 
        currentTts.setPitch(1.1f) 
    }
    
    fun speak(text: String, flush: Boolean = false) {
        if (text.isBlank()) return
        
        val cleanText = text.replace(Regex("[*_#~`]|(\\[.*?\\]\\(.*?\\))"), "").trim()
        
        if (!isInitialized) {
            if (flush) speechQueue.clear()
            speechQueue.add(cleanText)
            return
        }
        
        val queueMode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        
        val params = android.os.Bundle()
        params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, UUID.randomUUID().toString())
        
        tts?.speak(cleanText, queueMode, params, params.getString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID))
    }
    
    fun stop() {
        speechQueue.clear()
        tts?.stop()
    }
    
    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
    }
}
