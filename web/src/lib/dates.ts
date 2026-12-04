import type { Timestamp } from 'firebase/firestore'

export function localDateString(date = new Date()): string {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

export function formatTimestamp(
  value: Timestamp | null,
  options: Intl.DateTimeFormatOptions = {
    dateStyle: 'medium',
    timeStyle: 'short',
  },
): string {
  if (!value) return '—'
  return new Intl.DateTimeFormat(undefined, options).format(value.toDate())
}

export function formatDailyDate(value: string | null): string {
  if (!value) return 'Undated'
  const [year, month, day] = value.split('-').map(Number)
  if (!year || !month || !day) return value
  return new Intl.DateTimeFormat(undefined, {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  }).format(new Date(year, month - 1, day))
}

export function addDays(value: string, days: number): string {
  const [year, month, day] = value.split('-').map(Number)
  const date = new Date(year, month - 1, day)
  date.setDate(date.getDate() + days)
  return localDateString(date)
}

export function relativeDay(value: string): string {
  const today = localDateString()
  if (value === today) return 'Today'
  if (value === addDays(today, -1)) return 'Yesterday'
  if (value === addDays(today, 1)) return 'Tomorrow'
  return formatDailyDate(value)
}
