# 123 – Digital Signature Tool

Signs files with Ed25519 and checks whether a file was changed.

## What a Signature Proves

- The file was not changed after signing
- It was signed by somebody who has the private key

It does **not** prove who owns the key. Compare the fingerprint with the other person, for example by phone.
The time of the signature comes from the clock of the signer and is only a claim.

## Features

- Creates key pairs in the common PEM format, which OpenSSL can read
- The private key is encrypted with a password (AES-256, PBKDF2)
- Works with files of any size
- Existing keys are never replaced

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `SignatureToolApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out SignatureToolApp
```

Keys are saved in the folder `keys`, which is excluded from Git.
The signature of `letter.txt` is stored next to it as `letter.txt.sig`.

## What I Learned

- Private and public keys, signing and verifying
- Why the hash of a file is signed instead of the file itself
- Saving a private key safely
- Checking the signature before trusting any other information
