export type Page<T> = { items: T[]; page: number; size: number; totalItems: number; totalPages: number }

export type Workspace = { id: string; name: string }

export type Balance = { available: number; reserved: number }

export type DocumentStatus = 'UPLOADING' | 'PROCESSING' | 'READY' | 'FAILED' | 'PAUSED_CREDITS' | 'PAUSED_QUOTA'

export type UserDocument = {
  id: string
  fileName: string
  sizeBytes: number
  status: DocumentStatus
  progressPercent: number
  pageCount: number | null
  chunkCount: number
  failureReason: string | null
  createdAt: string
}

export type DocumentProgress = Pick<
  UserDocument,
  'fileName' | 'status' | 'progressPercent' | 'chunkCount'
> & { documentId: string }

export type AppNotification = {
  id: string
  type: 'DOCUMENT_READY' | 'DOCUMENT_FAILED' | 'DOCUMENT_PAUSED' | 'AGENT_RUN_FINISHED' | 'CREDITS_PURCHASED'
  title: string
  message: string
  readAt: string | null
  createdAt: string
}

export type Chat = { id: string; title: string; documentIds: string[]; createdAt: string }

export type Citation = { number: number; documentId: string; fileName: string; page: number; excerpt: string }

export type AnswerStatus = 'DELIVERED' | 'REFUSED' | 'WITHHELD' | 'FAILED'

export type ChatMessage = {
  id: string
  role: 'USER' | 'ASSISTANT'
  status: AnswerStatus
  content: string
  citations: Citation[]
  confidence: number | null
  createdAt: string
}

export type Answer = { messageId: string; creditsCharged: number }

export type AnswerProgress = { chatId: string; stage: 'searching' | 'writing' | 'verifying' | 'done' }

export type AgentStatus = 'QUEUED' | 'RUNNING' | 'COMPLETED' | 'WITHHELD' | 'FAILED' | 'CANCELLED'

export type AgentRun = {
  id: string
  goal: string
  status: AgentStatus
  result: string | null
  citations: Citation[]
  failureReason: string | null
  confidence: number | null
  credits: number
  createdAt: string
}

export type AgentStep = { number: number; tool: string; arguments: string; outcome: string }

export type CreditPack = { id: string; name: string; credits: number; amountMinor: number; currency: string }

export type Purchase = {
  id: string
  credits: number
  amountMinor: number
  currency: string
  status: 'PENDING' | 'PAID' | 'EXPIRED' | 'NEEDS_ATTENTION'
  createdAt: string
}

export type LedgerEntry = {
  type: 'GRANT' | 'RESERVE' | 'REFUND' | 'EXTRA_CHARGE'
  amount: number
  balanceAfter: number
  description: string
  createdAt: string
}

export type ApiKey = { provider: 'DEEPSEEK' | 'COHERE'; lastFour: string }

export type AccountUser = {
  id: string
  email: string
  displayName: string
  role: 'USER' | 'ADMIN'
  status: 'ACTIVE' | 'DISABLED'
  emailVerified: boolean
  createdAt: string
}

export type AuditEntry = {
  id: string
  occurredAt: string
  actorEmail: string | null
  action: string
  targetType: string | null
  ipAddress: string | null
  details: Record<string, string>
}

export type AdminStats = {
  users: { total: number; joined: number; verified: number; disabled: number; asking: number }
  documents: Record<string, number>
  answers: {
    total: number
    delivered: number
    withheld: number
    refused: number
    reportedWrong: number
    averageConfidence: number | null
    averageLatencyMillis: number
  }
  agentRuns: Record<string, number>
  usage: {
    inputTokens: number
    outputTokens: number
    providerCostUsd: number
    platformCostUsd: number
    creditsCharged: number
  }
  purchases: { paid: number; creditsSold: number; amountMinor: number }
  daily: { date: string; answers: number; delivered: number }[]
}
