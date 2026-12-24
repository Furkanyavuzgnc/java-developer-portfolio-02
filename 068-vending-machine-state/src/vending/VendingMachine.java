// 068-VendingMachine.java
// Author: Furkan Yavuz Genç
// Description: The machine itself (the context of the State pattern). It
// sends every action to the current state.

package vending;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class VendingMachine {

    private final List<Product> products;
    private final CoinBox coinBox;

    private MachineState state = new IdleState();
    private int credit;
    private int sales;

    public VendingMachine(List<Product> products, CoinBox coinBox) {
        this.products = List.copyOf(products);
        this.coinBox = coinBox;

        if (isEmpty()) {
            state = new SoldOutState();
        }
    }

    // There is no "if" or "switch" for the state here. Each state decides.
    public String insertCoin(int coin) {

        if (!CoinBox.isAccepted(coin)) {
            return "Unknown coin. The coin was returned.";
        }

        return state.insertCoin(this, coin);
    }

    public String select(int slot) {

        if (slot < 1 || slot > products.size()) {
            return "There is no slot " + slot + ".";
        }

        return state.select(this, slot);
    }

    public String cancel() {
        return state.cancel(this);
    }

    public String startService() {
        return state.startService(this);
    }

    public String endService() {
        return state.endService(this);
    }

    public String stateName() {
        return state.name();
    }

    public int credit() {
        return credit;
    }

    public int sales() {
        return sales;
    }

    public List<Product> products() {
        return products;
    }

    // The following methods are package-private: only states may use them.

    void changeState(MachineState newState) {
        state = newState;
    }

    void acceptCoin(int coin) {
        coinBox.add(coin);
        credit += coin;
    }

    void sell(Product product) {
        product.takeOne();
        sales += product.price();
    }

    // Give coins back and reset the credit.
    String payOut(Map<Integer, Integer> coins) {

        coinBox.remove(coins);
        credit = 0;

        if (coins.isEmpty()) {
            return "";
        }

        return " Returned coins: " + coins.entrySet().stream()
                .map(coin -> coin.getValue() + " x " + Money.format(coin.getKey()))
                .collect(Collectors.joining(", "));
    }

    Product product(int slot) {
        return products.get(slot - 1);
    }

    public CoinBox coinBox() {
        return coinBox;
    }

    boolean isEmpty() {
        return products.stream().allMatch(product -> product.stock() == 0);
    }
}
