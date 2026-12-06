package com.immodi.noteit.data.model

import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class ModelsTest {
    private val now = 1_800_000_000_000L

    private fun note(
        id: String = "note-1",
        title: String = "",
        content: String = "",
        stage: String = STAGE_FILED,
        tags: List<String> = emptyList(),
        linked: List<String> = emptyList(),
        starred: Boolean = false,
        deletedAt: Timestamp? = null,
        createdAt: Long = now,
    ) = Note(
        id = id,
        title = title,
        content = content,
        tags = tags,
        linkedNoteIds = linked,
        stage = stage,
        isStarred = starred,
        deletedAt = deletedAt,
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
    fun `stage predicates distinguish active archived and trashed notes`() {
        assertTrue(note(stage = STAGE_FILED).isActive)
        assertFalse(note(stage = STAGE_FILED).isArchived)
        assertTrue(note(stage = STAGE_ARCHIVED).isArchived)
        assertFalse(note(stage = STAGE_ARCHIVED).isActive)
        assertFalse(note(deletedAt = Timestamp(Date(now))).isActive)
    }

    @Test
    fun `section filters separate active starred archived and trashed notes`() {
        val notes = listOf(
            note(id = "filed", stage = STAGE_FILED),
            note(id = "starred", stage = STAGE_FILED, starred = true),
            note(id = "archived", stage = STAGE_ARCHIVED),
            note(id = "trashed", deletedAt = Timestamp(Date(now))),
        )

        assertEquals(
            listOf("filed", "starred"),
            notes.forSection(AppSection.NOTES).map { it.id }.sorted(),
        )
        assertEquals(listOf("starred"), notes.forSection(AppSection.STARRED).map { it.id })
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
