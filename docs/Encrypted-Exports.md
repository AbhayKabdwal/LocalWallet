# Password-protected files

When you set a password on a CSV export or a backup, or turn on automatic backups, the app saves an
encrypted file ending in `.lwe`. Import it with **Settings → Import data**, or turn it back into an
ordinary file with **Settings → Open a protected file**.

There is no way to recover the password. If it is lost, so is the file's content.

## Opening one without the app

The format uses standard parts, so your data isn't tied to LocalWallet. All numbers are big-endian.

| Bytes | Content |
|---|---|
| 4 | `LWE2` |
| 4 | PBKDF2 iterations |
| 16 | salt |
| 7 | nonce prefix |
| rest | chunks of 1 MiB, each encrypted with AES-256-GCM and ending in a 16 byte tag |

The key is PBKDF2-HMAC-SHA256 of the password in UTF-8 (NFC normalised). A chunk's nonce is the
prefix, the chunk's index in 4 bytes, and one byte that is 1 for the last chunk and 0 for the others.
The first 31 bytes of the file are the additional authenticated data of every chunk. Only the last
chunk may be shorter than 1 MiB.

Version 1.6.0 wrote `LWE1`: a 12 byte nonce instead of the prefix, and all content encrypted in one
piece. The app and the script below open both. Version 1.6.0 can't open `LWE2`.

With Python and the `cryptography` package:

```python
import getpass, hashlib, sys, unicodedata
from cryptography.hazmat.primitives.ciphers.aead import AESGCM

data = open(sys.argv[1], "rb").read()
assert data[:4] in (b"LWE1", b"LWE2"), "not a protected LocalWallet file"
password = unicodedata.normalize("NFC", getpass.getpass()).encode()
key = hashlib.pbkdf2_hmac("sha256", password, data[8:24], int.from_bytes(data[4:8], "big"), 32)
with open(sys.argv[2], "wb") as out:
    if data[:4] == b"LWE1":
        out.write(AESGCM(key).decrypt(data[24:36], data[36:], data[:36]))
    else:
        size = 1024 * 1024 + 16
        starts = range(31, len(data), size)
        for index, start in enumerate(starts):
            last = index == len(starts) - 1
            nonce = data[24:31] + index.to_bytes(4, "big") + bytes([last])
            out.write(AESGCM(key).decrypt(nonce, data[start:start + size], data[:31]))
```

```bash
python3 open_lwe.py LocalWalletExport.csv.lwe LocalWalletExport.csv
```

The CSV and the JSON inside a backup are UTF-16. A backup is a ZIP with `data.json` and the receipt
photos in `receipts/`.
