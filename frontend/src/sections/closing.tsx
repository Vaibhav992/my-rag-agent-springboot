import { ArrowRight, Check } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { Reveal, Section } from '@/components/motion'
import { Accordion, AccordionContent, AccordionItem, AccordionTrigger } from '@/components/ui/accordion'
import { Button } from '@/components/ui/button'
import { Slider } from '@/components/ui/slider'
import { CREDIT_PACKS, SIGNUP_CREDITS, TYPICAL_ANSWER_CREDITS } from '@/lib/content'
import { cn } from '@/lib/utils'

const PLANS = [
  {
    name: 'Own keys',
    price: '$0',
    detail: 'You pay your providers',
    points: ['Add DeepSeek and Cohere keys', 'No credits used', 'Same citations and checks'],
  },
  ...CREDIT_PACKS.map((pack, index) => ({
    name: pack.name,
    price: `$${pack.priceUsd}`,
    detail: `${pack.credits.toLocaleString('en-US')} credits`,
    points: [
      `About ${(pack.credits / TYPICAL_ANSWER_CREDITS).toLocaleString('en-US')} typical answers`,
      'Withheld and refused answers are free',
      index === 0 ? 'Indexing uses credits too' : '20 percent more credits per dollar',
    ],
  })),
]

const QUESTIONS = [
  {
    question: 'Can it answer from general knowledge?',
    answer:
      'It is instructed to write only from passages found in your documents, and the draft is checked against them. If they do not cover the question you get a refusal.',
  },
  {
    question: 'Can it still be wrong?',
    answer:
      'Yes. The checks lower the risk but a model can misread a passage and the verifier can miss it. That is why every statement has a page you can open, and why you can report an answer.',
  },
  {
    question: 'Which files work?',
    answer:
      'Text PDFs up to 200 MB and 2,000 pages. Scanned pages that are only images are not supported yet.',
  },
  {
    question: 'What is a credit?',
    answer: `The unit used when our provider keys do the work. A typical answer costs about ${TYPICAL_ANSWER_CREDITS} credits; long documents cost more to index. New accounts get ${SIGNUP_CREDITS} after verifying their email.`,
  },
  {
    question: 'Where does my data go?',
    answer:
      'Files are kept in private object storage and text in our database. Document text is sent to Cohere to index it, and questions with the matching passages are sent to DeepSeek to answer and verify.',
  },
  {
    question: 'Does it remember me across chats?',
    answer: 'No. Context stays inside one chat or one agent run.',
  },
  {
    question: 'Are payments real?',
    answer: 'Not at the moment. Checkout runs in Stripe test mode, so no real money is taken.',
  },
]

export function Pricing() {
  const [answers, setAnswers] = useState(300)
  const credits = answers * TYPICAL_ANSWER_CREDITS
  const suggestion =
    credits <= SIGNUP_CREDITS ? 'your free credits' : (CREDIT_PACKS.find((pack) => credits <= pack.credits)?.name ?? 'more than one pack')

  return (
    <Section
      id="pricing"
      eyebrow="Pricing"
      title="Pay for answers, not for months."
      lead={`Start with ${SIGNUP_CREDITS} free credits. Top up when you need to, or use your own keys. Payments are in test mode.`}
      className="bg-muted/40"
    >
      <div className="grid gap-4 md:grid-cols-3">
        {PLANS.map((plan, index) => (
          <Reveal
            key={plan.name}
            delay={index * 0.08}
            className={cn(
              'flex flex-col rounded-2xl border bg-card p-7',
              index === 1 ? 'border-brand shadow-xl shadow-brand/10' : 'border-border',
            )}
          >
            <h3 className="text-sm font-semibold">{plan.name}</h3>
            <p className="mt-4 font-display text-6xl">{plan.price}</p>
            <p className="mt-1 font-mono text-xs text-muted-foreground">{plan.detail}</p>
            <ul className="mt-7 mb-8 grid gap-3 text-sm">
              {plan.points.map((point) => (
                <li key={point} className="flex gap-2.5">
                  <Check className="mt-0.5 size-4 shrink-0 text-success" aria-hidden />
                  {point}
                </li>
              ))}
            </ul>
            <Button asChild size="lg" variant={index === 1 ? 'default' : 'outline'} className="mt-auto h-11">
              <Link to="/register">Create account</Link>
            </Button>
          </Reveal>
        ))}
      </div>

      <Reveal className="mt-4 grid gap-8 rounded-2xl border border-border bg-card p-7 lg:grid-cols-[1.4fr_1fr] lg:items-center">
        <div>
          <p className="mb-6 flex justify-between text-sm">
            <span>Questions you expect to ask</span>
            <span className="font-mono tabular-nums">{answers.toLocaleString('en-US')}</span>
          </p>
          <Slider
            value={[answers]}
            onValueChange={([value]) => setAnswers(value)}
            min={25}
            max={3000}
            step={25}
            aria-label="Questions you expect to ask"
          />
        </div>
        <p className="text-sm leading-relaxed text-muted-foreground" aria-live="polite">
          About <strong className="text-foreground">{credits.toLocaleString('en-US')} credits</strong>, covered by{' '}
          <strong className="text-foreground">{suggestion}</strong>. An estimate that leaves out indexing.
        </p>
      </Reveal>
    </Section>
  )
}

export function Faq() {
  return (
    <Section id="faq" eyebrow="Questions" title="Straight answers." lead="Including the ones about what it cannot do.">
      <Accordion type="single" collapsible className="max-w-3xl">
        {QUESTIONS.map((item) => (
          <AccordionItem key={item.question} value={item.question}>
            <AccordionTrigger className="cursor-pointer py-5 text-base">{item.question}</AccordionTrigger>
            <AccordionContent className="pb-5 text-base leading-relaxed text-muted-foreground">
              {item.answer}
            </AccordionContent>
          </AccordionItem>
        ))}
      </Accordion>
    </Section>
  )
}

export function CallToAction() {
  return (
    <section aria-labelledby="cta-title" className="pb-24">
      <div className="shell">
        <Reveal className="relative overflow-hidden rounded-3xl border border-border bg-card px-6 py-20 text-center">
          <div aria-hidden className="absolute inset-0 grid-paper" />
          <div
            aria-hidden
            className="absolute bottom-[-12rem] left-1/2 h-80 w-[36rem] -translate-x-1/2 animate-drift rounded-full bg-brand/25 blur-[110px]"
          />
          <div className="relative">
            <h2 id="cta-title" className="mx-auto max-w-2xl font-display text-5xl leading-none sm:text-7xl">
              Bring a PDF. Ask it something <em className="marker">hard</em>.
            </h2>
            <Button asChild size="lg" className="mt-9 h-12 px-7 text-base">
              <Link to="/register">
                Start free
                <ArrowRight aria-hidden />
              </Link>
            </Button>
          </div>
        </Reveal>
      </div>
    </section>
  )
}
