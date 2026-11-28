# Privacy — Remote for Spotify (Light Phone III)

Updated November 27, 2026.

This tool has no accounts on our servers, no advertising, and no analytics. Pairing data stays on your phone, encrypted with Android Keystore.

## Network requests

The app talks only to Spotify:

- `api.spotify.com` for browsing, search, library, and playback control (Connect remote).
- `accounts.spotify.com` to refresh access tokens.

Spotify receives your requests under their privacy policy. We do not operate a backend.

## Pairing

You sign in on a computer at the published pairing page. The phone scans a QR code containing your Spotify client ID and refresh token. Those values are encrypted and stored locally. Disconnect clears them.

## Permissions

The tool declares internet and camera access (QR scanning). It does not use location, microphone, or push notifications.