package ca.parth.interview.quickbites;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static ca.parth.interview.quickbites.OrderRequest.order;

import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class OrderCreationTest extends ApiTestBase {

    @Test
    @DisplayName("valid order is created as PLACED with one line per menu item")
    void createsPlacedOrder() {
        Response response = createOrder(order().item("m1", 2).item("m2", 1).build());

        response.then().statusCode(201);
        assertThat(response.jsonPath().getString("id")).isNotBlank();
        assertThat(response.jsonPath().getString("status")).isEqualTo("PLACED");
        assertThat(response.jsonPath().getString("customerEmail")).isEqualTo("parth@example.com");
        assertThat(response.jsonPath().getList("items")).hasSize(2);
        assertThat(response.jsonPath().getString("createdAt")).isNotBlank();
    }

    @Test
    @DisplayName("created order can be fetched by id and matches the POST response")
    void createdOrderIsRetrievable() {
        Response created = createOrder(order().item("m3", 1).build());
        created.then().statusCode(201);
        String id = created.jsonPath().getString("id");

        JsonPath fetched = given().when().get("/orders/" + id)
                .then().statusCode(200)
                .extract().jsonPath();

        assertThat(fetched.getString("id")).isEqualTo(id);
        assertThat(fetched.getString("status")).isEqualTo(created.jsonPath().getString("status"));
        assertThat(fetched.getDouble("total")).isCloseTo(created.jsonPath().getDouble("total"), within(0.005));
    }

    @ParameterizedTest(name = "rejects email \"{0}\"")
    @ValueSource(strings = {"", "no-at-sign", "missing-domain@", "two@@example.com", "a@b"})
    void rejectsMalformedEmail(String email) {
        assertError(createOrder(order().email(email).item("m1", 1).build()), 400, "customerEmail");
    }

    @Test
    @DisplayName("missing (null) email is rejected")
    void rejectsNullEmail() {
        assertError(createOrder(order().email(null).item("m1", 1).build()), 400, "customerEmail");
    }

    @Test
    @DisplayName("order with no items is rejected")
    void rejectsEmptyItems() {
        assertError(createOrder(order().build()), 400, "items");
    }

    @ParameterizedTest(name = "quantity {0} is accepted (boundary)")
    @ValueSource(ints = {1, 20})
    void acceptsQuantityBoundaries(int quantity) {
        createOrder(order().item("m1", quantity).build()).then().statusCode(201);
    }

    @ParameterizedTest(name = "quantity {0} is rejected")
    @ValueSource(ints = {0, -1, 21})
    void rejectsQuantityOutsideRange(int quantity) {
        assertError(createOrder(order().item("m1", quantity).build()), 400, "quantity");
    }

    @Test
    @DisplayName("quantity sent as a string is rejected (no silent coercion)")
    void rejectsStringQuantity() {
        assertError(createOrder(order().item("m1", "2").build()), 400, "quantity");
    }

    @Test
    @DisplayName("quantity sent as a boolean is rejected even though Python treats bool as int")
    void rejectsBooleanQuantity() {
        assertError(createOrder(order().item("m1", true).build()), 400, "quantity");
    }

    @Test
    @DisplayName("same menu item listed twice is rejected")
    void rejectsDuplicateMenuItems() {
        assertError(createOrder(order().item("m1", 1).item("m1", 2).build()), 400, "duplicate");
    }

    @Test
    @DisplayName("missing restaurantId is rejected")
    void rejectsMissingRestaurant() {
        assertError(createOrder(order().restaurant(null).item("m1", 1).build()), 400, "restaurantId");
    }

    @Test
    @DisplayName("unknown restaurant returns 404")
    void rejectsUnknownRestaurant() {
        assertError(createOrder(order().restaurant("nope").item("m1", 1).build()), 404, "Restaurant");
    }

    @Test
    @DisplayName("closed restaurant returns 409 conflict")
    void rejectsClosedRestaurant() {
        assertError(createOrder(order().restaurant("r2").item("m4", 1).build()), 409, "closed");
    }

    @Test
    @DisplayName("menu item from a different restaurant returns 422")
    void rejectsItemNotOnMenu() {
        assertError(createOrder(order().restaurant("r1").item("m4", 1).build()), 422, "menu");
    }

    @Test
    @DisplayName("malformed JSON body returns 400")
    void rejectsMalformedJson() {
        Response response = given().spec(jsonSpec).body("{not valid json").when().post("/orders");
        assertError(response, 400, "JSON");
    }
}
