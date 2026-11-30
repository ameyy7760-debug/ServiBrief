import { useState } from 'react'
import { ArrowLeft, Check, LockKeyhole, Loader2, Mail } from 'lucide-react'
import { Link, useSearchParams } from 'react-router-dom'
import { forgotPassword, resetPassword } from './api'
import { Button, Field } from './ui'

function ResetLayout({ eyebrow, title, subtitle, children }: {
  eyebrow: string
  title: string
  subtitle: string
  children: React.ReactNode
}) {
  return <div className="grid min-h-screen place-items-center bg-canvas p-6">
    <main className="w-full max-w-md">
      <Link to="/login" className="mb-8 inline-flex items-center gap-2 text-sm font-semibold text-brand-700 hover:underline">
        <ArrowLeft className="h-4 w-4" />Back to login
      </Link>
      <div className="rounded-3xl border border-line bg-white p-7 shadow-card sm:p-9">
        <span className="mb-6 grid h-12 w-12 place-items-center rounded-2xl bg-brand-50 text-brand-700">
          <LockKeyhole className="h-6 w-6" />
        </span>
        <p className="text-sm font-semibold text-brand-600">{eyebrow}</p>
        <h1 className="mt-2 text-2xl font-bold tracking-tight text-ink">{title}</h1>
        <p className="mt-2 text-sm leading-relaxed text-muted">{subtitle}</p>
        <div className="mt-7">{children}</div>
      </div>
      <p className="mt-6 text-center text-xs text-muted">Securely protected ServiBrief account access</p>
    </main>
  </div>
}

export function ForgotPasswordPage() {
  const [email, setEmail] = useState('')
  const [loading, setLoading] = useState(false)
  const [sent, setSent] = useState(false)
  const [error, setError] = useState('')

  const submit = async (event: React.FormEvent) => {
    event.preventDefault()
    setLoading(true)
    setError('')
    try {
      await forgotPassword(email)
      setSent(true)
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setLoading(false)
    }
  }

  if (sent) return <ResetLayout eyebrow="Check your inbox" title="Reset instructions requested" subtitle="If an active account exists for that email, a password reset link has been sent.">
    <div className="rounded-2xl bg-emerald-50 p-5 text-emerald-900">
      <Mail className="mb-3 h-6 w-6" />
      <p className="text-sm">The link expires in 15 minutes. Check your spam folder if it does not arrive shortly.</p>
    </div>
    <Link to="/login" className="mt-5 inline-flex w-full justify-center text-sm font-semibold text-brand-700 hover:underline">Return to login</Link>
  </ResetLayout>

  return <ResetLayout eyebrow="Account recovery" title="Forgot your password?" subtitle="Enter your work email and we'll send reset instructions if an active account exists.">
    <form className="space-y-5" onSubmit={submit}>
      <Field label="Email address" type="email" autoComplete="email" value={email} onChange={(event) => setEmail(event.target.value)} required autoFocus />
      {error && <p role="alert" className="rounded-xl bg-red-50 px-4 py-3 text-sm text-red-700">{error}</p>}
      <Button type="submit" className="h-12 w-full" loading={loading}>
        {loading ? 'Sending...' : <><Mail className="h-4 w-4" />Send reset instructions</>}
      </Button>
    </form>
  </ResetLayout>
}

export function ResetPasswordPage() {
  const [searchParams] = useSearchParams()
  const [token] = useState(() => searchParams.get('token') || '')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [loading, setLoading] = useState(false)
  const [complete, setComplete] = useState(false)
  const [error, setError] = useState('')
  const [submitted, setSubmitted] = useState(false)

  const submit = async (event: React.FormEvent) => {
    event.preventDefault()
    setSubmitted(true)
    if (password.length < 8) { setError('Use at least 8 characters for your new password.'); return }
    if (password !== confirmPassword) { setError('The passwords do not match.'); return }
    window.history.replaceState({}, '', '/reset-password')
    setLoading(true)
    setError('')
    try {
      await resetPassword(token, password, confirmPassword)
      setPassword('')
      setConfirmPassword('')
      setComplete(true)
    } catch {
      setError('The reset link is invalid or has expired. Request a new reset link.')
    } finally {
      setLoading(false)
    }
  }

  if (complete) return <ResetLayout eyebrow="Password updated" title="You're ready to sign in" subtitle="Your ServiBrief password has been reset successfully.">
    <div className="rounded-2xl bg-emerald-50 p-5 text-center text-emerald-900">
      <Check className="mx-auto mb-3 h-7 w-7" />
      <p className="text-sm">For your security, reset links can be used only once.</p>
    </div>
    <Link to="/login" className="mt-5 block text-center"><Button className="w-full">Proceed to login</Button></Link>
  </ResetLayout>

  return <ResetLayout eyebrow="Set a new password" title="Choose a secure password" subtitle="Use at least 8 characters. Your reset link can be used only once.">
    {!token ? <div className="rounded-xl bg-amber-50 px-4 py-3 text-sm text-amber-900">
      This reset link is missing or invalid. <Link className="font-semibold underline" to="/forgot-password">Request a new one</Link>.
    </div> : <form className="space-y-5" onSubmit={submit}>
      <Field label="New password" type="password" autoComplete="new-password" minLength={8} value={password} onChange={(event) => setPassword(event.target.value)} required />
      <Field label="Confirm password" type="password" autoComplete="new-password" minLength={8} value={confirmPassword} onChange={(event) => setConfirmPassword(event.target.value)} required />
      {error && <p role="alert" className="rounded-xl bg-red-50 px-4 py-3 text-sm text-red-700">{error}</p>}
      <Button type="submit" className="h-12 w-full" loading={loading} disabled={!token || (submitted && password.length < 8)}>
        {loading ? <><Loader2 className="h-4 w-4 animate-spin" />Resetting...</> : 'Reset password'}
      </Button>
    </form>}
  </ResetLayout>
}
