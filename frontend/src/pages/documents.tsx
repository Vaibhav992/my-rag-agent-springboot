import { Download, FileText, Loader2, MessagesSquare, RotateCcw, Trash2, UploadCloud } from 'lucide-react'
import { motion } from 'motion/react'
import { AlertDialog } from 'radix-ui'
import { useCallback, useEffect, useState, type DragEvent } from 'react'
import { useNavigate, useOutletContext } from 'react-router'
import type { ShellContext } from '@/components/app-shell'
import { Notice } from '@/components/form'
import { Button } from '@/components/ui/button'
import { api } from '@/lib/api'
import { useLiveEvent } from '@/lib/live'
import type { Chat, DocumentProgress, DocumentStatus, UserDocument } from '@/lib/types'
import { useUploads } from '@/lib/uploads'
import { cn } from '@/lib/utils'

const STATUS: Record<DocumentStatus, { label: string; tone: string }> = {
  UPLOADING: { label: 'Waiting for upload', tone: 'text-muted-foreground' },
  PROCESSING: { label: 'Processing', tone: 'text-brand' },
  READY: { label: 'Ready', tone: 'text-success' },
  FAILED: { label: 'Failed', tone: 'text-destructive' },
  PAUSED_CREDITS: { label: 'Paused: credits', tone: 'text-warning' },
  PAUSED_QUOTA: { label: 'Paused: limit reached', tone: 'text-warning' },
}

const RESUMABLE: DocumentStatus[] = ['FAILED', 'PAUSED_CREDITS', 'PAUSED_QUOTA']

function size(bytes: number) {
  return bytes < 1024 * 1024 ? `${Math.ceil(bytes / 1024)} KB` : `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

export function ConfirmButton({
  label,
  title,
  description,
  onConfirm,
}: {
  label: string
  title: string
  description: string
  onConfirm: () => void
}) {
  return (
    <AlertDialog.Root>
      <AlertDialog.Trigger asChild>
        <Button variant="ghost" size="icon-lg" aria-label={label}>
          <Trash2 aria-hidden />
        </Button>
      </AlertDialog.Trigger>
      <AlertDialog.Portal>
        <AlertDialog.Overlay className="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm" />
        <AlertDialog.Content className="fixed top-1/2 left-1/2 z-50 w-[min(26rem,calc(100vw-2rem))] -translate-x-1/2 -translate-y-1/2 rounded-2xl border border-border bg-popover p-6 text-popover-foreground shadow-2xl">
          <AlertDialog.Title className="text-lg font-semibold">{title}</AlertDialog.Title>
          <AlertDialog.Description className="mt-2 text-sm break-words text-muted-foreground">
            {description}
          </AlertDialog.Description>
          <div className="mt-6 flex justify-end gap-2">
            <AlertDialog.Cancel asChild>
              <Button variant="outline" size="lg">
                Keep it
              </Button>
            </AlertDialog.Cancel>
            <AlertDialog.Action asChild>
              <Button variant="destructive" size="lg" onClick={onConfirm}>
                Delete
              </Button>
            </AlertDialog.Action>
          </div>
        </AlertDialog.Content>
      </AlertDialog.Portal>
    </AlertDialog.Root>
  )
}

export function DocumentsPage() {
  const { workspaceId } = useOutletContext<ShellContext>()
  const { uploads, version, start } = useUploads()
  const [documents, setDocuments] = useState<UserDocument[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [dragging, setDragging] = useState(false)
  const navigate = useNavigate()
  const base = `/workspaces/${workspaceId}/documents`
  const processing = documents?.some((document) => document.status === 'PROCESSING') ?? false

  const reload = useCallback(() => {
    api<UserDocument[]>(base)
      .then(setDocuments)
      .catch((failure: Error) => setError(failure.message))
  }, [base])

  useEffect(reload, [reload, version])

  useEffect(() => {
    if (!processing) return
    const timer = window.setInterval(reload, 10_000)
    return () => window.clearInterval(timer)
  }, [processing, reload])

  useLiveEvent('connected', reload)
  useLiveEvent('notification', reload)
  useLiveEvent<DocumentProgress>('document-progress', (progress) => {
    setDocuments(
      (current) =>
        current?.map((document) =>
          document.id === progress.documentId
            ? {
                ...document,
                status: progress.status,
                progressPercent: progress.progressPercent,
                chunkCount: progress.chunkCount,
              }
            : document,
        ) ?? null,
    )
  })

  function run(action: Promise<unknown>) {
    setError(null)
    action.then(reload).catch((failure: Error) => setError(failure.message))
  }

  function add(files: FileList | null) {
    Array.from(files ?? []).forEach((file) => start(workspaceId, file))
  }

  function drop(event: DragEvent) {
    event.preventDefault()
    setDragging(false)
    add(event.dataTransfer.files)
  }

  async function ask(document: UserDocument) {
    const chat = await api<Chat>(`/workspaces/${workspaceId}/chats`, 'POST', {
      title: document.fileName.slice(0, 150),
      documentIds: [document.id],
    })
    navigate(`/app/chats/${chat.id}`)
  }

  async function download(id: string) {
    const link = await api<{ url: string }>(`${base}/${id}/download-url`)
    window.location.assign(link.url)
  }

  return (
    <div className="shell py-10">
      <h1 className="font-display text-5xl">Documents</h1>
      <p className="mt-2 text-sm text-muted-foreground">
        Text PDFs up to 200 MB. Processing continues if you leave this page.
      </p>

      <label
        onDragOver={(event) => {
          event.preventDefault()
          setDragging(true)
        }}
        onDragLeave={() => setDragging(false)}
        onDrop={drop}
        className={cn(
          'mt-8 flex cursor-pointer flex-col items-center gap-3 rounded-2xl border-2 border-dashed px-6 py-12 text-center transition-colors focus-within:border-ring',
          dragging ? 'border-brand bg-brand/10' : 'border-border hover:border-brand/60',
        )}
      >
        <span className="grid size-12 place-items-center rounded-xl bg-highlight text-highlight-foreground">
          <UploadCloud className="size-6" aria-hidden />
        </span>
        <span className="font-medium">Drop PDFs here, or choose files</span>
        <span className="text-xs text-muted-foreground">
          Interrupted? Choose the same file again and it continues.
        </span>
        <input
          type="file"
          accept="application/pdf,.pdf"
          multiple
          className="sr-only"
          onChange={(event) => {
            add(event.target.files)
            event.target.value = ''
          }}
        />
      </label>

      {error && (
        <div className="mt-6">
          <Notice tone="error">{error}</Notice>
        </div>
      )}

      {documents === null ? (
        !error && <Loader2 className="mx-auto mt-12 size-6 animate-spin text-brand" aria-label="Loading" />
      ) : documents.length === 0 ? (
        <p className="mt-12 text-center text-sm text-muted-foreground">No documents in this workspace yet.</p>
      ) : (
        <ul className="mt-8 grid gap-3">
          {documents.map((document) => {
            const status = STATUS[document.status]
            const sending = uploads.some((upload) => upload.documentId === document.id && !upload.error)
            return (
              <motion.li
                key={document.id}
                layout
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                className="rounded-2xl border border-border bg-card p-4 sm:p-5"
              >
                <div className="flex flex-wrap items-center gap-x-4 gap-y-2">
                  <FileText className="size-5 shrink-0 text-brand" aria-hidden />
                  <div className="min-w-0 flex-1 basis-48">
                    <p className="truncate font-medium">{document.fileName}</p>
                    <p className="font-mono text-xs text-muted-foreground">
                      {size(document.sizeBytes)}
                      {document.pageCount ? `, ${document.pageCount} pages` : ''}
                    </p>
                  </div>
                  <span className={cn('font-mono text-xs', status.tone)}>
                    {sending ? 'Uploading' : status.label}
                    {document.status === 'PROCESSING' && ` ${document.progressPercent}%`}
                  </span>
                  <div className="ml-auto flex items-center gap-1">
                    {document.status === 'READY' && (
                      <Button size="lg" onClick={() => run(ask(document))}>
                        <MessagesSquare aria-hidden />
                        Ask
                      </Button>
                    )}
                    {RESUMABLE.includes(document.status) && (
                      <Button
                        variant="outline"
                        size="lg"
                        onClick={() => run(api(`${base}/${document.id}/resume`, 'POST'))}
                      >
                        <RotateCcw aria-hidden />
                        Resume
                      </Button>
                    )}
                    {document.status !== 'UPLOADING' && document.status !== 'FAILED' && (
                      <Button
                        variant="ghost"
                        size="icon-lg"
                        aria-label={`Download ${document.fileName}`}
                        onClick={() => run(download(document.id))}
                      >
                        <Download aria-hidden />
                      </Button>
                    )}
                    <ConfirmButton
                      label={`Delete ${document.fileName}`}
                      title="Delete this document?"
                      description={`${document.fileName} and its search data are removed. This cannot be undone.`}
                      onConfirm={() => run(api(`${base}/${document.id}`, 'DELETE'))}
                    />
                  </div>
                </div>
                {document.status === 'PROCESSING' && (
                  <div
                    role="progressbar"
                    aria-label={`Processing ${document.fileName}`}
                    aria-valuenow={document.progressPercent}
                    aria-valuemin={0}
                    aria-valuemax={100}
                    className="mt-3 h-1.5 overflow-hidden rounded-full bg-muted"
                  >
                    <motion.div
                      className="h-full origin-left rounded-full bg-brand"
                      initial={false}
                      animate={{ scaleX: Math.max(document.progressPercent, 3) / 100 }}
                    />
                  </div>
                )}
                {document.failureReason && <p className="mt-3 text-sm text-muted-foreground">{document.failureReason}</p>}
              </motion.li>
            )
          })}
        </ul>
      )}
    </div>
  )
}
