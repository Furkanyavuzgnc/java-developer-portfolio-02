# 092 – TOTP Authenticator

Creates and checks the six-digit codes that are used for two-factor authentication.
The codes are compatible with common authenticator apps.

> This is a learning project. The secret is random, stays in memory and is lost when the program ends.
> Do not use it for real accounts.

## Features

- Codes according to RFC 6238 with SHA-1, SHA-256 or SHA-512
- Secrets in Base32 and `otpauth://` links for authenticator apps
- Accepts small clock differences
- Rejects used codes and blocks repeated guessing
- Checks the official examples of the standard

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `TotpAuthenticatorApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out TotpAuthenticatorApp
```

## How It Works

```
step = current Unix time / 30
hash = HMAC-SHA1(secret, step)
code = four bytes of the hash, reduced to six digits
```

## What I Learned

- Calculating an HMAC in Java
- Converting bytes with bit operations
- Comparing secrets in constant time
- Why correct codes alone are not enough: reuse and guessing must be prevented
