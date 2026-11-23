import type { Entity, User } from './types'

const rawBase = import.meta.env.VITE_API_URL || '/api/v1'
export const API_BASE = rawBase.replace(/\/$/, '')
const AUTH_KEY = 'servibrief.basic-auth'

export class ApiError extends Error {
  status: number
  constructor(message: string, status: number) {
    super(message)
    this.status = status
  }
}

export function getStoredCredentials() {
  const value = localStorage.getItem(AUTH_KEY)
  if (!value) return null
  try {
    return JSON.parse(value) as { email: string; password: string }
  } catch {
    return null
  }
}

export function saveCredentials(email: string, password: string) {
  localStorage.setItem(AUTH_KEY, JSON.stringify({ email, password }))
}

export function clearCredentials() {
  localStorage.removeItem(AUTH_KEY)
}

export async function api<T>(path: string, options: RequestInit = {}): Promise<T> {
  const credentials = getStoredCredentials()
  const headers = new Headers(options.headers)
  headers.set('Accept', 'application/json')
  if (credentials) headers.set('Authorization', `Basic ${btoa(`${credentials.email}:${credentials.password}`)}`)
  if (options.body && !(options.body instanceof FormData)) headers.set('Content-Type', 'application/json')

  let response: Response
  try {
    response = await fetch(`${API_BASE}${path}`, { ...options, headers, credentials: 'include' })
  } catch {
    throw new ApiError('Could not reach the ServiBrief API. Check that the server is running and your connection is available.', 0)
  }

  if (!response.ok) {
    let message = `${response.status} ${response.statusText}`
    try {
      const body = await response.json()
      message = body.message || body.error || message
    } catch {
      // The response did not contain a JSON error body.
    }
    throw new ApiError(message, response.status)
  }
  if (response.status === 204) return undefined as T
  return response.json() as Promise<T>
}

export async function login(email: string, password: string): Promise<User> {
  saveCredentials(email, password)
  try {
    const response = await api<{ user?: User } & User>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    })
    return (response.user || response) as User
  } catch (error) {
    clearCredentials()
    throw error
  }
}

export async function registerAccount(values: Record<string, string>): Promise<User> {
  const response = await api<User>('/auth/register', {
    method: 'POST',
    body: JSON.stringify(values),
  })
  saveCredentials(values.email, values.password)
  return response
}

export const googleConfig = () =>
  api<{ enabled: boolean; authorizationUrl: string }>('/auth/google/config')

export const getMe = () => api<User>('/auth/me')
export const list = async (resource: string): Promise<Entity[]> => {
  const response = await api<Entity[] | { content?: Entity[]; data?: Entity[]; items?: Entity[] }>(`/${resource}`)
  if (Array.isArray(response)) return response
  return response.content || response.data || response.items || []
}
export const get = <T = Entity>(resource: string, id: string) => api<T>(`/${resource}/${encodeURIComponent(id)}`)
export const create = (resource: string, values: Record<string, unknown>) =>
  api<Entity>(`/${resource}`, { method: 'POST', body: JSON.stringify(values) })
export const update = (resource: string, id: string | number, values: Record<string, unknown>) =>
  api<Entity>(`/${resource}/${encodeURIComponent(String(id))}`, { method: 'PUT', body: JSON.stringify(values) })
export const remove = (resource: string, id: string | number) =>
  api<void>(`/${resource}/${encodeURIComponent(String(id))}`, { method: 'DELETE' })
export const post = <T = Entity>(path: string, values?: Record<string, unknown>) =>
  api<T>(path, { method: 'POST', body: values ? JSON.stringify(values) : undefined })
