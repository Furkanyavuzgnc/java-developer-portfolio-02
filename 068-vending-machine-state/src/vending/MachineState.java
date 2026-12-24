// 068-MachineState.java
// Author: Furkan Yavuz Genç
// Description: The State interface. The default methods reject every action,
// so each state only implements the actions that it allows.

package vending;

public interface MachineState {

    String name();

    default String insertCoin(VendingMachine machine, int coin) {
        return "Coins are not accepted right now.";
    }

    default String select(VendingMachine machine, int slot) {
        return "You cannot select a product right now.";
    }

    default String cancel(VendingMachine machine) {
        return "There is nothing to cancel.";
    }

    default String startService(VendingMachine machine) {
        return "Service is only possible when the machine is idle.";
    }

    default String endService(VendingMachine machine) {
        return "The machine is not in service mode.";
    }
}
