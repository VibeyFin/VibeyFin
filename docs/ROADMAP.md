# VibeyFin roadmap

A [Jellyfin](https://jellyfin.org) client with Netflix-grade core UX, native on each platform over a
Kotlin Multiplatform core, with optional [Seerr](https://docs.seerr.dev) requests.

Status as of 2026-11-24. Android ships first. Android is built and run on an emulator against the
local test server; iOS builds and its unit tests pass on the simulator, but most screens have not been
walked through by hand. There has been no real-device pass yet. Detail that used to live here for
finished phases is in the git history and in the closed issues.

**Guiding principle:** everything mechanical (resume, next up, skip intro, trickplay, subtitles, HDR)
is server-provided or a thin client layer. Personalised "Because you watched" rows come from Seerr (Phase 9), not from a backend of our own. Jellyfin has users, not
profiles under one account, so profiles are approximated rather than fought.

## Status at a glance

| Phase | What                                  | State                                              |
|-------|---------------------------------------|----------------------------------------------------|
| 0     | Foundations                           | Done                                               |
| 1     | Core playback                         | Done                                               |
| 2     | Watch status and continuity           | Done                                               |
| 3     | Player polish                         | Done                                               |
| 4     | Browse and discovery                  | Done                                               |
| 6     | Accounts and polish                   | Done, on-device passes owed                        |
| 7     | Customisation                         | In progress                                        |
| 8     | Seerr integration                     | Built, follow-ups open                             |
| 9     | Seerr-based recommendations           | Not started                                        |
| 10    | Offline                               | Done                                               |
| 11    | TV apps (Android TV, Apple TV)        | Planned, issue #123                                |
| —     | Playback engine on iOS                | Done                                               |
| —     | Advanced playback                     | Backlog, gated on demand                           |

## What works today

In user terms, per area. The README keeps a short version.

- **Servers:** add a server by address, or find one on your network (UDP discovery). A server is saved once however many addresses reach it, and the one that last worked is tried first. Servers below Jellyfin 10.10 are rejected.
- **Who's watching?** A profile grid per server. Sign in with a password or Quick Connect; a locked tile means its session ended and it needs signing in again. A profile can have a 4-digit PIN that guards opening it, Settings and switching profile.
- **Sessions:** sign in once. A profile keeps its session until the server rejects its token or you sign out, and the app reopens straight into the last profile unless you turn on "Always ask who's watching". Passwords are never stored; tokens are encrypted at rest (Android Keystore, iOS Keychain).
- **Navigation:** Home, Search, Library and Downloads, each with its own back stack. Android has a floating bar at the bottom on phones and tablets; iOS has the system tab bar, at the top on iPad.
- **Home:** an optional featured title, category buttons (Shows, Movies, New, Categories), Continue watching with Next up, Recently added per library, My List, a row per genre and My media.
- **Browsing:** a Library tab with filters (Movies, Shows, Collections, sort, genre, decade, people), detail pages for movies and series (cast, seasons and episodes, similar titles, special features, trailers, collections), person and collection pages, and a long-press menu on any poster.
- **Search:** one search over movies, shows, episodes, people and collections, with filter buttons and a per-profile history.
- **Playback:** direct play with a transcode fallback, audio and subtitle choice, resume from the server's position, auto-advance into the next episode, and a progress report to the server (also sent after a crash). A lost connection is retried and then explained.
- **Player extras:** skip intro and credits from the server's media segments (or skip them automatically), scrub previews (trickplay), skip buttons and double-tap seek that add up taps in a row, playback speed, HDR output, picture-in-picture, an optional stats overlay and "Are you still watching?" after a few episodes in a row.
- **Downloads and offline:** download a movie, an episode, a season or a whole show per profile, play it with no connection, and manage the space in the Downloads tab. When the server can't be reached the app opens on what is downloaded, or you can switch Offline mode on.
- **Seerr requests:** connect a Seerr linked to the same server to request movies and shows that are not in the library, see their status, and find Seerr's titles on a person's page.
- **Cast (Android):** play to a Chromecast or Google TV and control it from the app.
- **Settings (per profile):** quality cap, subtitle style, skip lengths, auto-skip, buffer ahead, still watching, picture-in-picture, Home hero and genre rows, download rules, Kids profile (shows the server's parental limits), PIN, and new-title notifications (off by default; WorkManager on Android, background refresh on iOS). Tablets get a two-pane Settings.

## Stack

- **Kotlin Multiplatform**: shared core in `shared/` (API client, playback beacon, state, ViewModels,
  offline); native UI per platform (Jetpack Compose, SwiftUI). See `CLAUDE.md`.
- **API layer**: Ktor and kotlinx.serialization in `commonMain`, written against the OpenAPI spec at
  `api.jellyfin.org`, because the official SDK is JVM/Android-only.
- **Seerr**: optional; the same approach, a thin Ktor client against `seerr-api.yml` (base path `/api/v1`).
- **Player**: no shared player. Media3 ExoPlayer on Android, AVPlayer on iOS with AetherEngine for what
  AVPlayer can't play (`docs/ios-playback.md`).
- **Storage and DI**: Room KMP, DataStore, Koin.

## Server prerequisites

- **Jellyfin 10.10+**, for Media Segments and fast Trickplay (10.11 and 12 work; the test server runs 12).
  A server below 10.10 is rejected, not warned about.
- **Plugins**: Intro Skipper or the official Chapter Segments Provider (Jellyfin does not detect
  segments itself); Trickplay enabled per library.
- **Seerr** _(optional)_: an instance linked to the same Jellyfin server. Every Seerr feature stays
  hidden until one is connected.

## Milestones

```mermaid
flowchart LR
  A["Stage 1: Foundations and MVP<br/>P0 to P2"] --> G1{"MVP gate<br/>log in, play, resume"}
  G1 --> B["Stage 2: Netflix-feel parity<br/>P3 to P4"] --> G2{"Parity gate"}
  G2 --> C["Stage 3: Polish, customisation, offline<br/>P6, P7, P10"] --> D["Stage 4: Requests and recommendations<br/>P8, P9"]
  D --> E["Stage 5: TV<br/>P11"]
```

## Architecture

```mermaid
flowchart LR
  Client["KMP client apps"] -->|"playback, library, resume"| Jellyfin["Jellyfin server<br/>+ skip-intro and trickplay plugins"]
  Jellyfin -->|"media, segments, trickplay"| Client
  Client -. "optional" .-> Seerr["Seerr<br/>search, discover, requests"]
```

## Done phases

### Phase 0: Foundations
Auth by password or Quick Connect, a stable device id, a server version check, and the Ktor API client
(base URL, token, retries, error handling).

### Phase 1: Core playback
PlaybackInfo negotiation with a device profile (direct play, direct stream, HLS transcode); native
players on both platforms; the progress beacon (`Playing`, `Progress` about every 10 s and on pause or
seek, `Stopped` on backgrounding or leaving); audio and subtitle selection; player failures retry a lost
connection twice, ask once more on a 401, and otherwise fall back to one transcode.

### Phase 2: Watch status and continuity
- `Stopped` is sent after a crash from a pending record in Room (kept 24 h, sent as the profile that started it).
- Continue watching is one row that also holds Next up.
- Resume uses the server's position as the only source of truth; a local position is only the offline fallback.
- Auto-advance into Next up with a countdown (on by default). Mark played and unplayed.
- User-data writes are optimistic and revert with a message on failure. Only setting played or a
  favourite is retried; every other write is never repeated.

### Phase 3: Player polish
Stats overlay (off by default), skip intro and credits from Media Segments, trickplay previews, HDR
and Dolby Vision passthrough, "Are you still watching?", playback speed, picture-in-picture, HDR and
format badges, and summed skips and double-tap seek.
- _Decided_: no in-app mini player on either platform; PiP is a per-profile setting, on by default.
- Real HDR output is unverified (neither simulator reports an HDR display).
- Since then: the screen dims and may turn off after a long pause (#94), and the player has YouTube-style
  seeking with previous and next episode (#108).

### Phase 4: Browse and discovery
Main navigation (Home, Search, Library, Downloads, each with its own back stack); Home rows (hero,
Continue watching, Latest per library, My List, genres, My media) and category buttons (Shows, Movies,
New, Categories); detail pages for movies, series, collections and people, with cast, similar titles,
extras and trailers; unified search with filters and per-profile history; Library browse with
combinable filters (`FilterSet`, #23); My List; poster long-press menu.
- _Decided_: thumbs were cut; My List covers "I want this". The shared-element transition is built but off by default.
- Android is built and run; iOS compiles and its unit tests pass, but the screens are not walked through by hand.

### Phase 6: Accounts and polish
Profile picker with an optional 4-digit household PIN (not security); kids mode (a local flag that
shows the server's parental limits read-only, the server enforces them); new-episode and new-movie
notifications (off by default; WorkManager on Android, `BGAppRefreshTask` on iOS); Settings (quality
cap, subtitle style, skipping and autoplay, PiP, tablet two-pane); profile page with Switch profile
and Sign out.
- _Decided_: the iOS mini player was dropped.
- **Baseline profile**: generated and committed on 2026-11-01 (`androidMobile/src/main/generated/baselineProfiles/baseline-prof.txt`, with R8 on for release). The `:benchmark` module regenerates it (`./gradlew :androidMobile:generateBaselineProfile`, needs a device signed in on the test server). `StartupBenchmark` has never been run and no numbers are recorded.
- The `benchmark` build type (`./gradlew :androidMobile:installBenchmark`) is the build to judge smoothness with, because the debug build is slow.
- **Debug and release are told apart** (2026-11-24): debug builds are `app.vibeyfin.debug` on both platforms and install next to release (`app.vibeyfin`); the app name is the same and a Debug label on the icon tells them apart.

- **System integration**: iOS has Now Playing in Control Center and on the lock screen (remote commands, live card, artwork) and PiP; Android has a `MediaSession` with a media notification and PiP. Background playback is out of scope.
- Owed: a phone pass on real devices (the simulators have no PiP and no HDR display).

### Phase 8: Seerr integration
Built from shared code and checked against the test server's Seerr; Android built, iOS compiled and
unit-tested only; no device pass yet.
- _Decided_: one Seerr address per Jellyfin server, a session per profile, silent Quick Connect sign-in (the app approves the code itself with the profile's token), and only the `connect.sid` cookie is kept, sealed in the token vault. Kids profiles get no Seerr. Status is shown in `ink` with an icon, never copper.
- Built: connect (Settings, Requests, Seerr), "Not in your library" search group, discover rows on Home (Trending, Popular movies, Popular shows, Coming soon), title pages for titles not in the library, requests with a season picker and 4K, cancel, My requests, opening the Jellyfin item for titles Seerr says are available, local failure states. Collection and studio pages (#97, #98) are closed.
- Open follow-ups: person page (#99), collection and studio on the title page (#96), request from an episode and request the remaining seasons of a partly requested show (#95). Admin actions, issues and the Seerr watchlist are left for later.

### Phase 10: Offline
Download an item's original file (movie, episode, season or show, per profile), offline playback through
the same native players, offline progress synced through the same pending-record table as Phase 2,
storage management, and offline states (the app opens on what is downloaded when the server is
unreachable, or Offline mode can be switched on). Download progress shows outside the app on iOS (#31).
Android is run on the emulator and iOS builds with its tests passing.
- Open question: quality selection for downloads. Jellyfin has no offline transcode as far as we know, so it only goes in if the OpenAPI spec shows a way.

### Playback engine on iOS
AVPlayer first, AetherEngine for what it can't play, chosen per title by the shared model; PGS subtitles
painted by the app; the item screen says how a title will play. The PoC is finished, VLCKit was dropped
(#26), and playback performs well. Behaviour and limits are in `docs/ios-playback.md`.

## In progress

### Phase 7: Customisation
Make the app the user's own: Home rows, card and hero looks, theme and player behaviour are settings,
kept per profile, and the designed experience stays the default (umbrella issue #16).

Built so far:
- Per-profile settings and the Settings screens (Phase 6), one definition per profile setting (#65); Settings regrouped and searchable; reset on the Player, Subtitle style, Featured, Home rows (and each row), Tabs, Title pages, Library and search, Downloads and Notifications pages, and for everything (#16).
- Themes (#15, #16): twelve fixed themes (VibeyFin, true black, is the default; Cinematic, Midnight, Crimson, Dusk, Forest, Rosé, Ocean, Gold, Lavender, Citrus, Sunset), each with a generated high-contrast variant, picked per profile and applied live; the launch uses the last profile's theme. _Decided_: dark only, white the only action colour; no light theme, dynamic colour, custom themes or colour picker.
- Home hero as a carousel of 1 to 5 titles, or off (#17), and its source, height and pace (#16); a Home setting to leave watched titles out of rows (#83); default audio and subtitle language (#28); skeleton shimmer follows Reduce Motion (#80); a language setting with translations through Weblate (#27).
- Home rows (#16): reorder, hide and rename every row, Seerr's rows one by one, chosen genres; each row's page with a live preview sets its artwork, card size, item count, "See all" density and the marks its cards show. Home with every row hidden says where to show them again.
- Navigation (#16): choose, order and hide the tabs (Home stays), and the start tab.
- Library and search (#16): posters or a list and poster size; the filter Search opens on; search history and Seerr results on or off.
- Title pages (#16): reorder and hide a title page's sections; which ratings the facts show.
- Player (#16): default speed and the speeds offered, how to seek, autoplay with its countdown and timing, resume rewind, how long the controls stay, time left, resize mode, scrub previews, more subtitle style.
- Notifications (#16): how often to check for new titles, per profile; the most frequent profile sets the pace.
- Guardrails (#16): `docs/design/guardrails.md` reconciled, the old limits are the profile's defaults; large text, contrast and screen readers covered.

Still to do:
- [ ] Reset a single option, and a reset on the Theme page.
- [ ] User-defined Home rows saved from filter combinations (#24).
- [ ] Default download quality (#148).
- [ ] Settings that travel: copy from another profile, export and import (skipped in #16). **Open question:** also sync through Jellyfin's per-client `DisplayPreferences`, or keep everything on the device.
- [ ] Person pages: reorder or hide their rows (not wanted yet).

_Exit: reorder and hide Home rows, add a row from a genre, change how its cards look, see one setting differ between two profiles, and reset it all to the defaults._

## Planned

### Phase 9: Seerr-based recommendations
"Because you watched" rows without a backend of our own. _Depends on Phase 2 and Phase 8._
- [ ] Seeds from recent finished titles, mapped to TMDB ids through `ProviderIds`.
- [ ] "Because you watched" rows from `/movie/{id}/recommendations` and `/tv/{id}/recommendations`, topped up with `/similar`; no repeats, nothing already watched or requested.
- [ ] Every recommendation is one tap from an action: it plays or opens in Jellyfin, or can be requested.
- [ ] Trending and genre rows from `/discover/...`, and the user's Seerr watchlist.
- [ ] "Not interested": **open question** whether Seerr's blocklist works (it may need extra permissions) or it stays on the device.
- [ ] Cache the composed rows and refresh in the background.

### Phase 11: TV apps (Android TV, Apple TV)
Level 1 is issue #123 (umbrella #18). The earlier per-screen TV issues (#113 to #122) are closed. A household signs in with the phone (Quick Connect), picks a profile, browses and plays a title on both platforms at once.
- [x] Android TV app (`androidTv`), with the theme and brand font in `androidShared`.
- [x] Apple TV app (`tvOS`): tvOS targets in `shared` with the Apple code in `appleMain`, and `appleShared` for the engines, theme and helpers.
- [x] A `tv` strings layer with remote-friendly wording (after #111, which is done).
- [x] Core loop on Android TV: connect and sign in (Quick Connect with a QR code), Who's watching, Home with the hero carousel, Detail, a category page with filters, and the player. Driven on a real device.
- [ ] Core loop on Apple TV: the same screens are built and compile, but have not been run on a simulator or an Apple TV yet.
- [ ] Open on both: opening a cast member and a collection from Detail, Skip intro and Up next prompts, a media session for the Android player.
- Out of scope for level 1: skip intro, Up next, trickplay, frame-rate and HDR matching, passthrough, version picker, Top Shelf and Watch Next (#41), voice search, Live TV, music, downloads, PiP and notifications.
- Designs come from the TV mockups in the VibeyFin design system artifact and must exist before work starts.

## Open work from GitHub issues

| Issue | What                                                               | Phase / area       |
|-------|--------------------------------------------------------------------|--------------------|
| #142  | Trickplay scrub preview squashed, small and slow (all platforms)   | Player (bug)       |
| #131  | Series detail: Play says S1 E0 while Specials is selected          | Browse (bug)       |
| #130  | Search: People results oversized and misaligned                    | Browse (bug)       |
| #123  | TV apps, level 1                                                   | Phase 11           |
| #99   | Seerr: actor page                                                  | Phase 8 follow-up  |
| #96   | Seerr: collection and studio on the title page                     | Phase 8 follow-up  |
| #95   | Seerr: request from an episode, request remaining seasons          | Phase 8 follow-up  |
| #50   | Pre-release: screenshots, promo images, README cleanup, Reddit post| Release            |
| #48   | Cast to Chromecast and Google TV                                   | Backlog            |
| #41   | Google TV: Continue watching row integration                       | Phase 11 later     |
| #24   | Custom user rows from saved filters                                | Phase 7            |
| #22   | Separate admin app for Jellyfin administrators                     | Backlog            |
| #21   | iOS performance check                                              | Quality            |
| #18   | TV apps umbrella                                                   | Phase 11           |
| #16   | Customisation umbrella                                             | Phase 7            |

## Backlog: advanced playback _(gated on demand)_

Not scheduled. Each item waits for real demand, and its limit is written down so it isn't promised by accident.
- [ ] Subtitle delay: neither Media3 nor AVPlayer has a built-in setting, so it means custom rendering; a subtitle burned into the picture (every subtitle on iOS today) can't be delayed.
- [ ] Audio delay: the same, no built-in setting in either player.
- [ ] Decoder selection: Android only (`MediaCodecSelector`); iOS has no equivalent.
- [ ] Software-decode fallback: a heavy dependency (and licence), and the server's transcode already covers the case.

## Cross-cutting

- **Performance**: cache composed Home rows and load progressively. Android Home load order was checked in #20; the iOS check is #21.
- **Five states**: every screen has loading, empty, offline, error and locked states, with copy in `Strings` and `LoadMessages`. Loading is a skeleton, not a spinner (spinners only for an action in progress and in the player). Part of every phase's definition of done.
- **Optimistic writes**: see Phase 2.
- **Seerr is optional**: no Seerr screen, row or setting appears until one is connected, and a Seerr failure only affects its own rows.
- **Observability**: propagate a request or correlation id end to end.
- **Testing**: contract tests against the Jellyfin API and integration tests for the beacon lifecycle; every feature runs against the test server (`docs/test-server.md`) and adds the fixtures it needs.
