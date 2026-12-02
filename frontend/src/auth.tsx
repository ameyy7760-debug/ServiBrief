import { createContext, useContext, useEffect, useState, type ReactNode } from 'react'
import { api, clearCredentials, getMe, login as loginRequest, registerAccount } from './api'
import type { User } from './types'

type AuthContextValue = {
  user: User | null
  checking: boolean
  login: (email: string, password: string) => Promise<User>
  register: (values: Record<string, string>) => Promise<void>
  refresh: () => Promise<void>
  logout: () => Promise<void>
}
const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [checking, setChecking] = useState(true)

  useEffect(() => {
    clearCredentials()
    getMe().then(setUser).catch(() => setUser(null)).finally(() => setChecking(false))
  }, [])

  const login = async (email: string, password: string) => {
    const response = await loginRequest(email, password)
    setUser(response)
    return response
  }
  const register = async (values: Record<string, string>) => {
    const response = await registerAccount(values)
    setUser(response)
  }
  const refresh = async () => setUser(await getMe())
  const logout = async () => {
    try {
      await api('/auth/logout', { method: 'POST' })
    } catch {
      // Local credentials must still be cleared if server-side invalidation is unavailable.
    } finally {
      clearCredentials()
      setUser(null)
    }
  }
  return <AuthContext.Provider value={{ user, checking, login, register, refresh, logout }}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const value = useContext(AuthContext)
  if (!value) throw new Error('useAuth must be used within AuthProvider')
  return value
}
