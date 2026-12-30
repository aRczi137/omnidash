# OmniDash

![OmniDash on Android showing the Start, Store and Queue screens](screenshots/hero.png)

OmniDash puts your Xbox 360 on your phone. It is an Android app for consoles running [Omni360](https://github.com/JustGillin/omni360), with a Windows helper that sits on your PC and talks to the console over your home network.

[**Download the latest release**](https://github.com/aRczi137/omnidash/releases/latest)

## What you can do

- **Start**: check whether the console is online, what is running, and how the current download is going.
- **Store**: search the game catalog and send titles to the download queue on your PC.
- **Queue**: follow progress, retry failed jobs, and clear finished ones. Failed or missing jobs have a **Check reason** button that reads console queue records and DebugInfo.txt and lets you copy a clean report without pairing tokens.
- **Console games**: browse installed games, filter by drive, favourites, hidden or collections, and tap a row for game options: favourite, hide on TV, rename, collections, launch file and **Open folder** in Files. Marks save on PC and apply on TV via a confirmed Omni360 reload. A diagnostics button explains folders found over FTP that are not listed as games.
- **Files**: browse, upload, download, rename, move, copy, merge, and delete files and folders (including non-empty folders) over FTP. FTP has to be enabled in Omni360 first.
- **Updates**: update OmniDash and the PC helper from GitHub Releases.

The interface is available in 11 languages: English, Polish, German, Spanish, French, Hungarian, Italian, Portuguese (Brazil), Russian, Turkish, and Chinese (Simplified). English is the default.

## Screenshots

![The main OmniDash screens: Start, Store, Queue, Console games and Files](screenshots/tour.png)

*Main screens, captured from the offline demo build with sample data.*

![OmniDash onboarding: welcome, language selection and QR pairing](screenshots/onboarding.png)

*First launch: choose a language, then pair with the QR code shown by the helper on your PC.*

## How it works

1. Download `Omni360Helper.exe` from the latest release and run it on Windows.
2. Install `OmniDash.apk` on an Android phone connected to the same Wi-Fi network.
3. Open the helper menu on your PC, choose **Connect phone with QR...**, and scan the code with OmniDash. The address and token are filled in for you.

You can also scan a QR code from an image, or enter the address and token by hand with **Enter address and token manually**.

## Download

| File | What it is |
| --- | --- |
| `OmniDash.apk` | The Android app (signed release build) |
| `Omni360Helper.exe` | The Windows helper for Omni360 |
| `*.sig`, `omnidash-release.json`, `Omni360Helper-version.txt` | Signatures and version data used by the built-in updater |

OmniDash needs a modded Xbox 360 with Omni360 and FTP enabled for the Files tab. The helper is for Windows.

## Build from source

You need Blood 0.0.23, Android SDK platform 34, build-tools 34.0.0, NDK 30, and JDK 17.

```powershell
blood check --all-errors
blood test --engine vm
blood build omnidash.main --emit cdylib --target android-arm64 -o libomnidash.so
powershell -NoProfile -File scripts\package-apk.ps1
```

The APK is written to `build\omnidash-debug.apk`. A local offline build with sample data is available through `python scripts\build_demo.py`.

## Credits

- Icons: [Solar](https://icons.d2studio.dev/) by 480 Design, licensed under CC BY 4.0
- Fonts: IBM Plex, Space Grotesk, and Inter, licensed under the SIL Open Font License
- QR decoding: [ZXing](https://github.com/zxing/zxing) (Apache-2.0)
