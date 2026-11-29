import { Bell, Bot, Coins, FileText, Loader2, LogOut, MessagesSquare, Plus, UploadCloud, X } from 'lucide-react'
import { AnimatePresence, motion } from 'motion/react'
import { Popover } from 'radix-ui'
import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { Link, Navigate, NavLink, Outlet, useNavigate } from 'react-router'
import { Notice } from '@/components/form'
import { Logo, ThemeToggle } from '@/components/layout'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { api } from '@/lib/api'
import { useAuth } from '@/lib/auth'
import { LiveProvider, useLive, useLiveEvent } from '@/lib/live'
import type { Balance, Workspace } from '@/lib/types'
import { UploadProvider, useUploads } from '@/lib/uploads'
import { cn } from '@/lib/utils'

export type ShellContext = { workspaceId: string; refreshBalance: () => void }

const SECTIONS = [
  { to: '/app/documents', label: 'Documents', icon: FileText },
  { to: '/app/chats', label: 'Chat', icon: MessagesSquare },
  { to: '/app/agent', label: 'Agent', icon: Bot },
  { to: '/app/billing', label: 'Billing', icon: Coins },
]

const when = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' })

function Notifications() {
  const { notifications, unread, markAllRead } = useLive()

  return (
    <Popover.Root>
      <Popover.Trigger asChild>
        <Button variant="ghost" size="icon-lg" className="relative" aria-label={`Notifications, ${unread} unread`}>
          <Bell aria-hidden />
          {unread > 0 && (
            <span className="absolute -top-0.5 -right-0.5 grid min-w-4.5 place-items-center rounded-full bg-highlight px-1 font-mono text-[0.65rem] font-semibold text-highlight-foreground">
              {unread > 99 ? '99+' : unread}
            </span>
          )}
        </Button>
      </Popover.Trigger>
      <Popover.Portal>
        <Popover.Content
          align="end"
          sideOffset={8}
          className="z-50 w-[min(22rem,calc(100vw-2rem))] rounded-2xl border border-border bg-popover p-2 text-popover-foreground shadow-2xl"
        >
          <div className="flex items-center justify-between px-2 py-1.5">
            <h2 className="text-sm font-semibold">Notifications</h2>
            {unread > 0 && (
              <Button variant="link" size="sm" onClick={() => void markAllRead()}>
                Mark all read
              </Button>
            )}
          </div>
          {notifications.length === 0 ? (
            <p className="px-2 py-6 text-center text-sm text-muted-foreground">Nothing yet.</p>
          ) : (
            <ul className="max-h-96 overflow-y-auto">
              {notifications.map((item) => (
                <li key={item.id} className="flex gap-3 rounded-xl px-2 py-2.5 hover:bg-muted">
                  <span
                    className={cn('mt-1.5 size-2 shrink-0 rounded-full', item.readAt ? 'bg-border' : 'bg-brand')}
                    aria-label={item.readAt ? 'Read' : 'Unread'}
                  />
                  <div className="min-w-0">
                    <p className="text-sm font-medium">{item.title}</p>
                    <p className="text-sm break-words text-muted-foreground">{item.message}</p>
                    <p className="mt-0.5 font-mono text-[0.7rem] text-muted-foreground">
                      {when.format(new Date(item.createdAt))}
                    </p>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </Popover.Content>
      </Popover.Portal>
    </Popover.Root>
  )
}

function Floating() {
  const { toasts, dismissToast } = useLive()
  const { uploads, cancel, dismiss } = useUploads()

  return (
    <div className="fixed right-4 bottom-4 z-50 grid w-[min(22rem,calc(100vw-2rem))] gap-2" aria-live="polite">
      <AnimatePresence>
        {uploads.map((upload) => (
          <motion.div
            key={upload.key}
            layout
            initial={{ opacity: 0, y: 16 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, x: 24 }}
            className="rounded-2xl border border-border bg-popover p-4 shadow-2xl"
          >
            <div className="flex items-center gap-3">
              <UploadCloud className="size-4 shrink-0 text-brand" aria-hidden />
              <p className="min-w-0 flex-1 truncate text-sm">{upload.fileName}</p>
              <span className="font-mono text-xs tabular-nums">{upload.error ? '' : `${upload.percent}%`}</span>
              <Button
                variant="ghost"
                size="icon-sm"
                aria-label={upload.error ? 'Dismiss' : 'Cancel upload'}
                onClick={() => (upload.error ? dismiss(upload.key) : cancel(upload.key))}
              >
                <X aria-hidden />
              </Button>
            </div>
            {upload.error ? (
              <p role="alert" className="mt-2 text-sm text-destructive">
                {upload.error}. Choose the same file again to continue.
              </p>
            ) : (
              <div
                role="progressbar"
                aria-label={`Uploading ${upload.fileName}`}
                aria-valuenow={upload.percent}
                aria-valuemin={0}
                aria-valuemax={100}
                className="mt-2.5 h-1.5 overflow-hidden rounded-full bg-muted"
              >
                <div
                  className="h-full origin-left rounded-full bg-brand transition-transform"
                  style={{ transform: `scaleX(${upload.percent / 100})` }}
                />
              </div>
            )}
          </motion.div>
        ))}
        {toasts.map((toast) => (
          <motion.div
            key={toast.id}
            layout
            initial={{ opacity: 0, y: 16 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, x: 24 }}
            className="flex items-start gap-3 rounded-2xl border border-brand bg-popover p-4 shadow-2xl"
          >
            <span className="grid size-9 shrink-0 place-items-center rounded-xl bg-highlight text-highlight-foreground">
              <Bell className="size-4" aria-hidden />
            </span>
            <div className="min-w-0 flex-1">
              <p className="text-sm font-semibold">{toast.title}</p>
              <p className="text-sm break-words text-muted-foreground">{toast.message}</p>
              {toast.type === 'DOCUMENT_READY' && (
                <Link
                  to="/app/chats"
                  onClick={() => dismissToast(toast.id)}
                  className="mt-1 inline-block text-sm font-medium text-brand hover:underline"
                >
                  Open chat
                </Link>
              )}
            </div>
            <Button variant="ghost" size="icon-sm" aria-label="Dismiss" onClick={() => dismissToast(toast.id)}>
              <X aria-hidden />
            </Button>
          </motion.div>
        ))}
      </AnimatePresence>
    </div>
  )
}

function WorkspaceSwitcher({
  workspaces,
  current,
  onChange,
  onCreate,
}: {
  workspaces: Workspace[]
  current: string
  onChange: (id: string) => void
  onCreate: (name: string) => Promise<void>
}) {
  const [open, setOpen] = useState(false)
  const [name, setName] = useState('')
  const [error, setError] = useState<string | null>(null)

  async function create(event: FormEvent) {
    event.preventDefault()
    setError(null)
    try {
      await onCreate(name.trim())
      setName('')
      setOpen(false)
    } catch (failure) {
      setError((failure as Error).message)
    }
  }

  return (
    <div className="flex min-w-0 items-center gap-1">
      <select
        aria-label="Workspace"
        value={current}
        onChange={(event) => onChange(event.target.value)}
        className="h-9 min-w-0 max-w-44 cursor-pointer truncate rounded-lg border border-border bg-card px-2.5 text-sm"
      >
        {workspaces.map((workspace) => (
          <option key={workspace.id} value={workspace.id}>
            {workspace.name}
          </option>
        ))}
      </select>
      <Popover.Root open={open} onOpenChange={setOpen}>
        <Popover.Trigger asChild>
          <Button variant="ghost" size="icon-lg" aria-label="New workspace">
            <Plus aria-hidden />
          </Button>
        </Popover.Trigger>
        <Popover.Portal>
          <Popover.Content
            sideOffset={8}
            className="z-50 w-72 rounded-2xl border border-border bg-popover p-4 text-popover-foreground shadow-2xl"
          >
            <form onSubmit={create} className="grid gap-3">
              <label htmlFor="workspace-name" className="text-sm font-semibold">
                New workspace
              </label>
              <Input
                id="workspace-name"
                value={name}
                maxLength={100}
                onChange={(event) => setName(event.target.value)}
                className="h-10"
              />
              {error && <p className="text-sm text-destructive">{error}</p>}
              <Button type="submit" size="lg" disabled={!name.trim()}>
                Create
              </Button>
            </form>
          </Popover.Content>
        </Popover.Portal>
      </Popover.Root>
    </div>
  )
}

function Frame() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [workspaces, setWorkspaces] = useState<Workspace[]>([])
  const [selected, setSelected] = useState(() => localStorage.getItem('workspace'))
  const [balance, setBalance] = useState<Balance | null>(null)
  const [error, setError] = useState<string | null>(null)
  const current = workspaces.find((workspace) => workspace.id === selected) ?? workspaces[0]

  const refreshBalance = useCallback(() => {
    api<Balance>('/credits')
      .then(setBalance)
      .catch(() => setBalance(null))
  }, [])

  useEffect(() => {
    api<Workspace[]>('/workspaces')
      .then(setWorkspaces)
      .catch((failure: Error) => setError(failure.message))
    refreshBalance()
  }, [refreshBalance])

  useLiveEvent('notification', refreshBalance)

  function choose(id: string) {
    setSelected(id)
    localStorage.setItem('workspace', id)
    navigate('/app/documents')
  }

  async function create(name: string) {
    const workspace = await api<Workspace>('/workspaces', 'POST', { name })
    setWorkspaces((list) => [...list, workspace])
    choose(workspace.id)
  }

  const links = SECTIONS.map((section) => (
    <NavLink
      key={section.to}
      to={section.to}
      className={({ isActive }) =>
        cn(
          'flex min-h-10 items-center gap-2 rounded-lg px-3 text-sm transition-colors',
          isActive ? 'bg-secondary font-medium' : 'text-muted-foreground hover:text-foreground',
        )
      }
    >
      <section.icon className="size-4" aria-hidden />
      {section.label}
    </NavLink>
  ))

  return (
    <div className="flex min-h-dvh flex-col">
      <header className="sticky top-0 z-40 border-b border-border bg-background/85 backdrop-blur-xl">
        <div className="flex h-16 items-center gap-3 px-4">
          <div className="hidden md:block">
            <Logo />
          </div>
          {current && (
            <WorkspaceSwitcher workspaces={workspaces} current={current.id} onChange={choose} onCreate={create} />
          )}
          <nav aria-label="Sections" className="hidden gap-1 lg:flex">
            {links}
          </nav>
          <div className="ml-auto flex items-center gap-1">
            <Link
              to="/app/billing"
              className="flex items-center gap-1.5 rounded-full border border-border px-3 py-1.5 font-mono text-xs tabular-nums"
              title={balance?.reserved ? `${balance.reserved} held for running work` : 'Credits available'}
            >
              <Coins className="size-3.5 text-brand" aria-hidden />
              {balance?.available ?? '...'}
              <span className="sr-only">credits</span>
            </Link>
            <Notifications />
            <ThemeToggle />
            <Button
              variant="ghost"
              size="icon-lg"
              aria-label={`Sign out ${user?.email ?? ''}`}
              onClick={() => logout().catch((failure: Error) => setError(failure.message))}
            >
              <LogOut aria-hidden />
            </Button>
          </div>
        </div>
        <nav aria-label="Sections" className="flex gap-1 overflow-x-auto px-4 pb-2 lg:hidden">
          {links}
        </nav>
      </header>

      {error && (
        <div className="shell pt-4">
          <Notice tone="error">{error}</Notice>
        </div>
      )}
      <main id="main" className="flex min-h-0 flex-1 flex-col">
        {current ? (
          <Outlet key={current.id} context={{ workspaceId: current.id, refreshBalance } satisfies ShellContext} />
        ) : (
          !error && <Loader2 className="m-auto size-6 animate-spin text-brand" aria-label="Loading" />
        )}
      </main>
      <Floating />
    </div>
  )
}

export function AppShell() {
  const { user, loading } = useAuth()

  if (loading) {
    return (
      <div className="grid min-h-dvh place-items-center">
        <Loader2 className="size-6 animate-spin text-brand" aria-label="Loading" />
      </div>
    )
  }
  if (!user) return <Navigate to="/login" replace />
  if (user.role === 'ADMIN') return <Navigate to="/admin" replace />

  return (
    <LiveProvider key={user.id}>
      <UploadProvider>
        <Frame />
      </UploadProvider>
    </LiveProvider>
  )
}
