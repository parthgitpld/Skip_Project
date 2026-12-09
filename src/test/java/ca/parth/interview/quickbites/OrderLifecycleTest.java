package ca.parth.interview.quickbites;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class OrderLifecycleTest extends ApiTestBase {

    @Test
    @DisplayName("order walks the full happy path to DELIVERED")
    void happyPathToDelivered() {
        String id = createPlacedOrderId();

        for (String next : List.of("ACCEPTED", "PREPARING", "OUT_FOR_DELIVERY", "DELIVERED")) {
            changeStatus(id, next).then().statusCode(200);
        }

        String status = given().when().get("/orders/" + id).then().statusCode(200)
                .extract().path("status");
        assertThat(status).isEqualTo("DELIVERED");
    }

    @ParameterizedTest(name = "cannot jump from PLACED to {0}")
    @ValueSource(strings = {"PREPARING", "OUT_FOR_DELIVERY", "DELIVERED"})
    void cannotSkipStates(String target) {
        String id = createPlacedOrderId();

        assertError(changeStatus(id, target), 409, "Cannot move");
    }

    @Test
    @DisplayName("order can be cancelled while it is only PLACED")
    void cancelAllowedWhenPlaced() {
        String id = createPlacedOrderId();

        changeStatus(id, "CANCELLED").then().statusCode(200);
    }

    @Test
    @DisplayName("order can still be cancelled after it is ACCEPTED")
    void cancelAllowedWhenAccepted() {
        String id = createPlacedOrderId();
        advanceTo(id, "ACCEPTED");

        changeStatus(id, "CANCELLED").then().statusCode(200);
    }

    @Test
    @DisplayName("cancellation is rejected once the kitchen is PREPARING")
    void cancelRejectedWhenPreparing() {
        String id = createPlacedOrderId();
        advanceTo(id, "ACCEPTED", "PREPARING");

        assertError(changeStatus(id, "CANCELLED"), 409, "Cannot move");
    }

    @Test
    @DisplayName("delivered order is terminal and cannot be cancelled")
    void deliveredIsTerminal() {
        String id = createPlacedOrderId();
        advanceTo(id, "ACCEPTED", "PREPARING", "OUT_FOR_DELIVERY", "DELIVERED");

        assertError(changeStatus(id, "CANCELLED"), 409, "Cannot move");
    }

    @Test
    @DisplayName("unknown status value returns 400")
    void unknownStatusIs400() {
        String id = createPlacedOrderId();

        assertError(changeStatus(id, "TELEPORTED"), 400, "status");
    }

    @Test
    @DisplayName("status change on a missing order returns 404")
    void statusChangeOnMissingOrderIs404() {
        assertError(changeStatus("00000000-0000-0000-0000-000000000000", "ACCEPTED"), 404, "not found");
    }

    @Test
    @DisplayName("fetching a missing order returns 404")
    void getMissingOrderIs404() {
        given().when().get("/orders/missing-id").then().statusCode(404);
    }
}
