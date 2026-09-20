package com.manan.secondmemory

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.manan.secondmemory.ai.ModelManager
import com.manan.secondmemory.assistant.MemoryAssistant
import com.manan.secondmemory.data.DatabaseProvider
import com.manan.secondmemory.data.MemoryRepository
import com.manan.secondmemory.speech.LocalSpeechRecognizer
import com.manan.secondmemory.speech.LocalTextToSpeech
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var memoryRepository: MemoryRepository
    private lateinit var memoryAssistant: MemoryAssistant

    private lateinit var speechRecognizer: LocalSpeechRecognizer
    private lateinit var textToSpeech: LocalTextToSpeech

    private lateinit var modelManager: ModelManager

    private var status =
        mutableStateOf("Starting...")

    private var result =
        mutableStateOf("")

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            status.value =
                if (granted) {
                    "Microphone permission granted"
                } else {
                    "Microphone permission denied"
                }
        }

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {
        super.onCreate(savedInstanceState)

        /*
         * Core components
         */

        speechRecognizer =
            LocalSpeechRecognizer(this)

        textToSpeech =
            LocalTextToSpeech(this)

        modelManager =
            ModelManager(this)

        /*
         * Database
         */

        val database =
            DatabaseProvider.getDatabase(this)

        memoryRepository =
            MemoryRepository(
                database.memoryDao()
            )

        /*
         * Assistant
         */

        memoryAssistant =
            MemoryAssistant(
                repository = memoryRepository,
                embeddingModel =
                    modelManager.getEmbeddingModel(),
                llm =
                    modelManager.getLLM(),
                tts = textToSpeech
            )

        /*
         * Automatically initialize
         * all local AI models.
         */
        lifecycleScope.launch {

            status.value =
                "🧠 Loading local AI..."

            val result =
                modelManager.initialize()

            result
                .onSuccess {

                    status.value =
                        "✅ Second Memory ready"
                }
                .onFailure { error ->

                    status.value =
                        "❌ AI initialization failed: " +
                                error.message
                }
        }

        /*
         * UI
         */

        setContent {

            val currentStatus =
                remember { status }

            val currentResult =
                remember { result }

            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(24.dp),

                verticalArrangement =
                    Arrangement.Center,

                horizontalAlignment =
                    Alignment.CenterHorizontally
            ) {

                Text(
                    text = "SECOND MEMORY"
                )

                Text(
                    text = currentStatus.value,
                    modifier =
                        Modifier.padding(20.dp)
                )

                if (currentResult.value.isNotBlank()) {

                    Text(
                        text = currentResult.value,
                        modifier =
                            Modifier.padding(20.dp)
                    )
                }

                /*
                 * REMEMBER
                 */

                Button(
                    onClick = {

                        if (
                            ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.RECORD_AUDIO
                            ) !=
                            PackageManager.PERMISSION_GRANTED
                        ) {

                            permissionLauncher.launch(
                                Manifest.permission.RECORD_AUDIO
                            )

                        } else {

                            rememberSomething()
                        }
                    }
                ) {

                    Text(
                        "REMEMBER 🎙️"
                    )
                }

                /*
                 * ASK MEMORY
                 */

                Button(
                    onClick = {

                        if (
                            ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.RECORD_AUDIO
                            ) !=
                            PackageManager.PERMISSION_GRANTED
                        ) {

                            permissionLauncher.launch(
                                Manifest.permission.RECORD_AUDIO
                            )

                        } else {

                            askMemoryByVoice()
                        }
                    },

                    modifier =
                        Modifier.padding(top = 12.dp)
                ) {

                    Text(
                        "ASK MEMORY 🎙️"
                    )
                }
            }
        }
    }

    /*
     * Remember a new memory.
     */

    private fun rememberSomething() {

        speechRecognizer.startListening(

            onStatus = { message ->

                status.value =
                    message
            },

            onResult = { spokenText ->

                result.value =
                    spokenText

                lifecycleScope.launch {

                    status.value =
                        "🧠 Processing memory..."

                    val saved =
                        memoryAssistant.remember(
                            spokenText
                        )

                    saved
                        .onSuccess {

                            status.value =
                                "✅ Memory saved"
                        }
                        .onFailure { error ->

                            status.value =
                                "❌ Memory failed: " +
                                        error.message
                        }
                }
            }
        )
    }

    /*
     * Ask SecondMemory a question.
     */

    private fun askMemoryByVoice() {

        speechRecognizer.startListening(

            onStatus = { message ->

                status.value =
                    message
            },

            onResult = { question ->

                result.value =
                    question

                lifecycleScope.launch {

                    status.value =
                        "🧠 Searching memory..."

                    val response =
                        memoryAssistant
                            .answerQuestion(
                                question
                            )

                    response
                        .onSuccess { answer ->

                            result.value =
                                answer

                            status.value =
                                "🔊 Speaking..."

                            memoryAssistant
                                .speak(answer)
                        }
                        .onFailure { error ->

                            status.value =
                                "❌ Assistant error: " +
                                        error.message
                        }
                }
            }
        )
    }

    override fun onDestroy() {

        speechRecognizer.destroy()

        textToSpeech.shutdown()

        modelManager.close()
        super.onDestroy()
    }
}