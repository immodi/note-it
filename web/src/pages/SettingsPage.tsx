import { useState, type FormEvent } from 'react'
import { PageHeader } from '../components/PageHeader'
import { authErrorMessage, useAuth } from '../context/AuthContext'

export function SettingsPage() {
  const { user, logout, linkGoogle, linkPassword } = useAuth()
  const [password, setPassword] = useState('')
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  const providers = new Set(
    (user?.providerData ?? []).map((provider) => provider.providerId),
  )
  const hasGoogle = providers.has('google.com')
  const hasPassword = providers.has('password')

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
