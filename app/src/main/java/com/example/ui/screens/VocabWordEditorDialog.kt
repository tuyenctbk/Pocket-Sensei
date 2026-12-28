package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.VocabularyWord

private val EDITOR_LANGUAGES = listOf(
    "Japanese",
    "French",
    "Spanish",
    "German",
    "Korean",
    "Mandarin",
    "Italian",
    "English"
)

@Composable
internal fun VocabWordEditorDialog(
    initialWord: VocabularyWord?,
    defaultLanguage: String = "Japanese",
    onDismiss: () -> Unit,
    onSave: (word: String, translation: String, phonetics: String, language: String, masteryLevel: Int) -> Unit,
    onDelete: ((VocabularyWord) -> Unit)? = null
) {
    val isEditing = initialWord != null
    var wordText by remember(initialWord?.id) { mutableStateOf(initialWord?.word.orEmpty()) }
    var translationText by remember(initialWord?.id) { mutableStateOf(initialWord?.translation.orEmpty()) }
    var phoneticsText by remember(initialWord?.id) { mutableStateOf(initialWord?.phonetics.orEmpty()) }
    var selectedLanguage by remember(initialWord?.id) {
        mutableStateOf(
            initialWord?.language?.takeIf { it.isNotBlank() }
                ?: defaultLanguage.takeIf { it in EDITOR_LANGUAGES }
                ?: "Japanese"
        )
    }
    var masteryLevel by remember(initialWord?.id) {
        mutableIntStateOf((initialWord?.masteryLevel ?: 1).coerceIn(1, 5))
    }
    var showValidationError by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color(0xFF141233),
        unfocusedContainerColor = Color(0xFF141233),
        focusedBorderColor = Color(0xFF6366F1),
        unfocusedBorderColor = Color(0xFF312E81),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = Color(0xFFA5B4FC),
        unfocusedLabelColor = Color(0xFF94A3B8),
        cursorColor = Color(0xFFA5B4FC)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1B4B),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        if (isEditing) R.string.vocab_editor_title_edit
                        else R.string.vocab_editor_title_add
                    ),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                if (initialWord != null && onDelete != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("vocab_editor_delete_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.vocab_editor_btn_delete),
                            tint = Color(0xFFFCA5A5)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("vocab_editor_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = wordText,
                    onValueChange = {
                        wordText = it
                        if (showValidationError && it.isNotBlank()) showValidationError = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vocab_editor_word_input"),
                    label = { Text(stringResource(R.string.vocab_editor_field_word), fontSize = 12.sp) },
                    isError = showValidationError,
                    supportingText = if (showValidationError) {
                        {
                            Text(
                                text = stringResource(R.string.vocab_editor_error_word_required),
                                color = Color(0xFFFCA5A5),
                                fontSize = 11.sp
                            )
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = translationText,
                    onValueChange = { translationText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vocab_editor_translation_input"),
                    label = { Text(stringResource(R.string.vocab_editor_field_translation), fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = phoneticsText,
                    onValueChange = { phoneticsText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vocab_editor_phonetics_input"),
                    label = { Text(stringResource(R.string.vocab_editor_field_phonetics), fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors
                )

                Text(
                    text = stringResource(R.string.vocab_editor_field_language),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFA5B4FC)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EDITOR_LANGUAGES, key = { it }) { lang ->
                        FilterChip(
                            selected = selectedLanguage.equals(lang, ignoreCase = true),
                            onClick = { selectedLanguage = lang },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("vocab_editor_lang_${lang.lowercase()}"),
                            label = { Text(localizedLanguageName(lang), fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF4F46E5),
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFF141233),
                                labelColor = Color(0xFFC7D2FE)
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.vocab_editor_field_mastery),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFA5B4FC)
                    )
                    Text(
                        text = stringResource(R.string.vocab_level_format, masteryLevel),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFDE68A)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (level in 1..5) {
                        IconButton(
                            onClick = { masteryLevel = level },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("vocab_editor_star_$level")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = stringResource(R.string.vocab_level_format, level),
                                tint = if (level <= masteryLevel) Color(0xFFFBBF24) else Color(0xFF475569),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (wordText.trim().isBlank()) {
                        showValidationError = true
                    } else {
                        onSave(
                            wordText.trim(),
                            translationText.trim(),
                            phoneticsText.trim(),
                            selectedLanguage,
                            masteryLevel
                        )
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("vocab_editor_save_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
            ) {
                Text(stringResource(R.string.vocab_editor_btn_save), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(stringResource(R.string.btn_close), color = Color(0xFFC7D2FE))
            }
        }
    )

    if (showDeleteConfirm && initialWord != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = Color(0xFF1E1B4B),
            title = {
                Text(
                    text = stringResource(R.string.vocab_delete_confirm_title),
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.vocab_delete_confirm_body, initialWord.word),
                    color = Color(0xFFCBD5E1),
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(initialWord)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("vocab_delete_confirm_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFDC2626),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.vocab_editor_btn_delete), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDeleteConfirm = false },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                    border = BorderStroke(1.dp, Color(0xFF475569)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(stringResource(R.string.btn_close), color = Color(0xFFE2E8F0))
                }
            }
        )
    }
}
