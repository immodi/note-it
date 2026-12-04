package com.immodi.noteit.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.immodi.noteit.data.model.NOTE_TYPE_DAILY
import com.immodi.noteit.data.model.NOTE_TYPE_IDEA
import com.immodi.noteit.data.model.NOTE_TYPE_LINK
import com.immodi.noteit.data.model.NOTE_TYPE_NOTE
import com.immodi.noteit.data.model.STAGE_INBOX
import com.immodi.noteit.data.model.localDateString

@OptIn(ExperimentalMaterial3Api::class)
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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

    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "QUICK CAPTURE",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Get it out of your head.",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                }
                IconButton(
                    onClick = { if (!saving) onDismiss() },
                    enabled = !saving,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close",
                    )
                }
            }

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("A thought, a link, something to remember…") },
                minLines = 5,
                maxLines = 10,
                shape = MaterialTheme.shapes.large,
                textStyle = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("capture-input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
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
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (type == NOTE_TYPE_DAILY) {
                OutlinedTextField(
                    value = dailyDate,
                    onValueChange = { dailyDate = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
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

            Spacer(Modifier.height(2.dp))

            Button(
                enabled = !saving,
                onClick = { save() },
                shape = MaterialTheme.shapes.medium,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 20.dp,
                    vertical = 12.dp,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("capture-submit"),
            ) {
                Text(if (saving) "Saving…" else "Capture")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "New captures land in your Inbox.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    enabled = !saving,
                    onClick = onDismiss,
                ) {
                    Text("Cancel")
                }
            }
        }
    }
}
