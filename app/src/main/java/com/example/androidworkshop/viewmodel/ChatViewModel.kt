package com.example.androidworkshop.viewmodel

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidworkshop.model.Message
import com.google.ai.generativelanguage.v1beta2.GenerateTextRequest
import com.google.ai.generativelanguage.v1beta2.GenerateTextResponse
import com.google.ai.generativelanguage.v1beta2.TextServiceClient
import com.google.api.gax.core.FixedCredentialsProvider
import com.google.auth.oauth2.GoogleCredentials
import com.google.protobuf.Value
import com.google.protobuf.util.JsonFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream

class ChatViewModel : ViewModel() {
    private val _messages = mutableStateListOf<Message>()
    val messages: List<Message> = _messages
    
    val isLoading = mutableStateOf(false)
    val errorMessage = mutableStateOf<String?>(null)
    
    private val apiKey = "AIzaSyCXvPRwYpv46qBRadkuAoGP_BMkyDBEmAs" // TODO: Move to secure storage
    
    fun sendMessage(message: String) {
        if (message.isBlank()) return
        
        // Add user message
        val userMessage = Message.UserMessage(message)
        _messages.add(userMessage)
        
        // Show loading
        isLoading.value = true
        errorMessage.value = null
        
        // Generate response in the background
        viewModelScope.launch {
            try {
                val response = generateText(message)
                
                // Add bot response
                val botMessage = Message.BotMessage(response ?: "Sorry, I couldn't process that.")
                _messages.add(botMessage)
            } catch (e: Exception) {
                errorMessage.value = "Error: ${e.message}"
            } finally {
                isLoading.value = false
            }
        }
    }
    
    private suspend fun generateText(prompt: String): String? = withContext(Dispatchers.IO) {
        try {
            // Create credentials using the API key
            val credentials = GoogleCredentials.fromStream(
                ByteArrayInputStream("""
                {
                    "type": "service_account",
                    "private_key": "not-a-real-key",
                    "client_email": "dummy@example.com",
                    "token_uri": "https://oauth2.googleapis.com/token"
                }
                """.trimIndent().byteInputStream())
            ).createScoped(listOf("https://www.googleapis.com/auth/cloud-platform"))
            
            // Create the TextServiceClient
            TextServiceClient.create(
                TextServiceClient.newBuilder()
                    .setCredentialsProvider(FixedCredentialsProvider.create(credentials))
            ).use { textServiceClient ->
                // Create the request
                val request = GenerateTextRequest.newBuilder()
                    .setModel("models/text-bison-001")
                    .setPrompt(com.google.ai.generativelanguage.v1beta2.TextPrompt.newBuilder()
                        .setText(prompt)
                        .build())
                    .setTemperature(0.7f)
                    .setCandidateCount(1)
                    .build()
                
                // Generate the text
                val response = textServiceClient.generateText(request)
                return@withContext if (response.candidatesCount > 0) {
                    response.candidatesList[0].output
                } else {
                    "No response generated."
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        }
    }
    
    fun clearChat() {
        _messages.clear()
        errorMessage.value = null
    }
}
