const { test, expect } = require('@playwright/test');

test('loads the LMS frontend', async ({ page }) => {
  await page.goto('/');
  await expect(page.locator('body')).toContainText(/login|lms|learning/i);
});

