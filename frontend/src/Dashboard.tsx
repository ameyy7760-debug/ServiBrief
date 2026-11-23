import { useCallback, useEffect, useState } from 'react'
import { ArrowDownRight, ArrowRight, ArrowUpRight, BriefcaseBusiness, CircleDollarSign, Clock3, FileCheck2, Plus, ReceiptText, Users } from 'lucide-react'
import { Link, useNavigate } from 'react-router-dom'
import { Area, AreaChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { api, type ApiError } from './api'
import { useAuth } from './auth'
import { Badge, Button, Card, CardHeader, EmptyState, ErrorState, PageHeading, Skeleton, date, entityName, money } from './ui'
import type { Dashboard as DashboardData } from './types'

const metricConfig = [
  { key: 'revenue', label: 'Revenue this month', icon: CircleDollarSign, color: 'text-emerald-600 bg-emerald-50', currency: true },
  { key: 'outstanding', label: 'Outstanding invoices', icon: ReceiptText, color: 'text-amber-600 bg-amber-50', currency: true },
  { key: 'activeJobs', label: 'Active jobs', icon: BriefcaseBusiness, color: 'text-blue-600 bg-blue-50' },
  { key: 'customers', label: 'Total customers', icon: Users, color: 'text-violet-600 bg-violet-50' },
]
export default function Dashboard() {
  const [data, setData] = useState<DashboardData | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const { user } = useAuth()
  const navigate = useNavigate()
  const load = useCallback(() => {
    setLoading(true); setError('')
    api<DashboardData>('/dashboard').then(setData).catch((e: ApiError) => setError(e.message)).finally(() => setLoading(false))
  }, [])
  useEffect(load, [load])
  const metrics = data?.metrics || {}
  const series = (data?.revenueSeries || []).map((entry) => ({ label: entry.label || entry.name || entry.date || '', revenue: Number(entry.revenue || entry.value || 0) }))
  const activity = data?.recentActivity || data?.activity || []
  const jobs = data?.upcomingJobs || []
  const recentInvoices = data?.recentInvoices || []

  return <>
    <PageHeading eyebrow="Overview" title={`Good ${new Date().getHours() < 12 ? 'morning' : new Date().getHours() < 18 ? 'afternoon' : 'evening'}, ${String(user?.fullName || user?.name || 'Admin').split(' ')[0]}`} subtitle="Here’s what’s happening across your business today." action={<div className="flex gap-2"><Button variant="secondary" onClick={() => navigate('/jobs?new=1')}><Plus className="h-4 w-4" />New job</Button><Button onClick={() => navigate('/quotations?new=1')}><FileCheck2 className="h-4 w-4" />Create quote</Button></div>} />
    {error && <div className="mb-5"><ErrorState message={error} retry={load} /></div>}
    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{metricConfig.map(({ key, label, icon: Icon, color, currency }) => <Card className="p-5" key={key}><div className="flex items-start justify-between"><span className={`rounded-xl p-2.5 ${color}`}><Icon className="h-5 w-5" /></span><span className="flex items-center gap-1 text-xs font-semibold text-emerald-600"><ArrowUpRight className="h-3.5 w-3.5" />Live</span></div><p className="mt-4 text-xs font-medium text-muted">{label}</p>{loading ? <div className="mt-2 h-8 w-24 animate-pulse rounded bg-slate-100" /> : <p className="mt-1 text-2xl font-bold tabular-nums text-ink">{error ? '—' : currency ? money(Number(metrics[key])) : Number(metrics[key] || 0).toLocaleString()}</p>}<p className="mt-2 text-[11px] text-slate-400">From connected ServiBrief API</p></Card>)}</div>
    <div className="mt-5 grid gap-5 xl:grid-cols-[1.65fr_1fr]">
      <Card><CardHeader title="Revenue overview" subtitle="Financial activity across recent periods" action={<Button variant="ghost" className="min-h-8 px-3 text-xs" onClick={() => navigate('/reports')}>View report<ArrowRight className="h-3.5 w-3.5" /></Button>} />{loading ? <Skeleton rows={5} /> : series.length ? <div className="h-72 px-2 pb-4 pt-6"><ResponsiveContainer width="100%" height="100%"><AreaChart data={series} margin={{ left: 5, right: 15 }}><defs><linearGradient id="revenue" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor="#2F8F83" stopOpacity={.22}/><stop offset="100%" stopColor="#2F8F83" stopOpacity={0}/></linearGradient></defs><CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#E3E8ED" /><XAxis dataKey="label" tickLine={false} axisLine={false} tick={{ fontSize: 11, fill: '#61707D' }} /><YAxis tickFormatter={(v) => `$${v >= 1000 ? `${Math.round(v / 1000)}k` : v}`} tickLine={false} axisLine={false} tick={{ fontSize: 11, fill: '#61707D' }} /><Tooltip formatter={(value) => money(Number(value))} contentStyle={{ borderRadius: 12, borderColor: '#E3E8ED', fontSize: 12 }} /><Area type="monotone" dataKey="revenue" stroke="#2F8F83" strokeWidth={2.5} fill="url(#revenue)" /></AreaChart></ResponsiveContainer></div> : <EmptyState title="Revenue data will appear here" description={error ? 'Reconnect the API to load your live financial overview.' : 'Once invoices and payments are recorded, this chart will reflect them.'} />}</Card>
      <Card><CardHeader title="Upcoming work" subtitle="Your next scheduled jobs" action={<Link to="/jobs" className="text-xs font-semibold text-brand-600 hover:underline">View all</Link>} />{loading ? <Skeleton rows={4} /> : jobs.length ? <div className="divide-y divide-line px-5">{jobs.slice(0, 5).map((job, i) => <div key={job.id || i} className="flex items-center gap-3 py-4"><span className="grid h-11 w-11 place-items-center rounded-xl bg-brand-50 text-brand-700"><BriefcaseBusiness className="h-5 w-5" /></span><div className="min-w-0 flex-1"><p className="truncate text-sm font-semibold text-ink">{entityName(job)}</p><p className="mt-1 flex items-center gap-1 text-xs text-muted"><Clock3 className="h-3 w-3" />{date(job.date)}</p></div><Badge status={job.status} /></div>)}</div> : <EmptyState title="No upcoming jobs" description="Scheduled work from your ServiBrief API will appear here." />}</Card>
    </div>
    <div className="mt-5 grid gap-5 xl:grid-cols-2">
      <Card><CardHeader title="Recent activity" subtitle="Latest updates across the workspace" action={<Link to="/activity" className="text-xs font-semibold text-brand-600 hover:underline">Full activity</Link>} />{loading ? <Skeleton rows={4} /> : activity.length ? <div className="divide-y divide-line px-5">{activity.slice(0, 5).map((item, i) => <div key={item.id || i} className="flex gap-3 py-3.5"><span className="mt-1 grid h-8 w-8 shrink-0 place-items-center rounded-full bg-slate-100 text-slate-500"><ArrowDownRight className="h-4 w-4" /></span><div className="min-w-0 flex-1"><p className="truncate text-sm font-medium text-ink">{entityName(item)}</p><p className="mt-0.5 line-clamp-1 text-xs text-muted">{item.description || 'Workspace record updated'}</p></div><span className="text-[11px] text-slate-400">{date(item.updatedAt || item.createdAt)}</span></div>)}</div> : <EmptyState title="No recent activity" description="Live workspace events will appear as your team works." />}</Card>
      <Card><CardHeader title="Latest invoices" subtitle="Status and payment progress" action={<Link to="/invoices" className="text-xs font-semibold text-brand-600 hover:underline">All invoices</Link>} />{loading ? <Skeleton rows={4} /> : recentInvoices.length ? <div className="divide-y divide-line px-5">{recentInvoices.slice(0, 5).map((item, i) => <div key={item.id || i} className="flex items-center gap-3 py-4"><span className="font-mono text-xs text-muted">{item.number || `#${item.id || i + 1}`}</span><div className="min-w-0 flex-1"><p className="truncate text-sm font-semibold text-ink">{entityName(item)}</p><p className="mt-0.5 text-xs text-muted">{date(item.createdAt || item.date)}</p></div><span className="text-sm font-bold tabular-nums">{money(item.total || item.amount)}</span><Badge status={item.status} /></div>)}</div> : <EmptyState title="No recent invoices" description="New invoices will appear as they are created." />}</Card>
    </div>
  </>
}
