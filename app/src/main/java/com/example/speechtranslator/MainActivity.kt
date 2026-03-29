package com.example.speechtranslator

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.example.speechtranslator.ui.SpeechTranslatorScreen
import com.example.speechtranslator.ui.theme.SpeechTranslatorTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: SpeechTranslatorViewModel by viewModels()
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionResult(granted)
        if (granted) {
            startListening()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                setRecognitionListener(createRecognitionListener())
            }
        } else {
            viewModel.setStatus("Speech recognition is not available on this device.")
        }

        setContent {
            SpeechTranslatorTheme {
                var permissionChecked by remember { mutableStateOf(hasAudioPermission()) }

                DisposableEffect(Unit) {
                    onDispose {
                        stopListening()
                        speechRecognizer?.destroy()
                        speechRecognizer = null
                    }
                }

                val uiState by viewModel.uiState.collectAsState()

                SpeechTranslatorScreen(
                    state = uiState,
                    hasPermission = permissionChecked,
                    onRequestPermission = {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onToggleListening = {
                        permissionChecked = hasAudioPermission()
                        if (!permissionChecked) {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            if (isListening) stopListening() else startListening()
                        }
                    },
                    onSourceLanguageChange = viewModel::updateSourceLanguage,
                    onTargetLanguageChange = viewModel::updateTargetLanguage,
                    onSwapLanguages = viewModel::swapLanguages,
                    onClear = viewModel::clearAll
                )
            }
        }
    }

    private fun hasAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun startListening() {
        if (speechRecognizer == null) {
            viewModel.setStatus("Speech recognizer is not initialized.")
            return
        }

        val languageTag = viewModel.uiState.value.sourceLanguage.localeTag
        val locale = Locale.forLanguageTag(languageTag)

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }

        isListening = true
        viewModel.setListening(true)
        speechRecognizer?.startListening(intent)
    }

    private fun stopListening() {
        isListening = false
        viewModel.setListening(false)
        speechRecognizer?.stopListening()
        speechRecognizer?.cancel()
    }

    private fun createRecognitionListener(): RecognitionListener {
        return object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                viewModel.setStatus("Listening...")
            }

            override fun onBeginningOfSpeech() {
                viewModel.setStatus("Speech detected")
            }

            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                isListening = false
                viewModel.setListening(false)
                viewModel.setStatus("Processing speech...")
            }

            override fun onError(error: Int) {
                isListening = false
                viewModel.setListening(false)
                viewModel.setStatus(errorMessage(error))
            }

            override fun onResults(results: Bundle?) {
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()

                if (text.isNotBlank()) {
                    viewModel.updateOriginalText(text)
                } else {
                    viewModel.setStatus("No speech recognized.")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()

                if (text.isNotBlank()) {
                    viewModel.updateOriginalText(text, translate = false)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        }
    }

    private fun errorMessage(errorCode: Int): String {
        return when (errorCode) {
            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
            SpeechRecognizer.ERROR_CLIENT -> "Client error."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Missing microphone permission."
            SpeechRecognizer.ERROR_NETWORK -> "Network error."
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout."
            SpeechRecognizer.ERROR_NO_MATCH -> "No matching speech found."
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer is busy."
            SpeechRecognizer.ERROR_SERVER -> "Server error."
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input detected."
            else -> "Speech recognition failed."
        }
    }
}
