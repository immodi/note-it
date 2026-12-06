import type { Timestamp } from 'firebase/firestore'

export function formatTimestamp(
  value: Timestamp | null,
  options: Intl.DateTimeFormatOptions = {
    dateStyle: 'medium',
    timeStyle: 'short',
  },
): string {
  if (!value) return 'Just now'
  return new Intl.DateTimeFormat(undefined, options).format(value.toDate())
}
