<p align="center">
  <a href="https://vibeyfin.github.io/VibeyFin/"><img src="docs/images/readme/hero.webp" alt="VibeyFin: your Jellyfin library, ready to binge. Home, a movie and a series on three phones" width="100%"></a>
</p>

<h1 align="center">VibeyFin</h1>

<p align="center">
  A fast, artwork-first <a href="https://jellyfin.org">Jellyfin</a> client, native on Android, iPhone and iPad,<br>
  with <a href="https://docs.seerr.dev">Seerr</a> requests built in. Free and open source.
</p>

<p align="center">
  <a href="https://github.com/VibeyFin/VibeyFin/releases"><img src="docs/images/badges/android-apk.png" alt="Download the APK for Android" height="52"></a>
  <a href="#install"><img src="docs/images/badges/testflight.png" alt="Join the beta on TestFlight (coming soon)" height="52"></a>
  <a href="#install"><img src="docs/images/badges/google-play.png" alt="Join the test on Google Play (coming soon)" height="52"></a>
</p>

<p align="center"><sub>TestFlight and Google Play testing open soon.</sub></p>

<p align="center">
  <b><a href="https://vibeyfin.github.io/VibeyFin/">Website</a></b>
  &nbsp;·&nbsp; <a href="#features">Features</a>
  &nbsp;·&nbsp; <a href="#screenshots">Screenshots</a>
  &nbsp;·&nbsp; <a href="#install">Install</a>
  &nbsp;·&nbsp; <a href="docs/ROADMAP.md">Roadmap</a>
  &nbsp;·&nbsp; <a href="https://translate.lore-le.ch/engage/vibeyfin/">Translate</a>
</p>

<p align="center">
  <a href="https://github.com/VibeyFin/VibeyFin/actions/workflows/pr.yml?query=branch%3Amain"><img alt="CI" src="https://img.shields.io/github/actions/workflow/status/VibeyFin/VibeyFin/pr.yml?branch=main&label=CI&style=flat-square&labelColor=161616"></a>
  <a href="https://github.com/VibeyFin/VibeyFin/releases"><img alt="Latest release" src="https://img.shields.io/github/v/release/VibeyFin/VibeyFin?include_prereleases&label=release&style=flat-square&labelColor=161616&color=2b2b2b"></a>
  <a href="LICENSE"><img alt="Licence: MPL-2.0" src="https://img.shields.io/github/license/VibeyFin/VibeyFin?label=licence&style=flat-square&labelColor=161616&color=2b2b2b"></a>
  <img alt="Platforms: Android, iOS, iPadOS" src="https://img.shields.io/badge/platforms-Android%20%7C%20iOS%20%7C%20iPadOS-2b2b2b?style=flat-square&labelColor=161616">
  <img alt="Kotlin version" src="https://img.shields.io/badge/dynamic/toml?url=https%3A%2F%2Fraw.githubusercontent.com%2FVibeyFin%2FVibeyFin%2Fmain%2Fgradle%2Flibs.versions.toml&query=%24.versions.kotlin&label=Kotlin&style=flat-square&labelColor=161616&color=2b2b2b&logo=kotlin&logoColor=e9e9e9">
</p>

## Features

<p align="center">
  <img src="docs/images/readme/artwork.webp" alt="Artwork first, then straight to Play: a movie on Android and the Library on iPhone" width="100%">
</p>

**Feels like the big streaming apps.** A featured title on Home, rows of posters, Continue watching and Next up. Title pages lead with the artwork.

<p align="center">
  <img src="docs/images/readme/player.webp" alt="A player that gets out of the way: a preview image above the scrubber on an Android tablet" width="100%">
</p>

**Plays almost anything.** Direct play where the device can, a transcode where it can't, and on iOS an FFmpeg engine for MKV, AV1, DTS, TrueHD and the rest. Skip intro and credits, scrub previews, playback speed, picture-in-picture, and Chromecast on Android.

<p align="center">
  <img src="docs/images/readme/screens.webp" alt="At home on tablets and foldables: Home on an iPad and on an open Android foldable" width="100%">
</p>

**Native on every device.** SwiftUI on iPhone and iPad, Jetpack Compose with Material 3 on Android, over one shared Kotlin core. Layouts follow a foldable, the iPhone Duo included, from closed to fully open.

<p align="center">
  <img src="docs/images/readme/yours.webp" alt="A profile for everyone, a look of their own: Who's watching? and the theme settings on Android" width="100%">
</p>

**Yours to tune.** Twelve themes, quality, subtitles, Home rows and more, set per profile.

### And the rest

| | |
| --- | --- |
| **Sign in once** | Profiles keep their session until the server ends it. Passwords are never stored; tokens are encrypted on the device. |
| **PINs and Kids profiles** | Lock a profile with a PIN. Kids profiles follow the server's parental limits. |
| **Downloads** | Save a movie, an episode, a season or a whole show and watch it offline. |
| **Requests with Seerr** | Ask for movies and shows that aren't in your library, without leaving the app. |

The full list, area by area, is in the [roadmap](docs/ROADMAP.md#what-works-today).

## Install

| | |
| --- | --- |
| **Android** | Download the APK from the [latest release](https://github.com/VibeyFin/VibeyFin/releases) and open it on your phone, tablet or foldable. Later releases install over it. A Google Play test track is coming. |
| **iPhone and iPad** | A TestFlight beta is coming. Until then, build it from source with Xcode ([`docs/CONTRIBUTING.md`](docs/CONTRIBUTING.md)). |

## Requirements

- A [Jellyfin](https://jellyfin.org) server, version 10.10 or newer. For skip intro, the server needs a segment
  plugin (Intro Skipper or Chapter Segments Provider).
- Android 8.0 or newer, or iOS and iPadOS 18 or newer.
- [Seerr](https://docs.seerr.dev) is optional. Request features stay hidden until one is connected.

## Screenshots

Every device, in the default theme. Open one to look around.

<details>
<summary><b>Android phone</b></summary>
<p align="center">
  <img src="docs/images/screenshots/android-phone/02-home.webp" alt="Home on Android: a featured title above Continue watching and My List" width="19%">
  <img src="docs/images/screenshots/android-phone/03-movie.webp" alt="A movie's page on Android with Resume, the plot and More like this" width="19%">
  <img src="docs/images/screenshots/android-phone/04-series.webp" alt="A series on Android with its seasons and episodes" width="19%">
  <img src="docs/images/screenshots/android-phone/05-library.webp" alt="The Library on Android: a grid of movie and show posters" width="19%">
  <img src="docs/images/screenshots/android-phone/06-search.webp" alt="Search on Android with results as you type" width="19%">
</p>
</details>

<details>
<summary><b>iPhone</b></summary>
<p align="center">
  <img src="docs/images/screenshots/ios-phone/02-home.webp" alt="Home on iPhone: a featured title above Continue Watching and My List" width="19%">
  <img src="docs/images/screenshots/ios-phone/03-movie.webp" alt="A movie's page on iPhone with Resume, the plot and More like this" width="19%">
  <img src="docs/images/screenshots/ios-phone/04-series.webp" alt="A series on iPhone with its seasons and episodes" width="19%">
  <img src="docs/images/screenshots/ios-phone/05-library.webp" alt="The Library on iPhone: a grid of movie and show posters" width="19%">
  <img src="docs/images/screenshots/ios-phone/06-search.webp" alt="Search on iPhone with results as you type" width="19%">
</p>
</details>

<details>
<summary><b>iPad</b></summary>
<p align="center">
  <img src="docs/images/screenshots/ios-tablet/02-home.webp" alt="Home on iPad with the tab bar at the top" width="49%">
  <img src="docs/images/screenshots/ios-tablet/03-movie.webp" alt="A movie's page on iPad" width="49%">
  <img src="docs/images/screenshots/ios-tablet/01-whos-watching.webp" alt="Who's Watching? on iPad" width="49%">
  <img src="docs/images/screenshots/ios-tablet/05-library.webp" alt="The Library on iPad" width="49%">
</p>
</details>

<details>
<summary><b>iPhone Duo</b></summary>
<p align="center">
  <img src="docs/images/screenshots/ios-duo/02-home.webp" alt="Home on an open iPhone Duo with the tab bar at the side" width="38%">
  <img src="docs/images/screenshots/ios-duo/03-movie.webp" alt="A movie's page on an open iPhone Duo" width="38%">
  <img src="docs/images/screenshots/ios-duo/13-cover-home.webp" alt="Home on the iPhone Duo's cover screen when it is closed" width="18%">
</p>
</details>

<details>
<summary><b>Android tablet</b></summary>
<p align="center">
  <img src="docs/images/screenshots/android-tablet/02-home.webp" alt="Home on an Android tablet" width="49%">
  <img src="docs/images/screenshots/android-tablet/03-movie.webp" alt="A movie's page on an Android tablet" width="49%">
  <img src="docs/images/screenshots/android-tablet/04-series.webp" alt="A series on an Android tablet with its episodes" width="49%">
  <img src="docs/images/screenshots/android-tablet/05-library.webp" alt="The Library on an Android tablet" width="49%">
</p>
</details>

<details>
<summary><b>Android foldable</b></summary>
<p align="center">
  <img src="docs/images/screenshots/android-fold/02-home.webp" alt="Home on an open foldable" width="38%">
  <img src="docs/images/screenshots/android-fold/03-movie.webp" alt="A movie's page on an open foldable" width="38%">
  <img src="docs/images/screenshots/android-fold/13-cover-home.webp" alt="Home on the foldable's cover screen when it is closed" width="18%">
</p>
</details>

<details>
<summary><b>Player</b></summary>
<p align="center">
  <img src="docs/images/screenshots/ios-phone/09-player.webp" alt="The player on iPhone with its controls" width="49%">
  <img src="docs/images/screenshots/android-phone/10-skip-intro.webp" alt="Skip intro in the player on Android" width="49%">
  <img src="docs/images/screenshots/android-tablet/11-trickplay.webp" alt="A preview image above the scrubber while seeking on an Android tablet" width="49%">
  <img src="docs/images/screenshots/ios-phone/10-skip-intro.webp" alt="Skip Intro in the player on iPhone" width="49%">
  <img src="docs/images/screenshots/ios-duo/09-player.webp" alt="The player on an open iPhone Duo with Skip Credits" width="49%">
  <img src="docs/images/screenshots/ios-tablet/10-skip-credits.webp" alt="Skip Credits in the player on iPad" width="49%">
</p>
</details>

<details>
<summary><b>Store screenshots</b></summary>

Store listings are on the way. These are rendered from [`design/store/`](design/store) with `scripts/render-store.sh`.

**Google Play: phone**

<p align="center">
  <img src="design/store/android-phone/01.jpg" alt="Your library, ready to binge" width="16%">
  <img src="design/store/android-phone/02.jpg" alt="Who's watching?" width="16%">
  <img src="design/store/android-phone/03.jpg" alt="Straight to Play" width="16%">
  <img src="design/store/android-phone/04.jpg" alt="Skip the intro" width="16%">
  <img src="design/store/android-phone/05.jpg" alt="Tablets and foldables, too" width="16%">
  <img src="design/store/android-phone/06.jpg" alt="Make it yours" width="16%">
</p>

**App Store: iPhone**

<p align="center">
  <img src="design/store/ios-phone/01.jpg" alt="Your library, ready to binge" width="19%">
  <img src="design/store/ios-phone/02.jpg" alt="Who's watching?" width="19%">
  <img src="design/store/ios-phone/03.jpg" alt="Straight to Play" width="19%">
  <img src="design/store/ios-phone/04.jpg" alt="Skip the intro" width="19%">
  <img src="design/store/ios-phone/05.jpg" alt="iPad and foldables, too" width="19%">
</p>

**Google Play: tablet**

<p align="center">
  <img src="design/store/android-tablet/01.jpg" alt="Your library, ready to binge, on an Android tablet" width="49%">
  <img src="design/store/android-tablet/02.jpg" alt="Straight to Play, on an Android tablet" width="49%">
  <img src="design/store/android-tablet/03.jpg" alt="A player that gets out of the way, on an Android tablet" width="49%">
  <img src="design/store/android-tablet/04.jpg" alt="Who's watching?, on an Android tablet" width="49%">
  <img src="design/store/android-tablet/05.jpg" alt="Foldables, too" width="49%">
</p>

**App Store: iPad**

<p align="center">
  <img src="design/store/ios-tablet/01.jpg" alt="Your library, ready to binge, on iPad" width="49%">
  <img src="design/store/ios-tablet/02.jpg" alt="Straight to Play, on iPad" width="49%">
  <img src="design/store/ios-tablet/03.jpg" alt="Skip the credits, on iPad" width="49%">
  <img src="design/store/ios-tablet/04.jpg" alt="Who's watching?, on iPad" width="49%">
  <img src="design/store/ios-tablet/05.jpg" alt="Your whole library, on iPad" width="49%">
</p>

</details>

## Status and known limitations

VibeyFin is in beta. Android is the most tested; the iOS app builds and its tests pass, but fewer of its screens
have been walked through by hand.

- No real-device pass yet: testing has been on emulators and simulators, so real HDR output is unverified.
- No iOS build to install (App Store or TestFlight) yet.
- Customisation of Home rows and tabs is still in progress; Seerr-based recommendations and TV apps are planned.
- Translations are in progress.

Where it's going is in the [roadmap](docs/ROADMAP.md). Found a bug? [Open an issue](https://github.com/VibeyFin/VibeyFin/issues/new/choose).

## Translating

[![Translation status](https://translate.lore-le.ch/widget/vibeyfin/multi-auto.svg)](https://translate.lore-le.ch/engage/vibeyfin/)

VibeyFin is translated on [Weblate](https://translate.lore-le.ch/engage/vibeyfin/). You don't need to know Kotlin,
Swift or Git: sign in, pick your language and start translating. One set of strings feeds both apps. The guidelines
are in [`docs/translating.md`](docs/translating.md).

## Contributing

Building, testing, linting, CI, releases and signing are in [`docs/CONTRIBUTING.md`](docs/CONTRIBUTING.md). The
project's conventions and architecture are in [`CLAUDE.md`](CLAUDE.md).

## Support VibeyFin

VibeyFin is free and open source. If it's useful to you, you can support its development:

<p>
  <a href="https://ko-fi.com/vibeyfin"><img alt="Support on Ko-fi" src="https://img.shields.io/badge/Support%20on%20Ko--fi-161616?style=for-the-badge&logo=kofi&logoColor=e9e9e9"></a>
  <a href="https://buymeacoffee.com/vibeyfin"><img alt="Buy me a coffee" src="https://img.shields.io/badge/Buy%20me%20a%20coffee-161616?style=for-the-badge&logo=buymeacoffee&logoColor=e9e9e9"></a>
</p>

## Star history

<a href="https://star-history.com/#VibeyFin/VibeyFin&Date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=VibeyFin/VibeyFin&type=Date&theme=dark">
    <img alt="Star history of VibeyFin" src="https://api.star-history.com/svg?repos=VibeyFin/VibeyFin&type=Date">
  </picture>
</a>

## Licence and credits

VibeyFin is licensed under the [Mozilla Public License 2.0](LICENSE). The VibeyFin name and logo are not covered
by it.

- The Android build bundles Jellyfin's FFmpeg audio decoder (`org.jellyfin.media3:media3-ffmpeg-decoder`), which is
  GPL-3.0, so an Android APK that includes it is distributed under the GPL-3.0. MPL-2.0 is compatible with that.
- The iOS build uses [AetherEngine](https://github.com/superuser404notfound/AetherEngine) (LGPL-3.0 with an App
  Store exception) and dynamically linked FFmpeg (LGPL-2.1+).
- The wordmark is set in Archivo (SIL Open Font License).
- Screenshots show Blender Foundation open movies (Big Buck Bunny, Sintel, Caminandes and others), whose artwork is
  licensed CC BY.

Every third-party component and its licence is listed in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).

VibeyFin is an independent project. It is not affiliated with or endorsed by Jellyfin or Seerr.

More at [vibeyfin.github.io/VibeyFin](https://vibeyfin.github.io/VibeyFin/).
