import { useEffect, useState, type ReactNode } from 'react'
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { Icon, type IconName } from './Icon'
import { QuickCapture } from './QuickCapture'
import { SyncBadge } from './SyncBadge'

const navItems: Array<{ to: string; label: string; icon: IconName }> = [
  { to: '/inbox', label: 'Inbox', icon: 'inbox' },
  { to: '/notes', label: 'Notes', icon: 'notes' },
  { to: '/ideas', label: 'Ideas', icon: 'idea' },
  { to: '/daily', label: 'Daily Log', icon: 'calendar' },
  { to: '/tags', label: 'Tags', icon: 'tag' },
  { to: '/starred', label: 'Starred', icon: 'star' },
  { to: '/archive', label: 'Archive', icon: 'archive' },
  { to: '/trash', label: 'Trash', icon: 'trash' },
]

const bottomNavItems: Array<{ to: string; label: string; icon: IconName }> = [
  { to: '/inbox', label: 'Inbox', icon: 'inbox' },
  { to: '/notes', label: 'Notes', icon: 'notes' },
  { to: '/daily', label: 'Daily', icon: 'calendar' },
  { to: '/tags', label: 'Tags', icon: 'tag' },
]

export function AppShell({ children }: { children?: ReactNode }) {
  const { user, logout } = useAuth()
  const [captureOpen, setCaptureOpen] = useState(false)
  const [navOpen, setNavOpen] = useState(false)
  const navigate = useNavigate()

  useEffect(() => {
    const isTyping = (target: EventTarget | null) => {
      if (!(target instanceof HTMLElement)) return false
      return (
        target.tagName === 'INPUT' ||
        target.tagName === 'TEXTAREA' ||
        target.tagName === 'SELECT' ||
        target.isContentEditable
      )
    }

    const onKeyDown = (event: KeyboardEvent) => {
      if (event.defaultPrevented) return
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault()
        navigate('/search')
        return
      }
      if (isTyping(event.target)) return
      if (event.key === '/') {
        event.preventDefault()
        navigate('/search')
      }
      if (event.key.toLowerCase() === 'c' && !event.metaKey && !event.ctrlKey) {
        event.preventDefault()
        setCaptureOpen(true)
      }
    }

    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [navigate])

  return (
    <div className="app-shell">
      <aside className={`sidebar ${navOpen ? 'is-open' : ''}`}>
        <div className="sidebar-head">
          <Link
            to="/inbox"
            className="brand"
            aria-label="Noteit home"
            onClick={() => setNavOpen(false)}
          >
            <img src="/icon.svg" alt="" className="brand-icon" />
            <span className="brand-word">Noteit</span>
          </Link>
          <button
            className="icon-button sidebar-close"
            onClick={() => setNavOpen(false)}
            aria-label="Close navigation"
          >
            <Icon name="close" />
          </button>
        </div>

        <p className="sidebar-kicker">Personal knowledge</p>

        <nav className="nav" aria-label="Main navigation">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              onClick={() => setNavOpen(false)}
              className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
            >
              <Icon name={item.icon} />
              <span>{item.label}</span>
            </NavLink>
          ))}
        </nav>

        <div className="sidebar-footer">
          <SyncBadge />
          <NavLink
            to="/settings"
            onClick={() => setNavOpen(false)}
            className={({ isActive }) =>
              `nav-link settings-link ${isActive ? 'active' : ''}`
            }
          >
            <Icon name="settings" />
            <span>Settings</span>
          </NavLink>
          <div className="user-chip">
            <span className="avatar" aria-hidden="true">
              {(user?.email ?? '?').charAt(0).toUpperCase()}
            </span>
            <span className="user-email">{user?.email ?? 'Signed in'}</span>
            <button
              className="icon-button small"
              onClick={() => void logout()}
              title="Log out"
              aria-label="Log out"
            >
              <Icon name="back" size={16} />
            </button>
          </div>
        </div>
      </aside>

      <div className="main-column">
        <header className="topbar">
          <button
            className="icon-button mobile-only"
            onClick={() => setNavOpen(true)}
            aria-label="Open navigation"
          >
            <Icon name="menu" />
          </button>
          <Link to="/search" className="search-launch">
            <Icon name="search" />
            <span>Search notes, tags, ideas…</span>
            <kbd>/</kbd>
          </Link>
          <div className="topbar-actions">
            <SyncBadge compact />
            <button
              className="btn btn-primary capture-button"
              onClick={() => setCaptureOpen(true)}
            >
              <Icon name="plus" />
              <span>Capture</span>
            </button>
          </div>
        </header>

        <main className="content">{children ?? <Outlet />}</main>
      </div>

      <nav className="bottom-nav" aria-label="Primary">
        {bottomNavItems.map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            onClick={() => setNavOpen(false)}
            className={({ isActive }) =>
              `bottom-nav-link ${isActive ? 'active' : ''}`
            }
          >
            <Icon name={item.icon} size={20} />
            <span>{item.label}</span>
          </NavLink>
        ))}
        <button
          className="bottom-nav-link"
          onClick={() => setNavOpen(true)}
          aria-label="More navigation"
        >
          <Icon name="menu" size={20} />
          <span>More</span>
        </button>
      </nav>

      <button
        className="fab"
        onClick={() => setCaptureOpen(true)}
        aria-label="Quick capture"
      >
        <Icon name="plus" size={24} />
      </button>

      <QuickCapture
        open={captureOpen}
        onClose={() => setCaptureOpen(false)}
      />

      {navOpen && (
        <button
          className="nav-scrim"
          onClick={() => setNavOpen(false)}
          aria-label="Close navigation"
        />
      )}
    </div>
  )
}
