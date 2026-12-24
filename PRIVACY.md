# Privacy

Last updated: 25 December 2026

This app stores your financial data on your device and nowhere else. There is no account to create,
no server to sync with, and no analytics.

## What is collected

Nothing. There is no telemetry, no crash reporting, no advertising or attribution SDK, and no
unique identifier assigned to you or your device.

## What leaves your device

Nothing. The app does not declare the `INTERNET` permission, so it cannot make network requests
even in principle. You can confirm this yourself:

```bash
./gradlew :app:assembleRelease
aapt dump permissions app/build/outputs/apk/release/app-release.apk
```

The code it is based on did contact Google (Firebase Crashlytics and Firestore) and three external
HTTP endpoints. All of that was removed; [NOTICE.md](NOTICE.md) lists what.

## Where your data lives

- Transactions, accounts, categories, budgets and loans are in a local database in the app's
  private storage.
- Preferences, including your theme, are in the app's private preference store.
- Backups and CSV exports go only where you tell them to. You can encrypt them with a password.
  Without one, the file contains your financial data in readable form, so treat it as you would a
  bank statement.
- Automatic backups are off until you turn them on, and are always encrypted. Your backup password is
  kept on the phone, encrypted with a key from Android's secure key storage. If the place you choose
  belongs to another app, such as Google Drive, that app receives the encrypted file.

Uninstalling the app deletes all of it. Nothing is retained anywhere else, because there is nowhere
else.

## Reading your bank alerts (optional)

The app can read bank alerts from your notifications and suggest transactions from them. It is
**off by default**, and it never asks for access to your SMS inbox.

- It needs *notification access*, which you grant in Android's settings. That lets the app see the
  notifications of every app. It keeps only those that look like a bank transaction, and the last few
  bank messages it could not read (at most 25, for 30 days), so that you can teach it their format.
- Alerts are read and parsed entirely on the device. Nothing is uploaded; the app has no network
  access.
- The text of an alert is kept only while it is waiting for your review. Once you accept, skip or
  ignore it, the text is deleted. The permanent import log keeps only a message id, a fingerprint
  of the transaction and the outcome — never the message body.
- One-time passwords are rejected before parsing and are never stored or turned into transactions.
- Nothing is added to your accounts without you confirming it.
- You can turn it off in the app, or take the access back in Android's settings. The rest of the app
  continues to work normally.

## Permissions

| Permission | Used for |
|---|---|
| `POST_NOTIFICATIONS` | Reminders, budget alerts, the monthly recap and failed automatic backups |
| `RECEIVE_BOOT_COMPLETED` | Keeping reminders and automatic backups scheduled after a restart |
| `VIBRATE`, `WAKE_LOCK` | Delivering notifications |
| `USE_BIOMETRIC`, `USE_FINGERPRINT` | The optional app lock |
| `FOREGROUND_SERVICE` | Declared by the Android library that schedules reminders and backups |

The app does **not** request internet, network state, SMS, storage, location, contacts, camera or microphone
access.

## Changes

This file is versioned in the repository, so any change to it is visible in the commit history.
