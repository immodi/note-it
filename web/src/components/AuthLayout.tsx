import type { ReactNode } from 'react'

export function AuthLayout({
  title,
  subtitle,
  children,
  footer,
}: {
  title: string
  subtitle: string
  children: ReactNode
  footer?: ReactNode
}) {
  return (
    <main className="auth-page">
      <section className="auth-brand">
        <div className="auth-brand-glow" aria-hidden="true" />
        <div className="brand large">
          <img src="/icon.svg" alt="" className="brand-icon large" />
          <span>Noteit</span>
        </div>

        <div className="auth-brand-copy">
          <p className="eyebrow">Personal knowledge, quietly kept</p>
          <h1>Capture now. Make sense of it later.</h1>
          <p>
            A calm place for notes, ideas, links, and daily thoughts. It works
            offline and keeps both of your devices in step.
          </p>
        </div>

        <ul className="auth-points">
          <li>One inbox for every new thought</li>
          <li>Notes that connect to other notes</li>
          <li>Markdown, tags, and a daily log</li>
        </ul>

        <p className="auth-brand-foot">Markdown · offline-first · yours</p>
      </section>

      <section className="auth-card">
        <div className="auth-card-inner">
          <p className="eyebrow">Welcome to Noteit</p>
          <h2>{title}</h2>
          <p className="auth-subtitle">{subtitle}</p>
          {children}
          {footer && <div className="auth-footer">{footer}</div>}
        </div>
      </section>
    </main>
  )
}
