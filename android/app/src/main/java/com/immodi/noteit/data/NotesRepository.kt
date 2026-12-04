package com.immodi.noteit.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.immodi.noteit.data.model.NOTE_TYPE_DAILY
import com.immodi.noteit.data.model.NOTE_TYPE_NOTE
import com.immodi.noteit.data.model.Note
import com.immodi.noteit.data.model.Preferences
import com.immodi.noteit.data.model.STAGE_FILED
import com.immodi.noteit.data.model.STAGE_INBOX
import com.immodi.noteit.data.model.Tag
import com.immodi.noteit.data.model.isValidTagName
import com.immodi.noteit.data.model.localDateString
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
    private val preferences = db.collection("users").document(uid)
        .collection("settings").document("preferences")

    private val pendingSources = MutableStateFlow<Set<String>>(emptySet())
    val pendingWrites: StateFlow<Set<String>> = pendingSources

    private val cacheSources = MutableStateFlow<Set<String>>(emptySet())
    val cacheOnly: StateFlow<Set<String>> = cacheSources

    fun observeNotes(): Flow<List<Note>> = callbackFlow {
        val registration = notes.addSnapshotListener { snapshot, error ->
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
        val registration = tags.addSnapshotListener { snapshot, error ->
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

    fun observePreferences(): Flow<Preferences> = callbackFlow {
        val registration = preferences.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            updatePending("preferences", snapshot?.metadata?.hasPendingWrites() == true)
            updateCache("preferences", snapshot?.metadata?.isFromCache() == true)
            val days = snapshot?.getLong("resurfaceDays")?.toInt()
            trySend(
                Preferences(
                    resurfaceDays = if (days != null && days in 1..365) days else 14,
                ),
            )
        }
        awaitClose { registration.remove() }
    }

    suspend fun createNote(
        content: String,
        type: String = NOTE_TYPE_NOTE,
        stage: String = STAGE_INBOX,
        dailyDate: String? = null,
        url: String? = null,
    ): String {
        val id = UUID.randomUUID().toString()
        val date = if (type == NOTE_TYPE_DAILY) (dailyDate ?: localDateString()) else dailyDate
        notes.document(id).set(
            mapOf<String, Any?>(
                "title" to "",
                "content" to content,
                "type" to type,
                "tags" to emptyList<String>(),
                "linkedNoteIds" to emptyList<String>(),
                "status" to null,
                "url" to url,
                "dailyDate" to date,
                "stage" to stage,
                "isStarred" to false,
                "deletedAt" to null,
                "resurfacedAt" to null,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        return id
    }

    suspend fun updateNote(id: String, fields: Map<String, Any?>) {
        val patch = fields.toMutableMap()
        if (patch["type"] == NOTE_TYPE_DAILY && patch["dailyDate"] == null) {
            patch["dailyDate"] = localDateString()
        }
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

    suspend fun markResurfaced(id: String) {
        notes.document(id).update("resurfacedAt", FieldValue.serverTimestamp())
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

    suspend fun updatePreferences(resurfaceDays: Int) {
        preferences.set(
            mapOf(
                "resurfaceDays" to resurfaceDays.coerceIn(1, 365),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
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
            type = data["type"] as? String ?: NOTE_TYPE_NOTE,
            tags = (data["tags"] as? List<*>)?.filterIsInstance<String>().orEmpty(),
            linkedNoteIds = (data["linkedNoteIds"] as? List<*>)
                ?.filterIsInstance<String>()
                .orEmpty(),
            status = data["status"] as? String,
            url = data["url"] as? String,
            dailyDate = data["dailyDate"] as? String,
            stage = data["stage"] as? String ?: STAGE_FILED,
            isStarred = data["isStarred"] as? Boolean ?: false,
            deletedAt = document.getTimestamp("deletedAt"),
            resurfacedAt = document.getTimestamp("resurfacedAt"),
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
