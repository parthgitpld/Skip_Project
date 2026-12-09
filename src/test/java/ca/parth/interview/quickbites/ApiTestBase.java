package ca.parth.interview.quickbites;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

public abstract class ApiTestBase {

    protected static final String BASE_URL = System.getProperty("baseUrl", "http://127.0.0.1:8080");
    protected static RequestSpecification jsonSpec;

    @BeforeAll
    static void configureClient() {
        RestAssured.baseURI = BASE_URL;
        jsonSpec = new RequestSpecBuilder()
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .build();
    }

    @BeforeEach
    void resetServerState() {
        given().when().post("/test/reset").then().statusCode(204);
    }

    protected static Response createOrder(Map<String, Object> body) {
        return given().spec(jsonSpec).body(body).when().post("/orders");
    }

    protected static String createPlacedOrderId() {
        Response response = createOrder(OrderRequest.order().item("m1", 1).build());
        response.then().statusCode(201);
        return response.jsonPath().getString("id");
    }

    protected static Response changeStatus(String orderId, String status) {
        return given().spec(jsonSpec)
                .body(Map.of("status", status))
                .when().post("/orders/" + orderId + "/status");
    }

    protected static void advanceTo(String orderId, String... statuses) {
        for (String status : statuses) {
            changeStatus(orderId, status).then().statusCode(200);
        }
    }

    protected static void assertError(Response response, int expectedStatus, String messageFragment) {
        response.then().statusCode(expectedStatus);
        assertThat(response.jsonPath().getString("error"))
                .as("error message for HTTP %d", expectedStatus)
                .containsIgnoringCase(messageFragment);
    }
}
