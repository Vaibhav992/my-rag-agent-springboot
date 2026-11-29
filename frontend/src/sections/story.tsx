import { Bell, FileUp, MessagesSquare, Quote, ScanText, ShieldCheck, TriangleAlert } from 'lucide-react'
import { motion, useScroll, useSpring } from 'motion/react'
import { useRef } from 'react'
import { Reveal, Section } from '@/components/motion'

const GUESSING = [
  'Sounds confident whether or not it knows',
  'Mixes your document with general knowledge',
  'Gives no page to check',
  'Charges you for wrong answers',
]

const GROUNDED = [
  'Says when your documents do not cover it',
  'Writes only from the passages it found',
  'Links each statement to a file and page',
  'Charges nothing for refused or withheld answers',
]

const STEPS = [
  {
    icon: FileUp,
    title: 'Upload',
    text: 'Your browser sends the PDF straight to private storage in parts. If the connection drops, it continues from the last finished part.',
    facts: ['PDF up to 200 MB', '16 MB parts', '1 GB per workspace'],
  },
  {
    icon: ScanText,
    title: 'Process',
    text: 'The file is read ten pages at a time in the background. Each passage keeps its page number and becomes searchable.',
    facts: ['Live percentage', 'Pause and resume', 'No work paid twice'],
  },
  {
    icon: MessagesSquare,
    title: 'Ask',
    text: 'Your question is matched against your own passages. If nothing is close enough, no model is called and nothing is charged.',
    facts: ['Follow-up questions', 'Memory stays in the chat', 'Choose documents'],
  },
  {
    icon: ShieldCheck,
    title: 'Verify',
    text: 'The draft is checked for citations, support and relevance before it reaches you. Below the line, it is withheld.',
    facts: ['Confidence score', 'Page citations', 'Report wrong answers'],
  },
]

export function Problem() {
  return (
    <Section
      id="problem"
      eyebrow="The problem"
      title={
        <>
          A fluent answer is <em>not</em> the same as a true one.
        </>
      }
      lead="General chatbots are built to reply. Research needs something that can also say no."
    >
      <div className="grid gap-5 md:grid-cols-2">
        {[
          { title: 'A chatbot that guesses', items: GUESSING, icon: TriangleAlert, tone: 'text-warning' },
          { title: 'An assistant that shows evidence', items: GROUNDED, icon: Quote, tone: 'text-success' },
        ].map((column, index) => (
          <Reveal key={column.title} delay={index * 0.1} className="rounded-2xl border border-border bg-card p-7">
            <h3 className="mb-5 flex items-center gap-3 text-lg font-semibold">
              <column.icon className={`size-5 ${column.tone}`} aria-hidden />
              {column.title}
            </h3>
            <ul className="grid gap-3.5">
              {column.items.map((item) => (
                <li key={item} className="flex gap-3 border-t border-border pt-3.5 text-sm text-muted-foreground">
                  <column.icon className={`mt-0.5 size-4 shrink-0 ${column.tone}`} aria-hidden />
                  {item}
                </li>
              ))}
            </ul>
          </Reveal>
        ))}
      </div>
    </Section>
  )
}

export function HowItWorks() {
  const list = useRef<HTMLOListElement>(null)
  const { scrollYProgress } = useScroll({ target: list, offset: ['start 70%', 'end 55%'] })
  const line = useSpring(scrollYProgress, { stiffness: 100, damping: 25 })

  return (
    <Section
      id="how-it-works"
      eyebrow="How it works"
      title="From a PDF to a checked answer in four steps."
      lead="Long work runs in the background. You can leave the page; a notification tells you when your document is ready."
      className="bg-muted/40"
    >
      <ol ref={list} className="relative grid gap-6 pl-12 sm:pl-16">
        <span aria-hidden className="absolute top-2 bottom-2 left-[1.1rem] w-px bg-border sm:left-[1.4rem]" />
        <motion.span
          aria-hidden
          style={{ scaleY: line }}
          className="absolute top-2 bottom-2 left-[1.1rem] w-px origin-top bg-brand sm:left-[1.4rem]"
        />
        {STEPS.map((step, index) => (
          <li key={step.title} className="relative">
            <span className="absolute top-6 -left-12 grid size-9 place-items-center rounded-full border border-border bg-background sm:-left-16 sm:size-11">
              <step.icon className="size-4 text-brand" aria-hidden />
            </span>
            <Reveal className="grid gap-5 rounded-2xl border border-border bg-card p-6 sm:p-8 lg:grid-cols-[1fr_auto]">
              <div>
                <p className="font-mono text-xs text-muted-foreground">Step {index + 1}</p>
                <h3 className="mt-1 font-display text-3xl">{step.title}</h3>
                <p className="mt-3 max-w-xl text-sm leading-relaxed text-muted-foreground">{step.text}</p>
              </div>
              <ul className="flex flex-wrap content-start gap-2 lg:w-48 lg:flex-col">
                {step.facts.map((fact) => (
                  <li key={fact} className="rounded-full border border-border px-3 py-1.5 font-mono text-xs">
                    {fact}
                  </li>
                ))}
              </ul>
            </Reveal>
          </li>
        ))}
      </ol>
      <Reveal className="mt-8 flex items-center gap-3 pl-12 text-sm text-muted-foreground sm:pl-16">
        <Bell className="size-4 text-brand" aria-hidden />
        Not on the app when processing finishes? You get an email.
      </Reveal>
    </Section>
  )
}
