package com.renner.banking.app.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AuthAndTransferIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void shouldLoginWithSeededCustomerAndReturnJwt() {
        ResponseEntity<Map> response = restTemplate.postForEntity(
            "/api/auth/login",
            Map.of("username", "customer1", "password", "123456"),
            Map.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("accessToken")).isNotNull();
        assertThat(response.getBody().get("tokenType")).isEqualTo("Bearer");
    }

    @Test
    void shouldRejectTransferWhenCustomerUsesAnotherCustomerSourceAccount() {
        String token = login("customer1", "123456");
        HttpHeaders headers = authHeaders(token);

        ResponseEntity<Map> response = restTemplate.exchange(
            "/api/transfers",
            HttpMethod.POST,
            new HttpEntity<>(Map.of(
                "fromAccountId", 2,
                "toAccountId", 1,
                "amount", new BigDecimal("10.00")
            ), headers),
            Map.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("message")).isEqualTo("Cliente nao pode transferir a partir de conta de outro usuario.");
    }

    @Test
    void shouldAllowValidCustomerTransferAndExposeEvents() {
        String token = login("customer1", "123456");
        HttpHeaders headers = authHeaders(token);

        ResponseEntity<Map> transferResponse = restTemplate.exchange(
            "/api/transfers",
            HttpMethod.POST,
            new HttpEntity<>(Map.of(
                "fromAccountId", 1,
                "toAccountId", 2,
                "amount", new BigDecimal("5.00")
            ), headers),
            Map.class
        );

        assertThat(transferResponse.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<List> eventsResponse = restTemplate.exchange(
            "/api/transfers/events",
            HttpMethod.GET,
            new HttpEntity<>(headers),
            List.class
        );

        assertThat(eventsResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(eventsResponse.getBody()).isNotNull();
        assertThat(eventsResponse.getBody()).isNotEmpty();
    }

    @Test
    void shouldReturnForbiddenWhenCustomerRequestsEventsWithOtherCustomerAccountId() {
        String token = login("customer1", "123456");
        HttpHeaders headers = authHeaders(token);

        ResponseEntity<String> response = restTemplate.exchange(
            "/api/transfers/events?accountId=2",
            HttpMethod.GET,
            new HttpEntity<>(headers),
            String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void shouldReturnNotFoundWhenEventsAccountIdDoesNotExist() {
        String token = login("customer1", "123456");
        HttpHeaders headers = authHeaders(token);

        ResponseEntity<String> response = restTemplate.exchange(
            "/api/transfers/events?accountId=9999",
            HttpMethod.GET,
            new HttpEntity<>(headers),
            String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturnOkWhenAdminRequestsEventsByAnyAccountId() {
        String token = login("admin", "123456");
        HttpHeaders headers = authHeaders(token);

        ResponseEntity<List> response = restTemplate.exchange(
            "/api/transfers/events?accountId=2",
            HttpMethod.GET,
            new HttpEntity<>(headers),
            List.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
    }

    @Test
    void shouldReturnForbiddenWhenCustomerTriesToListAllAccounts() {
        String token = login("customer1", "123456");
        HttpHeaders headers = authHeaders(token);

        ResponseEntity<String> response = restTemplate.exchange(
            "/api/accounts",
            HttpMethod.GET,
            new HttpEntity<>(headers),
            String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void shouldReturnOnlyCustomerAccountsWhenCustomerRequestsMeEndpoint() {
        String token = login("customer1", "123456");
        HttpHeaders headers = authHeaders(token);

        ResponseEntity<List> response = restTemplate.exchange(
            "/api/accounts/me",
            HttpMethod.GET,
            new HttpEntity<>(headers),
            List.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody()).hasSize(1);

        Map account = (Map) response.getBody().getFirst();
        assertThat(account.get("id")).isEqualTo(1);
    }

    @Test
    void shouldReturnOkWhenAdminListsAllAccounts() {
        String token = login("admin", "123456");
        HttpHeaders headers = authHeaders(token);

        ResponseEntity<List> response = restTemplate.exchange(
            "/api/accounts",
            HttpMethod.GET,
            new HttpEntity<>(headers),
            List.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody()).isNotEmpty();
    }

    @Test
    void shouldReturnForbiddenWhenTokenIsInvalidOnProtectedEndpoint() {
        HttpHeaders headers = authHeaders("invalid.token.value");

        ResponseEntity<String> response = restTemplate.exchange(
            "/api/accounts",
            HttpMethod.GET,
            new HttpEntity<>(headers),
            String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void shouldReturnForbiddenWhenTokenIsExpiredOnProtectedEndpoint() {
        HttpHeaders headers = authHeaders(createExpiredTokenForCustomer1());

        ResponseEntity<String> response = restTemplate.exchange(
            "/api/accounts",
            HttpMethod.GET,
            new HttpEntity<>(headers),
            String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    private String login(String username, String password) {
        ResponseEntity<Map> response = restTemplate.postForEntity(
            "/api/auth/login",
            Map.of("username", username, "password", password),
            Map.class
        );
        return (String) response.getBody().get("accessToken");
    }

    private HttpHeaders authHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);
        return headers;
    }

    private String createExpiredTokenForCustomer1() {
        var key = io.jsonwebtoken.security.Keys.hmacShaKeyFor(
            "ChangeThisSecretKeyForJwtTokenAtLeast32Chars".getBytes(java.nio.charset.StandardCharsets.UTF_8)
        );
        java.time.Instant now = java.time.Instant.now();
        return io.jsonwebtoken.Jwts.builder()
            .subject("customer1")
            .claim("roles", List.of("ROLE_CUSTOMER"))
            .issuedAt(java.util.Date.from(now.minusSeconds(3600)))
            .expiration(java.util.Date.from(now.minusSeconds(60)))
            .signWith(key)
            .compact();
    }
}
