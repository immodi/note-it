import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { EmptyState } from '../components/EmptyState'
import { Icon } from '../components/Icon'
import { PageHeader } from '../components/PageHeader'
import { useNotes } from '../context/NotesContext'
import { tagCounts } from '../domain/notes'
import { tagColor } from '../lib/tagColor'

export function TagsPage() {
  const { tags, notes, createTag, deleteTag } = useNotes()
  const counts = tagCounts(notes, tags)
  const [name, setName] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function onSubmit(event: FormEvent) {
    event.preventDefault()
    if (!name.trim()) return
    setBusy(true)
    setError(null)
    try {
      await createTag(name)
      setName('')
    } catch (createError) {
      setError(
        createError instanceof Error ? createError.message : 'Could not create tag.',
      )
    } finally {
      setBusy(false)
    }
  }

  async function removeTag(id: string) {
    setError(null)
    try {
      await deleteTag(id)
    } catch (deleteError) {
      setError(
        deleteError instanceof Error ? deleteError.message : 'Could not delete tag.',
      )
    }
  }

  return (
    <div className="page">
      <PageHeader
        eyebrow="Index"
        title="Tags"
        subtitle="A flexible way to gather related notes."
        actions={
          <span className="count-badge">
            {tags.length} {tags.length === 1 ? 'tag' : 'tags'}
          </span>
        }
      />

      <form className="inline-form" onSubmit={onSubmit}>
        <input
          className="input"
          value={name}
          onChange={(event) => setName(event.target.value)}
          placeholder="New tag name"
          maxLength={50}
        />
        <button className="btn btn-primary" disabled={busy || !name.trim()}>
          <Icon name="plus" />
          Add tag
        </button>
      </form>
      {error && <p className="form-error">{error}</p>}

      {tags.length === 0 ? (
        <EmptyState icon="tag" title="No tags yet">
          Add a tag here, or create one while editing a note.
        </EmptyState>
      ) : (
        <div className="tag-grid">
          {tags
            .slice()
            .sort((a, b) => a.name.localeCompare(b.name))
            .map((tag) => {
              const count = counts.get(tag.id) ?? 0
              return (
                <article key={tag.id} className="tag-card">
                  <Link to={`/tags/${encodeURIComponent(tag.id)}`}>
                    <span
                      className="tag-dot"
                      style={{ background: tagColor(tag.id, tag.color) }}
                    />
                    <span className="tag-name">{tag.name}</span>
                    <span className="tag-count">
                      {count} {count === 1 ? 'note' : 'notes'}
                    </span>
                  </Link>
                  {count === 0 && (
                    <button
                      className="icon-button small"
                      onClick={() => void removeTag(tag.id)}
                      title="Delete unused tag"
                      aria-label={`Delete ${tag.name}`}
                    >
                      <Icon name="trash" size={15} />
                    </button>
                  )}
                </article>
              )
            })}
        </div>
      )}
    </div>
  )
}
