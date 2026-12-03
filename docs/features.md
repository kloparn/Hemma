# What Hemma does

Everything in Hemma, section by section. The [README](../README.md) has the short version.

## Home

A greeting, who's home, a card from every section and the latest news.

## Book

Shared things like the car, the laundry room, the guest room or the sauna.

- A week view, and a warning when two bookings clash.
- Quick text, the way you'd say it: *"car fri 14-17 ikea"*, *"bastu ikväll 19"* or *"coche mañana de
  14 a 17"* - in English, Swedish or Spanish, and with any other names you give a thing. Hemma shows the
  booking, and whether the thing is free, before you press Enter.
- Repeating bookings: *"laundry every tuesday 18-21"*.
- Whoever's booking someone else cancels or moves is told.

## Plan

- Chores with repeats and people (*"vacuum @sam fri every week"*), and chores that take turns
  (*"vacuum every week @sam,@alex"*): it shows whose turn is next, and a turn can be swapped.
- A shared shopping list that remembers what you often buy.
- A calendar that also shows bookings, with repeating events (*"football practice every wednesday
  17:30-19"*).
- Your bookings, to-dos and the household's events in your phone's own calendar, with its reminders
  ([how](accounts.md#your-calendar-on-your-phone)).

## Watch

Your movie and series drive as a little cinema.

- **Sorted for you.** Series in seasons and specials; films and series in categories (Comedy,
  Animated, Kids, or your own) - ticked by hand, read from .nfo files, or looked up online if an admin
  switches that on. List them by category, by what's newest, or by what you watched lately.
- **Search** by any words, in any order.
- **Subtitles**, the ones inside your video files too - even DVD and Blu-ray subtitles, which are
  pictures, not text.
- **Remembers where you stopped**, for each person.
- **Speed** (from 2.10): 0.8× to 2× from the player's Speed menu, kept while a series plays on.
- **Made for a phone** (from 2.10): a tap in the middle of the picture pauses or plays, a double tap on the left or
  right goes 10 seconds back or forward (each tap more another 10).
- **Skip intro** (from 2.9). While an episode's intro plays, the player offers to skip it - on the TV, OK skips.
  Hemma finds the intros itself: while nobody watches it listens to the start of each episode and takes the stretch
  the episodes of a season share. An admin can set or clear one on the series' Manage page.
- **Your language:** a film or series with sound in several languages keeps them all, and each person hears
  theirs - Hemma asks once, and the player's Language menu switches while watching.
- **Plays everywhere.** Hemma converts videos a browser can't play (DVD rips, Dolby sound that Chrome
  plays silently, DTS sound no browser plays) into a copy that does, keeping the file's subtitles as
  .srt files, and puts HEVC films into a file Safari on iPhone, iPad and Mac can play - and AV1 ones into
  one the newest Apple devices play too ([which videos](video-formats.md)).
- **HEVC made H.264.** HEVC (x265) videos can get an H.264 copy that plays on every device: a whole series, a
  season, one episode or film, or everything at once - on Hemma's own computer, or on the computer you're using
  (it reads the video from Hemma, converts it and sends the copy back). Library settings lists what still needs it.
  An upload can do it on the way too (a box under *More options*).
- **How hard to work.** Converting may take a third of a computer's cores (*Low power*), two thirds (*Medium*) or
  all of them (*Full throttle*) - chosen for Hemma's computer and for your own device, each said in its own numbers.
  On Full throttle a video is made in parts side by side when fewer are left than cores, so one film uses them all.
- **Your graphics card does the heavy part** (from 2.8). On the computer you're using, HEVC made H.264 goes to its
  graphics card when the browser can use it - about three times faster than every core together, with smaller copies.
  Browsers only allow that on a secure address, so open Hemma on that computer through a forwarded port
  ([how](graphics-card.md)).
- **Library settings in tabs** - Overview (the counts, and what needs a look), Converting, Manage, Folders, Online,
  Devices - and **Manage** one tap from Watch's header: every series and film, A-Z or biggest first, each a tap from
  renaming, fixing, converting or removing it. Every episode's and film's page has Manage too.
- **What your devices play.** Each phone, computer and TV that opens Watch tells Hemma which kinds of video it can
  play. Library settings then says how many videos play on every one of your devices - not just "everywhere", which
  counts every device there is - lists your devices with what each can't play, and says why the rest doesn't play
  everywhere. A video that doesn't says whether it plays on your devices, or on which it doesn't.
- **Live TV** ("90s TV"): channels that play your shows non-stop on a shared clock, with a TV guide.
- **Downloads** for grown-ups: a video, or a whole season as one .zip, to watch away from home.
  Downloads slow down while someone is watching.
- **Audiobooks** (the Audiobooks tab, once you have some): `.m4b` files, or folders of `.mp3` files inside a
  folder called *Audiobooks*. Each book shows its cover, author, narrator and chapters, and plays in a
  player made for listening: 15 seconds back, 30 forward, chapter by chapter, at the speed you like, with a
  sleep timer. It keeps playing with the phone locked, and the lock screen shows the book and the chapter.
  Everyone's place in each book is kept, like a film's. Books in one folder are a series, in order.

For admins:

- **Adding videos.** Drop videos or whole folders on the page. Before anything is sent, Hemma shows
  where each one will go - episodes into their series and season, films into Movies. The uploading
  computer makes the copies itself, so only the small copy travels and the Pi does no heavy lifting.
  An upload picks up where it stopped if the connection drops, never idles while something is ready
  to go, and skips episodes and films you already have - sending just the subtitles they carry when
  the library's copy has none. Its card shows what's being processed, uploaded and saved, and how fast.
  A film without a year in its name gets a *Year* box first - the year tells The Lion King (1994) from
  The Lion King (2019) - and a folder of films named without years can be marked *These are films*.
  Audiobooks go into the library's *Audiobooks* folder.
- **Looking after the library.** Remove an episode, a season, a series or a film for good, rename a
  series, fix a title or an episode's number (Hemma renames the files), see what takes the most room
  and which films still lack a year, and mark folders *Not for children*.

### Posters

A new film or series without a picture shows as a coloured card with its title, like *Spring* below. To give it a
poster, put `poster.jpg` in a series folder or `Film Name (Year).jpg` next to a film, or (as an admin) press
**Picture** on its page and pick one from your computer. Or let Hemma find them: an admin ticks **Pictures from the
internet** under **Watch → Library settings**, and every series without a picture gets its poster from TVmaze, every
film its own from Wikipedia - found by title and year, no account or key needed. A picture you set yourself always
stays. A wrong one? Paste the right one's link under the title's **Categories** (a series: **Manage**). Films'
pictures come over https, which Hemma fetches through the computer's own `curl` (a Raspberry Pi, Windows 10 and later
and macOS have it).

<p align="center">
  <img src="img/movies.webp" alt="Watch's Movies page: six films with posters and one, Spring, shown as a coloured card with its title" width="820">
</p>

## Board

The fridge door: notes with pins, colours and a photo (the school letter, the parking permit) that
disappear when they're out of date.

## Network

The devices on your network, who owns which, a good guess at who's home (from phones on the Wi-Fi)
and Wake-on-LAN.

## Screens: the TV

A streaming-app view with big rows you move through with the remote (Continue watching, On TV,
Recently added, Series, Movies, a category), arranged by an admin. The TV asks *Who's watching?*:
pick yourself (no password) and your progress follows you. On the TV you can only watch
([setting one up](accounts.md#a-tv-whos-watching)).

## Screens: the wall

An always-on overview for a tablet on the wall: a big clock, what's on now and next, who's home,
then cards for today, bookings, the coming days, the shopping list, notes, Live TV and what's new -
an admin picks them. Cards with nothing to show stay away. It's signed in with a read-only *display*
account ([setting one up](accounts.md#a-tablet-on-the-wall)).

## Household

- People and their sign-ins: members, children (their own to-dos, what's open to children, films for
  them), guests until a last day, admins, and read-only displays for the TV and the wall.
- Someone moving out keeps their history, or it's all erased - Hemma says what will happen first.
- Everyone's own privacy: on the wall, on the TV, who's home, what they're doing.
- Your home's name, and the link that puts your calendar on your phone.
- **The Hemma app for Android**, from your own Hemma (Home offers it in an Android phone's browser; also Your
  account → *Get the app for Android*): it finds
  Hemma on the home Wi-Fi by itself, keeps you signed in, plays audiobooks with the lock screen's
  controls, and saves videos and audiobooks for offline - for a trip, the train, anywhere without Hemma; saved
  videos play in the same player as at home (from 2.10). It connects to nothing but Hemma at home.
  [The Android app](android.md).

More in [Accounts](accounts.md).

## System

For admins: is everything working (in plain words), a getting-started list that ticks itself off,
the server's log live, nightly backups you can go back to, updates, and what to do when something's
wrong ([troubleshooting](troubleshooting.md)).

## Languages

Hemma speaks English, Swedish or Spanish: the language each phone or computer asks for, and anyone
can pick their own under **Your account** ([how](accounts.md#language-english-swedish-or-spanish)).
It's all built in.

## The internet

Hemma doesn't need it. The only three things that use it - checking for updates, looking up the categories of films
and series, and finding their pictures - are off until an admin switches them on
([why](decisions/0009-categories-looked-up-when-asked.md), [pictures](decisions/0012-pictures-and-https-through-curl.md)).
Only titles and years are sent, never anything about your household. Inside your home, every page except the
sign-in page needs an account in your household; outside it, nobody can reach Hemma as long as you
don't open a port for it on your router ([the safe way in from outside](home-network.md#reaching-hemma-from-outside-the-safe-way)).
