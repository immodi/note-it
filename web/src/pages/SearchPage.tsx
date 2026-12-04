import { useEffect, useMemo, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { EmptyState } from '../components/EmptyState'
import { NoteListItem } from '../components/NoteListItem'
import { PageHeader } from '../components/PageHeader'
import { useNotes } from '../context/NotesContext'
import { searchNotes } from '../domain/notes'
import type { IdeaStatus, NoteType } from '../domain/types'

export function SearchPage() {
  const { notes, tags } = useNotes()
  const [params, setParams] = useSearchParams()
  const [query, setQuery] = useState(params.get('q') ?? '')
  const [type, setType] = useState<NoteType | 'all'>('all')
  const [status, setStatus] = useState<IdeaStatus | 'inbox' | 'all'>('all')
  const [starred, setStarred] = useState(false)
  const [archived, setArchived] = useState(false)
  const inputRef = useRef<HTMLInputElement>(null)

  useEffect(() => {
    inputRef.current?.focus()
  }, [])

  useEffect(() => {
    const timer = window.setTimeout(() => {
      const next = new URLSearchParams(params)
      if (query.trim()) next.set('q', query)
      else next.delete('q')
      setParams(next, { replace: true })
    }, 250)
    return () => window.clearTimeout(timer)
  }, [params, query, setParams])

  const results = useMemo(
    () =>
      searchNotes(notes, tags, query, {
        type,
        status,
        starred,
        archived,
      }),
    [notes, tags, query, type, status, starred, archived],
  )

  return (
    <div className="page">
      <PageHeader
        eyebrow="Find"
        title="Search"
        subtitle="Find a note by title, content, or tag."
      />

      <div className="search-panel">
        <input
          ref={inputRef}
          className="input search-input"
          value={query}
          onChange={(event) => setQuery(event.target.value)}
          placeholder="Search everything…"
          type="search"
        />
        <div className="filter-row">
          <label className="filter">
            <span>Type</span>
            <select
              className="select"
              value={type}
              onChange={(event) =>
                setType(event.target.value as NoteType | 'all')
              }
            >
              <option value="all">All types</option>
              <option value="note">Notes</option>
              <option value="idea">Ideas</option>
              <option value="link">Links</option>
              <option value="daily_entry">Daily entries</option>
            </select>
          </label>
          <label className="filter">
            <span>Status</span>
            <select
              className="select"
              value={status}
              onChange={(event) =>
                setStatus(
                  event.target.value as IdeaStatus | 'inbox' | 'all',
                )
              }
            >
              <option value="all">Any status</option>
              <option value="inbox">Inbox</option>
              <option value="developing">Developing</option>
              <option value="active">Active</option>
              <option value="archived">Archived status</option>
            </select>
          </label>
          <label className="check">
            <input
              type="checkbox"
              checked={starred}
              onChange={(event) => setStarred(event.target.checked)}
            />
            Starred only
          </label>
          <label className="check">
            <input
              type="checkbox"
              checked={archived}
              onChange={(event) => setArchived(event.target.checked)}
            />
            Include archived
          </label>
        </div>
        <p className="muted small">
          Trash is always excluded. Search runs on content already available on
          this device.
        </p>
      </div>

      <div className="result-summary">
        {results.length} {results.length === 1 ? 'result' : 'results'}
      </div>

      {results.length === 0 ? (
        <EmptyState icon="search" title="No matches">
          Try a different word, or widen the filters.
        </EmptyState>
      ) : (
        <div className="note-list">
          {results.map((note) => (
            <NoteListItem key={note.id} note={note} tags={tags} />
          ))}
        </div>
      )}
    </div>
  )
}
