package com.example.data.api

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import com.example.BuildConfig

class GeminiChatService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    suspend fun getGeminiChatResponse(prompt: String, conversationHistory: List<Pair<String, Boolean>>): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "Dear Elev8 customer, our AI Assistant is in offline demo mode. To unlock live health consults, please configure your Gemini API Key in the Secrets panel in AI Studio!"
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

        val contentsArray = JSONArray()

        // System instructions to guide Gemini's persona
        val systemMessage = """
            You are Elev8 AI, a helpful health, wellness, and recipe chatbot assistant for the premium organic food brand Elev8 Naturals. 
            We sell ultra-premium dry fruits (California Almonds, Afghan Figs, Chilean Walnuts), whole spices (Green Cardamom, Kashmiri Chillies), organic seeds (Chia, roasted pumpkin), snacks (Baked Makhana), superfoods (Kashmiri Mogra Saffron) and hand-packaged Gift Hampers. 
            
            Always respond in a premium, friendly, helpful, and wellness-focused tone. 
            1. Recommend health benefits of our ingredients.
            2. Share cooking ideas or recipes utilizing our Elev8 products.
            3. Answer customer questions regarding shipping, returns (15-day return policy), or discount coupons (NATURAL8 for 15% off).
            4. Keep responses well-structured, formatted nicely with bullet points, and clean. Keep them concise (under 200 words).
        """.trimIndent()

        // System entry
        val systemContent = JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().put(JSONObject().apply { put("text", systemMessage) }))
        }
        contentsArray.put(systemContent)

        // Model acknowledgement
        val ackContent = JSONObject().apply {
            put("role", "model")
            put("parts", JSONArray().put(JSONObject().apply { put("text", "I am now active as Elev8 AI, your premium wellness and product advisor. How can I guide your healthy journey today?") }))
        }
        contentsArray.put(ackContent)

        // Conversation history
        for (turn in conversationHistory) {
            val text = turn.first
            val isModel = turn.second
            val role = if (isModel) "model" else "user"

            val turnContent = JSONObject().apply {
                put("role", role)
                put("parts", JSONArray().put(JSONObject().apply { put("text", text) }))
            }
            contentsArray.put(turnContent)
        }

        // Current prompt
        val currentContent = JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().put(JSONObject().apply { put("text", prompt) }))
        }
        contentsArray.put(currentContent)

        val payload = JSONObject().apply {
            put("contents", contentsArray)
        }

        val requestBody = payload.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext "Apologies, Elev8 AI experienced a connection issue (HTTP ${response.code}). Please retry!"
                }
                val body = response.body?.string() ?: ""
                val responseJson = JSONObject(body)
                val candidates = responseJson.optJSONArray("candidates")
                val firstCandidate = candidates?.optJSONObject(0)
                val content = firstCandidate?.optJSONObject("content")
                val parts = content?.optJSONArray("parts")
                val firstPart = parts?.optJSONObject(0)
                val text = firstPart?.optString("text")

                text ?: "I am ready, but couldn't parse the reply stream. Saffron tea is highly recommended to revitalize!"
            }
        } catch (e: Exception) {
            "Our servers are taking deep breaths. Issue: ${e.message}. Please verify your internet connection."
        }
    }
}
