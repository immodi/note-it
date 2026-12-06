import { Timestamp } from 'firebase/firestore'
import { describe, expect, it } from 'vitest'
import {
  backlinks,
  deriveSyncState,
  filterView,
  isActive,
  isArchived,
  isTrashed,
  isValidTagName,
  normalizeTagName,
  noteTitle,
  searchNotes,
  tagCounts,
} from './notes'
import type { NoteDoc, TagDoc } from './types'

const now = 1_800_000_000_000

function note(overrides: Partial<NoteDoc> = {}): NoteDoc {
  return {
    id: 'note-1',
    title: '',
    content: '',
    tags: [],
    linkedNoteIds: [],
    stage: 'filed',
    isStarred: false,
    deletedAt: null,
    createdAt: Timestamp.fromMillis(now),
    updatedAt: Timestamp.fromMillis(now),
    ...overrides,
  }
}

function tag(id: string, name: string): TagDoc {
  return { id, name, color: null, createdAt: Timestamp.fromMillis(now) }
}

describe('note state predicates', () => {
  it('treats filed and archived as mutually exclusive active states', () => {
    expect(isArchived(note({ stage: 'archived' }))).toBe(true)
    expect(isActive(note({ stage: 'archived' }))).toBe(false)
    expect(isActive(note({ stage: 'filed' }))).toBe(true)
  })

  it('treats trashed notes as not active', () => {
    const trashed = note({
      stage: 'filed',
      deletedAt: Timestamp.fromMillis(now),
    })
    expect(isTrashed(trashed)).toBe(true)
    expect(isActive(trashed)).toBe(false)
  })
})

describe('filterView', () => {
  const notes = [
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
    note({ id: 'starred', stage: 'filed', isStarred: true, title: 'Starred' }),
  ]

  it('returns active notes in the notes view', () => {
    expect(
      filterView(notes, 'notes').map((item) => item.id).sort(),
    ).toEqual(['filed', 'starred'])
  })

  it('returns starred notes that are not archived or trashed', () => {
    expect(filterView(notes, 'starred').map((item) => item.id)).toEqual([
      'starred',
    ])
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
