# Notice

This project is a modified version of [Ivy Wallet](https://github.com/Ivy-Apps/ivy-wallet) by
Ivy Apps Ltd. and its contributors, which the original authors discontinued on 5 November 2024.

Forked on 21 November 2026 from commit `eb08c930c` (version 2026.10.22, version code 207).

Licensed under the GNU General Public License v3.0, as is the original. The great majority of this
codebase is the original authors' work, and the in-app contributors credit and attributions screens
were kept for that reason.

## Theme pictures

The pictures in the four picture themes were cropped and resized from these files on Wikimedia
Commons:

| Theme | Picture | Licence |
|---|---|---|
| Black Cat | [Black Cat](https://commons.wikimedia.org/wiki/File:Black_Cat_(22553764744).jpg), by Image Catalog | CC0 |
| Tabby | [Tabby cat with blue eyes](https://commons.wikimedia.org/wiki/File:Tabby_cat_with_blue_eyes-3336579.jpg), by AdinaVoicu | CC0 |
| Night Blossom | [Cherry trees at night (detail)](https://commons.wikimedia.org/wiki/File:Cherry_trees_at_night_(detail)_by_Katsushika_%C5%8Ci.jpg), by Katsushika Ōi | Public domain |
| Great Wave | [The Great Wave off Kanagawa](https://commons.wikimedia.org/wiki/File:Tsunami_by_hokusai_19th_century.jpg), by Katsushika Hokusai | Public domain |

## Modifications

Changes made in this fork, beginning 21 November 2026:

- Removed Firebase Crashlytics and the Google Services Gradle plugin, and deleted the committed
  `google-services.json` belonging to the upstream project.
- Removed the Firebase Firestore-backed in-app poll (`:feature:poll`) and the persistent device
  identifier it reported.
- Removed the Google Play Core in-app review and in-app update integrations and the Play Services
  dependencies.
- Removed the Contributors and Releases screens, which queried the GitHub API at runtime.
- Removed the remote exchange-rate data source; rates are now entered manually.
- Removed Ktor and the `INTERNET` and `ACCESS_NETWORK_STATE` permissions. The app makes no network
  requests.
- Removed the unused `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION` permissions and
  `usesCleartextTraffic`.
- Added a user-customisable theming engine: palettes, presets, Material You support, a configurable
  glow/emphasis level, and palette export/import. Both the Material3 and legacy colour systems are
  driven from it.
- Added optional on-device import of transactions from bank notifications, off by default.
- Removed the GitHub repository card from the home quick-access menu.
- Renamed the packages, classes, resources and build plugins to LocalWallet (24 December 2026). The
  names of the database and preference files were kept, so existing data still loads.
- Redesigned the main screens around neutral cards, and gave each of ten themes its own light and
  dark surfaces.
- Rebuilt the reports: spending pace, daily and weekday patterns, top merchants, recurring payments.
- Added password-protected exports, a spending widget, streaks and milestones, and home tips.
- Added scheduled encrypted backups, budget alerts and rollover, split transactions, a bill calendar,
  a monthly recap, refunds and money owed, and category rules.
- Removed the import steps for less common apps, the inherited GitHub automations and leftover cloud
  dialogs.
- Fixed calculation errors in currency conversion, recurring and planned payments, budgets, loans,
  time zones, CSV import and reports.
