import { initializeApp, type FirebaseApp } from 'firebase/app'
import { connectAuthEmulator, getAuth, type Auth } from 'firebase/auth'
import {
  connectFirestoreEmulator,
  initializeFirestore,
  persistentLocalCache,
  persistentMultipleTabManager,
  type Firestore,
} from 'firebase/firestore'

const firebaseConfig = {
  apiKey: 'AIzaSyAnspcNtf23HMpUlY5LSzjcwA3EvipdcAs',
  authDomain: 'noteit-immodi-1ce55.firebaseapp.com',
  projectId: 'noteit-immodi-1ce55',
  storageBucket: 'noteit-immodi-1ce55.firebasestorage.app',
  messagingSenderId: '795269764522',
  appId: '1:795269764522:web:2445a3bc0ddf4dcfb407d3',
}

type FirebaseGlobals = {
  app?: FirebaseApp
  auth?: Auth
  db?: Firestore
  emulatorsConnected?: boolean
}

const globals = globalThis as unknown as FirebaseGlobals

const app = globals.app ?? initializeApp(firebaseConfig)
globals.app = app

export const auth = globals.auth ?? getAuth(app)
globals.auth = auth

export const db =
  globals.db ??
  initializeFirestore(app, {
    localCache: persistentLocalCache({
      tabManager: persistentMultipleTabManager(),
    }),
  })
globals.db = db

if (import.meta.env.VITE_USE_EMULATORS === '1' && !globals.emulatorsConnected) {
  connectAuthEmulator(auth, 'http://127.0.0.1:9099', { disableWarnings: true })
  connectFirestoreEmulator(db, '127.0.0.1', 8088)
  globals.emulatorsConnected = true
}
