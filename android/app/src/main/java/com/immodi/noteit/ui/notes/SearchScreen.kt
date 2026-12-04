package com.immodi.noteit.ui.notes

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.immodi.noteit.data.model.NOTE_TYPE_DAILY
import com.immodi.noteit.data.model.NOTE_TYPE_IDEA
import com.immodi.noteit.data.model.NOTE_TYPE_LINK
import com.immodi.noteit.data.model.NOTE_TYPE_NOTE
import com.immodi.noteit.data.model.STAGE_INBOX
import com.immodi.noteit.data.model.STATUS_ACTIVE
import com.immodi.noteit.data.model.STATUS_ARCHIVED
import com.immodi.noteit.data.model.STATUS_DEVELOPING
import com.immodi.noteit.data.model.search

@Composable
fun SearchScreen(
    state: NotesUiState,
    onOpenNote: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf<String?>(null) }
    var status by rememberSaveable { mutableStateOf<String?>(null) }
    var starredOnly by rememberSaveable { mutableStateOf(false) }
    var includeArchived by rememberSaveable { mutableStateOf(false) }

    val results = state.notes.search(
        query = query,
        tags = state.tags,
        type = type,
        status = status,
        starredOnly = starredOnly,
        includeArchived = includeArchived,
    )

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                eyebrow = "Find",
                title = "Search",
                subtitle = "Find a note by title, content, or tag.",
                actions = { CountBadge(results.size, "result") },
            )
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search titles, content, and tags") },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null)
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = type == null,
                        onClick = { type = null },
                        label = { Text("All") },
                    )
                    FilterChip(
                        selected = type == NOTE_TYPE_NOTE,
                        onClick = { type = NOTE_TYPE_NOTE },
                        label = { Text("Notes") },
                    )
                    FilterChip(
                        selected = type == NOTE_TYPE_IDEA,
                        onClick = { type = NOTE_TYPE_IDEA },
                        label = { Text("Ideas") },
                    )
                    FilterChip(
                        selected = type == NOTE_TYPE_LINK,
                        onClick = { type = NOTE_TYPE_LINK },
                        label = { Text("Links") },
                    )
                    FilterChip(
                        selected = type == NOTE_TYPE_DAILY,
                        onClick = { type = NOTE_TYPE_DAILY },
                        label = { Text("Daily") },
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = status == null,
                        onClick = { status = null },
                        label = { Text("Any status") },
                    )
                    FilterChip(
                        selected = status == STAGE_INBOX,
                        onClick = { status = STAGE_INBOX },
                        label = { Text("Inbox") },
                    )
                    FilterChip(
                        selected = status == STATUS_DEVELOPING,
                        onClick = { status = STATUS_DEVELOPING },
                        label = { Text("Developing") },
                    )
                    FilterChip(
                        selected = status == STATUS_ACTIVE,
                        onClick = { status = STATUS_ACTIVE },
                        label = { Text("Active") },
                    )
                    FilterChip(
                        selected = status == STATUS_ARCHIVED,
                        onClick = { status = STATUS_ARCHIVED },
                        label = { Text("Archived status") },
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = starredOnly,
                        onClick = { starredOnly = !starredOnly },
                        label = { Text("Starred only") },
                    )
                    FilterChip(
                        selected = includeArchived,
                        onClick = { includeArchived = !includeArchived },
                        label = { Text("Include archived") },
                    )
                }
                Text(
                    text = "Trash is excluded. Search runs on content already on this device.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Text(
                text = "${results.size} ${if (results.size == 1) "result" else "results"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (results.isEmpty()) {
            item {
                EmptyState(
                    title = "No matches",
                    body = "Try a different word, or widen the filters.",
                )
            }
        } else {
            items(results, key = { it.id }) { note ->
                NoteCard(
                    note = note,
                    tags = state.tags,
                    onClick = { onOpenNote(note.id) },
                )
            }
        }
    }
}
