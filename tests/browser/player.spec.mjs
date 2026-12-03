// The player's household rules (web/wire.js media(); issue #49: they lived only in JavaScript, untested):
// where you are is reported as you watch (every 15 s of the video, and at a pause), the page resumes there -
// also without wire.js (the address's #t=) - but not in the last 5 seconds, and the next episode comes on
// in the same player (so a full screen stays full screen).
import { expect, test } from '@playwright/test';
import { act, at, episodes, film, inOrder, ready } from './helpers.mjs';

test('the player reports where you are, and the page resumes there', async ({ page }) => {
  const [e1] = await episodes(page);
  await page.goto(e1);
  const v = page.locator('#media-video');
  await ready(v);
  await v.evaluate((m) => { m.muted = true; m.currentTime = 20; return m.play(); }); /* (15 s on: a report) */
  await page.waitForTimeout(1500);
  await v.evaluate((m) => m.pause());
  await expect.poll(async () => {
    await page.reload();
    return page.locator('#media-video').getAttribute('data-resume');
  }, { message: 'the page offers the spot to resume at' }).toMatch(/^2[0-2]$/);
  const w = page.locator('#media-video');
  await expect(w).toHaveAttribute('src', /#t=2[0-2]$/);
  await ready(w);
  expect(await at(w)).toBeGreaterThan(19);
});

test('without wire.js the page still resumes, from the address', async ({ page }) => {
  const [e1] = await episodes(page);
  await page.goto(e1);
  const v = page.locator('#media-video');
  await ready(v);
  await v.evaluate((m) => { m.muted = true; m.currentTime = 25; return m.play(); });
  await page.waitForTimeout(1000);
  await v.evaluate((m) => m.pause());
  await page.waitForTimeout(500);
  await page.route('**/static/wire.js*', (r) => r.abort());
  await page.goto(e1);
  const w = page.locator('#media-video');
  await expect(w).toHaveAttribute('src', /#t=2[4-7]$/);
  await ready(w);
  expect(await at(w)).toBeGreaterThan(23);
});

test('a paused video lets go of its file when another page comes', async ({ page }) => {
  /* (it kept it: a keyboard's play key or the computer's media controls played it on, out of sight) */
  const [e1] = await episodes(page);
  await page.goto(e1);
  const v = page.locator('#media-video');
  await ready(v);
  await v.evaluate((m) => { m.muted = true; return m.play(); });
  await page.waitForTimeout(500);
  await v.evaluate((m) => { m.pause(); window.hemmaOld = m; });
  await page.locator('a[href="/media"]:visible').first().click();
  await expect(page).toHaveURL(/\/media$/);
  expect(await page.evaluate(() => window.hemmaOld.isConnected)).toBe(false); /* (the same document: wire.js's nav) */
  expect(await page.evaluate(() => { const m = window.hemmaOld; return [m.hasAttribute('src'), m.networkState]; }))
    .toEqual([false, 0]); /* NETWORK_EMPTY: nothing left to play */
});

test('a spot in the last 5 seconds starts the video from the top', async ({ page }) => {
  const clip = await film(page);
  await page.goto(clip);
  const v = page.locator('#media-video');
  await ready(v);
  await v.evaluate((m) => { m.muted = true; m.currentTime = 35.3; return m.play(); }); /* (of 40: not yet "watched") */
  await page.waitForTimeout(400);
  await v.evaluate((m) => m.pause());
  await page.waitForTimeout(500);
  await page.reload();
  const w = page.locator('#media-video');
  await expect(w).not.toHaveAttribute('data-resume', /./);
  await ready(w);
  expect(await at(w)).toBeLessThan(1);
});

test('the next episode comes on in the same player', async ({ page }) => {
  const [e1, e2] = await episodes(page);
  await page.goto(e1);
  const v = page.locator('#media-video');
  await ready(v);
  await v.evaluate((m) => { m._mark = 'the same element'; m.muted = true; m.currentTime = 94; return m.play(); });
  const card = page.locator('[data-upnext]');
  await expect(card).toBeVisible(); /* (its last 30 seconds; only for a video over 90) */
  await expect(card.locator('[data-count]')).toHaveText(/^\d+$/);
  await expect(page).toHaveURL(new RegExp(`${e2}\\?auto=1$`), { timeout: 15_000 });
  const w = page.locator('#media-video');
  expect(await w.evaluate((m) => m._mark)).toBe('the same element'); /* morphed, not rebuilt: full screen stays */
  await expect(w).toHaveAttribute('data-id', e2.split('/').pop());
  await expect.poll(() => w.evaluate((m) => !m.paused && m.currentTime > 0), { message: 'it plays' }).toBe(true);
});

// 2.9: "Skip intro" - an episode's intro (set here as an admin does on Manage: Hemma finds them by itself while
// nobody watches, which these tests don't wait for - and the test clips are steady tones, which never make one)
// shows the button while it plays, not in its last second; a press lands at its end. Other episodes have none.
test('Skip intro jumps over the intro', async ({ page }) => {
  const [e1, e2] = await episodes(page);
  const id = e2.split('/').pop();
  await act(page, 'media.intro', { id, how: 'set', from: '0:10', to: '0:40' });
  try {
    await page.goto(e2);
    const v = page.locator('#media-video'), skip = page.locator('#media-box .pl-skip');
    await ready(v);
    await expect(skip).toBeHidden(); /* (before it) */
    await v.evaluate((m) => { m.muted = true; m.currentTime = 12; return m.play(); });
    await expect(skip).toBeVisible();
    await expect(skip).toHaveText('Skip intro');
    await skip.click();
    await expect.poll(() => at(v), { message: 'past the intro' }).toBeGreaterThan(39.5);
    await expect(skip).toBeHidden();
    await v.evaluate((m) => { m.currentTime = 25; }); /* back into it: there again */
    await expect(skip).toBeVisible();
    await v.evaluate((m) => { m.currentTime = 39.4; }); /* its last second: gone */
    await expect(skip).toBeHidden();
    await page.goto(e1);
    await ready(page.locator('#media-video'));
    expect(await page.locator('#media-box .pl-skip').count()).toBe(0);
  } finally {
    await act(page, 'media.intro', { id, how: 'auto' });
  }
});

// 2.10 (issue #154: "A Speed menu in the video player's bar, built like the audiobook's, with the same steps"): the pick
// goes on with the series - the next episode in the same player - and another video starts at 1×. Not the audiobook's
// remembered speed (hemma.speed): "listening at 1.5× shouldn't make every film 1.5×". The keyboard (a remote) reaches it.
test('Speed: picked in its menu, kept for the next episode, 1× for another video', async ({ page }) => {
  const [e1, e2] = await inOrder(page);
  await page.goto(e1);
  await page.evaluate(() => localStorage.setItem('hemma.speed', '1.75')); /* (a book's) */
  await page.reload();
  const v = page.locator('#media-video'), pl = page.locator('[data-player="media-video"]');
  await ready(v);
  expect(await v.evaluate((m) => m.playbackRate)).toBe(1);
  await expect(pl.locator('.pl-rate-t')).toHaveText('1×');
  await pl.hover();
  await pl.locator('[data-p="rate"]').click();
  await expect(pl.locator('[data-rate]')).toHaveText(['0.8×', '1×', '1.25×', '1.5×', '1.75×', '2×']);
  await pl.locator('[data-rate="1.5"]').click();
  expect(await v.evaluate((m) => m.playbackRate)).toBe(1.5);
  await expect(pl.locator('.pl-rate-t')).toHaveText('1.5×');
  await expect(pl.locator('[data-rate="1.5"]')).toHaveAttribute('aria-checked', 'true');
  await expect(pl.locator('[data-rate="1"]')).toHaveAttribute('aria-checked', 'false');
  await expect(pl.locator('.pl-rates [role="menu"]')).toBeHidden();
  /* on to the next episode, in the same player: at that speed */
  await v.evaluate((m) => { m.muted = true; m.currentTime = 96; return m.play(); });
  await expect(page).toHaveURL(new RegExp(`${e2}\\?auto=1$`), { timeout: 15_000 });
  const w = page.locator('#media-video');
  await expect(w).toHaveAttribute('data-id', e2.split('/').pop());
  await expect.poll(() => w.evaluate((m) => !m.paused && m.currentTime > 0), { message: 'it plays' }).toBe(true);
  expect(await w.evaluate((m) => m.playbackRate)).toBe(1.5);
  await expect(pl.locator('.pl-rate-t')).toHaveText('1.5×');
  await expect(pl.locator('[data-rate="1.5"]')).toHaveAttribute('aria-checked', 'true');
  /* another video: 1× */
  await page.goto(await film(page));
  const f = page.locator('#media-video');
  await ready(f);
  expect(await f.evaluate((m) => m.playbackRate)).toBe(1);
  await expect(page.locator('[data-player] .pl-rate-t')).toHaveText('1×');
  /* by keys: the button, Enter (the menu, at the one on), down one, Enter */
  await page.locator('[data-player] [data-p="rate"]').focus();
  await page.keyboard.press('Enter');
  await expect(page.locator('[data-player] [data-rate="1"]')).toBeFocused();
  await page.keyboard.press('ArrowDown');
  await page.keyboard.press('Enter');
  expect(await f.evaluate((m) => m.playbackRate)).toBe(1.25);
});
