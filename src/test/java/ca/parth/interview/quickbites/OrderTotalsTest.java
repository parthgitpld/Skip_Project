package ca.parth.interview.quickbites;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static ca.parth.interview.quickbites.OrderRequest.order;

import io.restassured.path.json.JsonPath;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OrderTotalsTest extends ApiTestBase {

    private static final double CENT = 0.005;

    @Test
    @DisplayName("subtotal = sum of unit price x quantity; tax and total follow")
    void calculatesSubtotalTaxAndTotal() {
        JsonPath json = createOrder(order().item("m1", 2).item("m2", 1).build())
                .then().statusCode(201)
                .extract().jsonPath();

        assertThat(json.getDouble("subtotal")).isCloseTo(29.00, within(CENT));
        assertThat(json.getDouble("tax")).isCloseTo(3.77, within(CENT));
        assertThat(json.getDouble("total")).isCloseTo(32.77, within(CENT));
    }

    @ParameterizedTest(name = "{0} x{1}: tax {2}, total {3}")
    @CsvSource({
        "m3, 1, 1.27, 11.02",
        "m1, 1, 1.63, 14.13",
    })
    @DisplayName("tax is rounded half-up to the cent")
    void roundsTaxHalfUpToCents(String menuItemId, int quantity, double tax, double total) {
        JsonPath json = createOrder(order().item(menuItemId, quantity).build())
                .then().statusCode(201)
                .extract().jsonPath();

        assertThat(json.getDouble("tax")).isCloseTo(tax, within(CENT));
        assertThat(json.getDouble("total")).isCloseTo(total, within(CENT));
    }

    @Test
    @DisplayName("line totals are consistent with the subtotal")
    void lineTotalsSumToSubtotal() {
        JsonPath json = createOrder(order().item("m1", 3).item("m3", 2).build())
                .then().statusCode(201)
                .extract().jsonPath();

        List<Map<String, Object>> items = json.getList("items");
        double lineSum = items.stream()
                .mapToDouble(line -> ((Number) line.get("lineTotal")).doubleValue())
                .sum();
        assertThat(lineSum).isCloseTo(json.getDouble("subtotal"), within(CENT));
    }
}
