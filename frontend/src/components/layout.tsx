import { BookOpenCheck, Menu, Moon, Sun, X } from 'lucide-react'
import { motion, useScroll, useSpring } from 'motion/react'
import { useState } from 'react'
import { Link } from 'react-router'
import { Button } from '@/components/ui/button'
import { useAuth } from '@/lib/auth'
import { APP_NAME } from '@/lib/content'

const NAVIGATION = [
  { label: 'How it works', href: '/#how-it-works' },
  { label: 'Features', href: '/#features' },
  { label: 'Trust', href: '/#confidence' },
  { label: 'Security', href: '/#security' },
  { label: 'Pricing', href: '/#pricing' },
  { label: 'FAQ', href: '/#faq' },
]

export function Logo() {
  return (
    <Link to="/" className="flex items-center gap-2.5 font-semibold tracking-tight">
      <span className="grid size-8 place-items-center rounded-lg bg-highlight text-highlight-foreground">
        <BookOpenCheck className="size-4.5" aria-hidden />
      </span>
      {APP_NAME}
    </Link>
  )
}

export function ThemeToggle() {
  const [dark, setDark] = useState(() => document.documentElement.classList.contains('dark'))

  function toggle() {
    const next = !dark
    document.documentElement.classList.toggle('dark', next)
    setDark(next)
    try {
      localStorage.setItem('theme', next ? 'dark' : 'light')
    } catch {
      return
    }
  }

  return (
    <Button
      variant="ghost"
      size="icon-lg"
      onClick={toggle}
      aria-label={dark ? 'Switch to light theme' : 'Switch to dark theme'}
    >
      {dark ? <Sun aria-hidden /> : <Moon aria-hidden />}
    </Button>
  )
}

export function SiteHeader() {
  const { user } = useAuth()
  const [open, setOpen] = useState(false)
  const { scrollYProgress } = useScroll()
  const progress = useSpring(scrollYProgress, { stiffness: 120, damping: 28 })

  const actions = user ? (
    <Button asChild size="lg">
      <Link to="/app">Open workspace</Link>
    </Button>
  ) : (
    <>
      <Button asChild variant="ghost" size="lg">
        <Link to="/login">Sign in</Link>
      </Button>
      <Button asChild size="lg">
        <Link to="/register">Start free</Link>
      </Button>
    </>
  )

  return (
    <header className="sticky top-0 z-50 border-b border-border/60 bg-background/80 backdrop-blur-xl">
      <a
        href="#main"
        className="sr-only focus:not-sr-only focus:absolute focus:top-3 focus:left-3 focus:z-50 focus:rounded-md focus:bg-primary focus:px-3 focus:py-2 focus:text-primary-foreground"
      >
        Skip to content
      </a>
      <div className="shell flex h-16 items-center justify-between gap-4">
        <Logo />
        <nav aria-label="Main" className="hidden items-center gap-7 text-sm text-muted-foreground lg:flex">
          {NAVIGATION.map((item) => (
            <a key={item.href} href={item.href} className="transition-colors hover:text-foreground">
              {item.label}
            </a>
          ))}
        </nav>
        <div className="flex items-center gap-1.5">
          <ThemeToggle />
          <div className="hidden items-center gap-1.5 sm:flex">{actions}</div>
          <Button
            variant="ghost"
            size="icon-lg"
            className="lg:hidden"
            aria-expanded={open}
            aria-label={open ? 'Close menu' : 'Open menu'}
            onClick={() => setOpen((value) => !value)}
          >
            {open ? <X aria-hidden /> : <Menu aria-hidden />}
          </Button>
        </div>
      </div>
      {open && (
        <nav aria-label="Mobile" className="shell grid gap-1 pb-4 lg:hidden">
          {NAVIGATION.map((item) => (
            <a key={item.href} href={item.href} onClick={() => setOpen(false)} className="py-2.5 text-sm">
              {item.label}
            </a>
          ))}
          <div className="flex gap-2 pt-2 sm:hidden">{actions}</div>
        </nav>
      )}
      <motion.div aria-hidden style={{ scaleX: progress }} className="h-px origin-left bg-brand" />
    </header>
  )
}

export function SiteFooter() {
  return (
    <footer className="border-t border-border py-14">
      <div className="shell grid gap-10 sm:grid-cols-2 lg:grid-cols-4">
        <div className="lg:col-span-2">
          <Logo />
          <p className="mt-4 max-w-sm text-sm leading-relaxed text-muted-foreground">
            Answers from your own PDFs, with page citations. When the evidence is weak, you are told so.
          </p>
        </div>
        <div>
          <h2 className="mb-3 text-sm font-semibold">Product</h2>
          <ul className="grid gap-2 text-sm text-muted-foreground">
            {NAVIGATION.map((item) => (
              <li key={item.href}>
                <a href={item.href} className="hover:text-foreground">
                  {item.label}
                </a>
              </li>
            ))}
          </ul>
        </div>
        <div>
          <h2 className="mb-3 text-sm font-semibold">Account</h2>
          <ul className="grid gap-2 text-sm text-muted-foreground">
            <li>
              <Link to="/login" className="hover:text-foreground">
                Sign in
              </Link>
            </li>
            <li>
              <Link to="/register" className="hover:text-foreground">
                Create account
              </Link>
            </li>
            <li>
              <Link to="/forgot-password" className="hover:text-foreground">
                Reset password
              </Link>
            </li>
          </ul>
        </div>
      </div>
      <p className="shell mt-10 font-mono text-xs text-muted-foreground">
        {APP_NAME}. Payments run in test mode, so no real money is charged.
      </p>
    </footer>
  )
}
