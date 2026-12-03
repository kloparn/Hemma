// The player on a phone (2.10, issue #153: "one tap to pause, double tap to skip"): the picture in three parts. The
// middle: a tap plays or pauses, at once, and shows the bar with the big button saying which. Left and right: a double
// tap goes 10 s back or forward, each tap more another 10 s, "−10 s" / "+10 s" on that side; one tap there shows or hides
// the bar as before. No full screen from a double tap (that's the mouse's). Buttons a thumb hits (48 px), the time over
// the seek line so they fit.
import { expect, test } from '@playwright/test';
import { at, episodes, ready } from './helpers.mjs';

test.use({ viewport: { width: 390, height: 844 }, deviceScaleFactor: 2, isMobile: true, hasTouch: true });

/* a tap at a fraction of the picture's width, halfway down */
async function tap(page, v, x) {
  const b = await v.boundingBox();
  await page.touchscreen.tap(b.x + b.width * x, b.y + b.height / 2);
}

test('a tap in the middle pauses and plays; double taps on the sides wind', async ({ page }) => {
  const [e1] = await episodes(page);
  await page.goto(e1);
  const v = page.locator('#media-video'), pl = page.locator('[data-player="media-video"]');
  await ready(v);
  await v.evaluate((m) => { m.muted = true; m.currentTime = 40; return m.play(); });
  await expect.poll(() => v.evaluate((m) => !m.paused)).toBe(true);

  /* the middle: paused at once, the bar there; again: it plays, the big button saying Pause */
  await tap(page, v, 0.5);
  await expect.poll(() => v.evaluate((m) => m.paused), { message: 'paused' }).toBe(true);
  await expect(pl).toHaveAttribute('data-on', '');
  await tap(page, v, 0.5);
  await expect.poll(() => v.evaluate((m) => !m.paused), { message: 'plays again' }).toBe(true);
  await expect(pl.locator('.pl-big')).toBeVisible();
  await expect(pl.locator('.pl-big .pl-b')).toBeVisible();
  await expect(pl.locator('.pl-big')).toHaveAttribute('aria-label', 'Pause');

  /* the right: a double tap +10 s, a third +10 more; the left: back */
  await v.evaluate((m) => m.pause());
  const t0 = await at(v);
  await tap(page, v, 0.85);
  await tap(page, v, 0.85);
  await expect.poll(() => at(v)).toBeCloseTo(t0 + 10, 0);
  await expect(pl.locator('.pl-tapsay')).toHaveText('+10 s');
  await expect(pl.locator('.pl-tapsay')).toHaveAttribute('data-side', '1');
  await tap(page, v, 0.85);
  await expect.poll(() => at(v)).toBeCloseTo(t0 + 20, 0);
  await expect(pl.locator('.pl-tapsay')).toHaveText('+20 s');
  await page.waitForTimeout(600); /* (a new double tap) */
  await tap(page, v, 0.15);
  await tap(page, v, 0.15);
  await expect.poll(() => at(v)).toBeCloseTo(t0 + 10, 0);
  await expect(pl.locator('.pl-tapsay')).toHaveText('−10 s');
  expect(await v.evaluate((m) => m.paused)).toBe(true); /* (winding isn't playing) */
  expect(await page.evaluate(() => !!document.fullscreenElement)).toBe(false); /* (not the mouse's double click) */

  /* one tap on a side: the bar, as before - away while playing, back again */
  await v.evaluate((m) => m.play());
  await page.waitForTimeout(600);
  await tap(page, v, 0.85);
  await expect(pl).not.toHaveAttribute('data-on', '');
  await page.waitForTimeout(600);
  await tap(page, v, 0.85);
  await expect(pl).toHaveAttribute('data-on', '');
  expect(await v.evaluate((m) => !m.paused)).toBe(true);
});

test('on a phone the bar fits: 48 px buttons, the time over the seek line', async ({ page }) => {
  const [e1] = await episodes(page);
  await page.goto(e1);
  const v = page.locator('#media-video'), pl = page.locator('[data-player="media-video"]');
  await ready(v);
  await tap(page, v, 0.15); /* (the bar) */
  await expect(pl).toHaveAttribute('data-on', '');
  for (const p of ['play', 'rate', 'mute']) {
    const b = await pl.locator(`.pl-bar [data-p="${p}"]`).boundingBox();
    expect(b.height, p).toBeGreaterThanOrEqual(48);
    expect(b.width, p).toBeGreaterThanOrEqual(48);
  }
  const time = await pl.locator('.pl-time').boundingBox(), seek = await pl.locator('.pl-seek').boundingBox();
  const box = await page.locator('#media-box').boundingBox(), last = await pl.locator('.pl-row button:visible').last().boundingBox();
  expect(time.y + time.height).toBeLessThanOrEqual(seek.y + 8); /* (above the line drawn in it) */
  expect(last.x + last.width).toBeLessThanOrEqual(box.x + box.width); /* (nothing past the picture's edge) */
});
