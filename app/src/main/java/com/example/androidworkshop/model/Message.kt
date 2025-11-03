package com.example.androidworkshop.model

import androidx.compose.ui.graphics.vector.ImageVector

sealed class Message(
    val text: String,
    val isFromUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
) {
    class UserMessage(text: String) : Message(text, true)
    class BotMessage(text: String) : Message(text, false)
}
