# Changelog

All notable changes to Ghost Mode are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), versions follow [Semantic Versioning](https://semver.org/).
Russian release notes for every version are published on the [Releases](https://github.com/Foxlape/GhostMode/releases) page.

## [Unreleased]

### Added

- **Send report.** Diagnostics, and the card that says calls may still come through, now have a "Send report" button.
  It sends the developer the command log, diagnostics, Android's records of recent restarts and system crashes, and
  the phone and IMS logs from the last few minutes, cleaned by the same filter as the log. Nothing is sent until you
  tap Send, you can read the whole report first, and you get a code to paste into your GitHub issue. Reports are kept
  for 90 days. The server that receives them is in [`server/report-worker`](server/report-worker).

## [0.3.7] — 2026-12-13

### Added

- **Ghost Mode can start Shizuku by itself.** With [thedjchi's Shizuku](https://github.com/thedjchi/Shizuku) and
  [Shizuku Next](https://github.com/rushiranpise/Shizuku-Next), paste its auth token (Shizuku → View intents) in
  Settings, and Ghost Mode tries to start Shizuku whenever it finds it stopped, including before a schedule turns the
  mode on. The token is stored encrypted. Settings show this only when that Shizuku is installed; with the regular
  Shizuku nothing changes. Contributed by [maartix1](https://github.com/maartix1) in
  [#46](https://github.com/Foxlape/GhostMode/pull/46).

- **Turkish.** Ghost Mode can now be switched to Turkish in Settings → Language
  ([#42](https://github.com/Foxlape/GhostMode/issues/42)).
- **Polish.** Ghost Mode can now be switched to Polish in Settings → Language. Contributed by
  [maartix1](https://github.com/maartix1) in [#47](https://github.com/Foxlape/GhostMode/pull/47).

### Fixed

- **Samsung: Samsung's IMS app is no longer disabled.** With it disabled, a Galaxy S23 Ultra restarted in a loop that
  went on even after Ghost Mode was uninstalled ([#36](https://github.com/Foxlape/GhostMode/issues/36)), and a Galaxy
  Z Fold restarted on every incoming call ([#7](https://github.com/Foxlape/GhostMode/issues/7)). The disabled state
  outlived the restart while Shizuku access didn't, so Ghost Mode couldn't undo it. The Samsung preset and the
  Universal preset now leave the IMS app enabled, and if an older version disabled it, the new version turns it back
  on by itself as soon as it has access: right after the update, at boot or when the app opens. On carriers that keep
  VoLTE on, Ghost Mode still unbinds the IMS service until the next restart where that works; where it doesn't, the
  home screen now says that calls may come through instead of offering a restart, which no longer helps.
- **Works with OmniShizuku.** The OmniShizuku fork refused the name Ghost Mode gives its helper service, so every
  command failed with "Illegal characters in tag". The name now uses only the characters it accepts, and if a Shizuku
  fork still refuses the helper, commands run through Shizuku directly
  ([#41](https://github.com/Foxlape/GhostMode/issues/41)).

## [0.3.6] — 2026-12-09

### Added

- **Arabic, with a right-to-left layout.** Ghost Mode can now be switched to Arabic in Settings → Language. Screens,
  the week chart, the day picker and the widget follow the right-to-left direction, while commands, the log and the
  preset editor stay left to right so they read correctly. Contributed by
  [GaintCatPerson](https://github.com/GaintCatPerson) in [#33](https://github.com/Foxlape/GhostMode/pull/33).
- **A preset that fits the phone is picked on a fresh install.** On first start Ghost Mode looks at the phone's maker
  and system name and picks the matching built-in preset: Samsung One UI, Xiaomi / Redmi / POCO, OnePlus, vivo / iQOO,
  or Stock for Pixel, Motorola and Nothing. Phones on Android 9–11 get the Android 9–11 preset, and a phone it doesn't
  recognise stays on Universal. Updating from an earlier version keeps the preset you had, and you can still pick
  another one by hand. Contributed by [maartix1](https://github.com/maartix1) in
  [#29](https://github.com/Foxlape/GhostMode/pull/29).

### Fixed

- **A restore command that fails is no longer forgotten.** When a command that puts a setting back failed at turn-off,
  Ghost Mode forgot what it still had to restore, and if every command failed the mode stayed on. Now it always turns
  off, remembers the commands that failed and offers on the home screen to retry them, or to dismiss them and keep the
  settings as they are. Until then it doesn't turn on again, so the settings it saves aren't mixed up with
  half-restored ones. Contributed by [maartix1](https://github.com/maartix1) in
  [#32](https://github.com/Foxlape/GhostMode/pull/32).
- **Shizuku on Android 17.** Shizuku can't start the small helper Ghost Mode runs its commands in on Android 17
  ([Shizuku#2800](https://github.com/RikkaApps/Shizuku/issues/2800)), so turning the mode on kept loading and every
  command failed with "binding timed out". Now, when the helper doesn't come up within 3 seconds, Ghost Mode asks
  Shizuku to run the commands itself, and the commands after that don't wait for the helper again. This should let it
  work with the regular Shizuku on Android 17. Ghost Mode also recognises
  [Nightzuku](https://github.com/kerneldroid/Nightzuku), a Shizuku fork for Android 17
  ([#37](https://github.com/Foxlape/GhostMode/issues/37), [#7](https://github.com/Foxlape/GhostMode/issues/7)).
- **The Quick Settings tile follows the mode again.** When the widget, a schedule or an automation turned Ghost Mode
  on, the tile kept showing it off, and tapping it then turned the mode off. Android ignored the app's requests to
  redraw the tile because it wasn't declared as a tile that updates itself; now it is
  ([#21](https://github.com/Foxlape/GhostMode/issues/21)).
- **Diagnostics no longer says mobile data isn't connected while you're on Wi-Fi.** Most phones drop the mobile
  connection on Wi-Fi, so the row said "Not connected" even though mobile data worked. When mobile data is switched on
  but can't be checked, it now says "Switched on (Wi-Fi in use)" in grey
  ([#21](https://github.com/Foxlape/GhostMode/issues/21)).

## [0.3.5] — 2026-12-03

### Changed

- **The SIM choice shows carrier names instead of "SIM 1" and "SIM 2".** The home screen, the SIM tile and the SIM
  sheet name the carrier of each SIM, and a boxed 1 or 2 icon tells which slot it is in. A phone that doesn't report
  the name still shows "SIM 1" or "SIM 2". An empty slot is called "SIM 1 (empty)", is greyed out and can't be chosen.
  A SIM counts as empty only when the phone says so, so a SIM with no carrier name stays selectable. Two SIMs of the
  same carrier get their slot added to the name, and a screen reader also says the slot number. "Both SIMs" is now
  "All SIMs", and it says so when only one SIM is inserted. Contributed by [Exitium-DEV](https://github.com/Exitium-DEV)
  in [#25](https://github.com/Foxlape/GhostMode/pull/25).

### Fixed

- **Diagnostics showed an old reading ([#21](https://github.com/Foxlape/GhostMode/issues/21)).** The Diagnostics screen
  read the modem state only the first time it was opened and kept showing that result until "Check again" was tapped.
  It now reads again every time it's opened and after every turn-on or turn-off. If a turn-on is still running, it
  waits for it instead of saying it has no access.
- **Samsung: "Try again" could restart the phone again ([#7](https://github.com/Foxlape/GhostMode/issues/7)).** On a
  Galaxy Z Fold the phone restarted by itself about 10 seconds after "Try again" unbound the IMS service. If the phone
  restarts by itself again after "Try again", that answer is now final: the restart card says so, "Try again" is gone,
  and Ghost Mode asks for a restart on that phone from then on.
- When a SIM's network types were reset to all types, the note in the command log always named SIM 1, even when it was
  about SIM 2.

## [0.3.4] — 2026-12-02

### Added

- **Follow the work profile ([#23](https://github.com/Foxlape/GhostMode/issues/23)).** A new switch in Settings → Mode
  turns Ghost Mode on while the work profile is paused and off again when it resumes, on the SIMs chosen on the home
  screen. A mode you turned on yourself is left alone. Off by default, and the switch only shows when a work profile
  is set up. Android reports a paused or resumed work profile only to a running app, so while the switch is on a
  silent, minimised notification keeps the app running in the background. Contributed by
  [Exitium-DEV](https://github.com/Exitium-DEV) in [#24](https://github.com/Foxlape/GhostMode/pull/24).
- **Samsung: "Calls are blocked" button ([#21](https://github.com/Foxlape/GhostMode/issues/21)).** The "Check that
  calls are blocked" card couldn't be closed. Once you've called yourself and it didn't ring, tap "Calls are blocked":
  the card goes away and isn't shown again on later turn-ons.
- **Samsung: take back "By itself" ([#7](https://github.com/Foxlape/GhostMode/issues/7)).** Answering that the phone
  restarted by itself switched the no-restart method off on that phone for good, and only clearing the app's data
  brought it back. The restart card now says why it's asking for a restart and has a "Try again" button that unbinds
  the IMS service again right away. If the phone really does restart by itself after that, the question comes back.

### Changed

- The answers to "Did you restart the phone?" now read "No, by itself" and "Yes, I did".

### Fixed

- **Quick Settings tile ([#21](https://github.com/Foxlape/GhostMode/issues/21)).** A tap could get lost when the shade
  was closed while the app was still connecting to Shizuku or root, and a second tap during a long turn-on could undo
  the first one. The tile now shows "busy" right away, ignores taps until it's done and finishes the toggle even if the
  shade is closed. This may not be everything that was wrong with the tile on Samsung.

## [0.3.3] — 2026-12-02

### Added

- **Brazilian Portuguese ([#20](https://github.com/Foxlape/GhostMode/issues/20)).** The whole app is translated and the
  language can be picked in Settings → Language.

### Fixed

- **Samsung: 0.3.2 could skip the IMS unbinding that worked in 0.2.6
  ([#21](https://github.com/Foxlape/GhostMode/issues/21)).** 0.3.2 checked with `pidof` whether the disabled IMS service
  was still running before unbinding it, and took an empty answer for "stopped". Right after disabling, that answer
  may be wrong, which is the likely reason calls came through with no warning. The unbinding now always comes first, and
  the running check only counts when the mode is re-applied after a restart. Not tested on a Samsung yet.

## [0.3.2] — 2026-11-29

### Added

- **Restart button for Samsung ([#7](https://github.com/Foxlape/GhostMode/issues/7)).** When the carrier forces VoLTE
  back on and the IMS service can't be unbound, the home screen shows "Restart to finish" with a Restart button instead
  of a message telling you to reboot. A notification says the same when the schedule or an automation app turned the
  mode on. A restart is what testers confirmed to work: the mode stays on and the disabled IMS service doesn't start
  again. After the experimental unbinding, the home screen asks you to check with a call and offers the same button.
- Diagnostics show the boot reason and its history.

### Changed

- **The safety check for IMS unbinding asks instead of guessing ([#7](https://github.com/Foxlape/GhostMode/issues/7)).**
  0.2.6 to 0.3.1 used the boot reason to decide whether a restart while the service was unbound was a crash. On Samsung
  it took normal restarts for crashes too and switched the no-restart method off for good. Now the home screen asks
  whether you restarted the phone yourself, and nothing is unbound until you answer. Restarts from the app's own button
  don't count. Phones blocked by the old check get the question once.

### Fixed

- **Another "reboot needed" right after the reboot.** Turning on or re-applying after a restart could ask for one more
  restart, because the carrier flips the VoLTE switch back even when the IMS service is gone. Ghost Mode now checks
  whether the disabled IMS service is actually running.

## [0.3.1] — 2026-11-28

### Added

- **Seconds and exact end times for automation timers ([#14](https://github.com/Foxlape/GhostMode/issues/14)).** A
  broadcast can now set `seconds` or `until` (Unix time in seconds or milliseconds) besides `minutes`, and `minutes`
  takes fractions such as `1.5`. Numbers may come as int, long, float, double or string; 0.3.0 ignored everything except
  int, long and string.

### Changed

- **A broadcast with a broken timer no longer turns the mode on.** In 0.3.0 a wrong `minutes` value was dropped and the
  mode stayed on with no timer. Now nothing changes, and the command log names the extra that was wrong.

## [0.3.0] — 2026-11-28

### Added

- **Several schedule windows, like alarms ([#14](https://github.com/Foxlape/GhostMode/issues/14)).** The schedule is
  now a list of time windows, each with its own days and its own switch: weekdays 8:00 – 12:00 and 13:00 – 20:00 with a
  lunch break, weekend mornings 5:00 – 12:00, and so on. Ghost Mode is on while any window is active, so windows may
  overlap. A window that ends while another one is running leaves the mode on, and the end of one window doesn't undo
  a change you made by hand inside another. The single window from 0.2.x becomes the first entry and keeps its on/off
  state.
- **Automation apps ([#14](https://github.com/Foxlape/GhostMode/issues/14)).** Tasker, Automate, MacroDroid or `adb` can
  turn Ghost Mode on, off or toggle it with a broadcast (`com.ghostmode.app.action.TURN_ON`, `TURN_OFF`, `TOGGLE`, with
  an optional `minutes` extra for the auto turn-off timer). That also covers conditions such as "only while Wi-Fi is
  off". Off by default: Settings → Automation. Requests that arrive while it is off are noted in the command log.

### Fixed

- **Diagnostics listed unrelated apps as disabled IMS packages ([#7](https://github.com/Foxlape/GhostMode/issues/7)).**
  Any package with "ims" in its name counted, so `acidburn.stims` showed up and "Enable packages" failed on it with a
  `SecurityException`. Only packages with a name part starting with "ims" count now, such as `com.sec.imsservice` or
  `org.codeaurora.ims`. The same check decides which disabled packages appear in the command log.
- **The IMS package list in diagnostics failed on Samsung with Secure Folder.** It now asks for user 0 only, like the
  disabled-package list since 0.2.4.

## [0.2.6] — 2026-11-28

### Changed

- **Samsung: no reboot when the carrier forces VoLTE back on ([#7](https://github.com/Foxlape/GhostMode/issues/7)),
  experimental.** Samsung binds its IMS app as the carrier's IMS service, and that process keeps running after the
  package is disabled. Ghost Mode now unbinds it from telephony with `cmd phone ims set-ims-service`, an override that
  Shizuku is allowed to set and that Android keeps until Ghost Mode is turned off or the phone reboots. Turning Ghost Mode
  off clears the override, so VoLTE should come back without a reboot too. If the IMS service is not bound as the
  carrier's, the app still asks for a reboot. Nobody has tested this on a Samsung yet, so there is a safety net: if the
  phone reboots while the IMS service is unbound and the user didn't restart it (checked with `sys.boot.reason`), Ghost
  Mode stops unbinding on that phone and asks for a reboot instead, as in 0.2.4.

### Removed

- **The "Stop IMS without a reboot" switch from 0.2.5.** Crashing Samsung's IMS service with `am crash` made a tester's
  phone reboot by itself, and calls still came through afterwards.

### Fixed

- **A reboot while Ghost Mode is turning on no longer loses its state.** The app used to save what it changed only after
  the last VoLTE check, which waits a few seconds. If the phone rebooted or the app was closed during that wait, Ghost
  Mode showed as off and could not undo its changes. It now saves them before the check.

## [0.2.5] — 2026-11-26

### Added

- **Experimental: stop Samsung IMS without a reboot ([#7](https://github.com/Foxlape/GhostMode/issues/7)).** A new
  switch in Settings (Samsung only, off by default). When the carrier turns VoLTE back on, Ghost Mode runs `am crash`
  on the disabled IMS service and checks whether it stayed down. If Android starts it again, the app still asks for a
  reboot. If calls don't come back after turning Ghost Mode off, a reboot fixes it.

## [0.2.4] — 2026-11-16

### Added

- **Schedule by day of the week ([#11](https://github.com/Foxlape/GhostMode/issues/11)).** Pick the days the schedule
  runs on, e.g. Monday to Friday, 8:00 to 20:00. A window that crosses midnight belongs to the day it starts on. Existing
  schedules keep running every day.

### Fixed

- **Samsung with Secure Folder or Dual Messenger.** `pm list packages -d` failed with a `SecurityException` for the
  second profile, so Ghost Mode could not tell which IMS packages were already disabled. It now asks for user 0 only.

## [0.2.3] — 2026-11-04

### Added

- **Simplified Chinese** interface ([#8](https://github.com/Foxlape/GhostMode/issues/8)).

## [0.2.2] — 2026-10-31

### Fixed

- **Samsung One UI: calls kept coming through ([#7](https://github.com/Foxlape/GhostMode/issues/7)).** The preset wrote
  settings Samsung's IMS service does not use, and `com.sec.imsservice` is a persistent app, so disabling the package
  does not stop it until a reboot. The preset now uses Samsung's own per-SIM switches for VoLTE, video calls and Wi-Fi
  Calling, which take effect at once, and restores them on turn-off.
- **Carriers that require VoLTE.** Samsung turns VoLTE back on for such carriers (Jio). Ghost Mode now checks the
  switch a few seconds later and asks for a reboot instead of silently staying ineffective.
- **Stack trace in the log on Samsung.** The protected `CARRIER_CONFIG_CHANGED` broadcast, which Android rejects for
  Shizuku on every toggle, is no longer sent.
- **`preferred_network_mode` format on dual-modem phones.** Devices storing one value per modem (`26,26`) keep that
  format instead of getting a single value.

### Added

- **More detailed diagnostics:** device and firmware, carrier code, network registration, IMS registration and whether
  the IMS process is running.
- **Private logs.** Phone numbers, IMEI, IMSI, ICCID, IP and MAC addresses and emails are removed automatically before
  they reach the command log, and the log no longer lists unrelated disabled or system-wide apps. See
  [Privacy](README.md#privacy).

## [0.2.1] — 2026-10-08

### Fixed

- **"On" while calls still came through ([#6](https://github.com/Foxlape/GhostMode/issues/6)).** IMS packages are
  disabled with `|| true`, so when the system refused, the app still reported success. Ghost Mode now checks the
  result and warns that the IMS service is still active and VoLTE / Wi-Fi Calling calls may get through.
- **Samsung One UI preset** also disables the IMS service package the system actually uses, in case newer One UI
  releases ship it under a different name.

## [0.2.0] — 2026-09-27

A rework of the core and a new interface. The main goal of this release is that turning Ghost Mode **off** always
returns the phone to exactly the state it was in before — whatever happens in between.

### Fixed

- **Restore after switching preset or SIM.** Turning off used the preset and SIM mode selected *at that moment*.
  Switching them while the mode was on ran the wrong restore commands — for example, Samsung IMS packages stayed
  disabled. The app now records what it applied and reverts exactly that.
- **Universal preset left VoLTE broken.** It disabled the detected IMS service (e.g. `com.shannon.imsservice` on
  Pixel) but never re-enabled it. Disabled packages are now tracked and re-enabled on turn-off; packages you had
  disabled yourself stay untouched. Diagnostics offer a one-tap repair for packages left disabled by older versions.
- **`preferred_network_mode` restored to `0`.** Samsung and Android 9–11 presets wrote `0` (GSM/WCDMA only, no LTE)
  on turn-off. Every `settings put` key is now restored to its original value (or deleted if it did not exist); the
  same applies to the Samsung VoLTE switches, which were always forced back on.
- **Stale network mask.** The original mask was captured once and reused forever. It is now captured on every
  activation; an LTE-only reading is never taken as the original. Android builds that print network type names
  instead of a bitmask are parsed correctly instead of falling back to "all networks".
- **Reboot handling.** After a reboot the app reset its state to "off", although most changes (mask, settings,
  disabled packages) survive a reboot — the phone could stay LTE-only or unreachable without the app knowing. Now the
  mode is re-applied automatically when root or Sui is available; otherwise a notification offers *Re-apply* or
  *Turn off*.
- **Schedule, timer, widget, notification action and shortcuts** failed silently on Shizuku when the app process was
  not running, because the Shizuku binder arrives asynchronously. They now wait for it.
- **One shell connection for the whole app.** Every component created its own Shizuku connection; when one of them
  unbound, it killed the service used by the others. Toggles from the tile and the app could also run at the same
  time. Everything now shares one connection and one lock.
- **Shizuku restarts.** After Shizuku was restarted, all commands timed out until the app was restarted. A race while
  binding the service could also cause 10-second timeouts.
- **Root command timeout** was never enforced: output was read before waiting, so a hanging command blocked forever.
- **Auto turn-off timer** was not cancelled by a manual turn-off and could switch off a later session.
- **Launcher shortcuts** ran again on every screen rotation, theme or language change.
- **Leaving the app during a toggle** could cancel the command sequence halfway.
- **Update check never worked** — the `INTERNET` permission was missing.
- **English UI showed Russian texts** for built-in presets, log notes and import messages.
- *About* showed a stale version number; duration units were not translated.
- Diagnostics always reported mobile data as active — it is now actually checked.
- Statistics ignored sessions crossing midnight or the 7-day boundary.
- The chosen language was lost after a restart on Android 12 and older.
- White flash on start in the dark theme; missing edge-to-edge layout before Android 15.
- An unexpected error in the schedule receiver could crash the app.
- Removed the empty "Buy me a coffee" dialog.
- "Both SIMs" on a single-SIM phone ran every slot-specific command against the empty slot and reported errors;
  slots without a ready SIM card are now skipped.
- "Add Quick Settings tile" did nothing when the tile was already added or the firmware does not support the
  request; the result is now shown, with manual instructions when needed.

### Added

- **New interface.** Three tabs (Home, Presets, Settings); a large animated switch; live status (active time,
  preset, SIM); auto turn-off timer on the home screen; quick tiles for SIM, schedule, statistics and diagnostics;
  alert cards only when something needs attention (access, reboot, exact alarms, battery, update).
- Presets: every command is visible; placeholders `{{SAVED_MASK}}`, `{{IMS_PACKAGES}}` and `-s 0` are documented in
  the editor.
- Diagnostics per SIM: network types, bound IMS service, mobile data, disabled IMS packages with a repair action.
- Statistics: 7-day chart and recent sessions.
- Command log: full-screen, copy the whole log for bug reports.
- Dynamic colors (Android 12+), redesigned widget, launcher icon and Quick Settings tile states.
- Fastlane metadata for F-Droid / IzzyOnDroid ([#3](https://github.com/Foxlape/GhostMode/issues/3)).

### Changed

- The update check is **opt-in** and off by default; without it the app never accesses the network.
- *Download Shizuku* opens the latest release on GitHub instead of Google Play, which is missing or disabled on many
  phones.
- The preset and SIM selection are locked while the mode is on.
- Importing presets shows every command and requires confirmation — imported commands run with shell/root rights.
- The Quick Settings tile asks to unlock the device first on a secure lock screen.
- A partial failure is reported ("some commands failed") with a shortcut to the log.
- The dependency-metadata block is no longer embedded in the APK; app data is excluded from backups and device
  transfer (it is device-specific modem state).
- `versionCode` scheme is now `major × 10000 + minor × 100 + patch` (0.2.0 → 200).

## [0.1.16] — 2026-08-30

### Changed
- Samsung One UI preset: turns off `volte_vt_enabled` and `enhanced_4g_mode_enabled` and sends
  `CARRIER_CONFIG_CHANGED` so the modem drops VoLTE registration without a reboot. Both keys are set back to `1` on
  turn-off.

## [0.1.15] — 2026-08-29

### Added
- Diagnostics dump `volte`/`ims` keys from the `secure`, `global` and `system` settings tables.

### Changed
- Samsung One UI preset description mentions that some models drop VoLTE registration only after a reboot.

## [0.1.14] — 2026-08-28

### Added
- Diagnostics list installed IMS packages (`pm list packages | grep -i ims`).

### Removed
- `com.sec.ims` from the Samsung preset — the package does not exist on the S24 Ultra.

## [0.1.13] — 2026-08-26

### Changed
- Samsung One UI preset disables both Samsung IMS stacks (`com.sec.imsservice` and
  `com.samsung.android.imsservice`); missing packages no longer fail the preset.

## [0.1.12] — 2026-08-25

### Fixed
- Diagnostics read the real modem state instead of assuming "blocked" while the mode was on.

### Changed
- Samsung One UI preset for S24-class devices: IMS disabled at the telephony level, LTE-only mask and
  `preferred_network_mode` LTE-only for every subscription.

## [0.1.11] — 2026-08-21

### Added
- Update check against GitHub Releases.
- Theme selection: system, dark, light.
- Prompt to disable battery optimization so the schedule and timer fire on time.
- Auto turn-off timer: 30 min, 1 h, 2 h, until morning.
- Launcher shortcuts: turn on, turn off, turn on for 1 hour.

## [0.1.10] — 2026-08-21

### Security
- Signing passwords removed from the repository; release signing reads `keystore.properties` or environment variables.
  The signing key itself did not change.

### Fixed
- Shell commands (`su`, `sh`, Shizuku) time out instead of hanging the app in the "running" state.
- Shizuku user service reconnects after a disconnect; binding times out after 10 s.
- Simultaneous toggles from the tile, widget and schedule no longer corrupt the state.
- The mode is reported as off only when restore commands actually succeeded.
- Statistics no longer show negative durations while the mode is on.

## [0.1.9] — 2026-08-21

### Added
- Dual SIM: block calls on SIM 1, SIM 2 or both. Network masks are saved and restored per SIM.

## [0.1.8] — 2026-08-20

### Fixed
- Quick Settings tile did not update when the mode was toggled in the app.

### Added
- Tile subtitle with the current state (Android 10+).

## [0.1.7] — 2026-08-20

### Fixed
- State is synchronised between the tile, widget, app, schedule and notification.
- The status notification can no longer be swiped away while the mode is on.

## [0.1.6] — 2026-08-20

### Fixed
- Tile and widget clicks were dropped before the root backend finished initialising.
- Status notification on Android 13+: runtime `POST_NOTIFICATIONS` request; the foreground service was replaced by a
  plain notification with a "Turn off" action.

### Added
- Unit tests for the controller, shell executor and schedule logic.

## [0.1.5] — 2026-08-20

### Fixed
- Shizuku forks (Sui, Nightzuku and others) were reported as "not installed"
  ([#1](https://github.com/Foxlape/GhostMode/issues/1)).
- Toggling from the tile and widget with root on OxygenOS, HyperOS and One UI.
- The mode was shown as on after a reboot when no schedule was set.

## [0.1.4] — 2026-08-18

### Added
- Menu action to add the Quick Settings tile (Android 13+).

## [0.1.3] — 2026-08-18

### Changed
- Diagnostics show a readable summary (calls, mobile data, network mode, IMS) instead of raw command output.

## [0.1.2] — 2026-08-18

### Changed
- Navigation drawer replaced with a top-bar menu; presets shown as a grid or a list.

### Fixed
- Status notification appeared when the mode was off.
- Long-pressing the Quick Settings tile opens the app.

### Security
- Pinned GitHub Actions to commit SHAs; app data backup disabled.

## [0.1.1] — 2026-08-17

### Added
- Separate screens for diagnostics, command log and settings (navigation drawer).
- Link to download Shizuku when it is not installed.

## [0.1.0] — 2026-08-17

First public release: Shizuku and root backends, presets for Pixel / AOSP, Xiaomi, Samsung, OnePlus, vivo and
Android 9–11, custom presets with JSON import/export, Quick Settings tile, home screen widget, daily schedule,
usage statistics, English and Russian UI.

[0.3.7]: https://github.com/Foxlape/GhostMode/compare/v0.3.6...v0.3.7
[0.3.6]: https://github.com/Foxlape/GhostMode/compare/v0.3.5...v0.3.6
[0.3.5]: https://github.com/Foxlape/GhostMode/compare/v0.3.4...v0.3.5
[0.3.4]: https://github.com/Foxlape/GhostMode/compare/v0.3.3...v0.3.4
[0.3.3]: https://github.com/Foxlape/GhostMode/compare/v0.3.2...v0.3.3
[0.3.2]: https://github.com/Foxlape/GhostMode/compare/v0.3.1...v0.3.2
[0.3.1]: https://github.com/Foxlape/GhostMode/compare/v0.3.0...v0.3.1
[0.3.0]: https://github.com/Foxlape/GhostMode/compare/v0.2.6...v0.3.0
[0.2.6]: https://github.com/Foxlape/GhostMode/compare/v0.2.5...v0.2.6
[0.2.5]: https://github.com/Foxlape/GhostMode/compare/v0.2.4...v0.2.5
[0.2.4]: https://github.com/Foxlape/GhostMode/compare/v0.2.3...v0.2.4
[0.2.3]: https://github.com/Foxlape/GhostMode/compare/v0.2.2...v0.2.3
[0.2.2]: https://github.com/Foxlape/GhostMode/compare/v0.2.1...v0.2.2
[0.2.1]: https://github.com/Foxlape/GhostMode/compare/v0.2.0...v0.2.1
[0.2.0]: https://github.com/Foxlape/GhostMode/compare/v0.1.16...v0.2.0
[0.1.16]: https://github.com/Foxlape/GhostMode/compare/v0.1.15...v0.1.16
[0.1.15]: https://github.com/Foxlape/GhostMode/compare/v0.1.14...v0.1.15
[0.1.14]: https://github.com/Foxlape/GhostMode/compare/v0.1.13...v0.1.14
[0.1.13]: https://github.com/Foxlape/GhostMode/compare/v0.1.12...v0.1.13
[0.1.12]: https://github.com/Foxlape/GhostMode/compare/v0.1.11...v0.1.12
[0.1.11]: https://github.com/Foxlape/GhostMode/compare/v0.1.10...v0.1.11
[0.1.10]: https://github.com/Foxlape/GhostMode/compare/v0.1.9...v0.1.10
[0.1.9]: https://github.com/Foxlape/GhostMode/compare/v0.1.8...v0.1.9
[0.1.8]: https://github.com/Foxlape/GhostMode/compare/v0.1.7...v0.1.8
[0.1.7]: https://github.com/Foxlape/GhostMode/compare/v0.1.6...v0.1.7
[0.1.6]: https://github.com/Foxlape/GhostMode/compare/v0.1.5...v0.1.6
[0.1.5]: https://github.com/Foxlape/GhostMode/compare/v0.1.4...v0.1.5
[0.1.4]: https://github.com/Foxlape/GhostMode/compare/v0.1.3...v0.1.4
[0.1.3]: https://github.com/Foxlape/GhostMode/compare/v0.1.2...v0.1.3
[0.1.2]: https://github.com/Foxlape/GhostMode/compare/v0.1.1...v0.1.2
[0.1.1]: https://github.com/Foxlape/GhostMode/compare/v0.1.0...v0.1.1
[0.1.0]: https://github.com/Foxlape/GhostMode/releases/tag/v0.1.0
