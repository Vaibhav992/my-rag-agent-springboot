import {
  Bell,
  Bot,
  Check,
  Coins,
  FileText,
  Gauge,
  KeyRound,
  Layers,
  Lock,
  Quote,
  RotateCcw,
  Search,
  ShieldAlert,
  ShieldCheck,
  ShieldX,
} from 'lucide-react'
import { AnimatePresence, motion } from 'motion/react'
import { useState } from 'react'
import { Reveal, Section, useLoopingStep } from '@/components/motion'
import { Slider } from '@/components/ui/slider'
import { CONFIDENCE_THRESHOLD } from '@/lib/content'
import { cn } from '@/lib/utils'

const FEATURES = [
  {
    icon: Quote,
    title: 'Citations with page numbers',
    text: 'Each number opens the passage it points to, with the file name and page.',
    wide: true,
  },
  { icon: Gauge, title: 'Confidence on every answer', text: 'A second model scores the draft before delivery.' },
  { icon: RotateCcw, title: 'Resumable uploads', text: 'A dropped connection costs you one part, not the file.' },
  { icon: Bot, title: 'Research agent', text: 'Searches several times and writes a cited report.', wide: true },
  { icon: Layers, title: 'Workspaces', text: 'Keep projects apart. Search never crosses the line.' },
  { icon: KeyRound, title: 'Your own keys', text: 'Add DeepSeek or Cohere keys and pay the provider directly.' },
  { icon: Bell, title: 'Notifications', text: 'Progress in the app, email when you are away.' },
  { icon: Coins, title: 'Predictable cost', text: 'Credits are held first and charged only for delivered work.' },
]

const PAGES = [
  {
    number: 1,
    page: 8,
    claim: 'The warranty covers parts for 24 months',
    before: 'Section 4. Coverage.',
    marked: 'Parts are covered for twenty four months from the delivery date.',
    after: 'Labour is described separately in section 5.',
  },
  {
    number: 2,
    page: 9,
    claim: 'labour is covered for 12 months',
    before: 'Section 5. Labour.',
    marked: 'Labour costs are covered during the first twelve months.',
    after: 'Travel expenses are not included.',
  },
  {
    number: 3,
    page: 14,
    claim: 'water damage is excluded',
    before: 'Section 9. Exclusions.',
    marked: 'Damage caused by liquid is not covered under any plan.',
    after: 'Claims must be filed within thirty days.',
  },
]

const VERDICTS = {
  delivered: {
    icon: ShieldCheck,
    label: 'Delivered',
    tone: 'text-success',
    text: 'The answer is shown with its citations and charged.',
  },
  withheld: {
    icon: ShieldAlert,
    label: 'Withheld',
    tone: 'text-warning',
    text: 'You are asked to rephrase. The draft is not shown and nothing is charged.',
  },
  refused: {
    icon: ShieldX,
    label: 'Refused before scoring',
    tone: 'text-destructive',
    text: 'When nothing in your documents is close enough, no model is called, there is no score and nothing is charged.',
  },
}

const AGENT_STEPS = [
  { tool: 'search_passages', detail: '"termination notice period"', result: '6 passages' },
  { tool: 'search_passages', detail: '"early exit penalty"', result: '4 passages' },
  { tool: 'read_page', detail: 'agreement.pdf, page 22', result: '2 passages' },
  { tool: 'verify', detail: 'citations and confidence', result: 'passed' },
]

export function Features() {
  return (
    <Section
      id="features"
      eyebrow="Features"
      title="Everything a careful reader would ask for."
      lead="Built around one rule: show where it came from, or do not show it."
    >
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {FEATURES.map((feature, index) => (
          <Reveal
            key={feature.title}
            delay={(index % 3) * 0.07}
            whileHover={{ y: -4 }}
            className={cn(
              'group relative overflow-hidden rounded-2xl border border-border bg-card p-6',
              feature.wide && 'lg:col-span-2',
            )}
          >
            <div
              aria-hidden
              className="absolute -top-16 -right-16 size-40 rounded-full bg-brand/15 opacity-0 blur-3xl transition-opacity duration-500 group-hover:opacity-100"
            />
            <feature.icon className="mb-8 size-6 text-brand" aria-hidden />
            <h3 className="font-semibold">{feature.title}</h3>
            <p className="mt-2 max-w-md text-sm leading-relaxed text-muted-foreground">{feature.text}</p>
          </Reveal>
        ))}
      </div>
    </Section>
  )
}

export function Citations() {
  const [selected, setSelected] = useState(1)
  const source = PAGES.find((page) => page.number === selected) ?? PAGES[0]

  return (
    <Section
      id="citations"
      eyebrow="Citations"
      title={
        <>
          Press a number. <em>Read the source.</em>
        </>
      }
      lead="Try it with this sample warranty. In the product, every citation leads to the passage it came from."
      className="bg-muted/40"
    >
      <div className="grid gap-5 lg:grid-cols-2">
        <Reveal className="rounded-2xl border border-border bg-card p-7">
          <p className="mb-5 font-mono text-xs text-muted-foreground">Answer</p>
          <p className="font-display text-3xl leading-snug sm:text-4xl">
            {PAGES.map((page) => (
              <span key={page.number}>
                <span className={cn('transition-colors', selected === page.number && 'marker')}>{page.claim}</span>
                <button
                  type="button"
                  onClick={() => setSelected(page.number)}
                  aria-pressed={selected === page.number}
                  aria-label={`Show source ${page.number}, page ${page.page}`}
                  className={cn(
                    'mx-1 inline-grid size-8 cursor-pointer place-items-center rounded-lg border align-middle font-mono text-sm transition-colors',
                    selected === page.number
                      ? 'border-highlight bg-highlight text-highlight-foreground'
                      : 'border-border hover:border-brand',
                  )}
                >
                  {page.number}
                </button>
                {page.number < PAGES.length ? ', ' : '.'}
              </span>
            ))}
          </p>
        </Reveal>

        <Reveal delay={0.1} className="min-h-72 rounded-2xl border border-border bg-card p-7">
          <AnimatePresence mode="wait">
            <motion.article
              key={source.number}
              initial={{ opacity: 0, x: 16 }}
              animate={{ opacity: 1, x: 0 }}
              exit={{ opacity: 0, x: -16 }}
              transition={{ duration: 0.2 }}
              aria-live="polite"
            >
              <p className="mb-6 flex items-center justify-between font-mono text-xs text-muted-foreground">
                <span className="flex items-center gap-2">
                  <FileText className="size-3.5" aria-hidden />
                  warranty.pdf
                </span>
                <span>page {source.page}</span>
              </p>
              <div className="grid gap-3 leading-relaxed">
                <p className="text-muted-foreground">{source.before}</p>
                <p>
                  <span className="marker">{source.marked}</span>
                </p>
                <p className="text-muted-foreground">{source.after}</p>
              </div>
            </motion.article>
          </AnimatePresence>
        </Reveal>
      </div>
    </Section>
  )
}

export function Confidence() {
  const [score, setScore] = useState(92)
  const verdict = score >= CONFIDENCE_THRESHOLD * 100 ? 'delivered' : 'withheld'
  const shown = VERDICTS[verdict]

  return (
    <Section
      id="confidence"
      eyebrow="The confidence gate"
      title="Not sure enough? You will not see it."
      lead="Move the slider to see what happens to an answer. The score is a second model's judgement, not a guarantee, so the citations remain yours to check."
    >
      <div className="grid gap-5 lg:grid-cols-[1.2fr_1fr]">
        <Reveal className="rounded-2xl border border-border bg-card p-7 sm:p-9">
          <div className="flex items-end justify-between">
            <p className="text-sm text-muted-foreground">Example score</p>
            <p className={cn('font-display text-7xl tabular-nums', shown.tone)}>{(score / 100).toFixed(2)}</p>
          </div>
          <div className="relative mt-8">
            <Slider value={[score]} onValueChange={([value]) => setScore(value)} max={100} aria-label="Example score" />
            <span
              aria-hidden
              className="absolute -top-3 h-9 w-px bg-foreground/60"
              style={{ left: `${CONFIDENCE_THRESHOLD * 100}%` }}
            />
          </div>
          <p className="mt-4 text-right font-mono text-xs text-muted-foreground">
            Delivery line {CONFIDENCE_THRESHOLD.toFixed(2)}
          </p>
          <div className="mt-8 grid gap-3 border-t border-border pt-6 text-sm sm:grid-cols-3">
            {['Supported by the sources', 'Answers the question', 'Cites correctly'].map((check) => (
              <p key={check} className="flex items-start gap-2">
                <Check className="mt-0.5 size-4 shrink-0 text-brand" aria-hidden />
                {check}
              </p>
            ))}
          </div>
          <p className="mt-3 text-xs text-muted-foreground">The lowest of the three becomes the score.</p>
        </Reveal>

        <div className="grid content-start gap-3" aria-live="polite">
          {Object.entries(VERDICTS).map(([key, item]) => (
            <div
              key={key}
              className={cn(
                'rounded-2xl border p-5 transition-all duration-300',
                key === verdict ? 'border-brand bg-card shadow-lg shadow-brand/10' : 'border-border opacity-55',
              )}
            >
              <p className="flex items-center gap-2.5 font-semibold">
                <item.icon className={cn('size-5', item.tone)} aria-hidden />
                {item.label}
                {key === verdict && <span className="ml-auto font-mono text-xs text-brand">current</span>}
              </p>
              <p className="mt-2 text-sm leading-relaxed text-muted-foreground">{item.text}</p>
            </div>
          ))}
        </div>
      </div>
    </Section>
  )
}

export function Agent() {
  const { ref, step } = useLoopingStep(AGENT_STEPS.length + 2, 1400)

  return (
    <Section
      id="agent"
      eyebrow="Research agent"
      title="Give it a goal. Watch every step."
      lead="For questions that need more than one search. It can only read your documents, and it works inside hard limits."
      className="bg-muted/40"
    >
      <div ref={ref} className="grid gap-5 lg:grid-cols-[1fr_1.1fr]">
        <Reveal className="grid content-start gap-4">
          {[
            { icon: Search, title: 'Read-only tools', text: 'Search, list documents and read a page. Nothing is changed.' },
            { icon: Gauge, title: 'Hard limits', text: 'At most 8 tool calls and 3 minutes per run. Cancel any time.' },
            { icon: Lock, title: 'Same checks', text: 'The report is verified like a chat answer. If withheld, it is free.' },
          ].map((item) => (
            <div key={item.title} className="flex gap-4 rounded-2xl border border-border bg-card p-5">
              <item.icon className="mt-0.5 size-5 shrink-0 text-brand" aria-hidden />
              <div>
                <h3 className="font-semibold">{item.title}</h3>
                <p className="mt-1 text-sm text-muted-foreground">{item.text}</p>
              </div>
            </div>
          ))}
        </Reveal>
        <Reveal delay={0.1} className="rounded-2xl border border-border bg-card p-5 font-mono text-xs sm:p-7">
          <p className="mb-5 font-sans text-sm font-medium">Goal: how can we end the agreement early?</p>
          <ol className="grid gap-2.5">
            {AGENT_STEPS.map((item, index) => (
              <motion.li
                key={item.detail}
                animate={{ opacity: step >= index ? 1 : 0.2, x: step >= index ? 0 : -8 }}
                className="flex flex-wrap items-center gap-x-3 gap-y-1 rounded-xl border border-border bg-background px-4 py-3"
              >
                <span className="text-brand">{item.tool}</span>
                <span className="text-muted-foreground">{item.detail}</span>
                <span className="ml-auto text-success">{step > index ? item.result : 'working'}</span>
              </motion.li>
            ))}
          </ol>
          <motion.p
            animate={{ opacity: step >= AGENT_STEPS.length ? 1 : 0.15 }}
            className="mt-4 rounded-xl bg-secondary px-4 py-3.5 font-sans text-sm leading-relaxed"
          >
            Either side may end the agreement with 60 days' written notice [1]. Leaving in the first year adds a fee [2].
          </motion.p>
          <p className="mt-3 text-muted-foreground">Sample run for illustration.</p>
        </Reveal>
      </div>
    </Section>
  )
}
