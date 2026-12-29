# QR Code Dismiss Implementation Plan

> Executed in the session that wrote it (user: "Approve, build it"). No commit steps: the user commits only on request.

**Goal:** Stop an alarm by scanning a saved QR code or product barcode, in the app or with the phone's own camera.

**Architecture:** Each alarm stores SHA-256 keys of its codes, so matching is a pure function with no database read (works before the first unlock). One full-screen scanner dialog serves both "add a code" and the ringing page. A small link activity handles QRs scanned by the phone's camera.

**Tech Stack:** CameraX 1.6.2, ZXing core 3.5.4, androidx.print 1.0.0, Room, Hilt, XML views as in the NFC dialogs.

**Spec:** `docs/superpowers/specs/2026-12-28-qr-dismiss-design.md`

## Global Constraints

- minSdk 26. Both flavors. UI texts one short sentence. No new downloads beyond the approved list.
- Link: `https://yonka2019.github.io/w/#<32 hex>`; button link `nfcwakey://stop/<32 hex>`.
- Database 54 → 55 by AutoMigration. Version 13.1.0, code 682.
- No permission = no way around. Broken camera = normal dismiss, also with NFC on.

## Review Focus

1. Permission denied, or camera switched off in privacy settings: must not count as broken → `cameraVerdict` test.
2. Camera in use by another app: keep trying, not broken → `cameraVerdict` test.
3. Alarm rings before the first unlock after a reboot: scan still matches → no database read in `matchesQr`; emulator check.
4. Same product read as UPC-A once and EAN-13 the next time → reader formats fixed, test.
5. Code deleted while an alarm uses it: QR turns off, never "on with no code" → `removeQrCode` test.

## Task 1: Rules and reader (pure Kotlin)

**Files:** Create `qr/NacQr.kt`, `qr/NacQrReader.kt`; test `app/src/test/.../NacQrTest.kt`.

**Produces:**
- `newQrValue(): String`, `normalizeQrValue(raw: String): String` (trims; `nfcwakey://stop/x` → web link), `isAppQr(value: String): Boolean`, `qrKey(value: String): String`
- `NacAlarm.qrCodeKeyList: List<String>`, `NacAlarm.matchesQr(raw: String): Boolean`, `NacAlarm.setQrCodes(values: Collection<String>)`, `NacAlarm.removeQrCode(value: String): Boolean`, `NacAlarm.needsQr(context): Boolean`, `hasCamera(context): Boolean`
- `enum CameraVerdict { OK, WAIT, BLOCKED, BROKEN }`, `cameraVerdict(errorCode: Int?): CameraVerdict`
- `class NacQrReader { fun read(luma: ByteArray, width: Int, height: Int, rowStride: Int): String? }`, `encodeQr(text: String): BitMatrix`

- [ ] Tests: created QR read back upright and rotated 90°; EAN-13 and UPC-A read with the leading zero; both link forms give one key; wrong code does not match; QR off never matches; removing the last code turns QR off; verdict per CameraX error code.
- [ ] Run, see them fail. Implement. Run, see them pass.

## Task 2: Storage

**Files:** Create `qr/db/NacQrCode.kt`, `qr/db/NacQrCodeDao.kt`, `qr/NacQrCodeViewModel.kt`; modify `alarm/db/NacAlarm.kt` (`shouldUseQr`, `qrCodeKeys`: column, parcel, copy, equals, hash, print, build), `db/NacAlarmDatabase.kt` (version, migration, dao, provider, import copy).

- [ ] `NacQrCode(id, name, value)`, unique `value`. Dao: live list, list, find by value, insert, update, delete.
- [ ] Schema `55.json` has the table and both columns with defaults.

## Task 3: Scanner

**Files:** Create `qr/NacQrScanDialog.kt`, `res/layout/dlg_qr_scan.xml`; manifest permission and features.

**Produces:** `NacQrScanDialog.show(fm, listener)`; listener `onScanned(value): String?` (null = accepted, close; text = show it and keep scanning), `onCameraBroken()`.

- [ ] Same value twice in a row before it counts. Torch button. States: allow camera / wait / blocked / broken. No frame for 10 s = broken.

## Task 4: Choosing, creating, printing

**Files:** Create `alarm/options/qr/NacQrDialog.kt`, `qr/NacQrShowDialog.kt`, `qr/NacQrImage.kt`, layouts; modify the rename and delete dialogs (texts as parameters), navigation graphs, `NacAlarmOptionsDialog`.

- [ ] Scan a code → name → saved and checked. Create QR → name → saved, checked, Print / Share shown. Known code scanned again → just checked.
- [ ] Hidden for the default alarm in Settings.

## Task 5: Card button and Settings page

**Files:** Modify `card_alarm_view.xml`, `NacAlarmCardHolder.kt`, `NacShowAlarmsFragment.kt`, `NacCardPreference.kt`, `main_preferences.xml`, `NacMainSettingFragment.kt`, `nav_main_fragments.xml`; create `settings/qr/NacQrCodeSettingFragment.kt`.

- [ ] Tap with no code → dialog. Saving with codes → QR on; without → off. Camera permission asked when QR turns on.

## Task 6: Ringing and links

**Files:** Modify both ringing layouts (+ landscape), `NacActiveAlarmLayoutHandler`, `NacSwipeLayoutHandler`, `NacOriginalLayoutHandler`, `NacActiveAlarmActivity`, `NacActiveAlarmService` (volume), `NacActiveAlarmNotification`, `NacShowAlarmsFragment` (card Dismiss); create `qr/NacQrLinkActivity.kt`.

**Produces:** layout handler `needsScan: Boolean` = (NFC or QR) and camera not broken. Broken → activity remembers it and recreates itself.

## Task 7: Website

- [ ] Read Google Play's SHA-256 from Play Console (read only). Create the repo, push the files, turn on Pages, check both URLs answer 200.

## Task 8: Docs, version, checks

- [ ] README, CHANGELOG, What's new, PRIVACY. Version 13.1.0 (682).
- [ ] Build, all unit tests, emulator run of the spec's Checks list with an upgrade over 13.0.11.
