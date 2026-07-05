package com.example.smartdrivingassistant.ui.chat

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.smartdrivingassistant.data.remote.RetrofitClient
import com.example.smartdrivingassistant.data.remote.repositories.AiRepository
import com.example.smartdrivingassistant.databinding.ActivityChatBinding

class ChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatBinding
    private lateinit var viewModel: ChatViewModel
    private val adapter = ChatAdapter()

    // Provided Gemini API Key
    private val GEMINI_API_KEY = "AIzaSyDmjSd40ITZpzWMsjxjqvyFA809-fievtA"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupViewModel()
        setupUI()
        setupObservers()
    }

    private fun setupViewModel() {
        val repository = AiRepository(RetrofitClient.instance)
        val factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return ChatViewModel(repository) as T
            }
        }
        viewModel = ViewModelProvider(this, factory)[ChatViewModel::class.java]
    }

    private fun setupUI() {
        binding.rvChat.layoutManager = LinearLayoutManager(this)
        binding.rvChat.adapter = adapter

        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.btnSend.setOnClickListener {
            val message = binding.etMessage.text.toString().trim()
            if (message.isNotEmpty()) {
                adapter.addMessage(ChatMessage(message, true))
                binding.etMessage.text.clear()
                viewModel.getAiResponse(message, GEMINI_API_KEY)
                binding.rvChat.scrollToPosition(adapter.itemCount - 1)
            }
        }
    }

    private fun setupObservers() {
        viewModel.chatResponse.observe(this) { response ->
            adapter.addMessage(ChatMessage(response, false))
            binding.rvChat.scrollToPosition(adapter.itemCount - 1)
        }

        viewModel.error.observe(this) { error ->
            Toast.makeText(this, error, Toast.LENGTH_LONG).show()
        }

        viewModel.isLoading.observe(this) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            binding.btnSend.isEnabled = !isLoading
        }
    }
}
