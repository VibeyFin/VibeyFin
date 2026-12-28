## What changes

<!-- One or two sentences, in user terms. Link the issue: Closes #123 -->

## How it was checked

- [ ] `./gradlew ktlintCheck detekt` and `swiftlint lint --strict`
- [ ] `./gradlew :shared:allTests` (or `:shared:testAndroidHostTest` without Xcode) and `:androidMobile:assembleDebug`
- [ ] `xcodebuild test` on the iOS simulator, when iOS or shared code changed
- [ ] Checked against the local test server (`docs/test-server.md`), when it touches the Jellyfin API or the player
- [ ] New text is in `Strings` and `shared/strings/<set>/en.json`
- [ ] The design system mockup is updated, for a UI change

## Screenshots

<!-- Android and iOS where they differ. -->
