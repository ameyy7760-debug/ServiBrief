import { useState } from 'react'
import { ArrowRight, Check, Eye, EyeOff, Loader2, LockKeyhole, Wrench } from 'lucide-react'
import { Link, Navigate } from 'react-router-dom'
import { useAuth } from './auth'
import { googleConfig } from './api'
import { Button, Field } from './ui'

export default function LoginPage() {
  const { user, login, checking } = useAuth()
  const [email, setEmail] = useState('admin@servibrief.com')
  const [password, setPassword] = useState('password')
  const [show, setShow] = useState(false)
  const [loading, setLoading] = useState(false)
  const [googleLoading, setGoogleLoading] = useState(false)
  const [error, setError] = useState('')
  if (checking) return <div className="grid min-h-screen place-items-center bg-canvas"><Loader2 className="h-8 w-8 animate-spin text-brand-700" /></div>
  if (user) return <Navigate to="/" replace />

  const submit = async (event: React.FormEvent) => {
    event.preventDefault(); setLoading(true); setError('')
    try { await login(email, password) } catch (e) { setError((e as Error).message) } finally { setLoading(false) }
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
  return <div className="grid min-h-screen bg-canvas lg:grid-cols-[1.05fr_.95fr]">
    <div className="relative hidden overflow-hidden bg-brand-900 p-12 text-white lg:flex lg:flex-col lg:justify-between">
      <div className="absolute -right-40 -top-40 h-[500px] w-[500px] rounded-full border-[70px] border-white/5" /><div className="absolute -bottom-56 -left-40 h-[600px] w-[600px] rounded-full border-[100px] border-mint/10" />
      <div className="relative flex items-center gap-3"><span className="grid h-11 w-11 place-items-center rounded-2xl bg-white text-xl font-black text-brand-700">S</span><span className="text-xl font-bold">ServiBrief</span></div>
      <div className="relative max-w-xl py-16"><p className="mb-5 text-xs font-bold uppercase tracking-[.2em] text-sky-300">Service businesses, simplified</p><h1 className="text-4xl font-bold leading-tight xl:text-5xl">Every service.<br />Every detail.<br /><span className="text-sky-300">One calm workspace.</span></h1><p className="mt-6 max-w-lg text-lg leading-relaxed text-white/65">Build trust from the first quote to the final payment—and keep every customer ready for what comes next.</p><div className="mt-10 grid grid-cols-2 gap-4 text-sm text-white/80">{['Professional quotes & invoices', 'Customer service history', 'Jobs that stay on schedule', 'Follow-ups that drive growth'].map((feature) => <div key={feature} className="flex items-center gap-2"><span className="grid h-5 w-5 place-items-center rounded-full bg-mint/30"><Check className="h-3 w-3 text-emerald-200" /></span>{feature}</div>)}</div></div>
      <p className="relative text-xs text-white/35">© 2026 ServiBrief. Service, thoughtfully documented.</p>
    </div>
    <main className="flex items-center justify-center p-6 sm:p-10"><div className="w-full max-w-md"><div className="mb-10 flex items-center gap-3 lg:hidden"><span className="grid h-10 w-10 place-items-center rounded-xl bg-brand-700 font-black text-white">S</span><span className="text-xl font-bold text-brand-900">ServiBrief</span></div><div className="mb-8"><p className="text-sm font-semibold text-brand-600">Welcome back</p><h2 className="mt-2 text-3xl font-bold tracking-tight text-ink">Your workday, organized.</h2><p className="mt-2 text-sm text-muted">Sign in to manage your customers, jobs, and documents.</p></div>
      <div className="mb-6 rounded-xl border border-brand-100 bg-brand-50 p-3 text-xs text-brand-700"><div className="flex items-center gap-2 font-semibold"><Wrench className="h-4 w-4" />Demo credentials ready</div><p className="mt-1">admin@servibrief.com <span className="text-brand-500">/</span> password</p></div>
      <Button type="button" variant="secondary" className="h-12 w-full bg-white" loading={googleLoading} onClick={continueWithGoogle}><span className="grid h-5 w-5 place-items-center rounded-full bg-gradient-to-br from-blue-500 via-red-500 to-yellow-400 text-[10px] font-black text-white">G</span>Continue with Google</Button>
      <div className="my-6 flex items-center gap-3 text-xs text-muted"><span className="h-px flex-1 bg-line" />or use email<span className="h-px flex-1 bg-line" /></div>
      <form className="space-y-5" onSubmit={submit}><Field label="Email address" type="email" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} required /><label className="block text-sm font-medium text-ink"><span className="mb-1.5 block">Password</span><span className="relative block"><input className="field pr-10" type={show ? 'text' : 'password'} autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} required /><button type="button" className="absolute right-3 top-3 text-muted" onClick={() => setShow(!show)} aria-label={show ? 'Hide password' : 'Show password'}>{show ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}</button></span></label>{error && <div className="rounded-xl border border-red-100 bg-red-50 px-4 py-3 text-sm text-red-700"><strong>Unable to sign in.</strong> {error}</div>}<Button type="submit" className="h-12 w-full" loading={loading}>{loading ? 'Signing in...' : <>Sign in to ServiBrief<ArrowRight className="h-4 w-4" /></>}</Button></form><p className="mt-6 text-center text-sm text-muted">New to ServiBrief? <Link className="font-semibold text-brand-700 hover:underline" to="/signup">Create an account</Link></p><div className="mt-7 flex items-center justify-center gap-2 text-xs text-muted"><LockKeyhole className="h-3.5 w-3.5" />Securely protected business access</div>
    </div></main>
  </div>
}
