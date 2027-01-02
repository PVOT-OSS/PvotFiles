<!--
SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
SPDX-License-Identifier: Apache-2.0
-->

# Files

Files is an open source file manager for Android that shows how your storage is used and helps you
keep it tidy. It has no ads, no tracking and no internet permission.

<a href="https://play.google.com/store/apps/details?id=org.prauga.files"><img src="https://play.google.com/intl/en_us/badges/images/generic/en_badge_web_generic.png" alt="Get it on Google Play" height="80"></a>

<p>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" alt="Home, with storage used by type" width="230">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" alt="Several photos selected in the grid" width="230">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" alt="Cleaning up large files, duplicates and old downloads" width="230">
</p>

## Features

- Browse internal storage, SD cards, USB drives and folders other apps share
- Select several files to share, delete, copy, move, tag or compress
- View photos, PDFs and text, edit text files, and play video and music, in the app
- Compress to ZIP and extract ZIP, TAR, and TAR.gz archives, with a look inside first
- Clean up large files, duplicates, old screenshots and downloads, empty folders and unused apps
- Search by name with filters for type, date and size, or inside one folder
- A Safe folder, encrypted and locked with a PIN
- Deleted items wait 30 days; favourites and coloured tags

Requires Android 11 or newer.

## Privacy

Files has no internet permission. It needs Android's *All files access*, which you grant on first
start. See the [privacy policy](PrivacyPolicy.md).

## Build

```sh
git clone https://github.com/PVOT-OSS/PvotFiles
cd PvotFiles
./gradlew assembleDebug
```

You need JDK 21 and the Android SDK.

## Chat

You can chat with the community on [Discord](https://discord.gg/mkYWaJhV6U).

## Reporting bugs

Open an [issue](https://github.com/PVOT-OSS/PvotFiles/issues) with:

- Steps to reproduce it
- What you did, and what happened
- Files version
- Device / OS information

Leave out anything private.

## Contributing

Contributions welcome! Please see the [contributing guide](https://pvot-oss.github.io/contribute/guide/), and
sign off your commits (`git commit -s`). Before you open a pull request, run:

```sh
./gradlew spotlessCheck detekt dependencyGuard :quality:konsist:test lintDebug testDebugUnitTest
```

## Contact

Files is developed and maintained by [Saalim Quadri](https://github.com/danascape).

## License

Apache-2.0, see [LICENSE.md](LICENSE.md).

Google Play and the Google Play logo are trademarks of Google LLC.
