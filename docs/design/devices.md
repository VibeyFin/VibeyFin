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

### TV do's and don'ts

Gathered from the Android TV layout guide, Apple's tvOS layout guidance and a look at how Netflix lays out its TV Home.

- **Do** keep text and controls inside the safe area and let backgrounds and artwork run full-bleed behind it. **Don't** clip a backdrop to the safe area.
- **Do** use 16:9, 1:1 or 2:3 cards. **Don't** invent other ratios for a row.
- **Do** leave room for a focused card to grow: a row's vertical padding and a grid's gaps are that room. **Don't** let a focused card cover its neighbours' titles or the row title above.
- **Do** let the next card peek in at the trailing edge of a row, and put the first card on the safe margin. **Don't** end a row inside the safe area; it reads as a cut-off row.
- **Do** give each direction one purpose: left and right move along a row, up and down move between rows. **Don't** make a row both scroll and jump on the same direction.
- **Do** remember where focus was when a screen is entered again (Back from a title lands on the card, button or poster that opened it, with the list scrolled as it was). **Don't** reset it to the first item.
- **Do** keep focus on something at all times: after navigation, Back, a data load, a closing panel or a filter change, put it on a sensible element. **Don't** leave a screen where Up, Down or Select do nothing.
- **Do** move focus Up to the first item of a scroller and scroll the container fully to its start, so the whole header, logo, facts, filter row, hero or top bar is visible. **Don't** leave the header cut off above.
- **Do** scroll the least that shows the whole focused row (title, cards, captions, ring and the 1.06 scale) with the same margin on both sides, and make Down then Up return to the same column and scroll position. **Don't** leave a card partly hidden or a sliver of the neighbouring row under a fixed bar.
- **Do** let Back (Menu) leave a pushed screen in one press, after closing an open panel or the player controls first. **Don't** let a Back press clear focus or do nothing.
- **Do** put `canFocus = false` on a page only while a modal covers it. **Don't** keep a `canFocus = true` property on a page that holds a lazy list or grid; it breaks the Down search into it.
- **Do** keep body and meta text at 24 pt (or 24 px at 1080p) or larger; the `tvos-*` and `androidtv-*` styles already do. **Don't** shrink text to fit; wrap to two lines or end it with an ellipsis.
- **Do** keep one primary action per screen, focused first. **Don't** put pure white over a large area; the white `action` fill is for buttons only.
- **Do** make Back (or Menu) always leave the screen the way it came. **Don't** add an on-screen Back button.
- **Don't** autoplay or move anything that is not focused on. Netflix's 2025 TV redesign dropped the selected title filling the top half of the screen; ours keeps one calm backdrop that follows focus.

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
