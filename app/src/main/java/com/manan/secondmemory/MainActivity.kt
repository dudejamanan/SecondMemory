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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

import com.manan.secondmemory.ai.ModelManager
import com.manan.secondmemory.assistant.MemoryAssistant
import com.manan.secondmemory.assistant.MemoryViewModel
import com.manan.secondmemory.data.DatabaseProvider
import com.manan.secondmemory.data.MemoryRepository
import com.manan.secondmemory.speech.LocalSpeechRecognizer
import com.manan.secondmemory.speech.LocalTextToSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

import com.manan.secondmemory.assistant.MemoryViewModelFactory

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
                // ViewModel state will continue to show
                // the previous status.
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
         * Initialize local AI.
         */

        CoroutineScope(
            Dispatchers.Main
        ).launch {

            memoryViewModel
                .setLoadingStatus()

            val result =
                modelManager.initialize()

            result
                .onSuccess {

                    memoryViewModel
                        .setReadyStatus()
                }
                .onFailure { error ->

                    memoryViewModel
                        .setErrorStatus(
                            error.message
                                ?: "AI initialization failed"
                        )
                }
        }

        /*
         * UI
         */

        setContent {

            val status by
            memoryViewModel.status
                .collectAsState()

            val result by
            memoryViewModel.result
                .collectAsState()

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
                    text = status,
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

                Button(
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

                            memoryViewModel
                                .remember()
                        }
                    }
                ) {

                    Text(
                        "REMEMBER 🎙️"
                    )
                }

                Button(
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

                            memoryViewModel
                                .askMemory()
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