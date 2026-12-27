# No-snooze streak, Statistics tab, shrinking snooze

Status: approved by the user 2026-12-27. Items marked (user) were chosen by the user; the rest were proposals, approved with the document.

## Intent

- Show how many alarms in a row were dismissed without a snooze, and how many snoozes were used.
- Make statistics a bottom tab.
- Let each snooze be shorter than the one before.

The user has not said why. Assumed: snooze less.

## Streak

- Unit: alarms in a row (user). Each alarm that rang and was dismissed with no snooze = +1.
- Any snooze → 0, auto-snooze included. Dismissing that same alarm afterwards adds nothing.
- Missed alarm (auto-dismissed) → 0.
- Dismiss early, before it rings → no change.
- Best = longest streak in the history.
- Reset statistics clears both.

A snooze belongs to a dismissal when both have the same `alarm_id`. A snoozed alarm dismissed from its card writes no dismissed row, so a snooze older than its duration + 12 h is ignored. Otherwise the next clean dismissal would not count.

### Shown in three places (user)

1. Statistics tab: current and best.
2. Dismiss toast, after a clean dismissal: `Alarm dismissed · 🔥 6 in a row`. One toast, not two.
3. Ringing screen, swipe and original layouts: `🔥 6 in a row`. Hidden at 0.

## Statistics tab

- Bottom tab, before Settings. Removed from Settings (user).
- Timers feature removed completely (user, 2026-12-27): tab, screens, services, NFC start, "set a timer" intents, saved timers. Tabs: Alarms, Sleep, Statistics, Settings.
- Importing an export from the old app skips its timers.
- Page rebuilt in Jetpack Compose (already in the app for the Sleep tab), inside the same fragment. Email export and Reset keep their current code.
- Top to bottom: streak card (current, best), snoozes card (today, 7 days, all + minutes, one bar per day for the last 7 days), dismissed ring (NFC share), missed, created, deleted, current, start date, Email, Reset.
- App colors: dark surfaces, theme color as the accent.

### Animation (user: "animate greatly the statistics page")

- Flame: always flickers, with rising sparks. Bigger and faster as the streak grows, gray and still at 0.
- Numbers count up from 0. After Reset they roll down to 0.
- Cards slide and fade in one after another, with a small spring.
- Snooze bars grow from the bottom, one by one. The NFC ring sweeps to its value.
- New best streak: one confetti burst, the first time the page opens after it.
- Entrance plays each time the tab opens, under 1 s, and never blocks touches.
- System animations off → everything is shown at its final state, no motion.
- The flame stops when the page is not visible (battery).
- Drawn in code: no new libraries, no downloads.

## Shrinking snooze

- Per alarm, in Snooze options: "Decrease each snooze by": Off, 1-30 min. Default Off.
- Snooze number n (from 0) lasts `max(min(base, 60 s), base - n * decrease)`.
- Stays at 1 min when it runs out (user). A base under 1 min keeps its base.
- Resets on dismiss, because `snoozeCount` does.
- Max snoozes is unchanged.
- The snoozed statistic stores the real length, not the base.
- Also in Settings > General > Default alarm, like the other snooze options.
- Database 53 → 54: new column `snooze_decrease`, default 0. `NacTimer` ignores it, like the other snooze columns.

## Approaches

1. **Compute the streak from the existing statistics tables. (chosen)** Past alarms count, import and Reset work with no extra code, nothing can drift.
2. Keep a counter in preferences. Less to compute, but starts at 0, and needs its own reset, export and import.
3. New table with one row per wake-up. Cleanest data, but no history, and it repeats what is already stored.

Page animation: **Compose (chosen)**, or the current XML views with animators. XML keeps the old layout file but needs much more code for the flame, bars and staggering.

## Non-goals

- Charts besides the 7-day bars and the NFC ring, streak per alarm, streak on widgets.
- Translations: new texts are English only, like the last releases.

## Tests

- JVM unit tests for the streak (clean, snoozed, missed, two alarms interleaved, stale snooze, best) and the snooze length (off, steps, floor, base under 1 min).
- Emulator, headless: migration 53 → 54, tab (animations on and off), options dialog, ringing screen, toast.

## Left to the builder

Icon, spacing, version number, README, CHANGELOG and What's new entries.

## Rename and redesign (user, 2026-12-27)

Decided:
- Name: NFC Wakey Alarm. Package: `com.sudox.nfcwakey` (app ID and code).
- A separate app for Android. Data moves by Export in the old app, Import in the new one.
- About page: developer is `SudoX`, nothing else. LICENSE, copyright notices and the README license section stay (GPL-3).
- Look: pure black pages, tab bar and pop-ups, dark gray cards (user: "full dark mode"). Blue accent `#4DA3FF` (user: "blue and not yellow"); the flame, the sunrise and the icon stay warm. Night sky headers fade to black. The sunrise is only on the ringing screen.
- New launcher icon, drawn in code.
- Alarm logic does not change.

- New icon: approved (rising sun, NFC waves as rays).
- The UI keeps every function it has today (user). Controls, gestures, options and settings stay; only the look changes. Only exceptions: timers are gone, Statistics is a tab.
- Clock font: Jost, weight 300 (user). Used for clock digits and big numbers only, so every language keeps the phone's font for text.

- Mockup: approved 2026-12-27, https://claude.ai/artifact/ANEBi3LnpP6rH95SKHrujJ
- Clock font: Jost, weight 300 (`res/font/jost.ttf`, OFL 1.1, from google/fonts). Replaced Outfit (user, 2026-12-27).
- Help email: `sudox.dev6@gmail.com` (user).

## Time to get up (user, 2026-12-27)

How long it took to switch the alarm off, counted from the original alarm time. Snooze waits are included.

- Seconds from the alarm's own time to the dismissal. Missed alarms and alarms dismissed before they ring do not count.
- Saved with each dismissal: new column `time_to_dismiss` (seconds) in `alarm_dismissed_statistic`, same 53 → 54 migration. Measured before `dismiss()`, because that call moves alarms that repeat every few minutes or hours to their next time.
- Older rows have no value: use the last `hour:minute` at or before the dismissal. Skip a row if that gives more than 12 h.
- Statistics tab: last, 7-day average, longest, and 7 daily bars split into snoozing and ringing.
- Message after dismissing: `Dismissed alarm · up in 19 min`, plus the streak if there is one.
- In the emailed CSV as a new last column.
- Tests: no snooze, two snoozes, past midnight, old row without a value, repeat every 30 min, more than 12 h.

## Found during the rename

- Help built its email address from the app name, so it would have changed to a domain we may not own. Now a fixed address.
- Google Play product `com.nfcalarmclock.support1` belongs to the original app. Support needs a product in the new Play listing.
