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
  NoteDoc,
  NoteDraft,
  NoteStage,
  TagDoc,
} from '../domain/types'
import { db } from '../lib/firebase'
import { useAuth } from './AuthContext'

interface NotesContextValue {
  notes: NoteDoc[]
  tags: TagDoc[]
  notesById: Map<string, NoteDoc>
  tagsById: Map<string, TagDoc>
  loading: boolean
  error: string | null
  pendingWrites: number
  createNote: (draft?: NoteDraft) => Promise<string>
  updateNote: (id: string, patch: NoteDraft) => Promise<void>
  setStage: (id: string, stage: NoteStage) => Promise<void>
  toggleStar: (id: string, value: boolean) => Promise<void>
  trashNote: (id: string) => Promise<void>
  restoreNote: (id: string) => Promise<void>
  deleteNotePermanently: (id: string) => Promise<void>
  createTag: (name: string, color?: string | null) => Promise<string>
  deleteTag: (id: string) => Promise<void>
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
    tags: Array.isArray(data.tags) ? data.tags.filter((tag): tag is string => typeof tag === 'string') : [],
    linkedNoteIds: Array.isArray(data.linkedNoteIds)
      ? data.linkedNoteIds.filter((link): link is string => typeof link === 'string')
      : [],
    stage: data.stage === 'archived' ? 'archived' : 'filed',
    isStarred: data.isStarred === true,
    deletedAt: asTimestampOrNull(data.deletedAt),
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

    return () => {
      unsubscribeNotes()
      unsubscribeTags()
    }
  }, [user])

  const createNote = useCallback(
    async (draft: NoteDraft = {}) => {
      if (!user) throw new Error('You must be signed in.')
      const id = crypto.randomUUID()
      await setDoc(doc(db, 'users', user.uid, 'notes', id), {
        title: draft.title ?? '',
        content: draft.content ?? '',
        tags: draft.tags ?? [],
        linkedNoteIds: draft.linkedNoteIds ?? [],
        stage: draft.stage ?? 'filed',
        isStarred: draft.isStarred ?? false,
        deletedAt: null,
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
      const next: Record<string, unknown> = { ...patch }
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
      notesById,
      tagsById,
      loading,
      error,
      pendingWrites,
      createNote,
      updateNote,
      setStage,
      toggleStar,
      trashNote,
      restoreNote,
      deleteNotePermanently,
      createTag,
      deleteTag,
    }),
    [
      notes,
      tags,
      notesById,
      tagsById,
      loading,
      error,
      pendingWrites,
      createNote,
      updateNote,
      setStage,
      toggleStar,
      trashNote,
      restoreNote,
      deleteNotePermanently,
      createTag,
      deleteTag,
    ],
  )

  return <NotesContext.Provider value={value}>{children}</NotesContext.Provider>
}

export function useNotes(): NotesContextValue {
  const value = useContext(NotesContext)
  if (!value) throw new Error('useNotes must be used inside NotesProvider')
  return value
}
