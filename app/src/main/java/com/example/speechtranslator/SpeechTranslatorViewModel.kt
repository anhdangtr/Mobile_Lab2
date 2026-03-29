package com.example.speechtranslator

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SpeechTranslatorViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(SpeechTranslatorUiState())
    val uiState: StateFlow<SpeechTranslatorUiState> = _uiState.asStateFlow()

    private var translator: Translator? = null

    fun onPermissionResult(granted: Boolean) {
        if (!granted) {
            setStatus("Microphone permission denied.")
        }
    }

    fun updateSourceLanguage(option: LanguageOption) {
        _uiState.update { it.copy(sourceLanguage = option, translatedText = "") }
        rebuildTranslator()
        translateCurrentTextIfNeeded()
    }

    fun updateTargetLanguage(option: LanguageOption) {
        _uiState.update { it.copy(targetLanguage = option, translatedText = "") }
        rebuildTranslator()
        translateCurrentTextIfNeeded()
    }

    fun swapLanguages() {
        val current = _uiState.value
        _uiState.update {
            it.copy(
                sourceLanguage = current.targetLanguage,
                targetLanguage = current.sourceLanguage,
                originalText = current.translatedText,
                translatedText = current.originalText
            )
        }
        rebuildTranslator()
        translateCurrentTextIfNeeded()
    }

    fun updateOriginalText(text: String, translate: Boolean = true) {
        _uiState.update { it.copy(originalText = text) }
        if (translate) translateText(text)
    }

    fun setListening(value: Boolean) {
        _uiState.update { it.copy(isListening = value) }
        if (!value && _uiState.value.status == "Listening...") {
            setStatus("Ready")
        }
    }

    fun setStatus(message: String) {
        _uiState.update { it.copy(status = message) }
    }

    fun clearAll() {
        _uiState.update {
            it.copy(originalText = "", translatedText = "", status = "Ready")
        }
    }

    private fun translateCurrentTextIfNeeded() {
        val text = _uiState.value.originalText
        if (text.isNotBlank()) {
            translateText(text)
        }
    }

    private fun rebuildTranslator() {
        translator?.close()
        translator = null

        val state = _uiState.value
        val sourceCode = state.sourceLanguage.mlKitCode
        val targetCode = state.targetLanguage.mlKitCode

        if (sourceCode == targetCode) {
            setStatus("Choose two different languages.")
            return
        }

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceCode)
            .setTargetLanguage(targetCode)
            .build()

        translator = Translation.getClient(options)
    }

    private fun translateText(text: String) {
        if (text.isBlank()) {
            _uiState.update { it.copy(translatedText = "") }
            return
        }

        if (translator == null) {
            rebuildTranslator()
        }

        val activeTranslator = translator ?: run {
            setStatus("Translator is unavailable.")
            return
        }

        viewModelScope.launch {
            try {
                setStatus("Downloading translation model...")

                val conditions = DownloadConditions.Builder()
                    .requireWifi()
                    .build()

                activeTranslator.downloadModelIfNeeded(conditions).await()
                setStatus("Translating...")

                val translated = activeTranslator.translate(text).await()
                _uiState.update {
                    it.copy(translatedText = translated, status = "Ready")
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(status = e.message ?: "Translation failed")
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        translator?.close()
    }
}

data class SpeechTranslatorUiState(
    val originalText: String = "",
    val translatedText: String = "",
    val sourceLanguage: LanguageOption = SupportedLanguages.all.first { it.mlKitCode == TranslateLanguage.ENGLISH },
    val targetLanguage: LanguageOption = SupportedLanguages.all.first { it.mlKitCode == TranslateLanguage.SPANISH },
    val status: String = "Ready",
    val isListening: Boolean = false
)

data class LanguageOption(
    val label: String,
    val localeTag: String,
    val mlKitCode: String
)

object SupportedLanguages {
    val all = listOf(
        LanguageOption("English", "en-US", TranslateLanguage.ENGLISH),
        LanguageOption("Vietnamese", "vi-VN", TranslateLanguage.VIETNAMESE),
        LanguageOption("Spanish", "es-ES", TranslateLanguage.SPANISH),
        LanguageOption("French", "fr-FR", TranslateLanguage.FRENCH),
        LanguageOption("German", "de-DE", TranslateLanguage.GERMAN),
        LanguageOption("Japanese", "ja-JP", TranslateLanguage.JAPANESE),
        LanguageOption("Korean", "ko-KR", TranslateLanguage.KOREAN),
        LanguageOption("Chinese", "zh-CN", TranslateLanguage.CHINESE),
        LanguageOption("Hindi", "hi-IN", TranslateLanguage.HINDI),
        LanguageOption("Indonesian", "id-ID", TranslateLanguage.INDONESIAN)
    )
}
