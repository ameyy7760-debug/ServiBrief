import { expect, test } from '@playwright/test'
import { runtimeApi, unique } from './runtime-helpers'

test('forgot and reset password navigation works without persisting credentials', async ({ page }) => {
  await page.route('**/api/v1/auth/forgot-password', async (route) => {
    await route.fulfill({
      status: 202,
      contentType: 'application/json',
      body: JSON.stringify({ message: 'If an active account exists for that email, a password reset link has been sent.' }),
    })
  })
  await page.route('**/api/v1/auth/reset-password', async (route) => {
    const payload = route.request().postDataJSON()
    expect(payload.token).toBe('runtime-reset-token')
    expect(payload.confirmPassword).toBe('RuntimePassword!2')
    await route.fulfill({ status: 204 })
  })

  await page.goto('/login')
  await page.getByRole('link', { name: 'Forgot password?' }).click()
  await expect(page).toHaveURL(/\/forgot-password$/)
  await page.getByLabel('Email address').fill('runtime@example.com')
  await page.getByRole('button', { name: 'Send reset instructions' }).click()
  await expect(page.getByText('Reset instructions requested')).toBeVisible()
  await expect(page.getByText(/If an active account exists/)).toBeVisible()

  await page.goto('/reset-password?token=runtime-reset-token')
  await page.getByLabel('New password').fill('short')
  await page.getByLabel('Confirm password').fill('different')
  await page.getByRole('button', { name: 'Reset password' }).click()
  await expect(page.getByText('Use at least 8 characters')).toBeVisible()
  await page.getByLabel('New password').fill('RuntimePassword!2')
  await page.getByLabel('Confirm password').fill('RuntimePassword!2')
  await page.getByRole('button', { name: 'Reset password' }).click()
  await expect(page).toHaveURL(/\/reset-password$/)
  await expect(page.getByText("You're ready to sign in")).toBeVisible()
  await expect.poll(() => page.evaluate(() => localStorage.length + sessionStorage.length)).toBe(0)
  await page.getByRole('button', { name: 'Proceed to login' }).click()
  await expect(page).toHaveURL(/\/login$/)
})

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
