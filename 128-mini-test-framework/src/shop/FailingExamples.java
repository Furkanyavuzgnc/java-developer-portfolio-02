// 128-FailingExamples.java
// Author: Furkan Yavuz Genç
// Description: These tests fail on purpose, to show what the report looks
// like.

package shop;

import minitest.Check;
import minitest.Test;

import java.util.List;

class FailingExamples {

    @Test
    void wrongTotal() {
        ShoppingCart cart = new ShoppingCart();
        cart.add("Lamp", 2500);
        Check.equal(2400, cart.total());
    }

    @Test
    void unexpectedException() {
        List.of("a", "b").get(5);
    }

    @Test(timeoutMillis = 100)
    void endlessLoop() throws InterruptedException {
        while (true) {
            Thread.sleep(10);
        }
    }

    @Test(expected = IllegalStateException.class)
    void nothingIsThrown() {
        new ShoppingCart().size();
    }
}
