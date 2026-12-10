# Store review

What to enter in App Store Connect and Play Console, and why the app declares what it does. The privacy policy is `PRIVACY.md`, linked in the app (Settings › Advanced › Privacy policy) and from both listings:
`https://github.com/VibeyFin/VibeyFin/blob/main/PRIVACY.md`.

## Review notes

Paste this into App Store Connect (App Review Information › Notes; iOS shows button labels in title case) and, shortened to 500 characters, into Play Console (App content › Sign-in details).

```text
VibeyFin is a client for Jellyfin, a free, self-hosted media server. It has no accounts or content of its own. Users connect it to their own server, so reviewing it needs a server.

Test server (public Jellyfin demo)
- Address: https://demo.jellyfin.org/stable
- User: demo, no password

Steps
1. On the first screen tap "Add server" ("Add server by address" if servers on your network are listed).
2. Enter the address above, tap "Connect", then "Add server".
3. Sign in as user demo with an empty password.
4. Browse, open a title and tap Play.

Notes
- Seerr requests need the user's own Seerr instance, which the demo server lacks.
- Plain http:// addresses are allowed because most Jellyfin servers run on a home network at an address the user types, such as http://192.168.1.10:8096.
- Local network access is used only to find and connect to the user's own server.
- Background audio is used for playback. Background tasks fetch new-title notifications and run the download queue.
- No analytics, ads or tracking SDKs. Tokens are stored only on the device (Keychain, Android Keystore). Passwords are never stored.
- Only the system's standard encryption is used.
- The app creates no accounts, so there is nothing to delete. Users can sign out or remove a server in the app.
```

App Store Connect only, add under Notes: file sharing is on so downloads for offline viewing, kept in the Documents folder, show in the Files app. Play Console only, add under Notes: the `dataSync` foreground service runs while the user downloads titles for offline viewing, with a progress notification.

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
- A screen recording of the Seerr request flow, attached to the review notes (then say so in them).
- Contact for support: GitHub issues, `https://github.com/VibeyFin/VibeyFin/issues`.
- Check sign-in with the demo server on a build before submitting.
