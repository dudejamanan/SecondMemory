package com.manan.secondmemory.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.manan.secondmemory.speech.LocalSpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MemoryViewModel(
    private val assistant: MemoryAssistant,
    private val speechRecognizer: LocalSpeechRecognizer
) : ViewModel() {

    private val _state =
        MutableStateFlow<AssistantState>(
            AssistantState.Starting
        )

    val state: StateFlow<AssistantState> =
        _state.asStateFlow()

    private val _result =
        MutableStateFlow("")

    val result: StateFlow<String> =
        _result.asStateFlow()

    fun setLoadingStatus() {

        _state.value =
            AssistantState.LoadingAI
    }

    fun setReadyStatus() {

        _state.value =
            AssistantState.Ready
    }

    fun setErrorStatus(
        message: String
    ) {

        _state.value =
            AssistantState.Error(message)
    }

    fun remember() {
        if (!canStartListening()) return

        speechRecognizer.startListening(
            onStatus = { message ->
                when {
                    message.contains("Speak now", ignoreCase = true) ||
                            message.contains("Listening", ignoreCase = true) -> {
                        _state.value = AssistantState.Listening
                    }

                    message.contains("Processing", ignoreCase = true) -> {
                        _state.value = AssistantState.ProcessingMemory
                    }

                    message.contains("error", ignoreCase = true) ||
                            message.contains("unavailable", ignoreCase = true) ||
                            message.contains("NOT available", ignoreCase = true) -> {
                        _state.value = AssistantState.Error(message)
                    }

                    message.contains("No speech detected", ignoreCase = true) -> {
                        _state.value = AssistantState.Error(message)
                    }
                }
            },

            onResult = { spokenText ->
                _result.value = spokenText

                viewModelScope.launch {
                    _state.value = AssistantState.ProcessingMemory

                    val saved = assistant.remember(spokenText)

                    saved
                        .onSuccess {
                            _state.value = AssistantState.Ready
                        }
                        .onFailure { error ->
                            _state.value =
                                AssistantState.Error(
                                    error.message ?: "Memory save failed"
                                )
                        }
                }
            }
        )
    }

    fun askMemory() {
        if (!canStartListening()) return

        speechRecognizer.startListening(
            onStatus = { message ->
                when {
                    message.contains("Speak now", ignoreCase = true) ||
                            message.contains("Listening", ignoreCase = true) -> {
                        _state.value = AssistantState.Listening
                    }

                    message.contains("Processing", ignoreCase = true) -> {
                        _state.value = AssistantState.SearchingMemory
                    }

                    message.contains("error", ignoreCase = true) ||
                            message.contains("unavailable", ignoreCase = true) ||
                            message.contains("NOT available", ignoreCase = true) -> {
                        _state.value = AssistantState.Error(message)
                    }

                    message.contains("No speech detected", ignoreCase = true) -> {
                        _state.value = AssistantState.Error(message)
                    }
                }
            },

            onResult = { question ->
                _result.value = question

                viewModelScope.launch {
                    _state.value = AssistantState.SearchingMemory

                    val response =
                        assistant.answerQuestion(question)

                    response
                        .onSuccess { answer ->
                            _result.value = answer

                            _state.value = AssistantState.Speaking

                            val spoken = assistant.speak(answer)

                            spoken
                                .onSuccess {
                                    _state.value = AssistantState.Ready
                                }
                                .onFailure { error ->
                                    _state.value =
                                        AssistantState.Error(
                                            error.message ?: "Text-to-Speech failed"
                                        )
                                }
                        }
                        .onFailure { error ->
                            _state.value =
                                AssistantState.Error(
                                    error.message ?: "Assistant error"
                                )
                        }
                }
            }
        )
    }
    private fun canStartListening(): Boolean {

        return when (
            _state.value
        ) {

            AssistantState.Ready,
            is AssistantState.Error -> true

            else -> false
        }
    }

    fun clearResult() {

        _result.value = ""
    }

    override fun onCleared() {

        speechRecognizer.destroy()

        super.onCleared()
    }
}