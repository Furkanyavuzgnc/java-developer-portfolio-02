// 068-VendingMachineApp.java
// Author: Furkan Yavuz Genç
// Description: The console front of the vending machine for customers and
// for the service.

import vending.CoinBox;
import vending.Money;
import vending.Product;
import vending.VendingMachine;

import java.util.List;
import java.util.Scanner;

public class VendingMachineApp {

    public static void main(String[] args) {

        VendingMachine machine = new VendingMachine(List.of(
                new Product("Water", 80, 3),
                new Product("Orange Juice", 170, 2),
                new Product("Chocolate", 130, 1),
                new Product("Coffee", 210, 2)), new CoinBox(2));

        Scanner scanner = new Scanner(System.in);

        System.out.println("===== VENDING MACHINE =====");
        showHelp();
        showProducts(machine);

        while (true) {

            System.out.print("\n[" + machine.stateName() + ", credit "
                    + Money.format(machine.credit()) + "] > ");

            if (!scanner.hasNextLine()) {
                break;
            }

            String[] parts = scanner.nextLine().trim().split("\\s+");

            if (parts[0].equals("exit")) {
                break;
            }

            System.out.println(execute(machine, parts));
        }

        System.out.println("Goodbye!");
    }

    private static void showHelp() {

        System.out.println("""
                Commands:
                  coin <cents>     insert a coin (10, 20, 50, 100, 200)
                  buy <slot>       choose a product
                  cancel           get your money back
                  list             show the products
                  service, done    start and end the service mode
                  refill <slot>    add products in service mode
                  report           show coins and sales in service mode
                  help, exit""");
    }

    private static String execute(VendingMachine machine, String[] parts) {

        try {
            return switch (parts[0]) {
                case "coin" -> machine.insertCoin(Integer.parseInt(parts[1]));
                case "buy" -> machine.stateName().equals("SERVICE")
                        ? "The machine is in service mode." : machine.select(Integer.parseInt(parts[1]));
                case "refill" -> machine.stateName().equals("SERVICE")
                        ? machine.select(Integer.parseInt(parts[1])) : "Start the service mode first.";
                case "cancel" -> machine.cancel();
                case "service" -> machine.startService();
                case "done" -> machine.endService();
                case "report" -> machine.stateName().equals("SERVICE")
                        ? "Coins: " + machine.coinBox() + "\nTotal: "
                        + Money.format(machine.coinBox().total()) + ", sales: " + Money.format(machine.sales())
                        : "Start the service mode first.";
                case "list" -> {
                    showProducts(machine);
                    yield "";
                }
                case "help" -> {
                    showHelp();
                    yield "";
                }
                default -> "Unknown command. Type 'help'.";
            };
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
            return "Please add a number, for example: coin 100";
        }
    }

    private static void showProducts(VendingMachine machine) {

        System.out.println();
        int slot = 1;

        for (Product product : machine.products()) {
            System.out.printf("  %d. %-14s %6s   %s%n", slot++, product.name(),
                    Money.format(product.price()),
                    product.stock() == 0 ? "SOLD OUT" : product.stock() + " left");
        }
    }
}
