# SaveNow

[![CI](https://github.com/jakld/save-now/actions/workflows/ci.yml/badge.svg)](https://github.com/jakld/save-now/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/jakld/save-now)](https://github.com/jakld/save-now/releases/latest)
[![License: GPL v3](https://img.shields.io/badge/license-GPL--3.0-blue)](LICENSE)

Android's share menu lets you send a file to every app, but not simply save it.
SaveNow adds that missing option: tap **Share**, pick **SaveNow**, and the file is in your folder.

<p>
  <img src="docs/screenshots/share.png" width="24%" alt="SaveNow in the Android share sheet">
  <img src="docs/screenshots/progress.png" width="24%" alt="Progress dialog while saving five files">
  <img src="docs/screenshots/light.png" width="24%" alt="Main screen in light mode">
  <img src="docs/screenshots/dark.png" width="24%" alt="Main screen in dark mode">
</p>

## Features

- Saves any file type, one file or many at once. Shared text and links become a `.txt` file.
- You choose the target folder once; after that, sharing needs no further taps. Or switch to
  **Ask every time** to pick the name or folder on each share.
- Keeps original file names and never overwrites: duplicates become `name (1).ext`, `name (2).ext`, …
- Copies large files as a stream, with progress and cancel.
- If one file fails, the others are still saved, and you see what went wrong.
- English and German, light and dark mode.

## Privacy

No internet access, no tracking, no permission prompts. SaveNow can only write to the folder you
pick, through Android's Storage Access Framework.

## Install

Requires Android 8.0 or later. Download the APK from the
[latest release](https://github.com/jakld/save-now/releases/latest) and open it on your phone.
Android will ask you to allow installs from your browser or file manager.

To check that an APK is genuine, compare its signing certificate using
`apksigner verify --print-certs SaveNow-*.apk`. The SHA-256 digest must be:

```
16ec44d0c78afd0702e9cb228abd253b26f95e938abcece056e99c62b655e0b3
```

## Build

You need JDK 17 or later and the Android SDK (platform 37). Set `ANDROID_HOME`, or put
`sdk.dir=/path/to/sdk` in `local.properties`.

```bash
./gradlew assembleDebug      # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest  # unit tests
```

The app is written in Kotlin with Jetpack Compose. Under
[`app/src/main/java/io/github/jakld/savenow`](app/src/main/java/io/github/jakld/savenow):

| Package | Contents |
| --- | --- |
| `domain` | File naming logic and models |
| `data` | Settings, folder access, copying files |
| `ui` | Main screen, share target and theme |

<details>
<summary>Publishing a release</summary>

Pushing a tag such as `v1.2.3` runs the [release workflow](.github/workflows/release.yml). It builds a
signed APK and attaches it to a new GitHub release. The version comes from the tag.

The workflow needs these repository secrets: `SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`,
`SIGNING_KEY_ALIAS` and `SIGNING_KEY_PASSWORD`. To sign locally, set the last three as environment
variables plus `SIGNING_STORE_FILE` with the keystore path, then run `./gradlew assembleRelease`.

</details>

## Contributing

Bug reports and pull requests are welcome, see [CONTRIBUTING.md](CONTRIBUTING.md).

## License

Copyright © 2026 Jakob Kloud

SaveNow is free software under the [GNU General Public License v3.0](LICENSE).
It includes icons from Google's Material Icons, licensed under Apache 2.0.
