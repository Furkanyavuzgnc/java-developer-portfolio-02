# 102 – Encrypted File Vault

Stores files in a folder that can only be opened with a password. The names of the files are encrypted too.

> This is a learning project and has not been checked by security experts.
> Do not use it as the only place for important files. A forgotten password cannot be restored.

## Features

- AES-256-GCM: encrypted data cannot be read or changed without being noticed
- PBKDF2 with 600,000 rounds makes guessing passwords slow
- Large files are encrypted in blocks of 64 KB
- The password can be changed without encrypting all files again

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `EncryptedVaultApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out EncryptedVaultApp
```

Choose another folder with `java -cp out EncryptedVaultApp <folder>`.
A terminal hides the password while typing, the console of an IDE does not.

## How the Keys Work Together

```
password --PBKDF2--> password key --protects--> master key --protects--> index
                                                                           |
                                            one random key for each file <-+
```

## Limits

- The original files stay on the disk and have to be deleted separately
- The number and approximate size of the files are visible
- Someone with access to the folder could replace it with an older copy

## What I Learned

- Deriving a key from a password with salt and many rounds
- Authenticated encryption and why a nonce must never be used twice
- Protecting blocks against swapping and cutting
- Replacing files atomically
