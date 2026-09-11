package com.manan.secondmemory

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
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
import java.util.Locale
import androidx.lifecycle.lifecycleScope
import com.manan.secondmemory.data.DatabaseProvider
import com.manan.secondmemory.data.Memory
import com.manan.secondmemory.data.MemoryRepository
import kotlinx.coroutines.launch
import androidx.compose.material3.OutlinedTextField

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private lateinit var memoryRepository: MemoryRepository

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null

    private var status = mutableStateOf("Starting...")
    private var result = mutableStateOf("")

    private var searchQuery = mutableStateOf("")

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                status.value = "Microphone permission granted"
            } else {
                status.value = "Microphone permission denied"
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Android TTS
        tts = TextToSpeech(this, this)
        val database = DatabaseProvider.getDatabase(this)
        memoryRepository = MemoryRepository(database.memoryDao())

        setContent {

            // Keep Compose observing our state
            val currentStatus = remember { status }
            val currentResult = remember { result }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text("SECOND MEMORY")

                Text(
                    text = currentStatus.value,
                    modifier = Modifier.padding(20.dp)
                )
                OutlinedTextField(
                    value = searchQuery.value,
                    onValueChange = {
                        searchQuery.value = it
                    },
                    label = {
                        Text("Ask your memory")
                    },
                    modifier = Modifier.padding(bottom = 12.dp)
                )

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

                            testLocalSTT()
                        }
                    }
                ) {
                    Text("REMEMBER")
                }


                Button(
                    onClick = {

                        lifecycleScope.launch {

                            val query = searchQuery.value.trim()

                            if (query.isEmpty()) {
                                status.value = "Please enter something to search"
                                return@launch
                            }

                            status.value = "Searching memory..."

                            val memories =
                                memoryRepository.searchMemories(query)

                            if (memories.isEmpty()) {

                                result.value = ""
                                status.value = "❌ No memories found"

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
                ) {
                    Text("ASK MEMORY")
                }

                Button(
                    onClick = {
                        testLocalTTS()
                    },
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    Text("TEST LOCAL TTS")
                }
                Button(
                    onClick = {

                        lifecycleScope.launch {

                            val memory = Memory(
                                text = "I left my ID card on the desk",
                                type = "memory",
                                timestamp = System.currentTimeMillis()
                            )

                            memoryRepository.insertMemory(memory)

                            status.value = "✅ Test memory saved!"
                        }
                    },
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    Text("TEST MEMORY")
                }
                Button(
                    onClick = {
                        lifecycleScope.launch {

                            val memories = memoryRepository.getAllMemories()

                            if (memories.isEmpty()) {
                                status.value = "No memories found"
                            } else {
                                result.value = memories.joinToString("\n\n") {
                                    "${it.type}: ${it.text}"
                                }

                                status.value = "✅ Loaded ${memories.size} memories"
                            }
                        }
                    },
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    Text("TEST LOAD MEMORIES")
                }

                Text(
                    text = currentResult.value,
                    modifier = Modifier.padding(20.dp)
                )

            }
        }
    }

    // --------------------------------------------------
    // TTS
    // --------------------------------------------------

    override fun onInit(statusCode: Int) {

        if (statusCode == TextToSpeech.SUCCESS) {

            val result = tts?.setLanguage(Locale.US)

            if (
                result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED
            ) {

                status.value = "❌ English TTS unavailable"

            } else {

                status.value = "✅ Local TTS ready"
            }

        } else {

            status.value = "❌ TTS initialization failed"
        }
    }

    private fun testLocalTTS() {

        val text =
            "hello i am your second memory, i remember everything you forget."

        status.value = "🔊 Speaking..."

        tts?.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "second_memory_test"
        )
    }

    // --------------------------------------------------
    // LOCAL STT
    // --------------------------------------------------

    private fun testLocalSTT() {

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {

            status.value =
                "On-device STT API unavailable"

            return
        }

        val available =
            SpeechRecognizer.isOnDeviceRecognitionAvailable(this)

        if (!available) {

            status.value =
                "❌ On-device STT NOT available"

            return
        }

        status.value =
            "✅ On-device STT available. Listening..."

        recognizer =
            SpeechRecognizer.createOnDeviceSpeechRecognizer(this)

        recognizer?.setRecognitionListener(
            object : RecognitionListener {

                override fun onReadyForSpeech(params: Bundle?) {
                    status.value = "🎙️ Speak now..."
                }

                override fun onBeginningOfSpeech() {
                    status.value = "🎙️ Listening..."
                }

                override fun onRmsChanged(rmsdB: Float) {}

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    status.value = "Processing..."
                }

                override fun onError(error: Int) {
                    status.value = "STT error: $error"
                }

                override fun onResults(results: Bundle?) {

                    val matches =
                        results?.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION
                        )

                    if (!matches.isNullOrEmpty()) {

                        val spokenText = matches[0]

                        result.value = spokenText

                        status.value = "Saving memory..."

                        lifecycleScope.launch {

                            val memory = Memory(
                                text = spokenText,
                                type = "memory",
                                timestamp = System.currentTimeMillis()
                            )

                            memoryRepository.insertMemory(memory)

                            status.value = "🧠 Memory saved!"
                        }

                    } else {

                        status.value = "No speech detected"
                    }
                }

                override fun onPartialResults(
                    partialResults: Bundle?
                ) {}

                override fun onEvent(
                    eventType: Int,
                    params: Bundle?
                ) {}
            }
        )

        val intent = Intent(
            RecognizerIntent.ACTION_RECOGNIZE_SPEECH
        ).apply {

            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )

            putExtra(
                RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                false
            )
        }

        recognizer?.startListening(intent)
    }

    override fun onDestroy() {

        recognizer?.destroy()
        recognizer = null

        tts?.stop()
        tts?.shutdown()
        tts = null

        super.onDestroy()
    }
}