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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.immodi.noteit.data.model.tagCounts
import com.immodi.noteit.ui.theme.Accent
import com.immodi.noteit.ui.theme.Gold
import com.immodi.noteit.ui.theme.LinkBlue
import com.immodi.noteit.ui.theme.Muted

@Composable
fun TagsScreen(
    state: NotesUiState,
    viewModel: NotesViewModel,
    onOpenTag: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val counts = state.notes.tagCounts(state.tags)
    var name by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val sorted = state.tags.sortedBy { it.name.lowercase() }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                eyebrow = "Index",
                title = "Tags",
                subtitle = "A flexible way to gather related notes.",
                actions = { CountBadge(sorted.size, "tag") },
            )
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("New tag name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            enabled = name.isNotBlank() && !busy,
                            onClick = {
                                busy = true
                                error = null
                                viewModel.createTag(
                                    name = name,
                                    onCreated = {
                                        busy = false
                                        name = ""
                                    },
                                    onError = {
                                        busy = false
                                        error = it
                                    },
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text("Add")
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
            }
        }

        if (sorted.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Outlined.Label,
                    title = "No tags yet",
                    body = "Add a tag here, or create one while editing a note.",
                )
            }
        } else {
            items(sorted, key = { it.id }) { tag ->
                val count = counts[tag.id] ?: 0
                Card(
                    onClick = { onOpenTag(tag.id) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(tagDotColor(tag.id, tag.color), CircleShape),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tag.name,
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "$count ${if (count == 1) "note" else "notes"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (count == 0) {
                            IconButton(onClick = { viewModel.deleteTag(tag.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete unused tag",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun tagDotColor(id: String, color: String?): Color {
    if (!color.isNullOrBlank()) {
        runCatching { return Color(android.graphics.Color.parseColor(color)) }
    }
    val palette = listOf(Accent, Gold, LinkBlue, Muted)
    return palette[(id.hashCode() and Int.MAX_VALUE) % palette.size]
}
