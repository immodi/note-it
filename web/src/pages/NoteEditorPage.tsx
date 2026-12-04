import { useEffect, useMemo, useRef, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { EmptyState } from '../components/EmptyState'
import { Icon } from '../components/Icon'
import { Markdown } from '../components/Markdown'
import { useNotes } from '../context/NotesContext'
import {
  backlinks,
  forwardLinks,
  isArchived,
  isInbox,
  isTrashed,
  noteTitle,
  tagIdForName,
} from '../domain/notes'
import type { IdeaStatus, NoteType } from '../domain/types'
import {
  formatDailyDate,
  formatTimestamp,
  localDateString,
} from '../lib/dates'
import { tagColor } from '../lib/tagColor'

type SaveState = 'idle' | 'pending' | 'saving' | 'saved' | 'error'

function saveLabel(state: SaveState): string {
  switch (state) {
    case 'pending':
      return 'Unsaved changes'
    case 'saving':
      return 'Saving…'
    case 'saved':
      return 'Saved'
    case 'error':
      return 'Could not save'
    default:
      return 'Auto-saves'
  }
}

export function NoteEditorPage() {
  const { id = '' } = useParams()
  const navigate = useNavigate()
  const {
    notes,
    tags,
    notesById,
    tagsById,
    updateNote,
    setStage,
    toggleStar,
    trashNote,
    restoreNote,
    deleteNotePermanently,
    markResurfaced,
    createTag,
  } = useNotes()
  const note = notesById.get(id)

  const [title, setTitle] = useState('')
  const [content, setContent] = useState('')
  const [type, setType] = useState<NoteType>('note')
  const [status, setStatus] = useState<IdeaStatus | null>(null)
  const [tagIds, setTagIds] = useState<string[]>([])
  const [linkedIds, setLinkedIds] = useState<string[]>([])
  const [url, setUrl] = useState('')
  const [dailyDate, setDailyDate] = useState('')
  const [tagInput, setTagInput] = useState('')
  const [preview, setPreview] = useState(false)
  const [saveState, setSaveState] = useState<SaveState>('idle')
  const [error, setError] = useState<string | null>(null)
  const hydratedId = useRef<string | null>(null)
  const savedSnapshot = useRef('')

  const trashed = note ? isTrashed(note) : false
  const archived = note ? isArchived(note) : false
  const inbox = note ? isInbox(note) : false

  useEffect(() => {
    if (!note) return
    if (hydratedId.current === note.id) return
    hydratedId.current = note.id
    setTitle(note.title)
    setContent(note.content)
    setType(note.type)
    setStatus(note.status)
    setTagIds(note.tags)
    setLinkedIds(note.linkedNoteIds)
    setUrl(note.url ?? '')
    const nextDailyDate =
      note.dailyDate ?? (note.type === 'daily_entry' ? localDateString() : '')
    setDailyDate(nextDailyDate)
    setPreview(false)
    setSaveState('idle')
    setError(null)
    savedSnapshot.current = JSON.stringify({
      title: note.title,
      content: note.content,
      type: note.type,
      status: note.status,
      tags: note.tags,
      linkedNoteIds: note.linkedNoteIds,
      url: note.url ?? '',
      dailyDate: nextDailyDate,
    })
  }, [note])

  const noteId = note?.id
  const noteStage = note?.stage

  useEffect(() => {
    if (!noteId || trashed) return
    if (noteStage === 'inbox') {
      void markResurfaced(noteId)
    }
  }, [markResurfaced, noteId, noteStage, trashed])

  useEffect(() => {
    if (!note || trashed) return
    const snapshot = JSON.stringify({
      title,
      content,
      type,
      status,
      tags: tagIds,
      linkedNoteIds: linkedIds,
      url,
      dailyDate,
    })
    if (snapshot === savedSnapshot.current) return

    setSaveState('pending')
    const timer = window.setTimeout(async () => {
      setSaveState('saving')
      try {
        await updateNote(note.id, {
          title,
          content,
          type,
          status,
          tags: tagIds,
          linkedNoteIds: linkedIds,
          url: url.trim() || null,
          dailyDate: dailyDate || null,
        })
        savedSnapshot.current = snapshot
        setSaveState('saved')
      } catch (saveError) {
        setSaveState('error')
        setError(
          saveError instanceof Error ? saveError.message : 'Could not save.',
        )
      }
    }, 700)

    return () => window.clearTimeout(timer)
  }, [
    content,
    dailyDate,
    linkedIds,
    note,
    status,
    tagIds,
    title,
    trashed,
    type,
    updateNote,
    url,
  ])

  const backlinkNotes = useMemo(
    () => (note ? backlinks(notes, note.id) : []),
    [note, notes],
  )
  const linkedNotes = useMemo(
    () => (note ? forwardLinks(notes, note) : []),
    [note, notes],
  )
  const availableLinks = useMemo(
    () =>
      notes
        .filter(
          (item) =>
            item.id !== note?.id &&
            !isTrashed(item) &&
            !linkedIds.includes(item.id),
        )
        .sort((a, b) => noteTitle(a).localeCompare(noteTitle(b))),
    [linkedIds, note?.id, notes],
  )

  if (!note) {
    return (
      <div className="page">
        <EmptyState icon="notes" title="Note not found">
          It may have been permanently deleted. <Link to="/notes">Back to notes</Link>
        </EmptyState>
      </div>
    )
  }

  const currentNote = note

  async function addTag() {
    const name = tagInput.trim()
    if (!name) return
    setError(null)
    try {
      const existing = tags.find((tag) => tag.id === tagIdForName(name))
      const tagId = existing?.id ?? (await createTag(name))
      if (!tagIds.includes(tagId)) setTagIds([...tagIds, tagId])
      setTagInput('')
    } catch (tagError) {
      setError(tagError instanceof Error ? tagError.message : 'Could not add tag.')
    }
  }

  function addLink(linkId: string) {
    if (!linkId || linkId === currentNote.id || linkedIds.includes(linkId)) {
      return
    }
    setLinkedIds([...linkedIds, linkId])
  }

  async function moveToTrash() {
    await trashNote(currentNote.id)
    navigate('/trash')
  }

  async function restore() {
    await restoreNote(currentNote.id)
  }

  async function removeForever() {
    if (
      !window.confirm(
        'Permanently delete this note? This cannot be undone.',
      )
    ) {
      return
    }
    await deleteNotePermanently(currentNote.id)
    navigate('/trash')
  }

  async function toggleArchive() {
    await setStage(currentNote.id, archived ? 'filed' : 'archived')
  }

  async function fileNote() {
    await setStage(currentNote.id, 'filed')
  }

  return (
    <div className="editor-page">
      <div className="editor-topbar">
        <button
          className="btn btn-ghost"
          onClick={() => navigate(-1)}
        >
          <Icon name="back" />
          Back
        </button>
        <span className={`save-state save-${saveState}`}>
          {saveLabel(saveState)}
        </span>
        <div className="editor-actions">
          <button
            className={`icon-button ${note.isStarred ? 'is-starred' : ''}`}
            onClick={() => void toggleStar(note.id, !note.isStarred)}
            title={note.isStarred ? 'Unstar' : 'Star'}
            aria-label={note.isStarred ? 'Unstar' : 'Star'}
            disabled={trashed}
          >
            <Icon name="star" />
          </button>
          {!trashed && (
            <>
              {inbox && (
                <button
                  className="btn btn-small btn-outline"
                  onClick={() => void fileNote()}
                >
                  File
                </button>
              )}
              <button
                className="btn btn-small btn-outline"
                onClick={() => void toggleArchive()}
              >
                <Icon name={archived ? 'restore' : 'archive'} size={15} />
                {archived ? 'Unarchive' : 'Archive'}
              </button>
              <button
                className="btn btn-small btn-danger"
                onClick={() => void moveToTrash()}
              >
                <Icon name="trash" size={15} />
                Trash
              </button>
            </>
          )}
          {trashed && (
            <>
              <button className="btn btn-small btn-primary" onClick={() => void restore()}>
                <Icon name="restore" size={15} />
                Restore
              </button>
              <button
                className="btn btn-small btn-danger"
                onClick={() => void removeForever()}
              >
                Delete forever
              </button>
            </>
          )}
        </div>
      </div>

      {trashed && (
        <div className="banner banner-warn">
          This note is in Trash. Restore it to edit, or delete it permanently.
        </div>
      )}
      {error && <div className="banner banner-error">{error}</div>}

      <div className="editor-grid">
        <article className="editor-main editor-sheet">
          <input
            className="title-input"
            value={title}
            onChange={(event) => setTitle(event.target.value)}
            placeholder="Untitled"
            aria-label="Title"
            disabled={trashed}
          />

          <div className="editor-toolbar">
            <div className="editor-toolbar-left">
              <select
                className="select"
                value={type}
                onChange={(event) => {
                  const next = event.target.value as NoteType
                  setType(next)
                  if (next === 'daily_entry' && !dailyDate) {
                    setDailyDate(localDateString())
                  }
                }}
                aria-label="Note type"
                disabled={trashed}
              >
                <option value="note">Note</option>
                <option value="idea">Idea</option>
                <option value="link">Link</option>
                <option value="daily_entry">Daily entry</option>
              </select>
              {type === 'daily_entry' && (
                <input
                  className="input compact"
                  type="date"
                  value={dailyDate}
                  onChange={(event) => setDailyDate(event.target.value)}
                  aria-label="Daily date"
                  disabled={trashed}
                />
              )}
              {type === 'link' && (
                <input
                  className="input compact url-input"
                  type="url"
                  value={url}
                  onChange={(event) => setUrl(event.target.value)}
                  placeholder="https://"
                  aria-label="URL"
                  disabled={trashed}
                />
              )}
            </div>
            <div className="segmented">
              <button
                className={preview ? '' : 'active'}
                onClick={() => setPreview(false)}
                type="button"
              >
                <Icon name="edit" size={14} /> Write
              </button>
              <button
                className={preview ? 'active' : ''}
                onClick={() => setPreview(true)}
                type="button"
              >
                <Icon name="eye" size={14} /> Preview
              </button>
            </div>
          </div>

          {preview ? (
            <div className="preview-pane">
              {content.trim() ? (
                <Markdown>{content}</Markdown>
              ) : (
                <p className="muted">Nothing to preview yet.</p>
              )}
            </div>
          ) : (
            <textarea
              className="content-editor"
              value={content}
              onChange={(event) => setContent(event.target.value)}
              placeholder="Write in Markdown…"
              disabled={trashed}
              spellCheck
            />
          )}

          {type === 'link' && url.trim() && (
            <a className="link-out" href={url} target="_blank" rel="noreferrer">
              <Icon name="link" size={15} />
              {url}
            </a>
          )}
        </article>

        <aside className="editor-side">
          <section className="side-section">
            <h3>Tags</h3>
            <div className="tag-row">
              {tagIds.map((tagId) => {
                const tag = tagsById.get(tagId)
                return (
                  <span key={tagId} className="tag-chip editable">
                    <span
                      className="tag-dot"
                      style={{
                        background: tagColor(tagId, tag?.color ?? null),
                      }}
                    />
                    {tag?.name ?? tagId}
                    {!trashed && (
                      <button
                        className="chip-remove"
                        onClick={() =>
                          setTagIds(tagIds.filter((value) => value !== tagId))
                        }
                        aria-label={`Remove ${tag?.name ?? tagId}`}
                      >
                        <Icon name="close" size={11} />
                      </button>
                    )}
                  </span>
                )
              })}
              {tagIds.length === 0 && <p className="muted small">No tags.</p>}
            </div>
            {!trashed && (
              <>
                <div className="inline-form tight">
                  <input
                    className="input compact"
                    value={tagInput}
                    onChange={(event) => setTagInput(event.target.value)}
                    onKeyDown={(event) => {
                      if (event.key === 'Enter') {
                        event.preventDefault()
                        void addTag()
                      }
                    }}
                    placeholder="Add a tag"
                    maxLength={50}
                  />
                  <button
                    className="btn btn-small btn-outline"
                    onClick={() => void addTag()}
                    disabled={!tagInput.trim()}
                  >
                    Add
                  </button>
                </div>
                <div className="suggestion-row">
                  {tags
                    .filter((tag) => !tagIds.includes(tag.id))
                    .slice(0, 10)
                    .map((tag) => (
                      <button
                        key={tag.id}
                        className="tag-chip button-chip"
                        onClick={() => setTagIds([...tagIds, tag.id])}
                      >
                        {tag.name}
                      </button>
                    ))}
                </div>
              </>
            )}
          </section>

          <section className="side-section">
            <h3>Status</h3>
            <select
              className="select full"
              value={status ?? ''}
              onChange={(event) =>
                setStatus(
                  event.target.value
                    ? (event.target.value as IdeaStatus)
                    : null,
                )
              }
              disabled={trashed}
            >
              <option value="">None</option>
              <option value="developing">Developing</option>
              <option value="active">Active</option>
              <option value="archived">Archived</option>
            </select>
            {inbox && <p className="muted small">This note is still in the Inbox.</p>}
          </section>

          <section className="side-section">
            <h3>Linked notes</h3>
            {linkedNotes.length === 0 ? (
              <p className="muted small">No outgoing links.</p>
            ) : (
              <ul className="link-list">
                {linkedNotes.map((linked) => (
                  <li key={linked.id}>
                    <Link to={`/note/${linked.id}`}>{noteTitle(linked)}</Link>
                    {!trashed && (
                      <button
                        className="icon-button small"
                        onClick={() =>
                          setLinkedIds(
                            linkedIds.filter((value) => value !== linked.id),
                          )
                        }
                        aria-label={`Remove link to ${noteTitle(linked)}`}
                      >
                        <Icon name="close" size={13} />
                      </button>
                    )}
                  </li>
                ))}
              </ul>
            )}
            {!trashed && (
              <select
                className="select full"
                value=""
                onChange={(event) => addLink(event.target.value)}
              >
                <option value="">Link another note…</option>
                {availableLinks.map((item) => (
                  <option key={item.id} value={item.id}>
                    {noteTitle(item)}
                  </option>
                ))}
              </select>
            )}
          </section>

          <section className="side-section">
            <h3>Backlinks</h3>
            {backlinkNotes.length === 0 ? (
              <p className="muted small">No notes link here yet.</p>
            ) : (
              <ul className="link-list">
                {backlinkNotes.map((linked) => (
                  <li key={linked.id}>
                    <Link to={`/note/${linked.id}`}>{noteTitle(linked)}</Link>
                  </li>
                ))}
              </ul>
            )}
          </section>

          <section className="side-section">
            <h3>Details</h3>
            <dl className="details">
              <div>
                <dt>Created</dt>
                <dd>{formatTimestamp(note.createdAt)}</dd>
              </div>
              <div>
                <dt>Modified</dt>
                <dd>{formatTimestamp(note.updatedAt)}</dd>
              </div>
              <div>
                <dt>Stage</dt>
                <dd>{note.stage}</dd>
              </div>
              {note.dailyDate && (
                <div>
                  <dt>Date</dt>
                  <dd>{formatDailyDate(note.dailyDate)}</dd>
                </div>
              )}
            </dl>
          </section>
        </aside>
      </div>
    </div>
  )
}
