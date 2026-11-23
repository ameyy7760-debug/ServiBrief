export type PlanName = 'FREE' | 'STARTER' | 'PRO' | 'MAX'

export const PLAN_ORDER: PlanName[] = ['FREE', 'STARTER', 'PRO', 'MAX']

export function normalizePlan(value?: unknown): PlanName {
  const name = String(value || 'FREE').toUpperCase()
  return PLAN_ORDER.includes(name as PlanName) ? name as PlanName : 'FREE'
}

export function canAccessPlanFeature(plan: PlanName, feature: string) {
  switch (feature) {
    case 'recurring': return plan === 'PRO' || plan === 'MAX'
    case 'service-reports': return plan !== 'FREE'
    case 'team': case 'activity': case 'company-reports': return plan === 'MAX'
    case 'employees': return plan === 'MAX'
    default: return true
  }
}

export const planCards = [
  { name: 'Free', usd: 0, inr: 0, caption: 'For getting organized', features: ['Dashboard, quotations, invoices, and catalogue', 'Up to 5 customers, invoices, and quotations', 'Manual next-service tracking', 'Basic reports and ServiBrief branding'] },
  { name: 'Starter', usd: 9, inr: 399, annualUsd: 90, annualInr: 3990, caption: 'For independent professionals', features: ['Up to 500 customers', '100 invoices and quotations / month', 'Service reports and photo attachments', 'Manual reminder emails', 'Custom branding'] },
  { name: 'Pro', usd: 19, inr: 799, annualUsd: 190, annualInr: 7990, caption: 'For growing service businesses', featured: true, features: ['Unlimited customers and documents', 'Recurring maintenance services', 'Automated and bulk reminders', 'Advanced history and reports', 'Custom document branding'] },
  { name: 'Max', usd: 49, inr: 1999, annualUsd: 490, annualInr: 19990, caption: 'For managed service teams', features: ['Everything in Pro', '1 administrator + 5 employee seats', 'Employee and team management', 'Employee activity and company reports', 'Customer assignments and visibility'] },
] as const

export const visibilityRows = [
  ['Dashboard', 'Available', 'Available', 'Available', 'Available'],
  ['Quotations', 'Available', 'Available', 'Available', 'Available'],
  ['Invoices', 'Available', 'Available', 'Available', 'Available'],
  ['Service Reports', 'Not included', 'Available', 'Available', 'Available'],
  ['Service Catalogue', 'Available', 'Available', 'Available', 'Available'],
  ['Recurring Services', 'Not included', 'Not included', 'Available', 'Available'],
  ['Customers', 'Available', 'Available', 'Available', 'Available'],
  ['Re-service Reminders', 'Manual', 'Manual', 'Automated', 'Automated'],
  ['Reports & Analytics', 'Basic', 'Basic', 'Advanced', 'Advanced'],
  ['Branding & Templates', 'Basic', 'Custom', 'Custom', 'Custom'],
  ['Employees / Team', 'Not included', 'Not included', 'Not included', 'Available'],
  ['Employee Activity', 'Not included', 'Not included', 'Not included', 'Available'],
  ['Company Reports', 'Not included', 'Not included', 'Not included', 'Available'],
]
