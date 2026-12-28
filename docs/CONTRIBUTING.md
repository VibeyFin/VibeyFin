# Contributing to VibeyFin

Thanks for helping. This page covers building, testing and releasing. The project's conventions, product
decisions and architecture rules are in [`CLAUDE.md`](../CLAUDE.md); read it before a larger change. Bugs and
ideas go in [GitHub Issues](https://github.com/VibeyFin/VibeyFin/issues/new/choose).

## Project layout

| Module        | What it is                                                                                                                                                               |
|---------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `shared/`     | The Kotlin Multiplatform library: API client, storage, repositories, connection and session handling, and the ViewModels with their UI state. Logic only, no UI toolkit. |
| `androidMobile/` | The Android app: Compose screens, navigation, theme, Activity and manifest.                                                                                              |
| `androidShared/` | Theme tokens, brand font, launcher icon and locale list for both Android apps.                                                                                   |
| `androidTv/`  | The Android TV app (Compose for TV).                                                                                                                                      |
| `tvOS/`       | The Apple TV app (SwiftUI).                                                                                                                                               |
| `appleShared/` | Swift compiled into both Apple apps: player engines, theme, artwork loading.                                                                                             |
| `iOS/`        | The iOS app: SwiftUI screens, reading shared state through the Kotlin facades in `shared/src/appleMain`.                                                                   |
| `docs/`       | The [roadmap](ROADMAP.md), the [design system](design/brand.md), the [test server](test-server.md) and these guides.                                                      |
| `design/`     | Design tokens, logos and the promo artwork (`design/promo/`).                                                                                                            |
| `site/`       | The project site, [vibeyfin.github.io/VibeyFin](https://vibeyfin.github.io/VibeyFin/), published by GitHub Pages.                                                                                       |
| `scripts/`    | Design drift and language checks, screenshot capture and a disposable local Jellyfin for testing (`scripts/test-server/`).                                              |

Targets are `androidTarget`, `iosArm64`, `iosSimulatorArm64`, `tvosArm64` and `tvosSimulatorArm64`. The Android application ID and iOS bundle ID are
`app.vibeyfin` (`app.vibeyfin.debug` for debug builds, so both can be installed side by side). Android needs API 26
or newer (compile SDK 37.1, target SDK 37); iOS, iPadOS and tvOS need 18 or newer.

## Requirements

- JDK 17 or newer (Android Studio's bundled JDK works).
- Android Studio with the Android SDK, to build and run the Android app.
- Xcode 27 on a Mac, to build and run the iOS app.
- A Jellyfin 10.10+ server. Development is tested against the local test server
  ([`docs/test-server.md`](test-server.md)), which runs Jellyfin 12.

## Build and run

Android:

```sh
./gradlew :androidMobile:assembleDebug     # build
./gradlew :androidMobile:installDebug      # install on the connected device or emulator
./gradlew :androidTv:installDebug          # the TV app, on a TV device or emulator
```

iOS: open `VibeyFin.xcodeproj` in Xcode and run. Xcode builds the shared framework itself
(`./gradlew :shared:embedAndSignAppleFrameworkForXcode`). To run on a device, put `TEAM_ID=<your team>` in
`Configuration/Local.xcconfig` (git-ignored); the simulator doesn't need it.
The Apple TV app is the `VibeyFin-tvOS` scheme of the same project.

## Tests

```sh
./gradlew :shared:testAndroidHostTest          # the shared tests on the JVM
./gradlew :shared:connectedAndroidDeviceTest   # the platform tests (Keystore vault, discovery, wiring) on a device or emulator
./gradlew :shared:iosSimulatorArm64Test        # the shared tests on the iOS simulator (needs Xcode)
./gradlew :shared:allTests                     # the shared tests on every target (needs Xcode)
xcodebuild test -project VibeyFin.xcodeproj -scheme VibeyFin-iOS \
  -destination 'platform=iOS Simulator,name=iPhone 18 Pro'   # the Swift unit tests in iOS/Tests/
```

The shared tests use real repositories over an in-memory database and a fake Jellyfin network (Ktor `MockEngine`).
Without Xcode, check that the shared code still compiles for iOS with
`./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:compileTestKotlinIosSimulatorArm64 :shared:compileKotlinIosArm64`.

A change that touches the Jellyfin API or the player is also checked against the local test server
([`docs/test-server.md`](test-server.md)).

## Lint

```sh
./gradlew ktlintCheck detekt     # Kotlin; rules in .editorconfig and config/detekt/
swiftlint lint --strict          # Swift; rules in .swiftlint.yml
./gradlew generateThemes         # regenerates the theme files from design/tokens.json; commit the result
```

There are no baselines: fix the finding.

## CI and releases

- **CI** (`.github/workflows/pr.yml`) runs on every pull request and every push to `main`: ktlint and detekt, the
  generated theme files, the language lists, SwiftLint, the shared and Android unit tests with a debug build on
  Ubuntu, and the shared iOS tests with `xcodebuild test` on macOS. `main` is protected: these checks must pass
  before a pull request merges.
- **Releases** are made by pushing a tag: `git tag v0.2.0 && git push origin v0.2.0`.
  `.github/workflows/release.yml` runs the tests, builds a signed release APK and publishes it as a GitHub release.
  A tag with a suffix (`v0.2.0-beta.1`) is a pre-release. The version name comes from the tag and the version code
  from the run number.
- **The site** (`.github/workflows/pages.yml`) publishes `site/` and `docs/images/` to GitHub Pages on every push
  to `main` that changes them. `scripts/site.sh --serve` builds the same site and serves it on localhost; to
  publish another branch, run the workflow on it (`gh workflow run pages.yml --ref <branch>`) after adding that
  branch to the `github-pages` environment's deployment branches.

## Signing

Release signing needs four repository secrets: `RELEASE_KEYSTORE_BASE64` (the keystore, base64-encoded),
`RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD`. Without the keystore the release build
is unsigned, so local `assembleRelease` output won't install. Keep the keystore and its passwords backed up: losing
them means updates can't install over existing installs.

A release APK and a debug build share one package name but are signed with different keys, so installing one over
the other fails until the first is uninstalled.

## Screenshots and promo images

The README and the site use screenshots of the apps in the default VibeyFin theme, taken against the test server's
showcase library (Blender open movies with CC BY artwork, so nothing personal shows):

```sh
scripts/test-server/start.sh && scripts/test-server/seed-userdata.sh   # then sign in as "showcase"
scripts/screenshots/capture.sh android phone    # or: android tablet, ios phone, ios tablet
```

The script sets a clean status bar, walks the screens in `scripts/screenshots/screens.tsv` one at a time and writes
WebP files to `docs/images/screenshots/<platform>-<device>/`. Commit them.

The banner and the social preview are SVG in `design/promo/`; after changing one, render the PNGs with
`scripts/render-promo.sh` (needs `rsvg-convert`, from `brew install librsvg`). The social preview is also uploaded
by hand in the repository settings (Settings › General › Social preview).

## Translating

The apps are translated on [Weblate](https://translate.lore-le.ch/engage/vibeyfin/). The workflow, the rules for
placeholders and plurals, and how to add a language or change English text are in
[`translating.md`](translating.md). Don't edit `shared/strings/<set>/*.json` by hand, except `en.json`, the source
text.

By contributing a translation or code you agree that it is released under the project's licence,
[MPL-2.0](../LICENSE).

## Commits and pull requests

- Small commits, with the message `task|fix|feat|chore: <short message>` on one line.
- Pull requests target `main` and fill in the template. Link the issue they close.
- New user-facing text goes in `Strings` and `shared/strings/<set>/en.json` first; screens hold no string literals.
- A UI change comes with a mockup in the design system (see `CLAUDE.md`).
