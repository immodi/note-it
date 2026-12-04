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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Lightbulb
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.immodi.noteit.data.model.AppSection
import com.immodi.noteit.data.model.NOTE_TYPE_DAILY
import com.immodi.noteit.data.model.NOTE_TYPE_IDEA
import com.immodi.noteit.data.model.NOTE_TYPE_LINK
import com.immodi.noteit.data.model.Note
import com.immodi.noteit.data.model.Tag
import com.immodi.noteit.data.model.forSection
import com.immodi.noteit.data.model.formatDailyDate
import com.immodi.noteit.data.model.formatTimestamp
import com.immodi.noteit.data.model.resurfaceCandidates
import com.immodi.noteit.ui.theme.Accent
import com.immodi.noteit.ui.theme.Gold
import com.immodi.noteit.ui.theme.GoldSoft
import com.immodi.noteit.ui.theme.LinkBlue
import com.immodi.noteit.ui.theme.Muted

private data class SectionCopy(
    val eyebrow: String,
    val subtitle: String,
    val emptyTitle: String,
    val emptyBody: String,
    val emptyIcon: ImageVector,
)

private fun copyFor(section: AppSection): SectionCopy = when (section) {
    AppSection.INBOX -> SectionCopy(
        eyebrow = "Capture",
        subtitle = "Fresh captures waiting for a home.",
        emptyTitle = "The Inbox is clear",
        emptyBody = "New thoughts land here. Capture one whenever it arrives.",
        emptyIcon = Icons.Outlined.Inbox,
    )
    AppSection.NOTES -> SectionCopy(
        eyebrow = "Library",
        subtitle = "Everything you have written, filed and unfiled.",
        emptyTitle = "No notes yet",
        emptyBody = "Your first note is one capture away.",
        emptyIcon = Icons.Outlined.Description,
    )
    AppSection.IDEAS -> SectionCopy(
        eyebrow = "Incubator",
        subtitle = "Thoughts worth developing.",
        emptyTitle = "No ideas yet",
        emptyBody = "Capture an idea and give it room to grow.",
        emptyIcon = Icons.Outlined.Lightbulb,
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
    AppSection.DAILY -> SectionCopy(
        eyebrow = "Journal",
        subtitle = "A chronological record.",
        emptyTitle = "No daily entries",
        emptyBody = "Start with today.",
        emptyIcon = Icons.Outlined.Label,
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
    viewModel: NotesViewModel,
    onOpenNote: (String) -> Unit,
    onCapture: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visible = state.notes.forSection(section)
    val copy = copyFor(section)
    val candidates = if (section == AppSection.INBOX) {
        state.notes.resurfaceCandidates(state.preferences.resurfaceDays)
    } else {
        emptyList()
    }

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
                    icon = copy.emptyIcon,
                    title = copy.emptyTitle,
                    body = copy.emptyBody,
                    action = if (section == AppSection.INBOX) {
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

private fun typeColor(type: String): Color = when (type) {
    NOTE_TYPE_IDEA -> Gold
    NOTE_TYPE_LINK -> LinkBlue
    NOTE_TYPE_DAILY -> Muted
    else -> Accent
}

@Composable
fun NoteCard(
    note: Note,
    tags: List<Tag>,
    showDeleted: Boolean = false,
    onClick: () -> Unit,
) {
    val noteTags = tags.filter { note.tags.contains(it.id) }
    val dateLabel = when {
        showDeleted -> "Trashed ${formatTimestamp(note.deletedAt)}"
        note.dailyDate != null -> formatDailyDate(note.dailyDate)
        else -> "Edited ${formatTimestamp(note.updatedAt)}"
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(typeColor(note.type), CircleShape),
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = note.type.replace('_', ' ').uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                if (note.isStarred) {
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
private fun ResurfaceCard(
    candidates: List<Note>,
    onOpen: (Note) -> Unit,
    onStar: (Note) -> Unit,
    onDismiss: (Note) -> Unit,
) {
    Surface(
        color = GoldSoft,
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, Gold.copy(alpha = 0.32f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "RESURFACING",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                color = Gold,
            )
            Text(
                text = "Still worth a look",
                style = MaterialTheme.typography.headlineSmall,
            )
            candidates.forEachIndexed { index, note ->
                if (index > 0) {
                    HorizontalDivider(color = Gold.copy(alpha = 0.16f))
                }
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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { onOpen(note) },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.height(36.dp),
                        ) {
                            Text("Open", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = { onStar(note) }) {
                            Text("Star", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = { onDismiss(note) }) {
                            Text("Dismiss", style = MaterialTheme.typography.labelMedium)
                        }
                    }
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
