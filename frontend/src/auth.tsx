import { createContext, useContext, useEffect, useState, type ReactNode } from 'react'
import { api, clearCredentials, getMe, login as loginRequest, registerAccount, saveCredentials } from './api'
import type { User } from './types'

type AuthContextValue = {
  user: User | null
  checking: boolean
  login: (email: string, password: string) => Promise<void>
  register: (values: Record<string, string>) => Promise<void>
  logout: () => void
}
const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [checking, setChecking] = useState(true)

  useEffect(() => {
    getMe().then(setUser).catch(() => setUser(null)).finally(() => setChecking(false))
  }, [])

  const login = async (email: string, password: string) => {
    const response = await loginRequest(email, password)
    saveCredentials(email, password)
    setUser(response)
  }
  const register = async (values: Record<string, string>) => {
    const response = await registerAccount(values)
    setUser(response)
  }
  const logout = () => {
    clearCredentials()
    setUser(null)
    void api('/auth/logout', { method: 'POST' }).catch(() => undefined)
  }
  return <AuthContext.Provider value={{ user, checking, login, register, logout }}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const value = useContext(AuthContext)
  if (!value) throw new Error('useAuth must be used within AuthProvider')
  return value
}
