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
import com.manan.secondmemory.ai.EmbeddingModel
import com.manan.secondmemory.ai.LocalLLM
import com.manan.secondmemory.assistant.MemoryAssistant
import com.manan.secondmemory.data.DatabaseProvider
import com.manan.secondmemory.data.MemoryRepository
import com.manan.secondmemory.speech.LocalSpeechRecognizer
import com.manan.secondmemory.speech.LocalTextToSpeech
import kotlinx.coroutines.launch
import com.manan.secondmemory.ai.CosineSimilarity
class MainActivity : ComponentActivity() {

    // --------------------------------------------------
    // Core components
    // --------------------------------------------------

    private lateinit var memoryRepository: MemoryRepository
    private lateinit var memoryAssistant: MemoryAssistant

    private lateinit var speechRecognizer: LocalSpeechRecognizer
    private lateinit var textToSpeech: LocalTextToSpeech

    private lateinit var localLLM: LocalLLM
    private lateinit var embeddingModel: EmbeddingModel

    // --------------------------------------------------
    // UI state
    // --------------------------------------------------

    private var status =
        mutableStateOf("Starting...")

    private var result =
        mutableStateOf("")

    // --------------------------------------------------
    // Microphone permission
    // --------------------------------------------------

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

    // ==================================================
    // Activity lifecycle
    // ==================================================

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {
        super.onCreate(savedInstanceState)

        // --------------------------------------------------
        // Initialize speech
        // --------------------------------------------------

        speechRecognizer =
            LocalSpeechRecognizer(this)

        textToSpeech =
            LocalTextToSpeech(this)

        // --------------------------------------------------
        // Initialize AI
        // --------------------------------------------------

        localLLM =
            LocalLLM(this)

        embeddingModel =
            EmbeddingModel(this)

        // --------------------------------------------------
        // Initialize database
        // --------------------------------------------------

        val database =
            DatabaseProvider.getDatabase(this)

        memoryRepository =
            MemoryRepository(
                database.memoryDao()
            )

        // --------------------------------------------------
        // Initialize assistant
        // --------------------------------------------------

        memoryAssistant =
            MemoryAssistant(
                repository = memoryRepository,
                llm = localLLM,
                tts = textToSpeech,
                embeddingModel = embeddingModel
            )

        // --------------------------------------------------
        // Load Qwen
        // --------------------------------------------------

        lifecycleScope.launch {

            status.value = "🧠 Loading local AI..."

            val llmResult =
                localLLM.initialize()

            if (llmResult.isFailure) {

                status.value =
                    "❌ Qwen failed: " +
                            llmResult.exceptionOrNull()?.message

                return@launch
            }

            status.value =
                "🧠 Loading EmbeddingGemma..."

            val embeddingResult =
                embeddingModel.initialize()

            if (embeddingResult.isFailure) {

                status.value =
                    "❌ Embedding failed: " +
                            embeddingResult.exceptionOrNull()?.message

                return@launch
            }

            status.value =
                "✅ Second Memory ready"
        }

        // --------------------------------------------------
        // UI
        // --------------------------------------------------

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

                // --------------------------------------------------
                // Title
                // --------------------------------------------------

                Text(
                    text = "SECOND MEMORY"
                )

                // --------------------------------------------------
                // Status
                // --------------------------------------------------

                Text(
                    text = currentStatus.value,
                    modifier =
                        Modifier.padding(20.dp)
                )

                // --------------------------------------------------
                // Result
                // --------------------------------------------------

                Text(
                    text = currentResult.value,
                    modifier =
                        Modifier.padding(20.dp)
                )

                // ==================================================
                // MEMORY
                // ==================================================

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

                    modifier =
                        Modifier.padding(top = 12.dp)

                ) {

                    Text("ASK MEMORY 🎙️")
                }

                // ==================================================
                // EMBEDDING TEST
                // ==================================================

                Button(
                    onClick = {

                        lifecycleScope.launch {

                            status.value =
                                "🧠 Loading EmbeddingGemma..."

                            val initialized =
                                embeddingModel.initialize()

                            initialized
                                .onSuccess {

                                    status.value =
                                        "✅ EmbeddingGemma initialized"
                                }
                                .onFailure { error ->

                                    status.value =
                                        "❌ Embedding init failed: " +
                                                error.message
                                }
                        }
                    },

                    modifier =
                        Modifier.padding(top = 12.dp)

                ) {

                    Text("LOAD EMBEDDING MODEL")
                }

                Button(
                    onClick = {

                        lifecycleScope.launch {

                            status.value =
                                "🧠 Comparing meanings..."

                            val memoryText =
                                "My passport is in the blue drawer."

                            val questionText =
                                "What day is today?"

                            val memoryEmbedding =
                                embeddingModel.embed(
                                    text = memoryText,
                                    isQuery = false
                                )

                            val questionEmbedding =
                                embeddingModel.embed(
                                    text = questionText,
                                    isQuery = true
                                )

                            if (
                                memoryEmbedding.isSuccess &&
                                questionEmbedding.isSuccess
                            ) {

                                val memoryVector =
                                    memoryEmbedding.getOrThrow()

                                val questionVector =
                                    questionEmbedding.getOrThrow()

                                val similarity =
                                    CosineSimilarity.calculate(
                                        memoryVector,
                                        questionVector
                                    )

                                result.value =
                                    """
                Semantic Similarity Test

                Memory:
                "$memoryText"

                Question:
                "$questionText"

                Vector dimensions:
                ${memoryVector.size}

                Cosine similarity:
                $similarity
                """.trimIndent()

                                status.value =
                                    "✅ Semantic comparison complete"

                            } else {

                                val error =
                                    memoryEmbedding.exceptionOrNull()
                                        ?: questionEmbedding.exceptionOrNull()

                                status.value =
                                    "❌ Embedding failed: ${error?.message}"
                            }
                        }
                    },

                    modifier =
                        Modifier.padding(top = 12.dp)

                ) {

                    Text("TEST EMBEDDING")
                }

                Button(
                    onClick = {

                        lifecycleScope.launch {

                            status.value =
                                "🔍 Checking stored embedding..."

                            val memory =
                                memoryRepository.getLatestMemory()

                            if (memory == null) {

                                status.value =
                                    "❌ No memories found"

                                return@launch
                            }

                            val embedding =
                                memory.embedding

                            if (embedding == null) {

                                status.value =
                                    "❌ Latest memory has NO embedding"

                                result.value =
                                    """
                    Memory:
                    ${memory.text}

                    Embedding:
                    NULL
                    """.trimIndent()

                                return@launch
                            }

                            val vector =
                                com.manan.secondmemory.ai.VectorSerializer
                                    .byteArrayToFloatArray(
                                        embedding
                                    )

                            result.value =
                                """
                Stored Embedding Verified!

                Memory:
                ${memory.text}

                Embedding bytes:
                ${embedding.size}

                Vector dimensions:
                ${vector.size}

                First 5 values:
                ${
                                    vector
                                        .take(5)
                                        .joinToString(", ")
                                }
                """.trimIndent()

                            status.value =
                                "✅ Embedding stored correctly"
                        }
                    },

                    modifier =
                        Modifier.padding(top = 12.dp)

                ) {
                    Text("VERIFY STORED EMBEDDING")
                }
                Button(
                    onClick = {

                        lifecycleScope.launch {

                            status.value =
                                "🔎 Running semantic search..."

                            try {

                                val query =
                                    "Where did I keep my passport?"

                                val results =
                                    memoryRepository.semanticSearch(
                                        query = query,
                                        embeddingModel =
                                            embeddingModel,
                                        topK = 5
                                    )

                                if (results.isEmpty()) {

                                    status.value =
                                        "❌ No embedded memories found"

                                    result.value =
                                        "No memories with embeddings."

                                    return@launch
                                }

                                result.value =
                                    buildString {

                                        appendLine(
                                            "Semantic Search Results"
                                        )

                                        appendLine()

                                        appendLine(
                                            "Query:"
                                        )

                                        appendLine(query)

                                        appendLine()

                                        results.forEachIndexed {
                                                index,
                                                searchResult ->

                                            appendLine(
                                                "${index + 1}. " +
                                                        searchResult.memory.text
                                            )

                                            appendLine(
                                                "   Similarity: " +
                                                        "%.4f".format(
                                                            searchResult.similarity
                                                        )
                                            )

                                            appendLine()
                                        }
                                    }

                                status.value =
                                    "✅ Semantic search complete"

                            } catch (e: Exception) {

                                status.value =
                                    "❌ Search failed: " +
                                            e.message
                            }
                        }
                    },

                    modifier =
                        Modifier.padding(top = 12.dp)

                ) {
                    Text("TEST SEMANTIC SEARCH")
                }
            }
        }
    }

    // ==================================================
    // REMEMBER
    // ==================================================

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
                        "💾 Saving memory..."

                    val saved =
                        memoryAssistant.remember(
                            spokenText
                        )

                    saved
                        .onSuccess {

                            status.value =
                                "🧠 Memory saved!"
                        }
                        .onFailure { error ->

                            status.value =
                                "❌ Save failed: " +
                                        error.message
                        }
                }
            }
        )
    }

    // ==================================================
    // ASK MEMORY
    // ==================================================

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
                        "🧠 Thinking..."

                    val response =
                        memoryAssistant
                            .answerQuestion(question)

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