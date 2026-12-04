import type { Timestamp } from 'firebase/firestore'
import type {
  IdeaStatus,
  NoteDoc,
  NoteType,
  NoteView,
  SearchFilters,
  TagDoc,
} from './types'

const DAY_MS = 86_400_000

export function isTrashed(note: NoteDoc): boolean {
  return note.deletedAt != null
}

export function isInbox(note: NoteDoc): boolean {
  return note.stage === 'inbox' && !isTrashed(note)
}

export function isFiled(note: NoteDoc): boolean {
  return note.stage === 'filed' && !isTrashed(note)
}

export function isArchived(note: NoteDoc): boolean {
  return note.stage === 'archived' && !isTrashed(note)
}

export function isActive(note: NoteDoc): boolean {
  return !isTrashed(note) && note.stage !== 'archived'
}

export function noteTitle(note: NoteDoc): string {
  const title = note.title.trim()
  if (title) return title
  const firstLine = note.content
    .split('\n')
    .map((line) => line.trim())
    .find(Boolean)
  if (!firstLine) return 'Untitled'
  return firstLine.replace(/^#+\s*/, '').slice(0, 80)
}

export function noteExcerpt(note: NoteDoc, maxLength = 160): string {
  const text = note.content
    .replace(/[#>*_`~[\]()!-]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
  if (!text) return ''
  return text.length > maxLength ? `${text.slice(0, maxLength - 1)}…` : text
}

function millis(value: Timestamp | null): number {
  return value ? value.toMillis() : 0
}

function byUpdatedDesc(a: NoteDoc, b: NoteDoc): number {
  return millis(b.updatedAt) - millis(a.updatedAt)
}

function byCreatedDesc(a: NoteDoc, b: NoteDoc): number {
  return millis(b.createdAt) - millis(a.createdAt)
}

function byCreatedAsc(a: NoteDoc, b: NoteDoc): number {
  return millis(a.createdAt) - millis(b.createdAt)
}

function byDeletedDesc(a: NoteDoc, b: NoteDoc): number {
  return millis(b.deletedAt) - millis(a.deletedAt)
}

function byDailyDesc(a: NoteDoc, b: NoteDoc): number {
  const dateCompare = (b.dailyDate ?? '').localeCompare(a.dailyDate ?? '')
  return dateCompare !== 0 ? dateCompare : byCreatedDesc(a, b)
}

export function filterView(notes: NoteDoc[], view: NoteView): NoteDoc[] {
  const result = notes.filter((note) => {
    switch (view) {
      case 'inbox':
        return isInbox(note)
      case 'notes':
        return isActive(note)
      case 'ideas':
        return note.type === 'idea' && isActive(note)
      case 'daily':
        return note.type === 'daily_entry' && isActive(note)
      case 'starred':
        return note.isStarred && isActive(note)
      case 'archive':
        return isArchived(note)
      case 'trash':
        return isTrashed(note)
    }
  })

  switch (view) {
    case 'inbox':
      return result.sort(byCreatedDesc)
    case 'daily':
      return result.sort(byDailyDesc)
    case 'trash':
      return result.sort(byDeletedDesc)
    default:
      return result.sort(byUpdatedDesc)
  }
}

export function searchNotes(
  notes: NoteDoc[],
  tags: TagDoc[],
  query: string,
  filters: SearchFilters = {},
): NoteDoc[] {
  const normalized = query.trim().toLowerCase()
  const tagNames = new Map(tags.map((tag) => [tag.id, tag.name.toLowerCase()]))

  return notes
    .filter((note) => {
      if (isTrashed(note)) return false
      if (filters.archived ? note.stage !== 'archived' : note.stage === 'archived') {
        return false
      }
      if (filters.type && filters.type !== 'all' && note.type !== filters.type) {
        return false
      }
      if (filters.starred && !note.isStarred) return false
      if (filters.status && filters.status !== 'all') {
        if (filters.status === 'inbox') {
          if (note.stage !== 'inbox') return false
        } else if (note.status !== filters.status) {
          return false
        }
      }
      if (!normalized) return true
      if (note.title.toLowerCase().includes(normalized)) return true
      if (note.content.toLowerCase().includes(normalized)) return true
      return note.tags.some((tagId) => tagNames.get(tagId)?.includes(normalized))
    })
    .sort(byUpdatedDesc)
}

export function tagCounts(
  notes: NoteDoc[],
  tags: TagDoc[],
): Map<string, number> {
  const counts = new Map(tags.map((tag) => [tag.id, 0]))
  for (const note of notes) {
    if (!isActive(note)) continue
    for (const tagId of new Set(note.tags)) {
      if (counts.has(tagId)) {
        counts.set(tagId, (counts.get(tagId) ?? 0) + 1)
      }
    }
  }
  return counts
}

export function backlinks(notes: NoteDoc[], noteId: string): NoteDoc[] {
  return notes
    .filter(
      (note) =>
        !isTrashed(note) &&
        note.id !== noteId &&
        note.linkedNoteIds.includes(noteId),
    )
    .sort(byUpdatedDesc)
}

export function forwardLinks(notes: NoteDoc[], note: NoteDoc): NoteDoc[] {
  const byId = new Map(notes.map((item) => [item.id, item]))
  return note.linkedNoteIds
    .map((id) => byId.get(id))
    .filter((item): item is NoteDoc => item != null && !isTrashed(item))
}

export function resurfaceCandidates(
  notes: NoteDoc[],
  resurfaceDays: number,
  cooldownDays: number,
  now = Date.now(),
  limit = 3,
): NoteDoc[] {
  const threshold = now - resurfaceDays * DAY_MS
  const cooldown = now - cooldownDays * DAY_MS

  return notes
    .filter((note) => {
      if (!isInbox(note)) return false
      if (millis(note.createdAt) > threshold) return false
      if (note.resurfacedAt && millis(note.resurfacedAt) > cooldown) return false
      return true
    })
    .sort(byCreatedAsc)
    .slice(0, limit)
}

export function normalizeTagName(name: string): string {
  return name.trim().toLowerCase()
}

export function isValidTagName(name: string): boolean {
  const trimmed = name.trim()
  return (
    trimmed.length >= 1 &&
    trimmed.length <= 50 &&
    trimmed === name &&
    !trimmed.includes('/') &&
    trimmed !== '.' &&
    trimmed !== '..'
  )
}

export function tagIdForName(name: string): string {
  return normalizeTagName(name)
}

export type SyncState = 'synced' | 'saving' | 'offline' | 'pending'

export function deriveSyncState(
  online: boolean,
  pendingWrites: number,
): SyncState {
  if (online) return pendingWrites > 0 ? 'saving' : 'synced'
  return pendingWrites > 0 ? 'pending' : 'offline'
}

export function noteTypeLabel(type: NoteType): string {
  switch (type) {
    case 'note':
      return 'Note'
    case 'idea':
      return 'Idea'
    case 'link':
      return 'Link'
    case 'daily_entry':
      return 'Daily entry'
  }
}

export function statusLabel(status: IdeaStatus | null): string {
  if (!status) return 'None'
  return status.charAt(0).toUpperCase() + status.slice(1)
}
