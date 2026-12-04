import { deriveSyncState, type SyncState } from '../domain/notes'
import { useNotes } from '../context/NotesContext'
import { useOnline } from '../hooks/useOnline'
import { Icon } from './Icon'

const labels: Record<SyncState, string> = {
  synced: 'Synced',
  saving: 'Saving…',
  offline: 'Offline',
  pending: 'Pending sync',
}

export function SyncBadge({ compact = false }: { compact?: boolean }) {
  const online = useOnline()
  const { pendingWrites } = useNotes()
  const state = deriveSyncState(online, pendingWrites)

  return (
    <span
      className={`sync-badge sync-${state}`}
      title={
        state === 'pending'
          ? 'Changes are saved locally and will sync when you are back online.'
          : labels[state]
      }
    >
      <Icon name={state === 'synced' ? 'check' : 'sync'} size={14} />
      {!compact && <span>{labels[state]}</span>}
      {compact && <span className="sr-only">{labels[state]}</span>}
    </span>
  )
}
