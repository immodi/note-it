package com.immodi.noteit.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.immodi.noteit.data.model.AppSection
import com.immodi.noteit.data.model.Note
import com.immodi.noteit.data.model.Tag
import com.immodi.noteit.data.model.forSection
import com.immodi.noteit.data.model.formatDailyDate
import com.immodi.noteit.data.model.formatTimestamp
import com.immodi.noteit.data.model.resurfaceCandidates

@Composable
fun NotesListScreen(
    section: AppSection,
    state: NotesUiState,
    viewModel: NotesViewModel,
    onOpenNote: (String) -> Unit,
    onCapture: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visible = state.notes.forSection(section)
    val candidates = if (section == AppSection.INBOX) {
        state.notes.resurfaceCandidates(state.preferences.resurfaceDays)
    } else {
        emptyList()
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${visible.size} ${if (visible.size == 1) "note" else "notes"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (section == AppSection.INBOX && visible.isEmpty()) {
                    TextButton(onClick = onCapture) {
                        Text("Capture something")
                    }
                }
            }
        }

        if (candidates.isNotEmpty()) {
            item {
                ResurfaceCard(
                    candidates = candidates,
                    onOpen = {
                        viewModel.markResurfaced(it.id)
                        onOpenNote(it.id)
                    },
                    onStar = {
                        viewModel.setStarred(it.id, true)
                        viewModel.markResurfaced(it.id)
                    },
                    onDismiss = { viewModel.markResurfaced(it.id) },
                )
            }
        }

        if (visible.isEmpty()) {
            item {
                EmptyState(
                    title = emptyTitle(section),
                    body = emptyBody(section),
                )
            }
        } else {
            items(visible, key = { it.id }) { note ->
                NoteCard(
                    note = note,
                    tags = state.tags,
                    showDeleted = section == AppSection.TRASH,
                    onClick = {
                        if (section == AppSection.INBOX) viewModel.markResurfaced(note.id)
                        onOpenNote(note.id)
                    },
                )
            }
        }
    }
}

@Composable
fun TagNotesScreen(
    tag: Tag,
    notes: List<Note>,
    tags: List<Tag>,
    onOpenNote: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visible = notes.filter { it.isActive && it.tags.contains(tag.id) }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${visible.size} ${if (visible.size == 1) "note" else "notes"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onBack) {
                    Text("All tags")
                }
            }
        }
        if (visible.isEmpty()) {
            item {
                EmptyState(
                    title = "No notes with this tag",
                    body = "Assign it while editing a note.",
                )
            }
        } else {
            items(visible, key = { it.id }) { note ->
                NoteCard(
                    note = note,
                    tags = tags,
                    onClick = { onOpenNote(note.id) },
                )
            }
        }
    }
}

@Composable
fun NoteCard(
    note: Note,
    tags: List<Tag>,
    showDeleted: Boolean = false,
    onClick: () -> Unit,
) {
    val noteTags = tags.filter { note.tags.contains(it.id) }
    val detail = when {
        showDeleted -> "Trashed ${formatTimestamp(note.deletedAt)}"
        note.dailyDate != null -> formatDailyDate(note.dailyDate)
        else -> "Edited ${formatTimestamp(note.updatedAt)}"
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = note.displayTitle,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (note.isStarred) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Starred",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (note.excerpt.isNotBlank() && note.excerpt != note.displayTitle) {
                Text(
                    text = note.excerpt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = note.type.replace('_', ' ').uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                noteTags.take(3).forEach { tag ->
                    Text(
                        text = "#${tag.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ResurfaceCard(
    candidates: List<Note>,
    onOpen: (Note) -> Unit,
    onStar: (Note) -> Unit,
    onDismiss: (Note) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Still worth a look",
                style = MaterialTheme.typography.titleMedium,
            )
            candidates.forEachIndexed { index, note ->
                if (index > 0) HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = note.displayTitle,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Captured ${formatTimestamp(note.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (note.excerpt.isNotBlank()) {
                        Text(
                            text = note.excerpt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = { onOpen(note) }) {
                            Text("Open")
                        }
                        TextButton(onClick = { onStar(note) }) {
                            Text("Star")
                        }
                        TextButton(onClick = { onDismiss(note) }) {
                            Text("Dismiss")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyState(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun emptyTitle(section: AppSection): String = when (section) {
    AppSection.INBOX -> "The Inbox is clear"
    AppSection.NOTES -> "No notes yet"
    AppSection.IDEAS -> "No ideas yet"
    AppSection.STARRED -> "Nothing starred"
    AppSection.ARCHIVE -> "The archive is empty"
    AppSection.TRASH -> "Trash is empty"
    else -> "Nothing here"
}

private fun emptyBody(section: AppSection): String = when (section) {
    AppSection.INBOX -> "Capture a thought with the + button."
    AppSection.NOTES -> "Your first note is one capture away."
    AppSection.IDEAS -> "Capture an idea and give it room to grow."
    AppSection.STARRED -> "Star a note to keep it within reach."
    AppSection.ARCHIVE -> "Archive notes you are done with for now."
    AppSection.TRASH -> "Deleted notes rest here until you decide."
    else -> ""
}
