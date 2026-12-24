// 068-HasMoneyState.java
// Author: Furkan Yavuz Genç
// Description: The customer has inserted money and can add more coins,
// choose a product or cancel.

package vending;

import java.util.Map;
import java.util.Optional;

class HasMoneyState implements MachineState {

    @Override
    public String name() {
        return "HAS MONEY";
    }

    @Override
    public String insertCoin(VendingMachine machine, int coin) {
        machine.acceptCoin(coin);
        return "Credit: " + Money.format(machine.credit());
    }

    @Override
    public String select(VendingMachine machine, int slot) {

        Product product = machine.product(slot);

        if (product.stock() == 0) {
            return product.name() + " is sold out. Choose another product or cancel.";
        }

        int missing = product.price() - machine.credit();

        if (missing > 0) {
            return "Please insert " + Money.format(missing) + " more for " + product.name() + ".";
        }

        // Check the change before the sale, otherwise the customer would lose money.
        Optional<Map<Integer, Integer>> change = machine.coinBox().findChange(-missing);

        if (change.isEmpty()) {
            return "The machine cannot give the correct change. Use other coins or cancel.";
        }

        machine.sell(product);
        String message = "Enjoy your " + product.name() + "!" + machine.payOut(change.get());

        machine.changeState(machine.isEmpty() ? new SoldOutState() : new IdleState());
        return message;
    }

    @Override
    public String cancel(VendingMachine machine) {

        // The inserted coins are in the box, so a refund is always possible.
        Map<Integer, Integer> refund = machine.coinBox().findChange(machine.credit()).orElseThrow();
        String message = "The sale was cancelled." + machine.payOut(refund);

        machine.changeState(new IdleState());
        return message;
    }
}
