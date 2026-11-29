import { expect, type APIRequestContext, type Page } from '@playwright/test'

export const runtimeApi = 'http://localhost:8081/api/v1'
export const unique = (prefix: string) =>
  `${prefix}-${Date.now()}-${Math.random().toString(16).slice(2, 8)}`

export async function register(request: APIRequestContext, prefix = 'runtime') {
  const email = `${unique(prefix)}@example.com`
  const password = 'RuntimePass!2026'
  const mobile = `+91${String(Date.now()).slice(-10)}${Math.floor(Math.random() * 10)}`
  const response = await request.post(`${runtimeApi}/auth/register`, {
    data: { fullName: 'Runtime Validator', businessName: unique(`Runtime ${prefix}`), email, password, mobile },
  })
  expect(response.status(), await response.text()).toBe(201)
  return { email, password }
}

export async function login(page: Page, email: string, password: string) {
  await page.goto('/login')
  await page.getByLabel('Email address').fill(email)
  await page.locator('input[type="password"]').fill(password)
  await page.getByRole('button', { name: 'Sign in to ServiBrief' }).click()
  await expect(page).toHaveURL(/\/dashboard$/)
}

export async function apiJson(request: APIRequestContext, path: string, method = 'GET', data?: unknown) {
  const response = await request.fetch(`${runtimeApi}${path}`, { method, data })
  return { response, json: response.status() === 204 ? undefined : await response.json() }
}
