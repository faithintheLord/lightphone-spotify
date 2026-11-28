# Remote for Light Phone III

A text-only Spotify Connect remote for Light Phone III, built with the official [Light SDK](https://github.com/lightphone/light-sdk). Search, library, and playback control use the Spotify Web API. The UI never shows album, playlist, song, or artist artwork.

Independent community project. Not affiliated with Spotify or Light.

## Pairing

1. Create a Spotify app at [developer.spotify.com/dashboard](https://developer.spotify.com/dashboard).
2. Add redirect URI `https://faithinthelord.github.io/lightphone-spotify/pair/` (or your fork’s GitHub Pages URL for `docs/pair/`).
3. Add your Spotify account under User Management (development mode: owner needs Premium, up to five users).
4. Open the pairing page, enter your Client ID, sign in, and scan the QR code from **Remote** on the phone. The QR carries a short-lived authorization code (not a refresh token); the phone exchanges it once.

Local pairing page: `docs/pair/index.html` (serve over `http://127.0.0.1:<port>/pair/` for Spotify loopback rules).

To fully revoke access after DISCONNECT on the phone, also remove the app at [spotify.com/account/apps](https://www.spotify.com/account/apps/) (Spotify has no token-revoke API).

## Build

```bash
git clone --recurse-submodules https://github.com/faithintheLord/lightphone-spotify.git
cd lightphone-spotify
cp local.properties.example local.properties
source scripts/android-env.sh
./gradlew :tool:check :tool:assembleDebug
node scripts/test-pairing-page.mjs
./scripts/verify-submission.sh
```

SDK submodule: release **v0.2.0**, commit `0577efca9bde782fbfd37309adcf78aa4d5b29df`.

## Install

```bash
./scripts/start-emulator.sh
./gradlew :tool:installDebug
./scripts/smoke-test-emulator.sh
```

[MIT](LICENSE) · [Privacy](PRIVACY.md)