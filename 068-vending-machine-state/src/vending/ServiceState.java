// 068-ServiceState.java
// Author: Furkan Yavuz Genç
// Description: The operator can refill products while customers cannot use
// the machine.

package vending;

class ServiceState implements MachineState {

    @Override
    public String name() {
        return "SERVICE";
    }

    // In service mode a selection refills the slot.
    @Override
    public String select(VendingMachine machine, int slot) {
        Product product = machine.product(slot);
        product.refill(5);
        return product.name() + " was refilled. Stock: " + product.stock();
    }

    @Override
    public String endService(VendingMachine machine) {
        machine.changeState(machine.isEmpty() ? new SoldOutState() : new IdleState());
        return "Service mode ended.";
    }
}
