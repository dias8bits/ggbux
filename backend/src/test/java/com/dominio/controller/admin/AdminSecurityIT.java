package com.dominio.controller.admin;

import com.dominio.config.IntegrationTestConfig;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

class AdminSecurityIT extends IntegrationTestConfig {

    @Test
    void adminRoutes_requireToken() {
        given().get("/api/admin/settings").then().statusCode(401);
        given().header("Authorization", "Bearer invalid").get("/api/admin/summary").then().statusCode(401);
    }

    @Test
    void login_returnsTokenThatGrantsAccess() {
        var token = login("10.9.0.1", "admin").then().statusCode(200)
                .body("token", notNullValue())
                .extract().path("token");

        given().header("Authorization", "Bearer " + token)
                .get("/api/admin/settings")
                .then().statusCode(200)
                .body("open", equalTo(true));
    }

    @Test
    void login_blocksAfterRepeatedFailures() {
        for (int i = 0; i < 5; i++) {
            login("10.9.0.2", "wrong").then().statusCode(401);
        }

        login("10.9.0.2", "admin").then()
                .statusCode(429)
                .header("Retry-After", notNullValue())
                .body("code", equalTo("TOO_MANY_REQUESTS"));
    }

    private io.restassured.response.Response login(String ip, String password) {
        return given().contentType(ContentType.JSON)
                .header("CF-Connecting-IP", ip)
                .body("{\"username\":\"admin\",\"password\":\"" + password + "\"}")
                .post("/api/admin/login");
    }
}
