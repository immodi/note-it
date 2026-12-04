import { useEffect, useRef, useState } from 'react'
import { useNotes } from '../context/NotesContext'
import { localDateString } from '../lib/dates'
import type { NoteType } from '../domain/types'
import { Icon } from './Icon'

interface QuickCaptureProps {
  open: boolean
  onClose: () => void
}

export function QuickCapture({ open, onClose }: QuickCaptureProps) {
  const { createNote } = useNotes()
  const [content, setContent] = useState('')
  const [type, setType] = useState<NoteType>('note')
  const [url, setUrl] = useState('')
  const [dailyDate, setDailyDate] = useState(localDateString())
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const textareaRef = useRef<HTMLTextAreaElement>(null)

  useEffect(() => {
    if (!open) return
    setError(null)
    const timer = window.setTimeout(() => textareaRef.current?.focus(), 30)
    return () => window.clearTimeout(timer)
  }, [open])

  useEffect(() => {
    if (!open) return
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        event.preventDefault()
        onClose()
      }
      if ((event.metaKey || event.ctrlKey) && event.key === 'Enter') {
        event.preventDefault()
        void save()
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  })

  async function save() {
    if (saving) return
    if (!content.trim() && !(type === 'link' && url.trim())) {
      setError('Write something first.')
      return
    }
    setSaving(true)
    setError(null)
    try {
      await createNote({
        content: content.trim(),
        type,
        url: type === 'link' && url.trim() ? url.trim() : null,
        dailyDate: type === 'daily_entry' ? dailyDate : null,
        stage: 'inbox',
      })
      setContent('')
      setUrl('')
      setType('note')
      setDailyDate(localDateString())
      onClose()
    } catch (saveError) {
      setError(
        saveError instanceof Error ? saveError.message : 'Could not save.',
      )
    } finally {
      setSaving(false)
    }
  }

  if (!open) return null

  return (
    <div className="modal-backdrop" role="presentation" onMouseDown={onClose}>
      <section
        className="capture-modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby="capture-title"
        onMouseDown={(event) => event.stopPropagation()}
      >
        <header className="capture-header">
          <div>
            <p className="eyebrow">Quick capture</p>
            <h2 id="capture-title">Get it out of your head.</h2>
          </div>
          <button className="icon-button" onClick={onClose} aria-label="Close">
            <Icon name="close" />
          </button>
        </header>

        <textarea
          ref={textareaRef}
          className="capture-textarea"
          value={content}
          onChange={(event) => setContent(event.target.value)}
          placeholder="A thought, a link, something to remember…"
          rows={6}
        />

        {type === 'link' && (
          <label className="field">
            <span>URL</span>
            <input
              className="input"
              type="url"
              value={url}
              onChange={(event) => setUrl(event.target.value)}
              placeholder="https://"
            />
          </label>
        )}

        {type === 'daily_entry' && (
          <label className="field">
            <span>Date</span>
            <input
              className="input"
              type="date"
              value={dailyDate}
              onChange={(event) => setDailyDate(event.target.value)}
            />
          </label>
        )}

        <div className="capture-footer">
          <select
            className="select"
            value={type}
            onChange={(event) => setType(event.target.value as NoteType)}
            aria-label="Note type"
          >
            <option value="note">Note</option>
            <option value="idea">Idea</option>
            <option value="link">Link</option>
            <option value="daily_entry">Daily entry</option>
          </select>
          <div className="capture-actions">
            <span className="hint">Ctrl/⌘ + Enter</span>
            <button
              className="btn btn-primary"
              onClick={() => void save()}
              disabled={saving}
            >
              {saving ? 'Saving…' : 'Capture'}
            </button>
          </div>
        </div>

        {error && <p className="form-error">{error}</p>}
        <p className="capture-note">
          New captures land in your Inbox. You can organize them later.
        </p>
      </section>
    </div>
  )
}
