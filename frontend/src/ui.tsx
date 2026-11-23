import { useEffect, type ButtonHTMLAttributes, type InputHTMLAttributes, type ReactNode, type SelectHTMLAttributes, type TextareaHTMLAttributes } from 'react'
import { AlertCircle, Check, ChevronDown, Inbox, Loader2, X } from 'lucide-react'
import type { Entity, Status } from './types'

export function Button({ children, variant = 'primary', loading, className = '', ...props }: ButtonHTMLAttributes<HTMLButtonElement> & { variant?: 'primary' | 'secondary' | 'ghost' | 'danger'; loading?: boolean }) {
  const variants = {
    primary: 'bg-brand-700 text-white hover:bg-brand-900 shadow-sm',
    secondary: 'bg-white text-ink border border-line hover:bg-slate-50',
    ghost: 'bg-transparent text-muted hover:bg-slate-100 hover:text-ink',
    danger: 'bg-red-600 text-white hover:bg-red-700',
  }
  return <button className={`inline-flex min-h-10 items-center justify-center gap-2 rounded-xl px-4 py-2 text-sm font-semibold transition disabled:pointer-events-none disabled:opacity-50 ${variants[variant]} ${className}`} disabled={loading || props.disabled} {...props}>{loading && <Loader2 className="h-4 w-4 animate-spin" />}{children}</button>
}

export function IconButton({ children, ...props }: ButtonHTMLAttributes<HTMLButtonElement>) {
  return <button className="inline-flex h-9 w-9 items-center justify-center rounded-lg text-muted transition hover:bg-slate-100 hover:text-brand-700" {...props}>{children}</button>
}

export function Card({ children, className = '' }: { children: ReactNode; className?: string }) {
  return <section className={`rounded-2xl border border-line bg-white shadow-card ${className}`}>{children}</section>
}

export function CardHeader({ title, subtitle, action }: { title: string; subtitle?: string; action?: ReactNode }) {
  return <div className="flex items-start justify-between gap-4 border-b border-line px-5 py-4"><div><h2 className="font-semibold text-ink">{title}</h2>{subtitle && <p className="mt-1 text-xs text-muted">{subtitle}</p>}</div>{action}</div>
}

export function Badge({ status, children }: { status?: Status; children?: ReactNode }) {
  const raw = String(status || '').toLowerCase()
  const color = /paid|approved|completed|active|interested/.test(raw) ? 'bg-emerald-50 text-emerald-700 ring-emerald-200' :
    /overdue|failed|rejected|cancelled/.test(raw) ? 'bg-red-50 text-red-700 ring-red-200' :
    /pending|draft|scheduled|sent/.test(raw) ? 'bg-amber-50 text-amber-700 ring-amber-200' : 'bg-blue-50 text-blue-700 ring-blue-200'
  return <span className={`inline-flex whitespace-nowrap rounded-full px-2.5 py-1 text-[11px] font-semibold capitalize ring-1 ring-inset ${color}`}>{children || status || 'Draft'}</span>
}

export function Field({ label, error, className = '', ...props }: InputHTMLAttributes<HTMLInputElement> & { label: string; error?: string }) {
  return <label className={`block text-sm font-medium text-ink ${className}`}><span className="mb-1.5 block">{label}{props.required && <span className="ml-1 text-red-500">*</span>}</span><input className="field" {...props} />{error && <span className="mt-1 block text-xs text-red-600">{error}</span>}</label>
}

export function SelectField({ label, children, ...props }: SelectHTMLAttributes<HTMLSelectElement> & { label: string; children: ReactNode }) {
  return <label className="block text-sm font-medium text-ink"><span className="mb-1.5 block">{label}{props.required && <span className="ml-1 text-red-500">*</span>}</span><span className="relative block"><select className="field appearance-none pr-9" {...props}>{children}</select><ChevronDown className="pointer-events-none absolute right-3 top-3 h-4 w-4 text-muted" /></span></label>
}

export function TextArea({ label, ...props }: TextareaHTMLAttributes<HTMLTextAreaElement> & { label: string }) {
  return <label className="block text-sm font-medium text-ink"><span className="mb-1.5 block">{label}</span><textarea className="field min-h-24 resize-y" {...props} /></label>
}

export function Modal({ title, subtitle, children, onClose, wide = false }: { title: string; subtitle?: string; children: ReactNode; onClose: () => void; wide?: boolean }) {
  useEffect(() => {
    const handler = (event: KeyboardEvent) => event.key === 'Escape' && onClose()
    document.addEventListener('keydown', handler)
    return () => document.removeEventListener('keydown', handler)
  }, [onClose])
  return <div className="fixed inset-0 z-50 flex items-end justify-center bg-brand-900/40 p-0 backdrop-blur-sm sm:items-center sm:p-5" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
    <div role="dialog" aria-modal="true" aria-label={title} className={`max-h-[94vh] w-full overflow-y-auto rounded-t-3xl bg-white shadow-2xl sm:rounded-3xl ${wide ? 'max-w-4xl' : 'max-w-xl'}`}>
      <header className="sticky top-0 z-10 flex items-start justify-between border-b border-line bg-white px-6 py-5"><div><h2 className="text-lg font-bold text-ink">{title}</h2>{subtitle && <p className="mt-1 text-sm text-muted">{subtitle}</p>}</div><IconButton aria-label="Close dialog" onClick={onClose}><X className="h-5 w-5" /></IconButton></header>
      {children}
    </div>
  </div>
}

export function EmptyState({ title = 'Nothing here yet', description = 'Create your first record to get started.', action }: { title?: string; description?: string; action?: ReactNode }) {
  return <div className="flex flex-col items-center justify-center px-6 py-16 text-center"><span className="mb-4 rounded-2xl bg-slate-100 p-4"><Inbox className="h-7 w-7 text-slate-400" /></span><h3 className="font-semibold text-ink">{title}</h3><p className="mt-1 max-w-sm text-sm text-muted">{description}</p>{action && <div className="mt-5">{action}</div>}</div>
}

export function ErrorState({ message, retry }: { message: string; retry?: () => void }) {
  return <div className="flex items-center gap-3 rounded-xl border border-red-100 bg-red-50 p-4 text-red-800"><AlertCircle className="h-5 w-5 shrink-0" /><div className="flex-1 text-sm"><strong>Unable to load data</strong><p className="mt-0.5 text-red-700">{message}</p></div>{retry && <Button variant="secondary" onClick={retry}>Try again</Button>}</div>
}

export function Skeleton({ rows = 4 }: { rows?: number }) {
  return <div className="space-y-3 p-5">{Array.from({ length: rows }).map((_, index) => <div key={index} className="h-12 animate-pulse rounded-xl bg-slate-100" />)}</div>
}

export function PageHeading({ eyebrow, title, subtitle, action }: { eyebrow?: string; title: string; subtitle: string; action?: ReactNode }) {
  return <div className="mb-6 flex flex-col justify-between gap-4 sm:flex-row sm:items-end"><div>{eyebrow && <p className="mb-1 text-xs font-bold uppercase tracking-widest text-mint">{eyebrow}</p>}<h1 className="text-2xl font-bold tracking-tight text-ink sm:text-[28px]">{title}</h1><p className="mt-1 text-sm text-muted">{subtitle}</p></div>{action}</div>
}

export const money = (value?: number, currency = 'USD') => new Intl.NumberFormat('en-US', { style: 'currency', currency }).format(Number(value) || 0)
export const date = (value?: string) => value ? new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric', year: 'numeric' }).format(new Date(value)) : '—'
export const entityName = (item: Entity) => String(item.name || item.title || item.customerName || item.customer?.name || item.number || 'Untitled')
export function Toast({ message, onClose }: { message: string; onClose: () => void }) {
  useEffect(() => { const timer = setTimeout(onClose, 3500); return () => clearTimeout(timer) }, [onClose])
  return <div role="status" className="fixed bottom-5 right-5 z-[70] flex max-w-sm items-center gap-3 rounded-xl bg-brand-900 px-4 py-3 text-sm text-white shadow-xl"><Check className="h-4 w-4 text-emerald-300" /><span>{message}</span><button onClick={onClose} aria-label="Dismiss"><X className="h-4 w-4" /></button></div>
}
