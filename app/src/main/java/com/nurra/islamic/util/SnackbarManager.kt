package com.nurra.islamic.util

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class SnackbarMessage(
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

object SnackbarManager {
    private val _messages = MutableSharedFlow<SnackbarMessage>(extraBufferCapacity = 16)
    val messages: SharedFlow<SnackbarMessage> = _messages.asSharedFlow()

    fun showMessage(message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        _messages.tryEmit(SnackbarMessage(message, actionLabel, onAction))
    }
}
