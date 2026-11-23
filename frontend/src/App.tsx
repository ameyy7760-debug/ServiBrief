import { Loader2 } from 'lucide-react'
import { Navigate, Route, Routes } from 'react-router-dom'
import { useAuth } from './auth'
import Dashboard from './Dashboard'
import { CustomerDetail, DocumentEditor } from './DetailPages'
import LoginPage from './LoginPage'
import SignupPage from './SignupPage'
import { BrandingPage, CataloguePage, CustomersPage, DocumentsPage, EmployeeActivityPage, EmployeesPage, JobsPage, RecurringPage, RemindersPage, ReportsPage, SettingsPage, SubscriptionPage, TeamPage } from './Pages'
import { NotFoundPage } from './PlaceholderPages'
import { Shell } from './Shell'

function ProtectedRoute() {
  const { user, checking } = useAuth()
  if (checking) return <div className="grid min-h-screen place-items-center"><Loader2 className="h-8 w-8 animate-spin text-brand-700" /></div>
  return user ? <Shell /> : <Navigate to="/login" replace />
}

export default function App() {
  return <Routes>
    <Route path="/login" element={<LoginPage />} />
    <Route path="/signup" element={<SignupPage />} />
    <Route element={<ProtectedRoute />}>
      <Route index element={<Dashboard />} />
      <Route path="quotations" element={<DocumentsPage type="quotations" />} />
      <Route path="quotations/:id" element={<DocumentEditor type="quotations" />} />
      <Route path="invoices" element={<DocumentsPage type="invoices" />} />
      <Route path="invoices/:id" element={<DocumentEditor type="invoices" />} />
      <Route path="jobs" element={<JobsPage />} />
      <Route path="jobs/catalogue" element={<CataloguePage />} />
      <Route path="jobs/:id" element={<DocumentEditor type="jobs" />} />
      <Route path="recurring" element={<RecurringPage />} />
      <Route path="customers" element={<CustomersPage />} />
      <Route path="customers/:id" element={<CustomerDetail />} />
      <Route path="reminders" element={<RemindersPage />} />
      <Route path="reports" element={<ReportsPage />} />
      <Route path="branding" element={<BrandingPage />} />
      <Route path="settings" element={<SettingsPage />} />
      <Route path="employees" element={<EmployeesPage />} />
      <Route path="team" element={<TeamPage />} />
      <Route path="activity" element={<EmployeeActivityPage />} />
      <Route path="company-reports" element={<ReportsPage company />} />
      <Route path="subscription" element={<SubscriptionPage />} />
      <Route path="*" element={<NotFoundPage />} />
    </Route>
  </Routes>
}
