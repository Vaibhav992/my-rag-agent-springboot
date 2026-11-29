import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from 'react'
import { api, ApiError } from '@/lib/api'

export const MAX_FILE_BYTES = 200 * 1024 * 1024

const PARALLEL_PARTS = 3
const ATTEMPTS = 3

type Plan = { documentId: string; partSize: number; partCount: number }

export type Upload = {
  key: string
  workspaceId: string
  documentId?: string
  fileName: string
  percent: number
  error?: string
}

type Uploads = {
  uploads: Upload[]
  version: number
  start: (workspaceId: string, file: File) => void
  cancel: (key: string) => void
  dismiss: (key: string) => void
}

const UploadContext = createContext<Uploads | null>(null)

function storageKey(workspaceId: string, file: File) {
  return `upload:${workspaceId}:${file.name}:${file.size}:${file.lastModified}`
}

function readPlan(key: string): Plan | null {
  try {
    return JSON.parse(localStorage.getItem(key) ?? 'null') as Plan | null
  } catch {
    return null
  }
}

function writePlan(key: string, plan: Plan | null) {
  try {
    if (plan) localStorage.setItem(key, JSON.stringify(plan))
    else localStorage.removeItem(key)
  } catch {
    return
  }
}

function put(url: string, body: Blob, signal: AbortSignal, onProgress: (loaded: number) => void) {
  return new Promise<void>((resolve, reject) => {
    const request = new XMLHttpRequest()
    const abort = () => request.abort()
    signal.addEventListener('abort', abort)
    request.upload.onprogress = (event) => onProgress(event.loaded)
    request.onload = () =>
      request.status >= 200 && request.status < 300 ? resolve() : reject(new Error('Storage refused a part'))
    request.onerror = () => reject(new Error('The connection dropped during the upload'))
    request.onabort = () => reject(new DOMException('Cancelled', 'AbortError'))
    request.onloadend = () => signal.removeEventListener('abort', abort)
    request.open('PUT', url)
    request.send(body)
  })
}

async function findOrStart(workspaceId: string, file: File, key: string) {
  const base = `/workspaces/${workspaceId}/documents`
  const saved = readPlan(key)
  if (saved) {
    try {
      const parts = await api<{ partNumber: number }[]>(`${base}/${saved.documentId}/parts`)
      return { plan: saved, stored: new Set(parts.map((part) => part.partNumber)) }
    } catch (error) {
      if (!(error instanceof ApiError) || ![404, 409].includes(error.status)) throw error
      writePlan(key, null)
    }
  }
  const plan = await api<Plan>(base, 'POST', { fileName: file.name, sizeBytes: file.size })
  writePlan(key, plan)
  return { plan, stored: new Set<number>() }
}

async function transfer(
  workspaceId: string,
  file: File,
  signal: AbortSignal,
  report: (change: Partial<Upload>) => void,
) {
  const key = storageKey(workspaceId, file)
  const { plan, stored } = await findOrStart(workspaceId, file, key)
  const base = `/workspaces/${workspaceId}/documents/${plan.documentId}`
  report({ documentId: plan.documentId })

  const slice = (part: number) => file.slice((part - 1) * plan.partSize, part * plan.partSize)
  const loaded = new Map<number, number>([...stored].map((part) => [part, slice(part).size]))
  const progress = () => {
    const bytes = [...loaded.values()].reduce((sum, value) => sum + value, 0)
    report({ percent: Math.min(99, Math.floor((bytes / file.size) * 100)) })
  }
  const queue = Array.from({ length: plan.partCount }, (_, index) => index + 1).filter((part) => !stored.has(part))
  progress()

  async function send(part: number) {
    for (let attempt = 1; ; attempt++) {
      try {
        const [target] = await api<{ url: string }[]>(`${base}/part-urls`, 'POST', { partNumbers: [part] })
        await put(target.url, slice(part), signal, (bytes) => {
          loaded.set(part, bytes)
          progress()
        })
        return
      } catch (error) {
        if (signal.aborted || attempt === ATTEMPTS) throw error
        loaded.set(part, 0)
        await new Promise((resolve) => window.setTimeout(resolve, attempt * 1500))
      }
    }
  }

  let failed = false
  async function worker() {
    for (let part = queue.shift(); part !== undefined && !failed && !signal.aborted; part = queue.shift()) {
      await send(part).catch((error: unknown) => {
        failed = true
        throw error
      })
    }
  }

  await Promise.all(Array.from({ length: PARALLEL_PARTS }, worker))
  signal.throwIfAborted()
  try {
    await api(`${base}/complete`, 'POST')
  } catch (error) {
    if (error instanceof ApiError && error.status === 422) writePlan(key, null)
    throw error
  }
  writePlan(key, null)
}

export function UploadProvider({ children }: { children: ReactNode }) {
  const [uploads, setUploads] = useState<Upload[]>([])
  const [version, setVersion] = useState(0)
  const running = useRef(new Map<string, { controller: AbortController; file: File }>())

  const dismiss = useCallback((key: string) => {
    setUploads((current) => current.filter((upload) => upload.key !== key))
  }, [])

  const start = useCallback(
    (workspaceId: string, file: File) => {
      const key = storageKey(workspaceId, file)
      if (running.current.has(key)) return

      const controller = new AbortController()
      running.current.set(key, { controller, file })
      setUploads((current) => [
        ...current.filter((upload) => upload.key !== key),
        { key, workspaceId, fileName: file.name, percent: 0 },
      ])
      const report = (change: Partial<Upload>) => {
        setUploads((current) => current.map((upload) => (upload.key === key ? { ...upload, ...change } : upload)))
        if (change.documentId) setVersion((value) => value + 1)
      }

      const invalid = !file.name.toLowerCase().endsWith('.pdf')
        ? 'Only PDF files can be uploaded'
        : file.size > MAX_FILE_BYTES
          ? 'Files can be at most 200 MB'
          : file.size === 0
            ? 'This file is empty'
            : null
      const work = invalid ? Promise.reject(new Error(invalid)) : transfer(workspaceId, file, controller.signal, report)

      work
        .then(() => dismiss(key))
        .catch((error: Error) => {
          controller.abort()
          if (error.name !== 'AbortError') report({ error: error.message })
        })
        .finally(() => {
          running.current.delete(key)
          setVersion((value) => value + 1)
        })
    },
    [dismiss],
  )

  const cancel = useCallback(
    (key: string) => {
      const upload = uploads.find((item) => item.key === key)
      running.current.get(key)?.controller.abort()
      dismiss(key)
      writePlan(key, null)
      if (upload?.documentId) {
        api(`/workspaces/${upload.workspaceId}/documents/${upload.documentId}`, 'DELETE')
          .catch(() => undefined)
          .finally(() => setVersion((value) => value + 1))
      }
    },
    [uploads, dismiss],
  )

  const busy = uploads.some((upload) => !upload.error)

  useEffect(() => {
    if (!busy) return
    const warn = (event: BeforeUnloadEvent) => event.preventDefault()
    window.addEventListener('beforeunload', warn)
    return () => window.removeEventListener('beforeunload', warn)
  }, [busy])

  useEffect(() => {
    const active = running.current
    return () => active.forEach((upload) => upload.controller.abort())
  }, [])

  const value = useMemo(() => ({ uploads, version, start, cancel, dismiss }), [uploads, version, start, cancel, dismiss])

  return <UploadContext value={value}>{children}</UploadContext>
}

export function useUploads() {
  const context = useContext(UploadContext)
  if (!context) throw new Error('useUploads needs an UploadProvider')
  return context
}
