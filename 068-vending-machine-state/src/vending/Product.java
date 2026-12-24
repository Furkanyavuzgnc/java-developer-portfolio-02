// 068-Product.java
// Author: Furkan Yavuz Genç
// Description: A product slot of the machine with its price in cents and the
// remaining stock.

package vending;

public class Product {

    private final String name;
    private final int price;
    private int stock;

    public Product(String name, int price, int stock) {
        this.name = name;
        this.price = price;
        this.stock = stock;
    }

    public String name() {
        return name;
    }

    public int price() {
        return price;
    }

    public int stock() {
        return stock;
    }

    void takeOne() {
        stock--;
    }

    void refill(int amount) {
        stock += amount;
    }
}
