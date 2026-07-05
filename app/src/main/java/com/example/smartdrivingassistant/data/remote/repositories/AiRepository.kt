package com.example.smartdrivingassistant.data.remote.repositories

import com.example.smartdrivingassistant.data.remote.ApiService
import com.example.smartdrivingassistant.data.remote.models.Content
import com.example.smartdrivingassistant.data.remote.models.GeminiRequest
import com.example.smartdrivingassistant.data.remote.models.GeminiResponse
import com.example.smartdrivingassistant.data.remote.models.Part
import retrofit2.Response

class AiRepository(private val apiService: ApiService) {

    suspend fun getChatResponse(prompt: String, apiKey: String): Response<GeminiResponse> {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey"
        val request = GeminiRequest(
            contents = listOf(
                Content(
                    parts = listOf(
                        Part(text = prompt)
                    )
                )
            )
        )
        return apiService.getAiResponse(url, request)
    }
}
