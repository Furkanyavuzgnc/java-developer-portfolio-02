// 068-IdleState.java
// Author: Furkan Yavuz Genç
// Description: The machine waits for the first coin. Selecting a product
// only shows its price.

package vending;

class IdleState implements MachineState {

    @Override
    public String name() {
        return "IDLE";
    }

    @Override
    public String insertCoin(VendingMachine machine, int coin) {
        machine.acceptCoin(coin);
        machine.changeState(new HasMoneyState());
        return "Credit: " + Money.format(machine.credit());
    }

    @Override
    public String select(VendingMachine machine, int slot) {
        Product product = machine.product(slot);
        return product.name() + " costs " + Money.format(product.price()) + ". Please insert coins.";
    }

    @Override
    public String startService(VendingMachine machine) {
        machine.changeState(new ServiceState());
        return "Service mode started.";
    }
}
