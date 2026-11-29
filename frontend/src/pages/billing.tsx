import { CreditCard, KeyRound, Loader2 } from 'lucide-react'
import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { useOutletContext, useSearchParams } from 'react-router'
import type { ShellContext } from '@/components/app-shell'
import { formatNumber, formatTime, Panel, Table } from '@/components/data'
import { Notice } from '@/components/form'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { api } from '@/lib/api'
import { useLiveEvent } from '@/lib/live'
import type { ApiKey, Balance, CreditPack, LedgerEntry, Page, Purchase } from '@/lib/types'

const PROVIDERS = [
  { id: 'DEEPSEEK', name: 'DeepSeek', use: 'Answers and research' },
  { id: 'COHERE', name: 'Cohere', use: 'Indexing and search' },
] as const

const ENTRY: Record<LedgerEntry['type'], string> = {
  GRANT: 'Added',
  RESERVE: 'Held',
  REFUND: 'Returned',
  EXTRA_CHARGE: 'Extra charge',
}

function money(minor: number, currency: string) {
  return new Intl.NumberFormat('en-US', { style: 'currency', currency: currency.toUpperCase() }).format(minor / 100)
}

function ProviderKey({
  provider,
  saved,
  onChanged,
}: {
  provider: (typeof PROVIDERS)[number]
  saved?: ApiKey
  onChanged: () => void
}) {
  const [value, setValue] = useState('')
  const [error, setError] = useState<string | null>(null)
  const path = `/api-keys/${provider.id}`

  async function run(action: Promise<unknown>) {
    setError(null)
    try {
      await action
      setValue('')
      onChanged()
    } catch (failure) {
      setError((failure as Error).message)
    }
  }

  function save(event: FormEvent) {
    event.preventDefault()
    void run(api(path, 'PUT', { apiKey: value.trim() }))
  }

  return (
    <div className="rounded-xl border border-border p-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <p className="flex items-center gap-2 text-sm font-medium">
          <KeyRound className="size-4 text-brand" aria-hidden />
          {provider.name}
          <span className="font-normal text-muted-foreground">{provider.use}</span>
        </p>
        <span className="font-mono text-xs">
          {saved ? `Your key ending ${saved.lastFour}` : 'Using platform key, costs credits'}
        </span>
      </div>
      <form onSubmit={save} className="mt-3 flex flex-wrap gap-2">
        <Input
          type="password"
          autoComplete="off"
          aria-label={`${provider.name} API key`}
          placeholder={saved ? 'Paste a new key to replace it' : 'Paste your API key'}
          value={value}
          onChange={(event) => setValue(event.target.value)}
          className="h-10 min-w-0 flex-1 basis-56"
        />
        <Button type="submit" size="lg" disabled={value.trim().length < 16}>
          Save
        </Button>
        {saved && (
          <Button type="button" variant="outline" size="lg" onClick={() => void run(api(path, 'DELETE'))}>
            Remove
          </Button>
        )}
      </form>
      {error && <p className="mt-2 text-sm text-destructive">{error}</p>}
    </div>
  )
}

export function BillingPage() {
  const { refreshBalance } = useOutletContext<ShellContext>()
  const [params] = useSearchParams()
  const [balance, setBalance] = useState<Balance | null>(null)
  const [packs, setPacks] = useState<CreditPack[]>([])
  const [purchases, setPurchases] = useState<Purchase[]>([])
  const [ledger, setLedger] = useState<Page<LedgerEntry> | null>(null)
  const [size, setSize] = useState(10)
  const [keys, setKeys] = useState<ApiKey[]>([])
  const [buying, setBuying] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const checkout = params.get('checkout')

  const reload = useCallback(() => {
    Promise.all([
      api<Balance>('/credits'),
      api<CreditPack[]>('/billing/packs'),
      api<Purchase[]>('/billing/purchases'),
      api<Page<LedgerEntry>>(`/credits/ledger?size=${size}`),
      api<ApiKey[]>('/api-keys'),
    ])
      .then(([currentBalance, offered, bought, entries, saved]) => {
        setBalance(currentBalance)
        setPacks(offered)
        setPurchases(bought)
        setLedger(entries)
        setKeys(saved)
        refreshBalance()
      })
      .catch((failure: Error) => setError(failure.message))
  }, [size, refreshBalance])

  useEffect(reload, [reload])
  useLiveEvent('notification', reload)

  async function buy(packId: string) {
    setBuying(packId)
    setError(null)
    try {
      const session = await api<{ checkoutUrl: string }>('/billing/checkout', 'POST', { packId })
      window.location.assign(session.checkoutUrl)
    } catch (failure) {
      setError((failure as Error).message)
      setBuying(null)
    }
  }

  return (
    <div className="shell grid gap-5 py-10">
      <header>
        <h1 className="font-display text-5xl">Credits and keys</h1>
      </header>
      {checkout === 'success' && (
        <Notice tone="success">Payment received. Credits appear as soon as Stripe confirms it.</Notice>
      )}
      {checkout === 'cancelled' && <Notice tone="error">The checkout was cancelled. Nothing was charged.</Notice>}
      {error && <Notice tone="error">{error}</Notice>}

      <div className="grid gap-4 md:grid-cols-3">
        <div className="rounded-2xl border border-brand bg-card p-6">
          <p className="text-sm text-muted-foreground">Available</p>
          <p className="font-display text-6xl tabular-nums">{balance ? formatNumber(balance.available) : '...'}</p>
          <p className="font-mono text-xs text-muted-foreground">{balance?.reserved ?? 0} held for running work</p>
        </div>
        {packs.map((pack) => (
          <div key={pack.id} className="flex flex-col rounded-2xl border border-border bg-card p-6">
            <p className="text-sm font-semibold">{pack.name}</p>
            <p className="mt-2 font-display text-5xl">{money(pack.amountMinor, pack.currency)}</p>
            <Button size="lg" className="mt-5" disabled={buying !== null} onClick={() => void buy(pack.id)}>
              {buying === pack.id ? (
                <Loader2 className="animate-spin" aria-hidden />
              ) : (
                <CreditCard aria-hidden />
              )}
              Buy {formatNumber(pack.credits)} credits
            </Button>
          </div>
        ))}
      </div>

      <Panel title="Your own API keys">
        <p className="mb-4 text-sm text-muted-foreground">
          With your own key, that work costs no credits. Keys are stored encrypted and never shown again.
        </p>
        <div className="grid gap-3">
          {PROVIDERS.map((provider) => (
            <ProviderKey
              key={provider.id}
              provider={provider}
              saved={keys.find((key) => key.provider === provider.id)}
              onChanged={reload}
            />
          ))}
        </div>
      </Panel>

      <Panel title="Purchases">
        <Table
          columns={['When', 'Credits', 'Amount', 'Status']}
          empty="No purchases yet."
          rows={purchases.map((purchase) => [
            formatTime(purchase.createdAt),
            formatNumber(purchase.credits),
            money(purchase.amountMinor, purchase.currency),
            purchase.status.replace('_', ' ').toLowerCase(),
          ])}
        />
      </Panel>

      <Panel title="Credit history">
        <Table
          columns={['When', 'Change', 'Credits', 'Balance', 'Why']}
          empty="No history yet."
          rows={(ledger?.items ?? []).map((entry) => [
            formatTime(entry.createdAt),
            ENTRY[entry.type],
            entry.amount > 0 ? `+${formatNumber(entry.amount)}` : formatNumber(entry.amount),
            formatNumber(entry.balanceAfter),
            entry.description,
          ])}
        />
        {ledger && ledger.totalItems > ledger.items.length && size < 100 && (
          <Button variant="outline" size="lg" className="mt-4" onClick={() => setSize((value) => value + 30)}>
            Show more
          </Button>
        )}
      </Panel>
    </div>
  )
}
