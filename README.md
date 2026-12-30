# NFC Wakey Alarm

Based on [NFC Alarm Clock](https://github.com/gabeg805/NFC-Alarm-Clock) by Gabriel Gonzalez. Modified by SudoX since December 2026: new look and name, wake-up streak, shrinking snooze, Sleep tab, Sinric Pro, no timers.

Customizable and feature-rich alarm clock app that allows you to:

* Customize the colors of your alarms
* 6 alarm screens with a preview, and what is shown on them (Settings › Appearance)
* Swipe to copy/delete an alarm
* Play your own music to wake up
* Use an NFC tag/card to dismiss an alarm. Add, rename, delete tags: Settings › **Manage NFC tags**
* Scan a QR code or product barcode to dismiss an alarm
* Gradually increase the volume when an alarm goes off
* Restrict the volume when an alarm goes off
* Use text-to-speech to say the time and/or the name of the alarm when it goes off
* Dismiss the alarm early so that you don't have to wait for it to go off
* Set reminders for an alarm
* Statistics tab: streak of alarms without a snooze, number of snoozes, time to get up
* Make each snooze shorter than the last one
* See a log of Sinric Pro triggers and tests, with the exact errors
* See how each permission in the app is used
* Hide the day of the next alarm in the widget
* Trigger a Sinric Pro switch before an alarm, to run a Google Home automation
* Find bedtimes and wake times that land on whole sleep cycles (Sleep tab)

# Moving from NFC Alarm Clock

New package (`com.sudox.nfcwakey`) = separate app. Your alarms do not move by themselves.

1. Old app: **Settings › Import/Export › Export**.
2. This app: **Settings › Import/Export › Import**.
3. Enter the Sinric Pro App Secret again (never exported). Timers are not imported.
4. Turn off or uninstall the old app, or both will ring.

# QR code dismiss

1. Alarm card › **QR** (long press: choose codes).
2. **Scan a code** (any QR or product barcode), or **Create a QR code** and print it.
3. Alarm rings → **Scan QR**. Works on a locked phone.

* Default for new alarms: Settings › **General** › default alarm card › **QR**.
* Several codes chosen → any one stops the alarm. NFC on too → either one.
* QR codes made in the app also work with the phone's camera app (phone unlocked). Product barcodes: only with **Scan QR**.
* No camera permission, or camera off → no way around it. Allow it when asked.
* Camera broken → the normal dismiss button shows up, also when NFC is on.
* Settings › **Manage QR codes**: add (**+**), print, rename, delete.
* Links use [yonka2019.github.io](https://github.com/yonka2019/yonka2019.github.io). Site down → **Scan QR** still works.
* Code: `app/src/main/kotlin/com/sudox/nfcwakey/qr/`.

# Streak and time to get up

* Streak: alarms in a row dismissed without a snooze. A snooze or a missed alarm → 0.
* Time to get up: from the alarm time until you dismiss it, snoozes included.
* Shown in the **Statistics** tab. The streak is also on the alarm screen, the time after you dismiss.

# Shrinking snooze

* Alarm › **Snooze** › **Decrease each snooze by**. Default: off.
* Minutes and seconds. Example: 1 min, decrease 15 s → 60, 45, 30, 15, 1 s. Never under 1 second (Android rings again after about 5 seconds at the earliest). **Max snoozes** still applies.

# Sinric Pro trigger

A set time before an alarm, the app turns your Sinric Pro switch on for 10 seconds, then off. Google Home sees it and runs your automation. Works with the phone locked, also after a reboot before the first unlock.

1. [Sinric Pro](https://sinric.pro) (free: 3 devices): add a device, type **Switch**.
2. Google Home app: **+ › Works with Google Home › Sinric Pro**, sign in.
3. Google Home › **Automations**: starter "*switch* turns on" → your actions.
4. App: **Settings › General › Sinric Pro**: App Key, App Secret, Device ID (portal › Credentials / Devices). **Test**.
5. Alarm › **Sinric Pro**: on + minutes before. Or tap the **flow icon** on the alarm card: green = on, gray = off. Long press: options. Shown only when the keys are set.
6. Default for new alarms: same icon on **Settings › General › Default alarm**.

* The app acts as the switch (signed WebSocket event). It checks the keys on each run: wrong App Key, Device ID or App Secret → clear error.
* Already on → turned off first, so Google sees it turn on.
* Fails → notification. Tap → Logs. Works → silent.
* App Secret: never shown, logged or exported. Backup is off.
* Needs the `INTERNET` permission (both builds). Only used for this.
* After updating: every alarm starts with Sinric Pro **off**; the minutes are kept.

# Logs

* Settings > Help > Logs. Sinric Pro triggers: before the alarm and **Test**.
* ✓/✗, steps, exact error. Filter: All / Errors.
* Always on, last 200 runs (`files/sinric_runs.json`, device-protected storage).
* Tap to expand, long press to copy. **Share** as text, **Clear** (asks first; deletes for good).

# Sleep (Wakey)

* Sleep tab = [Wakey](https://github.com/yonka2019/Wakey), as is (Jetpack Compose).
* "I want to wake up at…" → bedtimes. "I want to sleep now" → wake times.
* Tap a result → one-time alarm here, with the default alarm settings (NFC too, if on by default).
* Star a wake time → saved on the tab (up to 8). Gear: cycle (90 min), fall asleep (14 min), favorite sleep time (8h).
* Stars are static when animations are off.
* Code: `app/src/main/kotlin/com/sudox/nfcwakey/wakey/`. Tests: `./gradlew :app:testFossDebugUnitTest`.

# Design

* Dark only. Pages, tabs and sheets are pure black. Surfaces: `black` (page), `gray_dark` (cards), `gray` (dialogs, menus), `gray_light` (inputs, buttons).
* One accent: the theme color (default `accent`, blue `#4DA3FF`). The colors of the pictures are only on the alarm screens.
* All texts and digits, except on the home screen widget: [Rubik](https://github.com/googlefonts/rubik) (SIL Open Font License 1.1, `docs/licenses/Rubik-OFL.txt`).
* Second color: green `#54AD90`, default of the alarm name, AM and PM (Settings › Appearance).
* Sleep tab buttons: navy `#1D2238`.
* Off state of days, icons and buttons: `off`, gray `#8E8E93`.
* Alarms page: design of NFC Alarm Clock 12.8.1. Surfaces: `card`, `card_open`.
* Corners: inputs 14dp, alarm cards 20dp, other cards 28dp, sheets 32dp, buttons pill.
* Animations follow the phone's animation setting.
* Tokens: `res/values/colors.xml`, `dimens.xml`, `styles.xml`. Compose: `wakey/ui/theme/`.

# License

    Copyright (C) 2026  Gabriel Gonzalez (NFC Alarm Clock)
    Modified by SudoX, December 2026 (NFC Wakey Alarm)

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with this program.  If not, see <https://www.gnu.org/licenses/>.

