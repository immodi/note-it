import {
  Timestamp,
  collection,
  deleteDoc,
  doc,
  onSnapshot,
  serverTimestamp,
  setDoc,
  updateDoc,
  writeBatch,
  type DocumentData,
} from 'firebase/firestore'
import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from 'react'
import {
  isValidTagName,
  tagIdForName,
} from '../domain/notes'
import type {
  IdeaStatus,
  NoteDoc,
  NoteDraft,
  NoteStage,
  NoteType,
  Preferences,
  TagDoc,
} from '../domain/types'
import { localDateString } from '../lib/dates'
import { db } from '../lib/firebase'
import { useAuth } from './AuthContext'

const DEFAULT_PREFERENCES: Preferences = { resurfaceDays: 14 }

interface NotesContextValue {
  notes: NoteDoc[]
  tags: TagDoc[]
  preferences: Preferences
  notesById: Map<string, NoteDoc>
  tagsById: Map<string, TagDoc>
  loading: boolean
  error: string | null
  pendingWrites: number
  createNote: (draft?: NoteDraft) => Promise<string>
  updateNote: (id: string, patch: NoteDraft) => Promise<void>
  setStage: (id: string, stage: NoteStage) => Promise<void>
  setStatus: (id: string, status: IdeaStatus | null) => Promise<void>
  toggleStar: (id: string, value: boolean) => Promise<void>
  trashNote: (id: string) => Promise<void>
  restoreNote: (id: string) => Promise<void>
  deleteNotePermanently: (id: string) => Promise<void>
  markResurfaced: (id: string) => Promise<void>
  createTag: (name: string, color?: string | null) => Promise<string>
  deleteTag: (id: string) => Promise<void>
  updatePreferences: (preferences: Partial<Preferences>) => Promise<void>
}

const NotesContext = createContext<NotesContextValue | null>(null)

function asTimestamp(value: unknown, fallback?: Timestamp): Timestamp {
  return (value as Timestamp | undefined) ?? fallback ?? Timestamp.now()
}

function asTimestampOrNull(value: unknown): Timestamp | null {
  return (value as Timestamp | null | undefined) ?? null
}

function toNote(id: string, data: DocumentData, previous?: NoteDoc): NoteDoc {
  return {
    id,
    title: typeof data.title === 'string' ? data.title : '',
    content: typeof data.content === 'string' ? data.content : '',
    type: (data.type as NoteType | undefined) ?? 'note',
    tags: Array.isArray(data.tags) ? data.tags.filter((tag): tag is string => typeof tag === 'string') : [],
    linkedNoteIds: Array.isArray(data.linkedNoteIds)
      ? data.linkedNoteIds.filter((link): link is string => typeof link === 'string')
      : [],
    status: (data.status as IdeaStatus | null | undefined) ?? null,
    url: typeof data.url === 'string' ? data.url : null,
    dailyDate: typeof data.dailyDate === 'string' ? data.dailyDate : null,
    stage: (data.stage as NoteStage | undefined) ?? 'filed',
    isStarred: data.isStarred === true,
    deletedAt: asTimestampOrNull(data.deletedAt),
    resurfacedAt: asTimestampOrNull(data.resurfacedAt),
    createdAt: asTimestamp(data.createdAt, previous?.createdAt),
    updatedAt: asTimestamp(data.updatedAt, previous?.updatedAt),
  }
}

function toTag(id: string, data: DocumentData, previous?: TagDoc): TagDoc {
  return {
    id,
    name: typeof data.name === 'string' ? data.name : id,
    color: typeof data.color === 'string' ? data.color : null,
    createdAt: asTimestamp(data.createdAt, previous?.createdAt),
  }
}

export function NotesProvider({ children }: { children: ReactNode }) {
  const { user } = useAuth()
  const [notes, setNotes] = useState<NoteDoc[]>([])
  const [tags, setTags] = useState<TagDoc[]>([])
  const [preferences, setPreferences] = useState<Preferences>(DEFAULT_PREFERENCES)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const pendingSources = useRef(new Set<string>())
  const [pendingWrites, setPendingWrites] = useState(0)
  const notesRef = useRef<NoteDoc[]>([])
  const tagsRef = useRef<TagDoc[]>([])

  useEffect(() => {
    notesRef.current = notes
  }, [notes])

  useEffect(() => {
    tagsRef.current = tags
  }, [tags])

  useEffect(() => {
    if (!user) {
      setNotes([])
      setTags([])
      setPreferences(DEFAULT_PREFERENCES)
      setLoading(false)
      setError(null)
      pendingSources.current.clear()
      setPendingWrites(0)
      return
    }

    setLoading(true)
    setError(null)
    pendingSources.current.clear()
    setPendingWrites(0)

    const updatePending = (source: string, pending: boolean) => {
      if (pending) pendingSources.current.add(source)
      else pendingSources.current.delete(source)
      setPendingWrites(pendingSources.current.size)
    }

    const notesQuery = collection(db, 'users', user.uid, 'notes')
    const unsubscribeNotes = onSnapshot(
      notesQuery,
      { includeMetadataChanges: true },
      (snapshot) => {
        setNotes(
          snapshot.docs.map((snap) =>
            toNote(
              snap.id,
              snap.data({ serverTimestamps: 'estimate' }),
              notesRef.current.find((note) => note.id === snap.id),
            ),
          ),
        )
        updatePending('notes', snapshot.metadata.hasPendingWrites)
        setLoading(false)
      },
      (snapshotError) => {
        setError(snapshotError.message)
        setLoading(false)
      },
    )

    const tagsQuery = collection(db, 'users', user.uid, 'tags')
    const unsubscribeTags = onSnapshot(
      tagsQuery,
      { includeMetadataChanges: true },
      (snapshot) => {
        setTags(
          snapshot.docs.map((snap) =>
            toTag(
              snap.id,
              snap.data({ serverTimestamps: 'estimate' }),
              tagsRef.current.find((tag) => tag.id === snap.id),
            ),
          ),
        )
        updatePending('tags', snapshot.metadata.hasPendingWrites)
      },
      (snapshotError) => setError(snapshotError.message),
    )

    const preferencesRef = doc(db, 'users', user.uid, 'settings', 'preferences')
    const unsubscribePreferences = onSnapshot(
      preferencesRef,
      { includeMetadataChanges: true },
      (snapshot) => {
        if (snapshot.exists()) {
          const data = snapshot.data({ serverTimestamps: 'estimate' })
          const days = Number(data.resurfaceDays)
          setPreferences({
            resurfaceDays:
              Number.isFinite(days) && days >= 1 ? Math.round(days) : DEFAULT_PREFERENCES.resurfaceDays,
          })
        } else {
          setPreferences(DEFAULT_PREFERENCES)
        }
        updatePending('preferences', snapshot.metadata.hasPendingWrites)
      },
      (snapshotError) => setError(snapshotError.message),
    )

    return () => {
      unsubscribeNotes()
      unsubscribeTags()
      unsubscribePreferences()
    }
  }, [user])

  const createNote = useCallback(
    async (draft: NoteDraft = {}) => {
      if (!user) throw new Error('You must be signed in.')
      const id = crypto.randomUUID()
      const type = draft.type ?? 'note'
      const dailyDate =
        type === 'daily_entry'
          ? (draft.dailyDate ?? localDateString())
          : (draft.dailyDate ?? null)
      const stage = draft.stage ?? 'inbox'
      await setDoc(doc(db, 'users', user.uid, 'notes', id), {
        title: draft.title ?? '',
        content: draft.content ?? '',
        type,
        tags: draft.tags ?? [],
        linkedNoteIds: draft.linkedNoteIds ?? [],
        status: draft.status ?? null,
        url: draft.url ?? null,
        dailyDate,
        stage,
        isStarred: draft.isStarred ?? false,
        deletedAt: null,
        resurfacedAt: null,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
      return id
    },
    [user],
  )

  const updateNote = useCallback(
    async (id: string, patch: NoteDraft) => {
      if (!user) throw new Error('You must be signed in.')
      const current = notesRef.current.find((note) => note.id === id)
      const next: Record<string, unknown> = { ...patch }
      if (next.type === 'daily_entry' && !next.dailyDate) {
        next.dailyDate = current?.dailyDate ?? localDateString()
      }
      next.updatedAt = serverTimestamp()
      await updateDoc(doc(db, 'users', user.uid, 'notes', id), next)
    },
    [user],
  )

  const setStage = useCallback(
    async (id: string, stage: NoteStage) => {
      await updateNote(id, { stage })
    },
    [updateNote],
  )

  const setStatus = useCallback(
    async (id: string, status: IdeaStatus | null) => {
      await updateNote(id, { status })
    },
    [updateNote],
  )

  const toggleStar = useCallback(
    async (id: string, value: boolean) => {
      await updateNote(id, { isStarred: value })
    },
    [updateNote],
  )

  const trashNote = useCallback(
    async (id: string) => {
      if (!user) throw new Error('You must be signed in.')
      await updateDoc(doc(db, 'users', user.uid, 'notes', id), {
        deletedAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    },
    [user],
  )

  const restoreNote = useCallback(
    async (id: string) => {
      if (!user) throw new Error('You must be signed in.')
      await updateDoc(doc(db, 'users', user.uid, 'notes', id), {
        deletedAt: null,
        updatedAt: serverTimestamp(),
      })
    },
    [user],
  )

  const deleteNotePermanently = useCallback(
    async (id: string) => {
      if (!user) throw new Error('You must be signed in.')
      const batch = writeBatch(db)
      for (const note of notesRef.current) {
        if (note.id === id || !note.linkedNoteIds.includes(id)) continue
        batch.update(doc(db, 'users', user.uid, 'notes', note.id), {
          linkedNoteIds: note.linkedNoteIds.filter((link) => link !== id),
          updatedAt: serverTimestamp(),
        })
      }
      batch.delete(doc(db, 'users', user.uid, 'notes', id))
      await batch.commit()
    },
    [user],
  )

  const markResurfaced = useCallback(
    async (id: string) => {
      if (!user) throw new Error('You must be signed in.')
      await updateDoc(doc(db, 'users', user.uid, 'notes', id), {
        resurfacedAt: serverTimestamp(),
      })
    },
    [user],
  )

  const createTag = useCallback(
    async (name: string, color: string | null = null) => {
      if (!user) throw new Error('You must be signed in.')
      if (!isValidTagName(name)) {
        throw new Error(
          'Tag names must be 1–50 characters, have no leading or trailing spaces, and may not contain “/”.',
        )
      }
      const id = tagIdForName(name)
      const existing = tagsRef.current.find((tag) => tag.id === id)
      if (existing) return existing.id
      await setDoc(doc(db, 'users', user.uid, 'tags', id), {
        name,
        color,
        createdAt: serverTimestamp(),
      })
      return id
    },
    [user],
  )

  const deleteTag = useCallback(
    async (id: string) => {
      if (!user) throw new Error('You must be signed in.')
      const inUse = notesRef.current.some(
        (note) => note.deletedAt == null && note.tags.includes(id),
      )
      if (inUse) {
        throw new Error('Only unused tags can be deleted.')
      }
      await deleteDoc(doc(db, 'users', user.uid, 'tags', id))
    },
    [user],
  )

  const updatePreferences = useCallback(
    async (patch: Partial<Preferences>) => {
      if (!user) throw new Error('You must be signed in.')
      await setDoc(doc(db, 'users', user.uid, 'settings', 'preferences'), {
        resurfaceDays: patch.resurfaceDays ?? preferences.resurfaceDays,
        updatedAt: serverTimestamp(),
      })
    },
    [preferences.resurfaceDays, user],
  )

  const notesById = useMemo(
    () => new Map(notes.map((note) => [note.id, note])),
    [notes],
  )

  const tagsById = useMemo(
    () => new Map(tags.map((tag) => [tag.id, tag])),
    [tags],
  )

  const value = useMemo(
    () => ({
      notes,
      tags,
      preferences,
      notesById,
      tagsById,
      loading,
      error,
      pendingWrites,
      createNote,
      updateNote,
      setStage,
      setStatus,
      toggleStar,
      trashNote,
      restoreNote,
      deleteNotePermanently,
      markResurfaced,
      createTag,
      deleteTag,
      updatePreferences,
    }),
    [
      notes,
      tags,
      preferences,
      notesById,
      tagsById,
      loading,
      error,
      pendingWrites,
      createNote,
      updateNote,
      setStage,
      setStatus,
      toggleStar,
      trashNote,
      restoreNote,
      deleteNotePermanently,
      markResurfaced,
      createTag,
      deleteTag,
      updatePreferences,
    ],
  )

  return <NotesContext.Provider value={value}>{children}</NotesContext.Provider>
}

export function useNotes(): NotesContextValue {
  const value = useContext(NotesContext)
  if (!value) throw new Error('useNotes must be used inside NotesProvider')
  return value
}
