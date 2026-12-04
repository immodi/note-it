package com.immodi.noteit.data.model

import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class ModelsTest {
    private val now = 1_800_000_000_000L
    private val day = 86_400_000L

    private fun note(
        id: String = "note-1",
        title: String = "",
        content: String = "",
        type: String = NOTE_TYPE_NOTE,
        stage: String = STAGE_INBOX,
        tags: List<String> = emptyList(),
        linked: List<String> = emptyList(),
        starred: Boolean = false,
        deletedAt: Timestamp? = null,
        createdAt: Long = now,
        resurfacedAt: Timestamp? = null,
    ) = Note(
        id = id,
        title = title,
        content = content,
        type = type,
        tags = tags,
        linkedNoteIds = linked,
        status = null,
        url = null,
        dailyDate = null,
        stage = stage,
        isStarred = starred,
        deletedAt = deletedAt,
        resurfacedAt = resurfacedAt,
        createdAt = Timestamp(Date(createdAt)),
        updatedAt = Timestamp(Date(createdAt)),
    )

    private fun tag(id: String, name: String) = Tag(
        id = id,
        name = name,
        color = null,
        createdAt = Timestamp(Date(now)),
    )

    @Test
    fun `stage predicates are mutually exclusive`() {
        assertTrue(note(stage = STAGE_INBOX).isInbox)
        assertFalse(note(stage = STAGE_FILED).isInbox)
        assertTrue(note(stage = STAGE_ARCHIVED).isArchived)
        assertFalse(note(stage = STAGE_ARCHIVED).isActive)
        assertFalse(note(deletedAt = Timestamp(Date(now))).isActive)
    }

    @Test
    fun `section filters include inbox items in notes`() {
        val notes = listOf(
            note(id = "inbox", stage = STAGE_INBOX),
            note(id = "filed", stage = STAGE_FILED),
            note(id = "archived", stage = STAGE_ARCHIVED),
            note(id = "trashed", deletedAt = Timestamp(Date(now))),
        )

        assertEquals(listOf("inbox"), notes.forSection(AppSection.INBOX).map { it.id })
        assertEquals(
            listOf("filed", "inbox"),
            notes.forSection(AppSection.NOTES).map { it.id }.sorted(),
        )
        assertEquals(listOf("archived"), notes.forSection(AppSection.ARCHIVE).map { it.id })
        assertEquals(listOf("trashed"), notes.forSection(AppSection.TRASH).map { it.id })
    }

    @Test
    fun `search matches title content and tag names`() {
        val tags = listOf(tag("work", "Work"))
        val notes = listOf(
            note(id = "a", title = "Alpha"),
            note(id = "b", content = "alpha inside"),
            note(id = "c", tags = listOf("work")),
            note(id = "archived", title = "Alpha archived", stage = STAGE_ARCHIVED),
            note(id = "trashed", title = "Alpha trashed", deletedAt = Timestamp(Date(now))),
        )

        assertEquals(listOf("a", "b"), notes.search("alpha", tags).map { it.id }.sorted())
        assertEquals(listOf("c"), notes.search("work", tags).map { it.id })
        assertEquals(
            listOf("archived"),
            notes.search("alpha", tags, includeArchived = true).map { it.id },
        )
    }

    @Test
    fun `tag counts ignore trashed notes and count duplicates once`() {
        val tags = listOf(tag("work", "Work"), tag("unused", "Unused"))
        val notes = listOf(
            note(id = "a", tags = listOf("work")),
            note(id = "b", tags = listOf("work", "work")),
            note(id = "c", tags = listOf("work"), deletedAt = Timestamp(Date(now))),
        )

        val counts = notes.tagCounts(tags)
        assertEquals(2, counts["work"])
        assertEquals(0, counts["unused"])
    }

    @Test
    fun `backlinks find notes pointing at a note`() {
        val notes = listOf(
            note(id = "a"),
            note(id = "b", linked = listOf("a")),
            note(id = "c", linked = listOf("a"), deletedAt = Timestamp(Date(now))),
        )

        assertEquals(listOf("b"), notes.backlinks("a").map { it.id })
    }

    @Test
    fun `resurfacing selects old inbox notes and respects cooldown`() {
        val notes = listOf(
            note(id = "old", createdAt = now - 20 * day),
            note(id = "recent", createdAt = now - 2 * day),
            note(
                id = "surfaced",
                createdAt = now - 30 * day,
                resurfacedAt = Timestamp(Date(now - day)),
            ),
            note(id = "filed", stage = STAGE_FILED, createdAt = now - 30 * day),
        )

        assertEquals(
            listOf("old"),
            notes.resurfaceCandidates(14, now = now).map { it.id },
        )
    }

    @Test
    fun `tag names are normalized and validated`() {
        assertEquals("work", normalizeTagName("  Work  "))
        assertTrue(isValidTagName("Work"))
        assertFalse(isValidTagName(" Work"))
        assertFalse(isValidTagName("a/b"))
        assertFalse(isValidTagName(".."))
    }

    @Test
    fun `title falls back to the first content line`() {
        assertEquals("A heading", note(content = "# A heading\n\nBody").displayTitle)
        assertEquals("Untitled", note().displayTitle)
    }
}
