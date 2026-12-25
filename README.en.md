<div align="center">

<img src="docs/banner-en.svg" alt="Kadra — your subscriptions under control, no bank account connection" width="100%">

[![Build](https://github.com/Bmsaoh/kadra/actions/workflows/build.yml/badge.svg)](https://github.com/Bmsaoh/kadra/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/Bmsaoh/kadra?label=release&color=8B5CF6)](https://github.com/Bmsaoh/kadra/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Bmsaoh/kadra/total?label=downloads&color=34E6AA&cacheSeconds=3600)](https://github.com/Bmsaoh/kadra/releases)
[![License](https://img.shields.io/github/license/Bmsaoh/kadra?color=151A24&cacheSeconds=3600)](LICENSE)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)

**[Português](README.md) · [English](README.en.md)**

[![Download APK](https://img.shields.io/badge/Download%20APK-Android%208.0%2B-8B5CF6?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Bmsaoh/kadra/releases/latest)

[Website](https://bmsaoh.github.io/kadra/) · [Features](#features) ·
[Automation](#how-automation-works) · [Privacy](#privacy) ·
[Install](#install) · [Build](#build)

</div>

---

Android subscription manager: know how much you pay per month, when each
charge is due and get reminded beforehand — with free automatic charge
detection, no account, no server and optional backup to Google Drive,
OneDrive or Dropbox. A ~185 KB APK in pure Java, no third-party libraries
and no native code: one APK for every architecture.

> [!NOTE]
> Kadra used to be called Renova. It is the same app, renamed to avoid
> confusion with other apps: your data, the APK signature and in-place
> updates keep working.

<div align="center">
<img src="docs/screenshots/en-1.png" alt="Kadra Subscriptions screen" width="31%">
<img src="docs/screenshots/en-2.png" alt="Kadra Summary screen" width="31%">
<img src="docs/screenshots/en-3.png" alt="Kadra Settings screen" width="31%">
<br>
<sub>Interface screenshots with fictional sample data.</sub>
</div>

## Features

| Area | What it does |
| --- | --- |
| **Subscriptions** | Name, price, cycle (weekly to yearly), next charge, category, payment method, status, free trial, color, notes and icon — initial letter, 20 drawn symbols or a gallery photo, split with other people (totals use your share), scheduled price change with a warning 3 days before, pause until a date |
| **Summary** | Monthly and yearly totals, upcoming charges, monthly budget with alerts, monthly reserve for quarterly/semiannual/yearly charges, last-12-months chart, 30/60/90-day forecast, due-date calendar, most expensive subscriptions, spending by category and payment method |
| **History** | Marking as paid advances one cycle keeping the anchor day (Jan 31 → Feb 28 → Mar 31) and can be undone; add, edit or delete past payments, grouped by year, with price change |
| **Reminders and widget** | Notification at 9 AM, on the day or 1, 3 or 7 days before, with buttons to mark as paid, snooze 3 hours or remind tomorrow, alert 2 days before a free trial ends, monthly summary on the 1st (can be turned off in Settings → Reminders); widgets with the next three charges or a compact next-charge one, plus monthly total; long-press launcher shortcuts (new subscription, summary, next charge) and a possible-duplicate warning when adding |
| **Automation** | Bank-notification reader + OFX/CSV statement import with recurrence detection and recognition of known services by name/category, without connecting a bank account |
| **Backup** | Export and import as JSON (merge or replace), or a backup file in your cloud through the Android picker, with auto-save and restore when switching phones; CSV report of subscriptions and payments for spreadsheets and "Export everything" (.zip with backup + CSVs) |
| **Updates** | New-version checker against GitHub releases (can be turned off), showing what's new and downloading/installing from the app or the browser |
| **Appearance and language** | Light, dark or system theme; Portuguese and English throughout the app, following the Android language or your choice in Settings |
| **Extras** | Share a summary as text or image, optional biometric lock, animated 6-step first-run tour and haptic animations |

## How automation works

Without connecting a bank account and without paying anything, two ways:

1. **Bank notifications** — with your permission, Kadra reads only
   notifications from known banking apps (Nubank, Inter, Itaú, Mercado Pago,
   Google Play and others) and suggests confirming the matching subscription
   payment, warning if the amount changed, or adding a new one. Verification
   codes, balances and ads are ignored.
2. **OFX/CSV statement** — import your bank statement and the app finds
   recurring charges, suggesting the subscription with estimated price, cycle
   and next date.

> [!NOTE]
> On Android 13+, apps installed outside the Play Store may need to allow
> "restricted settings" for notification access: Settings → Apps → Kadra →
> ⋮ → Allow restricted settings.

## Privacy

- Your subscriptions, imported statement and detected charges stay **on the
  device**; there is no Kadra account or server, and Android auto-backup is
  off.
- The internet is used only by the **update checker** (can be turned off in
  Settings), which queries the latest GitHub release and, if you tap
  "Download and update", downloads the official APK from there, sending no
  data.
- Notification reading is optional and restricted to known banking apps —
  filtering by package happens before any text is read.
- Before the most sensitive permissions (reading bank notifications,
  installing the update and due-date reminders), the app shows a short notice
  explaining what each one is for and that you can decline. The install
  permission is requested only when you tap "Download and update", always with
  your confirmation on the Android screen.

## Install

1. Download the APK from the
   [**latest release**](https://github.com/Bmsaoh/kadra/releases/latest).
2. Open the file and allow installing unknown apps, if Android asks.
3. Done — no account or connection needed. For future versions, the app
   itself shows what's new and offers to update in place, keeping your data.

> [!NOTE]
> **Play Protect** may warn about or try to block the install: it treats
> notification access (used by automation) as a sensitive permission in apps
> outside the Play Store. That does not mean Kadra is a virus — the code is
> open and the official APK comes from this repository's releases, always with
> the same signature. If the warning appears, check the file came from the
> official release and use "install anyway" when offered; if the block
> persists, pause Play Protect scanning only during installation (Play Store
> → profile → Play Protect → gear) and turn it back on right after.

Requires **Android 8.0 (API 26) or newer**.

## Build

No Gradle: the build is `aapt2 + javac + d8 + zipalign + apksigner`, straight
from the Android SDK. Requirements: JDK 17 and Android SDK with
`platforms;android-34` and `build-tools;34.0.0`.

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_SDK_ROOT=/path/to/android-sdk
bash build.sh
```

Produces `Kadra.apk` signed with a debug key (`.debug.keystore`, created on
first build and kept out of the repository). The pure logic is tested
directly on the JVM — 516 tests, also run in
[CI](https://github.com/Bmsaoh/kadra/actions/workflows/build.yml) on every
push.

Version history in [CHANGELOG.md](CHANGELOG.md). Want to help? See
[CONTRIBUTING.md](CONTRIBUTING.md).

## License

[MIT](LICENSE) — use, modify and distribute freely, keeping the copyright
notice.

---

<div align="center">

Made by **Bmsao**

</div>
