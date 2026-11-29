export const BACKEND_URL: string = import.meta.env.VITE_BACKEND_URL ?? 'http://localhost:8080'

export type User = {
  id: string
  email: string
  displayName: string
  role: 'USER' | 'ADMIN'
}

type Session = { accessToken: string; user: User }

export class ApiError extends Error {
  readonly status: number
  readonly code?: string
  readonly fields: { field: string; message: string }[]

  constructor(status: number, message: string, code?: string, fields: ApiError['fields'] = []) {
    super(message)
    this.status = status
    this.code = code
    this.fields = fields
  }
}

export const SESSION_LOST = 'session-lost'

let accessToken: string | null = null
let refreshing: Promise<Session | null> | null = null

async function send<T>(path: string, init: RequestInit): Promise<T> {
  let response: Response
  try {
    response = await fetch(`/api/v1${path}`, init)
  } catch {
    throw new ApiError(0, 'The server cannot be reached. Check your connection and try again.')
  }
  const text = await response.text()
  let body: unknown
  try {
    body = text ? JSON.parse(text) : undefined
  } catch {
    body = undefined
  }
  if (!response.ok) {
    const problem = body as { detail?: string; code?: string; violations?: ApiError['fields'] } | undefined
    throw new ApiError(
      response.status,
      problem?.detail ?? 'Something went wrong. Please try again.',
      problem?.code,
      problem?.violations,
    )
  }
  return body as T
}

function request(method: string, body?: unknown): RequestInit {
  const headers: Record<string, string> = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (accessToken) headers.Authorization = `Bearer ${accessToken}`
  return { method, headers, body: body === undefined ? undefined : JSON.stringify(body) }
}

export function refreshSession(): Promise<Session | null> {
  refreshing ??= navigator.locks
    .request('session-refresh', async () => {
      accessToken = null
      try {
        const session = await send<Session>('/auth/refresh', request('POST'))
        accessToken = session.accessToken
        return session
      } catch (error) {
        if (error instanceof ApiError && error.status === 401) return null
        throw error
      }
    })
    .finally(() => {
      refreshing = null
    })
  return refreshing
}

export async function api<T>(path: string, method = 'GET', body?: unknown): Promise<T> {
  try {
    return await send<T>(path, request(method, body))
  } catch (error) {
    if (!(error instanceof ApiError) || error.status !== 401) throw error
    if (!(await refreshSession())) {
      window.dispatchEvent(new Event(SESSION_LOST))
      throw error
    }
    return send<T>(path, request(method, body))
  }
}

export async function streamEvents(onEvent: (name: string, data: string) => void, signal: AbortSignal) {
  if (!accessToken) await refreshSession()
  const response = await fetch('/api/v1/notifications/stream', {
    headers: { Authorization: `Bearer ${accessToken}` },
    signal,
  })
  if (response.status === 401 && !(await refreshSession())) window.dispatchEvent(new Event(SESSION_LOST))
  if (!response.ok || !response.body) throw new ApiError(response.status, 'Live updates are unavailable')

  const reader = response.body.pipeThrough(new TextDecoderStream()).getReader()
  let buffer = ''
  for (;;) {
    const { value, done } = await reader.read()
    if (done) return
    buffer += value.replaceAll('\r', '')
    const blocks = buffer.split('\n\n')
    buffer = blocks.pop() ?? ''
    for (const block of blocks) {
      const lines = block.split('\n')
      const name = lines.find((line) => line.startsWith('event:'))?.slice(6)
      const data = lines
        .filter((line) => line.startsWith('data:'))
        .map((line) => line.slice(5))
        .join('\n')
      if (name) onEvent(name, data)
    }
  }
}

export const authApi = {
  async login(email: string, password: string) {
    const session = await send<Session>('/auth/login', request('POST', { email, password }))
    accessToken = session.accessToken
    return session
  },
  async adminLogin(email: string, password: string) {
    const session = await send<Session>('/auth/admin/login', request('POST', { email, password }))
    accessToken = session.accessToken
    return session
  },
  register: (input: { displayName: string; email: string; password: string }) =>
    send<void>('/auth/register', request('POST', input)),
  verifyEmail: (token: string) => send<void>('/auth/verify-email', request('POST', { token })),
  resendVerification: (email: string) => send<void>('/auth/resend-verification', request('POST', { email })),
  forgotPassword: (email: string) => send<void>('/auth/forgot-password', request('POST', { email })),
  resetPassword: (token: string, newPassword: string) =>
    send<void>('/auth/reset-password', request('POST', { token, newPassword })),
  async logout(everywhere: boolean) {
    if (everywhere && !accessToken) await refreshSession()
    await send<void>(everywhere ? '/auth/logout-all' : '/auth/logout', request('POST'))
    accessToken = null
  },
}
