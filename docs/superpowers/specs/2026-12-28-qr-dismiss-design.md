# QR code dismiss

Status: approved by the user 2026-12-28. Items marked (user) were chosen by the user 2026-12-28; the rest are proposals.

## Intent

Stop an alarm by scanning a code away from the bed, like NFC does, without needing an NFC tag. The user has not said why. Assumed: forces getting up, and gives a backup when a tag is lost.

## Behavior

- Per alarm: a **QR** button next to NFC on the alarm card. Tap = on/off. Long press = choose codes.
- Turning it on with no code chosen opens the code dialog. QR never stays on without a code.
- Only saved codes stop the alarm: any QR or product barcode, scanned first and given a name (user).
- Several codes can be chosen. Any one of them is enough. No scan order (NFC has one; add it if asked).
- NFC and QR both on: either one stops it (user).
- QR on: no slide-to-dismiss, no Dismiss in the notification, no volume-key dismiss, and the card's Dismiss opens the ringing page. Same as NFC today.
- Snooze, auto-dismiss and "dismiss early" stay as they are.
- Phone without any camera: the QR button is hidden and QR is ignored, like NFC on phones without NFC.

## Ringing page

- Both layouts (swipe and original) get a **Scan QR** button (user).
- Tap → camera view over the page. Works on a locked phone, no unlock.
- Right code → alarm stops. Wrong code → "Wrong code", keeps scanning.
- Torch button in the camera view, for dark rooms.
- No camera permission, or camera switched off in the phone's privacy settings → "Allow camera". No way around it (user). The alarm's own auto-dismiss time still ends it.
- Camera broken → the normal dismiss button shows up, also when NFC is on (user, 2026-12-28). Broken = it cannot be opened, reports a fatal error, or sends no picture for 10 s. Camera in use by another app is not broken: it keeps trying.
- Camera permission is asked when the first code is scanned or QR is turned on, not while it rings.

## Making a QR (user)

- In the code dialog: **Create QR** → name it → saved, then **Print** or **Share** (PNG).
- Print: one page, large QR with its name under it.
- Content: `https://yonka2019.github.io/w/#<random 128-bit id>` (user: web link).
- The part after `#` is never sent to the website.

## Phone's own camera (user)

- Works for QRs made by the app. The phone must be unlocked.
- App rings + code matches → alarm stops. Nothing rings → toast "No alarm is ringing".
- Not verified yet, or app missing → the web page opens, with an "Open NFC Wakey" button (`nfcwakey://stop/<id>`).
- Product barcodes cannot open an app: in-app Scan only.

## Website

Public repo `yonka2019/yonka2019.github.io`, GitHub Pages:

- `.well-known/assetlinks.json`: package name + SHA-256 of the release key and of Google Play's key. Both are needed: Play signs with its own key.
- `w/index.html`: the fallback page. No tracking, no external files.
- `.nojekyll`: without it GitHub Pages skips the `.well-known` folder.

Android checks this file when the app is installed. If the site is removed, printed QRs still work with the in-app Scan button.

## Data

- Database 54 → 55, automatic migration: new table `qr_code` (id, name, value); `alarm` gets `should_use_qr` (default 0) and `qr_code_keys` (default empty, SHA-256 of each chosen code). Existing alarms do not change. Keys instead of row ids, so an import needs no renumbering.
- Deleting a code removes it from every alarm. An alarm left with no code gets QR turned off.
- Settings → **Manage QR codes**: rename, delete, print again. Same as Manage NFC tags.
- Statistics: a QR dismissal counts as dismissed. The NFC share does not change.

## Approaches

Link inside the QR:
- **Web link (user):** opens reliably from phone cameras. Needs a public site, and the GitHub name is in every QR.
- App link `nfcwakey://`: no site, but some camera apps show it as text. Kept only as the web page's button.

Camera:
- **CameraX 1.6.2 + ZXing core 3.5.4 (user):** Google's library handles differences between phones.
- Android's camera code + ZXing: one download, more risk on unusual phones.
- Google's ML Kit: closed source, does not fit the `foss` build.

Storage:
- **Own table:** NFC tags stay untouched.
- Same table as NFC tags: less code, but codes would show up in the NFC lists.

## Also changes

- `CAMERA` permission; camera marked as not required, so phones without one can still install.
- PRIVACY.md: camera is used only to read codes, pictures are never saved or sent.
- README, CHANGELOG, What's new. Version 13.1.0.

## Checks

- Unit tests: which code stops which alarm, NFC + QR rules, the link parser, created QR read back by the reader.
- Database 54 → 55 on the emulator, with existing alarms.
- Emulator: turn on, create, ring, wrong code, right code, permission off, locked screen, link while ringing and not ringing.
- Cannot be checked without a real phone: real camera focus and the phone's own camera app.

## Not included

- No scan order, no QR for the Sleep tab, no upload to Google Play.
