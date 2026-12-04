package com.immodi.noteit.ui.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.sp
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                eyebrow = "Journal",
                title = "Daily Log",
                subtitle = "A chronological record of days and thoughts.",
                actions = {
                    Button(
                        enabled = !busy,
                        onClick = { newEntry() },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp),
                    ) {
                        Text(
                            text = if (busy) "Creating…" else "New entry",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                },
            )
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TextButton(onClick = { selected = addDays(selected, -1) }) {
                        Text("‹", style = MaterialTheme.typography.headlineSmall)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = relativeDay(selected).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.2.sp,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = formatDailyDate(selected),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                    TextButton(onClick = { selected = addDays(selected, 1) }) {
                        Text("›", style = MaterialTheme.typography.headlineSmall)
                    }
                    TextButton(onClick = { selected = localDateString() }) {
                        Text("Today", style = MaterialTheme.typography.labelMedium)
                    }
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
                    icon = Icons.Outlined.CalendarToday,
                    title = "Nothing recorded for this day",
                    body = "Daily entries are ordinary notes with a date attached.",
                    action = {
                        Button(onClick = { newEntry() }) {
                            Text("Write an entry")
                        }
                    },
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
                Spacer(Modifier.size(4.dp))
            }
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "RECENT DAYS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.3.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        days.forEach { (date, count) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(
                                    onClick = { selected = date },
                                    contentPadding = PaddingValues(horizontal = 0.dp),
                                ) {
                                    Text(
                                        text = relativeDay(date),
                                        style = MaterialTheme.typography.bodyMedium,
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
        }
    }
}
