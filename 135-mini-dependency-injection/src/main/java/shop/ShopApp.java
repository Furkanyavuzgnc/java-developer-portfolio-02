// 135-ShopApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the example.

package shop;

import inject.Container;
import inject.ContainerException;

public class ShopApp {

    // Each of these classes needs the other one.
    static class Chicken {
        Chicken(Egg egg) {
        }
    }

    static class Egg {
        Egg(Chicken chicken) {
        }
    }

    public static void main(String[] args) {

        System.out.println("===== MINI DEPENDENCY INJECTION =====");
        System.out.println("\nStarting the shop:");

        try (Container container = Container.scan("shop")) {

            System.out.println("\nComponents and what they need:");
            container.describe().forEach((name, needs) ->
                    System.out.println("  " + name + (needs.isEmpty() ? "" : " <- " + String.join(", ", needs))));

            System.out.println("\nSelling:");
            Checkout checkout = container.get(Checkout.class);
            checkout.buy("Ann", "Lamp", 2500);
            checkout.buy("Bob", "Desk", 12000);

            System.out.println("\nClosing the shop:");
        }

        System.out.println("\nTwo classes that need each other:");

        try (Container container = Container.of(Chicken.class, Egg.class)) {
            System.out.println("  This line is never reached: " + container);
        } catch (ContainerException e) {
            System.out.println("  Error: " + e.getMessage());
        }
    }
}
