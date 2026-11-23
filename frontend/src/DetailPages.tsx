import { useEffect, useState } from 'react'
import { ArrowLeft, Building2, Copy, Download, Mail, MapPin, Phone, Plus, Wrench } from 'lucide-react'
import { Link, useParams } from 'react-router-dom'
import { create, get, list, post, update, type ApiError } from './api'
import { Badge, Button, Card, CardHeader, EmptyState, ErrorState, Field, PageHeading, Skeleton, TextArea, Toast, date, entityName, money } from './ui'
import type { Entity } from './types'

const tabs = ['Overview', 'Documents', 'Service history', 'Equipment', 'Payments', 'Reminders'] as const
export function CustomerDetail() {
  const { id = '' } = useParams()
  const [customer, setCustomer] = useState<Entity | null>(null)
  const [tab, setTab] = useState<(typeof tabs)[number]>('Overview')
  const [records, setRecords] = useState<Record<string, Entity[]>>({})
  const [error, setError] = useState('')
  useEffect(() => {
    get('customers', id).then(setCustomer).catch((e: ApiError) => setError(e.message))
  }, [id])
  useEffect(() => {
    const resource = ({ Documents: 'quotations', 'Service history': 'service-reports', Equipment: 'equipment', Payments: 'payments', Reminders: 'reminders' } as Partial<Record<(typeof tabs)[number], string>>)[tab]
    if (resource) list(resource).then((all) => setRecords((current) => ({ ...current, [tab]: all.filter((item) => String(item.customerId || item.customer?.id) === String(id)) }))).catch((e: ApiError) => setError(e.message))
  }, [id, tab])
  if (error) return <ErrorState message={error} />
  if (!customer) return <Skeleton />
  return <>
    <Link to="/customers" className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-brand-600"><ArrowLeft className="h-4 w-4" />Back to customers</Link>
    <PageHeading title={entityName(customer)} subtitle={String(customer.companyName || customer.email || 'Customer profile')} action={<div className="flex gap-2"><Link to={`/quotations?new=1&customer=${id}`}><Button variant="secondary"><Plus className="h-4 w-4" />New quote</Button></Link><Link to={`/jobs?new=1&customer=${id}`}><Button><Plus className="h-4 w-4" />New job</Button></Link></div>} />
    <div className="grid gap-5 lg:grid-cols-[320px_1fr]"><Card className="h-fit p-6"><div className="flex items-center gap-4"><span className="grid h-16 w-16 place-items-center rounded-2xl bg-brand-100 text-xl font-bold text-brand-700">{entityName(customer).charAt(0)}</span><div><h2 className="text-lg font-bold">{entityName(customer)}</h2><Badge status={customer.status || 'active'} /></div></div><div className="mt-6 space-y-4 text-sm"><p className="flex items-start gap-3 text-muted"><Mail className="mt-0.5 h-4 w-4 shrink-0" />{customer.email || 'No email provided'}</p><p className="flex items-start gap-3 text-muted"><Phone className="mt-0.5 h-4 w-4 shrink-0" />{customer.mobile || customer.phone || 'No phone provided'}</p><p className="flex items-start gap-3 text-muted"><Building2 className="mt-0.5 h-4 w-4 shrink-0" />{customer.companyName || 'Individual customer'}</p><p className="flex items-start gap-3 text-muted"><MapPin className="mt-0.5 h-4 w-4 shrink-0" />{String(customer.serviceAddress || customer.address || 'No service address')}</p></div><div className="mt-6 border-t border-line pt-5"><p className="text-xs font-bold uppercase tracking-wider text-muted">Internal notes</p><p className="mt-2 text-sm text-muted">{String(customer.notes || 'No internal notes recorded.')}</p></div></Card>
      <div><Card><div className="overflow-x-auto border-b border-line px-3">{tabs.map((name) => <button key={name} onClick={() => setTab(name)} className={`whitespace-nowrap border-b-2 px-4 py-4 text-sm font-semibold transition ${tab === name ? 'border-brand-700 text-brand-700' : 'border-transparent text-muted hover:text-ink'}`}>{name}</button>)}</div>
        {tab === 'Overview' ? <div className="p-5"><div className="grid gap-4 sm:grid-cols-3">{[['Lifetime value', money(customer.totalValue as number)], ['Outstanding', money(customer.outstanding as number)], ['Completed services', String(customer.completedServices || 0)]].map(([label, value]) => <div key={label} className="rounded-xl bg-slate-50 p-4"><p className="text-xs text-muted">{label}</p><p className="mt-2 text-xl font-bold tabular-nums">{value}</p></div>)}</div><h3 className="mb-4 mt-7 text-sm font-bold">Customer timeline</h3><div className="border-l-2 border-brand-100 pl-5"><div className="relative pb-6"><span className="absolute -left-[27px] top-1 h-3 w-3 rounded-full bg-brand-500 ring-4 ring-white" /><p className="text-sm font-medium">Customer record created</p><p className="mt-1 text-xs text-muted">{date(customer.createdAt)}</p></div></div></div> :
        (records[tab]?.length ? <div className="divide-y divide-line px-5">{records[tab].map((item, i) => <div key={item.id || i} className="flex items-center gap-3 py-4"><span className="grid h-10 w-10 place-items-center rounded-xl bg-slate-100"><Wrench className="h-4 w-4 text-muted" /></span><div className="flex-1"><p className="text-sm font-semibold">{entityName(item)}</p><p className="text-xs text-muted">{date(item.createdAt || item.date)}</p></div><Badge status={item.status} /><span className="font-semibold tabular-nums">{money(item.total || item.amount)}</span></div>)}</div> : <EmptyState title={`No ${tab.toLowerCase()} yet`} description="Records linked to this customer will appear here." />)}
      </Card></div>
    </div>
  </>
}

export function DocumentEditor({ type }: { type: 'quotations' | 'invoices' | 'jobs' }) {
  const { id } = useParams()
  const isNew = id === 'new'
  const [record, setRecord] = useState<Entity>({})
  const [lines, setLines] = useState([{ name: '', description: '', quantity: '1', unitPrice: '0' }])
  const [customers, setCustomers] = useState<Entity[]>([])
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [toast, setToast] = useState('')
  const noun = type === 'jobs' ? 'job' : type === 'quotations' ? 'quotation' : 'invoice'
  useEffect(() => {
    list('customers').then(setCustomers).catch(() => {})
    if (!isNew) get(type, id!).then((item) => { setRecord(item); if (Array.isArray(item.lineItems)) setLines(item.lineItems.map((entry) => ({ name: String((entry as Entity).name || ''), description: String((entry as Entity).description || ''), quantity: String((entry as Entity).quantity || 1), unitPrice: String((entry as Entity).unitPrice || (entry as Entity).amount || 0) }))) }).catch((e: ApiError) => setError(e.message))
  }, [id, isNew, type])
  const total = lines.reduce((sum, line) => sum + Number(line.quantity || 0) * Number(line.unitPrice || 0), 0)
  const save = async () => {
    setSaving(true); setError('')
    const payload = { ...record, customerId: record.customerId || new URLSearchParams(location.search).get('customer'), lineItems: lines, total }
    try {
      const result = isNew ? await create(type, payload) : await update(type, id!, payload)
      setRecord(result); setToast(`${noun[0].toUpperCase() + noun.slice(1)} saved`)
    } catch (e) { setError((e as Error).message) } finally { setSaving(false) }
  }
  const updateLine = (index: number, key: keyof (typeof lines)[number], value: string) => setLines(lines.map((line, i) => i === index ? { ...line, [key]: value } : line))
  return <>
    <PageHeading title={`${isNew ? 'Create' : 'Edit'} ${noun}`} subtitle="Document the work and keep every detail clear." action={<div className="flex gap-2"><Button variant="secondary" onClick={() => window.print()}><Download className="h-4 w-4" />Print / PDF</Button>{type === 'quotations' && !isNew && <Button variant="secondary" onClick={() => post(`/quotations/${id}/convert`).then(() => setToast('Quotation converted')).catch((e: ApiError) => setError(e.message))}>Convert to job</Button>}<Button loading={saving} onClick={save}>Save {noun}</Button></div>} />
    {error && <ErrorState message={error} />}
    <div className="grid gap-5 xl:grid-cols-[1fr_320px]"><Card className="print-area"><div className="border-b border-line p-6"><div className="flex justify-between"><div><p className="text-xs font-bold uppercase tracking-[.2em] text-brand-600">ServiBrief</p><h2 className="mt-2 text-2xl font-bold capitalize">{noun}</h2></div><Badge status={String(record.status || 'draft')} /></div></div><div className="grid gap-4 border-b border-line p-6 sm:grid-cols-2"><label className="block text-sm font-medium">Customer<select className="field mt-1.5" value={String(record.customerId || '')} onChange={(e) => setRecord({ ...record, customerId: e.target.value })} required><option value="">Select customer...</option>{customers.map((customer) => <option key={customer.id} value={customer.id}>{entityName(customer)}</option>)}</select></label><Field label={`${noun[0].toUpperCase() + noun.slice(1)} number`} value={String(record.number || '')} onChange={(e) => setRecord({ ...record, number: e.target.value })} placeholder="Assigned by server if blank" /><Field label="Issue / scheduled date" type="date" value={String(record.date || '').slice(0, 10)} onChange={(e) => setRecord({ ...record, date: e.target.value })} /><Field label="Valid until / due date" type="date" value={String(record.dueDate || '').slice(0, 10)} onChange={(e) => setRecord({ ...record, dueDate: e.target.value })} /></div>
      <div className="p-6"><div className="mb-3 flex items-center justify-between"><h3 className="font-bold">Line items</h3><Button variant="ghost" onClick={() => setLines([...lines, { name: '', description: '', quantity: '1', unitPrice: '0' }])}><Plus className="h-4 w-4" />Add item</Button></div><div className="space-y-3">{lines.map((line, index) => <div key={index} className="grid gap-3 rounded-xl border border-line p-3 sm:grid-cols-[1fr_1.5fr_80px_110px_34px]"><Field label="Service" value={line.name} onChange={(e) => updateLine(index, 'name', e.target.value)} required /><Field label="Description" value={line.description} onChange={(e) => updateLine(index, 'description', e.target.value)} /><Field label="Qty" type="number" min="0" step=".01" value={line.quantity} onChange={(e) => updateLine(index, 'quantity', e.target.value)} /><Field label="Unit price" type="number" min="0" step=".01" value={line.unitPrice} onChange={(e) => updateLine(index, 'unitPrice', e.target.value)} /><button type="button" className="mt-7 text-muted hover:text-red-500" onClick={() => setLines(lines.filter((_, i) => i !== index))} aria-label="Remove line item">×</button></div>)}</div><div className="mt-6 grid gap-5 border-t border-line pt-5 sm:grid-cols-2"><TextArea label="Notes & terms" value={String(record.notes || '')} onChange={(e) => setRecord({ ...record, notes: e.target.value })} placeholder="Add payment terms, scope, or customer-facing notes..." /><div className="ml-auto w-full max-w-xs space-y-3 text-sm"><div className="flex justify-between"><span className="text-muted">Subtotal</span><strong>{money(total)}</strong></div><div className="flex justify-between border-t border-line pt-3 text-lg"><span>Total</span><strong className="text-brand-700">{money(total)}</strong></div><p className="text-xs text-muted">Taxes and final totals are confirmed by the server.</p></div></div></div></Card>
      <div className="space-y-5 no-print"><Card><CardHeader title="Document actions" /><div className="space-y-2 p-4"><Button className="w-full" variant="secondary" onClick={() => { navigator.clipboard.writeText(`${window.location.origin}/share/demo-${id || 'draft'}`); setToast('Demo secure link copied') }}><Copy className="h-4 w-4" />Copy demo share link</Button><Button className="w-full" variant="secondary" onClick={() => window.print()}><Download className="h-4 w-4" />Preview / save PDF</Button></div></Card><Card><CardHeader title="Need to know" subtitle="Browser print guidance" /><p className="p-4 text-xs leading-relaxed text-muted">The print view produces a clean copy suitable for saving as PDF. Use your browser’s Save as PDF destination. A server-generated historical PDF is preferred when supported by the API.</p></Card></div>
    </div>{toast && <Toast message={toast} onClose={() => setToast('')} />}
  </>
}
