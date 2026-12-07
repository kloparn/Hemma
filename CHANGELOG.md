# Changelog

What changed in each version of Hemma. `hemma --version` says which one you run (and the
commit it was built from). Downloads, from 0.14.0 on:
[github.com/kloparn/Hemma/releases](https://github.com/kloparn/Hemma/releases).

## 2.10.1 (2026-12-07)

A fix for the app: saved videos really play in Hemma's own player now.

### Fixed

- **Saved videos fell back to the phone's player** in the app: Hemma's player opened, and a moment later the phone's own
  took over. Android's WebView skips to the start of each piece of the video the player asks for by itself, and the app
  had already started the piece there - so every piece after the first came from twice as far into the file, and the
  sound couldn't be played. The app now hands over the file from its start. Get the app for Android again for the fix;
  videos saved with 2.10.0 keep working (nothing needs saving again).

## 2.10.0 (2026-12-03)

The player's subtitles show one at a time, at home and in the app. Videos get a Speed menu, a phone pauses with a tap in
the middle and winds with double taps on the sides, and the app plays saved videos in Hemma's own player.

### New

- **Speed** (issue #154): the video player's bar has a Speed menu, with the audiobook's steps (0.8× to 2×). It stays
  while a series plays on in the player and starts at 1× for another video, and it's the video's own: an audiobook's
  speed doesn't carry over. Live TV has none (it follows the shared clock). A TV's remote reaches it like the other menus.
- **Tap to pause, double tap to skip** (issue #153): on a phone or tablet, a tap in the middle of the picture pauses or
  plays at once, and the big button in the middle shows with the bar (Pause while playing). A double tap on the left or
  right goes 10 seconds back or forward, each tap more another 10, with "−10 s" / "+10 s" on that side; one tap there
  still shows or hides the bar. A double tap no longer goes full screen on touch (the button does; a mouse's double
  click still does). The bar's buttons are 48 px on touch screens, and on a phone the time sits above the seek line to
  leave them room. Not on Live TV.
- **Saved videos play in Hemma's own player in the app** (issue #150's suggestion): the same player as at home, with
  its subtitles menu (change or turn off the subtitle a video was saved with), Speed, and the taps, with its bar
  clear of the phone's bars, cut-out and rounded corners. Saving a video now keeps that player's page with it (a few
  hundred KB). Videos saved before, a phone whose WebView is older than Chrome 69, and a video the page can't play
  use the phone's own player, as before. The bar also keeps clear of a phone's edges in full screen at home.

### Fixed

- **Two subtitles at once** (issue #152): with a subtitle language set in Watch's Library settings and nothing picked in
  the player, the next episode playing on in the same player could show a second subtitle beside the right one - the
  browser turned one on by itself as the new episode's subtitles came. The player now holds what Hemma turned on from
  the start, and takes it again for each episode until you pick one yourself (that pick goes on through the series, as
  before).
- **Saved videos in the app show the subtitle you set** (issue #151): with several subtitles saved, the app's offline
  player turned on whichever Android happened to read first, so the language looked random from video to video. It
  now gets only the subtitle Hemma had on, and keeps it on (Android would also hide it again, or pick one itself, by
  the phone's caption settings). None on stays none.
- **The offline player's controls clear the phone's edges** (issue #150): its bar sat partly under the navigation bar
  or gesture line and the rounded corners, so Pause was hard to hit. It sits inside them now, also where the camera's
  cut-out is when the phone is turned.

### For developers

- web/wire.js plWire: `v._sub` is taken from the menu's ticked item (`[data-sub][aria-checked="true"]`, any kind, Off
  too) and marked `v._subAuto`; taken again for each new video until `subChoose` (the viewer's pick) clears the mark.
  Test: subtitles.spec.mjs "the Library setting alone shows one subtitle, in the next episode too" (it failed before:
  two tracks showing).
- apps/android WatchActivity: one `addSubtitleSource` (the manifest's `on` one); `subtitle()` finds it as the
  WebVTT subtitle track and selects it at `onPrepared` and at every `MEDIA_INFO_METADATA_UPDATE` (deselected first:
  `SubtitleController` hides an explicitly picked track at its next default pick when captions are off, and picking it
  again does nothing), or deselects whatever Android picked. The MediaController is anchored to a view inside the
  system bars (their size whether shown or not), the display cut-out and the bottom corners' curve
  (`WindowInsets.getRoundedCorner`, Android 12+).
- Speed: core/ui.c `ui_player` draws `[data-p=rate]` + `[data-rate]` items (not live; `T("Speed")`, a decimal comma in
  sv/es); wire.js `rateSet`/`rateTicks`, `m._rate` + `defaultPlaybackRate` (a new address keeps it), reset to 1 in
  `media()` unless `m._keepRate` (set by `data-next`, the "Next episode" card's link, `sndChoose`, `nativePlayer`).
  Tests: player.spec.mjs "Speed: ...", tv_test (none live).
- Touch: wire.js `taps()` (three parts by the click's x; `TAP_TWO` 400 ms between taps of a double tap; `pl._tap`),
  `tapSay()` (`.pl-tapsay`, `[data-client]`); `dblclick` ignored after a touch. app.css `(pointer: coarse)`: 48 px
  buttons, `.pl-big` (now two icons, `.pl-a`/`.pl-b`) with the bar; `.pl-time` above the seek line under 600 px;
  `:fullscreen .pl-bar` padded by `env(safe-area-inset-*)`. Test: touch.spec.mjs (390x844, touch).
- Offline: media/offline.c `GET /media/offline/<id>.html` = the page (`media_saved_player`: addresses `video`,
  `poster`, `sub/<n>`, text subtitles only, no Language menu), served as text/plain (the app takes text/html for the
  sign-in page); the manifest's `"player": {"page", "files": [app.css, wire.js]}`; core/ui.c `ui_wire_words()` exported.
  wire.js: `window.HemmaApp.place` there = offline mode (no socket; `tell` -> `place(pos, dur, ended)`, `report` ->
  `log`, an `error` -> `cant(why)`, full-screen buttons stay hidden). apps/android: Saved.Item `page`/`pageFiles`,
  `pageName`, `resumeIn`, `range` (SavedTest); OfflineService saves them (failing alone: no player); WatchActivity
  `page()` = a WebView answering `https://saved.hemma.invalid/<id>/...` from the saved files (`shouldInterceptRequest`,
  200/206/416), the bridge, `--safe-l/-t/-r/-b` from the insets, `webViewRunsWire()` (Chrome 69+), Back through the
  `OnBackInvokedDispatcher` (Android 13+) asking the page's place first; else `phone()` (the VideoView). Tests:
  offline_test.c (the page), offline.spec.mjs (the page served as the app does: plays, keeps the place, hands over a
  video it can't play). Tried on an Android 8 emulator (its WebView 58: the page and video through the interception,
  seeking by ranges, the saved subtitle, the bridge; wire.js itself needs 69, so that WebView gets the VideoView).

## 2.9.1 (2026-11-06)

Subtitles that a file keeps packed go along too.

### Fixed

- **Packed subtitle tracks** (owner: "They have subtitles, even hemma says it will upload them, but it does not?"): an
  MKV can keep a track packed with zlib - MKVToolNix did that to subtitle tracks by default for years. Hemma left such a
  track out without a word: a season of Blu-ray rips went up, the upload said the subtitles inside would go along, and
  not one did. Hemma unpacks them now - when an upload converts or takes subtitles out on your device, when Convert
  runs on Hemma's computer, and when Hemma takes subtitles out of the library's MKVs by itself. A real episode's
  Blu-ray subtitles (889 of them) came out byte for byte as ffmpeg takes them out.
- **The library's MKVs looked at again:** the videos Hemma had found holding no subtitles are looked inside once more
  (only those - by their headers, unless there's now something to take), so packed tracks already in the library show
  up by themselves.
- Videos uploaded before this keep no subtitles: drop the same folder on *Add videos* again - the preview says *Only
  its subtitles* for what the library has, and only those go.

### For developers

- modules/av/inflate.h (new, header-only): zlib's format undone - RFC 1950 around RFC 1951's stored, fixed and dynamic
  blocks; canonical codes decoded from their counts per length; code sets checked as zlib checks them; the Adler-32
  checked; the output grown by realloc up to a limit. Ours (only SQLite and FFmpeg's two DTS tables are third-party).
  inflate_test.c: zlib's own streams (made by Node's zlib), hand-made ones it must refuse, every cut, mangled and random
  input. inflate_testmk.h: `zlib_test_pack()` for tests and seeds.
- modules/av/mkv.c: `MkvTrack.zlib` - a track whose only frame encoding is zlib; `emit()` unpacks each frame (at most
  32 MB, 1 MB in fuzzing builds), a frame that doesn't unpack is skipped. zlib with another encoding, bzlib, lzo and
  encryption stay `MkvTrack.compressed`. Test: mkv_unpacks_zlib_frames.
- modules/av/conv_test.c: conv_cleans_webvtt_into_srt takes its packed track now; the fuzz seed
  vp9-refused-srt-pgs-vobsub.mkv packs its PGS track (the conv and mkv fuzzers start with one).
- modules/media/subtake.c: format 2. From format 1 only the rows with no track found go (not the whole table).
  Test: subtake_format_1_looks_again_where_nothing_was_found.

## 2.9.0 (2026-11-04)

Skip intro: Hemma listens to the start of every episode while nobody watches, finds the intro the episodes of a season
share, and the player offers to skip it. On the way, a decoder for the sound of most videos that already play everywhere:
AAC, from any encoder.

### New

- **Skip intro** (owner: "are we able to automatically determine when the intro is? And if so can we add a 'skip'
  button for it?"): while an episode's intro plays, the player shows *Skip intro*; a press goes to where the episode
  starts. On a TV it takes the remote's focus while it shows, so OK skips. Live TV has none (a channel plays on its
  shared clock).
- **Found by themselves, while nobody watches** (owner: "it's perfect when no-one is watching we process stuff"): in the
  background Hemma listens to the first minutes of each episode (at most ten, and less than half of it), a season at a
  time, the newest series first, and takes as the intro the stretch the season's episodes share - wherever it comes,
  after a cold open of any length. It waits while anyone watches, a conversion runs or the subtitles are being taken out
  (the same disk), and a season it was stopped in goes on where it got to. Intros shorter than 15 seconds (a title card,
  a studio's logo) aren't offered. A season with two versions of its intro gets both; a pilot or special without the
  season's intro gets none. On the dev PC, That '70s Show: all 25 episodes of a season of Blu-ray rips (HE-AAC sound)
  got their 30-second intro, after cold opens of one to six minutes, and 23 of 25 of a season of DVD rips - the two
  others share no intro with the rest. On a Raspberry Pi 3B+ an episode takes about 15-30 seconds (most of it reading its start
  from the disk): a library of a couple of thousand episodes over a night or two, once - then only what's new.
- **Library settings → Converting → Skip intros** (admins): how far it has got, what was found, which episodes' sound
  can't be listened to yet, and a switch (on by default).
- **Manage → Intro** on every episode: what was found ("Intro 1:02–1:34"), set it by hand, say the episode has none, or
  let Hemma find it again. A hand-set intro is never replaced.
- **AAC sound decoded** (owner: "if we can make our own true AAC decoder, even on the already encoded AAC, then we could
  make it for everything"): Hemma reads AAC from any encoder - every sample rate, mono to 7.1, every tool of AAC-LC -
  and the AAC core of HE-AAC. With Dolby and DTS it already read, that's the sound of nearly every video: only episodes
  whose sound is MP3 or Opus can't be listened to yet (the card counts them).

### For developers

- modules/av/aacdec.c (`aacdec_open/_decode/_config/_make_config`, layouts native, WAV, Lo/Ro stereo, mono): AAC-LC from
  ISO/IEC 14496-3 - AudioSpecificConfig (explicit and backward-compatible SBR/PS signalling, explicit rates, a program
  config element), SCE/CPE/LFE (CCE refused), DSE/FIL/PCE read past (a fill element's SBR data marks implicit HE-AAC),
  ADTS headers skipped, every rate's band tables, sections, scalefactors, all eleven codebooks + escapes, pulses, TNS,
  M/S, intensity stereo, PNS (FFmpeg's noise generator, so the outputs compare), long/start/short/stop windows with sine
  and KBD shapes; the inverse MDCT as a DCT-IV over a quarter-size complex FFT. Main/LTP/SSR/ER, 960-sample frames and
  coupling channels refused. Checked against FFmpeg: 17 files FFmpeg encoded (all 13 rates, mono, stereo, 5.1, a PCE,
  PNS/IS/TNS/M/S on) match to 136 dB, float rounding; a whole 21-minute HE-AAC episode decodes without an error, its
  core 30 dB from FFmpeg's full decode (the difference is SBR's top band). aacdec_test.c: the transform and windows
  against their definitions and the encoder's, our encoder's streams through it and through aac_testdec.h alike, and
  frames written by hand for every tool. Server only: not in av.wasm.
- modules/av/intro.c: `IntroPrinter` (mono PCM -> filtered and thinned out to 5-8 kHz -> a 32-bit print 16 times a
  second: which of 33 bands between 300 and 2,000 Hz grew louder than the next since the frame before - Haitsma and
  Kalker's robust hash; silence and steady sound match nothing), `intro_read` (a Matroska/MP4 file's default sound -
  AAC, AC-3, E-AC-3, DTS - its first N seconds, times kept across holes), `intro_match` (two prints: equal 16-bit pieces
  vote for offsets, the best 24 are scanned for stretches agreeing to ~11 bits in 32 over a second, three-second gaps
  forgiven, edges trimmed) and `intro_find` (a season: each episode against its next six, the stretch most others share
  - one shared only with one other must agree to 7.5 bits). A 25-episode season matches in under a second.
- tools/avfuzz.c `-DAVFUZZ_AAC` (a config + raw units, any layout, cut units, resets) - the twelfth nightly target
  (fuzz.yml, fuzz.sh, local.sh); seeds `HEMMA_FUZZ_RAW=<dir> build/test aacdec_fuzz_seeds`. 40 minutes with 8 processes
  before this release: 7.7 million inputs, nothing found.
- modules/media/intros.c: the job (a season a thread, `media_intro` raw table by the episode's path below its library
  folder with size and mtime, its own format `media.intro_format` - a new one drops what was found, never an admin's;
  fingerprints kept in memory for 48 files), `media_intro_of` for the watch page, Manage's row and dialog,
  `media.intros` (the switch) and `media.intro` (admins: `how` = set / none / auto). subtake.c and intros.c take turns
  on the disk (`subtake_busy`, `intros_busy`).
- core/ui.h `UiPlayer.skip_from/skip_to/skip_label`: ui_player draws `button.pl-skip[data-p=skip][data-from][data-to]`
  outside the bar; web/wire.js `skipSync` shows it inside the stretch (not its last second), a press sets
  `currentTime` to its end, a TV's bar ([data-arrows]) gives it the focus. tests/browser/player.spec.mjs "Skip intro
  jumps over the intro".
- Real-file checks (never part of the suite): `HEMMA_TEST_AAC=<file> [HEMMA_TEST_AAC_S, _OUT, _WAV]` decodes a file's AAC
  track to float samples; `HEMMA_TEST_INTRO=<season folder> [HEMMA_TEST_INTRO_EXT=.mkv, _S, _PAIRS]` lists what
  intro_find finds there (an -O2 build reads a season in about a minute on a PC).

## 2.8.0 (2026-11-02)

HEVC made H.264 on your graphics card: "On this device" hands the picture to the computer's graphics card when the
browser can use it - about three times faster than every core together, the copies a third smaller.

### New

- **Your graphics card converts** (owner: "implement the encoding path on the gpu if it exist ... painfully slow even
  with a monster cpu"): *On this device* - Library settings' *Play everywhere from HEVC*, a series' Manage, a video's
  page - and an upload's "Make HEVC videos play everywhere too" box now make an HEVC (x265) video's picture H.264 on the
  computer's graphics card, through the browser's WebCodecs: decoded and encoded there, the pictures never leaving the
  card. Hemma's own converter still reads the file, makes the sound and subtitles and writes the copy. Measured on a PC
  with an RTX 3060: four 23-minute 1080p 10-bit episodes in 5 minutes 22 seconds (about 17 times real time), against
  17 minutes 47 seconds on all twenty of its threads - and the copies a third smaller, as good to the eye (46.3 dB PSNR
  against the originals; the processor's 47.1).
- **The one step it needs:** browsers only allow it on a secure address, and Hemma's on your network isn't one. Open
  Hemma on the converting computer through a forwarded port - `http://127.0.0.1:8099` - and the browser counts the page
  as secure; nothing in Hemma changes. [docs/graphics-card.md](docs/graphics-card.md) says how (one `netsh` line on
  Windows). *Library settings → Converting → How hard to work → This device* says whether the card is at work, or how to
  let it.
- Three videos at a time on the card, whole (Full throttle's parts are for cores). A video the card can't take is made
  by the processor as before; one where the card stops part-way is made again by the processor, and the log says why.
  Hemma's log names each copy the card made.

### Fixed

- **An XviD or DivX video one pixel wide or tall no longer reads outside its picture** (found by the nightly fuzzing,
  2026-11-02 and -03): moving its colour from the picture before, the converter looked one row or column before the
  colour's memory. No real video is that size, but a damaged or crafted file could say so. Every other size decodes
  exactly as before.

### For developers

- modules/av/mpeg4.c `pred_chroma`: the chroma plane's edge for motion is the luma's halved but at least one sample (a 0
  took `window()`'s clamp to -1: UBSan's pointer overflow). mpeg4_test.c `mpeg4_one_sample_wide_or_tall` (16x1, 1x16,
  1x1, 40x1); the fuzz seeds gain `mpeg4-one-row` (48x1) and `mpeg4-one-column-qpel` (1x32).

- modules/av/conv.h `AvGpu` / `AvGpuSetup` / `AvGpuPicture`, `AvConvJob.gpu` (+ results `on_gpu`, `gpu_failed`): with
  `h264`, an HEVC picture's blocks go to `gpu->feed` as they are and the H.264 pictures `gpu->take` hands back are written
  as our encoder's (its avcC set with the first: `mp4_set_config`); `open` says no = our decoder and encoder, as ever.
  The survey decodes only the first picture then (the blocks' times for the rate). Whole videos only - no parts or joins.
  conv_test.c: a stand-in card made of our own decoder and encoder gives the same samples as the CPU path.
- modules/av/wasm/avconv.c: imports `gpu_open/feed/end/take/avcc/close`, exports `conv_on_gpu`, `conv_gpu_failed`;
  `conv_run`'s 5th argument `gpu`.
- web/conv.js `card()`: WebCodecs `VideoDecoder` (hvcC -> its codec string) -> `OffscreenCanvas` -> `VideoEncoder`
  (H.264 High, `bitrateMode: 'quantizer'`, QP 23, a keyframe every ~2 s), the converter suspended while it waits (JSPI:
  `WebAssembly.Suspending` / `promising`). The canvas in between: handed straight from decoder to encoder, a 10-bit
  picture went at ~100 frames a second for all the jobs together; through the canvas ~315 for one job, ~470 for three.
  A card that stops: the job runs again without it (`{cardFailed}`).
- web/wire.js: `cardOk()` (a secure page, WebCodecs + JSPI, the card's HEVC decoder and H.264 encoder); a plan with
  `gpu=1`; `CARD_JOBS` (3) jobs on the card; `html[data-gpu]` = on / off / no for `[data-gpu-hint]` (media.css).
- modules/media/upload.c: a here plan with `gpu=1` makes no parts; `?size=...&gpu=1` / `&card=<why>` -> the log.

## 2.7.1 (2026-11-01)

What you saved for offline in the Android app starts where you got to - on the TV, in a browser or in the app at home.

### Fixed

- **Saved for offline follows you both ways:** the app told Hemma where you got to in something saved, but never took
  Hemma's place back. Watch further on the TV or in a browser and the copy on your phone still started where it was when
  you saved it. Now whenever the app is at home - when it finds Hemma, when you put it away from Hemma's pages, and when
  you open the Offline screen - each saved video and audiobook takes the newer of the two places: the one reached on the
  phone goes to Hemma, the one reached anywhere else comes to the phone. Something watched to its end starts from the
  top, as on Hemma's pages.
- **An older place no longer wins:** a place reached on the phone, offline, was sent to Hemma even when you'd watched
  further on the TV since - and Continue watching went back. The newer one wins now. (Places reached with an older app
  have no time and are sent as before.)

### For developers

- modules/media/offline.c: `GET /media/offline/places.json?ids=<id>,<id>...` (at most 64; offline's who-may rules) =
  `{"v":1,"now":<Hemma's clock>,"places":[{"id","pos","dur","done","at"}]}` - the viewer's `media_watch` rows,
  `at` = `MediaWatch.updated`; ids without a row are left out.
- apps/android: `Saved.places` / `placesPaths` (30 ids an ask) / `settle(item, place, skew)` = KEEP, SEND or TAKE, the
  newer place winning (skew = Hemma's clock less the phone's); `Item.placeAt` (item.json `place_at`, the phone's clock),
  `Item.take`; `Item.start()` is 0 once ended. `Offline.sync` asks Hemma's places first, then sends or takes each (a
  404 = a Hemma before 2.7.1: unsent places are sent, as before); it runs from `MainActivity.home()`, `onStop` (2 s
  later: the paused player's report first) and `OfflineActivity.onResume`. `Offline.base` / `agent` shared with
  OfflineService. SavedTest: the rules.

## 2.7.0 (2026-11-01)

Library settings in tabs, Manage one tap away, and how hard converting works - up to every core on one video.

### New

- **Library settings in tabs:** Overview, Converting, Manage, Folders, Online and Devices instead of one long page.
  Overview has the counts and a *Needs a look* list - films without a year, videos left out, unfinished uploads,
  conversions that failed or didn't fit, a new disk - each a tap away from the tab where it's done.
- **Manage, easy to find:** a *Manage* button in Watch's header opens the whole library - every series and film, A-Z or
  biggest first, with a search - each one a tap from its Manage. Every episode's page has *Manage* too (its row in the
  series' Manage), and films get a Manage view of their own: their files, Fix title, Picture and Remove.
- **How hard to work:** *Low power* (about a third of the computer's cores: it stays free for everything else),
  *Medium power* (about two thirds, the default) or *Full throttle* (all of them) - for Hemma's computer, and for the
  device you're using for *On this device* and uploads. The Converting tab says what each means on each machine.
  The room a device may fill with copies being made now goes up to 256 GB (it stopped at 32), and each tier gets at
  least what its cores need at once - an 8 GB room had held Full throttle to about ten 1080p episodes.
- **Full throttle uses every core on one video:** when fewer videos are left than cores, a video being made H.264 from
  HEVC is made in parts side by side and joined - a film no longer takes one core for hours while the rest wait. On a
  device, its parts are sent as they're made and Hemma joins them.
- **HEVC made H.264 while uploading:** a box under *More options* (off by default) re-encodes HEVC uploads to H.264 on
  the sending computer - one pass, instead of uploading and then converting on this device. It says which of your
  devices can't play HEVC, if any.

### Fixed

- **A copy made on your device takes its original's place too:** with *Do that by itself after each conversion* ticked,
  Hemma's own conversions removed the original, but a copy made *On this device* left it beside the copy.

### For developers

- modules/media/media.c: `page_settings` draws one tab of `SET_TABS` (media.h `MEDIA_SETTINGS_*`: `/media/settings`,
  `/converting`, `/manage`, `/folders`, `/online`, `/devices`; Converting, Manage and Online admins' only - anyone else
  gets Overview); `look_card` = Overview's *Needs a look* (convert.c `convert_summary`, drives.c
  `media_drives_attention`). Links into Library settings go to the tab that holds their thing.
- modules/media/manage.c: `media_manage_library_card` (the Manage tab: `?q=`, `?sort=size`) replaces "What takes room";
  the watch page's `media_manage_watch_button` is *Manage* for any video (an episode to `/media/series/<id>?manage=1&s=N
  #media-m-<id>`, a film to `?manage=1`: `media_manage_film_view`), Picture/Remove/Fix title moved into that view.
- modules/media/convert.c: `convert_power_workers(tier, cores, phone)` (Low 30%, Medium 60%, Full all, MAX_WORKERS 32;
  a phone 1 or 2), setting `media.power`, pref `media.power_here`, action `media.power` (where=server|here, tier),
  `convert_power_card`; workers over a lowered tier stop after their video (`pick`). Full throttle: `split` makes a long
  HEVC-to-H.264 item `nparts` jobs (`convert_piece_path`: `x.web.mp4.p<k>.conv.part`), workers take parts before new
  items, `part_finished` - the last one joins (`ConvertJob.npieces`). `convert_device_workers(c)` = this session's
  device at its person's tier: devices.c keeps each device's `cores` (wire.js sends `navigator.hardwareConcurrency` with
  `media.caps`); the converting forms carry `data-workers`.
- modules/av/conv.c: `AvConvJob.piece_from/piece_to` (a part: decoded from the keyframe before it, its own pictures
  encoded, an empty edit to where it starts - mp4.c `mp4_set_delay`) and `AvConvJob.pieces/npieces` (the join: the
  parts' pictures as they are - each part's settings record must be the encoder's - the sound and subtitles from `in`).
  wasm `conv_part(size, quality, from_ms, to_ms)`; conv.js `cut`. Tests: conv_makes_one_video_in_parts_and_joins_them;
  a seed, hevc-three-keyframes-aac.mkv.
- modules/media/upload.c: `here_parts` - on Full throttle a here batch's long videos get part entries (`part_of`,
  `cut_from/_to`; the plan's todo `{"i","f","part":[from,to],"share"}`), their video's progress theirs
  (`part_progress`); `upload_tick` joins them on a thread (`join_worker`) and settles a here copy's original
  (`UpFile.settle`, convert_replace_original). `upload_has_part` keeps a scan off waiting parts. The upload form's `h264`
  box: wire.js passes it to each job (`use.h264`). `HEMMA_TEST_PART_MS` (the browser tests: parts of 300 ms).
- docs/decisions/0014: how hard conversions work, and videos in parts.

## 2.6.1 (2026-11-01)

A copy ends where its original does: no pictures cut off, none added.

### Fixed

- **A copy's last pictures:** a copy whose picture Hemma copied (H.264 or HEVC with B-frames - most releases) stopped
  about two pictures before its end, a twelfth of a second. Hemma's MP4 writer worked out how long to show the picture in the
  order pictures are stored, not the order they're shown in. Every picture shows now; copies made before keep that
  twelfth of a second off their end.
- **What an MP4 hides stays hidden:** an MP4 can say that some of its pictures or sound aren't shown - an encoder's last
  pictures, or a cut made without re-encoding. Hemma's converter showed them anyway: an episode's MP4 hid its last two
  pictures, and its H.264 copy showed them. A copy now shows no more than its original.

### For developers

- modules/av/mp4.c: an edit list shows a track from `start` to where its last sample in presentation order ends
  (`Trk.shown_end` = decode time + composition offset + length), no longer the sum of lengths less `start` - which, for
  a copied picture with B-frames (`start` = the reordering), hid its last pictures. `Mp4Track.end` = media time where
  showing stops (an edit list that ends early; 0 = to the end). mp4_test's edit list of 208.5 ms is 292 ms now.
- modules/av/mkv_mp4.h: `MkvTrack.end` = where the last edit ends, on the frames' pts clock (ns; 0 = none, as in
  Matroska).
- modules/av/conv.c: a re-encoded picture at or past it is decoded (a shown one may be predicted from it) but not
  encoded; a copy gets `Mp4Track.end` on each track's own clock - the picture's, AAC made from Dolby/DTS (after the
  priming), Opus (after the pre-skip), AAC/MP3 copied - bounded by `end_after()`. Tests:
  conv_leaves_out_what_an_mp4_edit_list_hides, mp4read_keeps_what_an_edit_list_hides_hidden; the mp4 fuzz seed
  h264-ac3-edit-end.mp4.
- The program is about 5 MB (4.7 MB for a Pi in 2.6): README and CLAUDE.md said 4 and 3.3.

## 2.6.0 (2026-10-31)

HEVC (x265) videos can be made to play everywhere: Hemma's converter decodes HEVC now and makes an H.264 copy - on
Hemma's own computer, or on the computer you're using, for a whole series, a season, one episode or film, or everything
at once.

### New

- **HEVC made H.264:** HEVC (x265, H.265) videos - most of today's smaller releases, 8- or 10-bit - were copied as they
  were into an MP4, which plays on Apple devices, newer TVs and phones, and in browsers with HEVC hardware, but not
  everywhere. Hemma's converter decodes HEVC now and makes an H.264 copy that plays on every device. It takes the place
  of the HEVC copy Hemma made earlier, or comes beside an HEVC original as its copy; an original is never written over
  (with *Do that by itself after each conversion* ticked, a copy made on Hemma's computer takes its original's place,
  as any conversion's does).
- **Choose where it runs:** decoding HEVC and encoding H.264 is heavy work - hours for an episode on a Raspberry Pi,
  minutes on a laptop or desktop. Every place that offers it has two buttons: **On Hemma's computer** (Hemma's own
  queue, a few at a time; good when Hemma runs on a strong PC) and **On this device** (the browser you're using converts
  it: it reads the video from Hemma, makes the copy and sends it back - keep the page open until it's done).
- **What still needs it, and in what sizes:** **Watch → Library settings → Play everywhere from HEVC** lists every
  series with HEVC episodes (how many each), the films, and *All of them*, each with both buttons. A series' **Manage**
  offers the whole series and each season; a video's own page offers that episode or film. The list shrinks as copies
  arrive, so it can be done a bit at a time. While your device converts, its progress shows in the same places.

### Fixed

- **A page that's uploading or converting keeps going when Hemma changes:** asked to load again (Hemma was updated),
  such a page stopped at the browser's "Leave this page?" question until someone answered - a night's converting
  waiting on it. It loads again once the work is done.

### For developers

- modules/av/hevc.c, hevc_ctu.c, hevc_dsp.c (hevc.h, hevc_int.h): an HEVC decoder, Main and Main 10 (ITU-T H.265), all
  of the syntax those profiles allow - B-pictures and reordering, long-term pictures, AMP, PCM, transform skip and
  bypass, sign hiding, scaling lists, weighted prediction, tiles, WPP, dependent slices, deblocking, SAO. Fed hvcC +
  length-prefixed blocks (an MKV's or MP4's) or Annex B; frames in display order with their times, 8-bit planes or
  16-bit for 10-bit, cropped to the conformance window. Refused by name (`hevc_unsupported`): not 4:2:0, more than 10
  bits, luma and chroma of different depths, interlaced video sent as fields, the range/multilayer/screen-content
  extensions. Checked against FFmpeg: 24 x265/kvazaar clips with every tool and three real
  episodes/films (8- and 10-bit, up to 1080p) the same to the bit - whole episodes of 32,188 and 33,435 frames. About
  45-55 fps at 1080p on one PC core. hevc_testenc.h = a test writer (every syntax element at random, or pictures with
  known samples); hevc_test.c.
- modules/av/conv: `AvConvJob.h264` - the picture must end up H.264: HEVC is decoded and re-encoded (on a 90 kHz
  clock, each picture's own time, like MPEG-4 Part 2), AV1 refused ("only copy so far"), never `as_is`. wasm
  `conv_run(size, quality, audio_kbps, h264)`. A new fuzz target, `hevc` (avfuzz, nightly too), and a seed,
  `hevc-random-10bit-aac.mkv`; convfuzz converts every "HEVC copied" input again with `h264`.
- modules/media/convert.c: `ConvertJob.h264` / `.replace` (only ever over a `.web.mp4`: a video standing for two
  versions of one name whose HEVC one is an original isn't offered); `convert_h264_need/_from/_paths/_set`; `media.convert`
  takes `h264=1` with `id=`, `series=` [+ `season=`], `films=1` or nothing (all). `convert_h264_card` (Library
  settings) and `convert_h264_buttons` (also Manage and the watch page).
- modules/media/upload.c: a plan `{"here": "<what>"}` = a batch of library videos converted by the browser - each file's
  `from` (the video read), target = where the H.264 copy goes, `replace` (a PUT may write over Hemma's HEVC copy);
  the answer's `remote` lists `/media/file/<id>?src=1` (stream.c: that very file, not its playable copy nor a one-sound
  view; admins). wire.js: `form[data-here]` needs no picked files; conv.js reads a remote file with Range requests and
  passes `h264` - a read without any answer (`{net}`) is waited out like a PUT's, up to 30 minutes, not counted as a try.
  A `reload` that comes while an upload runs waits for its end (upload.spec.mjs "load again").

## 2.5.0 (2026-10-30)

XviD and DivX videos, which played nowhere, are converted. MP3 and Opus sound get a copy too, and so do MP4s with Dolby
sound. Series and films without a picture can get one from the internet, and Hemma learns which videos play on your own
devices.

### New

- **XviD and DivX videos are converted:** MPEG-4 Part 2 video - XviD, DivX 4 and later, the usual kind in an AVI and
  in older rips (ten episodes of Solsidan) - played on no device: no browser, phone or TV decodes it. Hemma's converter
  decodes it now and makes it H.264, from an MKV (an AVI's track kept in an MKV too) or an MP4, the sound converted or
  copied as ever. Each picture keeps its own time, so a video whose pictures come at an uneven pace (one of them: 11.7
  a second, unevenly) stays in step with its sound. Uploads convert them in the browser; **Watch → Library settings →
  Convert** offers the ones already in the library. Not yet: XviD that is interlaced or uses *global motion* (GMC),
  and DivX 3, an older codec - Hemma says so.
- **Two files of one name are one video:** an episode or film in two files of the same name and length - Arthur's
  "x.mkv", whose Vorbis sound iPhones don't play, beside an "x.mp4" - showed up twice. Now it's one video that plays the
  file that plays in more places; Manage and its page call the other *Another version*, and **Keep only the most
  compatible version** deletes it.

- **Pictures from the internet:** a series or film without a picture can get one by itself - a series' poster from
  TVmaze, a film's from Wikipedia, found by its title and year (why 2.4 asks for the year). No key or account: tick
  **Watch → Library settings → Pictures from the internet** (off until an admin does, like categories). A picture you
  set yourself always stays, and Hemma never writes over one. Found the wrong one? Paste the right one's link - the
  show's TVmaze or IMDb page, the film's Wikipedia page - under the title's **Categories** (Manage for a series), or
  set a picture of your own. Wikipedia answers only over https, which Hemma fetches through the computer's own
  `curl` (there on a Raspberry Pi, Windows 10 and later, and macOS); without it films get no pictures, series still do.
- **What your devices play:** *Play everywhere* counts the videos every device there is plays; HEVC (x265) and AV1
  copies play on most from the last few years, just not on every one. Now each phone, computer and TV that opens Watch
  tells Hemma which kinds of video it plays, and **Watch → Library settings** shows *Play on your devices* beside it, a
  card with why the rest doesn't play everywhere (counted by reason), and - for admins - each of your devices with what
  it can't play. A video's page says whether it plays on your devices, or names the ones it doesn't.
- **Videos with Opus sound are converted:** an MKV with Opus sound went up as it was, "Its sound is Opus, which the
  converter can't change yet". The copy now takes the Opus as it is into the MP4 - nothing re-encoded - where Chrome,
  Firefox, Edge, Safari 17 and later, and Android play it (in an MKV only Chrome and Edge did). A WebM with Opus already
  plays as it is and stays so. Uploads convert them in the browser; **Watch → Library settings → Convert** offers the
  ones already in the library.
- **MP4s with Dolby or DTS sound are converted:** an MP4 or MOV with Dolby Digital (AC-3), Dolby Digital Plus or DTS
  sound - DVD rips such as the owner's DuckTales, 101 episodes - played its picture silently in Chrome and Firefox,
  and Hemma's converter read only MKV files. It reads MP4 and MOV now: the picture is copied, the sound made AAC. An
  MP4 that already plays everywhere (H.264 with AAC or MP3) is left as it is - while uploading too, quietly; the
  preview says *Converted here if needed*. **Watch → Library settings → Convert** offers the ones already in the
  library.
- **Videos with MP3 sound are converted:** an MKV with MP3 sound (small x264 encodes - 35 of the owner's 54 Disney
  films) went up as it was, "Its sound is MP3, which the converter can't change yet". The copy now takes the MP3 as it
  is into the MP4 - nothing re-encoded, so it takes seconds - where every browser, iPhone, iPad and TV plays it (in an
  MKV only Chrome and Edge did). MP3 at half rates (24 kHz) too. Uploads convert them in the browser; **Watch → Library
  settings → Convert** offers the ones already in the library.

### Fixed

- A series uploaded from one folder no longer splits in two: a run of years ("(1987-1990)", "1988-89") is read as the
  year, so a release pack's folder ("DUCKTALES (1987-1990) - The Complete ORIGINAL TV Series ... 480p Proper DVDRip x264")
  names the show cleanly. DuckTales' seasons 2 and 4 had gone into a series of their own; the folders already in a
  library come together by themselves - names are read again at every start.
- Category lookups no longer run the moment a title is renamed: they wait until the library has read the new name.
  Renaming DuckTales' folder to "Ducktales (1987)" had looked it up with the old name and no year, and found the
  2017 DuckTales.
- The words for sound the converter can't take yet no longer say "browsers play it silently" for sound that browsers
  play (Vorbis, FLAC): only TrueHD's do.

### For developers

- modules/av: `MP4_MP3` in the MP4 writer ('mp4a' + esds, object type 0x6B for MPEG-1, 0x69 for MPEG-2's half rates,
  no DecoderSpecificInfo); `A_MPEG/L3` in `AV_CONV_CODECS` as a copy - each frame its own sample (mp3_frame_size splits a
  block holding several), 1152 or 576 samples long. A new fuzz seed, `h264-mp3.mkv`. media/convert.c: H.264/HEVC/AV1
  with MP3 is a remux.
- modules/av: an MP4/MOV reader behind mkv.h's API (mkv_mp4.h: mkv_open knows an MP4 by its first box; codecs named
  in Matroska's terms, so the converter takes them unchanged - avc1/hvc1/av01, mp4a by object type, ac-3, ec-3, dts;
  tx3g subtitles as text; chapter and text tracks left out; times from ctts and the edit list; fragmented files
  refused). `AvConvJob.as_is`: an MP4 whose picture and sound play everywhere (H.264, `hvc1` HEVC or AV1 with AAC or
  MP3) is left as it is - `conv_run` says 3, conv.js `{plays}`, and the upload sends the original with `?plays=1`, not
  "sent as it is". A copied picture's times are rounded to the nearest 90 kHz tick, not each frame's length down (an
  MP4 at 1/24000 s ran 0.24 s short per episode). A new fuzz target, `mp4` (nightly too), and the seed `h264-ac3.mp4`.
  media/convert.c: an MP4/MOV with Dolby or DTS sound is a transcode; the upload plan sends MP4s through the converter.
- modules/av: `MP4_OPUS` ('Opus' + dOps, "Encapsulation of Opus in ISO Base Media File Format"); `A_OPUS` in
  `AV_CONV_CODECS` as a copy - the MKV's OpusHead made a dOps (version 0, big-endian; mapping families 0 and 1), each
  packet its own sample as long as its TOC byte says (RFC 6716), the pre-skip as the edit list's start; mkv_mp4.h turns
  an MP4's dOps back into an OpusHead. A new fuzz seed, `h264-opus.mkv`. media/convert.c: an MKV (not a WebM) with Opus
  is a remux; an MP4 with Opus plays as it is.
- modules/av: mpeg4.c, an MPEG-4 Part 2 decoder (ISO/IEC 14496-2 Simple and Advanced Simple Profile): I-, P- and
  B-VOPs (S-VOPs without warping points), intra AC/DC prediction, the H.263 and MPEG quantisers, one or four vectors,
  half and quarter samples, direct mode, video packets with concealment, VOPs not coded, DivX's packed blocks; a frame's
  pts = the block times handed out smallest first, so reordering, packed blocks and uneven rates keep their times.
  Interlaced coding, GMC, data partitioning, shapes and the like are refused by name (`mpeg4_unsupported`). Checked
  against FFmpeg on three real episodes (XviD 1.3 with B-frames in MKV; Simple Profile MP4s with resync markers) and on
  clips from FFmpeg's and libxvid's encoders with every tool: 49-66 dB luma PSNR, nothing concealed - what differs is the
  IDCT (modules/av/idct.h, the MPEG-2 decoder's, now shared). conv.c: `V_MPEG4/ISO/ASP`, `V_MPEG4/ISO/SP` and
  `V_MS/VFW/FOURCC` (by the BITMAPINFOHEADER's fourcc: XVID, DIVX, DX50, FMP4 ...) in `AV_CONV_CODECS`; MPEG-4 pictures
  are timed by their pts on a 90 kHz clock. mpeg4_testenc.h writes test streams; three new fuzz seeds and a fuzz target,
  `mpeg4` (nightly too). media: `convert_need` makes MPEG-4 Part 2 in an MKV or an MP4 a transcode; the probe calls
  DivX 3 `msmpeg4`; library.c pairs two videos of one name and length (the more compatible stands for both, as a copy
  made here does).
- media/devices.c: Watch pages carry a hidden list of media types (`[data-caps]`); wire.js answers it once a load with
  `canPlayType` as the live action `media.caps` (one letter each); table `media_device` (person, the session's browser,
  the answers; made at start) - a device counts for 30 days. The breakdown is logged when a scan changes it, and each
  new device with what it plays.
- core: `plat_run()` runs a program and waits (posix_spawn / CreateProcess, no shell, a time limit) and
  `fetch_https()` GETs an https address through the computer's own curl - still no TLS in Hemma
  (docs/decisions/0012). media/lookup.c: the pictures (setting `media.lookup_art`, table `media_art`, made at start;
  saved where Set picture puts one, `media_art_on_disk`), actions `media.lookup_art` and `media.art_id`.

## 2.4.0 (2026-10-30)

Films get their year: Hemma asks for it while uploading, and knows a film without one when it sees it.

### New

- **The year of a film** (owner: "the year of a movie to be almost mandatory ... Otherwise it's hard to identify
  stuff"): the upload's preview gives every film without a year a *Year* box - the year is what tells The Lion King
  (1994) from The Lion King (2019) - and *Start* asks first when some are left empty. The film goes into
  *Movies/Title (Year)/*; its file keeps its name.
- **"These are films"** on the preview for a folder of videos Hemma reads as other videos (a *Disney* folder of
  films named without years): they go into Movies, each into its own *Title (Year)* folder.
- **Films without a year** are listed under **Watch → Library settings**, each with *Fix title* to add it.

### Fixed

- A collection's order number isn't part of a film's title: *1  Aladdin*, *2  The Return Of Jafar*, *1.5. The Lion
  King (Hakuna Matata)* are *Aladdin*, *The Return Of Jafar*, *The Lion King (Hakuna Matata)*, in that order.
  *101 Dalmatians* stays as it is.
- A video an hour long or more that names no episode is a film, wherever it lies (not under *Home videos*) - a
  folder of films called *Disney* came out as 54 other videos.

### For developers

- modules/media/names.c: `MediaName.order` (a leading "1  ", "1. ", "1.5. ", "2 - " in tenths; one plain space or 4
  digits keep the number in the title) and `media_parse_name_film` (read as if under a Movies folder; a home-videos
  folder still wins). library.c `feature_film`: an other video of 60 minutes or more (not an extra, a disc's title
  or a play-all) is read that way, at the scan and from the cache.
- modules/media/upload*: the preview's `y.<16 hex>` (a film's year, key = `upload_show_key` of its title as found;
  1880 .. next year) and `films.<16 hex>` = 1 (the top folder's videos are films, `UpSorted.group`) fields, read from
  the live preview and Start's plan alike (`UpSortOpts.years` / `.films`); `UpSorted.film`, `.no_year`, `.as_film`;
  the form's `data-confirm` while films lack years.

## 2.3.0 (2026-10-30)

The app saves videos and audiobooks for offline.

### New

- **Save for offline** (in the Hemma app): a video's page, a season (on its series page) and an audiobook's page have
  *Save for offline*. The app downloads it to the phone - in the language you listen to, with its subtitles; a book
  with its chapters and cover - and keeps it until you delete it. Grown-ups and children can (a child only what's open
  to children); guests and display accounts can't.
- **The app's Offline screen** lists what's saved, how big it is and how much room the phone has left, with *Play*
  and *Delete*. Open it from Watch in the app, from Your account, or - away from home, when Hemma can't be reached -
  from the app's own start screen.
- **Playing offline:** videos in the phone's own player; audiobooks with the lock screen's controls, 15 seconds back,
  30 forward and the chapters. Where you got to goes back to Hemma the next time the app reaches it at home, so
  *Continue watching* and your books carry on from there.
- **More about the app** in Hemma: Your account says what the app does, in a browser and in the app.

### For developers

- modules/media: `GET /media/offline/<id>.json` (a video's or a book's manifest for the app: its files - a video's
  address with the viewer's sound -, text subtitles, chapters, poster, the viewer's place) and
  `/media/offline/season/<series>-<n>.json` (a season's list); `hemma-app:save?m=<manifest>` and `hemma-app:offline`
  links, rendered only in an app session (`session_in_app`) for members, admins and children.
- apps/android: the app takes `hemma-app:` links, downloads itself (HttpURLConnection with the session cookie, Range
  resume, a dataSync foreground service - not DownloadManager, whose process may lack Android 17's local-network
  permission), keeps each item in its own folder under the app's files, plays videos natively and audiobooks through
  PlayerService, and posts offline places back with `/a/media.progress`.

## 2.2.0 (2026-10-30)

Films and series in several languages keep them all, and everyone hears their own.

### New

- **Every sound track is kept:** converting an MKV used to keep one sound track, the one the file marks as default -
  a film with Russian, Ukrainian and English sound came out Russian only. The copy now keeps every sound track Hemma
  can convert (up to 8), each with its language and name, in the browser while uploading and in Convert alike.
- **Your language:** the first time you open a video with sound in several languages, Hemma asks *Which language do
  you want to watch in?* and plays every such video in it from then on (one without it plays in its own). Change it
  under **Watch → Library settings → Sound language**, or pick *As each video comes*.
- **A Language menu in the player** for a video with several sound tracks: switch while watching, from the same
  place. The pick is kept for that film, and for a series' next episodes.
- It works in every browser, on the TV and in the app: Hemma sends each viewer the video with only the sound they
  listen to (browsers play one sound track; only Safari switches between several). A download keeps them all.
- **Open the app instead!** Someone who has signed in from the Hemma app but opens Hemma in an Android phone's
  browser gets a card on Home with *Open the app*, which opens the app (2.2's - an older app, or none on that phone:
  the button gets the app instead). Before, the card left out everyone who had the app.

### For developers

- modules/av: the converter keeps every sound track `audio_ok` takes, up to `AV_CONV_MAX_AUDIO` (8), in the MKV's
  order: video first, then each sound with its ISO 639-2 language (mdhd) and name (hdlr), only the default one
  tkhd-enabled, all in alternate group 1; with two or more, sound samples go out in runs of 48 (~1 s) so the index
  stays small. A sound track that turns out undecodable is dropped while another lives (`mp4_drop_track`).
- modules/media: `media_mp4_sounds` lists an MP4's sound tracks (the probe counts them: `MediaProbe.nsounds`; the
  library keeps them per video - `media_sounds`, in a video row's spare `tags` column), and `media_view` makes an
  MP4 seen with one sound track - a new ftyp + moov in memory, the file's own mdat as it is - which `/media/file/<id>?a=<n>`
  serves. Prefs `media.soundlang` (asked when empty; `-` = each video's own) and `media.snd.<series or video id>`
  (the Language menu's pick); actions `media.soundlang` and the live `media.sound`.
- core/ui: `UiPlayer.sounds` puts a Language menu in the player (`[data-snd]`, wire.js `sndChoose` swaps the video's
  address and goes on from the same place).
- apps/android: `hemma://open/<path>` opens that page of the Hemma the app knows (an intent filter, VIEW + BROWSABLE;
  only a path, never an address); the Home card links it as an Android `intent:` with the download as
  `S.browser_fallback_url`.

## 2.1.0 (2026-10-29)

AV1 videos get a copy too, and Hemma on an Android phone's browser offers the app.

### New

- **The app, offered where you'll see it:** opening Hemma in the browser on an Android phone, Home starts with a
  card - *Hemma has an app for your phone* - with *Get the app* and *Not now*. It isn't shown inside the app, once
  you've signed in from the app, after *Not now* (the app stays under Household → Your account), on computers, or on
  a display account's screen.
- **AV1 videos are converted:** an MKV with an AV1 picture (web releases, "AV1" in the name) used to go up as it
  was, with "Its picture is AV1, which the converter can't change yet". Hemma now copies its picture into an MP4,
  as it does with HEVC: quick, nothing re-encoded, so an episode takes seconds, on a Raspberry Pi too. The copy
  plays in Chrome, Edge and Firefox, on Android phones and in the Hemma app, on most TVs from the last few years,
  and on the newest iPhones, iPads and Macs (Safari plays AV1 only on Apple's devices with an AV1 chip: iPhone 15
  Pro and later, Macs and iPads with M3 or later). The video's page says *Plays on newer devices*.
- **The sound of an AV1 video is fixed too:** Dolby (AC-3, E-AC-3) or DTS sound beside an AV1 picture is made AAC.
  Before, the whole file was refused, its silent sound with it.
- Uploads convert AV1 MKVs in the browser, and **Watch → Library settings → Convert** offers the ones already in
  the library.

### For developers

- modules/av: `MP4_AV1` in the MP4 writer ('av01' + 'av1C', the file's `av01` brand), and `V_AV1` in
  `AV_CONV_CODECS` as a copy: MKV's CodecPrivate is the AV1CodecConfigurationRecord the MP4 needs (a file without
  one is refused, saying so); a temporal delimiter leading a block is dropped. A new fuzz seed, `av1-eac3.mkv`; the
  refused-picture seed is VP9 now (`vp9-refused-srt-pgs-vobsub.mkv`).
- modules/people: a Home card (`widget`, order 2) for a session whose browser is on Android (Session.agent) and not
  the app, while the app is built in; `people.app_hint` sets the pref `people.app_hint` = "off"; a person with any
  session from the app isn't asked.
- GitHub Actions on Node 24 (Node 20 is going away): checkout v7, cache v6, upload-artifact v7, download-artifact v8,
  setup-java v6, setup-node v7. `mlugg/setup-zig` has no Node 24 version yet; GitHub runs it on Node 24 meanwhile.

## 2.0.0 (2026-10-28)

Hemma gets an app: Hemma for Android finds Hemma on the home network by itself.

### New

- **The Hemma app for Android**, from your own Hemma: Household -> Your account -> *Get the app for Android*. It
  looks for Hemma on the Wi-Fi you're on by itself (no address to type), keeps you signed in, and opens Hemma's
  pages in a window of its own. It only ever connects to Hemma on the home network.
- **Audiobooks with the phone locked, in the app:** the app's own media controls on the lock screen and in the
  notifications, with the cover, the chapter, play/pause, 15/30 seconds and the chapters.
- Your account's list of devices says "The Hemma app on Android" for a sign-in from the app.

### For developers

- `GET /hemma.json` (public, like `/healthz`): `{"hemma": version, "id": this Hemma's own id, "name": the
  household}` - what the app looks for. The id is made once (setting `core.instance`).
- apps/android: plain Java on Android's own APIs, no libraries, no Gradle - `apps/android/build.sh` / `make app`
  / `./build.ps1 app` (aapt2, javac, d8, zipalign, apksigner), about 40 KB; docs/decisions/0011, docs/android.md.
  A build that finds the Android SDK and a JDK puts it into the program as `/static/hemma.apk`. Its address rules
  are tested with a JDK alone (test/NetTest.java); CI builds it (build.yml `android`).
- Releases carry `hemma-android.apk`, signed with the project's app key (GitHub secrets `HEMMA_APP_KEYSTORE`,
  `HEMMA_APP_KEY_PASSWORD`; a release without them fails), and the programs serve that same app.
- The installer announces Hemma through Avahi (`deploy/avahi-hemma.service` -> `/etc/avahi/services/hemma.service`).
- web/wire.js: in the app (`window.HemmaApp`) the listener tells the app what plays and takes its lock-screen
  buttons back through `window.hemmaAction`.

## 1.6.0 (2026-10-28)

Audiobooks: Watch gets an Audiobooks tab, and a book keeps playing with the phone locked.

### New

- **Audiobooks in the library:** an `.m4b` anywhere in a library folder is an audiobook, and so is a folder of
  `.mp3` or `.m4a` files inside a folder called *Audiobooks* (*Ljudböcker*, *Audiolibros* ... work too) - each such
  folder one book, its files in order, `CD1`/`CD2` folders included. Hemma reads each book's title, author,
  narrator, cover and chapters from the files themselves (a title that is only a file's name, or ends in which
  recording it is - LibriVox's "velveteen_rabbit", "Ozma of Oz v2", "(version 3)" - is tidied up). Books in one
  folder are a series, in the order of the numbers their names start with ("1 Harry Potter and ...").
- **The Audiobooks tab** under Watch (there once the library has a book): Continue listening, then every book, a
  series' books together. Search finds books by title, author, narrator and series.
- **A book's page:** its cover, who wrote and reads it, its chapters, and a player made for listening - back 15 s,
  forward 30 s, previous and next chapter, speed (0.8× to 2×, remembered on that device) and a sleep timer (15 to
  60 minutes, or the end of the chapter). A book in several files plays them one after the other.
- **Listening with the phone locked:** the lock screen shows the book, its cover and the chapter, with play,
  pause, 15/30 seconds and the chapters. Your place is kept as you listen, also while the phone is locked: when
  the page loses its connection, it sends your place the plain way.
- **Your place in a book** is kept for each person, like a video's - but a book counts as finished only at its
  very end, not at 92% like a film with its credits.
- **Downloads** for grown-ups: a book in one file as that file, a book in parts as one .zip.
- **Uploads take audiobooks:** `.m4b`, `.m4a` and `.mp3` files go into the library's *Audiobooks* folder, their
  folders kept; their pictures go with them. A show's theme song or a film's soundtrack goes with its show or film.
- **Children** see only the books outside folders marked *Not for children*, as with videos.

### Fixed

- **A paused video played on from another page:** a video paused before going to another page in Hemma (Watch, Add
  videos ...) kept its file, and a keyboard's play key or the computer's media controls started it again, unseen -
  only its sound. A video or a book taken off the page now lets go of its file whether it was playing or paused, and
  a book leaves the lock screen with its buttons.

### For developers

- modules/av/audiotags.c: an audio file's tags, chapters (QuickTime chapter tracks, Nero `chpl`, ID3 `CHAP`) and
  cover without decoding it - MP4/M4B/M4A by walking its boxes (an audiobook's moov can be 18 MB, mostly sample
  tables, before or after the mdat), MP3 by its ID3v2/ID3v1 tags and Xing/VBRI/CBR length. A new fuzz target
  (`tags`, tools/avfuzz.c, nightly).
- The library: file type MF_AUDIO (mediainfo.h `media_is_book_file`), MediaIndex.tags (each audio file's, kept in
  the cache's new `tags` and `chapters` columns, added in place) and .books (booklist.c). A book's id is its first
  part's file id, so its progress is a media_watch row like a video's. modules/media/books.c: the pages and the
  player's markup; `/media/cover/<file>` serves the picture inside a file; `/media/zip/<book>` a book in parts.
- web/wire.js "the listener": `audio[data-book]` + `[data-listen]`, data-parts, the Media Session API, progress
  over the socket or `fetch(..., {keepalive: true})`.
- core/ui.c: icons back15, fwd30, prev, next, moon, book.

## 1.5.1 (2026-10-28)

Hemma on a Raspberry Pi no longer grows in memory while videos are uploaded or watched.

### Fixed

- **Memory that only grew:** on a Pi, Hemma held about 20 MB after a start, 100 MB after an afternoon of uploads,
  and gained a megabyte or more a minute during a long one - until a restart, or until the Pi ran out. Nothing was
  lost from Hemma's point of view: every upload piece (and every video request, subtitle picture and download) is
  handled on a thread of its own, and that thread freed the little record the main loop had made for it. The C
  library of Hemma's Pi and Linux programs (musl) never reuses a block freed that way while the main loop keeps
  allocating, so each one stayed taken: about 2.6 KB for every 16 MB piece of a copy kept in memory. The threads now
  hand those records back and the main loop frees them; a test upload of 1,600 pieces left memory where it was
  (before: +4.6 MB). Windows and the CI's Linux (glibc) never showed it.
- **The Network page leaked a list** each time a full list of 1,024 devices made room for a newcomer.

### For developers

- core/base.h `free_on_loop(p)` / `buf_free_on_loop(&b)`: a worker thread hands back what the event loop allocated
  (its job, the bytes `conn_detach` gave it); `server_run` frees them on its next turn (`free_on_loop_now()`, also in
  `app_halt`). A worker never grows an event-loop buffer either (that frees its old bytes on the thread): it copies it
  into one of its own. thread_spawn's own start record goes the same way. Used by every worker: upload.c (PUTs,
  picture tracks), stream.c (streams, zips, subtitle pictures), backup.c (downloads), update.c (uploaded updates),
  library.c (the scan), subtake.c, lookup.c. [Decision 0010](docs/decisions/0010-free-on-the-thread-that-allocated.md).
- net.c `evict()`: `MIN(spares(...), count)` called spares() twice (a macro) and lost the first list; core/fetch_test.c
  freed its answers.

## 1.5.0 (2026-10-27)

An upload's card shows what it's doing.

### Changed

- **An upload's card shows what's going on:** its state (Processing, Uploading, Waiting for the browser, Finished),
  the files and one bar, then three numbers that stay in their places - what's been sent, the speed and the time
  left - and a list of what's under way, the furthest along on top: **Saved** (with the time), **Uploading**, **Ready**
  (made on the sending device, waiting its turn), **Processing** (being made there) and **Subtitles**. Each episode
  is named as Hemma reads it ("Family Guy · S04E12 · Breaking Out Is Hard to Do"). The old card changed its lines
  every second or two: a copy kept in memory goes up in pieces, and between two pieces it said nothing was being
  sent. With copies still being made, the time left now comes from the pace of the last episodes saved.
- **Processing says how fast it goes:** "9% · 2 MB/s" - how much of the original the sending device takes in each
  second. A DVD episode's percentage can sit still for a minute; the speed shows it's working (and drops to 0 when it
  isn't).

### Fixed

- **A video's subtitles, once sent, stay sent:** a progress report from the browser arriving after an upload's
  "subtitles done" could open that video's entry again, and the upload never finished.

### For developers

- web/conv.js counts what the converter has taken in (`{pm, fed}`, also every 2 s while it reads) and wire.js
  passes it on (`?pm=&fed=`, the heartbeat too); upload.c measures the speed over 4 s or more (`pace_note`).
- web/wire.js reports `?pm=1000` when a copy is made: the card shows it as **Ready** (a later, lower report doesn't take
  that back). upload.c keeps when each file's bytes last came (`UpFile.touched`) and the upload's (`Batch.wrote`).

## 1.4.0 (2026-10-27)

Series and films get categories, the lists can be sorted and filtered, search finds more, and an upload waits out a
dropped network.

### New

- **Categories:** a series or film can be in categories - Comedy, Animated, Kids, Drama, Science fiction,
  Christmas, Halloween and the other starters (in English, Swedish and Spanish), or any of the household's own
  ("Pokémon", "Sunday films"). Tap **Categories** on its page to tick them: members and admins can, children,
  guests and the TV can't. A name typed in any of the three languages finds its starter ("Komedi" is Comedy).
- **Genres from .nfo files:** a series' `tvshow.nfo` and a film's `<its name>.nfo` (or `movie.nfo`) - what Kodi,
  Jellyfin and Sonarr write - fill in its categories by themselves. Untick one you don't want.
- **Categories looked up online, if you want:** a box under **Library settings → Categories from the internet**,
  off until an admin ticks it, and greyed while this Hemma can't reach the internet (it checks when the page is
  opened). Then series are looked up at TVmaze (no key needed) and films at OMDb (with a free key you paste in),
  one every few seconds in the background. Only titles and years are sent. Hemma never contacted the internet
  itself before; this is the only thing it fetches, over plain http.
- **Update categories by an id:** when a title is looked up as the wrong show, paste its TVmaze or IMDb link (a
  film's IMDb link) under **Manage → The whole series**, or in a film's **Categories** - it's looked up by that,
  and kept so.
- **Lists with categories, order and what you've started:** Movies and Series show a chip for each category their
  titles are in, with how many. Series can now be ordered A–Z, newest or **Watched lately** (Movies too), and both
  show **Everything**, **Not started** or **Started**.
- **A row per category on Watch,** the fullest first, with **See all** - and **A category** as a row for the TV
  view. A row picked in the TV's builder is headed by its pick ("Family Guy", "Comedy"), not "A series".

### Changed

- **Search takes every word, in any order:** "show garden" finds Garden Show, and a word can be in a title, its
  year, its categories, an episode's name or its number ("simpsons s02e03", "2x03"). Results come in groups -
  series, movies, episodes, other videos - the best matches first. A series' name alone no longer lists every
  one of its episodes.
- **An upload waits out a dropped network:** a send that gets no answer at all (the Wi-Fi gone) isn't counted as
  a failed try any more - the upload asks again every few seconds, for up to 30 minutes, and carries on where it
  stopped. Ten minutes without Wi-Fi at night stopped an upload of 425 episodes for five hours.

### Fixed

- **Part 2 comes after part 1:** an episode in two files with the same number ("Dark Side" and "Dark Side Pt. 2",
  both S08E20) was listed - and played by **Next episode** - in the order of their file names, part 2 first. Now a
  part 2 follows its part 1 (or the file naming no part), for films in two parts too. And an upload no longer
  skips an episode's part 2 as one the library has.

### For developers

- core/fetch.c: a plain-HTTP GET for threads (`plat_resolve` + the non-blocking connect, de-chunking, a redirect's
  Location), and its parser's tests. Only media/lookup.c uses it.
- modules/media/cats.c (categories: the starters and their other names, table `media_cat`), lookup.c (table
  `media_lookup`, settings `media.lookup` and `media.omdb_key`), library files of type `MF_NFO`; the screens
  module heads a row with its pick's name.

## 1.3.0 (2026-10-24)

Uploads keep the connection busy, DTS sound converts, subtitles follow you through a series, and admins can rename a series.

### New

- **DTS sound converts:** the 5.1 sound of many Blu-ray rips (DTS, ~1.5 Mbit/s) played silently in every
  browser, and such videos went up unconverted. Hemma's converter now decodes DTS and makes AAC of it,
  like Dolby sound - on the server (**Convert**) and in the uploading browser. DTS-HD files convert
  too (from the DTS core they all carry). Checked against real episodes: the same sound as FFmpeg's
  decoder gives, to within rounding.
- **Subtitles follow you through a series:** turn subtitles on - or off - in an episode, and the next
  episode of that series starts the same way however you open it, on any device (the TV's viewer
  too): the same subtitles, else the same language, else none. Setting **Subtitles on by default**
  in Library settings starts every series from that language again.
- **C turns subtitles on and off** in the player, as M does the sound. Back on, it's the ones you
  had, else your language, else the first.
- **Subtitles for what the library already has:** an episode or film the library has (under any
  name) still stays behind - but when the library's video has no subtitles and yours carries some,
  your computer reads just the subtitles out of it and sends those, and they land next to the
  library's video. The same when only the converted copy goes, or the copy is on the server already:
  the original's subtitles go along. The preview says **Only its subtitles**, and the upload's card
  shows each one being read.
- **Subtitle files find their video:** a .srt (or .sup, .idx and .sub) next to a video the library
  has under another name is renamed to sit beside the library's video, instead of staying behind; one
  dropped in on its own finds its episode or film by its name ("Friends S01E01.sv.srt"), keeping its
  language and "forced"/"SDH" tags. One the library has already is skipped ("... has these subtitles
  already").
- **Specials, last and apart:** a series' season 0 - S00 episodes, a "Specials" folder, and now also a video
  lying loose in the series' own folder without a number of its own (a Christmas special, the show's film) - is
  its **Specials**, after the last season. Specials used to come first, so a series could start at one ("Start
  watching S00E43"); now it starts at S01E01, **Next episode** never runs from the last season into the specials
  (or back), Live TV channels air them after the seasons, and "26 seasons" counts only the seasons. A loose video
  is numbered after the specials the series has, its own name its title ("Garden Christmas Special" in the Garden
  folder: "Christmas Special"). Extras folders stay left out, and a ripped disc's bonus clips stay under Extras.
- **Rename a series:** **Manage** on a series page → **Rename** (admins). Hemma reads a series' name from
  its folder, so its folder gets the new name - every folder of it, when its seasons sit in more than
  one. It keeps everything that points at it: TV channels, screens, everyone's progress and subtitle
  pick, "Not for children" marks. Before anything moves Hemma checks how it will read the new name, and
  says so when an episode's own file name would keep the old one (**Fix number** on it first), when the
  folder holds other videos too, or when another series has that name. **Manage** now opens with the whole
  series (Rename, Remove the series), then the season tabs, and a season's **Remove** sits above its episodes -
  no scrolling past a season of 22 episodes to get to them.
- **Keep converted videos in memory until they're sent** - a big checkbox on the upload page: the
  copies your computer makes wait in its memory (RAM) instead of on its disk, so nothing piles up on
  the disk and it only reads the originals - up to 8 GB of them, the rest on the disk. Off by default (the old
  way, better for a phone or a computer with little memory); remembered for you.

### Changed

- **A whole show's release names its series right:** a folder like "The.Simpsons.S01-S31.1080p..." or
  "Seinfeld Seasons 1-9" made a series called "The Simpsons S01-S31"; a range of seasons is no part
  of a show's name now, so it's "The Simpsons" - already uploaded ones too, without moving anything.
- **Uploads don't stand still while something could go:** converted copies used to go in the list's
  order, so the connection waited whenever the next one in line was still being made - even with
  others finished. Now whatever is ready goes first: finished copies, then the files that go as they
  are, and it only waits when nothing at all is ready.
- **A conversion that can't read its original for a moment is tried again** instead of sending the original:
  with many copies held in memory the browser ran short and 13 episodes (Simpsons, South Park) went up
  unconverted ("readAsArrayBuffer ... could not be read") though the files were fine. The read tries once more
  in a small piece, then the episode goes back in line (twice at most); and copies in memory stop at 8 GB.
- **The converter reads originals in bigger steps:** reading on through a file it asks for twice as
  much each time, up to 32 MB (8 MB on a phone), instead of 1 MB at a time - so several conversions
  on one hard disk take turns in long reads instead of jumping between files every megabyte.

### For developers

- `PUT /media/upload/<batch>/<i>?at=A&end=E` takes a file in pieces (answered `{"ok":true,"at":E}`);
  a plan's todo has `{"i","f","subs":1}` entries (read only the subtitles: av.wasm's `conv_subs_only`,
  `?pm=1000` when done); the upload loop in `web/wire.js` sends whatever is ready.
- The browser tests now convert in Chrome (an MKV from the converter's fuzz seeds): copies with their
  subtitles, a copy kept in memory going in pieces, subtitles only, copies and plain files in one
  upload, DTS sound. CI's browser job builds av.wasm for them (zig).
- `modules/av/dts.c`: the DTS Coherent Acoustics core decoder (ETSI TS 102 114). Its tables come from
  the specification (`dts_tables.h`, made by a script and checked); the two vector tables every
  edition leaves out come from FFmpeg (`third_party/ffmpeg/`, LGPL 2.1 or later - the downloads carry
  `LICENSE-LGPL-2.1.txt`). A test frame writer (`dts_testenc.h`), a fuzz target (`dts`, nightly too),
  a converter seed (`h264-dts.mkv`) and a real-file check (`HEMMA_TEST_DTS`).
- The README's pictures are new (the same made-up household, on 1.3), with two more: adding videos (the
  upload's preview) and managing a series.
- Specials: library.c `season_order()` sorts season 0 last (episodes, extras), `loose_specials()` makes a
  movie/other video right in a series' show folder (`media_names_show`) an unnumbered season-0 episode before
  `season_pass` numbers it; `MediaSeries.specials` + `media_seasons()`; `media_neighbour` and `media_next_up`
  keep the specials apart. The Specials tab said "Specials 0".
- `media.rename_series` (id, title, year) renames a series' show folders (manage.c) after parsing every
  video's new path as the library will; table `media_series_name` keeps a renamed series' id under its
  new title (`media_series_keep`; the scan reads a copy of it), so nothing holding a series id breaks.
  `upload_claims_under(dir)`: an upload writing into a folder. names.c: a season range ("S01-S31",
  "Seasons 1-7") is a tag.
- The live action `media.sub` keeps a viewer's subtitles pick per series (prefs `media.sub.<series>`,
  generation `media.sub.gen`); the subtitle menu marks what C turns on (`data-subpref`).

## 1.2.0 (2026-10-23)

Every video that has subtitles shows them.

### New

- **Subtitles from every MKV, even ones Hemma can't convert:** a video whose picture or sound the
  converter doesn't handle yet (AV1, DTS, Vorbis) used to lose its subtitles along with it. They're
  taken out now, whatever happens to the video.
- **Subtitles already inside your library come out by themselves:** Hemma reads the MKVs it already
  has, once, in the background - only while nobody is watching - and puts their subtitles beside
  them, so nothing has to be uploaded again. **Watch → Library settings** shows how far it's got,
  and has a switch to turn it off.
- **DVD and Blu-ray subtitles** - the kind stored as pictures, not text (VobSub on DVD rips, PGS on
  Blu-ray rips) - now show in Hemma's player, drawn over the picture where the disc puts them. They're
  kept as standard .idx/.sub and .sup files next to the video, so VLC and other players use them too.
- **WebVTT subtitle tracks** are taken as well, and a file with many languages keeps them all (up to
  32 - one Simpsons episode had 13).

### Changed

- **Two subtitles in one language are both offered:** "English" and "English (for the hard of
  hearing)", or "English (foreign speech only)", instead of two choices both called "English" of
  which only the first worked. The menu lists them by language, and your language comes on first in
  its plain version.
- The subtitle menu scrolls when it's long, and its tick no longer covers the first letter on phones.

### Fixed

- **New episodes of a show you already had could land in the wrong folder** - even at the top of
  the library - when the show's episodes were spread over several folders: Hemma went by wherever
  the first one it knew of happened to be. It now uses the folder named after the show (the one most
  of its episodes are in), and a new folder of the show's own when none is, never the top level.
- **Uploads bring every subtitle:** the copy your computer makes while uploading sends the video's
  DVD and Blu-ray subtitles along too, and .sup, .idx and .sub subtitle files dropped in with videos
  are taken.

## 1.1.2 (2026-10-23)

Dolby sound in TV rips converts too.

### Fixed

- **Videos with Dolby sound at 44.1 kHz** (common in rips of TV broadcasts) were sent or kept as
  they were - "Can't convert Dolby sound that isn't 48 kHz yet" - and played silently in Chrome and
  Firefox. The converter now makes their AAC sound at the same 44.1 kHz (or 32 kHz), which every
  browser plays; on the server and in the uploading browser alike. Videos already in the library:
  **Watch → Library settings → Convert**, or upload them again.

## 1.1.1 (2026-10-22)

A fix the nightly fuzzing found.

### Fixed

- **An interlaced DVD video that begins on a half-finished frame** (a rip cut in the middle of the
  disc's stream, where the frame's second half points back to a frame that isn't in the file) made
  the converter read the very picture it was writing: that frame came out black or garbled. The
  frame's first half now stands in for the missing one. The nightly fuzzing of the MPEG-2 decoder
  found it on its first night; a test now holds it.

## 1.1.0 (2026-10-21)

Watch becomes a library: easy to put videos into, to take them home from, and to look after.

### New

- **Download a video** to watch it away from home: **Download (1.2 GB)** on a video's page. You
  get the version that plays everywhere (the converted copy when there is one), named the way
  you'd name it yourself - "Clip (2020).mp4", "Show S01E03 - Title.mp4".
- **A season or a whole series as one file:** **Download season 2 (8.2 GB)** and **Download all**
  on a series' page give one .zip with a folder per season and each episode's subtitles beside it.
- **Downloads give way to watching:** while someone in the home is watching, downloads slow down
  so the film doesn't stutter, and speed up again when nobody is. Downloads are for grown-ups:
  members and admins, not children, guests or a TV.
- **Manage a series** (admins): **Manage** on a series' page lists every episode with its files
  and their size. Remove an episode, a season or the whole series - the files, and the folders
  they leave empty - after a dialog that says what goes and how much room it frees. Everyone's
  progress in those videos goes with them.
- **Fix a name** (admins): **Fix title** on a film's page sets its title and year, and **Fix
  number** beside an episode under **Manage** puts it under the right season and number. Hemma renames the files on
  the disk - the converted copy and the subtitles too - checks first that it will read the new
  name the way you meant, never writes over a file, and everyone's progress follows.
- **What takes room** under **Watch → Library settings**: the ten biggest series and films.

### Changed

- **Adding videos is easy to find and to understand:** **Add videos** sits at the top of Watch
  (admins), and a series' page has **Add episodes**. Drop videos or a whole folder on the page (or
  choose them), and before anything is sent Hemma shows where each file will go, what it converts
  first, and what it skips and why. Start sends it all.
- **Hemma sorts what you add:** an episode goes into its series' folder and season folder (the
  ones the library already has, or new ones), a film into Movies under "Title (Year)", and
  subtitles, posters and copies go along with their video. A series' name can be corrected right
  in the preview. *Keep the folders' own layout* under **More options** sends things as they are.
  File names never change.
- The progress card names the original files, says to keep the tab open, and offers **See what's
  new** when it's done.

### Fixed

- **Upload anyway** showed up when no other upload was running.
- In **What plays where** (a video's page), the explanation and its badge sat on separate rows.

## 1.0.0 (2026-10-21)

Hemma 1.0: everything planned for a first full version is in.

A household's own page on its own network - bookings, chores that take turns, the shopping list
and calendar, notes with photos, who's home, a little cinema with "90s TV" channels, the TV view
and the wall tablet - in English, Swedish and Spanish, for grown-ups, children and guests. It sets
itself up from a ready-made Raspberry Pi image, takes a USB movie disk from the browser, backs
itself up every night, updates itself from signed releases, and nothing leaves the home unasked.
Every issue from the outside reviews is fixed, and the code is tested on every change - the pages
in a real browser too - with its video code fuzzed every night.

Nothing changes for a household already running 0.25: this version is the same program, with the
milestone's number and the documents below.

### New

- **For people who'd like to help:** [ARCHITECTURE.md](https://github.com/kloparn/Hemma/blob/main/ARCHITECTURE.md) (how Hemma fits together),
  [CONTRIBUTING.md](https://github.com/kloparn/Hemma/blob/main/CONTRIBUTING.md) (reporting a problem, sending a change), a
  [code of conduct](https://github.com/kloparn/Hemma/blob/main/CODE_OF_CONDUCT.md), forms for bug reports and ideas, and a checklist for pull
  requests.
- **Why Hemma is built the way it is**, one short record per big choice, in
  [docs/decisions](https://github.com/kloparn/Hemma/blob/main/docs/decisions/README.md): C everywhere, SQLite, its own video codecs, plain
  http at home, nothing leaving the home, video formats growing with their fuzzing, reviews and
  releases, three languages.
- **A video format can't arrive untested any more:** the formats the converter takes are one list,
  and the tests fail until each has a sample the nightly fuzzing starts from. MPEG-1 video and SSA
  subtitles - taken all along - got theirs.

### Changed

- Changes to Hemma's core get a written review before they're merged; releases still come out as
  soon as a change is merged, after it has run on a real Raspberry Pi.
- The working notes for AI agents (CLAUDE.md) lost their day-by-day diary: what each version did is
  here, in the changelog.

## 0.25.1 (2026-10-21)

The player and the upload page are tested in a real browser now, and the video code is fuzzed every
night.

### Fixed

- **Live TV and "continue watching" without JavaScript:** a channel started its programme from the
  beginning instead of where it is now, and a video didn't resume, in a browser that runs no
  JavaScript (or before Hemma's script arrived). The page now puts the starting point in the
  video's address, so the browser starts there by itself.
- A video no longer offers to resume in its last 5 seconds (it would end at once) - the server keeps
  that rule now, not only the player.

### For developers

- **Browser tests** (`tests/browser`, CI only): Hemma's pages in Google Chrome against a real Hemma
  with real (tiny) videos made by its own encoders - resuming, progress, the next episode, Live TV's
  rules with and without JavaScript, an upload, the sign-in languages - and eslint over `web/*.js`.
- **Nightly fuzzing** (`.github/workflows/fuzz.yml`): about three hours every night over the whole
  converter and, much faster, the MKV reader, the Dolby decoder and the MPEG-2 decoder on their own,
  each night going on from what the last one found.
- Local CI runs the suite in four processes, as GitHub does, and fuzzes any of the four targets
  (`./build.ps1 ci fuzz 300 ac3`).

## 0.25.0 (2026-10-21)

Hemma speaks English, Swedish and Spanish.

### New

- **Three languages:** every page, button, message, toast and check in Hemma is in English,
  Swedish (svenska) or Spanish (español). It's all built into the program - no internet, no
  translation service.
- **The browser's language by itself:** Hemma speaks what your phone or computer is set to, and
  English when that's none of the three.
- **Or your own choice:** **Household → Your account → Language** (Automatic, English, Svenska,
  Español). It follows you to every device you sign in on; children and guests choose too. An admin
  picks the language of a TV or wall tablet in its dialog under **Household**.
- **The sign-in pages** have *English · Svenska · Español* at the bottom, for a browser that asks for
  something else.
- **Quick text understands Spanish:** *"coche mañana de 14 a 17"*, *"sauna esta noche a las 19"*,
  *"aspirar todos los martes"*, *"cena el 5 de noviembre a las 20"* - beside English and Swedish.
- **A starter answers to its name in every language:** the "Car" books as *bil* or *coche* too.
- **Dates, days and sizes** follow the language: "mån 5 okt", "lun 5 oct", "1,3 TB ledigt".
- **What others did** (the Latest feed, toasts, booking news) reaches each person in their own
  language, and the calendar on your phone comes in yours.

### Changed

- On phones, a long button label wraps instead of pushing the page sideways.
- A few English texts were made whole sentences or proper plurals on the way ("of 1 file", not
  "of 1 files"); the card link "All" reads "See all".
- The server's log, the command line and the guides stay in English.

## 0.24.0 (2026-10-20)

Dolby Digital Plus sound plays everywhere, and a video's own subtitles come along.

### Fixed

- **Videos with Dolby Digital Plus sound ("DDP5.1", E-AC-3) played silently** in Chrome and
  Firefox, and an upload sent them unconverted: the converter only knew Dolby Digital (AC-3).
  It now decodes Dolby Digital Plus too - in Hemma's own C, like the rest of the converter, on
  the server and in the uploading browser - and makes the usual copy with AAC sound, which every
  browser plays (the picture is copied as it is: quick). For videos already in the library, the
  video's page says why it's silent and offers **Fix the sound**; **Watch → Library settings**
  converts every such video at once.

### New

- **Subtitles inside an MKV come along:** when Hemma converts a video, on the server or while
  uploading, its text subtitles (SRT, ASS/SSA) are saved as `.srt` files next to it - named by
  language ("Movie.en.srt", "Movie.sv.forced.srt") - and the player offers them. Never over a
  file that's there. (Picture subtitles - PGS, VobSub - can't be turned into text yet.)
- **The upload says out loud what went up unconverted**, and why ("Its sound is DTS, which the
  converter can't change yet"), instead of only in the folded list - such a video may play
  without sound, or not at all, in some browsers. The converter's reasons are in plain words
  now, not codec ids.
- The video's page tells Dolby sound apart: "Dolby sound: Safari/Edge only - silent in Chrome
  and Firefox" (videos already in the library get the new words too).

### For developers

- modules/av/ac3.c decodes E-AC-3 (ETSI TS 102 366 Annex E): its header and audio frame, 1/2/3/6
  blocks a frame, spectral extension, the adaptive hybrid transform (vector and gain-adaptive
  quantisation; ac3_aht.h holds the spec's vector tables - FFmpeg's hebap-4 table lacks the
  spec's first row), mixing metadata. Only independent substream 0 is decoded (AC3_SKIP for the
  rest); enhanced coupling and half rates are AC3_ERR_UNSUPPORTED. Checked: real DDP5.1 episodes
  parse bit-exactly and match FFmpeg but for dither; Dolby-made test clips with coupling,
  spectral extension and AHT match FFmpeg but for noise; the test encoder (ac3_test.c) writes
  E-AC-3 with every quantiser and the decoder rebuilds exactly what it sent.
- av_convert: A_EAC3 sound, frames of any length; `want_subs` hands back text subtitle tracks as
  SRT (AvConvJob.subs, av_convert_free); errors in words (codec_words). convert_save_sub /
  media_sub_sidecar name and save them; the upload API's `?sub=1` takes the browser's
  (web/conv.js posts them, wire.js sends them after the copy).
- media_probe_judge(): cached probes get today's verdict at load. tools/ac3dump.c reads E-AC-3
  and writes raw floats (`f32`) for comparisons; its raw-stream reader no longer re-reads 8 MB a
  frame.

## 0.23.0 (2026-10-20)

A ready-made Raspberry Pi image: write it, plug the Pi in, open http://hemma.local (#71).

### New

- **`hemma-<version>-pi.img.xz`** with every release: Raspberry Pi OS Lite (64-bit: Pi 3, 4, 5,
  Zero 2) with Hemma ready to go. Write it to a memory card or USB stick with Raspberry Pi Imager
  (**Use custom**), put it in the Pi, plug it in, and open `http://hemma.local` a few minutes
  later. No terminal, no SSH, no installer to run.
- **Made on your Pi, never in the image:** the password secret, the one-time setup code and the
  SSH host keys are created at the first start; there are no users or passwords in it, and SSH
  stays off unless you turn it on in Imager. Imager's settings (Wi-Fi, user, name, time zone)
  still apply - the machine is named `hemma` only if you didn't choose a name.
- **Security updates by themselves:** the image brings `unattended-upgrades` (installed at the
  first start, no internet needed for that), and Hemma updates from System → Updates.
- **Only the newest release has an image.** When a new release comes out, the image goes from
  the older ones (their program downloads stay): nobody should start a new Pi from an old
  Raspberry Pi OS and an old Hemma.

### For developers

- tools/image/build.sh (no root: debugfs writes into the image's ext4 partition) + debs.awk (the
  .debs the image lacks, from Debian's index verified with the keyring inside the image) +
  firstboot.sh / hemma-firstboot.service (runs the bundled install-pi.sh at the first start).
  release.yml builds it with every release (bundle.sh with HEMMA_IMAGE=1) and the release's
  SHA256SUMS covers it; after publishing, it deletes the `.img.xz` from every older release
  (`gh release delete-asset`) - only when the new one has its image.

## 0.22.0 (2026-10-20)

The movie disk from the browser: plug it in, press a button (#74).

### New

- **"New disk found".** Plug a USB disk into the Pi: within seconds **Watch → Library
  settings** shows it under **Disks** - its name, file system and size - and the System page
  says so too. **Use it for movies** does the rest: the Pi mounts it at `/mnt/<its name>` now
  and at every start (`nofail`: a missing disk never stops the Pi starting), Hemma may save
  uploads and converted copies there, and it becomes a library folder. Hemma restarts once to
  reach it. Nothing on the disk changes; ext4, exFAT, NTFS and FAT disks work as they are.
- **Format for Hemma** - only for a disk with nothing on it at all, and only after typing
  ERASE: one ext4 file system named `movies`, then used as above. A disk with any file system
  on it is never formatted from Hemma.
- **Missing disk.** Unplugged, the System page says "The movie disk … is missing" instead of
  showing an empty library; plugged back in, Hemma has it mounted again by itself. **Forget**
  stops the Pi mounting a disk you no longer use (its files stay).
- **`sudo hemma-disks`** does the same from a terminal: list, `use`, `format`, `forget`.
- **Needs an installer run** of this version (the update from System → Updates or `sudo
  hemma-upgrade` is one): it brings the disk helper.

### For developers

- modules/media/drives.c: unprivileged detection (`/sys/block`, udev's `/run/udev/data`,
  `/proc/self/mountinfo` - `media_drives_scan`, portable file reading, tested on a made-up
  machine); the Disks card, the format dialog (`?format=<disk>`), the first-run offer, checks;
  actions `media.drive_use/_format/_forget/_seen`; `media_root_add/_drop`.
- deploy/hemma-disks (sh, root) + hemma-disks.service/.path: requests `use <UUID>`, `format
  <disk> <bytes>`, `forget <UUID>` + a nonce in `/var/lib/hemma/disks/request`; answers in
  `/var/lib/hemma-disks` (result, disks). Refuses the system's disk, non-USB disks, anything
  mounted or in `/etc/fstab` by hand, and formatting anything with a file system. Writes
  `/etc/fstab` (copied first, the new line checked with `findmnt --verify`, put back if the
  mount fails) and `hemma.service.d/disks.conf` (never the installer's `media.conf`); mounts
  through `systemctl start <unit>.mount`, so the mount is the system's, not the service's.

## 0.21.1 (2026-10-20)

The first release with signed downloads - and so the first that updates itself (#73).

0.21.0 was never published: its release stopped, as it should, because the project's signing
key wasn't in place yet. This version carries the key, and everything 0.21.0 brought:

- **`sudo hemma-upgrade`** on a Pi or any Linux installed with `install-pi.sh`: the newest
  release, checked against the project's signature, with a way back if the new one doesn't start.
- **System → Updates**: Check now (or once a day, if you turn it on), Install, and Install from
  a file for a Pi without internet.
- **Needs one installer run** from this download (`sudo sh install-pi.sh ./hemma-pi64`): it
  brings `hemma-upgrade`. From then on, updates come from Hemma. More under 0.21.0 below.

### For developers

- The project's release key is in `RELEASE_KEYS` (core/release.c); CI signs with the matching
  GitHub secret `HEMMA_SIGNING_KEY`.

## 0.21.0 (2026-10-20)

Updates with one command or one tap - checked against the project's signature, with a way back
(#73).

### New

- **`sudo hemma-upgrade`** on a Pi (or any Linux installed with `install-pi.sh`) updates Hemma
  to the newest release: `--check` only looks, `--dry-run` downloads and checks without
  installing, `--file hemma-pi64.tar.gz` installs a download you brought on a USB stick.
- **System → Updates.** The version you run; **Check now** (or **Check once a day** - off until
  you turn it on: then github.com is asked which version is newest, nothing else); **Install**
  when a newer one is out, with a link to what's new. No internet on the Pi? **Install from a
  file**: choose the download on any computer. The System page's checks say when a new version
  is out, when an update went in, and when one didn't.
- **Only signed releases.** Every release is signed now (`SHA256SUMS.sig`, Ed25519). The key's
  public half is built into Hemma, and the Hemma you have checks a download before anything of
  it is installed: one that was changed, or isn't from the project, is refused and nothing
  changes.
- **A way back by itself.** An update keeps the program it replaces and a copy of the database;
  if the new Hemma doesn't answer within a minute, both are put back and the old one starts
  again. The Updates tab says so - nothing is lost.
- **The operating system's updates** show there too: whether Debian installs its security
  updates by itself (`unattended-upgrades`), and when it last looked.
- **Needs one installer run** (`sudo sh install-pi.sh ./hemma-pi64` from this download): it
  brings `hemma-upgrade` and its service. From then on, updates come from Hemma.

### For developers

- `core/ed25519.c` (Ed25519 after TweetNaCl, its constants worked out at the first use, RFC 8032
  vectors + Node's as tests), SHA-512 in `core/codec.c`, `core/release.c`: `hemma
  --gen-signing-key FILE`, `--sign FILE` (key in `$HEMMA_SIGNING_KEY`; refuses a key that isn't
  built in), `--verify-release DIR [--partial]`; the public keys in `RELEASE_KEYS`.
- release.yml signs every SHA256SUMS with the GitHub secret `HEMMA_SIGNING_KEY` (bundle.sh's
  `HEMMA_SIGNER`) and refuses to publish without it; each download holds a `VERSION` file.
- deploy/hemma-upgrade (sh, root) + hemma-update.service/.path: Hemma writes "check" / "install
  X.Y.Z" / "install-file" + a nonce into `/var/lib/hemma/update/request`; the helper answers in
  `/var/lib/hemma-update` (latest, result), reads Hemma's folder only as Hemma's user, unpacks
  nothing it hasn't looked over, runs the download's own installer (`HEMMA_INSTALL_WAIT=60`).
- modules/system/update.c: the tab, the actions `system.update_check/_auto/_install/_seen`, the
  upload (`form[data-upload="/system/update"]`: one PUT, no resuming); `plat_bundle()`.

## 0.20.0 (2026-10-20)

Easier setup: no paths typed from memory, and the setup code without a terminal (#27, #72).

### New

- **Your media folders, one tap.** The installer now notes the folders you give it
  (`sudo sh install-pi.sh ./hemma-pi64 /mnt/media`) in the settings file as `HEMMA_MEDIA`. Until
  they're in the library, Watch offers them as buttons - **Use /mnt/media** - and Library settings
  as **+** buttons under the folder box. While the library has no folders yet, the disks Hemma can
  see are offered too, with their size: under `/mnt` and `/media` on Linux, `/Volumes` on a Mac,
  the other drives on Windows. Typing a folder still works.
- **The setup code on the memory card.** On a Raspberry Pi, the welcome page's code is also in
  `HEMMA-SETUP.txt` on the card: shut the Pi down, put the card in any computer and open the file.
  A screen plugged into the Pi shows it on the login screen. As soon as the admin exists, both say
  the code is used up. The welcome page says where to look. (A small helper, `hemma-setup`, writes
  them - root's places; it takes nothing from Hemma but "the code" or "done".) **Needs an installer
  run** (`sudo sh install-pi.sh ./hemma-pi64`): copying just the program leaves the helper out.

### For developers

- `HEMMA_MEDIA` (";" between folders); `plat_mounts()` / `plat_parse_mounts()` (core/plat);
  media's `suggestions()` + action `media.roots_add`.
- `hemma --setup-note [--boot DIR] [--issue FILE]` (auth_setup_note_cli); Hemma keeps
  `<data>/hemma.setup` ("open XXXX-XXXX" / "done", auth_setup_state_write at start and after the
  welcome page); deploy/hemma-setup.service (root oneshot, at boot) + hemma-setup.path
  (PathModified on that file); both in the Pi/Linux downloads.

## 0.19.0 (2026-10-19)

Uploads that convert on your computer no longer fill its disk.

### Fixes

- **A long upload filled the sending computer's disk, then stopped with "The connection keeps
  dropping".** Every copy the browser made stayed with it after it was sent - the browser only lets
  go of such things when the page's memory is next tidied, which a page this small hardly ever
  needs - so after a few dozen 1080p episodes it held 28 GB of them on its own disk (in its profile,
  on the system drive). When that was full the next copy broke, and the page read the failed send
  as a dropped connection, again and again. Now each copy stays inside the converter that made it,
  is sent from there, and goes the moment the server has it: checked with the same four episodes,
  the browser held 700 MB after the old way's upload had finished, and was back where it started
  with the new one. Should the browser ever lose a copy anyway, the upload stops and says so ("is
  its disk full?") instead of retrying forever.

### New

- **Room on this device for copies waiting to be sent**, a slider on the upload form (2-32 GB, 8 to
  start with; remembered per person). Copies are made only so far ahead of the one being sent:
  more room lets more slow conversions - DVD rips take minutes each - run side by side (still at
  most half the computer's cores). It used to be up to nine copies, however big.

### For developers

- web/conv.js keeps its finished copy (`{size}` out) and sends it itself on `{put, at}` (answers
  `{status, body}`, `{lost}`); wire.js's converter holds such workers in `ready` and ends them
  (`drop`) once sent or skipped; `put(url, src, ...)` sends a File or through `src.send`. Jobs start
  while the originals of those running and waiting add up to the form's `room` at most (one always
  may). New generic hook `input[data-show="id"]`: #id shows the field's value, also after a morph.

## 0.18.0 (2026-10-19)

People and privacy: children and guests (#44), someone moving out (#45), and what everyone else sees
of you (#42).

### New

- **Children.** A new kind of sign-in, *Child* (with or without a sign-in of their own). A child sees
  their own to-dos, adds and ticks off their own, uses the shopping list and the board (changing
  only their own notes), looks at the calendar, and books only the things open to children - for
  themselves, cancelling or moving only their own bookings. Anything else says *Ask a grown-up to
  do that*. No Network page.
- **What children may book**: each thing has **Children may book it** and **Guests may book it**
  (an admin's). A new TV room, sauna and office start open to children; a guest room, laundry and
  sauna to guests; a car to neither. **Things you already have start open to neither** - tick them.
- **Not for children.** An admin marks a folder under **Watch → Folders** (Library settings lists
  them, and opens one again). Its videos stay out of a child's Watch: lists, search, Continue
  watching, the watch page and the video's address itself. A series with an episode in such a
  folder goes whole, and so does a Live TV channel that would air something from one. The same
  holds on a TV while a child is picked under *Who's watching?*.
- **Guests.** *Guest* sign-ins have a **last day**: after it their devices are signed out and
  signing in says *Your sign-in has ended* and who to ask for more days. Until then a guest books
  what's open to guests, uses the shopping list and the board, and watches; they don't see who's
  home, the household's news, calendar, to-dos, screens or Network page, and under Household only
  their own account. No recovery codes for guests (an admin sets a new password).
- **Someone moving out.** **Remove** now opens a dialog that says what will happen before it does,
  two ways: **they moved out - keep their history** (bookings that happened, notes, Latest and what
  they watched stay under their name, "Eva (moved out)"; their bookings to come are cancelled,
  repeating ones stop, open to-dos go to anyone or to the next in line, devices are nobody's, the
  sign-in goes), or **erase everything about them** (the rest goes too; what they added for
  everyone stays, without their name). People who moved out are listed under **Moved out**, with
  **Back in the household** and **Erase**.
- **Privacy**, under Household → Your account: how the wall tablet shows you (with home or away,
  just your name, or not at all), whether others see that you have Hemma open and where, whether
  the TV's *Who's watching?* lists you, and whether your phone and computer may tell Hemma you're
  home.
- **Your devices** on the Network page: the ones an admin marked as yours - rename one, or say it
  isn't yours.
- The demo household's Maja and Leo are children. The README shows a child's phone.

### Changed

- **The TV's *Who's watching?*** lists whoever chose to be on it: members and children until they
  untick it, admins and guests once they tick it (the box is under Screens and under Privacy).
- **Latest** on Home leaves out what happened in sections you don't have (a child doesn't see the
  Network page's news).
- The JSON API is for members and admins only (children and guests: 403, like display accounts).

### Fixes

- **A thing open until midnight lost its last hours when its dialog was saved.** The dialog showed
  *Until 22:00* for one open until 24:00 (the sauna, say), and saving it - to tick *Children may
  book it*, for instance - made it close at 22:00. Midnight now shows as 00:00 and stays midnight.
- Moving a booking without saying who it's for kept it theirs (it used to become the mover's).

### For developers

- Roles `ROLE_CHILD` (3) and `ROLE_GUEST` (4); `Person.until` (a sign-in's end) and `Person.left` (moved
  out: the row stays for names, out of `person_count`/`person_at`/`person_real`/`person_find`);
  `person_signin_over()`, `person_label()` ("Eva (moved out)"), `is_child()`, `is_guest()`.
  `LOGIN_ENDED` from `auth_login` (only after the right password), the sign-in page's `e=5`.
- `Action.may` (`ACT_CHILD` | `ACT_GUEST`): actions children/guests may run, refused in the core
  otherwise like a display account's. `app_action_open(name, role)` replaces
  `app_action_display`; `ui_role(role)` replaces `ui_view_only` (forms and dialogs a role can't
  use are cut). `MOD_NO_CHILD` / `MOD_NO_GUEST` module flags (net: both; screens: guests).
- `Module.forget(Forget *)` and `person_forget()`: count and say first (`apply` false, `forget_note`),
  then hand on or drop (book, plan, board, media, net; the core: sessions, codes, prefs, TV picks,
  erased Latest lines, the row).
- Privacy prefs and `privacy_wall/_doing/_on_tv/_home()` in the core: `presence_screens/_page` say
  nothing of someone who opted out, `presence_set_home` ignores devices of someone who did.
  `PREF_ON_TV` moved to app.h.
- media/kids.c: table `media_no_kids` (library folder + folder below it), `media_lib_for(c)` (a child's
  copy of the index lists, remade when `media_lib_gen()` or the marks change), `media_kid()`,
  `media_kids_ok()`, `media_kids_series_ok()`; `media_recent()` takes the Ctx. Table
  `resource` gained `kids`, `guests`.

## 0.17.0 (2026-10-19)

Photos on notes - the last part of #47.

### New

- **A photo on a note.** The board's note box and a note's dialog have a **Photo** field: the school
  letter, the parking permit, a drawing for the fridge. The phone or computer shrinks the photo
  first (1600 pixels on its longest side, a few hundred KB), so it's quick to send and light on the
  Pi's disk, and leaves the rest of the photo's details (like where it was taken) behind. A photo
  alone will do as a note. It shows on the board, on the home card and on the wall; on the board it
  opens full size. A note's dialog can take the photo away or put another in; photos no note has
  any more are cleaned up (a deleted note's Undo still brings its photo back).

### Fixes

- **A long form field over the connection kept only its first 4 KB.** Nothing in Hemma sent one
  that long until photos, but it was cut without a word; it now arrives whole (the connection's own
  1 MB per message is the limit), and so does the JSON API's.

### For developers

- `input[type=file][data-shrink="N"]` (wire.js): the form sends the picked picture shrunk to N px, as a
  JPEG data: URL under 600 KB (quality, then size, step down until it fits), and refuses with a
  toast while the socket is down (a plain POST can't carry it). `base64_decode` in core/codec.
- Board photos are `<data>/board/<16 hex>.jpg` (checked to be a JPEG, its size read from the frame
  header so pages give width and height), served at `/board/photo/<name>` to the signed-in, cached
  for good; swept at the start and hourly once nothing has them for an hour.

## 0.16.0 (2026-10-19)

Chores that take turns, and bookings and events that repeat (#47, the first two of its three).

### New

- **Chores that take turns.** Name more than one person on a chore that repeats -
  *"vacuum every week @anna,@erik"* - and each time it's ticked off, the next one in line gets it,
  who hears so ("Your turn next: Vacuum · Fri"). The list says whose turn is next ("next: Erik"),
  and a turn can be swapped in the chore's dialog ("Swap: Erik does this one, Anna the next"). The
  dialog's **Taking turns** field sets the line by name; someone who moved out is skipped.
- **Repeating bookings.** *"laundry every tuesday 18-21"*, or **Repeat** in the booking dialog
  (every day, week, 2 weeks or month, until a day if you like). The next eight weeks are booked
  at once and later ones as the weeks go, so they show and block like any booking. One already
  taken is left out, and whoever it's for is told. A booking's dialog offers **Cancel this one**
  or **Stop repeating** (this one and every later one).
- **Repeating events.** *"football practice every wednesday 17:30-19"*, or **Repeat** in the
  event dialog: made a year ahead, so the wall, the calendar and your phone's calendar show them.
  One changes or goes on its own; **Delete this and later ones** stops the rest. Every month on
  the 31st falls on the last day of the shorter months.
- The demo household (`hemma --demo`) takes turns vacuuming, and has a football practice and a
  sauna that repeat.

### For developers

- A repeating booking or event is a series (`booking_series`, `plan_event_series`) that makes real
  rows ahead (`book_series_fill`, `plan_series_fill`: at the start, after creating one, and hourly
  from the tick); occurrence k is counted from the first, so a month on the 31st never drifts. A
  series' rows carry its id (`Booking.series`, `Event.series`). Taking turns lives on the chore:
  `Task.turns` (ids in order), `.turn` (whose place this time is) and `.swap` (who gave this one away).
- The time zone (#39) knows series: their first times move with the days or the typed times, and a
  row a series made at the start after a change counts as typed when its series was.

## 0.15.0 (2026-10-19)

Your calendar on your phone, and a change of time zone that no longer moves things.

### New

- **Your calendar on your phone** (#41). Under **Household → Your calendar on your phone**,
  everyone who signs in can make a link that their phone's own calendar subscribes to: their
  bookings, their to-dos with a day and the ones for anyone, and the household's events and
  theirs, from a month back to a year ahead. The phone keeps a copy for when it's out, and its
  reminders work as usual; it brings it up to date on the home Wi-Fi. An iPhone subscribes with
  one tap (or by scanning the code on a computer's screen), Android through the free ICSx⁵, a
  computer's calendar by the address. A tick adds everyone's bookings. **Make a new link** stops
  the old one at once, **Turn it off** stops it altogether. A to-do still open after its day
  shows on today, saying when it was due.
- **A new time zone keeps days on their days** (#39). A Pi left on UTC for a week and then set
  to Stockholm used to show a one-day party on two days, spill a guest-room booking into the
  next day and put a 14:00 dentist at 16:00. Now, at the next start, things that last whole
  days (all-day events, chores' days, whole-day bookings, a note's last day) keep their days by
  themselves. The times typed before are listed on the System page as they'd be if moved back
  ("Dentist · Tue 13 Oct 16:30 → 14:30"): **Move them back to the times typed** if the old zone
  was wrong, **Got it** if Hemma really moved.

### For developers

- **Module.rezone** (core/zone.c): at a start in another zone the core asks every module to move
  the days it keeps as local midnights (`rezone_day`, `rezone_span`), and, when an admin asks,
  the times typed before (`rezone_time`, previewed with `rezone_note`). The zone's detection moved
  from the System module to the core's start, before the modules start. plan, book and board
  take part.
- **The calendar feed** (core/feed.c): `/cal/<id>-<key>.ics`, the key HMAC(server secret,
  "cal:<id>:<n>") - nothing secret stored; pref `cal.feed` counts the links made (negative =
  off). Built on the shared agenda: `Agenda.todos` asks plan for to-dos as well. `Ctx.host` is the
  address the visitor opened Hemma by.
- Tests can run in another time zone (`plat_set_tz("UTC0")`, `"XXX-2"`) and open pages by an
  address (`app_test_ctx_host`); `days_of_date` / `date_of_days` in base.

## 0.14.0 (2026-10-19)

Downloads, and a demo to try Hemma before setting it up.

### New

- **Ready-made downloads** for a Raspberry Pi (64- and 32-bit), Linux and a Mac (Apple silicon
  and Intel), on the [releases page](https://github.com/kloparn/Hemma/releases). A Pi or Linux
  download holds the program, the installer and the service file, so installing on a Pi is now
  download, unpack, `sudo sh install-pi.sh ./hemma-pi64` - and updating is the same. Every
  download comes with checksums (`SHA256SUMS`) and has the in-browser video converter. No Windows
  download yet: Windows Defender's machine learning calls `hemma.exe` a trojan (a false
  positive), so Windows keeps building it from the source for now; the guide says what to do if
  Defender removes the program you built.
- **`hemma --demo`** starts a made-up household in a throwaway folder of its own: four people,
  things to book with bookings on them, chores, a shopping list, events and notes. The login
  shows in Hemma's window and on the sign-in page, and every page says it's a demo. It never
  touches real data, and the next `--demo` starts afresh.
- **"Try it on your laptop first"** in the README, and a "download it" way at the top of the Pi,
  Linux and Mac guides, with the one click-through an unsigned program needs on a Mac.

### For developers

- **The version lives in the [VERSION](VERSION) file** (`MAJOR.MINOR.PATCH`, semver.org), easy to
  find: the builds read it into `core/version.c` alone, and a test fails until this file has a
  section for it.
- **Merging a new version releases it**: every PR still raises the version, and when main gets
  one without a release, `.github/workflows/release.yml` runs the suite, builds the programs,
  packs the downloads (`tools/ci/bundle.sh`), tags the commit `vX.Y.Z` and publishes the
  release with that version's section of this file as its notes, plus the commits since the
  previous release (no section: no release). Run by hand, the workflow is a dry run. See
  [docs/development.md](docs/development.md#versions-and-releases).
- **Two sign-in tests no longer depend on the machine's speed.** They make hundreds of wrong
  sign-ins to fill the throttle tables, and on GitHub's slower Windows machine the hashing budget
  (the flood guard that answers "busy" past 4 s of password checks) ran out part-way. They now
  top it up between tries; the budget keeps its own test.

## 0.13.1 (2026-10-19)

Faster builds and tests for whoever works on Hemma, and one small upload fix.

### Fixes

- **An upload counts a file before it answers "done"**. A browser told a file had arrived could
  ask straight away and still read "0 of 2 files": someone else's new upload was then refused
  with the old count. Seen on a busy Raspberry Pi.

### For developers

- **`make` builds one object per source file**, so `make -j8` keeps every core busy and a change
  compiles again only the files it touches (each object knows the headers it read). A new commit
  recompiles one file: the version with its commit now lives in `core/version.c`.
- **The test suite runs in one process per core** (`make test`, `.\build.ps1 test`): about 5-10 s
  instead of a minute on a 20-thread PC. `build/test --shard K/N` runs a share of it;
  `make test T=lan` runs a filter in one process. Running tests in different company showed one
  that leaned on an earlier test: the sidebar's disk meter now measures afresh at every start.
- **CI's Linux jobs on your own machine** (`tools/ci/local.sh test|asan|fuzz`; on Windows
  `.\build.ps1 ci`, in WSL): the gcc build and suite, the suite under ASan + UBSan, and the
  converter's fuzzer, in seconds to a minute. GitHub CI compiles with every core too.

## 0.13.0 (2026-10-19)

Accessibility: keyboard, screen readers, contrast, motion.

### Changes

- **Dialogs keep the keyboard inside** (#63). Opening one moves the focus to its first field,
  or to its title. Tab and Shift+Tab go round inside it, and the page behind can't be reached.
  Closing it puts the focus back on the button that opened it. A screen reader names the
  dialog by its title.
- **The video player says what it's doing** (#64). Play reads "Pause" while playing, Mute
  says whether the sound is off, and the position reads "0:12 of 22:35". The control bar
  stays while the keyboard is on it, up to 30 seconds after the last key. On a TV it still
  hides after 3 seconds and comes back with any key. The "Next episode" card is read out
  once when it appears, and on a TV it takes the focus from the player's buttons too.
- **Add buttons have names on phones** (#65): "Add to-do", "Add items", "Add event".
- **Grey text is easier to read** (#66). The light theme's secondary text went from 4.1:1 to
  4.9:1 contrast. Done to-dos are no longer faded on top of being grey and crossed out. A
  booking's small text in the week view is 12 px at full colour, and past bookings stay
  readable.
- **Bigger tap targets in Plan** (#67). The done circle and the shopping ×
  look the same but answer to a 44 × 44 px tap, with room between the circle and the to-do's
  link.
- **"Skip to content"** (#68) is the first thing Tab reaches. After an action the focus
  stays where it was: ticking a to-do off moves it to the next to-do, not to the top of the
  page.
- **Things that were only shown are read out too** (#69):
  - The quick-add preview ("Sauna, Today 19:00–20:30. Free") and clash warnings are read
    out once typing pauses.
  - Who a to-do or an event is for, and who added a shopping item, are read out as well as
    shown as a picture.
  - Each note's Pin, Edit and Remove buttons, and each device's Wake up button, say which
    item they're for, and so do the Screens editor's Up, Down and Remove.
- **Less motion when asked** (#70). With "reduce motion" set on the device, fades, slides and
  pops are over at once. The sign-in, welcome and recovery-code pages have a main
  landmark like the rest.

## 0.12.0 (2026-10-18)

Forms and wording: errors where they belong, Undo, bookings that tell their owner, plain words.

### New

- **Errors show next to the field they're about** (#60). An error about one field ("Use at
  least 8 characters") stays under that field, which gets a red border, until you change it.
  A screen reader reads the error with the field. An error about the whole form shows above its
  buttons. Toasts are kept for the rest, and they move to the top of the screen when they would
  cover the field you're typing in.
- **Undo instead of "Are you sure?"** (#60). Removing a shopping item, clearing the basket,
  taking down a note, deleting a to-do or an event, and the × on a Continue watching card
  happen at once, and the toast offers **Undo** for 30 seconds. Notes, to-dos and events no
  longer ask first.
- **Someone else cancelling or moving your booking tells you** (#43). The person it was for, and
  whoever made it, get a toast and a line on their Bookings page and home card ("Adam moved
  your Laundry booking · now Sat 10:00–12:00 (was Fri 14:00–17:00)") until they press
  **Got it**. An admin can make a thing stricter: **only the person a booking is for, whoever
  made it, or an admin can cancel or move it**.
- **Quick booking knows other names** (#55). The starter things answer to their Swedish names
  too ("bastu ikväll 19" books the Sauna, "tvätt imorgon 19-20" the Laundry), and any thing
  can be given **Other names** in its settings. A word that names nothing gets "I don't know
  'boat'. You can book: Car, Laundry, Sauna."

### Changes

- **Members are told who to ask** (#58). The Watch card's "Set up" led members to a page
  they can't change. They now read "Ask Anna (admin) to add the movie folders" (the
  household's admins by name), on Live TV, the Watch page and Library settings too.
- **Plain words instead of developer ones** (#62):
  - The **Address** check: "Only this computer can open Hemma: phones and the TV can't reach
    it", with the `--host` details folded away.
  - The player shows **File details** ("MP4 file · H.264 video · AAC sound"), folded, instead of
    "MP4 · H264 · AAC".
  - Library settings' **What plays where** starts with "Most videos play straight away", with
    the formats folded away.
  - The **Network** page says "Connected over Wi-Fi" or "over a network cable" instead of
    "Interface en0".
  - The password secret is "the password secret (a line in the settings file)" on the
    System page, with `HEMMA_AUTH_SALT` under **Technical details**.

## 0.11.0 (2026-10-18)

Hardening follow-ups: the TV's picker, connection slots, typed names, the browser log.

### New

- **The TV's "Who's watching?" has a guard** (#90):
  - Admins aren't listed until they tick **Show me on the TV** under **Screens** (the new
    "You on the TV" card). The server refuses picking them otherwise. Whoever holds the TV's
    sign-in could see and clear the watch history of anyone it lists.
  - Anyone can set an optional 4-digit **PIN** there. The TV then asks for it when that
    person is picked. After five wrong guesses it waits 1, 2, 4… up to 15 minutes. The PIN
    is kept as an HMAC with the server's secret.
  - A TV's or wall tablet's sign-in now ends **90 days after signing in**, however much it's
    used, like an admin's after 30.

### Fixes

- **A full server makes room from busy strangers too** (#91). Reading just faster than the
  slow-reader rule (6.4 KB/s) kept a slot for good, so 13 addresses could hold all 400. Now,
  when nobody idle or slow can make room, a newcomer takes the place of the longest-held
  connection from the address holding the most. That applies only to connections with
  nothing signed in on them: the household's own are never pushed out that way, and
  strangers always go first.
- **What was typed into the name box stays out of the address** (#100). After a wrong
  password or recovery code, the address said `/login?u=<what you typed>`: into the
  browser's history, and over the LAN in plain http. That was a password, when it went into
  the wrong box. Hemma now keeps it for that device for a minute and puts it back in the box.
  The "Forgot your password?" link no longer carries it either.
- **A browser's left-out log lines are summed up when the hour ends** (#102), not only when
  that person's browser writes again: a TV that repeated one message 500 times and went
  quiet now says so. The "(no more from …)" note comes before the page address, which is
  shortened, so a long one can't push the note off the end of the line.

## 0.10.1 (2026-10-17)

Follow-ups for the library: unfinished uploads, left-out videos, disk room, watch history.

### Fixes

- **"Remove unfinished uploads" only removes Hemma's own** (#89). Uploads now write
  `<name>.hemma-part`. A torrent's or browser's unfinished `.part` file in a library folder is
  never listed or removed. Removing also really skips a file an upload is about to resume (the
  check never matched before), and says when more than the 100 listed wait.
  Half-sent files from older versions, still named `.part`, aren't listed any more: delete
  them yourself if you see any.
- **Films and episodes named like extras stay in** (#94):
  - "The Interview", "The Sample (2019)" and "Show S01E04 - Crime Scene" are videos again.
    A name counts as an extra only after a mark that sets one apart: "Film-trailer",
    "film.sample", "Film_featurette", "Film - Trailer".
  - A name with an episode code is never an extra (an Extras folder still makes one).
  - A video named like an extra stays in when it runs 40 minutes or more, or when Hemma
    can't tell how long it runs (TS, WMV and MPEG-PS recordings). Before, those were dropped
    as "under 10 minutes".
  - "Left out" gives each file its own reason, and the scan's log line says how many were
    left out.
- **One "Disk space" check per disk** (#95). The System page and the library said "OK" and
  "nearly full" about the same disk: two checks, two rules, two roundings. Now there's one
  row per disk, naming what's on it ("Hemma's data and the library"), with the numbers it
  compares: "11.8 GB free … the library wants 7.0 GB free to upload or convert a video as big
  as its biggest (6.0 GB)". The library now wants room for its biggest video plus the 1 GB
  reserve, which is what an upload or conversion takes, instead of two of them: 20 GB free
  no longer warns next to a 10 GB film. Modules report their disks with the new
  `health_disk()`.
- **Watch history finds its videos again** (#93):
  - A video that's gone hands its history to the one video at the same place below a
    library folder. Else to the one with the same content (its size and its first and last
    64 KB, read once per file and cached). Else to the one that is the same film or episode
    by name. Never to one of two.
  - A renamed file, a reorganised folder and a film replaced by a new copy keep their history.
  - A library folder that's suddenly empty (an unplugged disk's mount point) counts as away,
    so nothing moves to a copy on another disk.
  - On the first start after upgrading, history from before 0.7.1 learns where its video was
    from the library cache, also after a move.
  - History that still finds no video is named on Library settings and the System page, and
    can be forgotten.

## 0.10.0 (2026-10-17)

Hemma backs itself up every night, checks the copies, and can go back to one (#35).

### New

- **Nightly backups.** Around 03:00 Hemma copies its database, checks the copy (SQLite's
  integrity check, and that it's Hemma's data), and keeps the newest of the last 7 days. The
  first one is made a few minutes after a start; a computer that was off at night gets one
  soon after it's on again. They go to a hidden `.hemma-backups` folder in your first
  library folder on another disk than the database (with a USB disk, they survive a dead
  memory card), else to `<data>/backups`. An admin can choose another folder.
- **System → Backups**: the backups with their date and size, **Back up now**, **Download**
  and **Go back to this**. Going back checks the backup, keeps what's there now as
  `hemma.db.before-restore-<date>` (the newest three stay) and restarts Hemma with it. A
  Pi's service starts it again by itself; started by hand, Hemma says to restart it.
- **Download** gives one `.tar` file: the database and `hemma-secret.txt` with the password
  secret (`HEMMA_AUTH_SALT`) every password is made with, marked as secret. The nightly
  backups leave the secret out.
- **`hemma --restore FILE`** puts a backup (`.db`) or a download (`.tar`) back, for example
  on a new memory card. It checks the file first and says if the settings file needs the
  old secret. Hemma puts it in place at its next start.
- **System → Checks** says when the last backup was made, and warns when one failed, is
  more than two days old, or sits on the same disk as the data. It also says when a backup
  is waiting to be put back, and when one was.
- The Pi guide's "Backups" covers putting Hemma back on a new memory card: the secret, the
  same media folders, the library disk at the same path. It also covers `/api` for getting
  your data into other programs.

## 0.9.4 (2026-10-17)

A damaged database gives back more, and never starts Hemma as a new household.

### Fixes

- **A damaged database never starts Hemma as a new household** (#87). Damage at the start of the
  file used to rescue nothing: Hemma then showed "Welcome to Hemma" over an empty database while
  the household's data sat in the damaged copy. Now, when a rescue gets next to nothing back (no
  rows, none of the household's accounts, or under a tenth of what was there), Hemma changes
  nothing and doesn't start, and says why. After any rescue the welcome page stays closed until
  an admin has read about it. If no admin account came back, everyone gets a page saying what
  happened and where the way back is, and members who sign in see it too.
- **The rescue keeps much more** (#87, #88). It now uses SQLite's own recovery (what
  `sqlite3 .recover` does), page by page. Damage on a page that points to other pages no longer
  loses the rows under it: a 3,000-note test that kept 0 now keeps all 3,000. A broken file
  header or a file cut short is rescued too. Rows that can't be put back where they belong are
  kept in a `lost_and_found` table, not thrown away.
- **The rescue says what was kept, in the household's words** (#88): "2,944 of 3,000 rows were
  kept - notes on the board: 2,944 of 3,000". Hemma notes how many rows each kind of thing has
  (`hemma.db.counts` in the data folder) to compare with.
- **Damaged copies don't pile up** (#88). A copy that fails half-way (a full disk) is deleted,
  and only the newest three `hemma.db.damaged-…` copies are kept.
- **A start refused over the data is easy to see** (#92). The reason is in `hemma.log` too, and
  it names versions: "This data was last used by Hemma 1.2 … Install Hemma 1.2 or newer again,
  or put back the copy made before the change: hemma.db.before-format-3". Hemma then exits with
  its own code (78), and the Pi's service no longer restarts it every 2 seconds.
- **Going back to the version before is a swap** (#92): `hemma` ↔ `hemma.prev`, so the newer
  one stays there to come back to. The guides also say how to put back the database from before
  ([raspberry-pi.md](docs/raspberry-pi.md#going-back)). A new section, "A damaged database" in
  [troubleshooting.md](docs/troubleshooting.md#a-damaged-database), covers getting more back.
- **The installer copies the database** (#92) before the new program first opens it:
  `hemma.db.before-install-<when>`, the newest three kept.
- **A renamed field can't empty a column for older programs** (#92): a test fails when a
  `FIELD_WAS` has no `breaks_older` migration at or after its data format (now part of
  `FIELD_WAS`).
- SQLite 3.54.1 (was 3.54.0), with its recovery extension.

## 0.9.3 (2026-10-17)

### Fixes

- **The player remembers your volume.** It went back to full with every new video, the next
  episode, a channel or a reload. Each device now keeps the volume you set, and whether you muted,
  for every video it plays. A browser that won't start a channel with sound still starts it muted,
  but that isn't remembered as your choice.

## 0.9.2 (2026-10-17)

Follow-ups for the screens, the TV and the wall.

### Fixes

- **The wall uses its whole screen** (#97). Cards now go into the shortest column, so a
  gap in an earlier column gets used. A card gives up rows down to two ("+N more") before
  any card is left out, rows come back to the shortest cards first, and Notes can be
  shortened too. With a busy week, a 1024×768 tablet now shows 7 of 8 cards with the
  columns filled (it hid 3 with a third of the screen empty).
- **"Didn't fit" is for admins only**, and the wall's **Exit** is gone when it would just
  bring the tablet back to the same wall (#97).
- **A view-only screen gets no links to dialogs it can't use** (#96): no "Add a thing",
  "Book", "New event with details", no edit links, and bookings and events are plain rows.
  A dialog opened by its address anyway shows nothing instead of an empty box.
- **Back on the remote doesn't pile up history** (#98): it goes back through the browser's
  history when that's where Back leads, and replaces the page otherwise. A TV browser
  that also goes back by itself doesn't take you a step too far. On Live TV, Left on the
  picture reaches Back.
- **Screens shows an address a TV can use** (#99): `--host localhost` counts as this
  computer only and `--host *` as every address (they were shown as `http://localhost`
  and `http://*`). The `.local` name is only offered when this computer announces it
  (on Linux: when Avahi runs; a Mac and Windows always do).
- **The TV row is called "On TV"** (#101), with the channels that are playing first and
  those between programmes after them.
- **Calendar titles get room on a tablet** (#103): below 1200 px wide the month sits above
  the agenda, and a title that can't get 8em beside its time goes under it.

## 0.9.1 (2026-10-17)

Ready for newcomers: the README and the guides. Nothing in the program changed.

### Changes

- **Hemma has a license: Apache 2.0** (#26). Anyone may use, change and share it. Until
  now no license was granted at all.
- **Screenshots** in the README (#22): Home and Book on a phone, the TV, the wall tablet and
  Watch's posters, from a made-up household. The films are the Blender Foundation's open
  movies (CC BY), credited in `docs/img/CREDITS.md`.
- **The README reads in a newcomer's order** (#24): what Hemma is, the screenshots, what's
  inside, then installing. "Why C?" moved to `docs/development.md`.
- **"Is Hemma for you?"** (#25): when to pick Jellyfin or Plex, Home Assistant or Nextcloud
  instead, honest both ways.
- **About posters** (#23): Hemma never looks anything up online, so new videos show as
  coloured cards. The README says how to add a poster.

### Fixes

- **The install guides say where to get Hemma** (#20): `git clone
  https://github.com/kloparn/Hemma.git`, or Download ZIP. Every "TODO (owner)" note is
  gone: `docs/development.md` says how to report bugs and send changes, and the empty
  "Support the project" section went.
- **Chrome's warning before http sites** (#75): the README and the home network guide say
  who sees it. Chrome 154 and later warn only for public sites, so Hemma's IP address,
  `hemma` and `hemma.local` open as before.
- **troubleshooting.md** shows the start-up block without a version that goes stale (#30).

## 0.9.0 (2026-10-14)

The TV, on a remote.

### Changes

- **The remote's Back key goes back** (#57). In the TV view - a series, a video, a Live TV
  channel - Back on a Samsung or LG remote, BrowserBack and Backspace now do what Escape did.
  In full screen it leaves full screen first. The arrows reach the on-screen Back button too:
  Up from a playing video, or Left/Up past the end of the player's buttons.
- **Screens shows the address to type** (#61), big, with `http://` in front, and the
  `.local` name for phones and computers. A QR code next to it lets a tablet or phone open
  Hemma without typing (Hemma draws it itself).

### Fixes

- **A new channel starts at once** (#56). A channel on the half hour used to count from the
  last :00 or :30, so it could show colour bars - "back at 10:00" - for up to half an hour
  after you made it. Now its first programme starts the moment you make it, and the
  half-hour rhythm picks up with the second. Channels on the half hour may move their
  schedule by half an hour once, when you update.
- **On now says when a channel is between programmes**: the next programme's picture is
  dimmed and labelled "Up next · 10:00" instead of looking like it's playing.

## 0.8.0 (2026-10-14)

The wall, finished.

### Changes

- **The wall fits its screen** (#77). Cards below the edge of a tablet were simply never seen.
  Now the wall shortens its longest cards first ("+3 more"), leaves out whole cards only when
  nothing else helps - the last ones in your order - and gives room back where it can. The
  corner says which cards didn't fit, so you can reorder or remove them under Screens, Edit.
  Checked at 1024×768, 1280×800, a portrait tablet and a 1080p TV; a phone still scrolls.
- **A display account opens the wall** (#53) unless it's set to show a screen of its own -
  not "Good morning, Hallway tablet".
- **Nothing to tap that only says "view-only"** (#54). A display account's pages leave out
  the quick-add boxes, ticks, × buttons and edit links it can't use.

### Fixes

- **The wall only shows** (#80): bookings, Recently added and On now no longer open things on
  the tablet, to-dos get a dot instead of a tick circle, a booking ending another day says
  when ("until Tomorrow 02:00"), and Edit and Exit are easier to find.
- **"+N more"** under Bookings when more are coming than the card shows (#53).
- **Recently added on Home** shows a series' new episodes as one card, as Watch does (#59).

## 0.7.2 (2026-10-14)

### Fixes

- **Live TV shows the picture as it is.** The old-TV scan lines and darkened edges laid over
  every programme are gone - in the window and full screen. The brief static between
  channels and the channel number stay.

## 0.7.1 (2026-10-14)

The library keeps what it knows.

### Fixes

- **Watch history follows the videos** (#36). A video's place in Hemma came from its library
  folder's path, so the same disk mounted somewhere else - a new memory card, `/media/usb1`
  instead of `/mnt/media` - took everyone's Continue watching and watched ticks away. Now
  the history finds each video again by where it sits inside the library folder. It waits
  while a library folder is missing (a disk just unplugged), and never guesses between two
  copies of the same folders.
- **Unfinished uploads show up** (#40). An upload that was never finished left a file as big
  as a film behind, for good, and nothing in Hemma showed it. Library settings now lists
  those nobody has touched for a week, with their size, and **Remove them**.
- **Nothing is left out without a word** (#28). Trailers, extras and samples stay out of the
  library, and Library settings now lists them and why. A video whose name starts with
  "Sample" but runs 10 minutes or more - "Sample Film (2021)" - is a film, not a preview
  clip, and shows up.
- **One rule for disk room** (#29). The same disk could be "OK" on the System page and
  "nearly full" under the library: one counted what's left, the other a share of the disk -
  95% used said "nearly full" with 20 GB free, and with 400 GB on a big disk. The library's
  check now counts room for about two of its biggest videos too, and says when it's the
  disk with Hemma's data.

## 0.7.0 (2026-10-14)

Safer with your data.

### New

- **A damaged database is rescued** (#37). On a memory card that's usually after a power cut.
  Hemma used to start with whatever it happened to read up to the damage - half the notes,
  say - and say nothing. Now it keeps the damaged file aside untouched, copies every row it
  can still read into a fresh one (skipping only the damaged parts, not everything after
  them) and carries on. The System page and a notice on admins' pages say what happened,
  which kinds of things lost rows and where the damaged file is, until an admin presses
  **Got it**.
- **The database has a format number** (#38). Changes to how data is kept run once, after a
  copy of the database is put aside (`hemma.db.before-format-<n>`). Going back to an older
  Hemma works as long as the newer one only added things; when it changed something the older
  one would misread, the older one refuses to start and says why, instead of running on it.
- **The installer keeps the version it replaces** as `/opt/hemma/hemma.prev`: the way back
  is one command (docs/raspberry-pi.md).
- **The time zone is on the System page** (#39): what the clock says and which zone it's in.
  A Pi still on UTC - its own setting - gets a note on how to set yours before people add
  things, and a change of zone says that bookings and events from before may look shifted.

### Fixes

- Saving that fails because the database is damaged says so, and that a restart rescues it,
  instead of "is the disk full?".
- The library cache is dropped and filled again when its layout changes, instead of breaking
  quietly (#38).

## 0.6.1 (2026-10-14)

Hardening, from an outside review of 0.6.0.

### Security

- **One device can't lock everyone out any more** (#32): a device that asked for something and
  then read the answer a few bytes at a time kept its connection for good, so a dozen addresses
  could take every slot. When Hemma is full, such slow readers now make room for newcomers.
- **Only a TV picks who's watching** (#33): any display account, the hallway tablet too, could
  pick anyone under "Who's watching?" and then see, change or clear their Continue watching.
  Now only a display account that shows a TV screen (Screens, Edit, Shows on) can, and one that
  stops showing it forgets who was watching.
- **No more passwords in the log** (#34): a password typed into the name box (a phone filling
  the wrong one) went into the log every admin reads. A failed sign-in now names the account
  only when the name is one, and otherwise just says how long it was.
- **Video keys expire and stay on their screen** (#78): the key on a video's address (0.6.0)
  worked from any device for as long as the sign-in lasted. Now it works only from the address
  of the screen it was made for, for about two days.
- **A browser can't flood the log** (#79): the limit of 20 trouble lines from a browser started
  again with every reload. It's now 20 an hour per person; a line repeating the last one is only
  counted, and what was left out is said once. A browser's user agent goes with its first line
  only.

## 0.6.0 (2026-10-13)

The wall.

### New

- **A new wall**: the wall tablet is a Screen now, put together like the TV's. At the top a
  big clock and the date, what's on **now and next** (a booking that's running, the next
  thing in the calendar) and **who's home**. Below, cards as tall as what they show, in
  columns: Today, Bookings (each thing by name - free, or whose and until when), **Coming
  days** (the week ahead; a visit over several days shows once, "until Sun"), the shopping
  list, notes, what's on Live TV, what's new to watch, and the latest things people did (not
  the network's own news). A card with nothing to show stays away. Admins pick the cards and
  their order under Screens → Edit, and can make more walls (New screen → Wall). Every
  household gets a wall to start from; `/wall` opens it.
- Calendar events now reach the shared agenda too (the wall's "now and next").

### Changes

- The old wall page is gone: `/wall` and its buttons lead to the new one.
- **A browser's own trouble goes in the log** (System page): a script error, a video that
  errs, or one that still hasn't started 25 seconds after it should have - with what the
  browser says about it. A TV's browser has no console anyone can read.

### Fixes

- **Videos and Live TV play on Samsung TVs again.** After an update, the TV's browser lets its
  video player fetch the video without the browser's sign-in, so Hemma sent it the sign-in page
  and every video and channel "buffered" or failed. Video and subtitle addresses now carry their
  own key: it works for that one video, and only while the sign-in it was made for lasts (0.6.1
  ties it to the screen's address and lets it expire).
- The player on TVs: a video the TV's browser won't start by itself shows the big play
  button again instead of what looked like endless loading, and OK plus the remote's
  play/pause/rewind/forward buttons work where the TV names its keys differently. A Live TV
  channel that won't start by itself gets the play button too.
- **Two players**: a video Hemma's player can't play gets the browser's own player in its
  place, from the same spot (Live TV too, still without pausing), with the "Next episode" card
  and full screen as before; the next video tries Hemma's player again. A video neither can
  play says why instead of loading forever.

## 0.5.0 (2026-10-12)

The player.

### New

- **Hemma's own video player**: the same controls in every browser and on the TV - play,
  10 s back and forward, a seek bar, time, subtitles, sound and full screen. They fade
  while you watch and come back with a move or a key. Keys: Space or K, Left/Right,
  M, F; on the TV, OK plays and pauses, Left/Right wind, Down goes to the buttons. A
  click on the picture pauses, a tap shows the buttons, a double-click goes full screen.
  Live TV gets the same bar with just Live, the sound and full screen.
- **Binge-friendly series**: full screen stays full screen when the next episode starts. In
  the last 30 seconds a "Next episode in 12 s" card offers Play now (and Hide); otherwise
  the next one just starts. On the TV the card takes the focus, so OK plays it now. A
  subtitle language you pick stays on for the next episodes.
- **Full screen for Live TV**: changing channel, or the next programme starting, stays in
  full screen. If the TV won't start a channel with sound, the player says "Sound off".

### Fixes

- Leaving a Live TV channel no longer leaves its sound playing in the background (each
  visit added one more voice).

## 0.4.0 (2026-10-12)

The look, round one.

### New

- **Watch and TV are one section**: Watch has the tabs Home, Movies, Series, **Live TV** and
  Folders, and its home shows what's on now. New episodes of a series show as one card
  ("70's Show · 8 new episodes"), and each series gets its own poster colour.
- **Screens: Hemma on the TV.** A full-screen, streaming-app view with big rows you move
  through with the remote's arrow keys; an admin picks the rows and their order (Screens →
  Edit) and which TV shows it. The TV asks *Who's watching?*: pick yourself, no password,
  and your progress follows you (it asks again after 4 hours without use). Videos and
  channels open full screen with a Back button.
- **Live TV is live**: a channel can't be paused, wound or sped up any more - it always
  plays what's on now. The only thing to change is the sound (a Sound on / Sound off
  button; OK on the remote). If the TV won't start it with sound, it starts muted.

### Fixes

- Forms with typed-in text no longer lose it when another screen's change arrives.

## 0.3.0 (2026-10-12)

### Security

- **The video converter** no longer reads past the end of a picture when an MPEG-2 video
  changes its picture size part-way (#4): such files are refused. It also refuses files
  that would make far more pictures or sound blocks than their length allows, instead of
  running out of memory.
- **Signing in** can't freeze Hemma any more: checking passwords from devices that haven't
  signed in before may use at most a quarter of the server's time, so a flood of guesses
  slows only new sign-ins (#5).
- **Signed-out screens** get a small share of the server's connections, so one device
  can't use up every slot (#5).
- **Admins sign in again every 30 days**: Hemma runs on plain http, so a stolen admin
  cookie stops working within a month. Members keep a year (#5).
- **The setup code's** wrong-guess limit keeps counting when its table is full (#5).
- **The network list** has a limit (1,024 devices): made-up devices can't grow it, the page
  or the activity feed without end. Device names from the network now need an answer to
  the exact question Hemma asked (#10).
- **/api** shows members only their own preferences and watch history; admins see all (#5).
- **Rescanning the library** is for admins, and members an admin allows (#5).
- **A quick "live" message** can only run previews, nothing that changes data (#8).
- **CI** runs the whole test suite under AddressSanitizer and UBSan, and fuzzes the video
  converter, on every push (#6). The workflow's token is read-only (#15).

### New

- **System** (admins, under More on a phone): checks in plain words that everything works
  (saving, disk space, the password secret, library folders, the network page...), a
  getting-started list that ticks itself off (also as a card on the admin's home page),
  Hemma's own log live with search and a download, and what to do when something's wrong.
  Hemma keeps its log in the data folder (`hemma.log`, about 1 MB, plus one older file),
  so the lines before a restart or a crash are still there.
- The Pi installer starts Hemma, checks that it answers, and ends with the address, the
  setup code and the next steps - or with the last log lines and what to check. Hemma's
  own startup says where to open it too. `GET /healthz` answers `ok` for scripts.
- `hemma --version` also names the commit it was built from.

### Fixes

- **Sign in with your name** as well as your username ("Adam" for the admin "admin"), and
  a "Not Eva? Sign in as someone else" link under the sign-in page's "Welcome back" (#3).
- Hemma says so in its log when the password secret (`HEMMA_AUTH_SALT`) isn't the one the
  passwords were made with, and when one account gets locked from many devices (#3).
- You can't leave the household without an admin who can sign in any more (#14).
- **Settings file:** a UTF-8 BOM before `HEMMA_AUTH_SALT=` no longer locks everyone out; a
  line that isn't `KEY=VALUE` no longer stops the rest from loading; `KEY= # note` is
  empty; a settings file that is a link stays one (#12).
- **Uploads and conversions** never write the same file (#11), and conversions keep 1 GB
  free on the drive, like uploads (#9).
- **Quick-add dates:** "31 sep" and ranges that end before they start are refused with a
  reason; "tonight 8" is 20:00; bookings around the clock changes in spring and autumn come
  out right (#13).
- Display accounts can't be picked as the person for a booking, to-do or event (#14).
- **On a Pi** Hemma waits (up to 90 s) at boot for the clock to be set, so "today" isn't
  wrong after a power cut (#15).
- **Windows:** the guide runs Hemma as the limited *Local Service* account instead of
  SYSTEM, with access to `C:\Hemma` and the movie folders only, and the log no longer
  grows forever (#15).

### Docs

- The README no longer says your Wi-Fi keeps Hemma's traffic private from others on it (#7).
- Running Hemma on a laptop that leaves the house (#15).
