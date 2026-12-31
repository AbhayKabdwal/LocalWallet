# LocalWallet

A money tracker for Android that keeps your financial records on your phone and nowhere else.

No account. No sync server. No analytics. The app does not declare the `INTERNET` permission at
all, so it cannot send your data anywhere even if it wanted to — you can verify that yourself in
one command, and the instructions are below.

<p>
  <img src="docs/screenshots/home.png" width="16%" alt="Home: balance, income and expenses, and what is safe to spend today">
  <img src="docs/screenshots/reports.png" width="16%" alt="Reports: spending pace against last month and a calendar of daily spending">
  <img src="docs/screenshots/recap.png" width="16%" alt="Monthly recap: what changed, where most of it went and savings">
  <img src="docs/screenshots/bill-calendar.png" width="16%" alt="Bill calendar: which payments are due on which day">
  <img src="docs/screenshots/automatic-backups.png" width="16%" alt="Automatic backups: where to save and how often">
  <img src="docs/screenshots/theme-black-cat.png" width="16%" alt="Home in the Black Cat theme, one of four picture themes">
</p>

The screenshots show made-up data.

## Why

Most expense trackers ask you to hand your transaction history to a company. That history says
where you go, what you buy, when you travel, what you are treating, and who you support. It is
some of the most revealing data you produce.

LocalWallet takes the opposite position: the data never leaves the device, and the code is public
so you can check that claim rather than trust it.

## Why you might choose it

- **Your data stays on your phone.** Not "encrypted in transit", not "anonymised" — it never
  leaves. The app has no `INTERNET` permission, so this is a property of the build, not a promise.
- **It fills itself in.** Your bank already tells you about every payment. LocalWallet reads those
  alerts on-device and offers each as a transaction to accept or skip, so the ledger stays current
  without you typing it.
- **It handles your bank, not just the popular ones.** If your bank's wording is not recognised,
  you show the app one real message, confirm the parts it marked, and it reads the rest from then
  on. No waiting for a release.
- **It tells you where the money goes.** How this month compares with the last, where it is
  heading, which days and shops cost you most, and which payments repeat.
- **You choose how it looks.** Ten themes, two of them always dark and the rest in light, dark and
  AMOLED, or colours from your wallpaper. Text and money figures are contrast-checked in every one.
- **No account, no subscription, no ads, no upsell.** GPL-3.0, and the whole thing is in this repo.

## Why you might not

These are real, and you should weigh them before switching.

- **It asks for access that looks alarming, and you have to decide if you believe us.** To read
  bank alerts it needs *notification access*, which lets it see notifications from every app.
  That is broad, and Android is right to make it sound serious.

  What the app actually does with it: it matches each message against bank patterns on the
  device, shows you anything that looks like a transaction, and throws the text away as soon as
  you decide. Nothing is uploaded, because there is nothing to upload *to* — the app has no
  network permission at all. You do not have to take that on faith:

  ```bash
  aapt dump permissions LocalWallet-*.apk | grep -i internet   # expect no output
  ```

  It is optional. Skip it and the app is an ordinary manual expense tracker.

- **There is no built-in cloud.** The app can save an encrypted backup every day, but only to your
  phone or to a file another app provides. Getting it to Google Drive, GitHub or your own server
  takes [a few minutes of setup](docs/Automatic-Backups.md). It is a backup, not a sync between
  devices, and nobody can recover a lost password.
- **Android only.** No iOS, no web, no desktop, and no plans for any.
- **Not on the Play Store.** You install the APK yourself. [Obtainium](#install) can tell you about
  new versions; without it, you check back for releases.
- **The message parser is not magic.** It is tuned to refuse anything ambiguous, which means it
  will sometimes miss a transaction rather than guess. Notification reading also cannot see
  anything that arrived before you switched it on.
- **One maintainer.** If that matters for something you rely on daily, it should factor in.

## What it does

**Tracks money, properly.** Accounts in multiple currencies, categories and subcategories, budgets,
planned and recurring payments, loans, transfers, search, statistics and pie charts, CSV import and export, and
an optional biometric lock.

**Shows where the money goes.** Reports open on the current month and follow whatever filter you
set. Below the totals:

- *Spending pace*: this month's running total against last month's, with a forecast for the end of
  the month based on how earlier months finished.
- *Day by day*: a calendar shaded by what you spent, so expensive days stand out.
- *Your week*: what each weekday costs on average, leaving out rent and other repeat payments.
- *Where most of it goes*: the shops and services that took the largest share.
- *Recurring payments*: subscriptions and bills found from your history, what they add up to per
  month, when the next one is due and whether the price changed.
- *What changed*: the categories that moved most in the last 30 days.
- *Balance and cash flow* for the last 6 or 12 months.

Tap a chart to read its exact values. If an amount has no exchange rate, the report says which
currency was left out instead of quietly counting it as zero.

**Looks how you want.** Ten themes, each with its own page, card and text colours, in light, dark
and AMOLED. Material You on Android 12+. Income and expenses get green and red cards on Home;
elsewhere those colours stay on icons, amounts and charts. Four of the themes are built around a
picture: a black cat, a tabby, cherry blossoms at night by Katsushika Ōi, and Hokusai's Great Wave.
Black Cat and Night Blossom are always dark. A *Depth* control sets how much glow and gradient
buttons get.

**Reads your bank alerts, on the device.** Optional and off by default. With *notification access*
it picks up bank alerts as they arrive, whether by SMS or from a bank or UPI app. It never asks to
read your SMS inbox.

Each message is parsed locally and shown as a card you accept, edit or skip. The app learns which
account a card number belongs to and which category a merchant goes in, so reviewing gets faster
each week. The same payment announced twice, by SMS and by an app, is recognised and offered once.

**Files things by your rules.** Say that anything from Uber is Transport, and new transactions and
bank alerts land there. The categories you pick for bank alerts become rules too. You can see, change
and delete all of them under *Settings → Category rules*.

**Keeps up with credit cards.** Give an account a limit, a statement day and a due day, and it shows what
you owe, what is still available and what to pay by when. You get a reminder before the due date.

**Learns your bank's wording.** If a format is not recognised, open *Settings → Message formats →
Teach a new format*, pick one of the messages it could not read, and confirm the parts it marked
as the amount, account and balance. It reads that format from then on. You can
[share a format](docs/Bank-Formats.md) with someone at the same bank, or add it to the app for everyone.

**Checks the app against your bank.** Most bank messages state a balance. When your review queue
is empty, LocalWallet compares that figure with what its own transactions add up to and offers to
write the difference off as a single, visible, deletable adjustment.

**Says what is safe to spend today.** Home and the spending widget take what is left of your total
budget, or of this month's income if you have no total budget, subtract the bills still to come and
divide the rest by the days left.

**Warns you before a budget runs out.** You get a notification at 80% and at 100%. A budget can also
carry unspent money over, and can start over every month, every week or after any number of days.

**Shows your bills on a calendar.** Every planned and recurring payment on its day, with the month's
total and anything overdue. Payments can stop after a set number of instalments, and transfers between
accounts can be planned too.

**Sums up each month.** On the 1st, a short recap: what changed most, which shop took the largest
share and how your savings are doing.

**Splits a bill.** One supermarket receipt can become groceries, household and a gift. The parts
always add up to the original amount.

**Knows what isn't really spending.** Mark a payment as refunded, or say who owes you a share of it,
and that part stops counting as spending. *Owed to me* in the home menu lists what is still to come
back, takes repayments in parts and turns a lost cause back into spending.

**Saves for several things at once.** Savings goals in the home menu — a phone, a monitor — each
with its own target and progress, instead of one lump figure for everything.

**Backs itself up.** Choose a place and a password once, and the app saves an encrypted backup every
day or week, receipt photos and taught bank formats included. It keeps the last five copies in a folder and tells you if a
backup fails. [How to send them to Google Drive, GitHub or your own server](docs/Automatic-Backups.md).

**Locks your exports.** Backups and CSV exports can be saved with a password, encrypted with
AES-256. Import them as usual, or turn one back into a normal file in Settings. There is no way to
recover a lost password. The format is [documented](docs/Encrypted-Exports.md), so you can open your
files without the app.

**Stays within reach.** Home-screen widgets in the colours of your theme: balance, spending, what is safe
to spend today, recent transactions, upcoming bills, budgets and quick add. They show nothing while the
app is locked. A Quick Settings tile opens a new expense.

**Notices good habits.** A quiet screen in the home menu shows your recording streak and a few
milestones. A day you spent nothing on counts once you say so, and it takes three empty days in a row
to end a streak.

**Reminds you about planned payments.** A notification on the morning a planned payment is due,
so the reminder reaches you rather than waiting inside the app.

It is deliberately cautious about what it treats as a transaction. One-time passwords, promotions,
balance notifications, bill reminders, failed and reversed payments, and UPI collect requests are
all rejected before parsing. A missed message is an annoyance you fix by hand; an invented one
quietly corrupts your balance, so the parser is tuned for precision and most of its test suite is
cases it must *refuse*.

Nothing is ever added without you confirming it, and the original message is one tap away on every
card so you can check the parser got it right.

## Privacy, concretely

| | |
|---|---|
| Network permissions | none — no `INTERNET`, no `ACCESS_NETWORK_STATE` |
| Analytics / crash reporting | none |
| Accounts or cloud sync | none; encrypted backups go where you choose |
| Identifiers | none generated or stored |
| Where data lives | a database in the app's private storage |
| Notification access | optional, off by default, read-only, never uploaded |
| SMS and storage permissions | none |

Verify the network claim on the APK you are about to install:

```bash
aapt dump permissions LocalWallet-*.apk | grep -i internet   # expect no output
```

Message text is kept only while an item waits for your review. Once you decide, the text is
deleted — the permanent log keeps a message id, a fingerprint and the outcome, never the body.
Full detail in [PRIVACY.md](PRIVACY.md).

## Install

Grab the APK from [Releases](https://github.com/AbhayKabdwal/LocalWallet/releases) and open it on
your phone. Android will ask you to allow installs from this source.

To get updates too, use [Obtainium](https://github.com/ImranR98/Obtainium), a free app that installs
apps straight from their release pages and checks for new versions. With Obtainium on your phone, tap
the badge:

<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/AbhayKabdwal/LocalWallet">
  <img src="docs/assets/badge-obtainium.png" height="48" alt="Get it on Obtainium">
</a>

Or choose *Add App* in Obtainium and paste `https://github.com/AbhayKabdwal/LocalWallet`.

There is no Play Store listing.

## Importing your data

**Coming from Ivy Wallet?** LocalWallet opens its backups, with accounts, categories, budgets, loans and
planned payments. [How to move](docs/Moving-From-Ivy-Wallet.md).

LocalWallet reads its own backups and CSV exports, and exports from Money Manager, Wallet by
BudgetBakers, Spendee and Monefy. For any other app or a spreadsheet, save it as CSV and tell
LocalWallet which column is which.

**Settings → Import data**, pick the app you are coming from, and choose the file. Accounts and
categories named in the file are created as needed, and transfers are linked to both sides.

## Building

JDK 21 and the Android SDK.

```bash
./gradlew :app:assembleDebug          # debug APK
./gradlew :app:assembleRelease        # release APK, unsigned unless you set up a signing key
./gradlew test                        # unit tests
./gradlew detekt                      # lint
```

The SMS parser lives in `shared/sms-parsing` as a plain Kotlin module with no Android or I/O
dependencies, so its tests run in seconds. Bank patterns are **data**, not code:
adding a bank usually means [one entry in a JSON file](docs/Bank-Formats.md) with a made-up example,
which the tests then check.

## Contributing

Bank coverage is the most useful thing to contribute, and the easiest:
[add your bank](docs/Bank-Formats.md). It takes no Kotlin.

Translations are the next best thing. Much of the Hindi, German, Spanish and Russian text was translated
by machine, so corrections from people who speak them are very welcome. The other languages are still
partly in English. The texts are in `shared/ui/core/src/main/res/values-*/strings.xml`.

**Never commit a real bank message.** Redact account numbers to `XX1234` and replace merchant
names before adding a test case — a real SMS in a public repository is a data leak with your name
on the commit.

## Licence

GPL-3.0. See [LICENSE](LICENSE).

LocalWallet is a fork of [Ivy Wallet](https://github.com/Ivy-Apps/ivy-wallet); [NOTICE.md](NOTICE.md) has the credits and what changed.
