import { useEffect, useState } from 'react'
import { ArrowRight, Check, CheckCircle2, Eye, EyeOff, Loader2, ShieldCheck } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { api } from './api'
import { useAuth } from './auth'
import { Button, Field } from './ui'

export default function GoogleOnboardingPage() {
  const navigate = useNavigate()
  const { logout } = useAuth()
  const [profile, setProfile] = useState<{ fullName: string; email: string } | null>(null)
  const [fullName, setFullName] = useState('')
  const [countryCode, setCountryCode] = useState('+91')
  const [mobile, setMobile] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [show, setShow] = useState(false)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [complete, setComplete] = useState(false)

  useEffect(() => {
    api<{ fullName: string; email: string; existing: boolean }>('/auth/google/profile')
      .then((value) => {
        if (value.existing) return navigate('/dashboard', { replace: true })
        setProfile(value)
        setFullName(value.fullName)
      })
      .catch((e: Error) => setError(e.message))
  }, [navigate])

  const submit = async (event: React.FormEvent) => {
    event.preventDefault()
    if (password !== confirmPassword) return setError('Passwords do not match.')
    if (password.length < 8) return setError('Password must contain at least 8 characters.')
    setLoading(true); setError('')
    try {
      const normalizedMobile = `${countryCode}${mobile.replace(/\D/g, '')}`
      await api('/auth/google/complete', { method: 'POST', body: JSON.stringify({ fullName, mobile: normalizedMobile, password }) })
      setPassword('')
      setConfirmPassword('')
      setComplete(true)
      setLoading(false)
    } catch (e) {
      setError((e as Error).message)
      setLoading(false)
    }
  }

  return <div className="grid min-h-screen bg-canvas lg:grid-cols-[.85fr_1.15fr]">
    <aside className="hidden overflow-hidden bg-brand-900 p-12 text-white lg:flex lg:flex-col lg:justify-between">
      <div className="flex items-center gap-3"><span className="grid h-11 w-11 place-items-center rounded-2xl bg-white text-xl font-black text-brand-700">S</span><span className="text-xl font-bold">ServiBrief</span></div>
      <div><p className="text-xs font-bold uppercase tracking-[.2em] text-sky-300">One final step</p><h1 className="mt-5 text-4xl font-bold">Complete your ServiBrief workspace.</h1><p className="mt-5 text-white/65">Google verified your identity. Add your mobile number and a password so your account also has a secure fallback sign-in.</p><div className="mt-8 space-y-4 text-sm">{['Google identity verified', 'Private business workspace', 'Free plan activated automatically'].map((item) => <p key={item} className="flex items-center gap-3"><Check className="h-5 w-5 text-emerald-300" />{item}</p>)}</div></div>
      <p className="text-xs text-white/35">© 2026 ServiBrief</p>
    </aside>
    <main className="flex items-center justify-center p-6 sm:p-10"><div className="w-full max-w-lg">
      <div className="mb-8"><p className="text-sm font-semibold text-brand-600">Google account verified</p><h2 className="mt-2 text-3xl font-bold text-ink">Complete your profile</h2><p className="mt-2 text-sm text-muted">Your name and email are securely captured from Google.</p></div>
      {!profile && !error && <div className="grid min-h-40 place-items-center"><Loader2 className="h-7 w-7 animate-spin text-brand-700" /></div>}
      {complete && <div className="rounded-3xl border border-emerald-200 bg-emerald-50 p-7 text-center"><CheckCircle2 className="mx-auto h-14 w-14 text-emerald-600" /><h3 className="mt-5 text-2xl font-bold text-ink">Account setup complete</h3><p className="mt-2 text-sm text-muted">Your account, profile, and password have been saved securely. Sign in to continue.</p><Button className="mt-6 h-12 w-full" onClick={async () => { await logout(); navigate('/login', { replace: true }) }}>Proceed to login<ArrowRight className="h-4 w-4" /></Button></div>}
      {profile && !complete && <form className="space-y-5" onSubmit={submit}>
        <div className="rounded-2xl border border-line bg-white p-4"><div className="grid gap-4 sm:grid-cols-2"><Field label="Full name" autoComplete="name" value={fullName} onChange={(e) => setFullName(e.target.value)} required /><div><p className="text-xs font-semibold text-muted">Google email</p><p className="mt-7 truncate font-semibold">{profile.email}</p><p className="mt-1 text-xs text-muted">Verified and cannot be changed here</p></div></div></div>
        <label className="block text-sm font-medium text-ink"><span className="mb-1.5 block">Mobile number<span className="ml-1 text-red-500">*</span></span><div className="grid grid-cols-[155px_1fr] gap-2"><select className="field" value={countryCode} onChange={(e) => setCountryCode(e.target.value)} aria-label="Country code"><option value="+91">🇮🇳 India (+91)</option><option value="+1">🇺🇸 US / Canada (+1)</option><option value="+44">🇬🇧 United Kingdom (+44)</option><option value="+971">🇦🇪 UAE (+971)</option><option value="+61">🇦🇺 Australia (+61)</option><option value="+65">🇸🇬 Singapore (+65)</option><option value="+49">🇩🇪 Germany (+49)</option><option value="+33">🇫🇷 France (+33)</option><option value="+81">🇯🇵 Japan (+81)</option><option value="+86">🇨🇳 China (+86)</option><option value="+27">🇿🇦 South Africa (+27)</option><option value="+92">🇵🇰 Pakistan (+92)</option><option value="+880">🇧🇩 Bangladesh (+880)</option><option value="+94">🇱🇰 Sri Lanka (+94)</option><option value="+977">🇳🇵 Nepal (+977)</option></select><input className="field" type="tel" inputMode="tel" autoComplete="tel-national" value={mobile} onChange={(e) => setMobile(e.target.value.replace(/[^\d\s-]/g, ''))} placeholder="98765 43210" required /></div></label>
        <label className="block text-sm font-medium text-ink"><span className="mb-1.5 block">Create password</span><span className="relative block"><input className="field pr-10" type={show ? 'text' : 'password'} autoComplete="new-password" minLength={8} value={password} onChange={(e) => setPassword(e.target.value)} required /><button type="button" className="absolute right-3 top-3 text-muted" onClick={() => setShow(!show)} aria-label={show ? 'Hide password' : 'Show password'}>{show ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}</button></span><span className="mt-1.5 block text-xs text-muted">At least 8 characters</span></label>
        <Field label="Confirm password" type={show ? 'text' : 'password'} autoComplete="new-password" value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} required />
        {error && <div className="rounded-xl border border-red-100 bg-red-50 p-3 text-sm text-red-700">{error}</div>}
        <Button type="submit" className="h-12 w-full" loading={loading}>Create my account<ArrowRight className="h-4 w-4" /></Button>
      </form>}
      {error && !profile && <div className="rounded-xl border border-red-100 bg-red-50 p-4 text-sm text-red-700">{error}</div>}
      <p className="mt-6 flex items-center justify-center gap-2 text-xs text-muted"><ShieldCheck className="h-4 w-4" />Your Google password is never shared with ServiBrief.</p>
    </div></main>
  </div>
}
