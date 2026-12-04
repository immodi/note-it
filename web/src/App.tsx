import { BrowserRouter, Navigate, Outlet, Route, Routes } from 'react-router-dom'
import { AppShell } from './components/AppShell'
import { useAuth, AuthProvider } from './context/AuthContext'
import { NotesProvider } from './context/NotesContext'
import { DailyLogPage } from './pages/DailyLogPage'
import { LoginPage } from './pages/LoginPage'
import { NoteEditorPage } from './pages/NoteEditorPage'
import { NoteListPage } from './pages/NoteListPage'
import { RegisterPage } from './pages/RegisterPage'
import { ResetPasswordPage } from './pages/ResetPasswordPage'
import { SearchPage } from './pages/SearchPage'
import { SettingsPage } from './pages/SettingsPage'
import { TagPage } from './pages/TagPage'
import { TagsPage } from './pages/TagsPage'

function ProtectedShell() {
  const { user, loading } = useAuth()
  if (loading) {
    return (
      <div className="boot-screen">
        <div className="boot-mark" aria-hidden="true" />
        <p>Opening Noteit…</p>
      </div>
    )
  }
  if (!user) return <Navigate to="/login" replace />
  return (
    <AppShell>
      <Outlet />
    </AppShell>
  )
}

function PublicOnly({ children }: { children: React.ReactNode }) {
  const { user, loading } = useAuth()
  if (loading) {
    return (
      <div className="boot-screen">
        <div className="boot-mark" aria-hidden="true" />
        <p>Opening Noteit…</p>
      </div>
    )
  }
  if (user) return <Navigate to="/inbox" replace />
  return <>{children}</>
}

export default function App() {
  return (
    <AuthProvider>
      <NotesProvider>
        <BrowserRouter>
          <Routes>
            <Route
              path="/login"
              element={
                <PublicOnly>
                  <LoginPage />
                </PublicOnly>
              }
            />
            <Route
              path="/register"
              element={
                <PublicOnly>
                  <RegisterPage />
                </PublicOnly>
              }
            />
            <Route
              path="/reset"
              element={
                <PublicOnly>
                  <ResetPasswordPage />
                </PublicOnly>
              }
            />

            <Route element={<ProtectedShell />}>
              <Route index element={<Navigate to="/inbox" replace />} />
              <Route path="/inbox" element={<NoteListPage view="inbox" />} />
              <Route path="/notes" element={<NoteListPage view="notes" />} />
              <Route path="/ideas" element={<NoteListPage view="ideas" />} />
              <Route path="/daily" element={<DailyLogPage />} />
              <Route path="/daily/:date" element={<DailyLogPage />} />
              <Route path="/tags" element={<TagsPage />} />
              <Route path="/tags/:tagId" element={<TagPage />} />
              <Route
                path="/starred"
                element={<NoteListPage view="starred" />}
              />
              <Route
                path="/archive"
                element={<NoteListPage view="archive" />}
              />
              <Route path="/trash" element={<NoteListPage view="trash" />} />
              <Route path="/search" element={<SearchPage />} />
              <Route path="/note/:id" element={<NoteEditorPage />} />
              <Route path="/settings" element={<SettingsPage />} />
            </Route>

            <Route path="*" element={<Navigate to="/inbox" replace />} />
          </Routes>
        </BrowserRouter>
      </NotesProvider>
    </AuthProvider>
  )
}
