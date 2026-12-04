import { useNotes } from '../context/NotesContext'
import { filterView } from '../domain/notes'
import type { NoteView } from '../domain/types'
import { EmptyState } from '../components/EmptyState'
import { NoteListItem } from '../components/NoteListItem'
import { PageHeader } from '../components/PageHeader'
import { ResurfaceSection } from '../components/ResurfaceSection'

const copy: Record<
  NoteView,
  {
    eyebrow: string
    title: string
    subtitle: string
    emptyTitle: string
    emptyBody: string
  }
> = {
  inbox: {
    eyebrow: 'Capture',
    title: 'Inbox',
    subtitle: 'Fresh captures waiting for a home.',
    emptyTitle: 'The Inbox is clear',
    emptyBody: 'New thoughts land here. Capture one whenever it arrives.',
  },
  notes: {
    eyebrow: 'Library',
    title: 'Notes',
    subtitle: 'Everything you have written, filed and unfiled.',
    emptyTitle: 'No notes yet',
    emptyBody: 'Your first note is one capture away.',
  },
  ideas: {
    eyebrow: 'Incubator',
    title: 'Ideas',
    subtitle: 'Thoughts worth developing.',
    emptyTitle: 'No ideas yet',
    emptyBody: 'Capture an idea and give it room to grow.',
  },
  starred: {
    eyebrow: 'Kept close',
    title: 'Starred',
    subtitle: 'The notes you want close at hand.',
    emptyTitle: 'Nothing starred',
    emptyBody: 'Star a note to keep it within reach.',
  },
  archive: {
    eyebrow: 'Shelf',
    title: 'Archive',
    subtitle: 'Out of the way, but not gone.',
    emptyTitle: 'The archive is empty',
    emptyBody: 'Archive notes you are done with for now.',
  },
  trash: {
    eyebrow: 'Removed',
    title: 'Trash',
    subtitle: 'Restore a note or delete it for good.',
    emptyTitle: 'Trash is empty',
    emptyBody: 'Deleted notes rest here until you decide.',
  },
  daily: {
    eyebrow: 'Journal',
    title: 'Daily Log',
    subtitle: 'A chronological record.',
    emptyTitle: 'No daily entries',
    emptyBody: 'Start with today.',
  },
}

export function NoteListPage({ view }: { view: NoteView }) {
  const { notes, tags, loading } = useNotes()
  const visible = filterView(notes, view)
  const page = copy[view]

  return (
    <div className="page">
      <PageHeader
        eyebrow={page.eyebrow}
        title={page.title}
        subtitle={page.subtitle}
        actions={
          <span className="count-badge">
            {visible.length} {visible.length === 1 ? 'note' : 'notes'}
          </span>
        }
      />

      {view === 'inbox' && <ResurfaceSection />}

      {loading ? (
        <div className="skeleton-list" aria-label="Loading notes">
          <div className="skeleton-row" />
          <div className="skeleton-row" />
          <div className="skeleton-row" />
        </div>
      ) : visible.length === 0 ? (
        <EmptyState
          icon={
            view === 'trash'
              ? 'trash'
              : view === 'archive'
                ? 'archive'
                : view === 'starred'
                  ? 'star'
                  : view === 'ideas'
                    ? 'idea'
                    : 'inbox'
          }
          title={page.emptyTitle}
        >
          {page.emptyBody}
        </EmptyState>
      ) : (
        <div className="note-list">
          {visible.map((note) => (
            <NoteListItem
              key={note.id}
              note={note}
              tags={tags}
              showDeleted={view === 'trash'}
            />
          ))}
        </div>
      )}
    </div>
  )
}
