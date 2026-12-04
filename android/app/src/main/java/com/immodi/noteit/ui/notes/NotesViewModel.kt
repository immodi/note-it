package com.immodi.noteit.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.immodi.noteit.data.NotesRepository
import com.immodi.noteit.data.model.NOTE_TYPE_NOTE
import com.immodi.noteit.data.model.Note
import com.immodi.noteit.data.model.Preferences
import com.immodi.noteit.data.model.STAGE_INBOX
import com.immodi.noteit.data.model.Tag
import com.immodi.noteit.data.model.normalizeTagName
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotesUiState(
    val notes: List<Note> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val preferences: Preferences = Preferences(),
    val loading: Boolean = true,
    val pendingWrites: Boolean = false,
    val cacheOnly: Boolean = false,
)

class NotesViewModel(private val repository: NotesRepository) : ViewModel() {
    private val pending = repository.pendingWrites.map { it.isNotEmpty() }
    private val cacheOnly = repository.cacheOnly.map { it.isNotEmpty() }

    val uiState: StateFlow<NotesUiState> = combine(
        repository.observeNotes(),
        repository.observeTags(),
        repository.observePreferences(),
        pending,
        cacheOnly,
    ) { notes, tags, preferences, pendingWrites, cacheOnly ->
        NotesUiState(
            notes = notes,
            tags = tags,
            preferences = preferences,
            loading = false,
            pendingWrites = pendingWrites,
            cacheOnly = cacheOnly,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NotesUiState(),
    )

    fun createNote(
        content: String,
        type: String = NOTE_TYPE_NOTE,
        stage: String = STAGE_INBOX,
        dailyDate: String? = null,
        url: String? = null,
        onCreated: (String) -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            try {
                val id = repository.createNote(
                    content = content,
                    type = type,
                    stage = stage,
                    dailyDate = dailyDate,
                    url = url,
                )
                onCreated(id)
            } catch (exception: Exception) {
                onError(exception.message ?: "Could not save.")
            }
        }
    }

    fun updateNote(
        id: String,
        fields: Map<String, Any?>,
        onDone: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            try {
                repository.updateNote(id, fields)
                onDone()
            } catch (exception: Exception) {
                onError(exception.message ?: "Could not save.")
            }
        }
    }

    fun setStage(id: String, stage: String) {
        viewModelScope.launch { repository.setStage(id, stage) }
    }

    fun setStarred(id: String, starred: Boolean) {
        viewModelScope.launch { repository.setStarred(id, starred) }
    }

    fun trash(id: String) {
        viewModelScope.launch { repository.trash(id) }
    }

    fun restore(id: String) {
        viewModelScope.launch { repository.restore(id) }
    }

    fun deletePermanently(id: String) {
        val linked = uiState.value.notes.filter { it.linkedNoteIds.contains(id) }
        viewModelScope.launch { repository.deletePermanently(id, linked) }
    }

    fun markResurfaced(id: String) {
        viewModelScope.launch { repository.markResurfaced(id) }
    }

    fun createTag(
        name: String,
        onCreated: (String) -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        val existing = uiState.value.tags.firstOrNull {
            normalizeTagName(it.name) == normalizeTagName(name)
        }
        if (existing != null) {
            onCreated(existing.id)
            return
        }
        viewModelScope.launch {
            try {
                onCreated(repository.createTag(name))
            } catch (exception: Exception) {
                onError(exception.message ?: "Could not create tag.")
            }
        }
    }

    fun deleteTag(id: String) {
        viewModelScope.launch { repository.deleteTag(id) }
    }

    fun updatePreferences(resurfaceDays: Int) {
        viewModelScope.launch { repository.updatePreferences(resurfaceDays) }
    }

    companion object {
        fun factory(uid: String): ViewModelProvider.Factory = viewModelFactory {
            initializer { NotesViewModel(NotesRepository(uid)) }
        }
    }
}
