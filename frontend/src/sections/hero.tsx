import { ArrowRight, Check, FileText, Pause, Play, Search, ShieldCheck } from 'lucide-react'
import { AnimatePresence, motion } from 'motion/react'
import { Link } from 'react-router'
import { Reveal, useLoopingStep } from '@/components/motion'
import { Button } from '@/components/ui/button'
import { SIGNUP_CREDITS } from '@/lib/content'
import { cn } from '@/lib/utils'

const STAGES = ['Searching', 'Writing', 'Verifying', 'Delivered']

const PROMISES = [
  'Every statement cites a page',
  'Weak answers are withheld',
  'Your documents stay yours',
  'Bring your own keys for free',
]

function Cite({ number, active }: { number: number; active: boolean }) {
  return (
    <motion.span
      animate={{ scale: active ? 1 : 0.6, opacity: active ? 1 : 0 }}
      className="mx-0.5 inline-grid size-5 place-items-center rounded bg-highlight align-text-top font-mono text-[0.7rem] font-semibold text-highlight-foreground"
    >
      {number}
    </motion.span>
  )
}

function AnswerDemo() {
  const { ref, step, paused, setPaused, reduced } = useLoopingStep(STAGES.length + 2, 1500)
  const stage = Math.min(step, STAGES.length - 1)
  const written = step >= 1
  const delivered = step >= 3

  return (
    <div ref={ref} className="relative rounded-2xl border border-border bg-card shadow-2xl shadow-brand/10">
      <div className="flex items-center justify-between border-b border-border px-4 py-3">
        <span className="flex items-center gap-2 font-mono text-xs text-muted-foreground">
          <FileText className="size-3.5" aria-hidden />
          reactor-manual.pdf
        </span>
        {!reduced && (
          <Button
            variant="ghost"
            size="icon-sm"
            onClick={() => setPaused(!paused)}
            aria-label={paused ? 'Play the demonstration' : 'Pause the demonstration'}
          >
            {paused ? <Play aria-hidden /> : <Pause aria-hidden />}
          </Button>
        )}
      </div>

      <div className="grid gap-4 p-4 sm:p-6">
        <p className="ml-auto max-w-[85%] rounded-2xl rounded-br-sm bg-secondary px-4 py-2.5 text-sm">
          How is the reactor cooled, and when is it inspected?
        </p>

        <ol className="flex flex-wrap gap-2" aria-label="Answer progress">
          {STAGES.map((name, index) => (
            <li
              key={name}
              className={cn(
                'flex items-center gap-1.5 rounded-full border px-2.5 py-1 font-mono text-[0.7rem] transition-colors',
                index <= stage ? 'border-brand/50 text-foreground' : 'border-border text-muted-foreground',
              )}
            >
              {index < stage || delivered ? (
                <Check className="size-3 text-success" aria-hidden />
              ) : (
                <Search className="size-3" aria-hidden />
              )}
              {name}
            </li>
          ))}
        </ol>

        <div className="min-h-24 text-[0.95rem] leading-relaxed">
          <AnimatePresence mode="wait">
            {written ? (
              <motion.p key="answer" initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0 }}>
                The reactor is cooled by liquid sodium
                <Cite number={1} active={step >= 2} />. The turbine hall is inspected every spring
                <Cite number={2} active={step >= 2} />.
              </motion.p>
            ) : (
              <motion.div key="loading" exit={{ opacity: 0 }} className="grid gap-2.5" aria-hidden>
                {[92, 78, 56].map((width) => (
                  <div key={width} className="h-3 animate-pulse rounded bg-muted" style={{ width: `${width}%` }} />
                ))}
              </motion.div>
            )}
          </AnimatePresence>
        </div>

        <div className="grid gap-2 sm:grid-cols-2">
          {[
            { number: 1, page: 12, text: 'Primary cooling uses liquid sodium.' },
            { number: 2, page: 47, text: 'Turbine hall inspection takes place each spring.' },
          ].map((source) => (
            <motion.figure
              key={source.number}
              animate={{ opacity: step >= 2 ? 1 : 0.25, y: step >= 2 ? 0 : 6 }}
              className="rounded-xl border border-border bg-background p-3"
            >
              <figcaption className="mb-1 font-mono text-[0.7rem] text-muted-foreground">
                [{source.number}] page {source.page}
              </figcaption>
              <blockquote className="text-xs leading-relaxed">
                <span className="marker">{source.text}</span>
              </blockquote>
            </motion.figure>
          ))}
        </div>

        <motion.div
          animate={{ opacity: delivered ? 1 : 0.3 }}
          className="flex items-center gap-3 rounded-xl border border-border px-3 py-2.5"
        >
          <ShieldCheck className="size-4 text-success" aria-hidden />
          <span className="text-xs">Confidence</span>
          <div className="h-1.5 flex-1 overflow-hidden rounded-full bg-muted">
            <motion.div
              className="h-full origin-left rounded-full bg-success"
              animate={{ scaleX: delivered ? 0.95 : 0 }}
              transition={{ duration: 0.8, ease: 'easeOut' }}
            />
          </div>
          <span className="font-mono text-xs">{delivered ? '0.95' : '...'}</span>
        </motion.div>
      </div>
      <p className="sr-only">Illustration with sample data: a cited answer with two sources and a confidence of 0.95.</p>
    </div>
  )
}

export function Hero() {
  return (
    <section className="relative overflow-hidden pt-14 pb-10 sm:pt-24">
      <div aria-hidden className="pointer-events-none absolute inset-0 grid-paper" />
      <div
        aria-hidden
        className="pointer-events-none absolute -top-40 left-1/2 h-[34rem] w-[34rem] -translate-x-1/2 animate-drift rounded-full bg-brand/20 blur-[120px]"
      />
      <div className="relative shell grid items-center gap-14 lg:grid-cols-[1.05fr_1fr]">
        <div>
          <Reveal>
            <p className="mb-6 inline-flex items-center gap-2 rounded-full border border-border bg-card px-3 py-1.5 font-mono text-xs">
              <span className="size-1.5 rounded-full bg-success" aria-hidden />
              Research assistant for your own documents
            </p>
          </Reveal>
          <Reveal delay={0.08}>
            <h1 className="font-display text-[3.4rem] leading-[0.98] sm:text-7xl lg:text-[5.4rem]">
              Answers you can <em className="marker">check</em>, page by page.
            </h1>
          </Reveal>
          <Reveal delay={0.16}>
            <p className="mt-7 max-w-xl text-lg leading-relaxed text-muted-foreground">
              Upload your PDFs and ask. Each answer cites the exact pages it came from and is checked before you see
              it. If your documents do not support an answer, you are told that instead of being given a guess.
            </p>
          </Reveal>
          <Reveal delay={0.24} className="mt-9 flex flex-wrap gap-3">
            <Button asChild size="lg" className="h-12 px-6 text-base">
              <Link to="/register">
                Start with {SIGNUP_CREDITS} free credits
                <ArrowRight aria-hidden />
              </Link>
            </Button>
            <Button asChild variant="outline" size="lg" className="h-12 px-6 text-base">
              <a href="#how-it-works">See how it works</a>
            </Button>
          </Reveal>
        </div>
        <Reveal delay={0.2}>
          <AnswerDemo />
        </Reveal>
      </div>

      <ul className="relative shell mt-16 grid gap-px overflow-hidden sm:grid-cols-2 lg:grid-cols-4">
        {PROMISES.map((promise, index) => (
          <li key={promise}>
            <Reveal delay={index * 0.07} className="flex items-center gap-2.5 border-t border-border py-4 text-sm">
              <Check className="size-4 text-success" aria-hidden />
              {promise}
            </Reveal>
          </li>
        ))}
      </ul>
    </section>
  )
}
