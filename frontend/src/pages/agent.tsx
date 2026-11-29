import { Bot, Check, Loader2, Plus, Search, ShieldAlert, ShieldCheck, ShieldX, Square } from 'lucide-react'
import { motion } from 'motion/react'
import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate, useOutletContext, useParams } from 'react-router'
import type { ShellContext } from '@/components/app-shell'
import { CitedText, SourcePanel } from '@/components/cited'
import { Notice } from '@/components/form'
import { Button } from '@/components/ui/button'
import { api } from '@/lib/api'
import { useLiveEvent } from '@/lib/live'
import type { AgentRun, AgentStatus, AgentStep, Citation, UserDocument } from '@/lib/types'
import { cn } from '@/lib/utils'

const STATUS: Record<AgentStatus, { label: string; icon: typeof Bot; tone: string }> = {
  QUEUED: { label: 'Waiting to start', icon: Loader2, tone: 'text-muted-foreground' },
  RUNNING: { label: 'Researching', icon: Loader2, tone: 'text-brand' },
  COMPLETED: { label: 'Completed', icon: ShieldCheck, tone: 'text-success' },
  WITHHELD: { label: 'Withheld, not charged', icon: ShieldAlert, tone: 'text-warning' },
  FAILED: { label: 'Failed', icon: ShieldX, tone: 'text-destructive' },
  CANCELLED: { label: 'Cancelled', icon: Square, tone: 'text-muted-foreground' },
}

function isActive(status: AgentStatus) {
  return status === 'QUEUED' || status === 'RUNNING'
}

function NewRun({ workspaceId, onStarted }: { workspaceId: string; onStarted: (run: AgentRun) => void }) {
  const [documents, setDocuments] = useState<UserDocument[] | null>(null)
  const [chosen, setChosen] = useState<string[]>([])
  const [goal, setGoal] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api<UserDocument[]>(`/workspaces/${workspaceId}/documents`)
      .then((list) => setDocuments(list.filter((document) => document.status === 'READY')))
      .catch((failure: Error) => setError(failure.message))
  }, [workspaceId])

  async function start(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      onStarted(
        await api<AgentRun>(`/workspaces/${workspaceId}/agent-runs`, 'POST', {
          goal: goal.trim(),
          documentIds: chosen,
        }),
      )
    } catch (failure) {
      setError((failure as Error).message)
      setBusy(false)
    }
  }

  return (
    <div className="mx-auto w-full max-w-2xl px-4 py-10">
      <h1 className="font-display text-5xl">Research agent</h1>
      <p className="mt-2 text-sm text-muted-foreground">
        Describe a goal. The agent searches several times and writes a cited report: at most 8 steps and 3 minutes.
      </p>
      {documents?.length === 0 && (
        <div className="mt-6">
          <Notice tone="error">
            No document is ready yet.{' '}
            <Link to="/app/documents" className="font-medium underline">
              Upload one
            </Link>
            .
          </Notice>
        </div>
      )}
      <form onSubmit={start} className="mt-6 grid gap-4">
        <label className="grid gap-2 text-sm font-medium">
          Goal
          <textarea
            value={goal}
            maxLength={2000}
            rows={4}
            placeholder="Summarise the work experience and the main skills"
            onChange={(event) => setGoal(event.target.value)}
            className="resize-y rounded-lg border border-input bg-card p-3 font-normal"
          />
        </label>
        {documents && documents.length > 0 && (
          <fieldset className="grid max-h-56 gap-2 overflow-y-auto">
            <legend className="mb-2 text-sm font-medium">Documents, or none for all</legend>
            {documents.map((document) => (
              <label
                key={document.id}
                className="flex min-h-11 cursor-pointer items-center gap-3 rounded-xl border border-border bg-card px-3 text-sm has-checked:border-brand"
              >
                <input
                  type="checkbox"
                  checked={chosen.includes(document.id)}
                  onChange={(event) =>
                    setChosen((current) =>
                      event.target.checked ? [...current, document.id] : current.filter((id) => id !== document.id),
                    )
                  }
                  className="size-4 accent-(--brand)"
                />
                <span className="min-w-0 truncate">{document.fileName}</span>
              </label>
            ))}
          </fieldset>
        )}
        {error && <Notice tone="error">{error}</Notice>}
        <Button type="submit" size="lg" className="h-11" disabled={busy || !goal.trim() || !documents?.length}>
          {busy && <Loader2 className="animate-spin" aria-hidden />}
          Start research
        </Button>
      </form>
    </div>
  )
}

function Run({ runId }: { runId: string }) {
  const { workspaceId, refreshBalance } = useOutletContext<ShellContext>()
  const base = `/workspaces/${workspaceId}/agent-runs/${runId}`
  const [run, setRun] = useState<AgentRun | null>(null)
  const [steps, setSteps] = useState<AgentStep[]>([])
  const [source, setSource] = useState<Citation | null>(null)
  const [error, setError] = useState<string | null>(null)
  const active = run ? isActive(run.status) : false

  const reload = useCallback(() => {
    Promise.all([api<AgentRun>(base), api<AgentStep[]>(`${base}/steps`)])
      .then(([latest, done]) => {
        setRun(latest)
        setSteps(done)
        if (!isActive(latest.status)) refreshBalance()
      })
      .catch((failure: Error) => setError(failure.message))
  }, [base, refreshBalance])

  useEffect(reload, [reload])
  useLiveEvent('notification', reload)

  useEffect(() => {
    if (!active) return
    const timer = window.setInterval(reload, 2500)
    return () => window.clearInterval(timer)
  }, [active, reload])

  if (!run) {
    return error ? (
      <div className="p-4">
        <Notice tone="error">{error}</Notice>
      </div>
    ) : (
      <Loader2 className="m-auto size-6 animate-spin text-brand" aria-label="Loading" />
    )
  }
  const status = STATUS[run.status]

  return (
    <div className="flex min-h-0 flex-1">
      <div className="min-w-0 flex-1 overflow-y-auto">
        <div className="mx-auto grid w-full max-w-3xl gap-6 px-4 py-8">
          <header>
            <h1 className="font-display text-3xl break-words">{run.goal}</h1>
            <div className="mt-3 flex flex-wrap items-center gap-x-4 gap-y-2 font-mono text-xs" aria-live="polite">
              <span className={cn('flex items-center gap-1.5', status.tone)}>
                <status.icon className={cn('size-4', active && 'animate-spin')} aria-hidden />
                {status.label}
              </span>
              {run.confidence !== null && <span>confidence {Math.round(run.confidence * 100)}%</span>}
              {!active && <span>{run.credits} credits used</span>}
              {active && (
                <Button
                  variant="outline"
                  size="sm"
                  className="ml-auto"
                  onClick={() =>
                    api(`${base}/cancel`, 'POST')
                      .then(reload)
                      .catch((failure: Error) => setError(failure.message))
                  }
                >
                  <Square aria-hidden />
                  Cancel
                </Button>
              )}
            </div>
          </header>

          {error && <Notice tone="error">{error}</Notice>}

          <section aria-label="Steps">
            <h2 className="mb-3 text-sm font-semibold">Steps</h2>
            {steps.length === 0 ? (
              <p className="text-sm text-muted-foreground">{active ? 'Planning the first search.' : 'No steps.'}</p>
            ) : (
              <ol className="grid gap-2">
                {steps.map((step) => (
                  <motion.li
                    key={step.number}
                    initial={{ opacity: 0, x: -10 }}
                    animate={{ opacity: 1, x: 0 }}
                    className="flex flex-wrap items-center gap-x-3 gap-y-1 rounded-xl border border-border bg-card px-4 py-3 font-mono text-xs"
                  >
                    {step.tool === 'search_passages' ? (
                      <Search className="size-3.5 text-brand" aria-hidden />
                    ) : (
                      <Check className="size-3.5 text-brand" aria-hidden />
                    )}
                    <span>{step.tool}</span>
                    <span className="min-w-0 break-all text-muted-foreground">{step.arguments}</span>
                    <span className="ml-auto text-success">{step.outcome}</span>
                  </motion.li>
                ))}
              </ol>
            )}
          </section>

          {run.result && (
            <section aria-label="Report" className="rounded-2xl border border-border bg-card p-6">
              <h2 className="mb-3 text-sm font-semibold">Report</h2>
              <CitedText content={run.result} citations={run.citations} selected={source} onSelect={setSource} />
            </section>
          )}
          {run.failureReason && <Notice tone="error">{run.failureReason}</Notice>}
        </div>
      </div>
      {source && <SourcePanel source={source} workspaceId={workspaceId} onClose={() => setSource(null)} />}
    </div>
  )
}

export function AgentPage() {
  const { workspaceId } = useOutletContext<ShellContext>()
  const { runId } = useParams()
  const navigate = useNavigate()
  const [runs, setRuns] = useState<AgentRun[]>([])
  const [error, setError] = useState<string | null>(null)

  const reload = useCallback(() => {
    api<AgentRun[]>(`/workspaces/${workspaceId}/agent-runs`)
      .then(setRuns)
      .catch((failure: Error) => setError(failure.message))
  }, [workspaceId])

  useEffect(reload, [reload, runId])
  useLiveEvent('notification', reload)

  return (
    <div className="flex h-[calc(100dvh-4rem-3rem)] flex-col md:flex-row lg:h-[calc(100dvh-4rem)]">
      <nav
        aria-label="Research runs"
        className="flex shrink-0 gap-2 overflow-x-auto border-b border-border p-3 md:w-64 md:flex-col md:overflow-y-auto md:border-r md:border-b-0"
      >
        <Button asChild size="lg" className="shrink-0">
          <Link to="/app/agent">
            <Plus aria-hidden />
            New research
          </Link>
        </Button>
        {runs.map((run) => (
          <Link
            key={run.id}
            to={`/app/agent/${run.id}`}
            aria-current={run.id === runId ? 'page' : undefined}
            className="max-w-52 shrink-0 rounded-lg px-3 py-2 text-sm text-muted-foreground hover:bg-muted aria-[current=page]:bg-secondary aria-[current=page]:text-foreground md:max-w-none"
          >
            <span className="block truncate">{run.goal}</span>
            <span className={cn('font-mono text-[0.7rem]', STATUS[run.status].tone)}>{STATUS[run.status].label}</span>
          </Link>
        ))}
      </nav>
      <div className="flex min-h-0 min-w-0 flex-1 flex-col">
        {error && (
          <div className="p-4">
            <Notice tone="error">{error}</Notice>
          </div>
        )}
        {runId ? (
          <Run key={runId} runId={runId} />
        ) : (
          <div className="flex-1 overflow-y-auto">
            <NewRun workspaceId={workspaceId} onStarted={(run) => navigate(`/app/agent/${run.id}`)} />
          </div>
        )}
      </div>
    </div>
  )
}
