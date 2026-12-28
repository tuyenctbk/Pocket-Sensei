package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.MainViewModel

@Composable
internal fun ProfileBackupSection(
    viewModel: MainViewModel,
    wordsCount: Int,
    phrasesCount: Int,
    scenariosCount: Int
) {
    val context = LocalContext.current
    var backupStatusMessage by remember { mutableStateOf<String?>(null) }
    var backupStatusIsError by remember { mutableStateOf(false) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportVocabularyCsvToUri(context, uri) { result ->
                result.onSuccess { count ->
                    val msg = context.getString(R.string.backup_msg_csv_exported, count)
                    backupStatusMessage = msg
                    backupStatusIsError = false
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    val msg = context.getString(
                        R.string.backup_msg_error,
                        err.localizedMessage ?: context.getString(R.string.backup_err_export_failed)
                    )
                    backupStatusMessage = msg
                    backupStatusIsError = true
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportFullBackupJsonToUri(context, uri) { result ->
                result.onSuccess { summary ->
                    val msg = context.getString(
                        R.string.backup_msg_json_exported,
                        summary.wordsImported,
                        summary.phrasesImported,
                        summary.scenariosImported
                    )
                    backupStatusMessage = msg
                    backupStatusIsError = false
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    val msg = context.getString(
                        R.string.backup_msg_error,
                        err.localizedMessage ?: context.getString(R.string.backup_err_backup_failed)
                    )
                    backupStatusMessage = msg
                    backupStatusIsError = true
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupFromUri(context, uri) { result ->
                result.onSuccess { summary ->
                    val msg = context.getString(
                        R.string.backup_msg_imported,
                        summary.format,
                        summary.wordsImported,
                        summary.phrasesImported,
                        summary.scenariosImported
                    )
                    backupStatusMessage = msg
                    backupStatusIsError = false
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    val msg = context.getString(
                        R.string.backup_msg_error,
                        err.localizedMessage ?: context.getString(R.string.backup_err_import_failed)
                    )
                    backupStatusMessage = msg
                    backupStatusIsError = true
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    BackupAndExportCard(
        wordsCount = wordsCount,
        phrasesCount = phrasesCount,
        scenariosCount = scenariosCount,
        statusMessage = backupStatusMessage,
        statusIsError = backupStatusIsError,
        onExportCsv = { exportCsvLauncher.launch("pocket_sensei_vocab.csv") },
        onExportJson = { exportJsonLauncher.launch("pocket_sensei_backup.json") },
        onImportBackup = {
            importBackupLauncher.launch(
                arrayOf(
                    "text/csv",
                    "text/comma-separated-values",
                    "application/csv",
                    "application/json",
                    "text/plain"
                )
            )
        }
    )
}

@Composable
internal fun BackupAndExportCard(
    wordsCount: Int,
    phrasesCount: Int,
    scenariosCount: Int,
    statusMessage: String? = null,
    statusIsError: Boolean = false,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportBackup: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_backup_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
        border = BorderStroke(1.dp, Color(0xFF312E81))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column {
                Text(
                    text = stringResource(R.string.backup_card_title),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = stringResource(
                        R.string.backup_card_subtitle,
                        wordsCount,
                        phrasesCount,
                        scenariosCount
                    ),
                    fontSize = 11.sp,
                    color = Color(0xFFA5B4FC)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onExportCsv,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("backup_export_csv_btn"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF7DD3FC))
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.backup_btn_export_csv),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onExportJson,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("backup_export_json_btn"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFA78BFA).copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC4B5FD))
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.backup_btn_export_json),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Button(
                onClick = onImportBackup,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("backup_import_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF4F46E5),
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Upload,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.backup_btn_import),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (!statusMessage.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (statusIsError) Color(0xFF3F1D2B) else Color(0xFF064E3B)
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("backup_status_banner")
                ) {
                    Text(
                        text = statusMessage,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (statusIsError) Color(0xFFFCA5A5) else Color(0xFF6EE7B7)
                    )
                }
            }
        }
    }
}
