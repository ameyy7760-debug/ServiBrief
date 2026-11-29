import { expect, test } from '@playwright/test'
import { runtimeApi, unique } from './runtime-helpers'

test('signup, persisted login, auth failure, logout, and Google blocked state', async ({ page, request }) => {
  const email = `${unique('signup')}@example.com`
  const password = 'RuntimePass!2026'
  await page.goto('/signup')
  await page.getByLabel('Your full name').fill('Runtime Signup')
  await page.getByLabel('Business name').fill('Runtime Signup Business')
  await page.getByLabel('Email address').fill(email)
  await page.getByLabel('Mobile number').fill(`+91${String(Date.now()).slice(-10)}`)
  await page.locator('input[type="password"]').first().fill(password)
  await page.getByLabel('Confirm password').fill(password)
  await page.getByRole('button', { name: 'Create my ServiBrief account' }).click()
  await expect(page).toHaveURL(/\/dashboard$/)
  await expect(page.getByRole('heading', { name: /good|welcome|dashboard/i }).first()).toBeVisible()
  await page.reload()
  await expect(page).toHaveURL(/\/dashboard$/)

  await page.locator('header button').last().click()
  await page.getByRole('button', { name: 'Sign out' }).click()
  await expect(page).toHaveURL(/\/login$/)
  await page.getByLabel('Email address').fill(email)
  await page.locator('input[type="password"]').fill('DefinitelyWrong')
  await page.getByRole('button', { name: 'Sign in to ServiBrief' }).click()
  await expect(page.getByText('Unable to sign in.')).toBeVisible()
  await page.locator('input[type="password"]').fill(password)
  await page.getByRole('button', { name: 'Sign in to ServiBrief' }).click()
  await expect(page).toHaveURL(/\/dashboard$/)

  const google = await request.get(`${runtimeApi}/auth/google/config`)
  expect(google.ok()).toBeTruthy()
  expect((await google.json()).enabled).toBe(false)
  await page.goto('/login')
  await page.locator('header').waitFor({ state: 'detached', timeout: 2000 }).catch(() => {})
})
