import { useEffect, useState } from 'react'
import { ArrowLeft, ArrowRight, Building2, Copy, CreditCard, Download, Mail, MapPin, Phone, Plus, Wrench } from 'lucide-react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api, create, get, list, post, update, type ApiError } from './api'
import { Badge, Button, Card, CardHeader, EmptyState, ErrorState, Field, Modal, PageHeading, SelectField, Skeleton, TextArea, Toast, date, entityName, money } from './ui'
import type { Entity } from './types'
import { canonicalMoney, compareMoney, multiplyMoney, sumMoney } from './decimal'
import { useAuth } from './auth'

const tabs = ['Overview', 'Documents', 'Service history', 'Equipment', 'Payments', 'Reminders'] as const
export function CustomerDetail() {
  const { id = '' } = useParams()
  const { user } = useAuth()
  const [customer, setCustomer] = useState<Entity | null>(null)
  const [tab, setTab] = useState<(typeof tabs)[number]>('Overview')
  const [records, setRecords] = useState<Record<string, Entity[]>>({})
  const [error, setError] = useState('')
  useEffect(() => {
    get<{ customer: Entity }>('customers', id).then((value) => setCustomer(value.customer)).catch((e: ApiError) => setError(e.message))
  }, [id])
  useEffect(() => {
    const resource = ({ Documents: 'quotations', 'Service history': 'service-reports', Equipment: 'equipment', Payments: 'payments', Reminders: 'reminders' } as Partial<Record<(typeof tabs)[number], string>>)[tab]
    if (resource) list(resource).then((all) => setRecords((current) => ({ ...current, [tab]: all.filter((item) => String(item.customerId || item.customer?.id) === String(id)) }))).catch((e: ApiError) => setError(e.message))
  }, [id, tab])
  if (error) return <ErrorState message={error} />
  if (!customer) return <Skeleton />
  return <>
    <Link to="/customers" className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-brand-600"><ArrowLeft className="h-4 w-4" />Back to customers</Link>
    <PageHeading title={entityName(customer)} subtitle={String(customer.companyName || customer.email || 'Customer profile')} action={<Link to={`/quotations?new=1&customer=${id}`}><Button><Plus className="h-4 w-4" />New quote</Button></Link>} />
    <div className="grid gap-5 lg:grid-cols-[320px_1fr]"><Card className="h-fit p-6"><div className="flex items-center gap-4"><span className="grid h-16 w-16 place-items-center rounded-2xl bg-brand-100 text-xl font-bold text-brand-700">{entityName(customer).charAt(0)}</span><div><h2 className="text-lg font-bold">{entityName(customer)}</h2><Badge status={customer.status || 'active'} /></div></div><div className="mt-6 space-y-4 text-sm"><p className="flex items-start gap-3 text-muted"><Mail className="mt-0.5 h-4 w-4 shrink-0" />{customer.email || 'No email provided'}</p><p className="flex items-start gap-3 text-muted"><Phone className="mt-0.5 h-4 w-4 shrink-0" />{customer.mobile || customer.phone || 'No phone provided'}</p><p className="flex items-start gap-3 text-muted"><Building2 className="mt-0.5 h-4 w-4 shrink-0" />{customer.companyName || 'Individual customer'}</p><p className="flex items-start gap-3 text-muted"><MapPin className="mt-0.5 h-4 w-4 shrink-0" />{String(customer.serviceAddress || customer.address || 'No service address')}</p><p className="font-medium text-brand-700">Re-service: {customer.reServiceDate ? date(String(customer.reServiceDate)) : 'Not scheduled'}</p>{user?.role !== 'EMPLOYEE' && <p className="text-xs text-muted">Added by: {String(customer.creatorName || customer.createdBy || 'Unknown')}</p>}</div><div className="mt-6 border-t border-line pt-5"><p className="text-xs font-bold uppercase tracking-wider text-muted">Internal notes</p><p className="mt-2 text-sm text-muted">{String(customer.notes || 'No internal notes recorded.')}</p></div></Card>
      <div><Card><div className="overflow-x-auto border-b border-line px-3">{tabs.map((name) => <button key={name} onClick={() => setTab(name)} className={`whitespace-nowrap border-b-2 px-4 py-4 text-sm font-semibold transition ${tab === name ? 'border-brand-700 text-brand-700' : 'border-transparent text-muted hover:text-ink'}`}>{name}</button>)}</div>
        {tab === 'Overview' ? <div className="p-5"><div className="grid gap-4 sm:grid-cols-3">{[['Lifetime value', money(customer.totalValue as number)], ['Outstanding', money(customer.outstanding as number)], ['Completed services', String(customer.completedServices || 0)]].map(([label, value]) => <div key={label} className="rounded-xl bg-slate-50 p-4"><p className="text-xs text-muted">{label}</p><p className="mt-2 text-xl font-bold tabular-nums">{value}</p></div>)}</div><h3 className="mb-4 mt-7 text-sm font-bold">Customer timeline</h3><div className="border-l-2 border-brand-100 pl-5"><div className="relative pb-6"><span className="absolute -left-[27px] top-1 h-3 w-3 rounded-full bg-brand-500 ring-4 ring-white" /><p className="text-sm font-medium">Customer record created</p><p className="mt-1 text-xs text-muted">{date(customer.createdAt)}</p></div></div></div> :
        (records[tab]?.length ? <div className="divide-y divide-line px-5">{records[tab].map((item, i) => <div key={item.id || i} className="flex items-center gap-3 py-4"><span className="grid h-10 w-10 place-items-center rounded-xl bg-slate-100"><Wrench className="h-4 w-4 text-muted" /></span><div className="flex-1"><p className="text-sm font-semibold">{entityName(item)}</p><p className="text-xs text-muted">{date(item.createdAt || item.date)}</p></div><Badge status={item.status} /><span className="font-semibold tabular-nums">{money(item.total || item.amount)}</span></div>)}</div> : <EmptyState title={`No ${tab.toLowerCase()} yet`} description="Records linked to this customer will appear here." />)}
      </Card></div>
    </div>
  </>
}

export function DocumentEditor({ type }: { type: 'quotations' | 'invoices' | 'jobs' }) {
  const { id } = useParams()
  const navigate = useNavigate()
  const { user } = useAuth()
  const isNew = id === 'new'
  const [record, setRecord] = useState<Entity>({})
  const [lines, setLines] = useState([{ name: '', description: '', quantity: '1', unitPrice: '0' }])
  const [customers, setCustomers] = useState<Entity[]>([])
  const [services, setServices] = useState<Entity[]>([])
  const [customerDetails, setCustomerDetails] = useState({
    customerName: '',
    companyName: '',
    email: '',
    mobile: '',
    billingAddress: '',
    serviceAddress: '',
    notes: '',
  })
  const [saving, setSaving] = useState(false)
  const [currency, setCurrency] = useState('USD')
  const [businessSettings, setBusinessSettings] = useState<Entity>({})
  const [error, setError] = useState('')
  const [toast, setToast] = useState('')
  const [paymentOpen, setPaymentOpen] = useState(false)
  const [paymentAmount, setPaymentAmount] = useState('')
  const [paymentMethod, setPaymentMethod] = useState('BANK_TRANSFER')
  const [paymentReference, setPaymentReference] = useState('')
  const noun = type === 'jobs' ? 'job' : type === 'quotations' ? 'quotation' : 'invoice'
  useEffect(() => {
    const load = async () => {
      const customerItems = await list('customers')
      setCustomers(customerItems)
      const serviceItems = await list('catalogue')
      setServices(serviceItems.filter((service) => String(service.status || 'active').toLowerCase() !== 'inactive'))
      const settings = user?.role === 'EMPLOYEE'
        ? { currency: user.business?.currency || 'USD' }
        : await api<Entity>('/settings')
      setBusinessSettings(settings)
      setCurrency(String(settings.currency || 'USD'))
      if (isNew) {
        const customerId = new URLSearchParams(location.search).get('customer')
        const selected = customerItems.find((customer) => String(customer.id) === customerId)
        if (selected) setCustomerDetailsFrom(selected)
        return
      }
      const item = await get(type, id!)
      setRecord(item)
      setCurrency(String(item.currency || settings.currency || 'USD'))
      if (type === 'quotations' || type === 'invoices') {
        const selected = customerItems.find((customer) => String(customer.id) === String(item.customerId))
        if (selected) setCustomerDetailsFrom(selected)
      }
      setRecord((current) => ({
        ...current,
        date: String(item.issueDate || item.date || ''),
        dueDate: String(item.validUntil || item.dueDate || ''),
        reServiceDate: String(item.reServiceDate || ''),
        notes: String(item.description || item.notes || ''),
      }))
      if (Array.isArray(item.lineItems)) setLines(item.lineItems.map((entry) => ({ name: String((entry as Entity).name || ''), description: String((entry as Entity).description || ''), quantity: String((entry as Entity).quantity || 1), unitPrice: String((entry as Entity).unitPrice || (entry as Entity).amount || 0) })))
    }
    load().catch((e: ApiError) => setError(e.message))
  }, [id, isNew, type, user?.role, user?.business?.currency])
  const setCustomerDetailsFrom = (customer: Entity) => setCustomerDetails({
    customerName: entityName(customer),
    companyName: String(customer.companyName || ''),
    email: String(customer.email || ''),
    mobile: String(customer.mobile || customer.phone || ''),
    billingAddress: String(customer.billingAddress || ''),
    serviceAddress: String(customer.serviceAddress || customer.address || ''),
    notes: String(customer.notes || ''),
  })
  const lineTotals = lines.map((line) => multiplyMoney(line.quantity, line.unitPrice))
  const total = sumMoney(lineTotals.filter((value): value is string => value !== null))
  const save = async (closeAfterSave = false) => {
    if (total === null || total === '0.00' || lineTotals.some((value) => value === null || value === '0.00')) {
      setError('Quantity, unit price, and document total must all be greater than zero.')
      return
    }
    setSaving(true); setError('')
    const selectedCustomerId = record.customerId || new URLSearchParams(location.search).get('customer')
    const payload = {
      ...record,
      ...(type === 'quotations'
        ? { customerDetails, title: record.title || `Quotation for ${customerDetails.customerName}` }
        : {
            customerId: selectedCustomerId,
            ...(selectedCustomerId === 'other' ? { customerDetails } : {}),
          }),
      lineItems: lines,
      total,
      currency,
    }
    try {
      const result = isNew ? await create(type, payload) : await update(type, id!, payload)
      setRecord(result)
      setToast(`${noun[0].toUpperCase() + noun.slice(1)} saved`)
      if (isNew || closeAfterSave) {
        navigate(closeAfterSave ? `/${type}` : `/${type}/${result.id}`, { replace: true, state: { saved: true } })
      }
    } catch (e) { setError((e as Error).message) } finally { setSaving(false) }
  }
  const proceedToInvoice = async () => {
    if (!id || isNew) return
    setSaving(true); setError('')
    try {
      const invoice = record.convertedInvoiceId
        ? await get<Entity>('invoices', String(record.convertedInvoiceId))
        : await post<Entity>(`/quotations/${id}/convert`)
      setToast('Quotation sent to invoice')
      navigate(`/invoices/${invoice.id}`)
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setSaving(false)
    }
  }
  const openPayment = (partial: boolean) => {
    const balance = String(record.balance ?? record.total ?? 0)
    setPaymentAmount(partial ? '' : balance)
    setPaymentReference('')
    setPaymentOpen(true)
  }
  const recordPayment = async (event: React.FormEvent) => {
    event.preventDefault()
    const amount = canonicalMoney(paymentAmount)
    const balance = String(record.balance ?? record.total ?? 0)
    const comparison = amount === null ? null : compareMoney(amount, balance)
    if (amount === null || amount === '0.00' || comparison === null || comparison > 0) {
      setError(`Enter an amount greater than zero with at most two decimal places and no more than ${money(balance, currency)}.`)
      return
    }
    setSaving(true); setError('')
    try {
      await post('/payments', { invoiceId: record.id, amount, method: paymentMethod, reference: paymentReference, paidOn: new Date().toISOString().slice(0, 10) })
      const refreshed = await get<Entity>('invoices', String(record.id))
      setRecord({
        ...refreshed,
        date: String(refreshed.issueDate || ''),
        dueDate: String(refreshed.dueDate || refreshed.validUntil || ''),
        reServiceDate: String(refreshed.reServiceDate || ''),
        notes: String(refreshed.description || ''),
      })
      setPaymentOpen(false)
      setToast(compareMoney(amount, balance) === 0 ? 'Invoice marked fully paid' : 'Partial payment recorded')
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setSaving(false)
    }
  }
  const updateLine = (index: number, key: keyof (typeof lines)[number], value: string) => setLines(lines.map((line, i) => i === index ? { ...line, [key]: value } : line))
  const selectService = (index: number, serviceId: string) => {
    const service = services.find((item) => String(item.id) === serviceId)
    if (!service) return updateLine(index, 'name', serviceId)
    setLines(lines.map((line, i) => i === index ? {
      ...line,
      name: String(service.name || ''),
      description: String(service.description || ''),
      unitPrice: String(service.price ?? service.unitPrice ?? 0),
    } : line))
  }
  return <>
    <Link to={`/${type}`} className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-brand-600"><ArrowLeft className="h-4 w-4" />Back to {type === 'quotations' ? 'quotations' : type}</Link>
    <PageHeading title={`${isNew ? 'Create' : 'Edit'} ${noun}`} subtitle={type === 'quotations' ? 'Save your quotation, or proceed to a prefilled invoice when the work is ready to bill.' : 'Review the prefilled details from the quotation and save your invoice.'} action={<div className="flex gap-2"><Button variant="secondary" onClick={() => window.print()}><Download className="h-4 w-4" />Print / PDF</Button>{type === 'quotations' && !isNew && <Button loading={saving} onClick={proceedToInvoice}>{record.convertedInvoiceId ? 'Open invoice' : 'Proceed to invoice'}<ArrowRight className="h-4 w-4" /></Button>}<Button variant="secondary" loading={saving} onClick={() => save(true)}>Save & close</Button><Button loading={saving} onClick={() => save(false)}>Save {noun}</Button></div>} />
    {error && <ErrorState message={error} />}
    <div className="grid gap-5 xl:grid-cols-[1fr_320px]"><Card className="print-area"><div className="border-b border-line p-6" data-testid="document-letterhead"><div className="flex flex-col justify-between gap-5 sm:flex-row"><div className="min-w-0"><p className="text-xl font-bold text-brand-900">{String(businessSettings.businessName || 'ServiBrief')}</p>{Boolean(businessSettings.ownerName) && <p className="mt-1 text-sm font-medium text-ink">{String(businessSettings.ownerName)}</p>}<div className="mt-2 space-y-0.5 text-xs text-muted"><p>{[businessSettings.email, businessSettings.mobile].filter(Boolean).map(String).join(' · ') || 'Business contact details not configured'}</p>{Boolean(businessSettings.website) && <p>{String(businessSettings.website)}</p>}{Boolean(businessSettings.taxNumber) && <p>Tax registration: {String(businessSettings.taxNumber)}</p>}{Boolean(businessSettings.address) && <p className="max-w-xl whitespace-pre-line">{String(businessSettings.address)}</p>}</div></div><div className="shrink-0 text-left sm:text-right"><p className="text-xs font-bold uppercase tracking-[.2em] text-brand-600">ServiBrief document</p><h2 className="mt-2 text-2xl font-bold capitalize">{noun}</h2><div className="mt-2"><Badge status={String(record.status || 'draft')} /></div></div></div></div><div className="grid gap-4 border-b border-line p-6 sm:grid-cols-2">{type === 'quotations' ? <>
        <div className="sm:col-span-2 rounded-xl border border-brand-100 bg-brand-50/50 p-4"><div className="mb-4"><h3 className="font-bold text-brand-900">Customer details</h3><p className="mt-1 text-xs text-muted">These details will be saved to the customer section and linked to this quotation.</p></div><div className="grid gap-4 sm:grid-cols-2">
          <Field label="Customer name" value={customerDetails.customerName} onChange={(e) => setCustomerDetails({ ...customerDetails, customerName: e.target.value })} placeholder="Enter customer or contact name" required />
          <Field label="Company name" value={customerDetails.companyName} onChange={(e) => setCustomerDetails({ ...customerDetails, companyName: e.target.value })} placeholder="Optional company name" />
          <Field label="Email address" type="email" value={customerDetails.email} onChange={(e) => setCustomerDetails({ ...customerDetails, email: e.target.value })} placeholder="customer@example.com" />
          <Field label="Mobile number" type="tel" value={customerDetails.mobile} onChange={(e) => setCustomerDetails({ ...customerDetails, mobile: e.target.value })} placeholder="+91 98765 43210" />
          <Field label="Billing address" value={customerDetails.billingAddress} onChange={(e) => setCustomerDetails({ ...customerDetails, billingAddress: e.target.value })} />
          <Field label="Service address" value={customerDetails.serviceAddress} onChange={(e) => setCustomerDetails({ ...customerDetails, serviceAddress: e.target.value })} />
          <div className="sm:col-span-2"><TextArea label="Customer notes" value={customerDetails.notes} onChange={(e) => setCustomerDetails({ ...customerDetails, notes: e.target.value })} placeholder="Internal customer notes (not shown as service terms)" /></div>
        </div></div>
      </> : <><label className="block text-sm font-medium">Customer<select className="field mt-1.5" value={String(record.customerId || '')} onChange={(e) => setRecord({ ...record, customerId: e.target.value })} required><option value="">Select customer...</option>{customers.map((customer) => <option key={customer.id} value={customer.id}>{entityName(customer)}</option>)}{isNew && <option value="other">Other customer</option>}</select></label>{String(record.customerId) === 'other' && <div className="sm:col-span-2 rounded-xl border border-brand-100 bg-brand-50/50 p-4"><div className="mb-4"><h3 className="font-bold text-brand-900">Other customer details</h3><p className="mt-1 text-xs text-muted">This customer and all invoice details will be saved to ServiBrief.</p></div><div className="grid gap-4 sm:grid-cols-2">
        <Field label="Customer name" value={customerDetails.customerName} onChange={(e) => setCustomerDetails({ ...customerDetails, customerName: e.target.value })} required />
        <Field label="Company name" value={customerDetails.companyName} onChange={(e) => setCustomerDetails({ ...customerDetails, companyName: e.target.value })} />
        <Field label="Email address" type="email" value={customerDetails.email} onChange={(e) => setCustomerDetails({ ...customerDetails, email: e.target.value })} />
        <Field label="Mobile number" type="tel" value={customerDetails.mobile} onChange={(e) => setCustomerDetails({ ...customerDetails, mobile: e.target.value })} required />
        <Field label="Billing address" value={customerDetails.billingAddress} onChange={(e) => setCustomerDetails({ ...customerDetails, billingAddress: e.target.value })} />
        <Field label="Service address" value={customerDetails.serviceAddress} onChange={(e) => setCustomerDetails({ ...customerDetails, serviceAddress: e.target.value })} />
        <div className="sm:col-span-2"><TextArea label="Customer notes" value={customerDetails.notes} onChange={(e) => setCustomerDetails({ ...customerDetails, notes: e.target.value })} /></div>
      </div></div>}</>}<div className="block text-sm font-medium"><span className="mb-1.5 block">{noun[0].toUpperCase() + noun.slice(1)} number</span><div className="field flex items-center bg-slate-50 text-muted">{record.number ? <span className="font-mono font-semibold text-brand-700">{String(record.number)}</span> : <span>Generated automatically when saved</span>}</div></div><Field label={type === 'quotations' ? 'Quotation date' : 'Invoice date'} type="date" value={String(record.date || '').slice(0, 10)} onChange={(e) => setRecord({ ...record, date: e.target.value })} />{type === 'invoices' && <Field label="Re-service date" type="date" value={String(record.reServiceDate || '').slice(0, 10)} onChange={(e) => setRecord({ ...record, reServiceDate: e.target.value })} />}</div>
      <div className="p-6"><div className="mb-3 flex items-center justify-between"><div><h3 className="font-bold">Line items</h3><p className="mt-1 text-xs text-muted">Choose a service from your catalogue. Prices are shown in {currency}.</p></div><Button variant="ghost" onClick={() => setLines([...lines, { name: '', description: '', quantity: '1', unitPrice: '0' }])}><Plus className="h-4 w-4" />Add item</Button></div><div className="space-y-3">{lines.map((line, index) => <div key={index} className="grid gap-3 rounded-xl border border-line p-3 sm:grid-cols-[1fr_1.5fr_80px_110px_34px]"><label className="block text-sm font-medium text-ink"><span className="mb-1.5 block">Service</span><select className="field" value={services.find((service) => service.name === line.name)?.id || ''} onChange={(e) => selectService(index, e.target.value)} required><option value="">Select from catalogue...</option>{services.map((service) => <option key={service.id} value={service.id}>{String(service.name)}{service.category ? ` — ${service.category}` : ''}</option>)}{line.name && !services.some((service) => service.name === line.name) && <option value={line.name}>{line.name} (saved value)</option>}</select></label><Field label="Description" value={line.description} onChange={(e) => updateLine(index, 'description', e.target.value)} /><Field label="Qty" type="number" min="0.01" step=".01" value={line.quantity} onChange={(e) => updateLine(index, 'quantity', e.target.value)} /><Field label={`Unit price (${currency})`} type="number" min="0.01" step=".01" value={line.unitPrice} onChange={(e) => updateLine(index, 'unitPrice', e.target.value)} /><button type="button" className="mt-7 text-muted hover:text-red-500" onClick={() => setLines(lines.filter((_, i) => i !== index))} aria-label="Remove line item">×</button></div>)}</div><div className="mt-6 grid gap-5 border-t border-line pt-5 sm:grid-cols-2"><TextArea label="Notes & terms" value={String(record.notes || '')} onChange={(e) => setRecord({ ...record, notes: e.target.value })} placeholder="Add payment terms, scope, or customer-facing notes..." /><div className="ml-auto w-full max-w-xs space-y-3 text-sm"><div className="flex justify-between"><span className="text-muted">Subtotal</span><strong>{money(total ?? '0.00', currency)}</strong></div><div className="flex justify-between border-t border-line pt-3 text-lg"><span>Total</span><strong className="text-brand-700">{money(total ?? '0.00', currency)}</strong></div><p className="text-xs text-muted">Currency: {currency}. Zero-value documents are not allowed.</p></div></div></div></Card>
      <div className="space-y-5 no-print">{type === 'invoices' && <Card><CardHeader title="Payment status" /><div className="p-4"><div className="grid grid-cols-2 gap-3 text-sm"><div className="rounded-xl bg-slate-50 p-3"><p className="text-xs text-muted">Invoice total</p><p className="mt-1 font-bold">{money(record.total, currency)}</p></div><div className="rounded-xl bg-amber-50 p-3"><p className="text-xs text-muted">Remaining</p><p className="mt-1 font-bold text-amber-800">{money(record.balance ?? record.total, currency)}</p></div></div>{compareMoney(record.balance ?? record.total ?? '0', '0.00') !== 0 ? <div className="mt-3 grid gap-2"><Button className="w-full" onClick={() => openPayment(true)}><CreditCard className="h-4 w-4" />Record partial payment</Button><Button className="w-full" variant="secondary" onClick={() => openPayment(false)}>Mark fully paid</Button></div> : <div className="mt-3 rounded-xl bg-emerald-50 p-3 text-center text-sm font-semibold text-emerald-700">Invoice is fully paid</div>}</div></Card>}<Card><CardHeader title="Document actions" /><div className="space-y-2 p-4"><Button className="w-full" variant="secondary" onClick={() => { navigator.clipboard.writeText(`${window.location.origin}/share/demo-${id || 'draft'}`); setToast('Demo secure link copied') }}><Copy className="h-4 w-4" />Copy demo share link</Button><Button className="w-full" variant="secondary" onClick={() => window.print()}><Download className="h-4 w-4" />Preview / save PDF</Button></div></Card><Card><CardHeader title="Need to know" subtitle="Browser print guidance" /><p className="p-4 text-xs leading-relaxed text-muted">The print view produces a clean copy suitable for saving as PDF. Use your browser’s Save as PDF destination. A server-generated historical PDF is preferred when supported by the API.</p></Card></div>
    </div>{toast && <Toast message={toast} onClose={() => setToast('')} />}
    {paymentOpen && <Modal title={`Payment for ${record.number}`} subtitle={`Remaining balance ${money(record.balance ?? record.total, currency)}`} onClose={() => setPaymentOpen(false)}><form onSubmit={recordPayment}><div className="grid gap-4 p-6 sm:grid-cols-2"><Field label={`Payment amount (${currency})`} type="number" min="0.01" step="0.01" max={String(record.balance ?? record.total ?? 0)} value={paymentAmount} onChange={(e) => setPaymentAmount(e.target.value)} required /><SelectField label="Payment method" value={paymentMethod} onChange={(e) => setPaymentMethod(e.target.value)}><option value="BANK_TRANSFER">Bank transfer</option><option value="UPI">UPI</option><option value="CASH">Cash</option><option value="CARD">Card</option><option value="CHEQUE">Cheque</option><option value="OTHER">Other</option></SelectField><div className="sm:col-span-2"><Field label="Transaction reference" value={paymentReference} onChange={(e) => setPaymentReference(e.target.value)} /></div></div><footer className="flex justify-end gap-2 border-t border-line px-6 py-4"><Button type="button" variant="secondary" onClick={() => setPaymentOpen(false)}>Cancel</Button><Button type="submit" loading={saving}>Save payment</Button></footer></form></Modal>}
  </>
}
