package com.dominio.controller.admin;

import com.dominio.commons.OrderUtils;
import com.dominio.config.IntegrationTestConfig;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

class AdminOrderIT extends IntegrationTestConfig {

    @Test
    void orders_includeStoreOrderUrl() {
        var order = saveOrder(OrderUtils.newPendingOrder(1));
        var token = given().contentType(ContentType.JSON)
                .header("CF-Connecting-IP", "10.7.0.1")
                .body("{\"username\":\"admin\",\"password\":\"admin\"}")
                .post("/api/admin/login")
                .then().statusCode(200).extract().<String>path("token");

        given().header("Authorization", "Bearer " + token)
                .get("/api/admin/orders")
                .then().statusCode(200)
                .body("content[0].orderUrl", equalTo("http://localhost:4200/pedido/" + order.getId()));
    }
}
