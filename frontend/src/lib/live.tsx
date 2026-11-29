import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from 'react'
import { api, streamEvents } from '@/lib/api'
import type { AppNotification, Page } from '@/lib/types'

type Listener = (data: unknown) => void

type Live = {
  connected: boolean
  notifications: AppNotification[]
  unread: number
  toasts: AppNotification[]
  dismissToast: (id: string) => void
  markAllRead: () => Promise<void>
  subscribe: (event: string, listener: Listener) => () => void
}

const TOAST_LIFETIME = 7000

const LiveContext = createContext<Live | null>(null)

export function LiveProvider({ children }: { children: ReactNode }) {
  const listeners = useRef(new Map<string, Set<Listener>>())
  const [connected, setConnected] = useState(false)
  const [notifications, setNotifications] = useState<AppNotification[]>([])
  const [unread, setUnread] = useState(0)
  const [toasts, setToasts] = useState<AppNotification[]>([])

  const subscribe = useCallback((event: string, listener: Listener) => {
    const registered = listeners.current.get(event) ?? new Set<Listener>()
    listeners.current.set(event, registered.add(listener))
    return () => void registered.delete(listener)
  }, [])

  const dismissToast = useCallback((id: string) => {
    setToasts((current) => current.filter((toast) => toast.id !== id))
  }, [])

  const reload = useCallback(async () => {
    const [history, count] = await Promise.all([
      api<Page<AppNotification>>('/notifications?size=20'),
      api<{ unread: number }>('/notifications/unread-count'),
    ])
    setNotifications(history.items)
    setUnread(count.unread)
  }, [])

  useEffect(() => {
    const controller = new AbortController()
    let delay = 1000
    let timer = 0

    function emit(event: string, data: unknown) {
      listeners.current.get(event)?.forEach((listener) => listener(data))
    }

    function receive(event: string, raw: string) {
      if (event === 'connected') {
        delay = 1000
        setConnected(true)
        emit('connected', null)
        reload().catch(() => setConnected(false))
        return
      }
      const data: unknown = JSON.parse(raw)
      if (event === 'notification') {
        const notification = data as AppNotification
        setNotifications((current) => [notification, ...current.filter((item) => item.id !== notification.id)])
        setUnread((count) => count + 1)
        setToasts((current) => [...current.slice(-2), notification])
        window.setTimeout(() => dismissToast(notification.id), TOAST_LIFETIME)
      }
      emit(event, data)
    }

    async function connect() {
      try {
        await streamEvents(receive, controller.signal)
      } catch {
        if (controller.signal.aborted) return
      }
      if (controller.signal.aborted) return
      setConnected(false)
      timer = window.setTimeout(connect, delay)
      delay = Math.min(delay * 2, 30_000)
    }

    void connect()
    return () => {
      controller.abort()
      window.clearTimeout(timer)
    }
  }, [reload, dismissToast])

  const markAllRead = useCallback(async () => {
    await api('/notifications/read-all', 'POST')
    await reload()
  }, [reload])

  const value = useMemo(
    () => ({ connected, notifications, unread, toasts, dismissToast, markAllRead, subscribe }),
    [connected, notifications, unread, toasts, dismissToast, markAllRead, subscribe],
  )

  return <LiveContext value={value}>{children}</LiveContext>
}

export function useLive() {
  const live = useContext(LiveContext)
  if (!live) throw new Error('useLive needs a LiveProvider')
  return live
}

export function useLiveEvent<T>(event: string, listener: (data: T) => void) {
  const { subscribe } = useLive()
  const latest = useRef(listener)

  useEffect(() => {
    latest.current = listener
  })

  useEffect(() => subscribe(event, (data) => latest.current(data as T)), [event, subscribe])
}
