// 128-ShoppingCartTest.java
// Author: Furkan Yavuz Genç
// Description: Example tests. All of them pass.

package shop;

import minitest.AfterEach;
import minitest.BeforeEach;
import minitest.Cases;
import minitest.Check;
import minitest.Disabled;
import minitest.Test;

class ShoppingCartTest {

    private ShoppingCart cart;

    @BeforeEach
    void createCart() {
        cart = new ShoppingCart();
        cart.add("Lamp", 2500);
    }

    @AfterEach
    void removeCart() {
        cart = null;
    }

    @Test
    void addsTheSameProductOnlyOnce() {
        cart.add("Lamp", 2500);
        Check.equal(1, cart.size());
        Check.equal(5000, cart.total());
    }

    @Test("large orders get a discount")
    @Cases({"7499, 9999", "7500, 9000", "17500, 18000"})
    void discount(int price, int expectedTotal) {
        cart.add("Desk", price);
        Check.equal(expectedTotal, cart.total());
    }

    @Test(expected = IllegalArgumentException.class)
    void refusesNegativePrices() {
        cart.add("Chair", -1);
    }

    @Test(timeoutMillis = 500)
    void isFastEnough() {
        for (int i = 0; i < 10_000; i++) {
            cart.add("Product " + i, 1);
        }
        Check.equal(10_001, cart.size());
    }

    @Test
    @Disabled("Coupons are planned for the next version.")
    void acceptsCoupons() {
        Check.fail("not implemented");
    }
}
