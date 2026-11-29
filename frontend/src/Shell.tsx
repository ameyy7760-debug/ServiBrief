import { useEffect, useState, type ReactNode } from 'react'
import { Bell, BriefcaseBusiness, Building2, ChevronDown, CircleHelp, CreditCard, FileBarChart, FileCheck2, FileText, Gauge, LogOut, Menu, PackageCheck, Plus, Repeat2, Search, Settings, Sparkles, Users, UserRoundCog, Workflow, X, type LucideIcon } from 'lucide-react'
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from './auth'
import { Button, IconButton } from './ui'
import { api } from './api'
import { canAccessPlanFeature, normalizePlan, type PlanName } from './plans'

type NavItem = { label: string; path: string; icon: LucideIcon; feature?: string }
type ReminderNotification = {
  id: number
  reminderId: number
  customerId: number
  title: string
  message: string
  daysBefore: number
  customerName?: string
  read: boolean
}
const primary: NavItem[] = [
  { label: 'Dashboard', path: '/dashboard', icon: Gauge },
  { label: 'Quotations', path: '/quotations', icon: FileText },
  { label: 'Invoices', path: '/invoices', icon: FileCheck2 },
  { label: 'Service Catalogue', path: '/catalogue', icon: BriefcaseBusiness },
  { label: 'Recurring Services', path: '/recurring', icon: Repeat2, feature: 'recurring' },
  { label: 'Customers', path: '/customers', icon: Users },
  { label: 'Re-service Reminders', path: '/reminders', icon: Bell },
  { label: 'Reports & Analytics', path: '/reports', icon: FileBarChart },
  { label: 'Settings', path: '/settings', icon: Settings },
  { label: 'Contact us', path: '/contact-support', icon: CircleHelp },
]
const team: NavItem[] = [
  { label: 'Employees', path: '/employees', icon: UserRoundCog, feature: 'employees' },
  { label: 'Team Management', path: '/team', icon: Workflow, feature: 'team' },
  { label: 'Employee Activity', path: '/activity', icon: PackageCheck, feature: 'activity' },
  { label: 'Company Reports', path: '/company-reports', icon: Building2, feature: 'company-reports' },
]

function Logo() {
  return <div className="flex items-center gap-2.5"><span className="grid h-9 w-9 place-items-center rounded-xl bg-brand-700 text-lg font-black text-white shadow-lg shadow-brand-700/20">S</span><div><span className="text-lg font-bold tracking-tight text-brand-900">ServiBrief</span><span className="block text-[9px] font-semibold uppercase tracking-[.2em] text-muted">Service, documented</span></div></div>
}

export function Shell() {
  const [mobileOpen, setMobileOpen] = useState(false)
  const [profileOpen, setProfileOpen] = useState(false)
  const [notificationsOpen, setNotificationsOpen] = useState(false)
  const [notifications, setNotifications] = useState<ReminderNotification[]>([])
  const [notificationError, setNotificationError] = useState('')
  const { user, logout } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const [plan, setPlan] = useState<PlanName>('FREE')
  const isEmployee = user?.role === 'EMPLOYEE'
  useEffect(() => {
    if (isEmployee) { setPlan('MAX'); return }
    api<{ plan?: string }>('/subscription').then((value) => setPlan(normalizePlan(value.plan))).catch(() => setPlan('FREE'))
  }, [isEmployee])
  useEffect(() => {
    let active = true
    const load = () => api<ReminderNotification[]>('/notifications')
      .then((items) => { if (active) { setNotifications(items); setNotificationError('') } })
      .catch((e: Error) => { if (active) setNotificationError(e.message) })
    load()
    const timer = window.setInterval(load, 60_000)
    return () => { active = false; window.clearInterval(timer) }
  }, [user?.id, location.pathname])
  const openNotification = async (notification: ReminderNotification) => {
    try {
      if (!notification.read) {
        await api(`/notifications/${notification.id}/read`, { method: 'PUT' })
        setNotifications((items) => items.map((item) => item.id === notification.id ? { ...item, read: true } : item))
      }
      setNotificationsOpen(false)
      navigate(notification.customerId ? `/customers/${notification.customerId}` : '/reminders')
    } catch (e) {
      setNotificationError((e as Error).message)
    }
  }
  const employeePaths = new Set(['/quotations', '/invoices', '/catalogue', '/recurring', '/customers', '/reminders', '/contact-support'])
  const visiblePrimary = primary.filter((item) => (!item.feature || canAccessPlanFeature(plan, item.feature)) && (!isEmployee || employeePaths.has(item.path)))
  const visibleTeam = isEmployee ? [] : team.filter((item) => !item.feature || canAccessPlanFeature(plan, item.feature))
  const allItems = [...visiblePrimary, ...visibleTeam]
  const current = allItems.find((item) => item.path === location.pathname || (item.path !== '/' && location.pathname.startsWith(item.path)))?.label || 'Workspace'
  const nextPlan = plan === 'FREE' ? 'Starter' : plan === 'STARTER' ? 'Pro' : 'Max'

  const navGroup = (items: NavItem[], groupLabel?: string) => <div>{groupLabel && <p className="mb-2 mt-6 px-3 text-[10px] font-bold uppercase tracking-[.16em] text-slate-400">{groupLabel}</p>}<nav className="space-y-1">{items.map(({ label, path, icon: Icon }) => <NavLink key={path} to={path} end={path === '/'} onClick={() => setMobileOpen(false)} className={({ isActive }) => `group flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition ${isActive ? 'bg-brand-50 text-brand-700' : 'text-muted hover:bg-slate-50 hover:text-ink'}`}><Icon className="h-[18px] w-[18px] shrink-0" /><span>{label}</span></NavLink>)}</nav></div>
  const sidebar = <aside className="flex h-full w-[264px] flex-col border-r border-line bg-white">
    <div className="flex h-20 items-center justify-between border-b border-line px-5"><Link to={isEmployee ? '/quotations' : '/dashboard'}><Logo /></Link><IconButton className="lg:hidden" onClick={() => setMobileOpen(false)} aria-label="Close menu"><X className="h-5 w-5" /></IconButton></div>
    <div className="nav-scroll flex-1 overflow-y-auto px-3 py-5">{navGroup(visiblePrimary)}{visibleTeam.length > 0 && navGroup(visibleTeam, 'Organization')}</div>
    {!isEmployee && <div className="border-t border-line p-4">{plan === 'MAX' ? <div className="rounded-2xl bg-gradient-to-br from-brand-900 to-brand-600 p-4 text-white"><div className="flex items-center gap-2"><Sparkles className="h-4 w-4 text-sky-200" /><span className="text-xs font-bold uppercase tracking-wider">Max plan</span></div><p className="mt-2 text-sm font-semibold">Your company is on Max</p><p className="mt-1 text-xs text-white/65">All Max features included</p></div> : <Link to="/subscription" className="block rounded-2xl bg-gradient-to-br from-brand-900 to-brand-600 p-4 text-white transition hover:shadow-lg"><div className="flex items-center gap-2"><Sparkles className="h-4 w-4 text-sky-200" /><span className="text-xs font-bold uppercase tracking-wider">Current plan: {plan}</span></div><p className="mt-2 text-sm font-semibold">Upgrade to {nextPlan}</p><p className="mt-1 text-xs text-white/65">View plans & upgrade options</p></Link>}</div>}
  </aside>

  return <div className="min-h-screen bg-canvas">
    <div className="fixed inset-y-0 left-0 z-40 hidden lg:block">{sidebar}</div>
    {mobileOpen && <div className="fixed inset-0 z-50 bg-brand-900/40 backdrop-blur-sm lg:hidden" onMouseDown={(e) => e.target === e.currentTarget && setMobileOpen(false)}><div className="h-full w-[280px]">{sidebar}</div></div>}
    <div className="lg:pl-[264px]">
      <header className="sticky top-0 z-30 flex h-20 items-center justify-between border-b border-line bg-white/90 px-4 backdrop-blur-xl sm:px-6 lg:px-8">
        <div className="flex min-w-0 items-center gap-3"><IconButton className="lg:hidden" aria-label="Open menu" onClick={() => setMobileOpen(true)}><Menu className="h-5 w-5" /></IconButton><div><p className="text-[10px] font-semibold uppercase tracking-widest text-muted">ServiBrief workspace</p><h2 className="truncate font-semibold text-ink">{current}</h2></div></div>
        <div className="flex items-center gap-2 sm:gap-3">
          {location.pathname !== '/customers' && <button className="hidden h-10 w-56 items-center gap-2 rounded-xl bg-slate-50 px-3 text-sm text-slate-400 transition hover:bg-slate-100 md:flex" onClick={() => navigate('/customers')}><Search className="h-4 w-4" /><span>Search customers...</span><kbd className="ml-auto rounded border border-line bg-white px-1.5 text-[10px]">⌘ K</kbd></button>}
          <Button className="hidden sm:inline-flex" onClick={() => navigate('/quotations?new=1')}><Plus className="h-4 w-4" />Quick quote</Button>
          <IconButton aria-label="Help"><CircleHelp className="h-5 w-5" /></IconButton>
          <div className="relative"><IconButton aria-label="Notifications" onClick={() => setNotificationsOpen(!notificationsOpen)}><Bell className="h-5 w-5" /></IconButton>{notifications.some((item) => !item.read) && <span className="absolute -right-1 -top-1 grid min-h-5 min-w-5 place-items-center rounded-full bg-red-600 px-1 text-[10px] font-bold text-white">{notifications.filter((item) => !item.read).length}</span>}
            {notificationsOpen && <div className="absolute right-0 top-12 w-[min(24rem,calc(100vw-2rem))] overflow-hidden rounded-2xl border border-line bg-white shadow-xl"><div className="border-b border-line px-4 py-3"><p className="font-semibold text-ink">Re-service notifications</p><p className="text-xs text-muted">{notifications.filter((item) => !item.read).length} unread</p></div><div className="max-h-96 overflow-y-auto">{notificationError ? <p className="p-4 text-sm text-red-700">{notificationError}</p> : notifications.length ? notifications.map((notification) => <button key={notification.id} onClick={() => openNotification(notification)} className={`block w-full border-b border-line p-4 text-left hover:bg-slate-50 ${notification.read ? '' : 'bg-brand-50/60'}`}><span className="flex items-center justify-between gap-2"><span className="text-sm font-semibold text-ink">{notification.customerName || notification.title}</span><span className="shrink-0 rounded-full bg-brand-100 px-2 py-0.5 text-[10px] font-bold text-brand-700">{notification.daysBefore} days before</span></span><span className="mt-1 block text-xs text-muted">{notification.message}</span></button>) : <p className="p-5 text-center text-sm text-muted">No reminder notifications yet.</p>}</div><Link to="/reminders" onClick={() => setNotificationsOpen(false)} className="block border-t border-line p-3 text-center text-sm font-semibold text-brand-700 hover:bg-slate-50">View all reminders</Link></div>}
          </div>
          <div className="relative"><button className="flex items-center gap-2 rounded-xl p-1.5 hover:bg-slate-50" onClick={() => setProfileOpen(!profileOpen)}><span className="grid h-9 w-9 place-items-center rounded-xl bg-brand-100 text-sm font-bold text-brand-700">{(user?.fullName || user?.name || user?.email || 'S').charAt(0).toUpperCase()}</span><ChevronDown className="hidden h-4 w-4 text-muted sm:block" /></button>
            {profileOpen && <div className="absolute right-0 top-12 w-64 rounded-2xl border border-line bg-white p-2 shadow-xl"><div className="border-b border-line px-3 py-3"><p className="font-semibold text-ink">{user?.fullName || user?.name || 'ServiBrief user'}</p><p className="truncate text-xs text-muted">{user?.email} · {user?.role}</p></div>{!isEmployee && <><Link className="mt-1 flex items-center gap-3 rounded-lg px-3 py-2 text-sm hover:bg-slate-50" to="/settings" onClick={() => setProfileOpen(false)}><Settings className="h-4 w-4" />Account settings</Link><Link className="flex items-center gap-3 rounded-lg px-3 py-2 text-sm hover:bg-slate-50" to="/subscription" onClick={() => setProfileOpen(false)}><CreditCard className="h-4 w-4" />Subscription</Link></>}<button className="flex w-full items-center gap-3 rounded-lg px-3 py-2 text-sm text-red-600 hover:bg-red-50" onClick={logout}><LogOut className="h-4 w-4" />Sign out</button></div>}
          </div>
        </div>
      </header>
      <main className="mx-auto max-w-[1600px] px-4 py-6 sm:px-6 lg:px-8 lg:py-8"><Outlet /></main>
    </div>
  </div>
}

export function Login({ children }: { children?: ReactNode }) { return <>{children}</> }
