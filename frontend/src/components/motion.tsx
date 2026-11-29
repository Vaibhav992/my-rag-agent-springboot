import { motion, useInView, useReducedMotion, type HTMLMotionProps } from 'motion/react'
import { useEffect, useRef, useState, type ReactNode } from 'react'
import { cn } from '@/lib/utils'

const EASE = [0.22, 1, 0.36, 1] as const

export function Reveal({ delay = 0, ...props }: HTMLMotionProps<'div'> & { delay?: number }) {
  return (
    <motion.div
      initial={{ opacity: 0, y: 24 }}
      whileInView={{ opacity: 1, y: 0 }}
      viewport={{ once: true, margin: '-80px' }}
      transition={{ duration: 0.6, delay, ease: EASE }}
      {...props}
    />
  )
}

type SectionProps = {
  id: string
  eyebrow: string
  title: ReactNode
  lead: string
  children: ReactNode
  className?: string
}

export function Section({ id, eyebrow, title, lead, children, className }: SectionProps) {
  return (
    <section id={id} aria-labelledby={`${id}-title`} className={cn('py-20 sm:py-28', className)}>
      <div className="shell">
        <Reveal className="mb-12 max-w-2xl sm:mb-16">
          <p className="mb-3 font-mono text-xs tracking-[0.18em] text-brand uppercase">{eyebrow}</p>
          <h2 id={`${id}-title`} className="font-display text-4xl leading-[1.05] sm:text-6xl">
            {title}
          </h2>
          <p className="mt-5 text-base leading-relaxed text-muted-foreground sm:text-lg">{lead}</p>
        </Reveal>
        {children}
      </div>
    </section>
  )
}

export function useLoopingStep(count: number, intervalMs: number) {
  const ref = useRef<HTMLDivElement>(null)
  const visible = useInView(ref, { margin: '-60px' })
  const reduced = useReducedMotion()
  const [paused, setPaused] = useState(false)
  const [current, setCurrent] = useState(0)
  const running = visible && !paused && !reduced

  useEffect(() => {
    if (!running) return
    const timer = window.setInterval(() => setCurrent((value) => (value + 1) % count), intervalMs)
    return () => window.clearInterval(timer)
  }, [running, count, intervalMs])

  return { ref, step: reduced ? count - 1 : current, paused, setPaused, reduced }
}
