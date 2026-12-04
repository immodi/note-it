import { Timestamp } from 'firebase/firestore'
import { describe, expect, it } from 'vitest'
import {
  backlinks,
  deriveSyncState,
  filterView,
  isActive,
  isArchived,
  isInbox,
  isTrashed,
  isValidTagName,
  normalizeTagName,
  noteTitle,
  resurfaceCandidates,
  searchNotes,
  tagCounts,
} from './notes'
import type { NoteDoc, TagDoc } from './types'

const now = 1_800_000_000_000
const day = 86_400_000

function note(overrides: Partial<NoteDoc> = {}): NoteDoc {
  return {
    id: 'note-1',
    title: '',
    content: '',
    type: 'note',
    tags: [],
    linkedNoteIds: [],
    status: null,
    url: null,
    dailyDate: null,
    stage: 'inbox',
    isStarred: false,
    deletedAt: null,
    resurfacedAt: null,
    createdAt: Timestamp.fromMillis(now),
    updatedAt: Timestamp.fromMillis(now),
    ...overrides,
  }
}

function tag(id: string, name: string): TagDoc {
  return { id, name, color: null, createdAt: Timestamp.fromMillis(now) }
}

describe('note state predicates', () => {
  it('treats inbox, filed, and archived as mutually exclusive active states', () => {
    expect(isInbox(note({ stage: 'inbox' }))).toBe(true)
    expect(isInbox(note({ stage: 'filed' }))).toBe(false)
    expect(isArchived(note({ stage: 'archived' }))).toBe(true)
    expect(isActive(note({ stage: 'archived' }))).toBe(false)
    expect(isActive(note({ stage: 'filed' }))).toBe(true)
  })

  it('treats trashed notes as neither active nor inbox', () => {
    const trashed = note({
      stage: 'inbox',
      deletedAt: Timestamp.fromMillis(now),
    })
    expect(isTrashed(trashed)).toBe(true)
    expect(isInbox(trashed)).toBe(false)
    expect(isActive(trashed)).toBe(false)
  })
})

describe('filterView', () => {
  const notes = [
    note({ id: 'inbox', stage: 'inbox', title: 'Inbox' }),
    note({ id: 'filed', stage: 'filed', title: 'Filed' }),
    note({
      id: 'archived',
      stage: 'archived',
      title: 'Archived',
    }),
    note({
      id: 'trashed',
      stage: 'filed',
      title: 'Trashed',
      deletedAt: Timestamp.fromMillis(now),
    }),
    note({ id: 'idea', stage: 'filed', type: 'idea', title: 'Idea' }),
    note({
      id: 'daily',
      stage: 'filed',
      type: 'daily_entry',
      dailyDate: '2026-12-04',
      title: 'Daily',
    }),
    note({ id: 'starred', stage: 'inbox', isStarred: true, title: 'Starred' }),
  ]

  it('returns inbox items only', () => {
    expect(
      filterView(notes, 'inbox')
        .map((item) => item.id)
        .sort(),
    ).toEqual(['inbox', 'starred'])
  })

  it('includes inbox and filed notes in the notes view', () => {
    expect(
      filterView(notes, 'notes').map((item) => item.id).sort(),
    ).toEqual(['daily', 'filed', 'idea', 'inbox', 'starred'])
  })

  it('returns only ideas and daily entries in their views', () => {
    expect(filterView(notes, 'ideas').map((item) => item.id)).toEqual(['idea'])
    expect(filterView(notes, 'daily').map((item) => item.id)).toEqual(['daily'])
  })

  it('returns archived and trashed views separately', () => {
    expect(filterView(notes, 'archive').map((item) => item.id)).toEqual([
      'archived',
    ])
    expect(filterView(notes, 'trash').map((item) => item.id)).toEqual([
      'trashed',
    ])
  })
})

describe('resurfaceCandidates', () => {
  it('selects old inbox notes and respects the cooldown', () => {
    const old = note({
      id: 'old',
      createdAt: Timestamp.fromMillis(now - 20 * day),
    })
    const recent = note({
      id: 'recent',
      createdAt: Timestamp.fromMillis(now - 2 * day),
    })
    const recentlySurfaced = note({
      id: 'surfaced',
      createdAt: Timestamp.fromMillis(now - 30 * day),
      resurfacedAt: Timestamp.fromMillis(now - 1 * day),
    })
    const filed = note({
      id: 'filed',
      stage: 'filed',
      createdAt: Timestamp.fromMillis(now - 30 * day),
    })

    expect(
      resurfaceCandidates(
        [old, recent, recentlySurfaced, filed],
        14,
        7,
        now,
      ).map((item) => item.id),
    ).toEqual(['old'])
  })
})

describe('searchNotes', () => {
  const tags = [tag('work', 'Work')]
  const notes = [
    note({ id: 'a', title: 'Alpha', content: 'body' }),
    note({ id: 'b', title: 'Beta', content: 'alpha inside' }),
    note({ id: 'c', title: 'Gamma', tags: ['work'] }),
    note({
      id: 'archived',
      stage: 'archived',
      title: 'Alpha archived',
    }),
    note({
      id: 'trashed',
      title: 'Alpha trashed',
      deletedAt: Timestamp.fromMillis(now),
    }),
  ]

  it('matches title, content, and tag names while excluding trash and archived', () => {
    expect(searchNotes(notes, tags, 'alpha').map((item) => item.id)).toEqual([
      'a',
      'b',
    ])
    expect(searchNotes(notes, tags, 'work').map((item) => item.id)).toEqual([
      'c',
    ])
  })

  it('includes archived notes when requested', () => {
    expect(
      searchNotes(notes, tags, 'alpha', { archived: true }).map(
        (item) => item.id,
      ),
    ).toEqual(['archived'])
  })
})

describe('tagCounts and backlinks', () => {
  const tags = [tag('work', 'Work'), tag('unused', 'Unused')]
  const notes = [
    note({ id: 'a', tags: ['work'] }),
    note({ id: 'b', tags: ['work', 'work'] }),
    note({
      id: 'c',
      tags: ['work'],
      deletedAt: Timestamp.fromMillis(now),
    }),
    note({ id: 'd', linkedNoteIds: ['a'] }),
  ]

  it('counts active notes once per tag', () => {
    const counts = tagCounts(notes, tags)
    expect(counts.get('work')).toBe(2)
    expect(counts.get('unused')).toBe(0)
  })

  it('finds backlinks from non-trashed notes', () => {
    expect(backlinks(notes, 'a').map((item) => item.id)).toEqual(['d'])
  })
})

describe('tag names and titles', () => {
  it('normalizes tags and rejects unsafe names', () => {
    expect(normalizeTagName('  Work  ')).toBe('work')
    expect(isValidTagName('Work')).toBe(true)
    expect(isValidTagName(' Work')).toBe(false)
    expect(isValidTagName('a/b')).toBe(false)
    expect(isValidTagName('..')).toBe(false)
  })

  it('derives a title from content when no title is present', () => {
    expect(noteTitle(note({ content: '# A heading\n\nBody' }))).toBe(
      'A heading',
    )
    expect(noteTitle(note())).toBe('Untitled')
  })
})

describe('deriveSyncState', () => {
  it('maps connectivity and pending writes to the four states', () => {
    expect(deriveSyncState(true, 0)).toBe('synced')
    expect(deriveSyncState(true, 2)).toBe('saving')
    expect(deriveSyncState(false, 2)).toBe('pending')
    expect(deriveSyncState(false, 0)).toBe('offline')
  })
})
