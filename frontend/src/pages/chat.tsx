import { ArrowUp, Check, Flag, Loader2, Plus, ShieldAlert, ShieldCheck, ShieldX } from 'lucide-react'
import { motion } from 'motion/react'
import { useCallback, useEffect, useRef, useState, type FormEvent, type KeyboardEvent } from 'react'
import { Link, useNavigate, useOutletContext, useParams } from 'react-router'
import type { ShellContext } from '@/components/app-shell'
import { CitedText, SourcePanel } from '@/components/cited'
import { Notice } from '@/components/form'
import { Button } from '@/components/ui/button'
import { api } from '@/lib/api'
import { useLiveEvent } from '@/lib/live'
import type { Answer, AnswerProgress, Chat, ChatMessage, Citation, UserDocument } from '@/lib/types'
import { cn } from '@/lib/utils'
import { ConfirmButton } from '@/pages/documents'

const STAGES = ['searching', 'writing', 'verifying'] as const

const OUTCOMES = {
  DELIVERED: { icon: ShieldCheck, label: 'Verified', tone: 'text-success' },
  WITHHELD: { icon: ShieldAlert, label: 'Withheld, not charged', tone: 'text-warning' },
  REFUSED: { icon: ShieldX, label: 'Not found in your documents', tone: 'text-destructive' },
  FAILED: { icon: ShieldX, label: 'Failed', tone: 'text-destructive' },
}

type Pending = { question: string; stage: AnswerProgress['stage']; earlier: number }

function NewChat({ workspaceId, onCreated }: { workspaceId: string; onCreated: (chat: Chat) => void }) {
  const [documents, setDocuments] = useState<UserDocument[] | null>(null)
  const [chosen, setChosen] = useState<string[]>([])
  const [title, setTitle] = useState('')
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api<UserDocument[]>(`/workspaces/${workspaceId}/documents`)
      .then((list) => setDocuments(list.filter((document) => document.status === 'READY')))
      .catch((failure: Error) => setError(failure.message))
  }, [workspaceId])

  async function create(event: FormEvent) {
    event.preventDefault()
    setError(null)
    try {
      onCreated(
        await api<Chat>(`/workspaces/${workspaceId}/chats`, 'POST', {
          title: title.trim() || 'New chat',
          documentIds: chosen,
        }),
      )
    } catch (failure) {
      setError((failure as Error).message)
    }
  }

  return (
    <div className="m-auto w-full max-w-lg px-4 py-10">
      <h1 className="font-display text-5xl">New chat</h1>
      <p className="mt-2 text-sm text-muted-foreground">
        Choose the documents to ask, or choose none to search everything that is ready.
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
      <form onSubmit={create} className="mt-6 grid gap-4">
        <label className="grid gap-2 text-sm font-medium">
          Name
          <input
            value={title}
            maxLength={150}
            placeholder="New chat"
            onChange={(event) => setTitle(event.target.value)}
            className="h-11 rounded-lg border border-input bg-card px-3 font-normal"
          />
        </label>
        {documents && documents.length > 0 && (
          <fieldset className="grid max-h-64 gap-2 overflow-y-auto">
            <legend className="mb-2 text-sm font-medium">Documents</legend>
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
        <Button type="submit" size="lg" className="h-11" disabled={!documents?.length}>
          Start chat
        </Button>
      </form>
    </div>
  )
}

function Answered({
  message,
  selected,
  onSelect,
  onFlag,
}: {
  message: ChatMessage
  selected: Citation | null
  onSelect: (citation: Citation) => void
  onFlag: () => Promise<void>
}) {
  const [flagged, setFlagged] = useState(false)
  const outcome = OUTCOMES[message.status]

  return (
    <article className="rounded-2xl border border-border bg-card p-5">
      <CitedText content={message.content} citations={message.citations} selected={selected} onSelect={onSelect} />
      <footer className="mt-4 flex flex-wrap items-center gap-x-4 gap-y-2 border-t border-border pt-3 font-mono text-xs">
        <span className={cn('flex items-center gap-1.5', outcome.tone)}>
          <outcome.icon className="size-4" aria-hidden />
          {outcome.label}
        </span>
        {message.confidence !== null && <span>confidence {Math.round(message.confidence * 100)}%</span>}
        <Button
          variant="ghost"
          size="sm"
          className="ml-auto"
          disabled={flagged}
          onClick={() => void onFlag().then(() => setFlagged(true))}
        >
          {flagged ? <Check aria-hidden /> : <Flag aria-hidden />}
          {flagged ? 'Reported' : 'Report as wrong'}
        </Button>
      </footer>
    </article>
  )
}

function Conversation({ chat, onDelete }: { chat: Chat; onDelete: () => void }) {
  const { workspaceId, refreshBalance } = useOutletContext<ShellContext>()
  const base = `/workspaces/${workspaceId}/chats/${chat.id}`
  const [messages, setMessages] = useState<ChatMessage[] | null>(null)
  const [pending, setPending] = useState<Pending | null>(null)
  const [draft, setDraft] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [source, setSource] = useState<Citation | null>(null)
  const [charged, setCharged] = useState<number | null>(null)
  const end = useRef<HTMLDivElement>(null)

  const reload = useCallback(
    () =>
      api<ChatMessage[]>(`${base}/messages`)
        .then(setMessages)
        .catch((failure: Error) => setError(failure.message)),
    [base],
  )

  useEffect(() => {
    void reload()
  }, [reload])

  useEffect(() => {
    end.current?.scrollIntoView({ block: 'end' })
  }, [messages, pending])

  useLiveEvent<AnswerProgress>('answer-progress', (progress) => {
    if (progress.chatId !== chat.id) return
    if (progress.stage === 'done') void reload()
    else setPending((current) => current && { ...current, stage: progress.stage })
  })

  async function ask() {
    const question = draft.trim()
    if (!question || pending) return
    setError(null)
    setCharged(null)
    setDraft('')
    setPending({ question, stage: 'searching', earlier: messages?.length ?? 0 })
    try {
      const answer = await api<Answer>(`${base}/messages`, 'POST', { question })
      setCharged(answer.creditsCharged)
      await reload()
    } catch (failure) {
      setError((failure as Error).message)
      setDraft(question)
    } finally {
      setPending(null)
      refreshBalance()
    }
  }

  function keyDown(event: KeyboardEvent) {
    if (event.key === 'Enter' && !event.shiftKey && !event.nativeEvent.isComposing) {
      event.preventDefault()
      void ask()
    }
  }

  const saved = pending !== null && (messages?.length ?? 0) > pending.earlier

  return (
    <div className="flex min-h-0 flex-1">
      <section className="flex min-w-0 flex-1 flex-col" aria-label={chat.title}>
        <header className="flex items-center justify-between gap-3 border-b border-border px-4 py-2">
          <div className="min-w-0">
            <h1 className="truncate font-semibold">{chat.title}</h1>
            <p className="font-mono text-xs text-muted-foreground">
              {chat.documentIds.length ? `${chat.documentIds.length} selected documents` : 'All ready documents'}
            </p>
          </div>
          <ConfirmButton
            label="Delete chat"
            title="Delete this chat?"
            description="Its messages are removed. Your documents stay."
            onConfirm={onDelete}
          />
        </header>

        <div className="flex-1 overflow-y-auto" aria-live="polite">
          <div className="mx-auto grid w-full max-w-3xl gap-4 px-4 py-6">
            {messages === null && !error && (
              <Loader2 className="mx-auto size-6 animate-spin text-brand" aria-label="Loading" />
            )}
            {messages?.length === 0 && !pending && (
              <p className="py-16 text-center font-display text-3xl text-muted-foreground">
                Ask something your documents can answer.
              </p>
            )}
            {messages?.map((message) =>
              message.role === 'USER' ? (
                <p
                  key={message.id}
                  className="ml-auto max-w-[85%] rounded-2xl rounded-br-sm bg-secondary px-4 py-2.5 text-sm break-words whitespace-pre-wrap"
                >
                  {message.content}
                </p>
              ) : (
                <Answered
                  key={message.id}
                  message={message}
                  selected={source}
                  onSelect={setSource}
                  onFlag={() =>
                    api<void>(`${base}/messages/${message.id}/flag`, 'POST').catch((failure: Error) => {
                      setError(failure.message)
                      throw failure
                    })
                  }
                />
              ),
            )}
            {pending && !saved && (
              <>
                <p className="ml-auto max-w-[85%] rounded-2xl rounded-br-sm bg-secondary px-4 py-2.5 text-sm break-words whitespace-pre-wrap">
                  {pending.question}
                </p>
                <motion.ol
                  initial={{ opacity: 0, y: 8 }}
                  animate={{ opacity: 1, y: 0 }}
                  className="flex flex-wrap gap-2"
                  aria-label="Answer progress"
                >
                  {STAGES.map((stage, index) => {
                    const active = STAGES.indexOf(pending.stage as (typeof STAGES)[number])
                    return (
                      <li
                        key={stage}
                        aria-current={index === active ? 'step' : undefined}
                        className={cn(
                          'flex items-center gap-1.5 rounded-full border px-3 py-1.5 font-mono text-xs capitalize',
                          index <= active ? 'border-brand' : 'border-border text-muted-foreground',
                        )}
                      >
                        {index < active && <Check className="size-3 text-success" aria-hidden />}
                        {index === active && <Loader2 className="size-3 animate-spin" aria-hidden />}
                        {stage}
                      </li>
                    )
                  })}
                </motion.ol>
              </>
            )}
            {charged !== null && !pending && (
              <p className="font-mono text-xs text-muted-foreground">
                {charged === 0 ? 'No credits used.' : `${charged} credits used.`}
              </p>
            )}
            {error && <Notice tone="error">{error}</Notice>}
            <div ref={end} />
          </div>
        </div>

        <form
          onSubmit={(event) => {
            event.preventDefault()
            void ask()
          }}
          className="border-t border-border p-3"
        >
          <div className="mx-auto flex max-w-3xl items-end gap-2 rounded-2xl border border-input bg-card p-2 focus-within:border-ring">
            <textarea
              aria-label="Your question"
              value={draft}
              maxLength={2000}
              rows={2}
              placeholder="Ask about your documents"
              onChange={(event) => setDraft(event.target.value)}
              onKeyDown={keyDown}
              className="max-h-40 min-h-12 flex-1 resize-none bg-transparent px-2 py-1.5 text-sm outline-none"
            />
            <Button
              type="submit"
              size="icon-lg"
              aria-label="Send question"
              disabled={!draft.trim() || pending !== null}
            >
              <ArrowUp aria-hidden />
            </Button>
          </div>
        </form>
      </section>

      {source && <SourcePanel source={source} workspaceId={workspaceId} onClose={() => setSource(null)} />}
    </div>
  )
}

export function ChatPage() {
  const { workspaceId } = useOutletContext<ShellContext>()
  const { chatId } = useParams()
  const navigate = useNavigate()
  const [chats, setChats] = useState<Chat[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const base = `/workspaces/${workspaceId}/chats`
  const current = chats?.find((chat) => chat.id === chatId)

  useEffect(() => {
    api<Chat[]>(base)
      .then(setChats)
      .catch((failure: Error) => setError(failure.message))
  }, [base, chatId])

  async function remove(id: string) {
    try {
      await api(`${base}/${id}`, 'DELETE')
      setChats((list) => list?.filter((chat) => chat.id !== id) ?? null)
      navigate('/app/chats')
    } catch (failure) {
      setError((failure as Error).message)
    }
  }

  return (
    <div className="flex h-[calc(100dvh-4rem-3rem)] flex-col md:flex-row lg:h-[calc(100dvh-4rem)]">
      <nav
        aria-label="Chats"
        className="flex shrink-0 gap-2 overflow-x-auto border-b border-border p-3 md:w-64 md:flex-col md:overflow-y-auto md:border-r md:border-b-0"
      >
        <Button asChild size="lg" className="shrink-0">
          <Link to="/app/chats">
            <Plus aria-hidden />
            New chat
          </Link>
        </Button>
        {chats?.map((chat) => (
          <Link
            key={chat.id}
            to={`/app/chats/${chat.id}`}
            aria-current={chat.id === chatId ? 'page' : undefined}
            className="max-w-52 shrink-0 truncate rounded-lg px-3 py-2.5 text-sm text-muted-foreground hover:bg-muted aria-[current=page]:bg-secondary aria-[current=page]:text-foreground md:max-w-none"
          >
            {chat.title}
          </Link>
        ))}
      </nav>

      <div className="flex min-h-0 min-w-0 flex-1 flex-col">
        {error && (
          <div className="p-4">
            <Notice tone="error">{error}</Notice>
          </div>
        )}
        {!chatId ? (
          <div className="flex flex-1 overflow-y-auto">
            <NewChat workspaceId={workspaceId} onCreated={(chat) => navigate(`/app/chats/${chat.id}`)} />
          </div>
        ) : current ? (
          <Conversation key={current.id} chat={current} onDelete={() => void remove(current.id)} />
        ) : (
          chats && <p className="m-auto text-sm text-muted-foreground">This chat was not found.</p>
        )}
      </div>
    </div>
  )
}
