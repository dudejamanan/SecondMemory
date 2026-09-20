package com.manan.secondmemory.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.manan.secondmemory.speech.LocalSpeechRecognizer

class MemoryViewModelFactory(
    private val assistant: MemoryAssistant,
    private val speechRecognizer: LocalSpeechRecognizer
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        if (
            modelClass.isAssignableFrom(
                MemoryViewModel::class.java
            )
        ) {

            return MemoryViewModel(
                assistant = assistant,
                speechRecognizer = speechRecognizer
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class"
        )
    }
}