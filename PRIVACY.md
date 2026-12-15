# VibeyFin privacy policy

Last updated: 10 December 2026

VibeyFin is a client for [Jellyfin](https://jellyfin.org), a media server you run yourself, and optionally for [Seerr](https://docs.seerr.dev). It has no accounts, servers or content of its own. This page says what the app does with your information.

## The short version

VibeyFin collects no data. It has no analytics, no advertising and no tracking, and it sends nothing to the developer. The app talks only to the servers you add, with two exceptions: if you connect Seerr, artwork for Seerr titles comes from TMDB's image server, and on Android, Google's Cast software and your Cast device are involved when you cast (see below).

## What stays on your device

The app keeps these on your device so it can work:

- The addresses of the servers you add, and the names of the profiles you sign in with.
- An access token for each signed-in profile, encrypted at rest: in the iOS Keychain, or with a key in the Android Keystore that cannot be exported. Passwords are never stored.
- Your settings per profile, such as playback quality, subtitles and theme, and your search history.
- Titles you download for offline viewing, in the app's own storage. On iOS they are in the app's Documents folder, so you can find them in the Files app.

Nothing here leaves your device except to talk to your own server, as described below. Android backups of the app are switched off.

## What goes to your servers

- **Your Jellyfin server.** Signing in, browsing, searching, playing, downloading and reporting what you watched go to the server you added. What your server does with that is up to whoever runs it.
- **Your Seerr server, if you connect one.** Requests and searches for titles go to it.
- **Playback and library artwork** are loaded from your Jellyfin server.
- **TMDB, only with Seerr connected.** Posters, backdrops, logos, cast pictures and episode stills for the titles and people Seerr lists are loaded directly from [The Movie Database](https://www.themoviedb.org) (`image.tmdb.org`), as Seerr's own web app does. TMDB sees your device's IP address and which images are asked for; VibeyFin sends it no name, account or token. [TMDB's privacy policy](https://www.themoviedb.org/privacy-policy) applies.
- **Google Cast, Android only, when you cast.** VibeyFin looks for Cast devices on your local network, and when you choose one it sends your server's stream address, which includes your access token, to that device, which then loads the video from your server. The receiver is Google's Default Media Receiver. Google's Cast software, which is part of the app, also sends anonymous usage events about discovery and casting sessions to Google; they carry no identifier that can be traced to you, and neither you nor VibeyFin can switch that off. [Google's privacy policy](https://policies.google.com/privacy) applies. VibeyFin itself sends nothing to Google.

Every request names the app and your device (its name and an ID the app made up on first start), as Jellyfin expects. VibeyFin does not choose or run those servers.

## Local network

The app asks to use your local network to find a Jellyfin server and to connect to one at an address such as `http://192.168.1.10:8096`. It uses the network only for that.

## Notifications and background work

Notifications about new titles and download progress are made on your device. Background tasks check your own server for new titles and continue downloads; they send nothing elsewhere. Background audio lets playback continue when the screen is off.

## Links that leave the app

A trailer link opens in your browser or in another app. That site's own privacy policy then applies.

## Children

The app does not know who is using it and collects nothing about anyone. A Kids profile applies the parental limits that your Jellyfin server sets.

## Deleting your information

Signing out of a profile deletes its access token from your device, and you can disconnect a server in the app. Deleting the app removes everything it stored. Because VibeyFin keeps nothing about you elsewhere, there is nothing for the developer to delete.

## Changes

If this policy changes, the new version appears at this address with a new date.

## Contact

Questions about this policy: [open an issue](https://github.com/VibeyFin/VibeyFin/issues).
