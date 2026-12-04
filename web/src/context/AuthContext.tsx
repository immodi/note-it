import {
  EmailAuthProvider,
  GoogleAuthProvider,
  createUserWithEmailAndPassword,
  linkWithCredential,
  linkWithPopup,
  onAuthStateChanged,
  sendPasswordResetEmail,
  signInWithEmailAndPassword,
  signInWithPopup,
  signOut,
  type User,
} from 'firebase/auth'
import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react'
import { auth } from '../lib/firebase'

interface AuthContextValue {
  user: User | null
  loading: boolean
  signInEmail: (email: string, password: string) => Promise<void>
  signUpEmail: (email: string, password: string) => Promise<void>
  signInGoogle: () => Promise<void>
  sendReset: (email: string) => Promise<void>
  logout: () => Promise<void>
  linkGoogle: () => Promise<void>
  linkPassword: (password: string) => Promise<void>
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    return onAuthStateChanged(
      auth,
      (nextUser) => {
        setUser(nextUser)
        setLoading(false)
      },
      (authError) => {
        console.error('Firebase Auth is not ready', authError)
        setLoading(false)
      },
    )
  }, [])

  const signInEmail = useCallback(async (email: string, password: string) => {
    await signInWithEmailAndPassword(auth, email, password)
  }, [])

  const signUpEmail = useCallback(async (email: string, password: string) => {
    await createUserWithEmailAndPassword(auth, email, password)
  }, [])

  const signInGoogle = useCallback(async () => {
    const provider = new GoogleAuthProvider()
    provider.setCustomParameters({ prompt: 'select_account' })
    await signInWithPopup(auth, provider)
  }, [])

  const sendReset = useCallback(async (email: string) => {
    await sendPasswordResetEmail(auth, email)
  }, [])

  const logout = useCallback(async () => {
    await signOut(auth)
  }, [])

  const linkGoogle = useCallback(async () => {
    if (!auth.currentUser) throw new Error('You must be signed in.')
    const provider = new GoogleAuthProvider()
    provider.setCustomParameters({ prompt: 'select_account' })
    await linkWithPopup(auth.currentUser, provider)
  }, [])

  const linkPassword = useCallback(async (password: string) => {
    const current = auth.currentUser
    if (!current?.email) {
      throw new Error('An email address is required before adding a password.')
    }
    const credential = EmailAuthProvider.credential(current.email, password)
    await linkWithCredential(current, credential)
  }, [])

  const value = useMemo(
    () => ({
      user,
      loading,
      signInEmail,
      signUpEmail,
      signInGoogle,
      sendReset,
      logout,
      linkGoogle,
      linkPassword,
    }),
    [
      user,
      loading,
      signInEmail,
      signUpEmail,
      signInGoogle,
      sendReset,
      logout,
      linkGoogle,
      linkPassword,
    ],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthContextValue {
  const value = useContext(AuthContext)
  if (!value) throw new Error('useAuth must be used inside AuthProvider')
  return value
}

export function authErrorMessage(error: unknown): string {
  const code =
    typeof error === 'object' && error !== null && 'code' in error
      ? String(error.code)
      : ''

  switch (code) {
    case 'auth/invalid-email':
      return 'That email address is not valid.'
    case 'auth/user-disabled':
      return 'This account has been disabled.'
    case 'auth/user-not-found':
    case 'auth/wrong-password':
    case 'auth/invalid-credential':
      return 'Incorrect email or password.'
    case 'auth/email-already-in-use':
      return 'An account already uses that email address.'
    case 'auth/weak-password':
      return 'Use a stronger password (at least 6 characters).'
    case 'auth/popup-closed-by-user':
      return 'The sign-in window was closed before finishing.'
    case 'auth/popup-blocked':
      return 'The browser blocked the sign-in window. Allow popups and try again.'
    case 'auth/credential-already-in-use':
      return 'That sign-in method is already linked to another account.'
    case 'auth/provider-already-linked':
      return 'That sign-in method is already linked to this account.'
    case 'auth/requires-recent-login':
      return 'Please sign in again before changing account settings.'
    case 'auth/network-request-failed':
      return 'Network unavailable. Check your connection and try again.'
    default:
      return error instanceof Error ? error.message : 'Something went wrong.'
  }
}
