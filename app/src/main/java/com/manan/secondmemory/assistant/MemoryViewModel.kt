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

    private val _status =
        MutableStateFlow("Starting...")

    val status: StateFlow<String> =
        _status.asStateFlow()

    private val _result =
        MutableStateFlow("")

    val result: StateFlow<String> =
        _result.asStateFlow()

    fun remember() {

        speechRecognizer.startListening(

            onStatus = { message ->

                _status.value =
                    message
            },

            onResult = { spokenText ->

                _result.value =
                    spokenText

                viewModelScope.launch {

                    _status.value =
                        "🧠 Processing memory..."

                    val saved =
                        assistant.remember(
                            spokenText
                        )

                    saved
                        .onSuccess {

                            _status.value =
                                "✅ Memory saved"
                        }
                        .onFailure { error ->

                            _status.value =
                                "❌ Memory failed: " +
                                        error.message
                        }
                }
            }
        )
    }

    fun askMemory() {

        speechRecognizer.startListening(

            onStatus = { message ->

                _status.value =
                    message
            },

            onResult = { question ->

                _result.value =
                    question

                viewModelScope.launch {

                    _status.value =
                        "🧠 Searching memory..."

                    val response =
                        assistant.answerQuestion(
                            question
                        )

                    response
                        .onSuccess { answer ->

                            _result.value =
                                answer

                            _status.value =
                                "🔊 Speaking..."

                            assistant.speak(
                                answer
                            )
                        }
                        .onFailure { error ->

                            _status.value =
                                "❌ Assistant error: " +
                                        error.message
                        }
                }
            }
        )
    }
    fun setLoadingStatus() {

        _status.value =
            "🧠 Loading local AI..."
    }

    fun setReadyStatus() {

        _status.value =
            "✅ Second Memory ready"
    }

    fun setErrorStatus(
        message: String
    ) {

        _status.value =
            "❌ AI initialization failed: $message"
    }
    override fun onCleared() {

        speechRecognizer.destroy()

        super.onCleared()
    }
}