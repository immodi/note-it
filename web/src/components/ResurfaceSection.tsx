import { Link } from 'react-router-dom'
import { useNotes } from '../context/NotesContext'
import {
  noteExcerpt,
  noteTitle,
  resurfaceCandidates,
} from '../domain/notes'
import { formatTimestamp } from '../lib/dates'
import { Icon } from './Icon'

export function ResurfaceSection() {
  const {
    notes,
    preferences,
    markResurfaced,
    toggleStar,
  } = useNotes()
  const candidates = resurfaceCandidates(
    notes,
    preferences.resurfaceDays,
    7,
  )

  if (candidates.length === 0) return null

  return (
    <section className="resurface">
      <div className="section-heading">
        <div>
          <p className="eyebrow">Resurfacing</p>
          <h2>Still worth a look</h2>
        </div>
        <span className="muted">
          Inbox items older than {preferences.resurfaceDays} days
        </span>
      </div>
      <div className="resurface-grid">
        {candidates.map((note) => (
          <article key={note.id} className="resurface-card">
            <p className="resurface-date">
              Captured {formatTimestamp(note.createdAt)}
            </p>
            <h3>
              <Link
                to={`/note/${note.id}`}
                onClick={() => void markResurfaced(note.id)}
              >
                {noteTitle(note)}
              </Link>
            </h3>
            <p className="resurface-excerpt">
              {noteExcerpt(note, 120) || 'No content yet.'}
            </p>
            <div className="resurface-actions">
              <Link
                to={`/note/${note.id}`}
                className="btn btn-small btn-outline"
                onClick={() => void markResurfaced(note.id)}
              >
                Open
              </Link>
              <button
                className="btn btn-small btn-ghost"
                onClick={() => {
                  void toggleStar(note.id, true)
                  void markResurfaced(note.id)
                }}
              >
                <Icon name="star" size={14} /> Star
              </button>
              <button
                className="btn btn-small btn-ghost"
                onClick={() => void markResurfaced(note.id)}
              >
                Dismiss
              </button>
            </div>
          </article>
        ))}
      </div>
    </section>
  )
}
