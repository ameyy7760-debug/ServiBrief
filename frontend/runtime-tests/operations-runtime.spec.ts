import { expect, test } from '@playwright/test'
import { apiJson, register, unique } from './runtime-helpers'

test('settings persistence, plan gates, jobs, reports, equipment and notification inventory', async ({ request }) => {
  await register(request, 'operations')
  const settings = await apiJson(request, '/settings', 'PUT', {
    businessName: unique('Saved Business'), currency: 'INR',
    quotationPrefix: 'RV-Q-', invoicePrefix: 'RV-I-', validityDays: 14,
    reminderNotifications: true, paymentInstructions: 'Runtime payment instruction',
  })
  expect(settings.response.status()).toBe(200)
  const persistedSettings = await apiJson(request, '/settings')
  expect(persistedSettings.json.businessName).toBe(settings.json.businessName)
  expect(persistedSettings.json.paymentInstructions).toBe('Runtime payment instruction')

  const subscription = await apiJson(request, '/subscription')
  expect(subscription.json.plan).toBe('FREE')
  for (const route of ['/recurring-plans', '/team', '/activity', '/reports/company']) {
    const gated = await request.get(`http://localhost:8081/api/v1${route}`)
    expect(gated.status(), route).toBe(403)
    expect((await gated.json()).code).toBe('PLAN_REQUIRED')
  }
  const report = await apiJson(request, '/reports')
  expect(report.response.status()).toBe(200)

  const customer = await apiJson(request, '/customers', 'POST', {
    name: unique('Operations customer'), email: `${unique('operations-customer')}@example.com`,
  })
  expect(customer.response.status()).toBe(201)
  const equipment = await apiJson(request, '/equipment', 'POST', {
    customerId: customer.json.id, name: unique('Equipment'), serialNumber: unique('SN'), status: 'Active',
  })
  expect(equipment.response.status()).toBe(201)
  const job = await apiJson(request, '/jobs', 'POST', {
    customerId: customer.json.id, title: unique('Job'), scheduledAt: '2027-01-15T10:00:00',
    status: 'Scheduled',
  })
  expect(job.response.status()).toBe(201)
  const dashboard = await apiJson(request, '/dashboard')
  expect(dashboard.response.status()).toBe(200)

  const notifications = await apiJson(request, '/notifications')
  expect(notifications.response.status()).toBe(200)
  expect(Array.isArray(notifications.json)).toBeTruthy()
  await request.delete(`http://localhost:8081/api/v1/jobs/${job.json.id}`)
  await request.delete(`http://localhost:8081/api/v1/equipment/${equipment.json.id}`)
  await request.delete(`http://localhost:8081/api/v1/customers/${customer.json.id}`)
})
