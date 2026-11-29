import { useEffect, useState } from 'react'
import { Check, ChevronRight, CircleDollarSign, Download, Mail, ShieldCheck, TrendingUp, Zap } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { api, list, post, type ApiError } from './api'
import DataListPage, { ExportButton } from './DataListPage'
import { Badge, Button, Card, CardHeader, EmptyState, ErrorState, Field, Modal, PageHeading, SelectField, Skeleton, TextArea, Toast, date, entityName, money } from './ui'
import type { Entity } from './types'
import { update } from './api'
import { planCards, visibilityRows } from './plans'
import { canonicalMoney, compareMoney, subtractMoney } from './decimal'

const customerFields = [
  { name: 'name', label: 'Customer name', required: true },
  { name: 'companyName', label: 'Company name' },
  { name: 'email', label: 'Email address', type: 'email' as const },
  { name: 'mobile', label: 'Mobile number', type: 'tel' as const },
  { name: 'reServiceDate', label: 'Re-service date', type: 'date' as const },
  { name: 'billingAddress', label: 'Billing address', type: 'textarea' as const },
  { name: 'serviceAddress', label: 'Service address', type: 'textarea' as const },
  { name: 'notes', label: 'Internal notes', type: 'textarea' as const },
]
export function CustomersPage() {
  const navigate = useNavigate()
  return <DataListPage config={{ resource: 'customers', singular: 'Customer', title: 'Customers', subtitle: 'Every customer, conversation, and service in one place.', hideSearch: true, showCreatorForAdmin: true, columns: [{ key: 'name', label: 'Customer', render: (item) => <div className="flex items-center gap-3"><span className="grid h-10 w-10 place-items-center rounded-xl bg-brand-100 font-bold text-brand-700">{entityName(item).charAt(0)}</span><div><button className="font-semibold text-brand-700 hover:underline" onClick={() => navigate(`/customers/${item.id}`)}>{entityName(item)}</button><p className="mt-0.5 text-xs text-muted">{item.companyName as string || 'Individual customer'}</p></div></div> }, { key: 'email', label: 'Email' }, { key: 'mobile', label: 'Mobile' }, { key: 'reServiceDate', label: 'Re-service date' }, { key: 'status', label: 'Status' }], fields: customerFields, statuses: ['Active', 'Inactive'], actions: <ExportButton /> }} />
}

const documentColumns = [
  { key: 'number', label: 'Reference', render: (item: Entity) => <button onClick={() => window.dispatchEvent(new CustomEvent('servibrief-document-open', { detail: item }))} className="text-left"><p className="font-semibold text-brand-700">{item.number || item.reference || `#${item.id}`}</p><p className="mt-0.5 text-xs text-muted">{entityName(item)}</p></button> },
  { key: 'customerName', label: 'Customer', render: (item: Entity) => String(item.customerName || item.customer?.name || item.customer || '—') },
  { key: 'status', label: 'Status' },
  { key: 'date', label: 'Date' },
  { key: 'total', label: 'Amount' },
]
export function DocumentsPage({ type }: { type: 'quotations' | 'invoices' }) {
  const navigate = useNavigate()
  const [paymentInvoice, setPaymentInvoice] = useState<Entity | null>(null)
  const [paymentAmount, setPaymentAmount] = useState('')
  const [paymentMethod, setPaymentMethod] = useState('BANK_TRANSFER')
  const [paymentReference, setPaymentReference] = useState('')
  const [savingPayment, setSavingPayment] = useState(false)
  const [paymentError, setPaymentError] = useState('')
  const [paymentToast, setPaymentToast] = useState('')
  const [reload, setReload] = useState(0)
  useEffect(() => {
    const openDocument = (event: Event) => {
      const item = (event as CustomEvent<Entity>).detail
      if (item?.id) navigate(`/${type}/${item.id}`)
    }
    window.addEventListener('servibrief-document-open', openDocument)
    return () => window.removeEventListener('servibrief-document-open', openDocument)
  }, [navigate, type])
  const quotation = type === 'quotations'
  const openPayment = (invoice: Entity) => {
    setPaymentInvoice(invoice)
    setPaymentAmount(String(invoice.balance ?? invoice.total ?? 0))
    setPaymentReference('')
    setPaymentError('')
  }
  const savePayment = async (event: React.FormEvent) => {
    event.preventDefault()
    if (!paymentInvoice?.id) return
    const amount = canonicalMoney(paymentAmount)
    const balance = String(paymentInvoice.balance ?? paymentInvoice.total ?? 0)
    const comparison = amount === null ? null : compareMoney(amount, balance)
    if (amount === null || amount === '0.00' || comparison === null || comparison > 0) {
      setPaymentError(`Enter an amount greater than zero and no more than the remaining ${money(paymentInvoice.balance ?? paymentInvoice.total, String(paymentInvoice.currency || 'USD'))}.`)
      return
    }
    setSavingPayment(true); setPaymentError('')
    try {
      await post('/payments', {
        invoiceId: paymentInvoice.id,
        amount,
        method: paymentMethod,
        reference: paymentReference,
        paidOn: new Date().toISOString().slice(0, 10),
      })
      setPaymentInvoice(null)
      setPaymentToast(compareMoney(amount, balance) === 0 ? 'Invoice marked paid' : 'Partial payment recorded')
      setReload((value) => value + 1)
    } catch (e) {
      setPaymentError((e as Error).message)
    } finally {
      setSavingPayment(false)
    }
  }
  const columns = quotation ? documentColumns : [
    ...documentColumns.slice(0, 4),
    { key: 'total', label: 'Invoice total', render: (item: Entity) => <span className="font-semibold tabular-nums">{money(item.total, String(item.currency || 'USD'))}</span> },
    { key: 'paid', label: 'Paid', render: (item: Entity) => money(subtractMoney(item.total ?? 0, item.balance ?? item.total ?? 0) ?? '0.00', String(item.currency || 'USD')) },
    { key: 'balance', label: 'Remaining', render: (item: Entity) => <span className="font-semibold text-amber-700">{money(item.balance ?? item.total, String(item.currency || 'USD'))}</span> },
    { key: 'paymentAction', label: 'Payment', render: (item: Entity) => compareMoney(item.balance ?? item.total ?? 0, '0.00') === 1 ? <Button variant="secondary" className="min-h-8 px-3 text-xs" onClick={() => openPayment(item)}>Record payment</Button> : <Badge status="paid">Paid</Badge> },
  ]
  return <>
    <DataListPage key={reload} config={{ resource: type, newPath: `/${type}/new`, singular: quotation ? 'Quotation' : 'Invoice', title: quotation ? 'Quotations' : 'Invoices', subtitle: quotation ? 'Create clear proposals, track approval, and turn accepted work into jobs.' : 'Issue professional invoices and stay on top of every payment.', showCreatorForAdmin: true, columns, fields: [{ name: 'customerName', label: 'Customer name', required: true }, { name: 'date', label: quotation ? 'Quotation date' : 'Invoice date', type: 'date', required: true }, ...(!quotation ? [{ name: 'reServiceDate', label: 'Re-service date', type: 'date' as const }] : []), { name: 'total', label: 'Total', type: 'number', required: true }, { name: 'status', label: 'Status', type: 'select', options: quotation ? ['Draft', 'Sent', 'Viewed', 'Approved', 'Rejected', 'Converted'] : ['Draft', 'Pending', 'Partially Paid', 'Paid', 'Overdue', 'Cancelled'] }, { name: 'notes', label: 'Notes & terms', type: 'textarea' }], statuses: quotation ? ['Draft', 'Sent', 'Approved', 'Rejected', 'Converted'] : ['Draft', 'Pending', 'DUE', 'Partially Paid', 'Paid', 'Overdue'], onRow: (item) => navigate(`/${type}/${item.id}`), actions: <ExportButton /> }} />
    {paymentInvoice && <Modal title={`Record payment · ${paymentInvoice.number}`} subtitle={`Remaining balance ${money(paymentInvoice.balance ?? paymentInvoice.total, String(paymentInvoice.currency || 'USD'))}`} onClose={() => setPaymentInvoice(null)}>
      <form onSubmit={savePayment}>
        <div className="grid gap-4 p-6 sm:grid-cols-2">
          <Field label={`Payment amount (${paymentInvoice.currency || 'USD'})`} type="number" min="0.01" step="0.01" max={String(paymentInvoice.balance ?? paymentInvoice.total ?? 0)} value={paymentAmount} onChange={(e) => setPaymentAmount(e.target.value)} required />
          <SelectField label="Payment method" value={paymentMethod} onChange={(e) => setPaymentMethod(e.target.value)}><option value="BANK_TRANSFER">Bank transfer</option><option value="UPI">UPI</option><option value="CASH">Cash</option><option value="CARD">Card</option><option value="CHEQUE">Cheque</option><option value="OTHER">Other</option></SelectField>
          <div className="sm:col-span-2"><Field label="Transaction reference" value={paymentReference} onChange={(e) => setPaymentReference(e.target.value)} placeholder="Optional receipt or transaction number" /></div>
          {paymentError && <div className="sm:col-span-2 rounded-xl bg-red-50 p-3 text-sm text-red-700">{paymentError}</div>}
        </div>
        <footer className="flex justify-between gap-2 border-t border-line px-6 py-4"><Button type="button" variant="secondary" onClick={() => setPaymentAmount(String(paymentInvoice.balance ?? paymentInvoice.total ?? 0))}>Mark fully paid</Button><div className="flex gap-2"><Button type="button" variant="secondary" onClick={() => setPaymentInvoice(null)}>Cancel</Button><Button type="submit" loading={savingPayment}>Record payment</Button></div></footer>
      </form>
    </Modal>}
    {paymentToast && <Toast message={paymentToast} onClose={() => setPaymentToast('')} />}
  </>
}

const catalogueFields = [{ name: 'name', label: 'Service name', required: true }, { name: 'category', label: 'Category', required: true }, { name: 'industry', label: 'Industry' }, { name: 'price', label: 'Default price', type: 'number' as const }, { name: 'unit', label: 'Unit of measure', placeholder: 'visit, hour, item...' }, { name: 'estimatedDuration', label: 'Estimated duration' }, { name: 'nextServiceInterval', label: 'Recommended interval' }, { name: 'description', label: 'Description', type: 'textarea' as const }]
export function CataloguePage() {
  return <DataListPage config={{ resource: 'catalogue', singular: 'Service', title: 'Service Catalogue', subtitle: 'Create reusable services and select them directly while preparing quotations and invoices.', showCreatorForAdmin: true, columns: [{ key: 'name', label: 'Service' }, { key: 'industry', label: 'Industry' }, { key: 'category', label: 'Category' }, { key: 'price', label: 'Default price' }, { key: 'unit', label: 'Unit' }, { key: 'estimatedDuration', label: 'Duration' }, { key: 'status', label: 'Status' }], fields: catalogueFields, statuses: ['Active', 'Inactive'] }} />
}

export function RecurringPage() {
  const [customers, setCustomers] = useState<Entity[]>([])
  useEffect(() => { list('customers').then(setCustomers).catch(() => setCustomers([])) }, [])
  return <DataListPage config={{ resource: 'recurring-plans', singular: 'Plan', title: 'Recurring Services', subtitle: 'Keep preventive maintenance and repeat service running automatically.', showCreatorForAdmin: true, columns: [{ key: 'name', label: 'Service plan' }, { key: 'customerName', label: 'Customer' }, { key: 'frequency', label: 'Frequency' }, { key: 'nextVisitDate', label: 'Next service' }, { key: 'price', label: 'Value' }, { key: 'status', label: 'Status' }], fields: [], renderForm: (values, setValue) => <><Field label="Plan name" required value={values.name || ''} onChange={(e) => setValue('name', e.target.value)} /><SelectField label="Customer" required value={values.customerId || ''} onChange={(e) => setValue('customerId', e.target.value)}><option value="">Select a customer</option>{customers.map((customer) => <option key={customer.id} value={String(customer.id)}>{entityName(customer)}</option>)}</SelectField><SelectField label="Frequency" value={values.frequency || 'MONTHLY'} onChange={(e) => setValue('frequency', e.target.value)}><option value="WEEKLY">Weekly</option><option value="MONTHLY">Monthly</option><option value="QUARTERLY">Quarterly</option><option value="SEMIANNUAL">Semiannual</option><option value="ANNUAL">Annual</option></SelectField><Field label="Start date" type="date" required value={values.startDate || ''} onChange={(e) => setValue('startDate', e.target.value)} /><Field label="Next service date" type="date" value={values.nextVisitDate || ''} onChange={(e) => setValue('nextVisitDate', e.target.value)} /><Field label="Plan value" type="number" value={values.price || ''} onChange={(e) => setValue('price', e.target.value)} /><div className="sm:col-span-2"><TextArea label="Plan notes" value={values.notes || ''} onChange={(e) => setValue('notes', e.target.value)} /></div></>, statuses: ['Active', 'Inactive'] }} />
}

export function RemindersPage() {
  const [customers, setCustomers] = useState<Entity[]>([])
  useEffect(() => { list('customers').then(setCustomers).catch(() => setCustomers([])) }, [])
  return <DataListPage config={{ resource: 'reminders', singular: 'Reminder', title: 'Re-service Reminders', subtitle: 'Bring customers back at the right moment without losing track of follow-up.', showCreatorForAdmin: true, columns: [{ key: 'title', label: 'Reminder' }, { key: 'customerName', label: 'Customer' }, { key: 'dueDate', label: 'Follow-up date' }, { key: 'channel', label: 'Channel' }, { key: 'status', label: 'Status' }], fields: [], renderForm: (values, setValue) => <><Field label="Reminder title" required value={values.title || ''} onChange={(e) => setValue('title', e.target.value)} /><SelectField label="Customer" required value={values.customerId || ''} onChange={(e) => setValue('customerId', e.target.value)}><option value="">Select a customer</option>{customers.map((customer) => <option key={customer.id} value={String(customer.id)}>{entityName(customer)}{customer.mobile || customer.phone ? ` · ${String(customer.mobile || customer.phone)}` : ''}</option>)}</SelectField><Field label="Follow-up date" type="date" required value={values.dueDate || ''} onChange={(e) => setValue('dueDate', e.target.value)} /><SelectField label="Channel" value={values.channel || 'IN_APP'} onChange={(e) => setValue('channel', e.target.value)}><option value="IN_APP">In-app</option><option value="Email">Email</option><option value="Phone">Phone</option><option value="WhatsApp">WhatsApp</option><option value="SMS">SMS</option></SelectField><SelectField label="Status" value={values.status || 'PENDING'} onChange={(e) => setValue('status', e.target.value)}>{['Pending', 'Scheduled', 'Sent', 'Contacted', 'Interested', 'Quote Requested', 'Completed', 'Not Interested', 'Rescheduled'].map((status) => <option key={status} value={status}>{status}</option>)}</SelectField><div className="sm:col-span-2"><TextArea label="Notes" value={values.notes || ''} onChange={(e) => setValue('notes', e.target.value)} /></div></>, statuses: ['Pending', 'Scheduled', 'Sent', 'Contacted', 'Interested', 'Completed', 'Not Interested'] }} />
}

export function ReportsPage({ company = false }: { company?: boolean }) {
  const [data, setData] = useState<Record<string, unknown>>({})
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  useEffect(() => { api<Record<string, unknown>>(company ? '/reports/company' : '/reports').then(setData).catch((e: ApiError) => setError(e.message)).finally(() => setLoading(false)) }, [company])
  const bars = Array.isArray(data.series) ? data.series as Array<Record<string, unknown>> : []
  const exportExcel = () => {
    const rows = [
      ['ServiBrief report'],
      ['Metric', 'Value'],
      ['Revenue', String(data.revenue ?? 0)],
      ['Approved quotations', String(data.approvedQuotations ?? 0)],
      ['Completed jobs', String(data.completedJobs ?? 0)],
      ['Customer retention', `${String(data.retention ?? 0)}%`],
      [],
      ['Month', 'Revenue'],
      ...bars.map((row) => [String(row.label ?? ''), String(row.value ?? row.revenue ?? 0)]),
    ]
    const escapeXml = (value: string) => value.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;').replace(/'/g, '&apos;')
    const xml = `<?xml version="1.0"?>\n<?mso-application progid="Excel.Sheet"?>\n<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet"><Worksheet ss:Name="Report"><Table>${rows.map((row) => `<Row>${row.map((cell) => `<Cell><Data ss:Type="String">${escapeXml(String(cell))}</Data></Cell>`).join('')}</Row>`).join('')}</Table></Worksheet></Workbook>`
    const url = URL.createObjectURL(new Blob([xml], { type: 'application/vnd.ms-excel;charset=utf-8' }))
    const link = document.createElement('a')
    link.href = url
    link.download = `servibrief-report-${new Date().toISOString().slice(0, 10)}.xls`
    link.click()
    URL.revokeObjectURL(url)
  }
  return <>
    <PageHeading eyebrow={company ? 'Max workspace' : 'Insights'} title={company ? 'Company Reports' : 'Reports & Analytics'} subtitle="Turn daily activity into a clearer picture of business performance." />
    {error && <div className="mb-4"><ErrorState message={error} /></div>}
    <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">{[{ label: 'Revenue', icon: CircleDollarSign, key: 'revenue' }, { label: 'Quotes approved', icon: Check, key: 'approvedQuotations' }, { label: 'Services completed', icon: Zap, key: 'completedJobs' }, { label: 'Customer retention', icon: TrendingUp, key: 'retention' }].map(({ label, icon: Icon, key }) => <Card key={key} className="p-5"><Icon className="h-5 w-5 text-brand-600" /><p className="mt-4 text-xs text-muted">{label}</p>{loading ? <div className="mt-2 h-7 w-20 animate-pulse rounded bg-slate-100" /> : <p className="mt-1 text-2xl font-bold">{key === 'revenue' ? money(data[key] as string | number | undefined) : key === 'retention' ? `${Number(data[key] || 0)}%` : Number(data[key] || 0).toLocaleString()}</p>}</Card>)}</div>
    <div className="mt-5 grid gap-5 xl:grid-cols-2"><Card><CardHeader title="Performance trend" subtitle="Monthly business performance" />{loading ? <Skeleton rows={6} /> : bars.length ? <div className="h-80 p-5"><ResponsiveContainer><BarChart data={bars}><CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#E3E8ED" /><XAxis dataKey="label" axisLine={false} tickLine={false} /><YAxis axisLine={false} tickLine={false} /><Tooltip contentStyle={{ borderRadius: 12, border: '1px solid #E3E8ED' }} /><Bar dataKey="value" fill="#245A81" radius={[5, 5, 0, 0]} /></BarChart></ResponsiveContainer></div> : <EmptyState title="No reporting data available" description="Live chart data will display when the reports API is connected." />}</Card><Card><CardHeader title="Report library" subtitle="Download the complete report summary in Excel" /><div className="p-5"><Button className="w-full" onClick={exportExcel} disabled={loading || Boolean(error)}><Download className="h-4 w-4" />Export report to Excel</Button></div></Card></div>
  </>
}

const settingsSections = ['Business profile', 'Document defaults', 'Notifications', 'Security', 'Contact us'] as const
export function SettingsPage() {
  const [tab, setTab] = useState<(typeof settingsSections)[number]>('Business profile')
  const [settings, setSettings] = useState<Entity>({})
  const [loading, setLoading] = useState(false)
  const [saved, setSaved] = useState(false)
  const [error, setError] = useState('')
  useEffect(() => { api<Entity | Entity[]>('/settings').then((value) => setSettings(Array.isArray(value) ? value[0] || {} : value)).catch((e: ApiError) => setError(e.message)) }, [])
  const save = async () => { setLoading(true); setError(''); try { await update('settings', settings.id || 'current', settings); setSaved(true) } catch (e) { setError((e as Error).message) } finally { setLoading(false) } }
  return <>
    <PageHeading title="Settings" subtitle="Configure how ServiBrief works for your business." action={<Button onClick={save} loading={loading}>{saved ? <Check className="h-4 w-4" /> : null}Save changes</Button>} />
    {error && <div className="mb-4"><ErrorState message={error} /></div>}
    <div className="grid gap-5 md:grid-cols-[230px_1fr]"><Card className="h-fit p-2">{settingsSections.map((section) => <button key={section} onClick={() => setTab(section)} className={`flex w-full items-center justify-between rounded-lg px-3 py-3 text-left text-sm font-semibold ${tab === section ? 'bg-brand-50 text-brand-700' : 'text-muted hover:bg-slate-50'}`}>{section}<ChevronRight className="h-4 w-4" /></button>)}</Card><Card><CardHeader title={tab} subtitle={tab === 'Security' ? 'API credentials and account protection' : 'Update the details used across your workspace'} /><div className="grid gap-5 p-6 sm:grid-cols-2">
      {tab === 'Business profile' && <><Field label="Business name" value={String(settings.businessName || '')} onChange={(e) => setSettings({ ...settings, businessName: e.target.value })} /><Field label="Owner / provider name" value={String(settings.ownerName || '')} onChange={(e) => setSettings({ ...settings, ownerName: e.target.value })} /><Field label="Business email" type="email" value={String(settings.email || '')} onChange={(e) => setSettings({ ...settings, email: e.target.value })} /><Field label="Business mobile" type="tel" value={String(settings.mobile || '')} onChange={(e) => setSettings({ ...settings, mobile: e.target.value })} /><Field label="Website" value={String(settings.website || '')} onChange={(e) => setSettings({ ...settings, website: e.target.value })} /><Field label="Tax registration number" value={String(settings.taxNumber || '')} onChange={(e) => setSettings({ ...settings, taxNumber: e.target.value })} /><div className="sm:col-span-2"><TextArea label="Business address" value={String(settings.address || '')} onChange={(e) => setSettings({ ...settings, address: e.target.value })} /></div></>}
      {tab === 'Document defaults' && <><SelectField label="Default currency" value={String(settings.currency || 'USD')} onChange={(e) => setSettings({ ...settings, currency: e.target.value })}><option>USD</option><option>EUR</option><option>GBP</option><option>AED</option><option>INR</option></SelectField><Field label="Quotation prefix" value={String(settings.quotationPrefix || 'QT-')} onChange={(e) => setSettings({ ...settings, quotationPrefix: e.target.value })} /><Field label="Invoice prefix" value={String(settings.invoicePrefix || 'INV-')} onChange={(e) => setSettings({ ...settings, invoicePrefix: e.target.value })} /><Field label="Default validity (days)" type="number" value={String(settings.validityDays || '')} onChange={(e) => setSettings({ ...settings, validityDays: e.target.value })} /><div className="sm:col-span-2"><TextArea label="Default payment instructions" value={String(settings.paymentInstructions || '')} onChange={(e) => setSettings({ ...settings, paymentInstructions: e.target.value })} /></div></>}
      {tab === 'Notifications' && <label className="flex items-center gap-3 rounded-xl border border-line p-4 text-sm font-semibold sm:col-span-2"><input type="checkbox" className="h-4 w-4 accent-brand-700" checked={Boolean(settings.reminderNotifications ?? true)} onChange={(e) => setSettings({ ...settings, reminderNotifications: e.target.checked })} />Send due reminders for re-service follow-ups</label>}
      {tab === 'Security' && <div className="sm:col-span-2"><div className="rounded-xl border border-emerald-100 bg-emerald-50 p-4"><ShieldCheck className="h-5 w-5 text-emerald-700" /><p className="mt-2 text-sm font-semibold text-emerald-900">HTTP Basic authentication enabled</p><p className="mt-1 text-xs text-emerald-800">Credentials are sent only to the configured API and are never shown in page output. Always deploy the app and API over HTTPS.</p></div></div>}
      {tab === 'Contact us' && <div className="sm:col-span-2"><div className="rounded-xl border border-brand-100 bg-brand-50 p-5"><Mail className="h-6 w-6 text-brand-700" /><p className="mt-3 text-sm font-semibold text-ink">Need help with ServiBrief?</p><p className="mt-1 text-sm text-muted">Contact our support team and we’ll help you with your question.</p><a className="mt-4 inline-flex font-semibold text-brand-700 hover:underline" href="mailto:Support@servibrief.com">Support@servibrief.com</a></div></div>}
    </div></Card></div>
  </>
}

export function EmployeesPage() {
  return <DataListPage config={{
    resource: 'team', singular: 'Employee', title: 'Employees',
    subtitle: 'Give your team secure access while keeping business ownership clear.', deactivate: true,
    columns: [{ key: 'name', label: 'Employee' }, { key: 'email', label: 'Email' }, { key: 'role', label: 'Role' }, { key: 'jobTitle', label: 'Job title' }, { key: 'employeeEmail', label: 'Record owner' }, { key: 'status', label: 'Status' }, { key: 'createdAt', label: 'Joined' }],
    fields: [
      { name: 'name', label: 'Full name', required: true }, { name: 'email', label: 'Email address', type: 'email', required: true },
      { name: 'role', label: 'Job role', type: 'select', options: ['Manager', 'Employee', 'Technician'] },
      { name: 'jobTitle', label: 'Job title' }, { name: 'mobile', label: 'Mobile number', type: 'tel' },
      { name: 'status', label: 'Account status', type: 'select', options: ['Active', 'Inactive'] },
      { name: 'password', label: 'Password (required for new employee)', type: 'password', required: true, minLength: 8 },
      { name: 'confirmPassword', label: 'Confirm password', type: 'password', required: true, minLength: 8 },
    ],
    validate: (values, creating) => {
      if (creating && values.password.length < 8) return 'Password must contain at least 8 characters.'
      if (values.password !== values.confirmPassword) return 'Password confirmation does not match.'
      if (!creating && values.password && values.password.length < 8) return 'Password must contain at least 8 characters.'
      return null
    },
    statuses: ['Active', 'Inactive']
  }} />
}

export function TeamPage() {
  return <DataListPage config={{ resource: 'team', singular: 'Team member', title: 'Team Management', subtitle: 'Organize roles, permissions, assignments, and available employee seats.', deactivate: true, columns: [{ key: 'name', label: 'Member' }, { key: 'email', label: 'Email' }, { key: 'role', label: 'Role' }, { key: 'department', label: 'Team / department' }, { key: 'managedCustomers', label: 'Assigned customers' }, { key: 'status', label: 'Access' }], fields: [{ name: 'name', label: 'Team member', required: true }, { name: 'email', label: 'Email address', type: 'email', required: true }, { name: 'role', label: 'Role', type: 'select', options: ['Manager', 'Employee', 'Technician'] }, { name: 'department', label: 'Team / department' }, { name: 'managedCustomers', label: 'Assigned customers' }, { name: 'permissions', label: 'Permissions / notes', type: 'textarea' }, { name: 'status', label: 'Account status', type: 'select', options: ['Active', 'Inactive'] }, { name: 'password', label: 'Password', type: 'password', required: true, minLength: 8 }, { name: 'confirmPassword', label: 'Confirm password', type: 'password', required: true, minLength: 8 }], validate: (values, creating) => creating && values.password.length < 8 ? 'Password must contain at least 8 characters.' : values.password !== values.confirmPassword ? 'Password confirmation does not match.' : null, statuses: ['Active', 'Inactive'] }} />
}

export function EmployeeActivityPage() {
  const [rows, setRows] = useState<Entity[]>([])
  const [selected, setSelected] = useState('all')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  useEffect(() => {
    api<Entity[]>('/activity/summary').then(setRows).catch((e: Error) => setError(e.message)).finally(() => setLoading(false))
  }, [])
  const visible = selected === 'all' ? rows : rows.filter((row) => String(row.employeeEmail) === selected)
  const records = visible.flatMap((row) => (Array.isArray(row.records) ? row.records as Entity[] : [])
    .map((record): Record<string, unknown> => ({ ...record, employeeName: row.employeeName, employeeEmail: row.employeeEmail })))
  return <>
    <PageHeading title="Employee Activity" subtitle="Review each employee’s changes across shared business records." />
    {error && <ErrorState message={error} />}
    <div className="mb-5 flex flex-wrap items-center justify-between gap-3"><SelectField label="Filter by employee" value={selected} onChange={(e) => setSelected(e.target.value)}><option value="all">All employees</option>{rows.map((row) => <option key={String(row.employeeEmail)} value={String(row.employeeEmail)}>{String(row.employeeName)} · {String(row.employeeEmail)}</option>)}</SelectField><span className="text-sm text-muted">{records.length} tracked actions</span></div>
    <div className="mb-5 grid gap-4 md:grid-cols-2 xl:grid-cols-4">{visible.map((row) => <Card key={String(row.employeeEmail)} className="p-5"><p className="font-semibold text-ink">{String(row.employeeName)}</p><p className="mt-1 truncate text-xs text-muted">{String(row.employeeEmail)}</p><p className="mt-4 text-2xl font-bold">{Number(row.totalActions || 0)}</p><p className="text-xs text-muted">tracked actions</p><div className="mt-4 grid grid-cols-2 gap-x-3 gap-y-2 border-t border-line pt-3 text-xs"><span>Customers <b>{Number(row.customerCount || 0)}</b></span><span>Quotes <b>{Number(row.quotationCount || 0)}</b></span><span>Invoices <b>{Number(row.invoiceCount || 0)}</b></span><span>Catalogue <b>{Number(row.serviceTemplateCount || 0)}</b></span><span>Recurring <b>{Number(row.recurringServiceCount || 0)}</b></span><span>Reminders <b>{Number(row.reminderCount || 0)}</b></span></div></Card>)}</div>
    <Card>{loading ? <Skeleton rows={6} /> : records.length ? <div className="overflow-x-auto"><table className="w-full min-w-[760px] text-left"><thead className="bg-slate-50"><tr>{['Employee', 'Action', 'Record type', 'Details', 'Date'].map((heading) => <th key={heading} className="px-5 py-3 text-[11px] font-bold uppercase tracking-wider text-muted">{heading}</th>)}</tr></thead><tbody className="divide-y divide-line">{records.map((record) => <tr key={String(record.id)}><td className="table-cell"><p className="font-semibold">{String(record.employeeName)}</p><p className="text-xs text-muted">{String(record.employeeEmail)}</p></td><td className="table-cell">{String(record.action)}</td><td className="table-cell">{String(record.entityType)}</td><td className="table-cell">{String(record.description)}</td><td className="table-cell">{date(String(record.createdAt || ''))}</td></tr>)}</tbody></table></div> : <EmptyState title="No employee activity yet" description="Employee-created and updated records will appear here." />}</Card>
  </>
}

export function ContactSupportPage() {
  return <>
    <PageHeading title="Contact us" subtitle="Get help without leaving your employee workspace." />
    <Card className="max-w-2xl p-6"><div className="flex items-start gap-4"><span className="rounded-xl bg-brand-50 p-3"><Mail className="h-6 w-6 text-brand-700" /></span><div><h2 className="font-semibold text-ink">ServiBrief support</h2><p className="mt-1 text-sm text-muted">Email our support team with your business name, question, and any relevant record reference.</p><a className="mt-4 inline-flex rounded-xl bg-brand-700 px-4 py-2 text-sm font-semibold text-white" href="mailto:Support@servibrief.com">Contact support</a></div></div></Card>
  </>
}

export function SubscriptionPage() {
  const [subscription, setSubscription] = useState<Entity | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  useEffect(() => { api<Entity | Entity[]>('/subscription').then((value) => setSubscription(Array.isArray(value) ? value[0] || null : value)).catch((e: ApiError) => setError(e.message)).finally(() => setLoading(false)) }, [])
  const activePlan = String(subscription?.plan || 'FREE').toUpperCase()
  const currentPlanIndex = planCards.findIndex((plan) => plan.name.toUpperCase() === activePlan)
  const visiblePlans = planCards.slice(Math.max(0, currentPlanIndex))
  return <>
    <PageHeading eyebrow="Subscription" title="A plan that grows with your service business" subtitle="Simple monthly pricing. Your historical records stay available if your plan changes." />
    {error && <ErrorState message={error} />}{loading ? <Skeleton rows={4} /> : subscription && <Card className="mb-6 p-5"><div className="flex items-center justify-between gap-4"><div><p className="text-xs font-bold uppercase tracking-wider text-muted">Current plan</p><p className="mt-1 text-xl font-bold">{String(subscription.plan || subscription.name || 'Free')}</p><p className="mt-1 text-xs text-muted">{String(subscription.renewalDate ? `Renews ${date(String(subscription.renewalDate))}` : 'Connected subscription data')}</p></div><Badge status={String(subscription.status || 'active')} /></div></Card>}
    <div className={`grid gap-5 ${visiblePlans.length === 1 ? 'md:max-w-sm' : 'md:grid-cols-2 xl:grid-cols-4'}`}>{visiblePlans.map((plan) => { const isCurrent = activePlan === plan.name.toUpperCase(); return <Card key={plan.name} className={`relative overflow-hidden p-6 ${isCurrent ? 'border-emerald-300 ring-2 ring-emerald-100' : 'featured' in plan && plan.featured ? 'border-brand-500 ring-2 ring-brand-100' : ''}`}>{isCurrent ? <span className="absolute right-0 top-0 rounded-bl-xl bg-emerald-600 px-3 py-1.5 text-[10px] font-bold uppercase tracking-wider text-white">Your plan</span> : 'featured' in plan && plan.featured && <span className="absolute right-0 top-0 rounded-bl-xl bg-brand-700 px-3 py-1.5 text-[10px] font-bold uppercase tracking-wider text-white">Most popular</span>}<h3 className="text-lg font-bold">{plan.name}</h3><p className="mt-1 min-h-10 text-xs text-muted">{plan.caption}</p><p className="mt-5 text-3xl font-bold">${plan.usd}<span className="text-sm font-medium text-muted"> / ₹{plan.inr}</span></p>{'annualUsd' in plan && <p className="mt-1 text-xs text-muted">Annual: ${plan.annualUsd} / ₹{plan.annualInr}</p>} {isCurrent ? <div className="mt-6 flex h-10 items-center justify-center rounded-xl border border-emerald-200 bg-emerald-50 text-sm font-semibold text-emerald-700">Current plan</div> : activePlan !== 'MAX' && <Button variant={'featured' in plan && plan.featured ? 'primary' : 'secondary'} className="mt-6 w-full" onClick={() => window.open('mailto:sales@servibrief.com?subject=ServiBrief%20' + plan.name + '%20plan', '_self')}>Upgrade to {plan.name}</Button>}<ul className="mt-6 space-y-3">{plan.features.map((feature) => <li key={feature} className="flex items-start gap-2 text-xs text-muted"><Check className="mt-0.5 h-3.5 w-3.5 shrink-0 text-emerald-600" />{feature}</li>)}</ul></Card> })}</div>
    <Card className="mt-7 overflow-hidden"><CardHeader title="Plan-based menu visibility" subtitle="Features shown in the workspace follow the active subscription." /><div className="overflow-x-auto"><table className="w-full min-w-[720px] text-left text-xs"><thead className="bg-slate-50"><tr>{['Menu / capability', 'Free', 'Starter', 'Pro', 'Max'].map((heading) => <th key={heading} className="px-4 py-3 font-bold text-muted">{heading}</th>)}</tr></thead><tbody className="divide-y divide-line">{visibilityRows.map((row) => <tr key={row[0]}>{row.map((cell, index) => <td key={`${row[0]}-${index}`} className={`px-4 py-3 ${index === 0 ? 'font-semibold text-ink' : cell === 'Not included' ? 'text-slate-400' : 'text-brand-700'}`}>{cell}</td>)}</tr>)}</tbody></table></div></Card>
  </>
}
