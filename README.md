<div align="center">

# OmniDash

### An Android companion and Windows helper for Omni360 on Xbox 360

OmniDash turns an Android phone into a companion for an Xbox 360 running [Omni360](https://github.com/JustGillin/omni360). A Windows helper sits on your PC, pairs with the phone and bridges it to the console over your home network.

<br>

[![Version](https://img.shields.io/github/v/release/aRczi137/omnidash?label=version&color=107c10)](https://github.com/aRczi137/omnidash/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/aRczi137/omnidash/total?label=downloads&color=107c10)](https://github.com/aRczi137/omnidash/releases)
[![Platform: Android 9+](https://img.shields.io/badge/platform-Android%209%2B-107c10?logo=android&logoColor=white)](https://github.com/aRczi137/omnidash/releases/latest)
<br>
[![Built with Blood](https://img.shields.io/badge/built%20with-Blood-b91c1c)](#build-and-test-from-source)
[![License: AGPL-3.0](https://img.shields.io/badge/license-AGPL--3.0-blue)](LICENSE)
<br>
[![Stars](https://img.shields.io/github/stars/aRczi137/omnidash?logo=github&label=stars&color=107c10)](https://github.com/aRczi137/omnidash/stargazers)

**[Download the latest release](https://github.com/aRczi137/omnidash/releases/latest)** &nbsp;·&nbsp; **[What you can do](#what-you-can-do)** &nbsp;·&nbsp; **[Screenshots](#screenshots)** &nbsp;·&nbsp; **[How it works](#how-it-works)** &nbsp;·&nbsp; **[Build from source](#build-and-test-from-source)**

</div>

![OmniDash on Android: library, Start with live temperatures and power controls, and Queue](screenshots/hero.png)

## What you can do

- **Start**: see whether the console and helper are online, which title is running (shown by its library name rather than a `\Device\Package_...` path) and how downloads are doing. With Live status enabled, Start also shows CPU, GPU, memory and case temperatures plus session time, total play time and launch count. Console controls live in one card:
  - **Save screenshot** captures the console frame over XBDM (port 730) and saves it on the phone in `Download/OmniDash` (shown as `Pobrane/OmniDash` in Polish Android) under a unique timestamped name such as `omnidash-20261230-001053-206.png`. Files never overwrite each other and the confirmation toast shows the exact saved file name. Works on the dashboard and inside games, including titles whose readback buffer is smaller than the TV output.
  - **Restart** and **Turn off** work in games and on the dashboard, each behind its own confirmation dialog. In a game the Guide plugin saves time played before shutting down. After Turn off you must press the physical power button on the Xbox to switch it back on; Xbox 360 cannot be woken over the network.
- **Store**: search the built-in catalog (`Xbox 360`, `Xbox Classic`, `Arcade`, `Indie` and platform filters) and send titles to the download queue on your PC. The PC fetches files from Internet Archive using S3 keys and the console installs completed downloads over LAN by itself. Archive.org keys are kept on the PC; the phone never stores or receives them.
- **Queue**: follow PC queue progress and states, retry failed jobs, or remove entries (swipe left or tap to reveal actions, with a confirmation before removal). Failed and missing jobs also have a Check reason button below the card. It reads the console's `QueuedInstalls.txt`, `QueuedDownloads.txt` and `FinishedDiscInstalls.txt` plus the tail of `DebugInfo.txt` over FTP and shows a plain-language cause, the console's own message and matching log lines. Copy report for author puts a clean diagnostic report into the phone clipboard (no pairing or dash tokens). Nothing is sent automatically; you choose where to paste it.
- **Games (library)**: lists installed games from `Library.cache` with names, Title IDs, types and cover art, or scans folders over FTP if the cache is unavailable. Filter by text, drive, Favourites, Hidden or collections. Tapping a row opens the game options card:
  - Favourite, hide on the TV, or rename the displayed title. Hidden games leave Games and Home on the TV but stay visible on the phone with a `Hidden` badge and under Games > Hidden on the TV.
  - Add to collections or create a new named collection.
  - For folder games, pick a launch `.xex` file or return to Automatic (`default.xex`).
  - Open folder opens a listable folder in Files (the game directory for folder games, or the parent folder for a package file).
  - Filter chips above the list filter by All, Favourites, Hidden or a collection.
- **Library marks and applying them on the TV**: game marks are written to `/Game/GameMarks.txt` in Omni360's native format and keyed by `(Title ID, original display name)` from `Library.cache`. Before every write the helper saves `/Game/GameMarks.txt.bak` on the console and a timestamped copy under `game_marks_backups/` in its data folder on the PC (last 20 kept). Unrelated entries, socket-asked records and unknown lines are preserved. Omni360 loads `GameMarks.txt` only when its process starts, not on a library rescan, and editing marks in the TV UI overwrites the file from RAM. Because of that, saving on the phone shows a pending banner with Apply (reload Omni360). After confirmation, the helper restarts only the Omni360 dashboard process with FTP `SITE EXEC` on a verified `.xex` under `Hdd1` or `USB0` to `USB2` and refuses if a game is running. Avoid toggling marks on the TV between saving and applying. Marks cover games present in `Library.cache`; ports and apps on shelves such as `ports-path` are not part of `Library.cache`.
- **Library diagnostics**: the Hidden folders button on the Games screen lists folders and packages found over FTP that are not ordinary visible games in `Library.cache` and explains why in the interface language. It separates shelf items (ports, apps, homebrew and emulators that appear on their own TV pages), title updates (`000B0000`), DLC, avatar items and saves, folder names skipped by Omni360's scanner, unextracted ZIP/7z/RAR archives, missing executables, folders outside configured `games-path` scan roots, executable folders not picked into the cache, and games hidden by `GameMarks.txt`. It also warns when `library-autoscan` is off. Normal `<package>.data` companion directories next to their package are not reported as problems.
- **Files**: browse, upload, download, create folders, rename, move, copy, merge and delete (including non-empty folders after confirmation) over the FTP server built into Omni360. Title ID folders that belong to a known library game show the game's name above the ID. If a folder is missing, the error card says so without suggesting you turn FTP on; instructions to enable FTP appear only when FTP is unreachable, rejects login or the console is offline. Downloads to the phone avoid overwriting existing files with the same name.
- **Updates**: update OmniDash and the Windows helper from GitHub Releases. The app checks GitHub itself over HTTPS (`releases/latest` plus `omnidash-release.json` `versionCode`), without needing the PC helper, and shows a banner when a newer build exists. With auto-update on (or on manual download) it downloads `OmniDash.apk` and `OmniDash.apk.sig` straight from GitHub over HTTPS, verifies the detached ECDSA P-256 signature against the embedded release public key, checks size and SHA-256 against the manifest and the APK signing certificate, and then opens Android's normal installer confirmation. Android never installs silently without confirmation. PC helper self-update runs on the helper itself when connected (`/api/dash/update/helper`) with ECDSA `.sig` and SHA-256 verification. Updating the helper keeps pairing, settings, `dash_token` and keys. Older app builds (up to `0.2.17`) still update through the helper's `/api/dash/update` endpoints.

The interface is available in 11 languages: English, Polish, German, Spanish, French, Hungarian, Italian, Portuguese (Brazil), Russian, Turkish and Chinese (Simplified). English is the default.

## Screenshots

![Main screens in OmniDash 0.2.17: Start, Store, Queue, Games and Files](screenshots/tour.png)

*Start, Store, Queue, Games and Files captured from the release app (0.2.17) on an Android emulator connected to a local test helper serving sample library, live telemetry and queue data.*

![Library marks and game options, library diagnostics, and queue error details](screenshots/features.png)

*Game options and collections, library diagnostics and queue error diagnosis, from the same release app and local test fixtures.*

![OmniDash onboarding: welcome, language selection and QR pairing](screenshots/onboarding.png)

*First launch: pick a language and scan the QR code shown by the helper on your PC.*

## How it works

OmniDash uses two different consoles endpoints, and they are available in different places:

- **The helper's LAN API (`/api/dash/*`)** on TCP port `36061` (default). The phone authenticates with the helper's dash token (`dash_token` file in the helper's data folder) and never receives the console's own pairing token or your archive.org keys. Store downloads and queue management talk to the PC helper; app updates come straight from GitHub over HTTPS.
- **Omni360's FTP server** on port 21, bridged through the PC helper (`/api/dash/ftp/*`). Omni360's dashboard starts FTP and closes it when a game launches, so Files, Games refresh, `GameMarks.txt` edits, library diagnostics and queue log reads work on the dashboard. During a game the app serves the last loaded library list and explains that FTP returns on the dashboard. Live power polling, screenshots and in-game play continue through XBDM (port 730) and the Guide plugin, which run independently of FTP.

You need an extended `Omni360Helper.exe` from this repository's Releases, which adds the `/api/dash/*` endpoints, not the stock helper from Omni360's repository.

### Requirements on the console

- A modded Xbox 360 with [Omni360](https://github.com/JustGillin/omni360) installed.
- FTP enabled in Omni360 (`ftp: yes` in `settings.txt`, or **Settings > General > FTP**) for Files, Games refresh, marks, diagnostics and queue error details. Default FTP login and password are `xboxftp` / `xboxftp`; if you changed them in Omni360, pass matching `-ftp-user` and `-ftp-pass` flags to the helper (`-ftp-host` and `-ftp-port` are also available).
- For Live status and power controls: DashLaunch and an Omni360 build with Guide Live support (`guide-live: yes` in `settings.txt`, or **Settings > General > Xbox Guide > Live status for OmniDash**), plus `play-time: yes` if you want session and total play times. Power on the dashboard also needs the updated Guide plugin that sends `pwv=2` (`home_power`); with an older plugin, in-game power still works and Start shows a note that the plugin needs updating on Home. Power on the console from scratch is not possible over Wi-Fi.
- For screenshots: XBDM reachable on TCP port `730` (DashLaunch's XBDM module or equivalent).

## Download and first setup

1. On your Windows PC download `Omni360Helper.exe` from the [latest release](https://github.com/aRczi137/omnidash/releases/latest) and run it. Allow it through Windows Firewall on private networks so the phone and Xbox can reach it.
2. Install `OmniDash.apk` on an Android phone (Android 9 / API 28 or newer) on the same Wi-Fi network.
3. Open the helper's tray icon on the PC and choose Connect phone with QR..., then scan the code in OmniDash. You can also pick a QR image from your gallery, open an `omnidash://pair?...` link, or enter `IP:36061` and the contents of `dash_token` manually. The app tests the connection before saving settings.

Helper data lives in `%LocalAppData%\Omni360Helper`: `dash_token` (phone-to-helper token), `pairing.json` (console pairing), `archiveorg.json` (archive.org keys), `title_names.json` (learned library game names for friendly titles), `game_marks_backups/` and logs.

## Release files and updates

| File | What it is |
| --- | --- |
| `OmniDash.apk` | Release-signed Android app |
| `Omni360Helper.exe` | Release-built Windows helper |
| `OmniDash.apk.sig`, `Omni360Helper.exe.sig` | Detached ECDSA signatures verified by the updater |
| `omnidash-release.json` | Release metadata (version codes, APK size and SHA-256), fetched over HTTPS |
| `Omni360Helper-version.txt` | Helper version string used by self-update checks |

To update the app later, use the release banner on the phone or Settings (the phone downloads straight from GitHub and asks before installing). For the PC helper use its self-update action from the phone while connected, and replace `Omni360Helper.exe` manually only with a stopped helper.

## Project layout

OmniDash is written in Blood `0.0.23` with a small C and Java Android host. Files share `namespace omnidash`:

- `main.blood`: app model (`Model`), `Msg` enum, editor slot ids, status JSON decoding, reducer mount and splash wordmark animation.
- `actions.blood` and `actions_msg.blood`: pure formatters, error mapping, navigation helpers and the message reducer (`app_on_message`).
- `ui_common.blood`, `ui_dash.blood`, `ui_store.blood`, `ui_queue.blood`, `ui_games.blood`, `ui_files.blood`, `ui_settings.blood`, `ui_modals.blood`, `ui_marks.blood`, `ui_update.blood`, `wizard.blood`: screen and modal views. Live views are the `*_dev` / `draw_*_dev` functions selected at runtime.
- `net.blood`, `net_jobs.blood`, `pump.blood`: HTTP/1.0 socket jobs (`HttpJob`), job starters, JSON application helpers and the per-frame pump. Reducers stay pure; sockets and JNI calls run from the pump or action executor.
- `types.blood`: `@derive(std.Json)` request/response structs.
- `marks_logic.blood`: pure logic and JSON result appliers for `GameMarks.txt` options, library diagnostics and queue error details.
- `editors.blood`: text editor slot table and fixed FQNs. Any new editor must be registered here.
- `i18n.blood` and `demo_i18n.blood`: string catalogs (`i18n.blood` holds the full app catalog across all 11 languages). Add every new key to `i18n_all_keys()` and all 11 `tr_*` functions, then update the key count in `i18n_tests.blood`.
- `theme.blood`, `fx.blood`, `icons.blood`, `images.blood`: design tokens, motion helpers, Solar icon codepoints and texture/icon caching.
- `demo.blood`, `demo_tests.blood`, `demo_a11y.blood`: offline demo build fixtures and handlers (`scripts/build_demo.py`).
- `android/host/omnidash_platform.c` and `android/java/org/bloodlang/ui/`: JNI bridge (`DashBridgeUI`), MediaStore download saving with collision-free names, clipboard writes on the main thread with a completion latch, QR scanning, haptics and APK install intents.
- `scripts/`: build and maintenance scripts described below.

## Build and test from source

You need Blood `0.0.23`, Android SDK platform 34, build-tools `34.0.0`, NDK 30 and JDK 17 for the APK. Native `blood test` also needs Clang 16+ and Windows SDK / MSVC libraries; without them use `--engine vm`. Python with Pillow and numpy is used for brand and README graphics.

```powershell
# Typecheck and run tests (VM engine needs no Clang)
blood check --all-errors
blood test --engine vm

# Native library and unsigned local debug APK
blood build omnidash.main --emit cdylib --target android-arm64 -o libomnidash.so
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-apk.ps1

# Offline demo build with sample data
python scripts\build_demo.py

# Regenerate brand icons and README graphics from screenshots/*.png
python scripts\gen_brand_assets.py
python scripts\build_readme_graphics.py
```

Helper Go tests (in the helper source checkout pointed to by `OMNIDASH_HELPER_DIR`):

```powershell
go vet .
go test -count=1 ./...
```

### Making a release (maintainer)

`scripts/release_dash.py` builds and verifies the APK and helper, signs release assets and syncs this source tree to the `main` branch. Without `--publish` it builds locally only.

Always pass `OMNIDASH_HELPER_DIR` explicitly to the helper checkout that has the `/api/dash/*` Live, marks and diagnostics code (`guide-live/helper` for local work), and keep `winres/winres.json` and the generated `.syso` in sync with `--helper-version`:

```powershell
$env:OMNIDASH_HELPER_DIR = "<absolute path to helper source with dash endpoints>"
python scripts\release_dash.py --version 0.2.19 --version-code 21 --helper-version 1.4.7 --tag v0.2.19 --notes-file release-notes.md
# Add --publish only after reviewing the release and approving public upload:
# python scripts\release_dash.py ... --publish
```

Publishing creates a GitHub Release with the six signed assets, pushes the source mirror to `main` and marks the release as latest. Signing keys and keystores stay outside git; the script refuses to commit them.

## License

OmniDash is licensed under the [GNU Affero General Public License v3.0](LICENSE), matching Omni360, whose helper codebase this project extends. Bundled third-party components keep their own licenses: IBM Plex, Space Grotesk and Inter under the SIL Open Font License, Solar icons under CC BY 4.0 and ZXing under Apache-2.0.

## Credits

- Mark and brand direction: [Omni360](https://github.com/JustGillin/omni360) (`src/Wordmark.h`, `Media/Omni360-logo.svg`)
- Icons: [Solar](https://icons.d2studio.dev/) by 480 Design, CC BY 4.0
- Fonts: IBM Plex, Space Grotesk and Inter, SIL Open Font License
- QR decoding: [ZXing](https://github.com/zxing/zxing), Apache-2.0
