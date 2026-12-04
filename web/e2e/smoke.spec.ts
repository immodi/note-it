import { expect, test } from '@playwright/test'

test('shows the sign-in screen', async ({ page }) => {
  await page.goto('/')
  await expect(
    page.getByRole('heading', { name: 'Welcome back' }),
  ).toBeVisible()
  await expect(page.getByLabel('Email')).toBeVisible()
  await expect(page.getByLabel('Password')).toBeVisible()
})

test('can switch to registration', async ({ page }) => {
  await page.goto('/login')
  await page.getByRole('link', { name: 'Create an account' }).click()
  await expect(
    page.getByRole('heading', { name: 'Create your account' }),
  ).toBeVisible()
})
