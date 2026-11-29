import { CircleAlert, Eye, EyeOff, Loader2, MailCheck, Quote } from 'lucide-react'
import { motion } from 'motion/react'
import { useId, useState, type ComponentProps, type ReactNode } from 'react'
import { Logo, ThemeToggle } from '@/components/layout'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'

export function AuthLayout({ title, lead, children }: { title: string; lead: string; children: ReactNode }) {
  return (
    <div className="grid min-h-dvh lg:grid-cols-2">
      <aside className="relative hidden overflow-hidden border-r border-border bg-muted/40 p-12 lg:flex lg:flex-col lg:justify-between">
        <div aria-hidden className="absolute inset-0 grid-paper" />
        <div
          aria-hidden
          className="absolute top-1/3 left-1/4 size-96 animate-drift rounded-full bg-brand/20 blur-[110px]"
        />
        <div className="relative">
          <Logo />
        </div>
        <figure className="relative max-w-md">
          <Quote className="mb-6 size-8 text-brand" aria-hidden />
          <blockquote className="font-display text-5xl leading-[1.05]">
            Show the page, or <em className="marker">say you cannot</em>.
          </blockquote>
          <figcaption className="mt-6 text-sm text-muted-foreground">The one rule every answer follows.</figcaption>
        </figure>
        <p className="relative font-mono text-xs text-muted-foreground">
          Page citations. Confidence checks. Private workspaces.
        </p>
      </aside>

      <main className="flex flex-col px-5 py-5">
        <div className="flex items-center justify-between">
          <div className="lg:invisible">
            <Logo />
          </div>
          <ThemeToggle />
        </div>
        <motion.div
          initial={{ opacity: 0, y: 16 }}
          animate={{ opacity: 1, y: 0 }}
          className="m-auto w-full max-w-sm py-10"
        >
          <h1 className="font-display text-5xl leading-none">{title}</h1>
          <p className="mt-3 text-sm text-muted-foreground">{lead}</p>
          <div className="mt-8 grid gap-5">{children}</div>
        </motion.div>
      </main>
    </div>
  )
}

type FieldProps = ComponentProps<typeof Input> & { label: string; error?: string; hint?: string }

export function Field({ label, error, hint, type, ...props }: FieldProps) {
  const id = useId()
  const [visible, setVisible] = useState(false)
  const secret = type === 'password'

  return (
    <div className="grid gap-2">
      <Label htmlFor={id}>{label}</Label>
      <div className="relative">
        <Input
          id={id}
          type={secret && visible ? 'text' : type}
          aria-invalid={Boolean(error)}
          aria-describedby={error || hint ? `${id}-note` : undefined}
          className="h-11 pr-11"
          {...props}
        />
        {secret && (
          <Button
            type="button"
            variant="ghost"
            size="icon-lg"
            className="absolute top-1 right-1"
            onClick={() => setVisible((value) => !value)}
            aria-label={visible ? 'Hide password' : 'Show password'}
          >
            {visible ? <EyeOff aria-hidden /> : <Eye aria-hidden />}
          </Button>
        )}
      </div>
      {(error || hint) && (
        <p id={`${id}-note`} className={error ? 'text-sm text-destructive' : 'text-xs text-muted-foreground'}>
          {error ?? hint}
        </p>
      )}
    </div>
  )
}

export function SubmitButton({ busy, children }: { busy: boolean; children: ReactNode }) {
  return (
    <Button type="submit" size="lg" className="h-11 w-full" disabled={busy} aria-busy={busy}>
      {busy && <Loader2 className="animate-spin" aria-hidden />}
      {children}
    </Button>
  )
}

export function Notice({ tone, children }: { tone: 'error' | 'success'; children: ReactNode }) {
  const Icon = tone === 'error' ? CircleAlert : MailCheck
  return (
    <div
      role={tone === 'error' ? 'alert' : 'status'}
      className="flex gap-3 rounded-xl border border-border bg-card p-4 text-sm"
    >
      <Icon
        className={`mt-0.5 size-4 shrink-0 ${tone === 'error' ? 'text-destructive' : 'text-success'}`}
        aria-hidden
      />
      <div>{children}</div>
    </div>
  )
}
