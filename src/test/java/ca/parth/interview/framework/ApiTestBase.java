package ca.parth.interview.framework;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

public abstract class ApiTestBase {

    protected static final String BASE_URL =
            System.getProperty("baseUrl", "http://127.0.0.1:8080");
    protected static final String AUTH_TOKEN = System.getProperty("authToken", "");
    protected static final String RESET_PATH = System.getProperty("resetPath", "");
    protected static RequestSpecification jsonSpec;

    @BeforeAll
    static void configureClient() {
        RestAssured.baseURI = BASE_URL;

        RequestSpecBuilder builder = new RequestSpecBuilder()
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON);
        if (!AUTH_TOKEN.isBlank()) {
            builder.addHeader("Authorization", "Bearer " + AUTH_TOKEN);
        }
        jsonSpec = builder.build();
    }

    @AfterAll
    static void resetClient() {
        RestAssured.reset();
    }

    @BeforeEach
    protected void resetServerState() {
        if (!RESET_PATH.isBlank()) {
            post(RESET_PATH, null).then().statusCode(204);
        }
    }

    protected static Response get(String path) {
        return given().spec(jsonSpec).when().get(path);
    }

    protected static Response post(String path, Object body) {
        return given().spec(jsonSpec).body(body).when().post(path);
    }

    protected static Response put(String path, Object body) {
        return given().spec(jsonSpec).body(body).when().put(path);
    }

    protected static Response patch(String path, Object body) {
        return given().spec(jsonSpec).body(body).when().patch(path);
    }

    protected static Response delete(String path) {
        return given().spec(jsonSpec).when().delete(path);
    }

    protected static void assertStatus(Response response, int expectedStatus) {
        response.then().statusCode(expectedStatus);
    }

    protected static void assertJsonValue(
            Response response,
            String jsonPath,
            Object expectedValue) {
        assertThat((Object) response.jsonPath().get(jsonPath))
                .as("JSON value at %s", jsonPath)
                .isEqualTo(expectedValue);
    }

    protected static void assertError(
            Response response,
            int expectedStatus,
            String errorJsonPath,
            String messageFragment) {
        assertStatus(response, expectedStatus);
        assertThat(response.jsonPath().getString(errorJsonPath))
                .as("error message for HTTP %d", expectedStatus)
                .containsIgnoringCase(messageFragment);
    }

    protected static String extractString(Response response, String jsonPath) {
        return response.jsonPath().getString(jsonPath);
    }

    protected static double extractDouble(Response response, String jsonPath) {
        return response.jsonPath().getDouble(jsonPath);
    }
}
