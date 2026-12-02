import { useCallback, useEffect, useMemo, useState } from 'react'
import { Copy, Download, Edit3, MoreHorizontal, Plus, Search, SlidersHorizontal, Trash2 } from 'lucide-react'
import { create, list, remove, update, type ApiError } from './api'
import { useNavigate } from 'react-router-dom'
import { Badge, Button, Card, EmptyState, ErrorState, Field, IconButton, Modal, PageHeading, SelectField, Skeleton, TextArea, Toast, date, entityName, money } from './ui'
import type { Entity, FieldDefinition } from './types'
import { useAuth } from './auth'

export type PageConfig = {
  resource: string
  singular: string
  title: string
  subtitle: string
  columns: Array<{ key: string; label: string; render?: (item: Entity) => React.ReactNode }>
  fields: FieldDefinition[]
  statuses?: string[]
  renderForm?: (values: Record<string, string>, setValue: (key: string, value: string) => void) => React.ReactNode
  onRow?: (item: Entity) => void
  actions?: React.ReactNode
  newPath?: string
  hideSearch?: boolean
  validate?: (values: Record<string, string>, creating: boolean) => string | null
  deactivate?: boolean
  showCreatorForAdmin?: boolean
}

export default function DataListPage({ config }: { config: PageConfig }) {
  const [items, setItems] = useState<Entity[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [query, setQuery] = useState('')
  const [status, setStatus] = useState('all')
  const [modal, setModal] = useState<Entity | 'new' | null>(null)
  const [values, setValues] = useState<Record<string, string>>({})
  const [saving, setSaving] = useState(false)
  const [menu, setMenu] = useState<string | number | undefined>()
  const [toast, setToast] = useState('')
  const navigate = useNavigate()
  const { user } = useAuth()
  const isAdmin = user?.role !== 'EMPLOYEE'
  const columns = isAdmin && config.showCreatorForAdmin
    ? [...config.columns, { key: 'creatorName', label: 'Added by / Created by', render: (item: Entity) => String(item.creatorName || item.createdBy || '—') }]
    : config.columns
  const load = useCallback(() => {
    setLoading(true); setError('')
    list(config.resource).then(setItems).catch((e: ApiError) => setError(e.message)).finally(() => setLoading(false))
  }, [config.resource])
  useEffect(load, [load])

  useEffect(() => {
    if (config.newPath && new URLSearchParams(location.search).has('new')) navigate(config.newPath)
    else if (new URLSearchParams(location.search).has('new')) setModal('new')
  }, [config.newPath, navigate])

  const filtered = useMemo(() => items.filter((item) => {
    const haystack = Object.values(item).filter((value) => typeof value !== 'object').join(' ').toLowerCase()
    return (!query || haystack.includes(query.toLowerCase())) && (status === 'all' || String(item.status || '').toLowerCase() === status)
  }), [items, query, status])

  const open = (item: Entity | 'new') => {
    setModal(item)
    const base = item === 'new' ? {} : Object.fromEntries(Object.entries(item).map(([key, value]) => [key, String(value ?? '')]))
    setValues(base)
  }
  const save = async (event: React.FormEvent) => {
    event.preventDefault(); setSaving(true)
    try {
      const validationError = config.validate?.(values, modal === 'new')
      if (validationError) { setError(validationError); return }
      const payload = { ...values }
      const result = modal === 'new' ? await create(config.resource, payload) : await update(config.resource, (modal as Entity).id!, payload)
      setItems((current) => modal === 'new' ? [result, ...current] : current.map((item) => item.id === result.id ? result : item))
      setModal(null); setToast(`${config.singular} ${modal === 'new' ? 'created' : 'updated'} successfully`)
    } catch (e) { setError((e as Error).message) } finally { setSaving(false) }
  }
  const removeItem = async (item: Entity) => {
    if (!item.id || !confirm(`${config.deactivate ? 'Deactivate' : 'Delete'} ${entityName(item)}?`)) return
    try { await remove(config.resource, item.id); setItems((current) => config.deactivate ? current.map((entry) => entry.id === item.id ? { ...entry, active: false, status: 'Inactive' } : entry) : current.filter((entry) => entry.id !== item.id)); setToast(`${config.singular} ${config.deactivate ? 'deactivated' : 'deleted'}`) } catch (e) { setError((e as Error).message) }
  }
  const renderField = (field: FieldDefinition) => {
    const common = { name: field.name, label: field.label, placeholder: field.placeholder, required: field.required && !(field.type === 'password' && modal !== 'new'), minLength: field.minLength, value: values[field.name] || '', autoComplete: field.type === 'password' ? 'new-password' : undefined, onChange: (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement>) => setValues({ ...values, [field.name]: e.target.value }) }
    if (field.type === 'textarea') return <div key={field.name} className="sm:col-span-2"><TextArea {...common} /></div>
    if (field.type === 'select') return <SelectField key={field.name} {...common}><option value="">Select...</option>{field.options?.map((option) => <option key={option} value={option}>{option}</option>)}</SelectField>
    return <Field key={field.name} type={field.type || 'text'} {...common} className={field.wide ? 'sm:col-span-2' : ''} />
  }
  const canMutate = (item: Entity) => isAdmin || config.resource !== 'catalogue'
    || String(item.createdBy || '').toLowerCase() === String(user?.email || '').toLowerCase()

  return <>
    <PageHeading title={config.title} subtitle={config.subtitle} action={<div className="flex gap-2">{config.actions}<Button onClick={() => config.newPath ? navigate(config.newPath) : open('new')}><Plus className="h-4 w-4" />Add {config.singular.toLowerCase()}</Button></div>} />
    {error && !modal && <div className="mb-4"><ErrorState message={error} retry={load} /></div>}
    <Card>
      <div className="flex flex-col gap-3 border-b border-line p-4 sm:flex-row sm:items-center">{!config.hideSearch && <label className="relative flex-1 sm:max-w-sm"><Search className="absolute left-3 top-3 h-4 w-4 text-muted" /><input className="field pl-10" value={query} onChange={(e) => setQuery(e.target.value)} placeholder={`Search ${config.title.toLowerCase()}...`} /></label>}<div className="flex items-center gap-2"><SlidersHorizontal className="h-4 w-4 text-muted" /><select className="field min-w-36" value={status} onChange={(e) => setStatus(e.target.value)} aria-label="Filter by status"><option value="all">All statuses</option>{(config.statuses || [...new Set(items.map((item) => String(item.status)).filter(Boolean))]).map((item) => <option key={item} value={item.toLowerCase()}>{item}</option>)}</select></div><span className="ml-auto text-xs text-muted">{filtered.length} records</span></div>
      {loading ? <Skeleton rows={6} /> : filtered.length === 0 && !error ? <EmptyState title={`No ${config.title.toLowerCase()} found`} description={query || status !== 'all' ? 'Try adjusting your search or filters.' : `Add a ${config.singular.toLowerCase()} to start tracking it in ServiBrief.`} /> :
      <div className="overflow-x-auto"><table className="w-full min-w-[720px] text-left"><thead className="bg-slate-50/80"><tr>{columns.map((column) => <th key={column.key} className="px-5 py-3 text-[11px] font-bold uppercase tracking-wider text-muted">{column.label}</th>)}<th className="w-16 px-4 py-3"><span className="sr-only">Actions</span></th></tr></thead><tbody className="divide-y divide-line">{filtered.map((item, index) => <tr key={item.id || index} className="group hover:bg-slate-50/60">{columns.map((column, columnIndex) => <td key={column.key} className="table-cell">{column.render ? column.render(item) : columnIndex === 0 ? (canMutate(item) ? <button onClick={() => config.onRow ? config.onRow(item) : open(item)} className="font-semibold text-brand-700 hover:underline">{entityName(item)}</button> : <span className="font-semibold text-ink">{entityName(item)}</span>) : valueCell(item[column.key], column.key)}</td>)}<td className="relative px-4 py-4"><IconButton aria-label="Record actions" onClick={() => setMenu(menu === (item.id || index) ? undefined : item.id || index)}><MoreHorizontal className="h-4 w-4" /></IconButton>{menu === (item.id || index) && <div className="absolute right-4 top-12 z-20 w-40 rounded-xl border border-line bg-white p-1.5 shadow-xl">{canMutate(item) && <><button className="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-sm hover:bg-slate-50" onClick={() => { if (config.onRow) config.onRow(item); else open(item); setMenu(undefined) }}><Edit3 className="h-4 w-4" />Edit</button><button className="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-sm hover:bg-slate-50" onClick={() => { navigator.clipboard.writeText(window.location.origin + '/' + config.resource + '/' + item.id); setToast('Share link copied'); setMenu(undefined) }}><Copy className="h-4 w-4" />Copy link</button><button className="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-sm text-red-600 hover:bg-red-50" onClick={() => removeItem(item)}><Trash2 className="h-4 w-4" />Delete</button></>}</div>}</td></tr>)}</tbody></table></div>}
    </Card>
    {modal && <Modal title={`${modal === 'new' ? 'Add' : 'Edit'} ${config.singular.toLowerCase()}`} subtitle="Changes are securely saved to your ServiBrief workspace." onClose={() => setModal(null)}><form onSubmit={save}><div className="grid gap-4 p-6 sm:grid-cols-2">{config.renderForm ? config.renderForm(values, (key, value) => setValues({ ...values, [key]: value })) : config.fields.map(renderField)}</div>{error && <div className="px-6"><ErrorState message={error} /></div>}<footer className="sticky bottom-0 flex justify-end gap-2 border-t border-line bg-white px-6 py-4"><Button type="button" variant="secondary" onClick={() => setModal(null)}>Cancel</Button><Button loading={saving} type="submit">Save {config.singular.toLowerCase()}</Button></footer></form></Modal>}
    {toast && <Toast message={toast} onClose={() => setToast('')} />}
  </>
}

function valueCell(value: unknown, key: string) {
  if (key === 'status') return <Badge status={String(value || 'draft')} />
  if (['amount', 'total', 'balance', 'value', 'price'].includes(key)) return <span className="font-semibold tabular-nums text-ink">{money(value as string | number | undefined)}</span>
  if (/date/i.test(key)) return <span className="text-muted">{date(String(value || ''))}</span>
  if (typeof value === 'object' && value !== null && 'name' in value) return String((value as { name: string }).name)
  return <span className="text-muted">{String(value ?? '—')}</span>
}

export function ExportButton() {
  return <Button variant="secondary" onClick={() => window.print()}><Download className="h-4 w-4" />Export</Button>
}
