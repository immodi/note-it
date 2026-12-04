import { useMemo } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { EmptyState } from '../components/EmptyState'
import { Icon } from '../components/Icon'
import { NoteListItem } from '../components/NoteListItem'
import { PageHeader } from '../components/PageHeader'
import { useNotes } from '../context/NotesContext'
import { filterView } from '../domain/notes'
import {
  addDays,
  formatDailyDate,
  localDateString,
  relativeDay,
} from '../lib/dates'

export function DailyLogPage() {
  const { date } = useParams()
  const navigate = useNavigate()
  const { notes, tags, createNote, loading } = useNotes()
  const selected = date && /^\d{4}-\d{2}-\d{2}$/.test(date)
    ? date
    : localDateString()

  const entries = useMemo(
    () =>
      filterView(notes, 'daily').filter(
        (note) => note.dailyDate === selected,
      ),
    [notes, selected],
  )

  const grouped = useMemo(() => {
    const groups = new Map<string, number>()
    for (const note of filterView(notes, 'daily')) {
      if (!note.dailyDate) continue
      groups.set(note.dailyDate, (groups.get(note.dailyDate) ?? 0) + 1)
    }
    return [...groups.entries()]
      .sort((a, b) => b[0].localeCompare(a[0]))
      .slice(0, 21)
  }, [notes])

  async function newEntry() {
    const id = await createNote({
      type: 'daily_entry',
      dailyDate: selected,
      stage: 'filed',
      content: '',
    })
    navigate(`/note/${id}`)
  }

  return (
    <div className="page">
      <PageHeader
        eyebrow="Journal"
        title="Daily Log"
        subtitle="A chronological record of days and thoughts."
        actions={
          <button className="btn btn-primary" onClick={() => void newEntry()}>
            <Icon name="plus" />
            New entry
          </button>
        }
      />

      <div className="day-layout">
        <section className="day-main">
          <div className="day-nav">
            <button
              className="icon-button"
              onClick={() => navigate(`/daily/${addDays(selected, -1)}`)}
              aria-label="Previous day"
            >
              <Icon name="back" />
            </button>
            <div>
              <p className="eyebrow">{relativeDay(selected)}</p>
              <h2>{formatDailyDate(selected)}</h2>
            </div>
            <button
              className="icon-button"
              onClick={() => navigate(`/daily/${addDays(selected, 1)}`)}
              aria-label="Next day"
            >
              <Icon name="back" className="flip" />
            </button>
            <input
              className="input date-jump"
              type="date"
              value={selected}
              onChange={(event) =>
                navigate(`/daily/${event.target.value || localDateString()}`)
              }
              aria-label="Jump to date"
            />
            {selected !== localDateString() && (
              <button
                className="btn btn-small btn-outline"
                onClick={() => navigate(`/daily/${localDateString()}`)}
              >
                Today
              </button>
            )}
          </div>

          {loading ? (
            <div className="skeleton-list">
              <div className="skeleton-row" />
              <div className="skeleton-row" />
            </div>
          ) : entries.length === 0 ? (
            <EmptyState
              icon="calendar"
              title="Nothing recorded for this day"
              action={
                <button
                  className="btn btn-outline"
                  onClick={() => void newEntry()}
                >
                  Write an entry
                </button>
              }
            >
              Entries are ordinary notes with a date attached.
            </EmptyState>
          ) : (
            <div className="note-list">
              {entries.map((note) => (
                <NoteListItem key={note.id} note={note} tags={tags} />
              ))}
            </div>
          )}
        </section>

        <aside className="day-aside">
          <h3>Recent days</h3>
          {grouped.length === 0 ? (
            <p className="muted">No daily entries yet.</p>
          ) : (
            <div className="day-list">
              {grouped.map(([value, count]) => (
                <Link
                  key={value}
                  to={`/daily/${value}`}
                  className={`day-link ${value === selected ? 'active' : ''}`}
                >
                  <span>{relativeDay(value)}</span>
                  <span className="day-count">{count}</span>
                </Link>
              ))}
            </div>
          )}
        </aside>
      </div>
    </div>
  )
}
