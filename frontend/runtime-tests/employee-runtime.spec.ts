import { expect, test } from '@playwright/test'
import { apiJson, register, unique } from './runtime-helpers'

test('employee login exposes only allowed navigation and attributed admin activity', async ({ page, request }) => {
  const owner = await register(request, 'employee-ui')
  const subscription = await apiJson(request, '/subscriptions', 'POST', {
    planCode: 'MAX', plan: 'MAX', status: 'ACTIVE', seats: 3,
  })
  expect(subscription.response.status()).toBe(201)
  const email = `${unique('employee-ui')}@example.com`
  const employee = await apiJson(request, '/team', 'POST', {
    name: 'Runtime Employee', email, password: 'EmployeePass!2026', confirmPassword: 'EmployeePass!2026',
    role: 'Technician', status: 'Active',
  })
  expect(employee.response.status()).toBe(201)

  await apiJson(request, '/customers', 'POST', { name: 'Owner-created customer' })
  await request.post('http://localhost:8081/api/v1/auth/logout')

  await page.goto('/login')
  await page.getByLabel('Email address').fill(email)
  await page.locator('input[type="password"]').fill('EmployeePass!2026')
  await page.getByRole('button', { name: 'Sign in to ServiBrief' }).click()
  await expect(page).toHaveURL(/\/quotations$/)
  for (const label of ['Quotations', 'Invoices', 'Service Catalogue', 'Recurring Services',
    'Customers', 'Re-service Reminders', 'Contact us']) {
    await expect(page.getByRole('link', { name: label, exact: true }).first()).toBeVisible()
  }
  for (const label of ['Dashboard', 'Employees', 'Team Management', 'Employee Activity',
    'Reports & Analytics', 'Settings', 'Company Reports']) {
    await expect(page.getByRole('link', { name: label, exact: true })).toHaveCount(0)
  }
  await page.goto('/employees')
  await expect(page).toHaveURL(/\/(customers|quotations)$/)
  await page.goto('/dashboard')
  await expect(page).toHaveURL(/\/quotations$/)
  await page.goto('/recurring')
  await expect(page.getByRole('heading', { name: 'Recurring Services', exact: true, level: 1 })).toBeVisible()

  await page.goto('/customers')
  await expect(page.getByText('Owner-created customer')).toHaveCount(0)
  await page.getByRole('button', { name: 'Add customer' }).click()
  await page.getByLabel('Customer name').fill('Employee UI customer')
  await page.getByRole('button', { name: 'Save customer' }).click()
  await expect(page.getByText('Employee UI customer')).toBeVisible()

  await request.post('http://localhost:8081/api/v1/auth/logout')
  await page.goto('/login')
  await page.getByLabel('Email address').fill(owner.email)
  await page.locator('input[type="password"]').fill(owner.password)
  await page.getByRole('button', { name: 'Sign in to ServiBrief' }).click()
  await expect(page).toHaveURL(/\/dashboard$/)
  await page.goto('/activity')
  await expect(page.getByText('Runtime Employee', { exact: true }).first()).toBeVisible()
  await expect(page.getByText(email, { exact: true }).first()).toBeVisible()
})
