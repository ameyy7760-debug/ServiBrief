export type Status = 'draft' | 'sent' | 'approved' | 'pending' | 'paid' | 'overdue' | 'completed' | 'scheduled' | 'active' | 'cancelled' | 'in progress' | string

export type Entity = {
  id?: string | number
  name?: string
  title?: string
  number?: string
  reference?: string
  email?: string
  phone?: string
  mobile?: string
  companyName?: string
  customerName?: string
  customer?: { id?: string | number; name?: string }
  status?: Status
  amount?: number
  total?: number
  balance?: number
  date?: string
  createdAt?: string
  updatedAt?: string
  createdBy?: string
  updatedBy?: string
  creatorName?: string
  employeeName?: string
  employeeEmail?: string
  description?: string
  address?: string
  role?: string
  [key: string]: unknown
}

export type User = Entity & { id: string | number; fullName?: string; name?: string; email: string; role?: string; business?: Entity }
export type Dashboard = {
  metrics?: Record<string, number>
  revenueSeries?: Array<{ label?: string; name?: string; date?: string; revenue?: number; value?: number; invoices?: number }>
  activity?: Entity[]
  recentActivity?: Entity[]
  recentInvoices?: Entity[]
  upcomingJobs?: Entity[]
  [key: string]: unknown
}

export type FieldDefinition = {
  name: string
  label: string
  type?: 'text' | 'email' | 'tel' | 'number' | 'date' | 'password' | 'textarea' | 'select'
  minLength?: number
  placeholder?: string
  required?: boolean
  options?: string[]
  wide?: boolean
}
