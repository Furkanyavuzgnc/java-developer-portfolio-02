// 088-OrderRules.java
// Author: Furkan Yavuz Genç
// Description: The rules for orders. They read almost like a specification.

package shop;

import validation.Rule;

import static validation.Rule.all;
import static validation.Rule.each;
import static validation.Rule.field;
import static validation.Rules.between;
import static validation.Rules.email;
import static validation.Rules.length;
import static validation.Rules.matches;
import static validation.Rules.notBlank;
import static validation.Rules.notEmpty;
import static validation.Rules.required;

public final class OrderRules {

    private static final Rule<Order.Address> ADDRESS = all(
            field("street", Order.Address::street, notBlank()),
            field("city", Order.Address::city, notBlank().andThen(length(2, 50))),
            field("postalCode", Order.Address::postalCode,
                    notBlank().andThen(matches("\\d{5}", "must have 5 digits"))));

    private static final Rule<Order.Item> ITEM = all(
            field("product", Order.Item::product, notBlank()),
            field("quantity", Order.Item::quantity, between(1, 100)),
            field("price", Order.Item::price, between(0.01, 10_000.0)));

    // This rule compares several fields, so it needs the complete order.
    private static final Rule<Order> COUPON = Rule.<Order>of(order -> order.total() >= 50,
            "a coupon needs a total of at least 50").when(order -> order.coupon() != null);

    public static final Rule<Order> ORDER = Rule.<Order>all(
            field("customer", Order::customer, notBlank().andThen(length(2, 40))),
            field("email", Order::email, notBlank().andThen(email())),
            field("age", Order::age, between(18, 120)),
            field("address", Order::address, Rule.of((Order.Address address) -> address != null, "is required")
                    .andThen(ADDRESS)),
            field("items", Order::items, notEmpty()),
            each("items", Order::items, ITEM),
            field("coupon", order -> order, COUPON));

    private OrderRules() {
    }
}
