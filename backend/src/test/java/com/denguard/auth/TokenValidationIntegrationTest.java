package com.denguard.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.denguard.TestcontainersConfiguration;
import com.denguard.config.DenguardProperties;
import com.denguard.purposeterm.service.PurposeTermService;
import com.denguard.support.ApiTestClient;
import com.denguard.support.MutableClock;
import com.denguard.support.MutableClockConfiguration;
import com.denguard.support.TestTokens;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Validação do JWT em rota protegida (RNF03, ADR 0004, T1.02).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class TokenValidationIntegrationTest {

    private static final String PASSWORD = "senha-forte-123";
    private static final String OTHER_SECRET = "outro-segredo-com-mais-de-32-caracteres-yyyyyy";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PurposeTermService purposeTermService;

    @Autowired
    private DenguardProperties properties;

    @Autowired
    private MutableClock clock;

    private ApiTestClient api;
    private String userId;

    @BeforeEach
    void setUp() throws Exception {
        clock.set(MutableClockConfiguration.START);
        jdbcTemplate.update("DELETE FROM users");
        api = new ApiTestClient(mockMvc, purposeTermService.currentVersion());
        userId = api.register("Ana Souza", "ana@exemplo.dev", PASSWORD);
    }

    private ResultActions callProtected(String authorization) throws Exception {
        var request = get("/api/test/param").param("page", "1");
        if (authorization != null) {
            request.header(HttpHeaders.AUTHORIZATION, authorization);
        }
        return mockMvc.perform(request);
    }

    private void expectRejected(String token) throws Exception {
        callProtected("Bearer " + token)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    private String signed(com.nimbusds.jwt.JWTClaimsSet.Builder claims) {
        return TestTokens.sign(claims.build(), properties.jwt().secret());
    }

    @Test
    void validTokenBuiltFromSameRulesIsAccepted() throws Exception {
        String token = signed(TestTokens.validClaims(userId, "CITIZEN", 0, clock.instant()));

        callProtected("Bearer " + token).andExpect(status().isOk());
    }

    @Test
    void scn_rnf03_1_forgedSignaturesAreRejected() throws Exception {
        var claims = TestTokens.validClaims(userId, "CITIZEN", 0, clock.instant()).build();

        expectRejected(TestTokens.tamperSignature(api.token("ana@exemplo.dev", PASSWORD)));
        expectRejected(TestTokens.sign(claims, OTHER_SECRET));
        expectRejected(TestTokens.unsigned(claims));
    }

    @Test
    void scn_rnf03_2_expiredTokenIsRejected() throws Exception {
        String token = api.token("ana@exemplo.dev", PASSWORD);

        clock.advance(Duration.ofMinutes(30).minusSeconds(1));
        callProtected("Bearer " + token).andExpect(status().isOk());

        clock.advance(Duration.ofSeconds(2));
        expectRejected(token);
    }

    @Test
    void scn_rnf03_3_wrongAudienceIssuerOrMissingExpirationIsRejected() throws Exception {
        expectRejected(signed(TestTokens.validClaims(userId, "CITIZEN", 0, clock.instant())
                .audience(List.of("outro-cliente"))));
        expectRejected(signed(TestTokens.validClaims(userId, "CITIZEN", 0, clock.instant())
                .issuer("outro-emissor")));
        expectRejected(signed(TestTokens.validClaims(userId, "CITIZEN", 0, clock.instant())
                .expirationTime(null)));
    }

    @Test
    void scn_rnf03_4_missingOrMalformedAuthorizationIsRejected() throws Exception {
        callProtected(null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        expectRejected("nao.e.jwt");
        callProtected("Bearer ")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void scn_rnf03_6_tokenOfDeactivatedOrUnknownUserIsRejected() throws Exception {
        String token = api.token("ana@exemplo.dev", PASSWORD);
        expectRejected(signed(TestTokens.validClaims(UUID.randomUUID().toString(), "CITIZEN", 0, clock.instant())));
        expectRejected(signed(TestTokens.validClaims("nao-e-uuid", "CITIZEN", 0, clock.instant())));
        expectRejected(signed(TestTokens.validClaims(userId, "CITIZEN", 1, clock.instant())));

        jdbcTemplate.update("UPDATE users SET active = false");

        expectRejected(token);
    }

    @Test
    void scn_rnf03_7_roleComesFromDatabaseNotFromClaim() throws Exception {
        String forgedAdmin = signed(TestTokens.validClaims(userId, "ADMIN", 0, clock.instant()));

        mockMvc.perform(get("/api/test/admin-only").header(HttpHeaders.AUTHORIZATION, "Bearer " + forgedAdmin))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }
}
