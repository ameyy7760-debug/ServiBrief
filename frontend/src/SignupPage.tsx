import { useState } from 'react'
import { ArrowRight, Building2, Check, Eye, EyeOff, Loader2, LockKeyhole } from 'lucide-react'
import { Link, Navigate } from 'react-router-dom'
import { googleConfig } from './api'
import { useAuth } from './auth'
import { Button, Field } from './ui'

export default function SignupPage() {
  const { user, register, checking } = useAuth()
  const [form, setForm] = useState({ fullName: '', businessName: '', email: '', mobile: '', password: '' })
  const [confirmPassword, setConfirmPassword] = useState('')
  const [show, setShow] = useState(false)
  const [loading, setLoading] = useState(false)
  const [googleLoading, setGoogleLoading] = useState(false)
  const [error, setError] = useState('')

  if (checking) return <div className="grid min-h-screen place-items-center bg-canvas"><Loader2 className="h-8 w-8 animate-spin text-brand-700" /></div>
  if (user) return <Navigate to="/" replace />

  const update = (key: keyof typeof form, value: string) => setForm({ ...form, [key]: value })
  const submit = async (event: React.FormEvent) => {
    event.preventDefault()
    setError('')
    if (form.password !== confirmPassword) {
      setError('Passwords do not match.')
      return
    }
    setLoading(true)
    try {
      await register(form)
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setLoading(false)
    }
  }
  const continueWithGoogle = async () => {
    setGoogleLoading(true); setError('')
    try {
      const config = await googleConfig()
      if (!config.enabled) throw new Error('Google sign-in is not configured yet. Ask the administrator to add GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET.')
      window.location.assign(config.authorizationUrl)
    } catch (e) {
      setError((e as Error).message)
      setGoogleLoading(false)
    }
  }

  return <div className="grid min-h-screen bg-canvas lg:grid-cols-[.8fr_1.2fr]">
    <aside className="relative hidden overflow-hidden bg-brand-900 p-12 text-white lg:flex lg:flex-col lg:justify-between">
      <div className="absolute -left-40 -top-40 h-[520px] w-[520px] rounded-full border-[80px] border-white/5" />
      <Link className="relative flex items-center gap-3" to="/login"><span className="grid h-11 w-11 place-items-center rounded-2xl bg-white text-xl font-black text-brand-700">S</span><span className="text-xl font-bold">ServiBrief</span></Link>
      <div className="relative py-12"><p className="mb-5 text-xs font-bold uppercase tracking-[.2em] text-sky-300">Start in minutes</p><h1 className="text-4xl font-bold leading-tight">Run your service business from one organized workspace.</h1><p className="mt-6 text-white/65">Create your business account and begin documenting jobs, managing customers, and getting paid.</p><div className="mt-8 space-y-4 text-sm text-white/85">{['No credit card required to start', 'Your own isolated business workspace', 'Professional documents from day one'].map((feature) => <p className="flex items-center gap-3" key={feature}><span className="grid h-6 w-6 place-items-center rounded-full bg-mint/30"><Check className="h-3.5 w-3.5 text-emerald-200" /></span>{feature}</p>)}</div></div>
      <p className="relative text-xs text-white/35">© 2026 ServiBrief</p>
    </aside>
    <main className="flex items-center justify-center p-6 sm:p-10">
      <div className="w-full max-w-xl">
        <div className="mb-8"><div className="mb-7 flex items-center gap-3 lg:hidden"><span className="grid h-10 w-10 place-items-center rounded-xl bg-brand-700 font-black text-white">S</span><span className="text-xl font-bold text-brand-900">ServiBrief</span></div><p className="text-sm font-semibold text-brand-600">Create your workspace</p><h2 className="mt-2 text-3xl font-bold tracking-tight text-ink">Start serving with clarity.</h2><p className="mt-2 text-sm text-muted">Set up your owner account and business in one step.</p></div>
        <Button type="button" variant="secondary" className="h-12 w-full bg-white" loading={googleLoading} onClick={continueWithGoogle}><span className="grid h-5 w-5 place-items-center rounded-full bg-gradient-to-br from-blue-500 via-red-500 to-yellow-400 text-[10px] font-black text-white">G</span>Continue with Google</Button>
        <div className="my-6 flex items-center gap-3 text-xs text-muted"><span className="h-px flex-1 bg-line" />or create with email<span className="h-px flex-1 bg-line" /></div>
        <form className="space-y-5" onSubmit={submit}>
          <div className="grid gap-5 sm:grid-cols-2"><Field label="Your full name" autoComplete="name" value={form.fullName} onChange={(e) => update('fullName', e.target.value)} required /><Field label="Business name" value={form.businessName} onChange={(e) => update('businessName', e.target.value)} required /></div>
          <div className="grid gap-5 sm:grid-cols-2"><Field label="Email address" type="email" autoComplete="email" value={form.email} onChange={(e) => update('email', e.target.value)} required /><Field label="Mobile number" type="tel" autoComplete="tel" value={form.mobile} onChange={(e) => update('mobile', e.target.value)} /></div>
          <div className="grid gap-5 sm:grid-cols-2"><label className="block text-sm font-medium text-ink"><span className="mb-1.5 block">Password</span><span className="relative block"><input className="field pr-10" type={show ? 'text' : 'password'} minLength={8} autoComplete="new-password" value={form.password} onChange={(e) => update('password', e.target.value)} required /><button type="button" className="absolute right-3 top-3 text-muted" onClick={() => setShow(!show)} aria-label={show ? 'Hide password' : 'Show password'}>{show ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}</button></span><span className="mt-1.5 block text-xs text-muted">At least 8 characters</span></label><Field label="Confirm password" type={show ? 'text' : 'password'} autoComplete="new-password" value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} required /></div>
          {error && <div className="rounded-xl border border-red-100 bg-red-50 px-4 py-3 text-sm text-red-700"><strong>Couldn’t create account.</strong> {error}</div>}
          <Button type="submit" className="h-12 w-full" loading={loading}><>{loading ? 'Creating workspace...' : 'Create my ServiBrief account'}<ArrowRight className="h-4 w-4" /></></Button>
        </form>
        <p className="mt-6 text-center text-sm text-muted">Already have an account? <Link className="font-semibold text-brand-700 hover:underline" to="/login">Sign in</Link></p>
        <div className="mt-6 grid gap-3 sm:grid-cols-2"><p className="flex items-center justify-center gap-2 text-xs text-muted"><Building2 className="h-3.5 w-3.5" />Private business workspace</p><p className="flex items-center justify-center gap-2 text-xs text-muted"><LockKeyhole className="h-3.5 w-3.5" />Encrypted password storage</p></div>
      </div>
    </main>
  </div>
}
