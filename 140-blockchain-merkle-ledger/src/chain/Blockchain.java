// 140-Blockchain.java
// Author: Furkan Yavuz Genç
// Description: The chain of blocks, together with transactions that wait for
// the next block.

package chain;

import java.util.ArrayList;
import java.util.List;

public final class Blockchain {

    public static final long REWARD = 50;

    private final int difficulty;
    private List<Block> blocks = new ArrayList<>(List.of(Block.genesis()));
    private Balances balances = new Balances();
    private final List<Transaction> waiting = new ArrayList<>();

    public Blockchain(int difficulty) {
        this.difficulty = difficulty;
    }

    // A second participant of the network with the same data
    public Blockchain copy() {
        Blockchain copy = new Blockchain(difficulty);
        copy.blocks = new ArrayList<>(blocks);
        copy.balances = balances.copy();
        copy.waiting.addAll(waiting);
        return copy;
    }

    public List<Block> blocks() {
        return List.copyOf(blocks);
    }

    public List<Transaction> waiting() {
        return List.copyOf(waiting);
    }

    public long balance(String address) {
        return balances.coins(address);
    }

    public long totalCoins() {
        return balances.total();
    }

    // The number for the next transaction, including those that still wait.
    public long nextNumber(String address) {
        return balances.nextNumber(address)
                + waiting.stream().filter(transaction -> transaction.from().equals(address)).count();
    }

    // Tests the transaction after all waiting ones. This prevents spending the
    // same coins twice.
    public void submit(Transaction transaction) throws InvalidBlockException {
        Balances test = balances.copy();
        for (Transaction earlier : waiting) {
            test.apply(earlier);
        }
        test.apply(transaction);
        waiting.add(transaction);
    }

    public Block mine(String minerAddress) {

        List<Transaction> transactions = new ArrayList<>();
        transactions.add(Transaction.reward(minerAddress, REWARD, blocks.size()));
        transactions.addAll(waiting);

        Block block = Block.mine(blocks.size(), blocks.getLast().hash(), difficulty, transactions);

        try {
            add(block);
        } catch (InvalidBlockException e) {
            throw new IllegalStateException("Own blocks are always valid.", e);
        }

        return block;
    }

    // Accepts a block, no matter who found it.
    public void add(Block block) throws InvalidBlockException {
        balances = check(block, blocks.getLast(), balances);
        blocks.add(block);
        removeFinished();
    }

    // Transactions that are now in the chain, or are not possible any more
    private void removeFinished() {
        List<Transaction> old = List.copyOf(waiting);
        waiting.clear();
        for (Transaction transaction : old) {
            try {
                submit(transaction);
            } catch (InvalidBlockException e) {
                // Already executed, or the coins are gone.
            }
        }
    }

    private Balances check(Block block, Block previous, Balances before) throws InvalidBlockException {

        if (block.height() != previous.height() + 1 || !block.previousHash().equals(previous.hash())) {
            throw new InvalidBlockException("It does not follow the previous block.");
        }
        if (block.difficulty() != difficulty || !block.hasEnoughWork()) {
            throw new InvalidBlockException("The proof of work is missing.");
        }
        if (block.transactions().isEmpty() || !block.merkleRoot().equals(Block.rootOf(block.transactions()))) {
            throw new InvalidBlockException("The transactions do not fit to the Merkle root.");
        }

        Transaction reward = block.transactions().getFirst();

        if (!reward.isReward() || reward.amount() != REWARD || reward.number() != block.height()) {
            throw new InvalidBlockException("The reward is wrong.");
        }

        Balances after = before.copy();

        // A second reward has no valid signature, so it is refused here.
        for (Transaction transaction : block.transactions().subList(1, block.transactions().size())) {
            after.apply(transaction);
        }

        // At the end: new coins cannot be spent in the same block.
        after.reward(reward);
        return after;
    }

    // Returns the height of the first wrong block, or -1. Everything is
    // calculated again from the beginning.
    public static int findInvalidBlock(List<Block> blocks, int difficulty) {

        if (blocks.isEmpty() || !blocks.getFirst().equals(Block.genesis())) {
            return 0;
        }

        Blockchain chain = new Blockchain(difficulty);

        for (Block block : blocks.subList(1, blocks.size())) {
            try {
                chain.add(block);
            } catch (InvalidBlockException e) {
                return chain.blocks.size();
            }
        }

        return -1;
    }

    /*
     * If two miners find a block at the same time, there are two versions. The
     * rule: the longest valid chain wins, because it contains the most work.
     * Returns false if the own chain stays.
     */
    public boolean replaceBy(List<Block> other) {

        if (other.size() <= blocks.size() || findInvalidBlock(other, difficulty) >= 0) {
            return false;
        }

        List<Transaction> lost = new ArrayList<>();
        for (Block block : blocks) {
            block.transactions().stream().filter(transaction -> !transaction.isReward()).forEach(lost::add);
        }

        Blockchain replacement = new Blockchain(difficulty);
        for (Block block : other.subList(1, other.size())) {
            try {
                replacement.add(block);
            } catch (InvalidBlockException e) {
                throw new IllegalStateException(e);
            }
        }

        blocks = replacement.blocks;
        balances = replacement.balances;

        // Transactions that only existed in the old version wait again.
        waiting.addAll(0, lost);
        removeFinished();
        return true;
    }
}
