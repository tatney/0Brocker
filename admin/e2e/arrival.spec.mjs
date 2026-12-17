import { test, expect } from '@playwright/test';

test('private destination invitations require Hive and keep the code in the fragment', async ({ page }) => {
  const code='a'.repeat(64);
  const requests=[];
  page.on('request',request=>requests.push(request.url()));
  await page.goto('/arrival.html#code='+code);
  await expect(page).toHaveTitle('Hive Destinations invitation');
  await expect(page.locator('#open')).toHaveAttribute('href','intent://arrival?code='+code+'#Intent;scheme=hive;package=com.homeapp;end');
  await expect(page.locator('#copy')).toBeVisible();
  await expect(page.locator('#install')).toBeHidden();
  await expect(page.locator('#testing')).toContainText('Destinations');
  expect(requests.filter(url=>new URL(url).searchParams.has('code'))).toEqual([]);
  await page.goto('/arrival.html#code=invalid');
  await expect(page.locator('#status')).toContainText('incomplete');
  await expect(page.locator('#open')).toBeHidden();
  await expect(page.locator('#copy')).toBeHidden();
});
