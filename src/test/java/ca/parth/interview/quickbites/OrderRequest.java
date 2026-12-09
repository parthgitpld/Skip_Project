package ca.parth.interview.quickbites;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class OrderRequest {

    private Object restaurantId = "r1";
    private Object customerEmail = "parth@example.com";
    private final List<Object> items = new ArrayList<>();

    private OrderRequest() {
    }

    static OrderRequest order() {
        return new OrderRequest();
    }

    OrderRequest restaurant(Object restaurantId) {
        this.restaurantId = restaurantId;
        return this;
    }

    OrderRequest email(Object customerEmail) {
        this.customerEmail = customerEmail;
        return this;
    }

    OrderRequest item(Object menuItemId, Object quantity) {
        Map<String, Object> line = new LinkedHashMap<>();
        line.put("menuItemId", menuItemId);
        line.put("quantity", quantity);
        items.add(line);
        return this;
    }

    Map<String, Object> build() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("restaurantId", restaurantId);
        body.put("customerEmail", customerEmail);
        body.put("items", items);
        return body;
    }
}
