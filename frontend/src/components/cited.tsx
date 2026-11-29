import { Download, FileText, X } from 'lucide-react'
import { motion } from 'motion/react'
import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { api } from '@/lib/api'
import type { Citation } from '@/lib/types'
import { cn } from '@/lib/utils'

export function CitedText({
  content,
  citations,
  selected,
  onSelect,
}: {
  content: string
  citations: Citation[]
  selected: Citation | null
  onSelect: (citation: Citation) => void
}) {
  const pieces = content.split(/(\[\d{1,3}(?:\s*,\s*\d{1,3})*])/g)

  return (
    <p className="leading-relaxed break-words whitespace-pre-wrap">
      {pieces.map((piece, index) => {
        if (index % 2 === 0) return piece
        return piece
          .slice(1, -1)
          .split(',')
          .map((value) => {
            const citation = citations.find((item) => item.number === Number(value))
            if (!citation) return `[${value.trim()}]`
            return (
              <button
                key={`${index}-${citation.number}`}
                type="button"
                onClick={() => onSelect(citation)}
                aria-label={`Source ${citation.number}: ${citation.fileName}, page ${citation.page}`}
                aria-pressed={selected === citation}
                className={cn(
                  'mx-0.5 inline-grid h-6 min-w-6 cursor-pointer place-items-center rounded-md px-1 align-text-top font-mono text-xs font-semibold transition-colors',
                  selected === citation
                    ? 'bg-highlight text-highlight-foreground'
                    : 'bg-secondary hover:bg-highlight hover:text-highlight-foreground',
                )}
              >
                {citation.number}
              </button>
            )
          })
      })}
    </p>
  )
}

export function SourcePanel({
  source,
  workspaceId,
  onClose,
}: {
  source: Citation
  workspaceId: string
  onClose: () => void
}) {
  const [error, setError] = useState<string | null>(null)

  async function openFile() {
    setError(null)
    try {
      const link = await api<{ url: string }>(
        `/workspaces/${workspaceId}/documents/${source.documentId}/download-url`,
      )
      window.location.assign(link.url)
    } catch (failure) {
      setError((failure as Error).message)
    }
  }

  return (
    <motion.aside
      key={`${source.documentId}-${source.page}-${source.number}`}
      initial={{ opacity: 0, x: 24 }}
      animate={{ opacity: 1, x: 0 }}
      aria-label={`Source ${source.number}`}
      className="fixed inset-x-0 bottom-0 z-50 max-h-[70dvh] overflow-y-auto rounded-t-2xl border border-border bg-card p-5 shadow-2xl lg:static lg:z-auto lg:max-h-none lg:w-96 lg:shrink-0 lg:rounded-none lg:border-y-0 lg:border-r-0 lg:shadow-none"
    >
      <div className="flex items-start justify-between gap-3">
        <p className="flex min-w-0 items-center gap-2 text-sm font-medium">
          <FileText className="size-4 shrink-0 text-brand" aria-hidden />
          <span className="truncate">{source.fileName}</span>
        </p>
        <Button variant="ghost" size="icon-sm" aria-label="Close source" onClick={onClose}>
          <X aria-hidden />
        </Button>
      </div>
      <p className="mt-1 font-mono text-xs text-muted-foreground">
        Source {source.number}, page {source.page}
      </p>
      <blockquote className="mt-5 border-l-4 border-highlight pl-4 text-sm leading-relaxed break-words whitespace-pre-wrap">
        {source.excerpt}
      </blockquote>
      <Button variant="outline" size="lg" className="mt-6" onClick={() => void openFile()}>
        <Download aria-hidden />
        Download the file
      </Button>
      {error && <p className="mt-2 text-sm text-destructive">{error}</p>}
    </motion.aside>
  )
}
