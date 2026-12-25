import { useState, type ReactNode } from 'react'
import { getStoredUser, getToken, logout } from '../services/authService'
import { AuthContext } from './auth-context'
import type { AuthUser } from '../types/auth'

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(
    () => getToken() ? getStoredUser() : null
  )

  const signIn = (authenticatedUser: AuthUser) => {
    setUser(authenticatedUser)
  }

  const signOut = () => {
    logout()
    setUser(null)
  }

  return (
    <AuthContext.Provider
      value={{
        user,
        isAuthenticated: Boolean(user && getToken()),
        signIn,
        signOut,
      }}
    >
      {children}
    </AuthContext.Provider>
  )
}