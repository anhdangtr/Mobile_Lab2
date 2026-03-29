package com.example.speechtranslator.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.speechtranslator.LanguageOption
import com.example.speechtranslator.SpeechTranslatorUiState

@Composable
fun SpeechTranslatorScreen(
    state: SpeechTranslatorUiState,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onToggleListening: () -> Unit,
    onSourceLanguageChange: (LanguageOption) -> Unit,
    onTargetLanguageChange: (LanguageOption) -> Unit,
    onSwapLanguages: () -> Unit,
    onClear: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(hasPermission) {
        if (!hasPermission) {
            snackbarHostState.showSnackbar("Microphone permission is required.")
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onToggleListening) {
                if (state.isListening) {
                    Icon(Icons.Default.Stop, contentDescription = "Stop listening")
                } else {
                    Icon(Icons.Default.Mic, contentDescription = "Start listening")
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Speech to Text Translator",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = state.status,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )

            LanguageSelectorSection(
                state = state,
                onSourceLanguageChange = onSourceLanguageChange,
                onTargetLanguageChange = onTargetLanguageChange,
                onSwapLanguages = onSwapLanguages
            )

            AssistChip(
                onClick = {
                    if (hasPermission) onToggleListening() else onRequestPermission()
                },
                label = {
                    Text(if (state.isListening) "Listening... tap to stop" else "Tap to start recording")
                },
                leadingIcon = {
                    Icon(
                        if (state.isListening) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = null
                    )
                }
            )

            TranslationCard(
                title = "Original text",
                value = state.originalText.ifBlank { "Speech text will appear here." }
            )

            TranslationCard(
                title = "Translated text",
                value = state.translatedText.ifBlank { "Translated result will appear here." }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AssistChip(
                    onClick = onClear,
                    label = { Text("Clear") },
                    leadingIcon = { Icon(Icons.Default.Clear, contentDescription = null) }
                )
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
private fun TranslationCard(title: String, value: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = value, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun LanguageSelectorSection(
    state: SpeechTranslatorUiState,
    onSourceLanguageChange: (LanguageOption) -> Unit,
    onTargetLanguageChange: (LanguageOption) -> Unit,
    onSwapLanguages: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LanguageDropdown(
            label = "Source language",
            selected = state.sourceLanguage,
            onSelected = onSourceLanguageChange
        )
        LanguageDropdown(
            label = "Target language",
            selected = state.targetLanguage,
            onSelected = onTargetLanguageChange
        )
        AssistChip(
            onClick = onSwapLanguages,
            label = { Text("Swap languages") },
            leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageDropdown(
    label: String,
    selected: LanguageOption,
    onSelected: (LanguageOption) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selected.label,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            com.example.speechtranslator.SupportedLanguages.all.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    }
                )
            }
        }
    }
}
