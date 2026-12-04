package com.immodi.noteit.data.model

import com.google.firebase.Timestamp
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val NOTE_TYPE_NOTE = "note"
const val NOTE_TYPE_IDEA = "idea"
const val NOTE_TYPE_LINK = "link"
const val NOTE_TYPE_DAILY = "daily_entry"

const val STAGE_INBOX = "inbox"
const val STAGE_FILED = "filed"
const val STAGE_ARCHIVED = "archived"

const val STATUS_DEVELOPING = "developing"
const val STATUS_ACTIVE = "active"
const val STATUS_ARCHIVED = "archived"

data class Note(
    val id: String,
    val title: String,
    val content: String,
    val type: String,
    val tags: List<String>,
    val linkedNoteIds: List<String>,
    val status: String?,
    val url: String?,
    val dailyDate: String?,
    val stage: String,
    val isStarred: Boolean,
    val deletedAt: Timestamp?,
    val resurfacedAt: Timestamp?,
    val createdAt: Timestamp?,
    val updatedAt: Timestamp?,
) {
    val isTrashed: Boolean get() = deletedAt != null
    val isInbox: Boolean get() = stage == STAGE_INBOX && !isTrashed
    val isArchived: Boolean get() = stage == STAGE_ARCHIVED && !isTrashed
    val isActive: Boolean get() = !isTrashed && stage != STAGE_ARCHIVED

    val displayTitle: String
        get() {
            val trimmed = title.trim()
            if (trimmed.isNotEmpty()) return trimmed
            val firstLine = content.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }
            return firstLine
                ?.replace(Regex("^#+\\s*"), "")
                ?.take(80)
                ?: "Untitled"
        }

    val excerpt: String
        get() = content
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(160)
}

data class Tag(
    val id: String,
    val name: String,
    val color: String?,
    val createdAt: Timestamp?,
)

data class Preferences(
    val resurfaceDays: Int = 14,
)

enum class AppSection(val label: String) {
    INBOX("Inbox"),
    NOTES("Notes"),
    IDEAS("Ideas"),
    DAILY("Daily Log"),
    TAGS("Tags"),
    STARRED("Starred"),
    ARCHIVE("Archive"),
    TRASH("Trash"),
    SEARCH("Search"),
    SETTINGS("Settings"),
}

fun List<Note>.forSection(section: AppSection): List<Note> = when (section) {
    AppSection.INBOX -> filter { it.isInbox }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    AppSection.NOTES -> filter { it.isActive }.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
    AppSection.IDEAS -> filter { it.type == NOTE_TYPE_IDEA && it.isActive }
        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
    AppSection.DAILY -> filter { it.type == NOTE_TYPE_DAILY && it.isActive }
        .sortedWith(
            compareByDescending<Note> { it.dailyDate ?: "" }
                .thenByDescending { it.createdAt?.toDate()?.time ?: 0L },
        )
    AppSection.STARRED -> filter { it.isStarred && it.isActive }
        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
    AppSection.ARCHIVE -> filter { it.isArchived }
        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
    AppSection.TRASH -> filter { it.isTrashed }
        .sortedByDescending { it.deletedAt?.toDate()?.time ?: 0L }
    AppSection.TAGS,
    AppSection.SEARCH,
    AppSection.SETTINGS,
    -> emptyList()
}

fun List<Note>.search(
    query: String,
    tags: List<Tag>,
    type: String? = null,
    status: String? = null,
    starredOnly: Boolean = false,
    includeArchived: Boolean = false,
): List<Note> {
    val normalized = query.trim().lowercase(Locale.ROOT)
    val tagNames = tags.associate { it.id to it.name.lowercase(Locale.ROOT) }
    return filter { note ->
        if (note.isTrashed) return@filter false
        if (includeArchived) {
            if (!note.isArchived) return@filter false
        } else if (note.stage == STAGE_ARCHIVED) {
            return@filter false
        }
        if (type != null && note.type != type) return@filter false
        if (status == STAGE_INBOX) {
            if (note.stage != STAGE_INBOX) return@filter false
        } else if (status != null && note.status != status) {
            return@filter false
        }
        if (starredOnly && !note.isStarred) return@filter false
        if (normalized.isEmpty()) return@filter true
        if (note.title.lowercase(Locale.ROOT).contains(normalized)) return@filter true
        if (note.content.lowercase(Locale.ROOT).contains(normalized)) return@filter true
        note.tags.any { tagNames[it]?.contains(normalized) == true }
    }.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
}

fun List<Note>.tagCounts(tags: List<Tag>): Map<String, Int> {
    val counts = tags.associate { it.id to 0 }.toMutableMap()
    for (note in this) {
        if (!note.isActive) continue
        for (tagId in note.tags.toSet()) {
            if (counts.containsKey(tagId)) counts[tagId] = (counts[tagId] ?: 0) + 1
        }
    }
    return counts
}

fun List<Note>.backlinks(noteId: String): List<Note> = filter {
    !it.isTrashed && it.id != noteId && it.linkedNoteIds.contains(noteId)
}.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }

fun List<Note>.resurfaceCandidates(
    resurfaceDays: Int,
    cooldownDays: Int = 7,
    now: Long = System.currentTimeMillis(),
    limit: Int = 3,
): List<Note> {
    val threshold = now - resurfaceDays * 86_400_000L
    val cooldown = now - cooldownDays * 86_400_000L
    return filter { note ->
        note.isInbox &&
            (note.createdAt?.toDate()?.time ?: now) <= threshold &&
            (note.resurfacedAt == null || (note.resurfacedAt.toDate().time <= cooldown))
    }
        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
        .take(limit)
}

fun normalizeTagName(name: String): String = name.trim().lowercase(Locale.ROOT)

fun isValidTagName(name: String): Boolean {
    val trimmed = name.trim()
    return trimmed.length in 1..50 &&
        trimmed == name &&
        !trimmed.contains('/') &&
        trimmed != "." &&
        trimmed != ".."
}

fun localDateString(date: Date = Date()): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

fun formatDailyDate(value: String?): String {
    if (value.isNullOrBlank()) return "Undated"
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(value)
        if (parsed == null) value
        else SimpleDateFormat("EEEE d MMMM yyyy", Locale.getDefault()).format(parsed)
    } catch (_: Exception) {
        value
    }
}

fun formatTimestamp(value: Timestamp?): String {
    val date = value?.toDate() ?: return "—"
    return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(date)
}

fun relativeDay(value: String): String {
    val today = localDateString()
    return when (value) {
        today -> "Today"
        localDateString(Date(System.currentTimeMillis() - 86_400_000L)) -> "Yesterday"
        localDateString(Date(System.currentTimeMillis() + 86_400_000L)) -> "Tomorrow"
        else -> formatDailyDate(value)
    }
}

fun addDays(value: String, days: Int): String {
    val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(value) ?: return value
    return localDateString(Date(parsed.time + days * 86_400_000L))
}
