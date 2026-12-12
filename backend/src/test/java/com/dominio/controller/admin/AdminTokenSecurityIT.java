package com.dominio.controller.admin;

import com.dominio.config.IntegrationTestConfig;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

import static io.restassured.RestAssured.given;

class AdminTokenSecurityIT extends IntegrationTestConfig {

    private static final String TEST_SECRET = "test-only-jwt-secret-0123456789abcdef";

    @Test
    void expiredToken_isRejected() {
        var token = sign(TEST_SECRET, Instant.now().minusSeconds(7200), Instant.now().minusSeconds(3600));

        given().header("Authorization", "Bearer " + token).get("/api/admin/settings").then().statusCode(401);
    }

    @Test
    void tokenSignedWithAnotherSecret_isRejected() {
        var token = sign("another-secret-that-is-long-enough-0123", Instant.now(), Instant.now().plusSeconds(3600));

        given().header("Authorization", "Bearer " + token).get("/api/admin/settings").then().statusCode(401);
    }

    @Test
    void tamperedToken_isRejected() {
        var parts = validToken().split("\\.");
        var forgedClaims = Base64.getUrlEncoder().withoutPadding().encodeToString(
                "{\"sub\":\"attacker\",\"exp\":4102444800}".getBytes(StandardCharsets.UTF_8));
        var tampered = parts[0] + "." + forgedClaims + "." + parts[2];

        given().header("Authorization", "Bearer " + tampered).get("/api/admin/settings").then().statusCode(401);
    }

    @Test
    void unsignedToken_isRejected() {
        var encoder = Base64.getUrlEncoder().withoutPadding();
        var header = encoder.encodeToString("{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8));
        var claims = encoder.encodeToString("{\"sub\":\"admin\",\"exp\":4102444800}".getBytes(StandardCharsets.UTF_8));

        given().header("Authorization", "Bearer " + header + "." + claims + ".").get("/api/admin/settings")
                .then().statusCode(401);
    }

    @Test
    void validToken_isAccepted() {
        given().header("Authorization", "Bearer " + validToken()).get("/api/admin/settings").then().statusCode(200);
    }

    private String validToken() {
        return given().contentType(ContentType.JSON)
                .header("CF-Connecting-IP", "10.9.1.1")
                .body("{\"username\":\"admin\",\"password\":\"admin\"}")
                .post("/api/admin/login")
                .then().statusCode(200)
                .extract().path("token");
    }

    private String sign(String secret, Instant issuedAt, Instant expiresAt) {
        var key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        var claims = JwtClaimsSet.builder().issuer("shop").subject("admin").issuedAt(issuedAt).expiresAt(expiresAt).build();
        return new NimbusJwtEncoder(new ImmutableSecret<>(key))
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
