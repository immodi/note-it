import { Link } from 'react-router-dom'
import { formatDailyDate, formatTimestamp } from '../lib/dates'
import { noteExcerpt, noteTitle, noteTypeLabel } from '../domain/notes'
import type { NoteDoc, TagDoc } from '../domain/types'
import { Icon } from './Icon'

export function NoteListItem({
  note,
  tags,
  showDeleted = false,
}: {
  note: NoteDoc
  tags: TagDoc[]
  showDeleted?: boolean
}) {
  const noteTags = tags.filter((tag) => note.tags.includes(tag.id))
  const title = noteTitle(note)
  const excerpt = noteExcerpt(note)
  const dateLabel = showDeleted
    ? `Trashed ${formatTimestamp(note.deletedAt)}`
    : note.dailyDate
      ? formatDailyDate(note.dailyDate)
      : `Edited ${formatTimestamp(note.updatedAt)}`

  return (
    <Link to={`/note/${note.id}`} className={`note-item note-item-${note.type}`}>
      <div className="note-item-top">
        <span className={`type-dot type-dot-${note.type}`} aria-hidden="true" />
        <span className="type-label">{noteTypeLabel(note.type)}</span>
        {note.isStarred && (
          <span className="star-mark" title="Starred">
            <Icon name="star" size={15} />
          </span>
        )}
      </div>

      <h3>{title}</h3>
      {excerpt && excerpt !== title && (
        <p className="note-item-excerpt">{excerpt}</p>
      )}

      <div className="note-item-footer">
        <span className="note-date">{dateLabel}</span>
        {noteTags.length > 0 && (
          <div className="note-tags">
            {noteTags.slice(0, 3).map((tag) => (
              <span key={tag.id} className="tag-chip">
                {tag.name}
              </span>
            ))}
          </div>
        )}
      </div>
    </Link>
  )
}
