import { Loader2, LogOut } from 'lucide-react'
import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { Navigate } from 'react-router'
import { formatNumber, formatTime, Panel, Table } from '@/components/data'
import { Notice } from '@/components/form'
import { Logo, ThemeToggle } from '@/components/layout'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { api } from '@/lib/api'
import { useAuth } from '@/lib/auth'
import type { AccountUser, AdminStats, AuditEntry, Page } from '@/lib/types'
import { cn } from '@/lib/utils'

const RANGES = [7, 30, 90]

const AUDIT_ACTIONS = [
  'USER_REGISTERED',
  'EMAIL_VERIFIED',
  'LOGIN_SUCCEEDED',
  'ADMIN_LOGIN_SUCCEEDED',
  'LOGIN_FAILED',
  'ACCOUNT_LOCKED',
  'OAUTH_LOGIN',
  'LOGOUT',
  'LOGOUT_ALL',
  'REFRESH_REUSE_DETECTED',
  'PASSWORD_RESET',
  'PASSWORD_CHANGED',
  'USERS_VIEWED',
  'USER_STATUS_CHANGED',
  'AUDIT_LOG_VIEWED',
  'ADMIN_STATS_VIEWED',
  'WORKSPACE_CREATED',
  'WORKSPACE_RENAMED',
  'WORKSPACE_DELETED',
  'API_KEY_SAVED',
  'API_KEY_DELETED',
  'API_KEYS_REWRAPPED',
  'CREDITS_GRANTED',
  'CREDITS_PURCHASED',
  'UPLOAD_STARTED',
  'UPLOAD_COMPLETED',
  'DOCUMENT_DELETED',
  'AGENT_RUN_STARTED',
]

function words(value: string) {
  const text = value.replaceAll('_', ' ').toLowerCase()
  return text.charAt(0).toUpperCase() + text.slice(1)
}

function Tile({ label, value, detail }: { label: string; value: string; detail?: string }) {
  return (
    <div className="rounded-2xl border border-border bg-card p-5">
      <p className="text-sm text-muted-foreground">{label}</p>
      <p className="mt-1 text-3xl font-semibold">{value}</p>
      {detail && <p className="mt-1 font-mono text-xs text-muted-foreground">{detail}</p>}
    </div>
  )
}

const SERIES = [
  { label: 'Delivered', color: 'bg-[#2a78d6] dark:bg-[#3987e5]' },
  { label: 'Withheld or refused', color: 'bg-[#eb6834] dark:bg-[#d95926]' },
]

function DailyChart({ days }: { days: AdminStats['daily'] }) {
  const [active, setActive] = useState<number | null>(null)
  const highest = Math.max(1, ...days.map((day) => day.answers))
  const shown = active === null ? null : days[active]

  if (days.length === 0) return <p className="py-6 text-center text-sm text-muted-foreground">No answers yet.</p>

  return (
    <figure>
      <ul className="mb-4 flex flex-wrap gap-4 text-xs">
        {SERIES.map((series) => (
          <li key={series.label} className="flex items-center gap-2">
            <span className={cn('size-2.5 rounded-sm', series.color)} aria-hidden />
            {series.label}
          </li>
        ))}
      </ul>
      <p className="mb-2 h-4 font-mono text-xs text-muted-foreground" aria-live="polite">
        {shown
          ? `${shown.date}: ${shown.delivered} delivered, ${shown.answers - shown.delivered} withheld or refused`
          : `Peak ${highest} answers in a day`}
      </p>
      <div className="flex h-48 items-end gap-1 overflow-x-auto border-b border-border">
        {days.map((day, index) => (
          <button
            key={day.date}
            type="button"
            onMouseEnter={() => setActive(index)}
            onMouseLeave={() => setActive(null)}
            onFocus={() => setActive(index)}
            onBlur={() => setActive(null)}
            aria-label={`${day.date}: ${day.delivered} delivered of ${day.answers}`}
            className="flex h-full min-w-3 max-w-10 flex-1 flex-col justify-end gap-0.5 hover:bg-muted"
          >
            {day.answers > day.delivered && (
              <span
                className={cn('w-full rounded-t', SERIES[1].color)}
                style={{ height: `${((day.answers - day.delivered) / highest) * 100}%` }}
              />
            )}
            {day.delivered > 0 && (
              <span
                className={cn('w-full', day.answers === day.delivered && 'rounded-t', SERIES[0].color)}
                style={{ height: `${(day.delivered / highest) * 100}%` }}
              />
            )}
          </button>
        ))}
      </div>
      <figcaption className="mt-2 flex justify-between font-mono text-xs text-muted-foreground">
        <span>{days[0].date}</span>
        {days.length > 1 && <span>{days[days.length - 1].date}</span>}
      </figcaption>
    </figure>
  )
}

function Overview() {
  const [days, setDays] = useState(30)
  const [stats, setStats] = useState<AdminStats | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api<AdminStats>(`/admin/stats?days=${days}`)
      .then(setStats)
      .catch((failure: Error) => setError(failure.message))
  }, [days])

  if (error) return <Notice tone="error">{error}</Notice>
  if (!stats) return <Loader2 className="mx-auto size-6 animate-spin text-brand" aria-label="Loading" />

  const { answers, users, usage, purchases } = stats
  const share = answers.total ? Math.round((answers.delivered / answers.total) * 100) : 0
  const counts = (record: Record<string, number>) =>
    Object.entries(record).map(([status, total]) => [words(status), formatNumber(total)])

  return (
    <div className="grid gap-5">
      <div className="flex gap-2" role="group" aria-label="Time range">
        {RANGES.map((range) => (
          <Button
            key={range}
            variant={range === days ? 'default' : 'outline'}
            size="lg"
            aria-pressed={range === days}
            onClick={() => setDays(range)}
          >
            {range} days
          </Button>
        ))}
      </div>
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <Tile label="Users" value={formatNumber(users.total)} detail={`${users.joined} new, ${users.asking} asking`} />
        <Tile
          label="Answers"
          value={formatNumber(answers.total)}
          detail={`${share}% delivered, ${answers.reportedWrong} reported`}
        />
        <Tile
          label="Average confidence"
          value={answers.averageConfidence === null ? 'n/a' : `${Math.round(answers.averageConfidence * 100)}%`}
          detail={`${(answers.averageLatencyMillis / 1000).toFixed(1)} s average time`}
        />
        <Tile
          label="Platform cost"
          value={`$${usage.platformCostUsd.toFixed(4)}`}
          detail={`${formatNumber(usage.creditsCharged)} credits charged`}
        />
      </div>
      <Panel title="Answers per day">
        <DailyChart days={stats.daily} />
      </Panel>
      <div className="grid gap-5 lg:grid-cols-2">
        <Panel title="Answer outcomes">
          <Table
            columns={['Outcome', 'Count']}
            empty="No answers yet."
            rows={[
              ['Delivered', formatNumber(answers.delivered)],
              ['Withheld', formatNumber(answers.withheld)],
              ['Refused', formatNumber(answers.refused)],
            ]}
          />
        </Panel>
        <Panel title="Usage and sales">
          <Table
            columns={['Measure', 'Value']}
            empty="Nothing yet."
            rows={[
              ['Input tokens', formatNumber(usage.inputTokens)],
              ['Output tokens', formatNumber(usage.outputTokens)],
              ['Disabled accounts', formatNumber(users.disabled)],
              ['Test purchases', formatNumber(purchases.paid)],
              ['Credits sold', formatNumber(purchases.creditsSold)],
            ]}
          />
        </Panel>
        <Panel title="Documents">
          <Table columns={['Status', 'Count']} empty="No documents yet." rows={counts(stats.documents)} />
        </Panel>
        <Panel title="Research runs">
          <Table columns={['Status', 'Count']} empty="No runs yet." rows={counts(stats.agentRuns)} />
        </Panel>
      </div>
    </div>
  )
}

function Pager({ page, onChange }: { page: Page<unknown>; onChange: (page: number) => void }) {
  if (page.totalPages <= 1) return null
  return (
    <div className="mt-4 flex items-center gap-3">
      <Button variant="outline" disabled={page.page === 0} onClick={() => onChange(page.page - 1)}>
        Newer
      </Button>
      <span className="font-mono text-xs">
        Page {page.page + 1} of {page.totalPages}
      </span>
      <Button variant="outline" disabled={page.page + 1 >= page.totalPages} onClick={() => onChange(page.page + 1)}>
        Older
      </Button>
    </div>
  )
}

function Users() {
  const { user: me } = useAuth()
  const [index, setIndex] = useState(0)
  const [users, setUsers] = useState<Page<AccountUser> | null>(null)
  const [granting, setGranting] = useState<{ user: AccountUser; requestId: string } | null>(null)
  const [amount, setAmount] = useState('100')
  const [reason, setReason] = useState('')
  const [message, setMessage] = useState<{ tone: 'error' | 'success'; text: string } | null>(null)

  const reload = useCallback(() => {
    api<Page<AccountUser>>(`/admin/users?page=${index}`)
      .then(setUsers)
      .catch((failure: Error) => setMessage({ tone: 'error', text: failure.message }))
  }, [index])

  useEffect(reload, [reload])

  async function run(action: Promise<unknown>, done: string) {
    setMessage(null)
    try {
      await action
      setMessage({ tone: 'success', text: done })
      setGranting(null)
      reload()
    } catch (failure) {
      setMessage({ tone: 'error', text: (failure as Error).message })
    }
  }

  function grant(event: FormEvent) {
    event.preventDefault()
    if (!granting) return
    const body = { requestId: granting.requestId, amount: Number(amount), reason: reason.trim() }
    void run(api(`/admin/users/${granting.user.id}/credits`, 'POST', body), 'Credits added.')
  }

  return (
    <div className="grid gap-4">
      {message && <Notice tone={message.tone}>{message.text}</Notice>}
      {granting && (
        <Panel title={`Add credits to ${granting.user.email}`}>
          <form onSubmit={grant} className="flex flex-wrap gap-2">
            <Input
              type="number"
              min={1}
              max={1000000}
              aria-label="Credits"
              value={amount}
              onChange={(event) => setAmount(event.target.value)}
              className="h-10 w-32"
            />
            <Input
              aria-label="Reason"
              placeholder="Reason, kept in the audit log"
              maxLength={200}
              value={reason}
              onChange={(event) => setReason(event.target.value)}
              className="h-10 min-w-0 flex-1 basis-56"
            />
            <Button type="submit" size="lg" disabled={!reason.trim() || Number(amount) < 1}>
              Add
            </Button>
            <Button type="button" variant="outline" size="lg" onClick={() => setGranting(null)}>
              Close
            </Button>
          </form>
        </Panel>
      )}
      <Panel title="Accounts">
        <Table
          columns={['Email', 'Name', 'Role', 'Status', 'Joined', 'Actions']}
          empty="No users."
          rows={(users?.items ?? []).map((user) => {
            const next = user.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
            return [
              <span key="email">
                {user.email}
                {!user.emailVerified && <span className="ml-2 text-xs text-warning">unverified</span>}
              </span>,
              user.displayName,
              words(user.role),
              <span key="status" className={user.status === 'ACTIVE' ? 'text-success' : 'text-destructive'}>
                {words(user.status)}
              </span>,
              formatTime(user.createdAt),
              <span key="actions" className="flex gap-2">
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => {
                    setReason('')
                    setGranting({ user, requestId: crypto.randomUUID() })
                  }}
                >
                  Add credits
                </Button>
                {user.id !== me?.id && (
                  <Button
                    variant="outline"
                    size="sm"
                    onClick={() =>
                      void run(
                        api(`/admin/users/${user.id}/status`, 'PATCH', { status: next }),
                        `${user.email} is now ${next.toLowerCase()}.`,
                      )
                    }
                  >
                    {next === 'DISABLED' ? 'Disable' : 'Enable'}
                  </Button>
                )}
              </span>,
            ]
          })}
        />
        {users && <Pager page={users} onChange={setIndex} />}
      </Panel>
    </div>
  )
}

function AuditLog() {
  const [index, setIndex] = useState(0)
  const [action, setAction] = useState('')
  const [entries, setEntries] = useState<Page<AuditEntry> | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    const query = new URLSearchParams({ page: String(index) })
    if (action) query.set('action', action)
    api<Page<AuditEntry>>(`/admin/audit-logs?${query}`)
      .then(setEntries)
      .catch((failure: Error) => setError(failure.message))
  }, [index, action])

  return (
    <Panel
      title="Audit log"
      action={
        <select
          aria-label="Action"
          value={action}
          onChange={(event) => {
            setAction(event.target.value)
            setIndex(0)
          }}
          className="h-9 cursor-pointer rounded-lg border border-border bg-card px-2.5 text-sm"
        >
          <option value="">All actions</option>
          {AUDIT_ACTIONS.map((value) => (
            <option key={value} value={value}>
              {words(value)}
            </option>
          ))}
        </select>
      }
    >
      {error && <Notice tone="error">{error}</Notice>}
      <Table
        columns={['When', 'Who', 'Action', 'On', 'Details', 'IP address']}
        empty="No entries."
        rows={(entries?.items ?? []).map((entry) => [
          formatTime(entry.occurredAt),
          entry.actorEmail ?? 'Unknown',
          words(entry.action),
          words(entry.targetType ?? ''),
          Object.entries(entry.details)
            .map(([key, value]) => `${key}: ${value}`)
            .join(', '),
          entry.ipAddress ?? '',
        ])}
      />
      {entries && <Pager page={entries} onChange={setIndex} />}
    </Panel>
  )
}

export function AdminPage() {
  const { user, loading, logout } = useAuth()
  const [error, setError] = useState<string | null>(null)

  if (loading) {
    return (
      <div className="grid min-h-dvh place-items-center">
        <Loader2 className="size-6 animate-spin text-brand" aria-label="Loading" />
      </div>
    )
  }
  if (user?.role !== 'ADMIN') return <Navigate to="/admin/login" replace />

  return (
    <>
      <header className="border-b border-border">
        <div className="shell flex h-16 items-center justify-between gap-3">
          <Logo />
          <div className="flex min-w-0 items-center gap-2">
            <span className="hidden truncate font-mono text-xs text-muted-foreground sm:block">{user.email}</span>
            <ThemeToggle />
            <Button
              variant="outline"
              size="lg"
              onClick={() => logout().catch((failure: Error) => setError(failure.message))}
            >
              <LogOut aria-hidden />
              Sign out
            </Button>
          </div>
        </div>
      </header>
      <main className="shell py-10">
      {error && <Notice tone="error">{error}</Notice>}
      <h1 className="font-display text-5xl">Administration</h1>
      <p className="mt-2 mb-6 text-sm text-muted-foreground">
        Numbers and activity only. Questions, answers and document text are never shown here.
      </p>
      <Tabs defaultValue="overview">
        <TabsList className="mb-4 h-auto!">
          {['overview', 'users', 'audit'].map((tab) => (
            <TabsTrigger key={tab} value={tab} className="min-h-10 cursor-pointer px-4">
              {tab === 'audit' ? 'Audit log' : words(tab)}
            </TabsTrigger>
          ))}
        </TabsList>
        <TabsContent value="overview">
          <Overview />
        </TabsContent>
        <TabsContent value="users">
          <Users />
        </TabsContent>
        <TabsContent value="audit">
          <AuditLog />
        </TabsContent>
      </Tabs>
      </main>
    </>
  )
}
