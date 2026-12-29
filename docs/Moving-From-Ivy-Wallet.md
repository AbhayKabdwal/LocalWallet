# Moving from Ivy Wallet

Ivy Wallet is no longer developed. LocalWallet is a fork of it and opens its backups, so you can carry
on with your history. The two apps install side by side: nothing changes in Ivy Wallet until you
remove it yourself.

## 1. Make a backup in Ivy Wallet

Open *Settings → Backup Data* and save the ZIP file somewhere on your phone. *Export CSV* works too,
but it only holds transactions.

## 2. Open it in LocalWallet

- On a new install, choose *Import backup file*.
- Otherwise go to *Settings → Import data → Ivy Wallet*.

Then pick the ZIP file. Import it **before** you add things by hand, and only once.

## What comes along

Accounts, categories, transactions, transfers, budgets, loans and their records, planned payments,
tags and your main currency.

## Check it

Compare the balance of each account in the two apps. Keep Ivy Wallet and the backup file until you are
happy with the result.

If an amount in a foreign currency looks wrong, check *Settings → Exchange rates*. LocalWallet has no
internet access, so it does not download rates.

## If it fails

[Open an issue](https://github.com/AbhayKabdwal/LocalWallet/issues/new/choose) with your Ivy Wallet
version and what the app said. **Do not attach the backup**: it is your whole financial history.
