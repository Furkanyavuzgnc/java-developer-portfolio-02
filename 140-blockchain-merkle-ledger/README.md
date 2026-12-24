# 140 – Blockchain Ledger with Merkle Proofs

Shows how a blockchain works inside: signatures, mining, Merkle trees and competing versions. It is a model for
learning. The coins have no value and nothing is sent over a network.

## Features

- Transactions are signed with Ed25519 and can only be executed once
- Mining with proof of work
- Merkle proofs: check a transaction without knowing the others
- Finds the first manipulated block
- If two versions exist, the longest valid chain wins

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `BlockchainApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out BlockchainApp
```

Start by mining a block, because at the beginning nobody has coins.

## Why Can Nobody Change Old Blocks?

1. Changing a transaction changes the Merkle root
2. The Merkle root is part of the hash of the block, so the proof of work is not valid any more
3. The hash is part of the next block, so all following blocks are wrong too

## Limits

Real systems adjust the difficulty automatically, compare the total work instead of the length and store the
data permanently. Here, the keys only exist while the program is running.

## What I Learned

- Hash chains and proof of work
- Merkle trees and proofs with logarithmic size
- Digital signatures and protection against repeated transactions
- Agreeing on one version without a central authority
