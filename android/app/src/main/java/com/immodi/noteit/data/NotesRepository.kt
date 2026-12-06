package com.immodi.noteit.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.immodi.noteit.data.model.Note
import com.immodi.noteit.data.model.STAGE_ARCHIVED
import com.immodi.noteit.data.model.STAGE_FILED
import com.immodi.noteit.data.model.Tag
import com.immodi.noteit.data.model.isValidTagName
import com.immodi.noteit.data.model.normalizeTagName
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

class NotesRepository(private val uid: String) {
    private val db = FirebaseFirestore.getInstance()
    private val notes = db.collection("users").document(uid).collection("notes")
    private val tags = db.collection("users").document(uid).collection("tags")

    private val pendingSources = MutableStateFlow<Set<String>>(emptySet())
    val pendingWrites: StateFlow<Set<String>> = pendingSources

    private val cacheSources = MutableStateFlow<Set<String>>(emptySet())
    val cacheOnly: StateFlow<Set<String>> = cacheSources

    fun observeNotes(): Flow<List<Note>> = callbackFlow {
        val registration = notes.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            updatePending("notes", snapshot?.metadata?.hasPendingWrites() == true)
            updateCache("notes", snapshot?.metadata?.isFromCache() == true)
            trySend(snapshot?.documents?.map(::toNote).orEmpty())
        }
        awaitClose { registration.remove() }
    }

    fun observeTags(): Flow<List<Tag>> = callbackFlow {
        val registration = tags.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            updatePending("tags", snapshot?.metadata?.hasPendingWrites() == true)
            updateCache("tags", snapshot?.metadata?.isFromCache() == true)
            trySend(snapshot?.documents?.map(::toTag).orEmpty())
        }
        awaitClose { registration.remove() }
    }

    suspend fun createNote(
        content: String,
        stage: String = STAGE_FILED,
    ): String {
        val id = UUID.randomUUID().toString()
        notes.document(id).set(
            mapOf<String, Any?>(
                "title" to "",
                "content" to content,
                "tags" to emptyList<String>(),
                "linkedNoteIds" to emptyList<String>(),
                "stage" to stage,
                "isStarred" to false,
                "deletedAt" to null,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        return id
    }

    suspend fun updateNote(id: String, fields: Map<String, Any?>) {
        val patch = fields.toMutableMap()
        patch["updatedAt"] = FieldValue.serverTimestamp()
        notes.document(id).update(patch)
    }

    suspend fun setStage(id: String, stage: String) {
        updateNote(id, mapOf("stage" to stage))
    }

    suspend fun setStarred(id: String, starred: Boolean) {
        updateNote(id, mapOf("isStarred" to starred))
    }

    suspend fun trash(id: String) {
        notes.document(id).update(
            mapOf(
                "deletedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
    }

    suspend fun restore(id: String) {
        notes.document(id).update(
            mapOf(
                "deletedAt" to null,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
    }

    suspend fun deletePermanently(id: String, linkedNotes: List<Note>) {
        val batch = db.batch()
        for (note in linkedNotes) {
            batch.update(
                notes.document(note.id),
                mapOf(
                    "linkedNoteIds" to note.linkedNoteIds.filter { it != id },
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
        }
        batch.delete(notes.document(id))
        batch.commit()
    }

    suspend fun createTag(name: String): String {
        require(isValidTagName(name)) {
            "Tag names must be 1–50 characters, have no leading or trailing spaces, and may not contain “/”."
        }
        val id = normalizeTagName(name)
        tags.document(id).set(
            mapOf(
                "name" to name,
                "color" to null,
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        )
        return id
    }

    suspend fun deleteTag(id: String) {
        tags.document(id).delete()
    }

    private fun updatePending(source: String, pending: Boolean) {
        pendingSources.update { current ->
            if (pending) current + source else current - source
        }
    }

    private fun updateCache(source: String, cached: Boolean) {
        cacheSources.update { current ->
            if (cached) current + source else current - source
        }
    }

    private fun toNote(document: DocumentSnapshot): Note {
        val data = document.data.orEmpty()
        val created = document.getTimestamp("createdAt")
        val updated = document.getTimestamp("updatedAt")
        val localNow = Timestamp.now()
        return Note(
            id = document.id,
            title = data["title"] as? String ?: "",
            content = data["content"] as? String ?: "",
            tags = (data["tags"] as? List<*>)?.filterIsInstance<String>().orEmpty(),
            linkedNoteIds = (data["linkedNoteIds"] as? List<*>)
                ?.filterIsInstance<String>()
                .orEmpty(),
            stage = if (data["stage"] == STAGE_ARCHIVED) STAGE_ARCHIVED else STAGE_FILED,
            isStarred = data["isStarred"] as? Boolean ?: false,
            deletedAt = document.getTimestamp("deletedAt"),
            createdAt = created ?: updated ?: localNow,
            updatedAt = updated ?: created ?: localNow,
        )
    }

    private fun toTag(document: DocumentSnapshot): Tag {
        val data = document.data.orEmpty()
        return Tag(
            id = document.id,
            name = data["name"] as? String ?: document.id,
            color = data["color"] as? String,
            createdAt = document.getTimestamp("createdAt"),
        )
    }
}
