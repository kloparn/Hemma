// A video saved for offline, in the Android app (2.10, issue #150: "Play saved videos in Hemma's own player"): the page
// Hemma makes for it (GET /media/offline/<id>.html) plays the app's copy in Hemma's own player. Here its origin is
// answered as the app's WatchActivity answers it - from what the app saved (the manifest's page and files, the video in
// ranges), nothing from Hemma - and window.HemmaApp is the app's: it keeps the place (place), takes over a video the page
// can't play (cant). No socket, no other address asked.
import { expect, test } from '@playwright/test';
import { film } from './helpers.mjs';

const ORIGIN = 'https://saved.hemma.invalid';

/* What the app saves for the test film, and its origin answered from that (the video in ranges, as answer() does) */
async function saved(page, { video } = {}) {
  const id = (await film(page)).split('/').pop();
  const m = await (await page.request.get(`/media/offline/${id}.json`)).json();
  const files = { '': Buffer.from(await (await page.request.get(m.player.page)).text()) };
  for (const f of m.player.files) files[f.split('?')[0].split('/').pop()] = await (await page.request.get(f)).body();
  files.video = video || await (await page.request.get(m.files[0].url)).body();
  const types = { '': 'text/html', video: 'video/mp4', 'app.css': 'text/css', 'wire.js': 'text/javascript' };
  await page.goto('about:blank'); /* (Hemma's page gone: nothing of it asks anything meanwhile) */
  const asked = [];
  page.on('request', (r) => asked.push(r.url()));
  await page.route('**/*', async (r) => {
    const u = new URL(r.request().url()), name = u.pathname.slice(`/${id}/`.length);
    if (u.origin !== ORIGIN || !u.pathname.startsWith(`/${id}/`) || !(name in files)) {
      await r.fulfill({ status: 404, body: '' });
      return;
    }
    const body = files[name], range = /^bytes=(\d+)-(\d*)$/.exec(r.request().headers().range || '');
    if (!range) {
      await r.fulfill({ status: 200, contentType: types[name], headers: { 'Accept-Ranges': 'bytes' }, body });
      return;
    }
    const from = +range[1], to = Math.min(range[2] ? +range[2] : body.length - 1, body.length - 1);
    await r.fulfill({ status: 206, contentType: types[name], body: body.subarray(from, to + 1),
      headers: { 'Accept-Ranges': 'bytes', 'Content-Range': `bytes ${from}-${to}/${body.length}` } });
  });
  await page.addInitScript(() => {
    window.HemmaApp = {
      places: [], logs: [], cants: [],
      place(pos, dur, ended) { this.places.push([pos, dur, ended]); },
      cant(why) { this.cants.push(why); },
      log(line) { this.logs.push(line); },
    };
  });
  let sockets = 0;
  page.on('websocket', () => { sockets++; });
  await page.goto(`${ORIGIN}/${id}/`);
  return { id, asked, sockets: () => sockets };
}

test('a saved video plays in Hemma\'s own player, its place kept by the app', async ({ page }) => {
  const s = await saved(page);
  const v = page.locator('#media-video'), pl = page.locator('[data-player="media-video"]');
  await expect(pl).toBeVisible(); /* (wired: Hemma's controls, not the browser's) */
  expect(await v.evaluate((m) => m.controls)).toBe(false);
  await expect.poll(() => v.evaluate((m) => !m.paused && m.currentTime > 0), { message: 'it plays by itself' }).toBe(true);
  await expect(pl.locator('[data-p="rate"]')).toHaveCount(1);
  await expect(pl.locator('.pl-fs')).toBeHidden(); /* (the app's window is the whole screen already) */
  /* a pause: the place goes to the app */
  await v.evaluate((m) => { m.currentTime = 20; });
  await page.waitForTimeout(300);
  await v.evaluate((m) => m.pause());
  await expect.poll(() => page.evaluate(() => window.HemmaApp.places.at(-1))).toEqual([20, 40, false]);
  /* to its end: said so */
  await v.evaluate((m) => { m.muted = true; m.currentTime = 39; return m.play(); });
  await expect.poll(() => page.evaluate(() => window.HemmaApp.places.at(-1)), { timeout: 15_000 }).toEqual([40, 40, true]);
  /* the bar keeps clear of the phone's bars: the window says how far */
  await page.evaluate(() => { document.documentElement.style.cssText = '--safe-l:30px;--safe-r:44px;--safe-b:24px'; });
  const pad = await pl.locator('.pl-bar').evaluate((b) => { const c = getComputedStyle(b); return [c.paddingLeft, c.paddingRight, c.paddingBottom]; });
  expect(pad).toEqual(['30px', '44px', '24px']);
  expect(s.sockets()).toBe(0);
  expect(s.asked.filter((u) => !u.startsWith(`${ORIGIN}/${s.id}/`))).toEqual([]);
  expect(await page.evaluate(() => window.HemmaApp.cants)).toEqual([]);
});

test('a saved video the page can\'t play goes to the phone\'s own player', async ({ page }) => {
  await saved(page, { video: Buffer.from('not a video at all') });
  await expect.poll(() => page.evaluate(() => window.HemmaApp.cants.length), { message: 'handed to the app' }).toBe(1);
  expect(await page.evaluate(() => window.HemmaApp.logs.join('\n'))).toContain("playing it in the phone's own player");
  await expect(page.locator('video[data-native]')).toHaveCount(0); /* (not the browser's own player: the phone's) */
});
