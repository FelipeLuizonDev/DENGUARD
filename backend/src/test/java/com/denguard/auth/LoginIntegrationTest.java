package com.denguard.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.denguard.TestcontainersConfiguration;
import com.denguard.purposeterm.service.PurposeTermService;
import com.denguard.support.ApiTestClient;
import com.denguard.support.MutableClock;
import com.denguard.support.MutableClockConfiguration;
import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Login (RF02, T1.02) contra PostgreSQL real, com relógio controlável.
 * Cada cenário usa e-mails próprios, porque o limitador de tentativas guarda estado entre os testes.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
@ExtendWith(OutputCaptureExtension.class)
class LoginIntegrationTest {

    private static final String PASSWORD = "senha-forte-123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PurposeTermService purposeTermService;

    @Autowired
    private MutableClock clock;

    private ApiTestClient api;

    @BeforeEach
    void setUp() {
        clock.set(MutableClockConfiguration.START);
        jdbcTemplate.update("DELETE FROM users");
        api = new ApiTestClient(mockMvc, purposeTermService.currentVersion());
    }

    private static Map<String, Object> bodyWithoutRequestId(ResultActions result) throws Exception {
        String json = result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        Map<String, Object> body = new HashMap<>(JsonPath.read(json, "$"));
        body.remove("requestId");
        return body;
    }

    @Test
    void scn_rf02_1_validCredentialsIssueToken() throws Exception {
        String id = api.register("Ana Souza", "ana1@exemplo.dev", PASSWORD);

        String json = api.login(" ANA1@Exemplo.dev ", PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("Bearer"))
                .andExpect(jsonPath("$.expiresAt").value("2026-12-04T13:30:00Z"))
                .andExpect(jsonPath("$.role").value("CITIZEN"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        String token = JsonPath.read(json, "$.token");
        JWTClaimsSet claims = SignedJWT.parse(token).getJWTClaimsSet();
        assertThat(SignedJWT.parse(token).getHeader().getAlgorithm().getName()).isEqualTo("HS256");
        assertThat(claims.getSubject()).isEqualTo(id);
        assertThat(claims.getIssuer()).isEqualTo("denguard-api");
        assertThat(claims.getAudience()).containsExactly("denguard-clients");
        assertThat(claims.getStringClaim("role")).isEqualTo("CITIZEN");
        assertThat(claims.getIntegerClaim("token_version")).isZero();
        assertThat(Duration.between(claims.getIssueTime().toInstant(), claims.getExpirationTime().toInstant()))
                .isEqualTo(Duration.ofMinutes(30));

        mockMvc.perform(get("/api/test/param").param("page", "1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void scn_rf02_2_invalidCredentialsShareTheSameResponse() throws Exception {
        api.register("Ana Souza", "ana2@exemplo.dev", PASSWORD);
        api.register("Bia Lima", "bia2@exemplo.dev", PASSWORD);
        jdbcTemplate.update("UPDATE users SET active = false WHERE email = 'bia2@exemplo.dev'");

        ResultActions wrongPassword = api.login("ana2@exemplo.dev", "senha-errada-123")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value("E-mail ou senha incorretos."));
        ResultActions unknownEmail = api.login("ninguem2@exemplo.dev", PASSWORD)
                .andExpect(status().isUnauthorized());
        ResultActions inactive = api.login("bia2@exemplo.dev", PASSWORD)
                .andExpect(status().isUnauthorized());

        Map<String, Object> expected = bodyWithoutRequestId(wrongPassword);
        assertThat(bodyWithoutRequestId(unknownEmail)).isEqualTo(expected);
        assertThat(bodyWithoutRequestId(inactive)).isEqualTo(expected);
    }

    @Test
    void scn_rf02_4_fiveFailuresBlockEvenCorrectPassword() throws Exception {
        api.register("Caio Reis", "caio4@exemplo.dev", PASSWORD);
        for (int i = 0; i < 5; i++) {
            api.login("caio4@exemplo.dev", "senha-errada-123").andExpect(status().isUnauthorized());
        }

        api.login("caio4@exemplo.dev", PASSWORD)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string(HttpHeaders.RETRY_AFTER, "900"))
                .andExpect(jsonPath("$.code").value("TOO_MANY_ATTEMPTS"));

        clock.advance(Duration.ofMinutes(15));
        api.login("caio4@exemplo.dev", PASSWORD).andExpect(status().isOk());
    }

    @Test
    void scn_rf02_6_missingFieldsReturn400AndDoNotCount() throws Exception {
        api.register("Davi Melo", "davi6@exemplo.dev", PASSWORD);

        api.postJson("/api/auth/login", "{\"email\":\"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fields.email").value("é obrigatório"))
                .andExpect(jsonPath("$.fields.password").value("é obrigatório"));
        for (int i = 0; i < 6; i++) {
            api.postJson("/api/auth/login", "{\"email\":\"davi6@exemplo.dev\"}").andExpect(status().isBadRequest());
        }

        api.login("davi6@exemplo.dev", PASSWORD).andExpect(status().isOk());
    }

    @Test
    void scn_rf02_7_passwordOver72BytesIsInvalidCredentials() throws Exception {
        api.register("Eva Dias", "eva7@exemplo.dev", PASSWORD);

        api.login("eva7@exemplo.dev", "á".repeat(72))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void scn_rf02_8_logsContainNoPasswordTokenOrEmail(CapturedOutput output) throws Exception {
        api.register("Fabi Nunes", "fabi.privada8@exemplo.dev", "senha-secreta-987");

        String token = api.token("fabi.privada8@exemplo.dev", "senha-secreta-987");
        for (int i = 0; i < 5; i++) {
            api.login("fabi.privada8@exemplo.dev", "errada-secreta-654").andExpect(status().isUnauthorized());
        }
        api.login("fabi.privada8@exemplo.dev", "senha-secreta-987").andExpect(status().isTooManyRequests());

        assertThat(output.getAll())
                .contains("INVALID_CREDENTIALS", "TOO_MANY_ATTEMPTS")
                .doesNotContain("fabi.privada8@exemplo.dev", "senha-secreta-987", "errada-secreta-654", token);
    }
}
