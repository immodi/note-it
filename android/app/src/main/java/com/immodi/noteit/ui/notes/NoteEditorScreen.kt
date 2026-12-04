package com.immodi.noteit.ui.notes

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.immodi.noteit.data.model.NOTE_TYPE_DAILY
import com.immodi.noteit.data.model.NOTE_TYPE_IDEA
import com.immodi.noteit.data.model.NOTE_TYPE_LINK
import com.immodi.noteit.data.model.NOTE_TYPE_NOTE
import com.immodi.noteit.data.model.Note
import com.immodi.noteit.data.model.STAGE_ARCHIVED
import com.immodi.noteit.data.model.STAGE_FILED
import com.immodi.noteit.data.model.STATUS_ACTIVE
import com.immodi.noteit.data.model.STATUS_ARCHIVED
import com.immodi.noteit.data.model.STATUS_DEVELOPING
import com.immodi.noteit.data.model.Tag
import com.immodi.noteit.data.model.backlinks
import com.immodi.noteit.data.model.formatDailyDate
import com.immodi.noteit.data.model.formatTimestamp
import com.immodi.noteit.data.model.localDateString
import com.immodi.noteit.data.model.normalizeTagName
import kotlinx.coroutines.delay

private data class EditorSnapshot(
    val title: String,
    val content: String,
    val type: String,
    val status: String?,
    val tags: List<String>,
    val linkedIds: List<String>,
    val url: String,
    val dailyDate: String,
)

@Composable
fun NoteEditorScreen(
    note: Note,
    allNotes: List<Note>,
    tags: List<Tag>,
    viewModel: NotesViewModel,
    onBack: () -> Unit,
    onOpenNote: (String) -> Unit,
) {
    var title by remember(note.id) { mutableStateOf(note.title) }
    var content by remember(note.id) { mutableStateOf(note.content) }
    var type by remember(note.id) { mutableStateOf(note.type) }
    var status by remember(note.id) { mutableStateOf(note.status) }
    var tagIds by remember(note.id) { mutableStateOf(note.tags) }
    var linkedIds by remember(note.id) { mutableStateOf(note.linkedNoteIds) }
    var url by remember(note.id) { mutableStateOf(note.url.orEmpty()) }
    var dailyDate by remember(note.id) {
        mutableStateOf(
            note.dailyDate ?: if (note.type == NOTE_TYPE_DAILY) localDateString() else "",
        )
    }
    var preview by remember(note.id) { mutableStateOf(false) }
    var saveLabel by remember(note.id) { mutableStateOf("Auto-saves") }
    var error by remember(note.id) { mutableStateOf<String?>(null) }
    var tagInput by remember(note.id) { mutableStateOf("") }
    var showLinkPicker by remember(note.id) { mutableStateOf(false) }
    var showDeleteConfirm by remember(note.id) { mutableStateOf(false) }

    val trashed = note.isTrashed
    val starred = note.isStarred
    val noteBacklinks = remember(note.id, allNotes) { allNotes.backlinks(note.id) }
    val linkedNotes = remember(note.id, allNotes, linkedIds) {
        linkedIds.mapNotNull { id -> allNotes.firstOrNull { it.id == id } }
    }
    val availableLinks = remember(note.id, allNotes, linkedIds) {
        allNotes.filter {
            it.id != note.id && !it.isTrashed && !linkedIds.contains(it.id)
        }.sortedBy { it.displayTitle.lowercase() }
    }

    var lastSaved by remember(note.id) {
        mutableStateOf(
            EditorSnapshot(
                title = note.title,
                content = note.content,
                type = note.type,
                status = note.status,
                tags = note.tags,
                linkedIds = note.linkedNoteIds,
                url = note.url.orEmpty(),
                dailyDate = note.dailyDate
                    ?: if (note.type == NOTE_TYPE_DAILY) localDateString() else "",
            ),
        )
    }

    LaunchedEffect(note.id) {
        if (note.isInbox) viewModel.markResurfaced(note.id)
    }

    LaunchedEffect(title, content, type, status, tagIds, linkedIds, url, dailyDate) {
        if (trashed) return@LaunchedEffect
        if (type == NOTE_TYPE_DAILY && dailyDate.isBlank()) {
            dailyDate = localDateString()
            return@LaunchedEffect
        }
        val current = EditorSnapshot(
            title = title,
            content = content,
            type = type,
            status = status,
            tags = tagIds,
            linkedIds = linkedIds,
            url = url,
            dailyDate = dailyDate,
        )
        if (current == lastSaved) return@LaunchedEffect
        saveLabel = "Unsaved changes"
        delay(700)
        saveLabel = "Saving…"
        viewModel.updateNote(
            id = note.id,
            fields = mapOf(
                "title" to title,
                "content" to content,
                "type" to type,
                "status" to status,
                "tags" to tagIds,
                "linkedNoteIds" to linkedIds,
                "url" to url.trim().ifBlank { null },
                "dailyDate" to dailyDate.ifBlank { null },
            ),
            onDone = {
                lastSaved = current
                saveLabel = "Saved"
            },
            onError = {
                saveLabel = "Could not save"
                error = it
            },
        )
    }

    fun addTag() {
        val trimmed = tagInput.trim()
        if (trimmed.isEmpty()) return
        val existing = tags.firstOrNull {
            normalizeTagName(it.name) == normalizeTagName(trimmed)
        }
        if (existing != null) {
            if (!tagIds.contains(existing.id)) tagIds = tagIds + existing.id
            tagInput = ""
            return
        }
        viewModel.createTag(
            name = trimmed,
            onCreated = { id ->
                if (!tagIds.contains(id)) tagIds = tagIds + id
                tagInput = ""
            },
            onError = { error = it },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = saveLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { viewModel.setStarred(note.id, !starred) }) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = if (starred) "Unstar" else "Star",
                    tint = if (starred) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.alpha(if (starred) 1f else 0.35f),
                )
            }
            if (!trashed) {
                if (note.isInbox) {
                    TextButton(onClick = { viewModel.setStage(note.id, STAGE_FILED) }) {
                        Text("File")
                    }
                }
                TextButton(
                    onClick = {
                        viewModel.setStage(
                            note.id,
                            if (note.isArchived) STAGE_FILED else STAGE_ARCHIVED,
                        )
                    },
                ) {
                    Text(if (note.isArchived) "Unarchive" else "Archive")
                }
                TextButton(onClick = {
                    viewModel.trash(note.id)
                    onBack()
                }) {
                    Text("Trash")
                }
            } else {
                TextButton(onClick = { viewModel.restore(note.id) }) {
                    Text("Restore")
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete forever",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        if (trashed) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "This note is in Trash. Restore it to edit, or delete it permanently.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        error?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Title") },
            placeholder = { Text("Untitled") },
            textStyle = MaterialTheme.typography.headlineMedium,
            minLines = 1,
            maxLines = 3,
            enabled = !trashed,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("editor-title"),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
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
                    enabled = !trashed,
                    onClick = {
                        type = value
                        if (value == NOTE_TYPE_DAILY && dailyDate.isBlank()) {
                            dailyDate = localDateString()
                        }
                    },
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
                enabled = !trashed,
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
                enabled = !trashed,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = formatDailyDate(dailyDate),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = !preview,
                onClick = { preview = false },
                label = { Text("Write") },
            )
            FilterChip(
                selected = preview,
                onClick = { preview = true },
                label = { Text("Preview") },
            )
        }

        if (preview) {
            MarkdownView(
                markdown = content.ifBlank { "_Nothing to preview yet._" },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Content (Markdown)") },
                minLines = 10,
                maxLines = 40,
                enabled = !trashed,
                textStyle = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor-content"),
            )
        }

        HorizontalDivider()

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Status", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = status == null,
                    enabled = !trashed,
                    onClick = { status = null },
                    label = { Text("None") },
                )
                listOf(
                    STATUS_DEVELOPING to "Developing",
                    STATUS_ACTIVE to "Active",
                    STATUS_ARCHIVED to "Archived",
                ).forEach { (value, label) ->
                    FilterChip(
                        selected = status == value,
                        enabled = !trashed,
                        onClick = { status = value },
                        label = { Text(label) },
                    )
                }
            }
        }

        HorizontalDivider()

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tags", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                tagIds.forEach { id ->
                    val tag = tags.firstOrNull { it.id == id }
                    InputChip(
                        selected = true,
                        onClick = { tagIds = tagIds - id },
                        label = { Text(tag?.name ?: id) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove tag",
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                }
            }
            if (!trashed) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = tagInput,
                        onValueChange = { tagInput = it },
                        label = { Text("Add a tag") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        enabled = tagInput.isNotBlank(),
                        onClick = { addTag() },
                    ) {
                        Text("Add")
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    tags.filter { !tagIds.contains(it.id) }.take(10).forEach { tag ->
                        AssistChip(
                            onClick = { tagIds = tagIds + tag.id },
                            label = { Text(tag.name) },
                        )
                    }
                }
            }
        }

        HorizontalDivider()

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Linked notes", style = MaterialTheme.typography.titleMedium)
                if (!trashed) {
                    TextButton(onClick = { showLinkPicker = true }) {
                        Text("Link")
                    }
                }
            }
            if (linkedNotes.isEmpty()) {
                Text(
                    text = "No outgoing links.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                linkedNotes.forEach { linked ->
                    InputChip(
                        selected = true,
                        onClick = { linkedIds = linkedIds - linked.id },
                        label = { Text(linked.displayTitle) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove link",
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                }
            }
        }

        HorizontalDivider()

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Backlinks", style = MaterialTheme.typography.titleMedium)
            if (noteBacklinks.isEmpty()) {
                Text(
                    text = "No notes link here yet.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                noteBacklinks.forEach { linked ->
                    TextButton(onClick = { onOpenNote(linked.id) }) {
                        Text(linked.displayTitle)
                    }
                }
            }
        }

        HorizontalDivider()

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Details", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Created ${formatTimestamp(note.createdAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Modified ${formatTimestamp(note.updatedAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Stage: ${note.stage}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (note.dailyDate != null) {
                Text(
                    text = "Date: ${formatDailyDate(note.dailyDate)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showLinkPicker) {
        AlertDialog(
            onDismissRequest = { showLinkPicker = false },
            title = { Text("Link a note") },
            text = {
                if (availableLinks.isEmpty()) {
                    Text("No other notes available.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(availableLinks, key = { it.id }) { candidate ->
                            TextButton(
                                onClick = {
                                    linkedIds = linkedIds + candidate.id
                                    showLinkPicker = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(candidate.displayTitle)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLinkPicker = false }) {
                    Text("Close")
                }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete permanently?") },
            text = { Text("This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deletePermanently(note.id)
                        showDeleteConfirm = false
                        onBack()
                    },
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}
