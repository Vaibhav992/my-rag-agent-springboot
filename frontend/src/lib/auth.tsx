import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { authApi, refreshSession, SESSION_LOST, type User } from '@/lib/api'

type Auth = {
  user: User | null
  loading: boolean
  login: (email: string, password: string) => Promise<void>
  adminLogin: (email: string, password: string) => Promise<void>
  restore: () => Promise<boolean>
  logout: (everywhere?: boolean) => Promise<void>
}

const AuthContext = createContext<Auth | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [loading, setLoading] = useState(true)

  const restore = useCallback(async () => {
    try {
      const session = await refreshSession()
      setUser(session?.user ?? null)
      return session !== null
    } catch {
      setUser(null)
      return false
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void restore()
  }, [restore])

  useEffect(() => {
    const forget = () => setUser(null)
    window.addEventListener(SESSION_LOST, forget)
    return () => window.removeEventListener(SESSION_LOST, forget)
  }, [])

  const value = useMemo<Auth>(
    () => ({
      user,
      loading,
      restore,
      login: async (email, password) => setUser((await authApi.login(email, password)).user),
      adminLogin: async (email, password) => setUser((await authApi.adminLogin(email, password)).user),
      logout: async (everywhere = false) => {
        await authApi.logout(everywhere)
        setUser(null)
      },
    }),
    [user, loading, restore],
  )

  return <AuthContext value={value}>{children}</AuthContext>
}

export function useAuth() {
  const auth = useContext(AuthContext)
  if (!auth) throw new Error('useAuth needs an AuthProvider')
  return auth
}
