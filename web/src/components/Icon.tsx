import type { ReactNode } from 'react'

export type IconName =
  | 'inbox'
  | 'notes'
  | 'idea'
  | 'calendar'
  | 'tag'
  | 'star'
  | 'archive'
  | 'trash'
  | 'search'
  | 'plus'
  | 'settings'
  | 'close'
  | 'back'
  | 'eye'
  | 'edit'
  | 'link'
  | 'sync'
  | 'check'
  | 'menu'
  | 'restore'
  | 'send'

const paths: Record<IconName, ReactNode> = {
  inbox: (
    <>
      <path d="M5 5h14l1.5 9v5H3.5v-5z" />
      <path d="M3.5 14h5l1.5 2h4l1.5-2h5" />
    </>
  ),
  notes: (
    <>
      <path d="M6 3.5h8l4 4v13H6z" />
      <path d="M14 3.5v4h4" />
      <path d="M9 12h6M9 16h6" />
    </>
  ),
  idea: (
    <>
      <path d="M9 18h6M10 21h4" />
      <path d="M12 3a6 6 0 0 0-4 10.2c.8.8 1 1.5 1 2.3h6c0-.8.2-1.5 1-2.3A6 6 0 0 0 12 3z" />
    </>
  ),
  calendar: (
    <>
      <rect x="4" y="5" width="16" height="16" rx="2" />
      <path d="M8 3v4M16 3v4M4 10h16" />
    </>
  ),
  tag: (
    <>
      <path d="M20 13l-7 7-9-9V4h7z" />
      <circle cx="9" cy="8.5" r="1.4" />
    </>
  ),
  star: (
    <path d="M12 3.5l2.6 5.3 5.9.8-4.3 4.1 1 5.8-5.2-2.8-5.2 2.8 1-5.8-4.3-4.1 5.9-.8z" />
  ),
  archive: (
    <>
      <rect x="4" y="4" width="16" height="5" rx="1" />
      <path d="M6 9v11h12V9M10 13h4" />
    </>
  ),
  trash: (
    <>
      <path d="M4 7h16M9 7V4h6v3M7 7l1 13h8l1-13" />
      <path d="M10 11v5M14 11v5" />
    </>
  ),
  search: (
    <>
      <circle cx="11" cy="11" r="6.5" />
      <path d="M16 16l4 4" />
    </>
  ),
  plus: <path d="M12 5v14M5 12h14" />,
  settings: (
    <>
      <circle cx="12" cy="12" r="3" />
      <path d="M12 2.5v3M12 18.5v3M4.2 7.5l2.6 1.5M17.2 15l2.6 1.5M4.2 16.5l2.6-1.5M17.2 9l2.6-1.5" />
    </>
  ),
  close: <path d="M6 6l12 12M18 6L6 18" />,
  back: <path d="M15 5l-7 7 7 7" />,
  eye: (
    <>
      <path d="M3 12s3.5-6 9-6 9 6 9 6-3.5 6-9 6-9-6-9-6z" />
      <circle cx="12" cy="12" r="2.5" />
    </>
  ),
  edit: (
    <>
      <path d="M4 20h4L20 8l-4-4L4 16z" />
      <path d="M14 6l4 4" />
    </>
  ),
  link: (
    <>
      <path d="M10 13a4 4 0 0 0 5.7 0l2.3-2.3a4 4 0 0 0-5.7-5.7L11 6.3" />
      <path d="M14 11a4 4 0 0 0-5.7 0l-2.3 2.3a4 4 0 0 0 5.7 5.7l1.3-1.3" />
    </>
  ),
  sync: (
    <>
      <path d="M20 11a8 8 0 0 0-14-4L4 9" />
      <path d="M4 4v5h5M4 13a8 8 0 0 0 14 4l2-2" />
      <path d="M20 20v-5h-5" />
    </>
  ),
  check: <path d="M5 12.5l4.5 4.5L19 6.5" />,
  menu: <path d="M4 7h16M4 12h16M4 17h16" />,
  restore: (
    <>
      <path d="M4 9a8 8 0 1 1 2 7" />
      <path d="M4 4v5h5" />
    </>
  ),
  send: <path d="M4 12l16-8-5 16-3-6z" />,
}

export function Icon({
  name,
  size = 18,
  className,
}: {
  name: IconName
  size?: number
  className?: string
}) {
  return (
    <svg
      className={className}
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      {paths[name]}
    </svg>
  )
}
