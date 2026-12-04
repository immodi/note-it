import type { Timestamp } from 'firebase/firestore'

export type NoteType = 'note' | 'idea' | 'link' | 'daily_entry'
export type NoteStage = 'inbox' | 'filed' | 'archived'
export type IdeaStatus = 'developing' | 'active' | 'archived'

export interface NoteDoc {
  id: string
  title: string
  content: string
  type: NoteType
  tags: string[]
  linkedNoteIds: string[]
  status: IdeaStatus | null
  url: string | null
  dailyDate: string | null
  stage: NoteStage
  isStarred: boolean
  deletedAt: Timestamp | null
  resurfacedAt: Timestamp | null
  createdAt: Timestamp
  updatedAt: Timestamp
}

export interface TagDoc {
  id: string
  name: string
  color: string | null
  createdAt: Timestamp
}

export interface Preferences {
  resurfaceDays: number
}

export type NoteView =
  | 'inbox'
  | 'notes'
  | 'ideas'
  | 'daily'
  | 'starred'
  | 'archive'
  | 'trash'

export interface NoteDraft {
  title?: string
  content?: string
  type?: NoteType
  tags?: string[]
  linkedNoteIds?: string[]
  status?: IdeaStatus | null
  url?: string | null
  dailyDate?: string | null
  stage?: NoteStage
  isStarred?: boolean
}

export interface SearchFilters {
  type?: NoteType | 'all'
  status?: IdeaStatus | 'inbox' | 'all'
  starred?: boolean
  archived?: boolean
}
