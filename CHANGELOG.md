# Changelog

## [v13.4.2] : 2026-12-31

- Fixed: leaving or opening the app while an alarm rings no longer stops NFC tags from working, and no longer dismisses the alarm by itself.

## [v13.4.1] : 2026-12-31

- Same app as 13.4.0, new build number.
- Store description: QR codes and the camera are mentioned.

## [v13.4.0] : 2026-12-30

- Added: scan or create a code in Settings › **Manage QR codes** (**+**).
- Fixed: rotating the phone while renaming a QR code left a dialog that did not save. It now closes.

## [v13.3.0] : 2026-12-30

- Added: add an NFC tag in Settings › **Manage NFC tags** (**+**).
- Changed: **Manage NFC tags** always shows on phones with NFC, also with no saved tags.
- Added: **Decrease each snooze by** in seconds too, from 1 second.
- Changed: a shrinking snooze stops at 1 second, not at 1 minute.
- Added: long press **NFC** on the default alarm to choose its tags.
- Fixed: a new name of the default alarm did not show until the page was opened again.
- Fixed: alarm was silent when its sound folder was deleted or renamed. Now plays another sound or the phone's alarm sound.
- Fixed: **Set alarm** from another app added the same alarm again and again.
- Fixed: a deleted NFC tag stayed on the default alarm, so new alarms needed it.
- Fixed: the NFC tag scan of an alarm stopped working after leaving the app and coming back.
- Fixed: rotating the phone in a dialog of Settings › General or Appearance lost the choice. The dialog now closes.

## [v13.2.0] : 2026-12-29

- Added: **Preview** in Settings › Appearance › **Look**: see an alarm screen in full size, without sound.
- Changed: the message after a dismiss does not show the streak.

## [v13.1.1] : 2026-12-29

- App: same as 13.1.0. New build number only.

## [v13.1.0] : 2026-12-28

- Added: dismiss an alarm by scanning a **QR code** or product barcode. **QR** button on the alarm card, **Scan QR** on the alarm screen.
- Added: create a QR code in the app, print or share it. The phone's own camera app stops the alarm too.
- Added: Settings › **Manage QR codes**.
- Added: **QR** on the default alarm in Settings › General. New alarms start with it.
- Fixed: import cut a default alarm name at the first comma.
- Fixed: alarm with the default sound was silent after a reboot, until the first unlock. No sound file → the phone's own alarm sound.
- Fixed: moving the volume slider on a card swiped the card, and could delete the alarm.
- Fixed: volume buttons did not dismiss or snooze.
- Fixed: Undo right after a copy could leave an alarm that rings but is not in the list.
- Fixed: Sinric Pro log was deleted at each app start.
- Fixed: import skipped the default speech rate and widget text sizes.
- Fixed: import of a damaged file crashed, or said "Import completed".
- Added: Sleep settings are in the export.
- Fixed: default alarm lost **Volume dismiss** and the speech rate.
- Fixed: flashlight and vibration previews stayed on after Back.
- Fixed: QR link said "Wrong code" when two alarms rang.
- Fixed: QR codes and NFC tags could be saved without a name.
- Changed: **Dismiss** in the notification opens the alarm screen, where you hold or slide.
- Changed: **Cancel** in the time picker of a new alarm removes it.
- Changed: the card says when an alarm has no sound.
- Fixed: crash when opening the NFC options of an alarm that already has a tag (since 13.0.0).
- Camera broken → the normal dismiss button shows up, also when NFC is on.
- Added: 6 alarm screens: Sunrise (default), Rings, Moon night, Wave, Mountains, Aurora. Settings › Appearance › **Look**.
- Changed: hold **Dismiss** for 1 second, or slide it on Moon night and Wave. Snooze is one tap.
- Removed: the two old alarm screens. Everyone gets Sunrise.
- Changed: the font of the whole app is **Rubik**.
- New permission: `CAMERA`, only to read codes.
- Database: version 55. Existing alarms start with QR off.

## [v13.0.11] : 2026-12-28

- App: same as 13.0.10. New build number only.

## [v13.0.10] : 2026-12-28

- Changed: app icon: the W of Wakey as one thin wave.

## [v13.0.9] : 2026-12-28

- Changed: app icon: four thin NFC waves, no sun.

## [v13.0.8] : 2026-12-28

- Changed: app icon: sun docked to the left edge, waves to the right.

## [v13.0.7] : 2026-12-28

- Changed: default color of the alarm name, AM and PM is green `#54AD90`, not gray. Colors you picked stay.
- Changed: app icon on its side: sun on the right, waves to the left.
- Removed: the 8:00 "Work" alarm that was added on first start. The list starts empty.

## [v13.0.6] : 2026-12-27

- App: same as 13.0.5.
- Changed: Google Play listing: new texts, screenshots, icon and banner.

## [v13.0.5] : 2026-12-27

- Changed: days and buttons that are off are a clear gray, not almost black.
- Changed: an alarm card tapped while it opens or closes turns around from where it is.
- Changed: Sleep pages slide in from the side, and back the same way. No movement if the phone's animations are off.
- Changed: rounder time boxes, more space in the NFC ring, rounded glow on the tabs.
- Added: Privacy policy in Settings › About.
- Removed: Support development in Settings, with the Google Play billing permission.

## [v13.0.4] : 2026-12-27

- Changed: the buttons of the Sleep tab are navy, not gray.
- Changed: clock font is IBM Plex Sans (Sleep tab, Statistics, ringing alarm).
- Changed: sleep cycles are shown as a ring with the number in it, not bars.
- Changed: app icon without the black strip at the bottom.

## [v13.0.3] : 2026-12-27

- Changed: the Alarms page has the design of the old app again (cards, next alarm line, + in the center), in blue.
- Changed: default color of the days is blue, of the name light gray.
- Fixed: Next and Back on the first-start pages were hard to tap. Bigger, and away from the screen edge.

## [v13.0.1] : 2026-12-27

- First signed build of NFC Wakey Alarm.
- Changed: file names are `NFCWakey-<version>-phone` (APK and AAB).

## [v13.0.0] : 2026-12-27

- Changed: new name **NFC Wakey Alarm**, new icon, new package `com.sudox.nfcwakey`. It is a separate app: Export in the old one, Import in this one.
- Changed: new look on every screen. Pure black, dark gray cards, blue accent. Sunrise on the alarm screen.
- Added: streak of alarms without a snooze. In Statistics, on the alarm screen and after a dismiss.
- Added: time to get up, snoozes included.
- Added: **Statistics** tab, animated. It was a page in Settings.
- Added: **Decrease each snooze by** (Alarm › Snooze). Never under 1 minute.
- Fixed: one swipe could count as two dismisses or two snoozes.
- Fixed: the default alarm did not save **Volume snooze**.
- Fixed: the top of the page could be hidden after an alarm.
- Changed: an import from the old app keeps the new default colors. Colors you picked still come over.
- Changed: file names are `NFCWakey-<version>` (APK and AAB).
- Removed: timers.
- Changed: alarm database schema 54. Existing timers are deleted.

## [v12.8.1] : 2026-12-19

- Added: **Sleep** tab (Wakey sleep-cycle calculator). Wake time → bedtimes. "Sleep now" → wake times.
- Added: tap a result → one-time alarm here (default alarm settings).
- Added: up to 8 saved wake times, favorite sleep time, cycle and fall-asleep settings (gear).
- Changed: needs Android 8.0+ (minSdk 26).
- Changed: bottom bar has 4 tabs, labels always shown.

## [v12.7.16] : 2026-12-18

- Added: Sinric Pro icon on the alarm card: green = on, gray = off. Tap: on/off. Long press: options. Shown only when the Sinric Pro keys are set.
- Added: same icon on Settings › General › Default alarm sets the default for new alarms.

## [v12.7.14] : 2026-12-08

- Added: What's new popup lists 12.7.9 to 12.7.13 (English only).

## [v12.7.13] : 2026-12-08

- Fixed: Sinric Pro trigger now runs after a reboot, before the first unlock.
- Changed: Sinric Pro texts say the switch is on for 10 seconds, then off.

## [v12.7.12] : 2026-12-08

- Added: Sinric Pro trigger: pulses one Sinric Pro switch (On → 10 s → Off) X minutes before an alarm. Use it to start a Google Home automation.
- Added: Settings > Sinric Pro: App Key, App Secret, Device ID, Test.
- Changed: Logs show Sinric Pro runs and Tests.
- Changed: settings export leaves out the App Secret; re-enter it after an import.
- Changed: alarm database schema 53 (migrates on first start; Sinric off, minutes kept).
- Changed: the app now uses the Internet permission (needed for Sinric Pro).
- Removed: Google Home actions (Google's Home APIs fail while the phone is locked).

## [v12.7.11] : 2026-12-07

- Added: Google Home actions when the alarm goes off (not after a snooze), besides before it.
- Added: Logs (Settings > Help > Logs): every Google Home run and Test, ✓/✗ per device, steps, exact error. Last 200 runs. Share, Clear.
- Changed: Google Home result notification: one line per device (what was done, or Failed). Tap → Logs.

## [v12.7.9] : 2026-12-04

- Added: Google Home actions before an alarm (Google Play build): power, mode, temperature (°C/°F), fan speed, Test.
- Added: widget option to hide the day of the next alarm.
- Changed: new dark design: true black, soft cards, one accent color.
- Changed: output names are `NFC-Alarm-Clock-<version>-phone-<buildType>.apk` / `.aab`.
- Changed: alarm database schema 52 (migrates on first start).
- Fixed: an AC that is already on no longer stops the other Google Home actions.
- Fixed: black button text in the Google Home dialogs.
