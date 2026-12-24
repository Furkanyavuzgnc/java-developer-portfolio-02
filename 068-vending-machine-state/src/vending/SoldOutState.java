// 068-SoldOutState.java
// Author: Furkan Yavuz Genç
// Description: Every product is sold out. Only the service can bring the
// machine back to work.

package vending;

class SoldOutState implements MachineState {

    @Override
    public String name() {
        return "SOLD OUT";
    }

    @Override
    public String insertCoin(VendingMachine machine, int coin) {
        return "Everything is sold out. The coin was returned.";
    }

    @Override
    public String select(VendingMachine machine, int slot) {
        return "Everything is sold out.";
    }

    @Override
    public String startService(VendingMachine machine) {
        machine.changeState(new ServiceState());
        return "Service mode started.";
    }
}
