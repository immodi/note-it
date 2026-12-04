import { useMemo, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { EmptyState } from '../components/EmptyState'
import { NoteListItem } from '../components/NoteListItem'
import { PageHeader } from '../components/PageHeader'
import { useNotes } from '../context/NotesContext'
import { filterView } from '../domain/notes'
import { tagColor } from '../lib/tagColor'

export function TagPage() {
  const { tagId = '' } = useParams()
  const navigate = useNavigate()
  const { notes, tags, tagsById, deleteTag } = useNotes()
  const tag = tagsById.get(decodeURIComponent(tagId))
  const [error, setError] = useState<string | null>(null)

  const visible = useMemo(() => {
    if (!tag) return []
    return filterView(notes, 'notes').filter((note) =>
      note.tags.includes(tag.id),
    )
  }, [notes, tag])

  if (!tag) {
    return (
      <div className="page">
        <PageHeader title="Tag not found" />
        <EmptyState icon="tag" title="This tag does not exist">
          <Link to="/tags">Back to tags</Link>
        </EmptyState>
      </div>
    )
  }

  async function remove() {
    setError(null)
    try {
      await deleteTag(tag!.id)
      navigate('/tags')
    } catch (deleteError) {
      setError(
        deleteError instanceof Error ? deleteError.message : 'Could not delete tag.',
      )
    }
  }

  return (
    <div className="page">
      <PageHeader
        eyebrow="Tag"
        title={tag.name}
        subtitle={`${visible.length} ${
          visible.length === 1 ? 'note' : 'notes'
        } with this tag`}
        actions={
          <div className="page-actions">
            <span
              className="tag-dot large"
              style={{ background: tagColor(tag.id, tag.color) }}
            />
            {visible.length === 0 && (
              <button
                className="btn btn-small btn-danger"
                onClick={() => void remove()}
              >
                Delete tag
              </button>
            )}
          </div>
        }
      />
      {error && <p className="form-error">{error}</p>}
      {visible.length === 0 ? (
        <EmptyState icon="tag" title="No notes use this tag">
          Assign it while editing a note, or delete the unused tag.
        </EmptyState>
      ) : (
        <div className="note-list">
          {visible.map((note) => (
            <NoteListItem key={note.id} note={note} tags={tags} />
          ))}
        </div>
      )}
    </div>
  )
}
