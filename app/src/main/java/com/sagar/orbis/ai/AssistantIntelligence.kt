package com.sagar.orbis.ai

import android.util.Log
import com.sagar.orbis.util.GenerativeAIEngine
import kotlinx.coroutines.flow.toList
import org.json.JSONObject

sealed class AssistantIntent {
    data class HardwareControl(val device: String, val action: String, val value: Any? = null) : AssistantIntent()
    data class AppControl(val app: String, val action: String) : AssistantIntent()
    data class Communicate(val contact: String, val type: String, val message: String? = null) : AssistantIntent()
    data class Productivity(val type: String, val action: String, val details: Map<String, Any?> = emptyMap()) : AssistantIntent()
    data class Information(val query: String) : AssistantIntent()
    data class Utility(val type: String, val params: Map<String, Any?> = emptyMap()) : AssistantIntent()
    data class MediaControl(val action: String) : AssistantIntent()
    data class Answer(val text: String) : AssistantIntent()
    object Unknown : AssistantIntent()
}

object AssistantIntelligence {
    private const val TAG = "OrbisAI"
    
    private val SYSTEM_PROMPT = """
        You are ORBIS, the intelligent core of Orbis OS. Your goal is to parse user requests into structured JSON intents.
        Categories and Actions:
        1. HARDWARE: devices (flashlight, wifi, bluetooth, brightness, volume, hotspot, airplane), actions (on, off, toggle, increase, decrease, set)
        2. APPS: apps (name), actions (open, close, recents)
        3. COMM: type (call, sms, whatsapp), contact (name), message (text)
        4. PRODUCTIVITY: type (alarm, timer, reminder, note, schedule), actions (set, show, add), details (time, label, content)
        5. MEDIA: actions (play, pause, next, prev, vol_up, vol_down)
        6. UTILITY: type (calc, currency, stopwatch, coin, dice), params (expression, amount, from, to)
        7. INFO: query (text) - used for general questions that don't fit above.

        Output ONLY a JSON object in this format:
        {
          "type": "HARDWARE|APPS|COMM|PRODUCTIVITY|MEDIA|UTILITY|INFO|ANSWER",
          "action": "action_name",
          "target": "target_name",
          "details": { ... },
          "response": "Brief verbal confirmation"
        }
        
        Example: "Turn on flashlight" -> {"type":"HARDWARE", "action":"on", "target":"flashlight", "response":"Flashlight activated."}
    """.trimIndent()

    suspend fun parseIntent(command: String): AssistantIntent {
        val localIntent = parseLocalIntent(command)
        if (localIntent !is AssistantIntent.Unknown) {
            return localIntent
        }

        if (!GenerativeAIEngine.isApiKeySet()) return AssistantIntent.Unknown
        
        try {
            val fullPrompt = "$SYSTEM_PROMPT\n\nUser request: \"$command\"\nJSON Output:"
            val responseFlow = GenerativeAIEngine.generateStreamingResponse(fullPrompt)
            val fullResponse = responseFlow.toList().joinToString("")
            if (fullResponse.isEmpty()) return AssistantIntent.Unknown
            
            val jsonStr = extractJson(fullResponse)
            val json = JSONObject(jsonStr)
            
            val type = json.optString("type")
            val action = json.optString("action")
            val target = json.optString("target")
            val response = json.optString("response")
            
            val details = mutableMapOf<String, Any?>()
            val detailsJson = json.optJSONObject("details")
            detailsJson?.keys()?.forEach { key ->
                details[key] = detailsJson.get(key)
            }

            return when (type) {
                "HARDWARE" -> AssistantIntent.HardwareControl(target, action, details["value"])
                "APPS" -> AssistantIntent.AppControl(target, action)
                "COMM" -> AssistantIntent.Communicate(target, action, details["message"]?.toString())
                "PRODUCTIVITY" -> AssistantIntent.Productivity(target, action, details)
                "MEDIA" -> AssistantIntent.MediaControl(action)
                "UTILITY" -> AssistantIntent.Utility(target, details)
                "INFO" -> AssistantIntent.Information(command)
                "ANSWER" -> AssistantIntent.Answer(response)
                else -> AssistantIntent.Unknown
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing intent with Gemini", e)
            return AssistantIntent.Unknown
        }
    }

    private fun parseLocalIntent(command: String): AssistantIntent {
        val lower = command.lowercase()
        return when {
            lower.contains("flashlight") || lower.contains("torch") -> {
                val action = if (lower.contains("off") || lower.contains("stop")) "off" else "on"
                AssistantIntent.HardwareControl("flashlight", action)
            }
            lower.contains("wifi") || lower.contains("wi-fi") -> {
                val action = if (lower.contains("off") || lower.contains("disable")) "off" else "on"
                AssistantIntent.HardwareControl("wifi", action)
            }
            lower.contains("timer") || lower.contains("alarm") -> {
                val action = if (lower.contains("stop") || lower.contains("cancel")) "stop" else "set"
                val type = if (lower.contains("alarm")) "alarm" else "timer"
                val time = lower.filter { it.isDigit() }.takeIf { it.isNotEmpty() } ?: "60"
                AssistantIntent.Productivity(type, action, mapOf("duration" to time.toInt(), "time" to time))
            }
            lower.startsWith("open ") || lower.contains("launch ") -> {
                val appName = lower.substringAfter("open ").substringAfter("launch ").trim()
                if (appName.isNotEmpty()) AssistantIntent.AppControl(appName, "open") else AssistantIntent.Unknown
            }
            else -> AssistantIntent.Unknown
        }
    }

    private fun extractJson(text: String): String {
        val cleaned = text.replace("```json", "").replace("```", "").trim()
        val start = cleaned.indexOf("{")
        val end = cleaned.lastIndexOf("}")
        return if (start != -1 && end != -1) {
            cleaned.substring(start, end + 1)
        } else {
            cleaned
        }
    }
}
