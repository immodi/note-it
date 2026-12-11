package com.immodi.noteit.ui.notes

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.immodi.noteit.data.model.Note
import com.immodi.noteit.data.model.STAGE_ARCHIVED
import com.immodi.noteit.data.model.STAGE_FILED
import com.immodi.noteit.data.model.Tag
import com.immodi.noteit.data.model.backlinks
import com.immodi.noteit.data.model.formatTimestamp
import com.immodi.noteit.data.model.normalizeTagName
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class EditorSnapshot(
    val title: String,
    val content: String,
    val tags: List<String>,
    val linkedIds: List<String>,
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
    var tagIds by remember(note.id) { mutableStateOf(note.tags) }
    var linkedIds by remember(note.id) { mutableStateOf(note.linkedNoteIds) }
    var preview by remember(note.id) { mutableStateOf(false) }
    var saveLabel by remember(note.id) { mutableStateOf("Auto-saves") }
    var error by remember(note.id) { mutableStateOf<String?>(null) }
    var tagInput by remember(note.id) { mutableStateOf("") }
    var showLinkPicker by remember(note.id) { mutableStateOf(false) }
    var showDeleteConfirm by remember(note.id) { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val starContainer by animateColorAsState(
        targetValue = if (note.isStarred) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        label = "star container",
    )
    val starContent by animateColorAsState(
        targetValue = if (note.isStarred) {
            MaterialTheme.colorScheme.onTertiaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "star content",
    )
    val archiveContainer by animateColorAsState(
        targetValue = if (note.isArchived) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        label = "archive container",
    )
    val archiveContent by animateColorAsState(
        targetValue = if (note.isArchived) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "archive content",
    )

    fun toggleArchive() {
        val wasArchived = note.isArchived
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.setStage(note.id, if (wasArchived) STAGE_FILED else STAGE_ARCHIVED)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = if (wasArchived) "Note moved to Notes" else "Note archived",
                actionLabel = "Undo",
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.setStage(
                    note.id,
                    if (wasArchived) STAGE_ARCHIVED else STAGE_FILED,
                )
            }
        }
    }

    fun trashCurrentNote() {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.trash(note.id)
        onBack()
    }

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
                tags = note.tags,
                linkedIds = note.linkedNoteIds,
            ),
        )
    }

    LaunchedEffect(title, content, tagIds, linkedIds) {
        if (trashed) return@LaunchedEffect
        val current = EditorSnapshot(
            title = title,
            content = content,
            tags = tagIds,
            linkedIds = linkedIds,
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
                "tags" to tagIds,
                "linkedNoteIds" to linkedIds,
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

    Box(modifier = Modifier.fillMaxSize()) {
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
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            EditorActionButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back",
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = onBack,
            )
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
            EditorActionButton(
                icon = if (starred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = if (starred) "Unstar" else "Star",
                containerColor = starContainer,
                contentColor = starContent,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.setStarred(note.id, !starred)
                },
            )
            if (!trashed) {
                EditorActionButton(
                    icon = if (note.isArchived) {
                        Icons.Outlined.Unarchive
                    } else {
                        Icons.Outlined.Archive
                    },
                    contentDescription = if (note.isArchived) "Unarchive" else "Archive",
                    containerColor = archiveContainer,
                    contentColor = archiveContent,
                    onClick = { toggleArchive() },
                )
                EditorActionButton(
                    icon = Icons.Outlined.DeleteOutline,
                    contentDescription = "Trash",
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    onClick = { trashCurrentNote() },
                )
            } else {
                TextButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.restore(note.id)
                    },
                ) {
                    Text("Restore", style = MaterialTheme.typography.labelMedium)
                }
                EditorActionButton(
                    icon = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete forever",
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    onClick = { showDeleteConfirm = true },
                )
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

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp),
        )
    }
}

@Composable
private fun EditorActionButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    FilledTonalIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
        modifier = Modifier.size(42.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(20.dp),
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
