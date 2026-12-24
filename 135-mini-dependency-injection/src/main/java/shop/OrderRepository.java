// 135-OrderRepository.java
// Author: Furkan Yavuz Genç
// Description: Remembers all orders.

package shop;

import inject.Component;
import inject.OnClose;
import inject.OnStart;

import java.util.ArrayList;
import java.util.List;

@Component
public class OrderRepository {

    private final List<String> orders = new ArrayList<>();

    @OnStart
    void open() {
        System.out.println("  Repository opened.");
    }

    void save(String order) {
        orders.add(order);
    }

    @OnClose
    void close() {
        System.out.println("  Repository closed with " + orders.size() + " orders.");
    }
}
