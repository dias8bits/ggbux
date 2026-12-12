package com.dominio.controller.admin;

import com.dominio.config.IntegrationTestConfig;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

class AdminPasswordIT extends IntegrationTestConfig {

    private static final String NEW_PASSWORD = "uma-senha-nova-forte-123";

    @Test
    void changePassword_requiresToken() {
        change(null, "admin", NEW_PASSWORD, "10.8.0.1").then().statusCode(401);
    }

    @Test
    void changePassword_updatesHashAndRevokesOtherSessions() {
        var otherSession = token("10.8.0.2", "admin");
        var currentSession = token("10.8.0.2", "admin");

        var newToken = change(currentSession, "admin", NEW_PASSWORD, "10.8.0.2").then()
                .statusCode(200)
                .body("token", notNullValue())
                .extract().<String>path("token");

        settings(otherSession).then().statusCode(401);
        settings(currentSession).then().statusCode(401);
        settings(newToken).then().statusCode(200);

        login("10.8.0.3", "admin").then().statusCode(401);
        login("10.8.0.4", NEW_PASSWORD).then().statusCode(200);
        assertThat(adminAccountRepository.get().getPasswordHash()).doesNotContain(NEW_PASSWORD);
    }

    @Test
    void wrongCurrentPassword_isRejectedAndCountsAsFailedLogin() {
        var token = token("10.8.0.5", "admin");

        for (int i = 0; i < 5; i++) {
            change(token, "errada", NEW_PASSWORD, "10.8.0.5").then()
                    .statusCode(400)
                    .body("code", equalTo("INVALID_CURRENT_PASSWORD"));
        }

        change(token, "admin", NEW_PASSWORD, "10.8.0.5").then().statusCode(429);
        login("10.8.0.5", "admin").then().statusCode(429);
    }

    @Test
    void weakOrRepeatedPassword_isRejected() {
        var token = token("10.8.0.6", "admin");

        change(token, "admin", "curta", "10.8.0.6").then().statusCode(400).body("code", equalTo("VALIDATION_ERROR"));
        change(token, "admin", "x".repeat(65), "10.8.0.6").then().statusCode(400);
        change(token, "admin", "é".repeat(40), "10.8.0.6").then().statusCode(422);

        settings(token).then().statusCode(200);
    }

    private String token(String ip, String password) {
        return login(ip, password).then().statusCode(200).extract().path("token");
    }

    private Response login(String ip, String password) {
        return given().contentType(ContentType.JSON)
                .header("CF-Connecting-IP", ip)
                .body("{\"username\":\"admin\",\"password\":\"" + password + "\"}")
                .post("/api/admin/login");
    }

    private Response settings(String token) {
        return given().header("Authorization", "Bearer " + token).get("/api/admin/settings");
    }

    private Response change(String token, String current, String next, String ip) {
        var request = given().contentType(ContentType.JSON)
                .header("CF-Connecting-IP", ip)
                .body("{\"currentPassword\":\"" + current + "\",\"newPassword\":\"" + next + "\"}");
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return request.put("/api/admin/password");
    }
}
