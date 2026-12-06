package com.immodi.noteit.ui.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.StarBorder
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.immodi.noteit.data.model.AppSection
import com.immodi.noteit.data.model.Note
import com.immodi.noteit.data.model.Tag
import com.immodi.noteit.data.model.forSection
import com.immodi.noteit.data.model.formatTimestamp

private data class SectionCopy(
    val eyebrow: String,
    val subtitle: String,
    val emptyTitle: String,
    val emptyBody: String,
    val emptyIcon: ImageVector,
)

private fun copyFor(section: AppSection): SectionCopy = when (section) {
    AppSection.NOTES -> SectionCopy(
        eyebrow = "Library",
        subtitle = "Everything you have written.",
        emptyTitle = "No notes yet",
        emptyBody = "Your first note is one capture away.",
        emptyIcon = Icons.Outlined.Description,
    )
    AppSection.STARRED -> SectionCopy(
        eyebrow = "Kept close",
        subtitle = "The notes you want close at hand.",
        emptyTitle = "Nothing starred",
        emptyBody = "Star a note to keep it within reach.",
        emptyIcon = Icons.Outlined.StarBorder,
    )
    AppSection.ARCHIVE -> SectionCopy(
        eyebrow = "Shelf",
        subtitle = "Out of the way, but not gone.",
        emptyTitle = "The archive is empty",
        emptyBody = "Archive notes you are done with for now.",
        emptyIcon = Icons.Outlined.Archive,
    )
    AppSection.TRASH -> SectionCopy(
        eyebrow = "Removed",
        subtitle = "Restore a note or delete it for good.",
        emptyTitle = "Trash is empty",
        emptyBody = "Deleted notes rest here until you decide.",
        emptyIcon = Icons.Outlined.DeleteOutline,
    )
    else -> SectionCopy(
        eyebrow = "Noteit",
        subtitle = "",
        emptyTitle = "Nothing here",
        emptyBody = "",
        emptyIcon = Icons.Outlined.Description,
    )
}

@Composable
fun NotesListScreen(
    section: AppSection,
    state: NotesUiState,
    onOpenNote: (String) -> Unit,
    onCapture: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visible = state.notes.forSection(section)
    val copy = copyFor(section)

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                eyebrow = copy.eyebrow,
                title = section.label,
                subtitle = copy.subtitle,
                actions = { CountBadge(visible.size) },
            )
        }

        if (visible.isEmpty()) {
            item {
                EmptyState(
                    icon = copy.emptyIcon,
                    title = copy.emptyTitle,
                    body = copy.emptyBody,
                    action = if (section == AppSection.NOTES) {
                        {
                            Button(onClick = onCapture) {
                                Text("Capture a thought")
                            }
                        }
                    } else {
                        null
                    },
                )
            }
        } else {
            items(visible, key = { it.id }) { note ->
                NoteCard(
                    note = note,
                    tags = state.tags,
                    showDeleted = section == AppSection.TRASH,
                    onClick = { onOpenNote(note.id) },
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                eyebrow = "Tag",
                title = tag.name,
                subtitle = "${visible.size} ${if (visible.size == 1) "note" else "notes"} with this tag",
                actions = {
                    TextButton(onClick = onBack) {
                        Text("All tags")
                    }
                },
            )
        }
        if (visible.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Outlined.Label,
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
    val dateLabel = if (showDeleted) {
        "Trashed ${formatTimestamp(note.deletedAt)}"
    } else {
        "Edited ${formatTimestamp(note.updatedAt)}"
    }
    val excerpt = note.excerpt
    val title = note.displayTitle

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (note.isStarred) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "Starred",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (excerpt.isNotBlank() && excerpt != title) {
                Text(
                    text = excerpt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(2.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                noteTags.take(2).forEach { tag ->
                    Text(
                        text = "#${tag.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    body: String,
    icon: ImageVector = Icons.Outlined.Description,
    action: (@Composable () -> Unit)? = null,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            if (body.isNotBlank()) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            action?.invoke()
        }
    }
}
