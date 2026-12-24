// 140-BlockchainApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu with some people who send coins to each
// other.

import chain.Block;
import chain.Blockchain;
import chain.InvalidBlockException;
import chain.MerkleTree;
import chain.Transaction;
import chain.Wallet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class BlockchainApp {

    private static final int DIFFICULTY = 16;

    private static final Scanner scanner = new Scanner(System.in);
    private static final Map<String, Wallet> wallets = new LinkedHashMap<>();
    private static final Blockchain chain = new Blockchain(DIFFICULTY);

    public static void main(String[] args) {

        for (String name : List.of("ann", "bob", "cem")) {
            wallets.put(name, new Wallet());
        }

        System.out.println("===== BLOCKCHAIN LEDGER =====");
        System.out.println("For learning only, these coins have no value. People: " + String.join(", ", wallets.keySet()));

        try {
            while (true) {

                System.out.println("\n1. Mine a Block");
                System.out.println("2. Send Coins");
                System.out.println("3. Show the Chain");
                System.out.println("4. Show the Balances");
                System.out.println("5. Prove a Transaction");
                System.out.println("6. Manipulate the Chain");
                System.out.println("7. Two Versions of the Chain");
                System.out.println("8. Exit");

                switch (readLine("Enter your choice: ")) {
                    case "1" -> mine();
                    case "2" -> send();
                    case "3" -> showChain();
                    case "4" -> showBalances();
                    case "5" -> prove();
                    case "6" -> manipulate();
                    case "7" -> fork();
                    case "8" -> {
                        System.out.println("Goodbye!");
                        return;
                    }
                    default -> System.out.println("Invalid choice! Please select 1-8.");
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }
    }

    private static Wallet readWallet(String prompt) {
        Wallet wallet = wallets.get(readLine(prompt).toLowerCase(Locale.ROOT));
        if (wallet == null) {
            System.out.println("Error: Unknown person.");
        }
        return wallet;
    }

    private static String nameOf(String address) {
        return wallets.entrySet().stream().filter(entry -> entry.getValue().address().equals(address))
                .map(Map.Entry::getKey).findFirst().orElse("new coins");
    }

    private static String describe(Transaction transaction) {
        return nameOf(transaction.from()) + " -> " + nameOf(transaction.to()) + ": " + transaction.amount();
    }

    private static void mine() {

        Wallet miner = readWallet("Who is mining? ");

        if (miner != null) {
            long start = System.nanoTime();
            Block block = chain.mine(miner.address());
            System.out.println("Block " + block.height() + " found after " + (block.nonce() + 1) + " attempts and "
                    + (System.nanoTime() - start) / 1_000_000 + " ms: " + block.hash());
        }
    }

    private static void send() {

        Wallet from = readWallet("From: ");
        Wallet to = from == null ? null : readWallet("To: ");

        if (to == null) {
            return;
        }

        try {
            long amount = Long.parseLong(readLine("Amount: "));
            chain.submit(Transaction.create(from, to.address(), amount, chain.nextNumber(from.address())));
            System.out.println("The transaction waits for the next block.");
        } catch (NumberFormatException e) {
            System.out.println("Error: Please enter a whole number.");
        } catch (InvalidBlockException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void showChain() {
        for (Block block : chain.blocks()) {
            System.out.println("Block " + block.height() + "  " + block.hash().substring(0, 20) + "...  previous "
                    + block.previousHash().substring(0, 20) + "...");
            block.transactions().forEach(transaction -> System.out.println("    " + describe(transaction)));
        }
        chain.waiting().forEach(transaction -> System.out.println("Waiting: " + describe(transaction)));
    }

    private static void showBalances() {
        wallets.forEach((name, wallet) -> System.out.println(name + ": " + chain.balance(wallet.address())));
    }

    // A phone does not need the complete chain, only the Merkle root.
    private static void prove() {

        try {
            Block block = chain.blocks().get(Integer.parseInt(readLine("Block: ")));
            List<Transaction> transactions = block.transactions();
            for (int i = 0; i < transactions.size(); i++) {
                System.out.println("  " + i + ": " + describe(transactions.get(i)));
            }
            int index = Integer.parseInt(readLine("Transaction: "));
            String hash = transactions.get(index).hash();
            List<MerkleTree.Step> proof = new MerkleTree(transactions.stream().map(Transaction::hash).toList())
                    .proof(index);

            System.out.println("The proof has " + proof.size() + " hashes for " + transactions.size()
                    + " transactions.");
            System.out.println("Result: " + (MerkleTree.verify(hash, proof, block.merkleRoot()) ? "valid" : "wrong"));
        } catch (NumberFormatException | IndexOutOfBoundsException e) {
            System.out.println("Error: This number does not exist.");
        }
    }

    // Changes a copy of the chain, the real one stays as it is.
    private static void manipulate() {

        List<Block> blocks = new ArrayList<>(chain.blocks());

        if (blocks.size() < 3) {
            System.out.println("Please mine at least two blocks first.");
            return;
        }

        Block target = blocks.get(1);
        Transaction reward = target.transactions().getFirst();
        List<Transaction> changed = new ArrayList<>(target.transactions());
        changed.set(0, new Transaction(reward.from(), reward.to(), 1_000_000, reward.number(), ""));

        blocks.set(1, new Block(target.height(), target.previousHash(), target.merkleRoot(), target.difficulty(),
                target.nonce(), changed));
        System.out.println("Changing block 1 so that the miner gets 1000000 coins.");
        System.out.println("First wrong block: " + Blockchain.findInvalidBlock(blocks, DIFFICULTY));
        System.out.println("A new Merkle root changes the hash of block 1, so the proof of work of block 1 and of");
        System.out.println("all later blocks would have to be calculated again, faster than everybody else.");
    }

    // Two miners work at the same time without knowing of each other.
    private static void fork() {
        Blockchain other = chain.copy();
        chain.mine(wallets.get("ann").address());
        other.mine(wallets.get("bob").address());
        System.out.println("Ann and Bob found different blocks with the height " + (chain.blocks().size() - 1) + ".");
        System.out.println("Accept Bob's chain with the same length? " + chain.replaceBy(other.blocks()));
        other.mine(wallets.get("bob").address());
        System.out.println("Bob finds another block. Accept his longer chain? " + chain.replaceBy(other.blocks()));
        System.out.println("The reward for Ann's block does not exist any more.");
        showBalances();
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
