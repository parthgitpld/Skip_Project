package ca.parth.interview.quickbites;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

import io.restassured.path.json.JsonPath;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HealthAndCatalogTest extends ApiTestBase {

    @Test
    @DisplayName("health endpoint reports UP")
    void healthReportsUp() {
        String status = given().when().get("/health")
                .then().statusCode(200)
                .extract().path("status");

        assertThat(status).isEqualTo("UP");
    }

    @Test
    @DisplayName("restaurant list includes both seeded restaurants with their open flags")
    void listsRestaurants() {
        List<Map<String, Object>> restaurants = given().when().get("/restaurants")
                .then().statusCode(200)
                .extract().jsonPath().getList("$");

        List<Object> ids = restaurants.stream().map(r -> r.get("id")).toList();
        assertThat(ids).containsExactlyInAnyOrder("r1", "r2");

        Map<String, Object> closed = restaurants.stream()
                .filter(r -> "r2".equals(r.get("id")))
                .findFirst().orElseThrow();
        assertThat(closed.get("open")).isEqualTo(false);
    }

    @Test
    @DisplayName("restaurant detail returns its menu with prices")
    void restaurantDetailIncludesMenu() {
        JsonPath json = given().when().get("/restaurants/r1")
                .then().statusCode(200)
                .extract().jsonPath();

        assertThat(json.getString("name")).isEqualTo("Maple Burger Co.");
        assertThat(json.getMap("menu")).containsKeys("m1", "m2", "m3");
        assertThat(json.getDouble("menu.m1.price")).isEqualTo(12.50);
    }

    @Test
    @DisplayName("unknown restaurant returns 404 with an error body")
    void unknownRestaurantIs404() {
        assertError(given().when().get("/restaurants/does-not-exist"), 404, "not found");
    }

    @Test
    @DisplayName("unknown route returns 404")
    void unknownRouteIs404() {
        given().when().get("/no-such-endpoint").then().statusCode(404);
    }
}
