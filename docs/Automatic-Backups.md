# Automatic backups

LocalWallet can save an encrypted backup every day or every week, receipt photos included. Turn it on
in **Settings → Automatic backups**.

LocalWallet has no internet access, so it can only save to this phone or hand a file to another
app. A copy that only exists on the phone is lost with the phone. This page shows how to let another
app carry it to Google Drive, GitHub or your own server. That service only ever sees an encrypted file.

## Before you start

- **Write your backup password down.** The phone keeps it, encrypted, only so that backups can run on
  their own. On a new phone you have to type it, and nobody can recover it for you.
- The apps below are made by other people. Check what access they ask for before you install them.
- Do one test: open the file on the other side, or restore it on another phone, before you rely on it.

## Google Drive

1. Install the Google Drive app and sign in.
2. In **Automatic backups**, choose **A single file**.
3. In the file picker, open the menu, choose **Drive**, pick a folder and save.
4. Turn on backups.
5. The next day, check in Drive that the file's date has changed. If it hasn't, save to a folder and
   use a sync app instead, as described under "Your own server and other clouds".

Each backup replaces that one file. Drive keeps earlier versions of a file for a limited time, under
**File information → Manage versions** on drive.google.com.

## GitHub

1. On github.com, create a new **private** repository.
2. Install a git app that can sync on a schedule, for example
   [GitSync](https://github.com/ViscousPot/GitSync), which is also on
   [F-Droid](https://f-droid.org/en/packages/com.viscouspot.gitsync/).
3. In that app, sign in and clone the repository into a folder on the phone.
4. In **Automatic backups**, choose **A folder on this phone** and pick the folder of the repository.
5. Set the git app to sync every day.

LocalWallet keeps the last five copies in the folder. Git remembers the older ones too, so the
repository grows with every backup, and a file you delete stays in its history.

## Your own server and other clouds

1. Create a folder on the phone, for example `Documents/Wallet backups`. Android doesn't let apps
   use the top of the storage or `Download` itself, but a folder inside `Documents` is fine.
2. In **Automatic backups**, choose **A folder on this phone** and pick it.
3. Install a sync app that supports your storage.
   [Round Sync](https://github.com/newhinton/Round-Sync) is open source, builds on rclone and has
   scheduled tasks.
4. In that app, add a task that copies the folder to your storage every day.

## Restoring on a new phone

1. Download the newest file ending in `.lwe` to the new phone.
2. Install LocalWallet and choose **Import backup file**, or go to **Settings → Import data**.
3. Pick the file and enter your backup password.
4. Turn automatic backups on again. The setting stays on the old phone.

## What the app takes care of

- Each backup is finished and opened once on the phone before it is copied, and the copy is compared
  with it afterwards.
- In a folder, older copies are only removed once a new one is there, and only files that LocalWallet
  made itself.
- An empty wallet is never backed up over a good copy.
- If a backup fails, you get a notification and **Settings** says so.

Android decides the exact time, and may wait while the phone saves battery.

`.lwe` files can also be opened without the app: see [Password-protected files](Encrypted-Exports.md).
