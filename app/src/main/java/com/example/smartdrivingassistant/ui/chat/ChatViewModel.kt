package com.example.smartdrivingassistant.ui.chat

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartdrivingassistant.data.remote.models.GeminiResponse
import com.example.smartdrivingassistant.data.remote.repositories.AiRepository
import kotlinx.coroutines.launch

class ChatViewModel(private val aiRepository: AiRepository) : ViewModel() {

    private val _chatResponse = MutableLiveData<String>()
    val chatResponse: LiveData<String> = _chatResponse

    private val _error = MutableLiveData<String>()
    val error: LiveData<String> = _error

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    fun getAiResponse(prompt: String, apiKey: String) {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val response = aiRepository.getChatResponse(prompt, apiKey)
                if (response.isSuccessful) {
                    val body = response.body()
                    val text = body?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    _chatResponse.value = text ?: "No response from AI"
                } else {
                    _error.value = "Error: ${response.message()}"
                }
            } catch (e: Exception) {
                _error.value = "Failure: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
}
