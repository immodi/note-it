import { useState, type FormEvent } from 'react'
import { PageHeader } from '../components/PageHeader'
import { authErrorMessage, useAuth } from '../context/AuthContext'
import { useNotes } from '../context/NotesContext'

export function SettingsPage() {
  const { user, logout, linkGoogle, linkPassword } = useAuth()
  const { preferences, updatePreferences } = useNotes()
  const [days, setDays] = useState(String(preferences.resurfaceDays))
  const [password, setPassword] = useState('')
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  const providers = new Set(
    (user?.providerData ?? []).map((provider) => provider.providerId),
  )
  const hasGoogle = providers.has('google.com')
  const hasPassword = providers.has('password')

  async function savePreferences(event: FormEvent) {
    event.preventDefault()
    const value = Number(days)
    if (!Number.isFinite(value) || value < 1 || value > 365) {
      setError('Choose a number of days between 1 and 365.')
      return
    }
    setBusy(true)
    setError(null)
    setMessage(null)
    try {
      await updatePreferences({ resurfaceDays: Math.round(value) })
      setMessage('Resurfacing preference saved.')
    } catch (saveError) {
      setError(
        saveError instanceof Error ? saveError.message : 'Could not save.',
      )
    } finally {
      setBusy(false)
    }
  }

  async function connectGoogle() {
    setBusy(true)
    setError(null)
    setMessage(null)
    try {
      await linkGoogle()
      setMessage('Google sign-in is now linked to this account.')
    } catch (linkError) {
      setError(authErrorMessage(linkError))
    } finally {
      setBusy(false)
    }
  }

  async function connectPassword(event: FormEvent) {
    event.preventDefault()
    if (password.length < 6) {
      setError('Use at least 6 characters.')
      return
    }
    setBusy(true)
    setError(null)
    setMessage(null)
    try {
      await linkPassword(password)
      setPassword('')
      setMessage('Password sign-in is now linked to this account.')
    } catch (linkError) {
      setError(authErrorMessage(linkError))
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="page settings-page">
      <PageHeader
        eyebrow="Preferences"
        title="Settings"
        subtitle="A few quiet controls. Nothing more than needed."
      />

      {message && <div className="banner banner-success">{message}</div>}
      {error && <div className="banner banner-error">{error}</div>}

      <section className="settings-section">
        <div>
          <h2>Resurfacing</h2>
          <p className="muted">
            Show old Inbox notes after they have been sitting for a while.
            Dismissed suggestions stay quiet for seven days.
          </p>
        </div>
        <form className="settings-form" onSubmit={savePreferences}>
          <label className="field">
            <span>Days in Inbox before resurfacing</span>
            <input
              className="input"
              type="number"
              min={1}
              max={365}
              value={days}
              onChange={(event) => setDays(event.target.value)}
            />
          </label>
          <button className="btn btn-primary" disabled={busy}>
            Save
          </button>
        </form>
      </section>

      <section className="settings-section">
        <div>
          <h2>Account</h2>
          <p className="muted">{user?.email}</p>
        </div>
        <div className="settings-stack">
          <div className="account-row">
            <div>
              <strong>Google</strong>
              <p className="muted small">
                {hasGoogle ? 'Linked' : 'Not linked'}
              </p>
            </div>
            {!hasGoogle && (
              <button
                className="btn btn-small btn-outline"
                onClick={() => void connectGoogle()}
                disabled={busy}
              >
                Link Google
              </button>
            )}
          </div>

          <div className="account-row">
            <div>
              <strong>Email and password</strong>
              <p className="muted small">
                {hasPassword ? 'Linked' : 'Not linked'}
              </p>
            </div>
            {!hasPassword && (
              <form className="inline-form tight" onSubmit={connectPassword}>
                <input
                  className="input compact"
                  type="password"
                  autoComplete="new-password"
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                  placeholder="New password"
                  minLength={6}
                />
                <button
                  className="btn btn-small btn-outline"
                  disabled={busy || password.length < 6}
                >
                  Link password
                </button>
              </form>
            )}
          </div>

          <div className="account-row">
            <div>
              <strong>Session</strong>
              <p className="muted small">Sign out on this device.</p>
            </div>
            <button
              className="btn btn-small btn-danger"
              onClick={() => void logout()}
            >
              Log out
            </button>
          </div>
        </div>
      </section>

      <section className="settings-section">
        <div>
          <h2>Data</h2>
          <p className="muted">
            Noteit has no account deletion. Your notes live in your own Firebase
            project and can be removed directly from Firestore if ever needed.
          </p>
        </div>
      </section>
    </div>
  )
}
