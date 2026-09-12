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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.manan.secondmemory.data.DatabaseProvider
import com.manan.secondmemory.data.Memory
import com.manan.secondmemory.data.MemoryRepository
import com.manan.secondmemory.speech.LocalSpeechRecognizer
import com.manan.secondmemory.speech.LocalTextToSpeech
import kotlinx.coroutines.launch
import com.manan.secondmemory.ai.LocalLLM


import com.manan.secondmemory.assistant.MemoryAssistant


class MainActivity : ComponentActivity() {

    private lateinit var memoryRepository: MemoryRepository

    private lateinit var speechRecognizer: LocalSpeechRecognizer

    private lateinit var textToSpeech: LocalTextToSpeech

    private var status = mutableStateOf("Starting...")

    private var result = mutableStateOf("")

    private var searchQuery = mutableStateOf("")

    private lateinit var localLLM: LocalLLM

    private lateinit var memoryAssistant: MemoryAssistant


    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {

                status.value =
                    "Microphone permission granted"

            } else {

                status.value =
                    "Microphone permission denied"
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        // --------------------------------------------
        // Initialize speech systems
        // --------------------------------------------

        speechRecognizer =
            LocalSpeechRecognizer(this)

        textToSpeech =
            LocalTextToSpeech(this)

        localLLM = LocalLLM(this)

        // --------------------------------------------
        // Initialize database
        // --------------------------------------------

        val database =
            DatabaseProvider.getDatabase(this)

        memoryRepository =
            MemoryRepository(database.memoryDao())

        memoryAssistant =
            MemoryAssistant(
                repository = memoryRepository,
                llm = localLLM,
                tts = textToSpeech
            )

        // --------------------------------------------
        // UI
        // --------------------------------------------


        lifecycleScope.launch {

            status.value = "🧠 Loading local AI..."

            val initialization = localLLM.initialize()

            if (initialization.isSuccess) {

                status.value = "✅ Local Qwen AI ready"

            } else {

                val error =
                    initialization.exceptionOrNull()

                status.value =
                    "❌ LLM failed: ${error?.message}"
            }
        }
        setContent {

            val currentStatus =
                remember { status }

            val currentResult =
                remember { result }

            val currentSearchQuery =
                remember { searchQuery }

            Column(

                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),

                verticalArrangement =
                    Arrangement.Center,

                horizontalAlignment =
                    Alignment.CenterHorizontally

            ) {

                Text("SECOND MEMORY")

                Text(
                    text = currentStatus.value,
                    modifier =
                        Modifier.padding(20.dp)
                )

                // --------------------------------
                // Search field
                // --------------------------------

                OutlinedTextField(

                    value =
                        currentSearchQuery.value,

                    onValueChange = {
                        currentSearchQuery.value = it
                    },

                    label = {
                        Text("Ask your memory")
                    },

                    modifier =
                        Modifier.padding(bottom = 12.dp)
                )

                // --------------------------------
                // REMEMBER
                // --------------------------------

                Button(

                    onClick = {

                        if (
                            ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.RECORD_AUDIO
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {

                            permissionLauncher.launch(
                                Manifest.permission.RECORD_AUDIO
                            )

                        } else {

                            rememberSomething()
                        }
                    }

                ) {

                    Text("REMEMBER")
                }

                // --------------------------------
                // ASK MEMORY
                // --------------------------------

                Button(
                    onClick = {

                        if (
                            ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.RECORD_AUDIO
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {

                            permissionLauncher.launch(
                                Manifest.permission.RECORD_AUDIO
                            )

                        } else {

                            askMemoryByVoice()
                        }
                    },

                    modifier = Modifier.padding(top = 12.dp)

                ) {
                    Text("ASK MEMORY 🎙️")
                }

                // --------------------------------
                // TEST TTS
                // --------------------------------

                Button(

                    onClick = {

                        textToSpeech.speak(
                            "Hello. I am your second memory."
                        )

                        status.value =
                            "🔊 Speaking..."

                    },

                    modifier =
                        Modifier.padding(top = 12.dp)

                ) {

                    Text("TEST LOCAL TTS")
                }

                // --------------------------------
                // TEST MEMORY
                // --------------------------------

                Button(

                    onClick = {

                        lifecycleScope.launch {

                            val memory =
                                Memory(

                                    text =
                                        "I left my ID card on the desk",

                                    type =
                                        "memory",

                                    timestamp =
                                        System.currentTimeMillis()
                                )

                            memoryRepository
                                .insertMemory(memory)

                            status.value =
                                "✅ Test memory saved!"
                        }

                    },

                    modifier =
                        Modifier.padding(top = 12.dp)

                ) {

                    Text("TEST MEMORY")
                }

                // --------------------------------
                // LOAD MEMORIES
                // --------------------------------

                Button(

                    onClick = {

                        loadAllMemories()

                    },

                    modifier =
                        Modifier.padding(top = 12.dp)

                ) {

                    Text("TEST LOAD MEMORIES")
                }
                Button(
                    onClick = {

                        lifecycleScope.launch {

                            status.value =
                                "🧠 Asking local Qwen..."

                            val response =
                                localLLM.generateResponse(
                                    "Say hello. You are the local AI inside SecondMemory."
                                )

                            response
                                .onSuccess {

                                    result.value = it

                                    status.value =
                                        "✅ Local LLM response received"

                                }
                                .onFailure {

                                    status.value =
                                        "❌ LLM error: ${it.message}"
                                }
                        }
                    },
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    Text("TEST LOCAL LLM")
                }
                Button(
                    onClick = {

                        speechRecognizer.startListening(

                            onStatus = { message ->
                                status.value = message
                            },

                            onResult = { text ->

                                result.value = text

                                lifecycleScope.launch {

                                    status.value =
                                        "💾 Saving memory..."

                                    val saved =
                                        memoryAssistant.remember(text)

                                    saved
                                        .onSuccess {

                                            status.value =
                                                "✅ Memory saved"

                                        }
                                        .onFailure { error ->

                                            status.value =
                                                "❌ Save failed: ${error.message}"
                                        }
                                }
                            }
                        )
                    },
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    Text("REMEMBER")
                }
                Button(
                    onClick = {

                        speechRecognizer.startListening(

                            onStatus = { message ->
                                status.value = message
                            },

                            onResult = { question ->

                                result.value = question

                                lifecycleScope.launch {

                                    status.value =
                                        "🧠 Thinking..."

                                    val response =
                                        memoryAssistant
                                            .answerQuestion(question)

                                    response
                                        .onSuccess { answer ->

                                            result.value = answer

                                            status.value =
                                                "🔊 Speaking..."

                                            memoryAssistant.speak(answer)
                                        }
                                        .onFailure { error ->

                                            status.value =
                                                "❌ Assistant error: ${error.message}"
                                        }
                                }
                            }
                        )
                    },
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    Text("ASK MEMORY")
                }

                Text(

                    text =
                        currentResult.value,

                    modifier =
                        Modifier.padding(20.dp)
                )
            }
        }
    }

    // ==================================================
    // REMEMBER
    // ==================================================

    private fun rememberSomething() {

        speechRecognizer.startListening(

            onStatus = { message ->

                status.value = message
            },

            onResult = { spokenText ->

                result.value =
                    spokenText

                status.value =
                    "Saving memory..."

                lifecycleScope.launch {

                    val memory =
                        Memory(

                            text =
                                spokenText,

                            type =
                                "memory",

                            timestamp =
                                System.currentTimeMillis()
                        )

                    memoryRepository
                        .insertMemory(memory)

                    status.value =
                        "🧠 Memory saved!"
                }
            }
        )
    }
    private fun askMemoryByVoice() {

        speechRecognizer.startListening(

            onStatus = { message ->

                status.value = message
            },

            onResult = { spokenQuestion ->

                result.value = spokenQuestion

                status.value =
                    "🔍 Searching memory..."

                lifecycleScope.launch {

                    val memories =
                        memoryRepository.searchMemories(
                            spokenQuestion
                        )

                    if (memories.isEmpty()) {

                        status.value =
                            "❌ No memories found"

                    } else {

                        result.value =
                            memories.joinToString("\n\n") {

                                "🧠 ${it.text}"
                            }

                        status.value =
                            "✅ Found ${memories.size} memory(s)"
                    }
                }
            }
        )
    }

    // ==================================================
    // SEARCH MEMORY
    // ==================================================

    private fun searchMemory() {

        lifecycleScope.launch {

            val query =
                searchQuery.value.trim()

            if (query.isEmpty()) {

                status.value =
                    "Please enter something to search"

                return@launch
            }

            status.value =
                "Searching memory..."

            val memories =
                memoryRepository
                    .searchMemories(query)

            if (memories.isEmpty()) {

                result.value = ""

                status.value =
                    "❌ No memories found"

            } else {

                result.value =
                    memories.joinToString("\n\n") {

                        "🧠 ${it.text}"
                    }

                status.value =
                    "✅ Found ${memories.size} memory(s)"
            }
        }
    }

    // ==================================================
    // LOAD ALL MEMORIES
    // ==================================================

    private fun loadAllMemories() {

        lifecycleScope.launch {

            val memories =
                memoryRepository
                    .getAllMemories()

            if (memories.isEmpty()) {

                status.value =
                    "No memories found"

            } else {

                result.value =
                    memories.joinToString("\n\n") {

                        "${it.type}: ${it.text}"
                    }

                status.value =
                    "✅ Loaded ${memories.size} memories"
            }
        }
    }

    // ==================================================
    // CLEANUP
    // ==================================================

    override fun onDestroy() {

        speechRecognizer.destroy()

        textToSpeech.shutdown()
        localLLM.close()

        super.onDestroy()
    }
}