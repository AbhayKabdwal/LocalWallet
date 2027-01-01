<p align="center">
  <img src="fastlane/metadata/android/en-US/images/icon.png" width="112" height="112" alt="LocalWallet logo">
</p>

<h1 align="center">LocalWallet</h1>

<p align="center">
  <b>A money tracker that fills itself in and never goes online.</b><br>
  It turns your bank's alerts into transactions, right on your phone.
</p>

<p align="center">
  <a href="https://github.com/AbhayKabdwal/LocalWallet/releases/latest"><b>Download the APK</b></a> ·
  <a href="#install">How to install</a> ·
  <a href="#first-steps">First steps</a> ·
  <a href="#privacy">Privacy</a>
</p>

<p align="center">
  <a href="https://github.com/AbhayKabdwal/LocalWallet/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/AbhayKabdwal/LocalWallet?label=release"></a>
  <a href="https://github.com/AbhayKabdwal/LocalWallet/actions/workflows/test.yml"><img alt="Tests" src="https://github.com/AbhayKabdwal/LocalWallet/actions/workflows/test.yml/badge.svg?branch=main"></a>
  <img alt="Android 9 or newer" src="https://img.shields.io/badge/Android-9%2B-3ddc84?logo=android&logoColor=white">
  <a href="LICENSE"><img alt="GPL-3.0 licence" src="https://img.shields.io/badge/licence-GPL--3.0-blue"></a>
</p>

No account, no ads, no analytics. The app doesn't have Android's internet permission, so it can't send your
data anywhere. You can [check that yourself](#privacy).

## What it looks like

| | | |
|:-:|:-:|:-:|
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1-home.png" width="230" alt="Home with the balance, income, expenses and what is safe to spend today"><br>**Know what you can spend today**, after the bills still to come | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2-bank-alerts.png" width="230" alt="A bank alert turned into an expense with amount, account, category and shop filled in"><br>**Let bank alerts do the typing**: check, then tap *Add* | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3-spending.png" width="230" alt="Spending this month against last month, and a calendar of daily spending"><br>**See where the month is heading**, and which days cost most |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4-budgets.png" width="230" alt="Budgets with the amount left in each"><br>**Keep to a budget**: what is left, overall and per category | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5-accounts.png" width="230" alt="Accounts, with the amount owed on a credit card and its due date"><br>**Every account in one place**, and what to pay on your card by when | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6-bills.png" width="230" alt="Bill calendar with the payments due this month"><br>**Never miss a bill**: what is due, and on which day |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7-recap.png" width="230" alt="Monthly recap with spending by category and the biggest change"><br>**A recap every month**: where it went and what changed | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8-widgets.png" width="230" alt="Budget and balance widgets on the home screen"><br>**Widgets**: check your money without opening the app | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/9-dark-theme.png" width="230" alt="Home in the dark Black Cat theme"><br>**Make it yours**: ten themes, light, dark and AMOLED |

The screenshots show made-up data.

## Install

**With Obtainium** (recommended, because it tells you about updates):

1. Install [Obtainium](https://github.com/ImranR98/Obtainium), a free app that gets apps straight from GitHub.
2. On your phone, tap this badge and confirm:

   <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/AbhayKabdwal/LocalWallet"><img src="docs/assets/badge-obtainium.png" height="48" alt="Get it on Obtainium"></a>

   Or choose *Add App* in Obtainium and paste `https://github.com/AbhayKabdwal/LocalWallet`.

**Just the APK:**

1. On your phone, open the [latest release](https://github.com/AbhayKabdwal/LocalWallet/releases/latest) and
   download `LocalWallet-vX.Y.Z.apk`.
2. Open the file. If Android asks, allow your browser or file manager to install apps.

Both give you the same APK, so you can switch between them and keep your data. You need Android 9 or newer.
LocalWallet isn't on the Play Store or F-Droid.

## First steps

1. **Start fresh or bring your data.** Import from Ivy Wallet, Money Manager, Wallet by BudgetBakers, Spendee,
   Monefy or any CSV file. [Moving from Ivy Wallet?](docs/Moving-From-Ivy-Wallet.md)
2. **Add your accounts**, such as your bank, card and cash, with what each holds now.
3. **Turn on bank alerts** if you want them: *Settings → Bank alerts*. This is optional.
4. **Turn on automatic backups** in *Settings*. Your data is only on this phone, so a lost phone without a
   backup means lost data.

## How bank alerts work

1. Your bank sends a text or an app notification about a payment.
2. LocalWallet reads it on your phone and fills in the amount, account, shop and category it recognises.
3. You tap *Add*, change something, or tap *Skip*. **Nothing is added without you.**

It remembers which card belongs to which account and where you file each shop, so there is less to fill in
over time. It only sees alerts that arrive after you turn it on.

**Your bank isn't recognised?** Show the app one message in *Settings → Message formats → Teach a new format*,
check what it read, and it knows that format from then on. You can also
[share it with others](docs/Bank-Formats.md).

**Is that safe?** Android will warn you that notification access covers every app, and that is true. LocalWallet
only looks for payments, deletes the text of an alert once you decide, and has no internet access to send it
anywhere. Without it, the app works as a normal expense tracker.

## Features

**Every day**

- Accounts in several currencies, transfers, categories and subcategories, tags and search
- **Safe to spend today**: what is left of your budget or income after upcoming bills, divided by the days left
- **Category rules**: say once that Uber is Transport, and it is filed there from then on
- **Split a payment** into several categories
- **Refunds and shared costs**: mark what you got back or who owes you, and it stops counting as spending

**Planning**

- **Budgets** by month, week or any number of days, with a warning at 80% and 100%, and rollover if you like
- **Bills and subscriptions** on a calendar, with a reminder on the day; instalments and planned transfers too
- **Credit cards**: what you owe, what is still available and what to pay by when
- **Savings goals** and **loans**

**Looking back**

- **Spending pace** against last month, with a forecast for the end of the month
- Your most expensive days, weekdays and shops, and payments that repeat
- **Monthly recap**, which you can share as a picture

**Around the phone**

- **Widgets**: balance, spending, safe to spend, recent transactions, upcoming bills, budgets and quick add
- A Quick Settings tile for a new expense
- App lock with your fingerprint, face or screen lock
- Ten themes, four of them built around a picture, or your wallpaper's colours on Android 12 and newer
- Fully in English, German, Spanish, Hindi and Russian, and partly in more languages

**Your data**

- [Encrypted automatic backups](docs/Automatic-Backups.md) every day or week, with receipt photos. They can go
  to Google Drive, GitHub or your own server through another app
- CSV export, with a [password](docs/Encrypted-Exports.md) if you want

## Good to know first

- **Android only**, and no sync between devices.
- **Exchange rates are entered by hand**, because the app can't go online.
- **It can miss a payment.** When an alert is unclear, the app leaves it out rather than guess.
- **Nobody can recover a lost backup password.**
- **One person maintains it.**

## Privacy

Your data is in a database that only LocalWallet can open. It leaves the phone only when you export it or save a
backup somewhere. Check the internet claim on the APK you downloaded, using the Android SDK:

```bash
aapt dump permissions LocalWallet-*.apk | grep -i internet   # expect no output
```

| What it asks for | Why |
|---|---|
| Notification access | To read bank alerts. Optional and off until you turn it on |
| Notifications | Reminders for bills, budgets and cards, and a notice if a backup fails |
| Biometrics | The app lock, if you turn it on. The app never sees your fingerprint or face |
| Run at startup, keep awake, foreground service | Reminders and automatic backups at the right time, also after a restart |
| Vibrate | Short feedback when you tap |

It never asks for your SMS inbox, contacts, location or storage. Details are in [PRIVACY.md](PRIVACY.md).

## Help out

- **Tell us about your bank.** [Say whether its alerts work](https://github.com/AbhayKabdwal/LocalWallet/issues/1),
  or [add its format](docs/Bank-Formats.md). It takes no programming.
- **Correct a translation.** Much of the German, Spanish, Hindi and Russian text was
  [translated by machine](https://github.com/AbhayKabdwal/LocalWallet/issues?q=is%3Aissue+is%3Aopen+translation).
- **Report a problem or share an idea** in the [issues](https://github.com/AbhayKabdwal/LocalWallet/issues) or
  [discussions](https://github.com/AbhayKabdwal/LocalWallet/discussions).

**Never post a real bank message.** Change the amounts, account numbers, names and shops first.

<details>
<summary><b>Build it yourself</b></summary>

You need JDK 21 and the Android SDK.

```bash
git clone https://github.com/AbhayKabdwal/LocalWallet.git
cd LocalWallet
./gradlew :app:assembleDebug     # the app, installed next to the release as "LocalWallet Debug"
./gradlew test                   # unit tests
./gradlew detekt                 # code style
```

`./gradlew :app:assembleRelease` makes a release APK, unsigned unless you set up a signing key. The bank alert
parser is in `shared/sms-parsing`, and its formats are data rather than code. See
[CONTRIBUTING.md](CONTRIBUTING.md) for the rest.

</details>

## Licence

[GPL-3.0](LICENSE). LocalWallet is a fork of [Ivy Wallet](https://github.com/Ivy-Apps/ivy-wallet);
[NOTICE.md](NOTICE.md) has the credits and what changed.
