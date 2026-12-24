// 088-Order.java
// Author: Furkan Yavuz Genç
// Description: The example data: an order with an address and several items.

package shop;

import java.util.List;

public record Order(String customer, String email, int age, Address address, List<Item> items, String coupon) {

    public record Address(String street, String city, String postalCode) {
    }

    public record Item(String product, int quantity, double price) {
    }

    public double total() {
        return items.stream().mapToDouble(item -> item.quantity() * item.price()).sum();
    }
}
