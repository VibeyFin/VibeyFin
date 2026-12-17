# Devices

What VibeyFin is designed for, how the mockups are named and grouped, and what is still missing per device. TV level 1 has mockups that are waiting for approval; the TV rules below are still a draft.

## Device targets

| Device | iOS family | Android family | Input | Width class | Status |
| --- | --- | --- | --- | --- | --- |
| Phone | **iOS** — iPhone (SwiftUI) | **Android mobile** (Compose M3) | Touch | compact | Designed |
| Tablet | **iPadOS** — iPad (SwiftUI) | **Android tablet**, foldables open (Compose M3) | Touch, pointer, keyboard | regular / medium–expanded | Designed: Home, Detail, Player, Settings, Search, Sign-in |
| TV | tvOS — Apple TV | Android TV / Google TV | Remote, focus | 10-foot | Level 1 mockups, in review |

The device follows the **width class**, not the hardware: an iPad in Split View at compact width, or a folded phone, uses the phone layout; an unfolded foldable uses the tablet layout.

## How the mockups are organized

- **Screens** are grouped per feature — **Screens · Home**, **Screens · Detail**, **Screens · Player**, **Screens · Settings**, **Screens · Sign-in** — and named `<Feature>[<Variant>]<Device>`: `HomePhone`, `CategoryPagePhone`, `HomeTablet`, `DetailMoviePhone`, `DetailSeriesPhone`, `DetailTablet`, `PlayerPhone`, `PlayerTablet`, `SettingsPhone`, `SettingsTablet`. A new device is a new card in the same group: `HomeTablet`, later `HomeTV`.
- Each screen card holds one device for both platform families; the page's picker chooses which one you see — **iOS / iPadOS** shows the iPhone or iPad mockup, **Android mobile / tablet** the Android one. TV cards (`…TV`) have their own entries, **tvOS** and **Android TV**, and show only there; the picker does not remove rows, so the others show a one-line note. The header names the device first ("iPadOS · iPad · SwiftUI", "Android tablet · Compose M3"); the card's subtitle starts with the device class.
- **Components · …** (Actions, Cards, Layout, Navigation, Playback, Status) are the building blocks. They are device-agnostic and previewed at phone size; when a component changes per device, its README says how (sizes, layout), and a screen card shows it in place.
- In previews, `Platform` takes `device` (`phone`, `tablet`; `tv`) and adds `data-device` and a `.vf-device-<device>` class, so device-specific styles hook in without new components.

## Coverage

| Feature | Phone (iOS · Android mobile) | Tablet (iPadOS · Android tablet) | TV |
| --- | --- | --- | --- |
| Home | `HomePhone`, `CategoryPagePhone` | `HomeTablet` | `HomeTV`, `CategoryPageTV` |
| Detail | `DetailMoviePhone`, `DetailSeriesPhone` | `DetailTablet` (movie; series follows the same layout) | `DetailTV` |
| Player | `PlayerPhone` | `PlayerTablet` | `PlayerTV` |
| Settings | `SettingsPhone` | `SettingsTablet` (two panes) | Planned |
| Search | `SearchResultsPhone` | `SearchResultsTablet` | Level 4 |
| Sign-in | `SignInFlow`, `ServersPhone`, `AddServerPhone`, `WhoIsWatchingPhone`, `SignInSheetPhone`, `QuickConnectPhone` | `SignInTablet` | `AddServerTV`, `WhoIsWatchingTV`, `SignInTV`, `PinTV` |
| Launch and app icon | `SplashPhone` | Not yet | `LaunchTV` |
| Focus and selection | Not applicable | Not applicable | `FocusTV` |
| Library, Downloads | Not yet | Not yet | Planned (no Downloads on TV) |

## Tablet rules (today)

- Margins `space-5` on Android tablet and 20 on iPad; posters 140 (medium) / 168 (expanded).
- Navigation: iPad uses the system tab bar at the top (`.sidebarAdaptable`); Android tablet uses the same floating bottom bar as phones, centred (see **Android**).
- The player opens landscape on tablets as on phones (see **guardrails.md**, Playback); rows show more cards, never bigger artwork ratios.

## TV

Design it as its own device, not a stretched tablet. Each TV screen is a card in its feature group (`HomeTV`, `DetailTV`, `PlayerTV`), and the `tv` column fills in the table above. Each card's README says where focus starts, how it moves, what Back / Menu does and which states the screen has.

- **Focus, not touch.** Everything reachable with the remote's directional input, one clearly focused item at all times. Quick actions come from a focused Options button, never a long press.
- **Safe area.** tvOS: 60pt top and bottom, 80pt left and right on the 1920 × 1080 canvas. Android TV: 27dp top and bottom, 48dp left and right.
- **Navigation.** Level 1 has no navigation bar: Home with a profile button (switch profile, sign out, change server). A bar comes when there are more destinations. No Downloads destination.
- **No on-screen Back.** Both remotes have a Back / Menu button.
- **Search** comes in level 4, with voice search.
- **Home.** The backdrop, title and synopsis follow the focused card after focus has rested on it for about 300 ms, with a crossfade (none under Reduce Motion). The synopsis is three lines at most. Nothing else moves on its own.
- **Artwork text** is `ink` on a `scrim` that covers the whole text column.
- **Type.** The `tvos-*` styles (points on the 1920 × 1080 canvas) and `androidtv-*` styles (sp on the 960 × 540 dp canvas) in `tokens.json`.
- **Themes.** TV draws the `ios` and `android` values. The few `androidtv` colour values copy `android`, tvOS has none of its own, and no colour has been checked on a TV.
- **Shared.** The Kotlin Multiplatform core, UX guardrails, artwork rules and voice apply unchanged.

### Focus and selection

Focus is where the remote is; selection is what is chosen. They never look alike. See `FocusTV`.

| State | Apple TV | Android TV |
| --- | --- | --- |
| Unfocused | grey (`surface-3`), the primary button too | `surface-3`; the primary button is `action` |
| Focused | white fill, black label, lift (posters: lift only) | outline and scale |
| Selected | tick and `spark-soft` | tick and `spark-soft` |
| Focused and selected | white fill, black label, tick | `spark-soft`, tick, outline and scale |

The primary button is first and has focus when its screen opens.

### Player

One custom player on each platform, for every file. The scrubber takes focus when the controls appear; audio and subtitles open in a side panel (on Apple TV also by swiping down). With the controls hidden, select pauses and shows them, and left and right skip. Back closes the panel, then the controls, then the player. Skip intro, Up next and Still watching are drawn on `PlayerTV` and built in level 3.
