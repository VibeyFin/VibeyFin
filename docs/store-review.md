# Store review

What to enter in App Store Connect and Play Console, and why the app declares what it does. The privacy policy is `PRIVACY.md`, linked in the app (Settings › Advanced › Privacy policy) and from both listings:
`https://github.com/VibeyFin/VibeyFin/blob/main/PRIVACY.md`.

## App Review notes (App Store Connect)

VibeyFin is a client for a self-hosted Jellyfin media server; it has no content of its own. To review it, add the public demo server:

- Server: `https://demo.jellyfin.org/stable`
- User: `demo`, password empty

Why the app declares what it does:

- **`NSAllowsArbitraryLoads`**: Jellyfin servers usually sit on a LAN at `http://host:8096` and the user types the address, so it can't be listed up front.
- **`UIFileSharingEnabled`**: downloads for offline viewing are kept in the Documents folder, which the Files app shows.
- **Encryption**: `ITSAppUsesNonExemptEncryption` is false; the app uses only the system's HTTPS and Keychain.
- **Privacy manifest**: `iosApp/iosApp/PrivacyInfo.xcprivacy` declares the required-reason APIs (boot time, disk space, file timestamps) and no tracking or collected data.

## Privacy answers

- App Store privacy labels: Data Not Collected. No tracking.
- Play Data Safety: no data collected or shared; data is encrypted in transit when the server uses HTTPS; users can delete data by signing out or uninstalling.

## Play Console declarations

- Foreground service type `dataSync`: offline downloads run as a foreground service of WorkManager with a progress notification. The declaration needs a short video of starting a download and the notification.
- `POST_NOTIFICATIONS` is declared once: download progress and new-title notifications.

## Still manual

- Age rating questionnaires on both stores.
- Contact for support: GitHub issues, `https://github.com/VibeyFin/VibeyFin/issues`.
- Check sign-in with the demo server on a build before submitting.
