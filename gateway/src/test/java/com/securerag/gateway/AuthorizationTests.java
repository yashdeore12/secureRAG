package com.securerag.gateway;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end authentication, authorization, and HTTP error handling integration tests.
 *
 * Why 'dev' + 'test' profiles?
 * - 'dev' activates DevUserSeeder so the six synthetic personas (alice, bob, carol, dave, erin, mallory) exist.
 * - 'test' supplies synthetic app.jwt.secret and app.dev-seed.default-password values (never real secrets).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"dev", "test"})
class AuthorizationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.dev-seed.default-password}")
    private String seedPassword;

    @Test
    void noTokenReturns401() throws Exception {
        // Every protected endpoint must reject unauthenticated requests with 401 Unauthorized.
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userCallingAdminEndpointGets403() throws Exception {
        // alice has role USER and belongs to group 'hr'.
        String aliceToken = loginAndGetAccessToken("alice", seedPassword);

        // Any logged-in user can read their own profile.
        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.groups").value(org.hamcrest.Matchers.hasItem("hr")));

        // A valid USER token calling an ADMIN-only endpoint must receive 403 Forbidden (not 401).
        mockMvc.perform(get("/api/v1/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminGets200() throws Exception {
        // dave has role ADMIN.
        String daveToken = loginAndGetAccessToken("dave", seedPassword);

        MvcResult result = mockMvc.perform(get("/api/v1/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + daveToken))
                .andExpect(status().isOk())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        List<String> usernames = JsonPath.read(body, "$[*].username");
        assertThat(usernames).contains("alice", "bob", "carol", "dave", "erin", "mallory");

        // Never leak password hashes from any endpoint, even to admins.
        assertThat(body).doesNotContain("passwordHash");
        assertThat(body).doesNotContain("password_hash");
    }

    @Test
    void adminUnknownEndpointReturns404() throws Exception {
        String daveToken = loginAndGetAccessToken("dave", seedPassword);

        mockMvc.perform(get("/api/v1/admin/nothing")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + daveToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void adminWrongHttpMethodReturns405() throws Exception {
        String daveToken = loginAndGetAccessToken("dave", seedPassword);

        mockMvc.perform(post("/api/v1/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + daveToken))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.error").value("Method Not Allowed"));
    }

    @Test
    void wrongPasswordReturns401WithSameGenericErrorAsUnknownUser() throws Exception {
        // Wrong password for an existing account must return 401.
        MvcResult wrongPasswordResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("alice", "definitely-wrong-password")))
                .andExpect(status().isUnauthorized())
                .andReturn();

        // Unknown username must also return 401 with the EXACT same response body
        // so attackers cannot enumerate which usernames exist.
        MvcResult unknownUserResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("unknown_user_xyz", "definitely-wrong-password")))
                .andExpect(status().isUnauthorized())
                .andReturn();

        assertThat(wrongPasswordResult.getResponse().getContentAsString())
                .isEqualTo(unknownUserResult.getResponse().getContentAsString())
                .contains("Invalid username or password");

        // Blank fields must be rejected by @NotBlank Bean Validation with 400 Bad Request.
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("   ", "")))
                .andExpect(status().isBadRequest());

        // Oversized password (> 72 chars) must be rejected by @Size with 400 Bad Request.
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("alice", "a".repeat(73))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void tamperedTokenReturns401() throws Exception {
        UUID aliceId = jdbcTemplate.queryForObject(
                "SELECT id FROM app_user WHERE username = ?", UUID.class, "alice");
        UUID daveId = jdbcTemplate.queryForObject(
                "SELECT id FROM app_user WHERE username = ?", UUID.class, "dave");
        assertThat(aliceId).isNotNull();
        assertThat(daveId).isNotNull();

        String aliceToken = loginAndGetAccessToken("alice", seedPassword);
        String[] parts = aliceToken.split("\\.");
        assertThat(parts).hasSize(3);

        // Case 1: Attacker modifies the payload subject from alice -> dave while keeping original signature.
        String originalPayloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        String escalatedPayloadJson = originalPayloadJson.replace(aliceId.toString(), daveId.toString());
        assertThat(escalatedPayloadJson).isNotEqualTo(originalPayloadJson);
        String escalatedPayloadB64 = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(escalatedPayloadJson.getBytes(StandardCharsets.UTF_8));
        String payloadTamperedToken = parts[0] + "." + escalatedPayloadB64 + "." + parts[2];

        mockMvc.perform(get("/api/v1/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + payloadTamperedToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + payloadTamperedToken))
                .andExpect(status().isUnauthorized());

        // Case 2: Attacker flips the first character of the signature.
        // Note: flipping the LAST char of a 43-char Base64URL HS256 signature can be flaky because
        // 32 bytes = 256 bits while 43 Base64URL chars carry 258 bits — the bottom 2 bits are ignored padding.
        char firstChar = parts[2].charAt(0);
        char flippedChar = (firstChar == 'A') ? 'B' : 'A';
        String sigTamperedToken = parts[0] + "." + parts[1] + "."
                + flippedChar + parts[2].substring(1);

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + sigTamperedToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenReturns401() throws Exception {
        UUID aliceId = jdbcTemplate.queryForObject(
                "SELECT id FROM app_user WHERE username = ?", UUID.class, "alice");
        assertThat(aliceId).isNotNull();

        // Mint a validly signed HS256 token whose expiry is 5 minutes in the past.
        // We use -300s (well beyond Spring Security's default 60s clock skew allowance).
        SecretKey secretKey = new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtEncoder encoder = NimbusJwtEncoder.withSecretKey(secretKey)
                .algorithm(MacAlgorithm.HS256)
                .build();

        Instant now = Instant.now();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(aliceId.toString())
                .issuedAt(now.minusSeconds(600))
                .expiresAt(now.minusSeconds(300))
                .build();
        String expiredToken = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void jwtContainsOnlyUserId() throws Exception {
        UUID aliceId = jdbcTemplate.queryForObject(
                "SELECT id FROM app_user WHERE username = ?", UUID.class, "alice");
        String aliceToken = loginAndGetAccessToken("alice", seedPassword);

        String[] parts = aliceToken.split("\\.");
        assertThat(parts).hasSize(3);
        String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        Map<String, Object> claims = JsonPath.read(payloadJson, "$");

        // Identity claim: only user ID (sub), plus standard JWT timestamps (iat, exp).
        assertThat(claims.get("sub")).isEqualTo(aliceId.toString());
        assertThat(claims.keySet()).containsExactlyInAnyOrder("sub", "iat", "exp");

        // Role, groups, and other mutable/sensitive attributes stay in PostgreSQL, not in the token.
        assertThat(claims).doesNotContainKeys("role", "groups", "username", "clearance", "password", "passwordHash");
    }

    @Test
    void groupsAreLoadedFromDatabaseOnEachRequest() throws Exception {
        String aliceToken = loginAndGetAccessToken("alice", seedPassword);

        // Before the change, alice only belongs to 'hr'.
        MvcResult beforeResult = mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andReturn();
        List<String> groupsBefore = JsonPath.read(beforeResult.getResponse().getContentAsString(), "$.groups");
        assertThat(groupsBefore).containsExactly("hr");

        String tempGroupName = "temp_project_alpha";
        UUID tempGroupId = UUID.randomUUID();
        UUID aliceId = jdbcTemplate.queryForObject(
                "SELECT id FROM app_user WHERE username = ?", UUID.class, "alice");

        try {
            // Grant alice membership in a new group directly in PostgreSQL without re-issuing her JWT.
            jdbcTemplate.update("INSERT INTO app_group (id, name) VALUES (?, ?)", tempGroupId, tempGroupName);
            jdbcTemplate.update("INSERT INTO user_group (user_id, group_id) VALUES (?, ?)", aliceId, tempGroupId);

            // Reusing the SAME JWT must immediately reflect the updated group list on the very next request.
            MvcResult afterResult = mockMvc.perform(get("/api/v1/users/me")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken))
                    .andExpect(status().isOk())
                    .andReturn();
            List<String> groupsAfter = JsonPath.read(afterResult.getResponse().getContentAsString(), "$.groups");
            assertThat(groupsAfter).contains("hr", tempGroupName);
        } finally {
            // Clean up temporary group (ON DELETE CASCADE removes the user_group row too).
            jdbcTemplate.update("DELETE FROM app_group WHERE name = ?", tempGroupName);
        }
    }

    private String loginAndGetAccessToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(username, password)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }

    private String loginJson(String username, String password) {
        return "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
    }
}

