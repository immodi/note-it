package com.immodi.noteit.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.immodi.noteit.data.model.NOTE_TYPE_DAILY
import com.immodi.noteit.data.model.NOTE_TYPE_IDEA
import com.immodi.noteit.data.model.NOTE_TYPE_LINK
import com.immodi.noteit.data.model.NOTE_TYPE_NOTE
import com.immodi.noteit.data.model.STAGE_INBOX
import com.immodi.noteit.data.model.localDateString

@Composable
fun QuickCaptureDialog(
    viewModel: NotesViewModel,
    onDismiss: () -> Unit,
) {
    var content by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(NOTE_TYPE_NOTE) }
    var url by rememberSaveable { mutableStateOf("") }
    var dailyDate by rememberSaveable { mutableStateOf(localDateString()) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun save() {
        if (saving) return
        if (content.isBlank() && !(type == NOTE_TYPE_LINK && url.isNotBlank())) {
            error = "Write something first."
            return
        }
        saving = true
        error = null
        viewModel.createNote(
            content = content.trim(),
            type = type,
            stage = STAGE_INBOX,
            dailyDate = if (type == NOTE_TYPE_DAILY) dailyDate else null,
            url = if (type == NOTE_TYPE_LINK) url.trim().ifBlank { null } else null,
            onCreated = {
                saving = false
                onDismiss()
            },
            onError = {
                saving = false
                error = it
            },
        )
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Quick capture") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("A thought, a link, something to remember…") },
                    minLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("capture-input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        NOTE_TYPE_NOTE to "Note",
                        NOTE_TYPE_IDEA to "Idea",
                        NOTE_TYPE_LINK to "Link",
                        NOTE_TYPE_DAILY to "Daily",
                    ).forEach { (value, label) ->
                        FilterChip(
                            selected = type == value,
                            onClick = { type = value },
                            label = { Text(label) },
                        )
                    }
                }
                if (type == NOTE_TYPE_LINK) {
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("URL") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (type == NOTE_TYPE_DAILY) {
                    OutlinedTextField(
                        value = dailyDate,
                        onValueChange = { dailyDate = it },
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                error?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving,
                onClick = { save() },
                modifier = Modifier.testTag("capture-submit"),
            ) {
                Text(if (saving) "Saving…" else "Capture")
            }
        },
        dismissButton = {
            TextButton(
                enabled = !saving,
                onClick = onDismiss,
            ) {
                Text("Cancel")
            }
        },
    )
}
