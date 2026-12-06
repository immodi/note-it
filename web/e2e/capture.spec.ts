import { expect, test } from '@playwright/test'

test('registers and captures a note', async ({ page }) => {
  const email = `e2e-${Date.now()}@example.com`
  const password = 'noteit-e2e-password'

  await page.goto('/register')
  await page.getByLabel('Email').fill(email)
  await page.getByLabel('Password', { exact: true }).fill(password)
  await page.getByLabel('Confirm password').fill(password)
  await page.getByRole('button', { name: 'Create account' }).click()

  await expect(page).toHaveURL(/\/notes$/)
  await expect(page.getByRole('heading', { name: 'Notes' })).toBeVisible()

  await page.getByRole('button', { name: 'Capture' }).first().click()
  const dialog = page.getByRole('dialog')
  await expect(dialog).toBeVisible()
  await dialog
    .getByPlaceholder('A thought, something to remember…')
    .fill('A captured thought from Playwright')
  await dialog.getByRole('button', { name: 'Capture' }).click()

  await expect(
    page.getByRole('heading', {
      name: 'A captured thought from Playwright',
    }),
  ).toBeVisible()

  await page
    .getByRole('heading', { name: 'A captured thought from Playwright' })
    .click()
  await expect(page).toHaveURL(/\/note\//)
  await page.getByLabel('Title').fill('A titled thought')
  await expect(page.getByText('Saved', { exact: true })).toBeVisible({
    timeout: 10_000,
  })
  await page.getByRole('button', { name: 'Back' }).click()
  await expect(
    page.getByRole('heading', { name: 'A titled thought' }),
  ).toBeVisible()
})
