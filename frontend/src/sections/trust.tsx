import { Activity, BellRing, Check, EyeOff, FileLock2, GraduationCap, KeyRound, Scale, ScrollText, Users, Wrench } from 'lucide-react'
import { motion } from 'motion/react'
import { Reveal, Section, useLoopingStep } from '@/components/motion'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'

const PROGRESS = [0, 18, 37, 55, 74, 92, 100]

const PROTECTIONS = [
  {
    icon: Users,
    title: 'Separated workspaces',
    text: 'Every request checks membership. Another account asking for your document is told it does not exist.',
  },
  {
    icon: KeyRound,
    title: 'Encrypted API keys',
    text: 'Keys are sealed with AES-256-GCM and a key per record. After saving, only the last four characters are shown.',
  },
  {
    icon: FileLock2,
    title: 'Short-lived file links',
    text: 'Files live in private storage. Your browser gets a link for one file that expires within minutes.',
  },
  {
    icon: ScrollText,
    title: 'Append-only audit log',
    text: 'Sign-ins, uploads, deletions and admin actions are recorded and cannot be edited.',
  },
]

const ADMIN_NUMBERS = [
  'Accounts and active users',
  'Answers delivered, withheld and refused',
  'Answers reported as wrong',
  'Average confidence and response time',
  'Tokens, cost and credits',
  'Documents and agent runs by status',
]

const AUDIENCES = [
  {
    value: 'students',
    label: 'Students',
    icon: GraduationCap,
    title: 'Study from your own course material',
    questions: ['How does the chapter define osmosis?', 'Which pages discuss the 1991 reforms?'],
  },
  {
    value: 'researchers',
    label: 'Researchers',
    icon: Activity,
    title: 'Move through a stack of papers',
    questions: ['What sample size did this study use?', 'Which limitations do the authors admit?'],
  },
  {
    value: 'legal',
    label: 'Legal and policy',
    icon: Scale,
    title: 'Find the clause and cite it',
    questions: ['What is the notice period?', 'Where is liability capped?'],
  },
  {
    value: 'engineering',
    label: 'Engineering',
    icon: Wrench,
    title: 'Ask the manual instead of scrolling it',
    questions: ['What torque does the flange need?', 'How often is the filter replaced?'],
  },
]

export function LiveProgress() {
  const { ref, step } = useLoopingStep(PROGRESS.length + 1, 1100)
  const percent = PROGRESS[Math.min(step, PROGRESS.length - 1)]
  const ready = percent === 100

  return (
    <Section
      id="progress"
      eyebrow="Large files"
      title="Close the tab. We will tell you when it is ready."
      lead="A long document can take minutes. The work continues on the server, page by page, and you always see how far it is."
    >
      <div ref={ref} className="grid items-center gap-5 lg:grid-cols-2">
        <Reveal className="rounded-2xl border border-border bg-card p-7">
          <p className="flex justify-between font-mono text-xs">
            <span>annual-report.pdf</span>
            <span className="tabular-nums">{percent}%</span>
          </p>
          <div
            role="progressbar"
            aria-label="Sample processing progress"
            aria-valuenow={percent}
            aria-valuemin={0}
            aria-valuemax={100}
            className="mt-3 h-2.5 overflow-hidden rounded-full bg-muted"
          >
            <motion.div
              className="h-full origin-left rounded-full bg-brand"
              animate={{ scaleX: percent / 100 }}
              transition={{ duration: 0.7 }}
            />
          </div>
          <p className="mt-4 text-sm text-muted-foreground">
            {ready ? 'Ready. You can chat with it now.' : 'Reading, splitting and indexing pages.'}
          </p>
        </Reveal>
        <motion.div
          animate={{ opacity: ready ? 1 : 0.25, y: ready ? 0 : 14, scale: ready ? 1 : 0.97 }}
          className="flex items-start gap-4 rounded-2xl border border-border bg-card p-6 shadow-xl shadow-brand/10"
        >
          <span className="grid size-11 shrink-0 place-items-center rounded-xl bg-highlight text-highlight-foreground">
            <BellRing className="size-5" aria-hidden />
          </span>
          <div>
            <p className="font-semibold">Your document is ready</p>
            <p className="mt-1 text-sm text-muted-foreground">
              annual-report.pdf is processed. The notice appears on any page of the app, or in your inbox.
            </p>
          </div>
        </motion.div>
      </div>
    </Section>
  )
}

export function Security() {
  return (
    <Section
      id="security"
      eyebrow="Security and privacy"
      title="Your documents are not shared reading."
      lead="Clear about what is protected, and about what leaves the system: passages and questions are sent to the model providers to produce answers."
      className="bg-muted/40"
    >
      <div className="grid gap-4 sm:grid-cols-2">
        {PROTECTIONS.map((item, index) => (
          <Reveal key={item.title} delay={(index % 2) * 0.08} className="rounded-2xl border border-border bg-card p-6">
            <item.icon className="size-6 text-brand" aria-hidden />
            <h3 className="mt-5 font-semibold">{item.title}</h3>
            <p className="mt-2 text-sm leading-relaxed text-muted-foreground">{item.text}</p>
          </Reveal>
        ))}
      </div>
      <Reveal className="mt-4 grid gap-8 rounded-2xl border border-border bg-primary p-7 text-primary-foreground sm:p-10 lg:grid-cols-2">
        <div>
          <EyeOff className="size-7" aria-hidden />
          <h3 className="mt-5 font-display text-4xl">Administrators see numbers, never your words.</h3>
          <p className="mt-4 text-sm leading-relaxed opacity-85">
            Quality is watched through counts and scores. Questions, answers and document text are not part of any
            admin screen.
          </p>
        </div>
        <ul className="grid content-center gap-3">
          {ADMIN_NUMBERS.map((item) => (
            <li key={item} className="flex items-center gap-3 border-t border-current/20 pt-3 text-sm">
              <Check className="size-4" aria-hidden />
              {item}
            </li>
          ))}
        </ul>
      </Reveal>
    </Section>
  )
}

export function UseCases() {
  return (
    <Section
      id="use-cases"
      eyebrow="Use cases"
      title="For anyone who has to be right."
      lead="If you would check the page before repeating the answer, this was made for you."
    >
      <Tabs defaultValue={AUDIENCES[0].value}>
        <TabsList className="h-auto! w-full flex-wrap sm:w-fit">
          {AUDIENCES.map((audience) => (
            <TabsTrigger key={audience.value} value={audience.value} className="min-h-10 cursor-pointer px-4">
              {audience.label}
            </TabsTrigger>
          ))}
        </TabsList>
        {AUDIENCES.map((audience) => (
          <TabsContent key={audience.value} value={audience.value}>
            <motion.div
              initial={{ opacity: 0, y: 12 }}
              animate={{ opacity: 1, y: 0 }}
              className="mt-4 grid gap-6 rounded-2xl border border-border bg-card p-7 sm:p-10 lg:grid-cols-2"
            >
              <div>
                <audience.icon className="size-7 text-brand" aria-hidden />
                <h3 className="mt-5 font-display text-4xl">{audience.title}</h3>
              </div>
              <ul className="grid content-center gap-3">
                {audience.questions.map((question) => (
                  <li key={question} className="rounded-xl border border-border bg-background px-4 py-3.5 text-base">
                    {question}
                  </li>
                ))}
              </ul>
            </motion.div>
          </TabsContent>
        ))}
      </Tabs>
    </Section>
  )
}
