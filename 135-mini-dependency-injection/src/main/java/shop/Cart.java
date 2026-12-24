// 135-Cart.java
// Author: Furkan Yavuz Genç
// Description: A shopping cart. Every customer needs an own one.

package shop;

import inject.Component;
import inject.Prototype;

import java.util.ArrayList;
import java.util.List;

@Component
@Prototype
public class Cart {

    private final List<String> products = new ArrayList<>();
    private int cents;

    public void add(String product, int price) {
        products.add(product);
        cents += price;
    }

    public List<String> products() {
        return products;
    }

    public int cents() {
        return cents;
    }
}
