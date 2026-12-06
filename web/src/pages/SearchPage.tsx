import { useEffect, useMemo, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { EmptyState } from '../components/EmptyState'
import { NoteListItem } from '../components/NoteListItem'
import { PageHeader } from '../components/PageHeader'
import { useNotes } from '../context/NotesContext'
import { searchNotes } from '../domain/notes'

export function SearchPage() {
  const { notes, tags } = useNotes()
  const [params, setParams] = useSearchParams()
  const [query, setQuery] = useState(params.get('q') ?? '')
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
        starred,
        archived,
      }),
    [notes, tags, query, starred, archived],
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
