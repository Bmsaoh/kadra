<div align="center">

<img src="docs/banner-en.svg" alt="Renova — your subscriptions under control, without connecting a bank account" width="100%">

[![Build](https://github.com/Bmsaoh/renova/actions/workflows/build.yml/badge.svg)](https://github.com/Bmsaoh/renova/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/Bmsaoh/renova?label=release&color=8B5CF6)](https://github.com/Bmsaoh/renova/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Bmsaoh/renova/total?label=downloads&color=34E6AA&cacheSeconds=3600)](https://github.com/Bmsaoh/renova/releases)
[![License](https://img.shields.io/github/license/Bmsaoh/renova?color=151A24&cacheSeconds=3600)](LICENSE)

![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Java](https://img.shields.io/badge/Java-no%20Gradle-ED8B00?logo=openjdk&logoColor=white)
![Updates](https://img.shields.io/badge/updates-GitHub-8B5CF6)
![Tests](https://img.shields.io/badge/tests-310%20passing-34E6AA)
![Size](https://img.shields.io/badge/APK-~153%20KB-151A24)

**[Português](README.md) · [English](README.en.md)**

[![Download APK](https://img.shields.io/badge/Download%20APK-Android%208.0%2B-8B5CF6?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Bmsaoh/renova/releases/latest)

[Features](#features) · [Automation](#how-automation-works) ·
[Privacy](#privacy) · [Install](#install) · [Build](#build) ·
[Roadmap](#roadmap)

</div>

---

An Android subscription manager: know how much you pay every month, when each
charge is due, and get reminded beforehand — with free automatic charge
detection and no server.

<div align="center">
<img src="docs/screenshots/en-1.png" alt="Renova Subscriptions screen" width="31%">
<img src="docs/screenshots/en-2.png" alt="Renova Summary screen" width="31%">
<img src="docs/screenshots/en-3.png" alt="Renova Settings screen" width="31%">
<br>
<sub>Interface screenshots with fictional sample data.</sub>
<br>
<sub>Illustrative interface preview with sample data. The app UI is available in Portuguese and English.</sub>
</div>

## Why Renova?

Subscription apps usually ask you to log in to your bank and keep your data on
their server. Renova goes the other way:

| | |
| --- | --- |
| **Nothing leaves the device** | No account, no server. Your subscriptions live only on your phone; the only network use is the optional update check. |
| **Free automation** | Detects charges by reading your banking apps' notifications (with your permission) and by importing OFX/CSV statements. |
| **Truly lightweight** | ~153 KB APK, pure Java, no third-party libraries and no native code — a single APK for every architecture. |

## Features

| Area | What it does |
| --- | --- |
| **Entries** | Name, amount, cycle (weekly to yearly), next charge, category, payment method, status, free trial, color, icon and notes |
| **Icons** | Initial letter, 20 hand-drawn symbols (play, music, game, movie, cloud, home, car, pet...) or a custom photo from the gallery |
| **Overview** | Monthly and yearly totals, charges due in the next 30 days, next charge highlighted |
| **Mark as paid** | Records the payment in the history, advances one cycle keeping the anchor day (Jan 31 → Feb 28 → Mar 31), and can be undone |
| **Full payment history** | Add earlier payments, edit or delete entries, and see everything grouped by year with yearly totals and price change since the first entry |
| **Reminders** | Notification at 9 a.m., on the day or 1, 3 or 7 days before, with actions to mark as paid, snooze 3 hours or remind tomorrow at 9 a.m.; rescheduled on boot |
| **Automation** | Bank-notification listener + OFX/CSV statement import with recurrence detection; a short notice explains the permission before enabling it |
| **Insights and forecast** | Monthly budget with alerts, a chart of payments over the last 12 months, 30/60/90-day forecast, due-date calendar, most expensive subscriptions and totals by payment method |
| **Summary** | Totals, total paid so far, savings from cancelled subscriptions, spending by category and upcoming charges |
| **Backup** | Export and import as JSON (merge or replace), custom icons included |
| **Cloud backup** | Backup file in your cloud (Drive, OneDrive or Dropbox) through Android's file picker, no in-app login; auto-save and restore on a new device |
| **Widget** | Next three charges and monthly total on the home screen; tapping a charge opens its details |
| **Intro tour** | On first launch the app asks if you want a 5-step animated tour; skippable and replayable in Settings |
| **Updates** | Automatic checker for new versions on GitHub releases (can be turned off in Settings), with download and install right from the app or via the browser |
| **Theme** | Light, dark or system in Settings, across the whole app |
| **Language** | Portuguese and English across the whole app (screens, notifications, widget and shared summary); follows your Android language or your choice in Settings → Language |
| **Share summary** | Preview and send as text or image with totals, next charge and top categories, without notes or payment methods |
| **Biometrics** | Optional lock when opening the app, with fingerprint, face or the device credential |
| **Interface** | Violet/mint identity, fluid animations with haptics, respects Android's "remove animations" setting |

## How automation works

Without connecting a bank account and without paying anything, in two
complementary ways:

```mermaid
flowchart LR
    A["Banking app notification"] --> C{"Charge detected"}
    B["Imported OFX/CSV statement"] --> C
    C --> D{"Matches an existing subscription?"}
    D -- "Yes" --> E["Suggests confirming the payment"]
    D -- "No" --> F["Suggests adding the subscription"]
    E --> G["You confirm in the app"]
    F --> G
    classDef input fill:#151A24,stroke:#8B5CF6,color:#F2F5FA
    classDef decision fill:#0E2A20,stroke:#34E6AA,color:#F2F5FA
    classDef action fill:#8B5CF6,stroke:#8B5CF6,color:#FFFFFF
    class A,B input
    class C,D decision
    class E,F,G action
```

1. **Bank notifications** — with your permission in Android settings, Renova
   reads only notifications from known banking apps (Nubank, Inter, Itaú,
   Mercado Pago, Google Play and others). When it spots a charge, it suggests
   confirming the matching subscription's payment or adding a new one.
   Verification codes, balances and ads are ignored.
2. **OFX/CSV statement** — export your bank statement and import it in the
   app. It finds recurring charges in the history (similar amount, regular
   interval) and suggests the entry with estimated amount, cycle and next
   date.

> [!NOTE]
> On Android 13+, apps installed outside the Play Store may need "restricted
> settings" allowed before notification access can be enabled:
> Settings → Apps → Renova → ⋮ → Allow restricted settings.

## Privacy

- The internet is only used by the **update checker** (it queries the
  latest GitHub release and sends no data; you can turn it off in
  Settings).
- Subscriptions, imported statements and detected charges stay **only on the
  device**, and Android's automatic backup is disabled.
- Notification reading is optional, authorized by you, and restricted to
  known banking apps — filtering by package happens before any text is read.
- Before the most sensitive permissions (reading bank notifications,
  installing the update and due-date alerts), the app shows a short
  notice explaining what each one is for and that you can decline.
- Permissions: notifications (reminders), boot (rescheduling reminders),
  internet (update check and, only when you tap "Download and update",
  downloading the official release APK), biometrics (optional app lock)
  and install apps — the last one is only requested when you tap
  "Download and update", so Android can install the update downloaded
  by the app itself, always with your confirmation on the system
  screen. The app only downloads from the official release address,
  and Android itself refuses to install over it if the file does not
  carry the official signature. Downloading via the browser remains
  available.

## Install

1. Download the APK from the
   [**latest release**](https://github.com/Bmsaoh/renova/releases/latest).
2. Open the file and allow installs from unknown apps if Android asks.
3. Done — no account, nothing to connect. For later versions, the
   app itself warns you, shows what's new in that version, and
   offers to download and update right from it (Android confirms
   the install over the previous version, keeping your data) or to
   open the release in the browser.

> [!NOTE]
> **Play Protect** may warn about or try to block the install: it treats
> notification access (used by the automation to detect charges) as a
> sensitive permission in apps installed outside the Play Store. That does not
> mean Renova is malware — the code is open source and the official APK comes
> from this repository's releases, always with the same signature. If the
> warning appears, check that the file came from the official release and use
> the install-anyway option when offered; if the block persists, pause Play
> Protect scanning only during the install (Play Store → profile → Play
> Protect → gear) and turn it back on right after.

Requires **Android 8.0 (API 26) or newer**. Since the app is pure Java with no
native code, the same APK runs on ARM, ARM64, x86 and x86_64.

> [!IMPORTANT]
> Before updating, export a backup under **Ajustes → Backup em arquivo** (Settings →
> File backup). If a new version won't install over the previous one, uninstall,
> install the new one and import the backup — your data comes back intact.

## Build

No Gradle: the build is `aapt2 + javac + d8 + zipalign + apksigner`, straight
from the Android SDK.

Requirements: JDK 17 and the Android SDK with `platforms;android-34` and
`build-tools;34.0.0`.

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_SDK_ROOT=/path/to/android-sdk
bash build.sh
```

Produces `Renova.apk` signed with a debug key (`.debug.keystore`, created on
the first build and reused for in-place updates — it stays out of the
repository, see `.gitignore`).

## Tests

The pure logic lives in `Sub.java` (dates, cycles, totals, filters, backup)
and `Detect.java` (OFX/CSV statements, recurrence, notifications), with no
Android dependency, tested directly on the JVM — 310 tests, also run in
[CI](https://github.com/Bmsaoh/renova/actions/workflows/build.yml) on every
push:

```bash
javac -encoding UTF-8 -d /tmp/renova-test \
  src/com/bmsao/renova/I18n.java src/com/bmsao/renova/Sub.java \
  src/com/bmsao/renova/Detect.java \
  src/com/bmsao/renova/Tour.java \
  src/com/bmsao/renova/Cloud.java src/com/bmsao/renova/Update.java \
  tests/SubTest.java tests/DetectTest.java tests/TourTest.java \
  tests/CloudTest.java tests/UpdateTest.java tests/I18nTest.java
java -cp /tmp/renova-test SubTest
java -cp /tmp/renova-test DetectTest
java -cp /tmp/renova-test TourTest
java -cp /tmp/renova-test CloudTest
java -cp /tmp/renova-test UpdateTest
java -cp /tmp/renova-test I18nTest
```

## Roadmap

- [x] Publish APKs on Releases
- [x] Fixed signing key for releases (update in place without reinstalling)
- [x] More preset icon symbols
- [x] Dialog growing from the tapped card
- [x] Full payment history
- [x] Insights and forecast in Summary

Version history in [CHANGELOG.md](CHANGELOG.md). Want to help? See
[CONTRIBUTING.md](CONTRIBUTING.md).

## License

[MIT](LICENSE) — use, modify and distribute freely, keeping the copyright
notice.

---

<div align="center">

Made by **Bmsao** · Package `com.bmsao.renova`

</div>
