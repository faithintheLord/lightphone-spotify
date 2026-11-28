# Remote for Light Phone III

A text-only Spotify Connect remote for Light Phone III, built with the official [Light SDK](https://github.com/lightphone/light-sdk). It never shows album, playlist, song, or artist artwork.

This is an independent community project. It is not affiliated with Spotify or Light.

## Build

Requirements: JDK 17, Android SDK platform 36 and build tools 36.0.0, Python 3.11+, and Git.

```bash
git clone --recurse-submodules https://github.com/faithintheLord/lightphone-spotify.git
cd lightphone-spotify
cp local.properties.example local.properties
# Set sdk.dir in local.properties to your Android SDK installation.
source scripts/android-env.sh
./gradlew :tool:check :tool:assembleDebug
```

The SDK submodule is pinned to official release **v0.2.0**, commit `0577efca9bde782fbfd37309adcf78aa4d5b29df`.

## Test and install

```bash
./scripts/start-emulator.sh
./gradlew :tool:installDebug
./scripts/smoke-test-emulator.sh
```

`./scripts/verify-submission.sh` runs Light's source extraction and builds an unsigned release APK in `build/submission-check/`.

App code is [MIT licensed](LICENSE).
