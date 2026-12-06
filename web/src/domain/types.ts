import type { Timestamp } from 'firebase/firestore'

export type NoteStage = 'filed' | 'archived'

export interface NoteDoc {
  id: string
  title: string
  content: string
  tags: string[]
  linkedNoteIds: string[]
  stage: NoteStage
  isStarred: boolean
  deletedAt: Timestamp | null
  createdAt: Timestamp
  updatedAt: Timestamp
}

export interface TagDoc {
  id: string
  name: string
  color: string | null
  createdAt: Timestamp
}

export type NoteView = 'notes' | 'starred' | 'archive' | 'trash'

export interface NoteDraft {
  title?: string
  content?: string
  tags?: string[]
  linkedNoteIds?: string[]
  stage?: NoteStage
  isStarred?: boolean
}

export interface SearchFilters {
  starred?: boolean
  archived?: boolean
}
