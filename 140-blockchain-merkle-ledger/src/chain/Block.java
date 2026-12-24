// 140-Block.java
// Author: Furkan Yavuz Genç
// Description: A block of transactions. It contains the hash of the previous
// block.

package chain;

import java.util.List;

public record Block(int height, String previousHash, String merkleRoot, int difficulty, long nonce,
                    List<Transaction> transactions) {

    public Block {
        transactions = List.copyOf(transactions);
    }

    static Block genesis() {
        return new Block(0, "0".repeat(64), "0".repeat(64), 0, 0, List.of());
    }

    static String rootOf(List<Transaction> transactions) {
        return new MerkleTree(transactions.stream().map(Transaction::hash).toList()).root();
    }

    // The transactions are represented by the Merkle root.
    public String hash() {
        return Hash.of(height, previousHash, merkleRoot, difficulty, nonce);
    }

    boolean hasEnoughWork() {
        return Hash.leadingZeroBits(hash()) >= difficulty;
    }

    // Proof of work: try numbers until the hash starts with enough zeros. This
    // is slow to find, but everybody can check it immediately.
    static Block mine(int height, String previousHash, int difficulty, List<Transaction> transactions) {
        String root = rootOf(transactions);
        for (long nonce = 0; ; nonce++) {
            Block block = new Block(height, previousHash, root, difficulty, nonce, transactions);
            if (block.hasEnoughWork()) {
                return block;
            }
        }
    }
}
