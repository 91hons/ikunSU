# Bundled RKP-Mfr-Auto-Match integration

Settings > ikunSU Hide also manages the RKP Manufacturer Auto-Match module
(`rkp_mfr_auto`, author Najip). It is a separate module from I/O Hide; both
sections live on the same page and are installed independently.

## Source and packaged artifact

- Upstream: <https://github.com/Najip/RKP-Mfr-Auto-Match> (GPL-3.0-only)
- Release used: `v0.4.8` (versionCode `1799958083`)
- Asset: `manager/app/src/main/assets/rkp/rkp-mfr-auto-v0.4.8.zip`
- ZIP SHA-256: `bcfd9bcbd0a4971441968cb94d82d5178da7d75ae3b7af7fa6d52c4fda2e6486`
- The ZIP is stored byte-for-byte as published at
  `https://github.com/Najip/RKP-Mfr-Auto-Match/releases/download/v0.4.8/rkp-mfr-auto-v0.4.8.zip`.
  It contains `module.prop`, installer and boot scripts, the WebUI, Zygisk
  libraries for arm64-v8a and armeabi-v7a, helpers and prebuilt `rkpvb` kernel
  objects for the Android 12-17 KMI variants. The upstream GPL-3.0 license is
  bundled next to the ZIP in `assets/rkp/LICENSE`.

The user-supplied source snapshot
(`RKP-Mfr-Auto-Match-main`, main branch after v0.4.8 with the single
`/data/adb/rkp_mfr_auto/state/` layout) was used to review the module. It has
only `module/lkm/ko/.gitkeep` and no prebuilt kernel objects, so it cannot be
assembled into a complete module from that directory. The official v0.4.8
release archive is used instead and is not modified.

## What the Manager page does

- Reads `/data/adb/modules_update/rkp_mfr_auto` and
  `/data/adb/modules/rkp_mfr_auto` and reports Root, installed version,
  disabled, pending-removal and pending-update states.
- Installs the bundled ZIP through the existing `ksud` module installation/log
  screen; it never installs automatically on opening the page.
- Enables or disables the module by removing or creating its `disable` marker
  in every located module directory, then re-reads and verifies the state.
  KernelSU applies this on the next device restart.
- Opens the module's own WebUI (`WebUIActivity`, module id `rkp_mfr_auto`) for
  the full upstream feature set: keybox/manufacturer status, app list, boot
  state, kernel-object load, logs and updates. The button is hidden while the
  module is disabled, pending removal, or only staged in `modules_update`
  (pending installation/update): the WebUI activity only serves an active
  `/data/adb/modules/<id>/webroot`.
- Does not duplicate the upstream settings in native code; the module's state
  format and scripts remain owned by upstream and can change between releases.

## Requirements and limits

- A keystore module that provides an RKP keybox (for example qwq233/Oh My
  Keymint) and a Zygisk provider (ReZygisk, Zygisk Next, etc.), or a compatible
  bundled kernel object, are required by upstream for the spoofing to work.
- The Manager only reports installation and module state; it does not verify
  that a keybox was found or that spoofing is active. The upstream WebUI shows
  the actual status.
- Runtime behaviour was not validated on a physical device when this feature
  was first integrated. The release-signing checks below were added later.

## Verification

2026-12-20, Gradle 9.9.3 / JDK 24, Manager built from a synced copy of this
source (the repository path contains non-ASCII characters):

- `:app:compileDebugKotlin` and `:app:compileDebugUnitTestKotlin`: passed.
- `:app:testDebugUnitTest`: 15 suites, 122 tests, 0 failures/errors/skips.
  Includes 9 `IoHideConfigTest` cases, among them the new
  `addingPackagesAutoEnablesHidingForMainAndSecondaryProcesses`.
- `:app:assembleDebug`: produced the debug APK
  `ikunSU_v3.3.2-8-gaa2bf79f-ikunSU.11_32770-debug.apk` with the bundled RKP
  ZIP and I/O Hide assets.
- `:app:lintDebug`: passed; no lint finding in the files changed for this
  feature (other pre-existing project findings remain outside this scope).

The release build also corrected libsu stdout collection in the RKP repository,
which had left the installed-version label empty. On the rooted Android 17
device the page showed the installed version `v0.4.8`; disabling the module
created its `disable` marker and updated the status, and enabling it again
removed the marker. The signed release APK was built with the permanent key and
its signature verified. The RKP WebUI installation flow and actual RKP
spoofing were not exercised by these checks.
