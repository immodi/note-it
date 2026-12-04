import { Link } from 'react-router-dom'
import { formatDailyDate, formatTimestamp } from '../lib/dates'
import {
  noteExcerpt,
  noteTitle,
  noteTypeLabel,
} from '../domain/notes'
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

  return (
    <Link to={`/note/${note.id}`} className="note-item">
      <div className="note-item-main">
        <div className="note-item-title-row">
          <h3>{title}</h3>
          {note.isStarred && (
            <span className="star-mark" title="Starred">
              <Icon name="star" size={15} />
            </span>
          )}
        </div>
        {excerpt && <p className="note-item-excerpt">{excerpt}</p>}
        <div className="note-item-meta">
          <span className={`type-pill type-${note.type}`}>
            {noteTypeLabel(note.type)}
          </span>
          {note.dailyDate && <span>{formatDailyDate(note.dailyDate)}</span>}
          <span>
            {showDeleted
              ? `Trashed ${formatTimestamp(note.deletedAt)}`
              : `Edited ${formatTimestamp(note.updatedAt)}`}
          </span>
          {noteTags.map((tag) => (
            <span key={tag.id} className="tag-chip">
              {tag.name}
            </span>
          ))}
        </div>
      </div>
    </Link>
  )
}
