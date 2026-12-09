package ca.parth.interview;

import com.sun.net.httpserver.HttpServer;
import io.restassured.RestAssured;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

class PracticeApiTest {
    private static HttpServer server;

    @BeforeAll
    static void startPracticeApi() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/orders/123", exchange -> {
            byte[] body = """
                    {"id":"123","status":"confirmed","total":24.50}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        server.createContext("/orders/missing", exchange -> {
            byte[] body = """
                    {"error":"order not found"}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(404, body.length);
            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        server.start();
        RestAssured.baseURI = "http://localhost";
        RestAssured.port = server.getAddress().getPort();
    }

    @AfterAll
    static void stopPracticeApi() {
        if (server != null) {
            server.stop(0);
        }
        RestAssured.reset();
    }

    @Test
    void getsAnOrderAndChecksItsContract() {
        given()
                .when()
                .get("/orders/123")
                .then()
                .statusCode(200)
                .contentType("application/json")
                .body("id", equalTo("123"))
                .body("status", equalTo("confirmed"))
                .body("total", equalTo(24.5f));
    }

    @Test
    void reportsAnUnknownOrder() {
        given()
                .when()
                .get("/orders/missing")
                .then()
                .statusCode(404)
                .body("error", equalTo("order not found"));
    }
}
