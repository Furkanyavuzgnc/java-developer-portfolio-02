// 135-Checkout.java
// Author: Furkan Yavuz Genç
// Description: Gets a new cart for every customer from a provider.

package shop;

import inject.Component;
import inject.Provider;

@Component
public class Checkout {

    private final Provider<Cart> carts;
    private final OrderService service;

    public Checkout(Provider<Cart> carts, OrderService service) {
        this.carts = carts;
        this.service = service;
    }

    public void buy(String customer, String product, int cents) {
        Cart cart = carts.get();
        cart.add(product, cents);
        service.order(customer, cart);
    }
}
