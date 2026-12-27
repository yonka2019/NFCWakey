# NFC Wakey Alarm Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rename, remove timers, add streak, time to get up, shrinking snooze and a Statistics tab, and give the app the "Night to sunrise" look.

**Architecture:** Pure functions hold the new maths (streak, time to get up, snooze length) and are unit tested. The Statistics tab is Compose, like the Sleep tab; every other screen stays XML and is restyled in place, so its listeners and options do not change.

**Tech Stack:** Kotlin, Room 2.8.4, Hilt, Navigation, XML views, Compose (Sleep and Statistics), JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-27-streak-stats-shrinking-snooze-design.md`
**Mockup:** https://claude.ai/artifact/ANEBi3LnpP6rH95SKHrujJ

## Global Constraints

- App ID and code package `com.sudox.nfcwakey`, name `NFC Wakey Alarm`, developer `SudoX`.
- Every control, gesture, option and setting of 12.8.1 stays, except timers. Statistics moves from Settings to a tab.
- A statistics or streak error must never stop an alarm from ringing, snoozing or being dismissed.
- Users' own colors keep working. Only the defaults change.
- Animations off when the system animator scale is 0.
- New texts English only, super short. No new libraries.
- No commit, push or tag without the user's direct request.
- `K` = `app/src/main/kotlin/com/sudox/nfcwakey`, `R` = `app/src/main/res`.

## Review Focus

1. Import of a 12.8.1 export (database 53, with timers): alarms, tags, statistics come in, timers are skipped.
2. Alarm at 23:55, snoozed past midnight: time to get up is minutes, not 23 h.
3. Alarm that repeats every 30 min: time to get up uses the time that rang, not the next one.
4. Two alarms ringing over each other: each keeps its own snoozes, the streak counts both.
5. Phone rebooted and not unlocked yet: ringing screen and dismiss work with the streak.

## Tasks

- [x] **1. Rename.** Package, names, Help address. Build and tests pass.
- [x] **2. Remove timers.** Delete `K/timer`, its layouts, navigation, menu item, prefs, manifest entries, intents, NFC timer start. Database 54 drops table `timer`; importing a 53 file still works. Verify: `git grep -i timer` shows only unrelated words; build.
- [x] **3. Maths, tests first.**
  - `K/statistics/NacWakeStreak.kt`: `calcWakeStreak(events: List<NacWakeEvent>): NacWakeStreak(current, best)`. Tests: empty 0/0; 3 clean 3/3; d d s d 0/2; d s d d 1/1; d d m d 1/2; interleaved s1 d2 d1 1/1; stale snooze (24 h) 1/1; unsorted input.
  - `K/statistics/NacWakeTime.kt`: `calcTimeToDismiss(hour, minute, dismissedAt, zone): Long?` (seconds, null over 12 h). Tests: 07:00 to 07:19 = 1140; 23:55 to 00:14 = 1140; over 12 h = null.
  - `K/alarm/db/NacSnoozeLength.kt`: `calcSnoozeLength(base, decrease, snoozeCount): Int`. Tests: 600,0,5=600; 600,180,0=600; 600,180,1=420; 600,180,3=60; 600,180,50=60; 30,60,3=30; 600,1800,1=60.
- [x] **4. Database 54.** `alarm.snooze_decrease` (default 0), `alarm_dismissed_statistic.time_to_dismiss` (nullable), drop `timer`. `NacAlarm.snoozeDecrease` everywhere `snoozeDuration` is.
- [x] **5. Service.** `snooze()` uses and saves the real length. `dismiss()` measures time and streak before `alarm.dismiss()`; message `Dismissed alarm · up in 19 min · 6 in a row`.
- [x] **6. Snooze options.** Dropdown "Decrease each snooze by" and the bar preview; also in the default alarm.
- [x] **7. Statistics tab.** Compose page from the mockup; email, reset, confetti on a new best; streak on both ringing screens.
- [x] **8. Look.** Black palette (replaced the navy one), Jost, theme, tab bar, alarm list with night sky, cards, sheets, ringing screens, Sleep colors, settings, icon.
- [x] **9. Check.** Unit tests, both flavors, emulator without a window: fresh start, import of an old export, ring, snooze, dismiss, reboot before unlock, animations on and off, large font. Screenshots of every screen. Not checked: a real NFC tag, Android 8.
- [x] **10. Docs.** README (credit, "modified" notice with date), PRIVACY, CHANGELOG, What's new, store texts, version.
