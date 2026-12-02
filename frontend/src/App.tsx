import { Loader2 } from 'lucide-react'
import { Navigate, Route, Routes } from 'react-router-dom'
import { useEffect, useState } from 'react'
import { useAuth } from './auth'
import Dashboard from './Dashboard'
import { CustomerDetail, DocumentEditor } from './DetailPages'
import LoginPage from './LoginPage'
import SignupPage from './SignupPage'
import GoogleOnboardingPage from './GoogleOnboardingPage'
import { ForgotPasswordPage, ResetPasswordPage } from './PasswordResetPages'
import { CataloguePage, ContactSupportPage, CustomersPage, DocumentsPage, EmployeeActivityPage, RecurringPage, RemindersPage, ReportsPage, SettingsPage, SubscriptionPage, TeamPage } from './Pages'
import { NotFoundPage } from './PlaceholderPages'
import { Shell } from './Shell'
import { api } from './api'
import { canAccessPlanFeature, normalizePlan, type PlanName } from './plans'

function ProtectedRoute() {
  const { user, checking } = useAuth()
  if (checking) return <div className="grid min-h-screen place-items-center"><Loader2 className="h-8 w-8 animate-spin text-brand-700" /></div>
  return user ? <Shell /> : <Navigate to="/login" replace />
}

function PlanProtectedRoute({ feature, children }: { feature: string; children: React.ReactNode }) {
  const [plan, setPlan] = useState<PlanName | null>(null)
  const { user } = useAuth()
  useEffect(() => {
    if (user?.role === 'EMPLOYEE') { setPlan('MAX'); return }
    api<{ plan?: string }>('/subscription').then((value) => setPlan(normalizePlan(value.plan))).catch(() => setPlan('FREE'))
  }, [user?.role])
  if (!plan) return <div className="grid min-h-[40vh] place-items-center"><Loader2 className="h-7 w-7 animate-spin text-brand-700" /></div>
  return canAccessPlanFeature(plan, feature) ? children : <Navigate to="/subscription" replace />
}

function AdminRoute({ children }: { children: React.ReactNode }) {
  const { user } = useAuth()
  return user?.role === 'EMPLOYEE' ? <Navigate to="/quotations" replace /> : children
}

export default function App() {
  return <Routes>
    <Route path="/" element={<LoginPage />} />
    <Route path="/login" element={<LoginPage />} />
    <Route path="/signup" element={<SignupPage />} />
    <Route path="/forgot-password" element={<ForgotPasswordPage />} />
    <Route path="/reset-password" element={<ResetPasswordPage />} />
    <Route path="/google-onboarding" element={<GoogleOnboardingPage />} />
    <Route element={<ProtectedRoute />}>
      <Route path="dashboard" element={<AdminRoute><Dashboard /></AdminRoute>} />
      <Route path="quotations" element={<DocumentsPage type="quotations" />} />
      <Route path="quotations/:id" element={<DocumentEditor type="quotations" />} />
      <Route path="invoices" element={<DocumentsPage type="invoices" />} />
      <Route path="invoices/:id" element={<DocumentEditor type="invoices" />} />
      <Route path="catalogue" element={<CataloguePage />} />
      <Route path="jobs" element={<Navigate to="/catalogue" replace />} />
      <Route path="jobs/catalogue" element={<Navigate to="/catalogue" replace />} />
      <Route path="recurring" element={<PlanProtectedRoute feature="recurring"><RecurringPage /></PlanProtectedRoute>} />
      <Route path="customers" element={<CustomersPage />} />
      <Route path="customers/:id" element={<CustomerDetail />} />
      <Route path="reminders" element={<RemindersPage />} />
      <Route path="contact-support" element={<ContactSupportPage />} />
      <Route path="reports" element={<AdminRoute><ReportsPage /></AdminRoute>} />
      <Route path="settings" element={<AdminRoute><SettingsPage /></AdminRoute>} />
      <Route path="employees" element={<Navigate to="/team" replace />} />
      <Route path="team" element={<AdminRoute><PlanProtectedRoute feature="team"><TeamPage /></PlanProtectedRoute></AdminRoute>} />
      <Route path="activity" element={<AdminRoute><PlanProtectedRoute feature="activity"><EmployeeActivityPage /></PlanProtectedRoute></AdminRoute>} />
      <Route path="company-reports" element={<AdminRoute><PlanProtectedRoute feature="company-reports"><ReportsPage company /></PlanProtectedRoute></AdminRoute>} />
      <Route path="subscription" element={<AdminRoute><SubscriptionPage /></AdminRoute>} />
      <Route path="*" element={<NotFoundPage />} />
    </Route>
  </Routes>
}
