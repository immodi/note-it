package com.immodi.noteit.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.immodi.noteit.data.model.NOTE_TYPE_DAILY
import com.immodi.noteit.data.model.STAGE_FILED
import com.immodi.noteit.data.model.addDays
import com.immodi.noteit.data.model.formatDailyDate
import com.immodi.noteit.data.model.localDateString
import com.immodi.noteit.data.model.relativeDay

@Composable
fun DailyScreen(
    state: NotesUiState,
    viewModel: NotesViewModel,
    onOpenNote: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selected by rememberSaveable { mutableStateOf(localDateString()) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    val entries = state.notes
        .filter { it.type == NOTE_TYPE_DAILY && it.isActive && it.dailyDate == selected }
        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    val days = state.notes
        .filter { it.type == NOTE_TYPE_DAILY && it.isActive && it.dailyDate != null }
        .groupBy { it.dailyDate ?: "" }
        .mapValues { it.value.size }
        .toList()
        .sortedByDescending { it.first }
        .take(21)

    fun newEntry() {
        if (busy) return
        busy = true
        error = null
        viewModel.createNote(
            content = "",
            type = NOTE_TYPE_DAILY,
            stage = STAGE_FILED,
            dailyDate = selected,
            onCreated = {
                busy = false
                onOpenNote(it)
            },
            onError = {
                busy = false
                error = it
            },
        )
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TextButton(onClick = { selected = addDays(selected, -1) }) {
                    Text("‹")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = relativeDay(selected),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatDailyDate(selected),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                TextButton(onClick = { selected = addDays(selected, 1) }) {
                    Text("›")
                }
                TextButton(onClick = { selected = localDateString() }) {
                    Text("Today")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${entries.size} ${if (entries.size == 1) "entry" else "entries"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    enabled = !busy,
                    onClick = { newEntry() },
                ) {
                    Text(if (busy) "Creating…" else "New entry")
                }
            }
            error?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        if (entries.isEmpty()) {
            item {
                EmptyState(
                    title = "Nothing recorded for this day",
                    body = "Daily entries are ordinary notes with a date attached.",
                )
            }
        } else {
            items(entries, key = { it.id }) { note ->
                NoteCard(
                    note = note,
                    tags = state.tags,
                    onClick = { onOpenNote(note.id) },
                )
            }
        }

        if (days.isNotEmpty()) {
            item {
                Text(
                    text = "Recent days",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 14.dp),
                )
            }
            items(days, key = { it.first }) { (date, count) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = { selected = date }) {
                        Text(
                            text = relativeDay(date),
                            color = if (date == selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
