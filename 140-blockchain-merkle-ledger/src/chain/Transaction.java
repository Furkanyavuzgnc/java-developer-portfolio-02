// 140-Transaction.java
// Author: Furkan Yavuz Genç
// Description: Moves coins from one address to another.

package chain;

/*
 * number: counts the transactions of a sender: 0, 1, 2 ... Otherwise somebody
 *         could copy a signed transaction and execute it again and again.
 *
 * The reward for mining has no sender. Its number is the height of the block,
 * so that two rewards never have the same hash.
 */
public record Transaction(String from, String to, long amount, long number, String signature) {

    static final String MINT = "";

    public static Transaction create(Wallet sender, String to, long amount, long number) {
        String hash = Hash.of(sender.address(), to, amount, number);
        return new Transaction(sender.address(), to, amount, number, sender.sign(hash));
    }

    static Transaction reward(String miner, long amount, long height) {
        return new Transaction(MINT, miner, amount, height, "");
    }

    boolean isReward() {
        return from.equals(MINT);
    }

    // What is signed. The signature itself cannot be a part of it.
    private String content() {
        return Hash.of(from, to, amount, number);
    }

    public String hash() {
        return Hash.of(content(), signature);
    }

    boolean hasValidSignature() {
        return Wallet.isValid(from, content(), signature);
    }
}
