package com.immodi.noteit.ui.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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

@OptIn(ExperimentalLayoutApi::class)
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
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                )
            }
            Text(
                text = saveLabel.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = when {
                    saveLabel == "Saved" -> MaterialTheme.colorScheme.primary
                    saveLabel == "Could not save" -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { viewModel.setStarred(note.id, !starred) }) {
                Icon(
                    imageVector = if (starred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (starred) "Unstar" else "Star",
                    tint = if (starred) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.alpha(if (starred) 1f else 0.6f),
                )
            }
            if (!trashed) {
                if (note.isInbox) {
                    TextButton(
                        onClick = { viewModel.setStage(note.id, STAGE_FILED) },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                        Text("File", style = MaterialTheme.typography.labelMedium)
                    }
                }
                IconButton(
                    onClick = {
                        viewModel.setStage(
                            note.id,
                            if (note.isArchived) STAGE_FILED else STAGE_ARCHIVED,
                        )
                    },
                ) {
                    Icon(
                        imageVector = if (note.isArchived) {
                            Icons.Outlined.Unarchive
                        } else {
                            Icons.Outlined.Archive
                        },
                        contentDescription = if (note.isArchived) "Unarchive" else "Archive",
                    )
                }
                IconButton(onClick = {
                    viewModel.trash(note.id)
                    onBack()
                }) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Trash",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            } else {
                TextButton(onClick = { viewModel.restore(note.id) }) {
                    Text("Restore", style = MaterialTheme.typography.labelMedium)
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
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
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.extraLarge,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val titleStyle = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 40.sp,
                    lineHeight = 44.sp,
                    letterSpacing = (-0.6).sp,
                )
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    textStyle = titleStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    enabled = !trashed,
                    decorationBox = { inner ->
                        Box {
                            if (title.isEmpty()) {
                                Text(
                                    text = "Untitled",
                                    style = titleStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                        .copy(alpha = 0.45f),
                                )
                            }
                            inner()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor-title"),
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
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
                        enabled = !trashed,
                        shape = MaterialTheme.shapes.medium,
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

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (preview) {
                    MarkdownView(
                        markdown = content.ifBlank { "_Nothing to preview yet._" },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    val contentStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = FontFamily.Serif,
                        fontSize = 18.sp,
                        lineHeight = 30.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    BasicTextField(
                        value = content,
                        onValueChange = { content = it },
                        textStyle = contentStyle,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        enabled = !trashed,
                        decorationBox = { inner ->
                            Box {
                                if (content.isEmpty()) {
                                    Text(
                                        text = "Start writing…",
                                        style = contentStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                            .copy(alpha = 0.45f),
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 320.dp)
                            .testTag("editor-content"),
                    )
                }

                if (type == NOTE_TYPE_LINK && url.trim().isNotEmpty()) {
                    Text(
                        text = url,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        EditorSection(title = "Tags") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tagIds.forEach { id ->
                    val tag = tags.firstOrNull { it.id == id }
                    InputChip(
                        selected = true,
                        onClick = { tagIds = tagIds - id },
                        label = { Text(tag?.name ?: id) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Remove tag",
                                modifier = Modifier.size(15.dp),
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
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        enabled = tagInput.isNotBlank(),
                        onClick = { addTag() },
                    ) {
                        Text("Add")
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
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

        EditorSection(title = "Status") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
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

        EditorSection(title = "Linked notes") {
            if (linkedNotes.isEmpty()) {
                Text(
                    text = "No outgoing links.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    linkedNotes.forEach { linked ->
                        InputChip(
                            selected = true,
                            onClick = { linkedIds = linkedIds - linked.id },
                            label = { Text(linked.displayTitle) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Remove link",
                                    modifier = Modifier.size(15.dp),
                                )
                            },
                        )
                    }
                }
            }
            if (!trashed) {
                TextButton(
                    onClick = { showLinkPicker = true },
                    contentPadding = PaddingValues(horizontal = 0.dp),
                ) {
                    Text("Link a note")
                }
            }
        }

        EditorSection(title = "Backlinks") {
            if (noteBacklinks.isEmpty()) {
                Text(
                    text = "No notes link here yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                noteBacklinks.forEach { linked ->
                    TextButton(
                        onClick = { onOpenNote(linked.id) },
                        contentPadding = PaddingValues(horizontal = 0.dp),
                    ) {
                        Text(linked.displayTitle)
                    }
                }
            }
        }

        EditorSection(title = "Details") {
            DetailRow("Created", formatTimestamp(note.createdAt))
            DetailRow("Modified", formatTimestamp(note.updatedAt))
            DetailRow("Stage", note.stage)
            note.dailyDate?.let { DetailRow("Date", formatDailyDate(it)) }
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

@Composable
private fun EditorSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            content()
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
