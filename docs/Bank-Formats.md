# Adding your bank

LocalWallet reads a bank alert by comparing it with known formats. If yours isn't known, you can teach
it on your phone, share that with others, or add it to the app for everyone. None of this needs Kotlin.

> **Never post a real bank message.** Change the amounts, account numbers, names, shops and reference
> numbers first.

## Teach it on your phone

*Settings → Message formats → Teach a new format*. Paste a message and check what the app read.

## Share it with someone

In *Message formats*, tap the share icon next to a format. Numbers and payment addresses are taken out,
and you see the exact text before it leaves the app. Names can't be recognised reliably, so look for
yours and replace it with `{any}`.

The other person taps *Add a shared format* and pastes the text or opens the file. They see what it
matches before adding it, and every alert it reads still waits for their review.

## Add it for everyone

Send the text from *Share format* in a
[bank format issue](https://github.com/AbhayKabdwal/LocalWallet/issues/new?template=bank-format.yml), or
open a pull request that adds an entry to
[`bank-formats.json`](../shared/sms-parsing/src/main/resources/bank-formats.json):

```json
{
    "name": "Example Bank - card payment",
    "sender": "EXBANK",
    "direction": "expense",
    "currency": "INR",
    "format": "INR {amount} spent on card {account} at {payee}. Avl bal INR {balance}",
    "example": "INR 250.00 spent on card XX1234 at Corner Cafe. Avl bal INR 5000.00",
    "amount": "250.00"
}
```

| Field | |
|---|---|
| `name` | The bank and the kind of message |
| `sender` | A part of the sender's name that only this bank uses. Required here |
| `direction` | `expense` or `income` |
| `currency` | Three-letter code. Leave it out if the bank uses several |
| `format` | The message, with markers for the parts that change |
| `example` | A **made-up** message the format should read |
| `amount` | The amount in the example |

The markers:

| Marker | Stands for |
|---|---|
| `{amount}` | The amount. Required |
| `{account}` | The end of the card or account number |
| `{payee}` | The shop or person |
| `{ref}` | A reference number |
| `{date}` | A date or time |
| `{balance}` | The balance after the payment |
| `{any}` | Anything else that changes |

Keep the bank's own words around the markers. They are what stops the format from matching other
messages.

The tests check that every entry reads its own example:

```bash
./gradlew :shared:sms-parsing:testDebugUnitTest
```
