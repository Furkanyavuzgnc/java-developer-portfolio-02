// 140-Balances.java
// Author: Furkan Yavuz Genç
// Description: The coins of all addresses. They are not stored in the chain
// but calculated from it.

package chain;

import java.util.HashMap;
import java.util.Map;

final class Balances {

    private final Map<String, Long> coins = new HashMap<>();
    private final Map<String, Long> nextNumbers = new HashMap<>();

    Balances copy() {
        Balances copy = new Balances();
        copy.coins.putAll(coins);
        copy.nextNumbers.putAll(nextNumbers);
        return copy;
    }

    long coins(String address) {
        return coins.getOrDefault(address, 0L);
    }

    long nextNumber(String address) {
        return nextNumbers.getOrDefault(address, 0L);
    }

    long total() {
        return coins.values().stream().mapToLong(Long::longValue).sum();
    }

    void apply(Transaction transaction) throws InvalidBlockException {

        if (transaction.amount() <= 0) {
            throw new InvalidBlockException("The amount must be positive.");
        }
        if (!transaction.hasValidSignature()) {
            throw new InvalidBlockException("The signature is wrong.");
        }
        if (transaction.number() != nextNumber(transaction.from())) {
            throw new InvalidBlockException("The transaction number must be " + nextNumber(transaction.from()) + ".");
        }
        if (coins(transaction.from()) < transaction.amount()) {
            throw new InvalidBlockException("The sender has only " + coins(transaction.from()) + " coins.");
        }

        nextNumbers.merge(transaction.from(), 1L, Long::sum);
        coins.merge(transaction.from(), -transaction.amount(), Long::sum);
        coins.merge(transaction.to(), transaction.amount(), Long::sum);
    }

    void reward(Transaction transaction) {
        coins.merge(transaction.to(), transaction.amount(), Long::sum);
    }
}
