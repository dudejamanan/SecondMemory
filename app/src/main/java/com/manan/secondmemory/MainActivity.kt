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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.manan.secondmemory.ai.ModelManager
import com.manan.secondmemory.assistant.AssistantState
import com.manan.secondmemory.assistant.MemoryAssistant
import com.manan.secondmemory.assistant.MemoryViewModel
import com.manan.secondmemory.assistant.MemoryViewModelFactory
import com.manan.secondmemory.data.DatabaseProvider
import com.manan.secondmemory.data.MemoryRepository
import com.manan.secondmemory.speech.LocalSpeechRecognizer
import com.manan.secondmemory.speech.LocalTextToSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var speechRecognizer: LocalSpeechRecognizer
    private lateinit var textToSpeech: LocalTextToSpeech
    private lateinit var modelManager: ModelManager

    private lateinit var memoryViewModel: MemoryViewModel

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (!granted) {
                // Permission denied.
                // The UI state remains unchanged.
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

        val memoryRepository =
            MemoryRepository(
                database.memoryDao()
            )

        /*
         * Assistant
         */

        val memoryAssistant =
            MemoryAssistant(
                repository = memoryRepository,
                embeddingModel =
                    modelManager.getEmbeddingModel(),
                llm =
                    modelManager.getLLM(),
                tts = textToSpeech
            )

        /*
         * ViewModel
         */

        memoryViewModel =
            ViewModelProvider(
                this,
                MemoryViewModelFactory(
                    assistant = memoryAssistant,
                    speechRecognizer = speechRecognizer
                )
            )[MemoryViewModel::class.java]

        /*
         * Initialize local AI
         */

        CoroutineScope(
            Dispatchers.Main
        ).launch {

            memoryViewModel.setLoadingStatus()

            val initialization =
                modelManager.initialize()

            initialization
                .onSuccess {

                    memoryViewModel.setReadyStatus()
                }
                .onFailure { error ->

                    memoryViewModel.setErrorStatus(
                        error.message
                            ?: "AI initialization failed"
                    )
                }
        }

        /*
         * UI
         */

        setContent {

            val state by
            memoryViewModel.state
                .collectAsState()

            val result by
            memoryViewModel.result
                .collectAsState()

            /*
             * Convert the internal state
             * into user-facing text.
             */

            val currentState = state

            val statusText =
                when (currentState) {
                    AssistantState.Starting ->
                        "Starting..."

                    AssistantState.LoadingAI ->
                        "🧠 Loading local AI..."

                    AssistantState.Ready ->
                        "✅ Second Memory ready"

                    AssistantState.Listening ->
                        "🎙️ Listening..."

                    AssistantState.ProcessingMemory ->
                        "🧠 Processing memory..."

                    AssistantState.SearchingMemory ->
                        "🔍 Searching memory..."

                    AssistantState.Speaking ->
                        "🔊 Speaking..."

                    is AssistantState.Error ->
                        "❌ ${currentState.message}"
                }

            /*
             * The assistant can only start a new
             * operation when it is ready or recovering
             * from an error.
             */

            val canInteract =
                when (state) {
                    AssistantState.Ready -> true
                    is AssistantState.Error -> true
                    else -> false
                }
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
                    text = statusText,
                    modifier =
                        Modifier.padding(20.dp)
                )

                if (result.isNotBlank()) {

                    Text(
                        text = result,
                        modifier =
                            Modifier.padding(20.dp)
                    )
                }

                /*
                 * REMEMBER
                 */

                Button(
                    enabled = canInteract,

                    onClick = {

                        if (
                            ContextCompat
                                .checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.RECORD_AUDIO
                                ) !=
                            PackageManager.PERMISSION_GRANTED
                        ) {

                            permissionLauncher.launch(
                                Manifest.permission.RECORD_AUDIO
                            )

                        } else {

                            memoryViewModel.remember()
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
                    enabled = canInteract,

                    onClick = {

                        if (
                            ContextCompat
                                .checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.RECORD_AUDIO
                                ) !=
                            PackageManager.PERMISSION_GRANTED
                        ) {

                            permissionLauncher.launch(
                                Manifest.permission.RECORD_AUDIO
                            )

                        } else {

                            memoryViewModel.askMemory()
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

    override fun onDestroy() {

        textToSpeech.shutdown()

        modelManager.close()

        super.onDestroy()
    }
}