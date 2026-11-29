import { zodResolver } from '@hookform/resolvers/zod'
import { Loader2 } from 'lucide-react'
import { useEffect, useState } from 'react'
import { useForm, type FieldValues, type Path, type UseFormReturn } from 'react-hook-form'
import { Link, Navigate, useNavigate, useSearchParams } from 'react-router'
import { z } from 'zod'
import { AuthLayout, Field, Notice, SubmitButton } from '@/components/form'
import { Button } from '@/components/ui/button'
import { ApiError, authApi, BACKEND_URL } from '@/lib/api'
import { useAuth } from '@/lib/auth'
import { SIGNUP_CREDITS } from '@/lib/content'

const email = z.email('Enter a valid email address').max(254)
const newPassword = z.string().min(10, 'Use at least 10 characters').max(72, 'Use at most 72 characters')

const loginSchema = z.object({ email, password: z.string().min(1, 'Enter your password').max(72) })
const registerSchema = z.object({
  displayName: z.string().trim().min(1, 'Enter your name').max(100),
  email,
  password: newPassword,
})
const emailSchema = z.object({ email })
const resetSchema = z
  .object({ password: newPassword, confirmation: z.string() })
  .refine((values) => values.password === values.confirmation, {
    path: ['confirmation'],
    message: 'The passwords do not match',
  })

const OAUTH_ERRORS: Record<string, string> = {
  OAUTH_FAILED: 'That sign-in did not finish. Please try again.',
  ACCOUNT_DISABLED: 'This account is disabled.',
  FORBIDDEN: 'Administrators sign in on the admin page.',
}

function useSubmit<T extends FieldValues>(form: UseFormReturn<T>, action: (values: T) => Promise<void>) {
  const [error, setError] = useState<ApiError | null>(null)

  const submit = form.handleSubmit(async (values) => {
    setError(null)
    try {
      await action(values)
    } catch (failure) {
      if (!(failure instanceof ApiError)) throw failure
      failure.fields.forEach((item) => form.setError(item.field as Path<T>, { message: item.message }))
      setError(failure)
    }
  })

  return { submit, error, busy: form.formState.isSubmitting }
}

function SocialButtons() {
  return (
    <>
      <div className="grid grid-cols-2 gap-3">
        {['Google', 'GitHub'].map((provider) => (
          <Button key={provider} asChild variant="outline" size="lg" className="h-11">
            <a href={`${BACKEND_URL}/oauth2/authorization/${provider.toLowerCase()}`}>
              <span
                aria-hidden
                className="grid size-5 place-items-center rounded bg-secondary font-mono text-xs font-semibold"
              >
                {provider === 'Google' ? 'G' : 'GH'}
              </span>
              {provider}
            </a>
          </Button>
        ))}
      </div>
      <p className="flex items-center gap-3 font-mono text-xs text-muted-foreground before:h-px before:flex-1 before:bg-border after:h-px after:flex-1 after:bg-border">
        or with email
      </p>
    </>
  )
}

function ResendVerification({ address, label }: { address: string; label?: string }) {
  const [state, setState] = useState<'idle' | 'busy' | 'sent' | 'failed'>('idle')

  async function resend() {
    setState('busy')
    try {
      await authApi.resendVerification(address)
      setState('sent')
    } catch {
      setState('failed')
    }
  }

  if (state === 'sent') {
    return <p className="mt-2 text-success">If this account is not verified yet, a new link is on its way.</p>
  }

  return (
    <>
      <Button variant="link" className="mt-1 h-auto p-0" onClick={resend} disabled={state === 'busy'}>
        {label ?? 'Send the verification email again'}
      </Button>
      {state === 'failed' && <p className="text-destructive">It could not be sent. Try again shortly.</p>}
    </>
  )
}

export function LoginPage() {
  const { user, login } = useAuth()
  const [params] = useSearchParams()
  const form = useForm({ resolver: zodResolver(loginSchema), defaultValues: { email: '', password: '' } })
  const { submit, error, busy } = useSubmit(form, (values) => login(values.email, values.password))
  const oauthError = params.get('error')

  if (user) return <Navigate to="/app" replace />

  return (
    <AuthLayout title="Welcome back" lead="Sign in to your workspaces.">
      {oauthError && <Notice tone="error">{OAUTH_ERRORS[oauthError] ?? 'Sign-in failed. Please try again.'}</Notice>}
      <SocialButtons />
      {error && (
        <Notice tone="error">
          <p>{error.message}</p>
          {error.code === 'EMAIL_NOT_VERIFIED' && <ResendVerification address={form.getValues('email')} />}
        </Notice>
      )}
      <form onSubmit={submit} noValidate className="grid gap-5">
        <Field
          label="Email"
          type="email"
          autoComplete="email"
          error={form.formState.errors.email?.message}
          {...form.register('email')}
        />
        <Field
          label="Password"
          type="password"
          autoComplete="current-password"
          error={form.formState.errors.password?.message}
          {...form.register('password')}
        />
        <Link to="/forgot-password" className="justify-self-end text-sm text-brand hover:underline">
          Forgot password?
        </Link>
        <SubmitButton busy={busy}>Sign in</SubmitButton>
      </form>
      <p className="text-center text-sm text-muted-foreground">
        New here?{' '}
        <Link to="/register" className="font-medium text-foreground hover:underline">
          Create an account
        </Link>
      </p>
    </AuthLayout>
  )
}

export function AdminLoginPage() {
  const { user, adminLogin } = useAuth()
  const form = useForm({ resolver: zodResolver(loginSchema), defaultValues: { email: '', password: '' } })
  const { submit, error, busy } = useSubmit(form, (values) => adminLogin(values.email, values.password))

  if (user?.role === 'ADMIN') return <Navigate to="/admin" replace />

  return (
    <AuthLayout title="Administrator sign in" lead="For platform administrators only.">
      {error && <Notice tone="error">{error.message}</Notice>}
      <form onSubmit={submit} noValidate className="grid gap-5">
        <Field
          label="Administrator email"
          type="email"
          autoComplete="username"
          error={form.formState.errors.email?.message}
          {...form.register('email')}
        />
        <Field
          label="Password"
          type="password"
          autoComplete="current-password"
          error={form.formState.errors.password?.message}
          {...form.register('password')}
        />
        <SubmitButton busy={busy}>Sign in as administrator</SubmitButton>
      </form>
      <Link to="/login" className="text-center text-sm text-muted-foreground hover:underline">
        Not an administrator? User sign in
      </Link>
    </AuthLayout>
  )
}

export function RegisterPage() {
  const { user } = useAuth()
  const [sentTo, setSentTo] = useState<string | null>(null)
  const form = useForm({
    resolver: zodResolver(registerSchema),
    defaultValues: { displayName: '', email: '', password: '' },
  })
  const { submit, error, busy } = useSubmit(form, async (values) => {
    await authApi.register(values)
    setSentTo(values.email)
  })

  if (user) return <Navigate to="/app" replace />

  if (sentTo) {
    return (
      <AuthLayout title="Check your email" lead="One step left before you can sign in.">
        <Notice tone="success">
          <p>
            We are sending a verification link to <strong>{sentTo}</strong>. Check spam if it does not arrive.
          </p>
          <ResendVerification address={sentTo} />
        </Notice>
        <Button asChild size="lg" className="h-11">
          <Link to="/login">Go to sign in</Link>
        </Button>
      </AuthLayout>
    )
  }

  return (
    <AuthLayout title="Create your account" lead={`${SIGNUP_CREDITS} free credits once your email is verified.`}>
      <SocialButtons />
      {error && error.code !== 'EMAIL_ALREADY_REGISTERED' && <Notice tone="error">{error.message}</Notice>}
      {error?.code === 'EMAIL_ALREADY_REGISTERED' && (
        <Notice tone="error">
          <p>{error.message}.</p>
          <p className="mt-1">
            <Link to="/login" className="font-medium underline">
              Sign in
            </Link>{' '}
            or{' '}
            <Link to="/forgot-password" className="font-medium underline">
              reset your password
            </Link>
            .
          </p>
          <ResendVerification address={form.getValues('email')} label="Never verified it? Send the link again" />
        </Notice>
      )}
      <form onSubmit={submit} noValidate className="grid gap-5">
        <Field
          label="Name"
          autoComplete="name"
          error={form.formState.errors.displayName?.message}
          {...form.register('displayName')}
        />
        <Field
          label="Email"
          type="email"
          autoComplete="email"
          error={form.formState.errors.email?.message}
          {...form.register('email')}
        />
        <Field
          label="Password"
          type="password"
          autoComplete="new-password"
          hint="At least 10 characters."
          error={form.formState.errors.password?.message}
          {...form.register('password')}
        />
        <SubmitButton busy={busy}>Create account</SubmitButton>
      </form>
      <p className="text-center text-sm text-muted-foreground">
        Already registered?{' '}
        <Link to="/login" className="font-medium text-foreground hover:underline">
          Sign in
        </Link>
      </p>
    </AuthLayout>
  )
}

export function VerifyEmailPage() {
  const [params] = useSearchParams()
  const token = params.get('token')
  const [state, setState] = useState<'ready' | 'busy' | 'done'>('ready')
  const [error, setError] = useState<string | null>(token ? null : 'This link is missing its token.')

  async function verify(value: string) {
    setState('busy')
    setError(null)
    try {
      await authApi.verifyEmail(value)
      setState('done')
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Verification failed.')
      setState('ready')
    }
  }

  return (
    <AuthLayout title="Verify your email" lead="Confirm that this address belongs to you.">
      {error && <Notice tone="error">{error}</Notice>}
      {state === 'done' ? (
        <>
          <Notice tone="success">Your email is verified. You can sign in now.</Notice>
          <Button asChild size="lg" className="h-11">
            <Link to="/login">Sign in</Link>
          </Button>
        </>
      ) : (
        token && (
          <Button size="lg" className="h-11" onClick={() => verify(token)} disabled={state === 'busy'}>
            {state === 'busy' && <Loader2 className="animate-spin" aria-hidden />}
            Verify my email
          </Button>
        )
      )}
      <Link to="/login" className="text-center text-sm text-muted-foreground hover:underline">
        Back to sign in
      </Link>
    </AuthLayout>
  )
}

export function ForgotPasswordPage() {
  const [sent, setSent] = useState(false)
  const form = useForm({ resolver: zodResolver(emailSchema), defaultValues: { email: '' } })
  const { submit, error, busy } = useSubmit(form, async (values) => {
    await authApi.forgotPassword(values.email)
    setSent(true)
  })

  return (
    <AuthLayout title="Forgot password" lead="We will email you a link to choose a new one.">
      {error && <Notice tone="error">{error.message}</Notice>}
      {sent ? (
        <Notice tone="success">If an account exists for that address, a reset link has been sent.</Notice>
      ) : (
        <form onSubmit={submit} noValidate className="grid gap-5">
          <Field
            label="Email"
            type="email"
            autoComplete="email"
            error={form.formState.errors.email?.message}
            {...form.register('email')}
          />
          <SubmitButton busy={busy}>Send reset link</SubmitButton>
        </form>
      )}
      <Link to="/login" className="text-center text-sm text-muted-foreground hover:underline">
        Back to sign in
      </Link>
    </AuthLayout>
  )
}

export function ResetPasswordPage() {
  const [params] = useSearchParams()
  const token = params.get('token')
  const [done, setDone] = useState(false)
  const form = useForm({ resolver: zodResolver(resetSchema), defaultValues: { password: '', confirmation: '' } })
  const { submit, error, busy } = useSubmit(form, async (values) => {
    await authApi.resetPassword(token ?? '', values.password)
    setDone(true)
  })

  return (
    <AuthLayout title="New password" lead="Every other session is signed out when you save it.">
      {!token && <Notice tone="error">This link is missing its token. Request a new one.</Notice>}
      {error && <Notice tone="error">{error.message}</Notice>}
      {done ? (
        <>
          <Notice tone="success">Your password has been changed.</Notice>
          <Button asChild size="lg" className="h-11">
            <Link to="/login">Sign in</Link>
          </Button>
        </>
      ) : (
        token && (
          <form onSubmit={submit} noValidate className="grid gap-5">
            <Field
              label="New password"
              type="password"
              autoComplete="new-password"
              hint="At least 10 characters."
              error={form.formState.errors.password?.message}
              {...form.register('password')}
            />
            <Field
              label="Repeat new password"
              type="password"
              autoComplete="new-password"
              error={form.formState.errors.confirmation?.message}
              {...form.register('confirmation')}
            />
            <SubmitButton busy={busy}>Save password</SubmitButton>
          </form>
        )
      )}
      <Link to="/forgot-password" className="text-center text-sm text-muted-foreground hover:underline">
        Request a new link
      </Link>
    </AuthLayout>
  )
}

export function OAuthSuccessPage() {
  const { restore } = useAuth()
  const navigate = useNavigate()

  useEffect(() => {
    void restore().then((signedIn) => navigate(signedIn ? '/app' : '/login?error=OAUTH_FAILED', { replace: true }))
  }, [restore, navigate])

  return (
    <AuthLayout title="Signing you in" lead="This takes a moment.">
      <Loader2 className="size-6 animate-spin text-brand" aria-label="Loading" />
    </AuthLayout>
  )
}
