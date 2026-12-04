package com.denguard.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.denguard.TestcontainersConfiguration;
import com.denguard.purposeterm.service.PurposeTermService;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Cadastro de cidadão (RF01, T1.01) contra PostgreSQL real, com relógio fixo.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class RegistrationIntegrationTest {

    private static final Instant NOW = Instant.parse("2026-12-04T13:00:00Z");
    private static final String PASSWORD = "senha-forte-123";

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedClockConfig {

        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private PurposeTermService purposeTermService;

    private String term;

    @BeforeEach
    void cleanUsers() {
        jdbcTemplate.update("DELETE FROM users");
        term = purposeTermService.currentVersion();
    }

    private String body(String name, String email, String password, Object accepted, String termVersion,
            String extra) {
        StringBuilder json = new StringBuilder("{");
        json.append("\"name\":").append(quote(name));
        json.append(",\"email\":").append(quote(email));
        json.append(",\"password\":").append(quote(password));
        json.append(",\"purposeTermAccepted\":").append(accepted);
        json.append(",\"termVersion\":").append(quote(termVersion));
        if (extra != null) {
            json.append(',').append(extra);
        }
        return json.append('}').toString();
    }

    private static String quote(String value) {
        return value == null ? "null" : '"' + value + '"';
    }

    private String validBody(String email) {
        return body("Ana Souza", email, PASSWORD, true, term, null);
    }

    private ResultActions register(String json) throws Exception {
        return mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.getBytes(StandardCharsets.UTF_8)));
    }

    private int countUsers() {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM users", Integer.class);
    }

    @Test
    void scn_rf01_1_validDataCreatesCitizen() throws Exception {
        register(validBody("ana@exemplo.dev"))
                .andExpect(status().isCreated())
                .andExpect(header().doesNotExist(HttpHeaders.LOCATION))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.name").value("Ana Souza"))
                .andExpect(jsonPath("$.email").value("ana@exemplo.dev"))
                .andExpect(jsonPath("$.role").value("CITIZEN"))
                .andExpect(jsonPath("$.createdAt").value("2026-12-04T13:00:00Z"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        assertThat(countUsers()).isEqualTo(1);
    }

    @Test
    void scn_rf01_2_duplicateEmailReturns409() throws Exception {
        register(validBody("ana@exemplo.dev")).andExpect(status().isCreated());

        register(validBody(" ANA@Exemplo.dev "))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_REGISTERED"))
                .andExpect(jsonPath("$.message").value("Este e-mail já está cadastrado."));

        assertThat(countUsers()).isEqualTo(1);
    }

    @Test
    void scn_rf01_3_roleAndActiveFromBodyAreIgnored() throws Exception {
        register(body("Ana Souza", "ana@exemplo.dev", PASSWORD, true, term, "\"role\":\"AGENT\",\"active\":false"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CITIZEN"));

        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT role, active, token_version FROM users");
        assertThat(row).containsEntry("role", "CITIZEN").containsEntry("active", true)
                .containsEntry("token_version", 0);
    }

    @Test
    void scn_rf01_4_everyInvalidFieldIsReportedTogether() throws Exception {
        register(body("  ", "nao-e-email", "curta", true, term, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fields.name").value("é obrigatório"))
                .andExpect(jsonPath("$.fields.email").value("deve ser um e-mail válido"))
                .andExpect(jsonPath("$.fields.password")
                        .value("deve ter entre 8 e 72 caracteres (menos se usar acentos)"));

        assertThat(countUsers()).isZero();
    }

    @Test
    void scn_rf01_4_malformedJsonIsRejected() throws Exception {
        register("{\"name\": ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void scn_rf01_5_passwordIsStoredAsBcryptHash() throws Exception {
        register(validBody("ana@exemplo.dev")).andExpect(status().isCreated());

        String hash = jdbcTemplate.queryForObject("SELECT password_hash FROM users", String.class);
        assertThat(hash).startsWith("$2").isNotEqualTo(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, hash)).isTrue();
    }

    @Test
    void scn_rf01_6_purposeTermMustBeAccepted() throws Exception {
        register(body("Ana Souza", "ana@exemplo.dev", PASSWORD, false, term, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.purposeTermAccepted")
                        .value("é preciso aceitar o termo de finalidade"));
        register(body("Ana Souza", "ana@exemplo.dev", PASSWORD, null, term, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.purposeTermAccepted").value("é obrigatório"));

        assertThat(countUsers()).isZero();
    }

    @Test
    void scn_rf01_7_outdatedTermVersionIsRejected() throws Exception {
        register(body("Ana Souza", "ana@exemplo.dev", PASSWORD, true, "2025-01-v0", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.termVersion")
                        .value("o termo de finalidade mudou; leia e aceite a versão atual"));

        assertThat(countUsers()).isZero();
    }

    @Test
    void scn_rf01_8_concurrentRegistrationsCreateSingleUser(CapturedOutput output) throws Exception {
        String json = validBody("corrida@exemplo.dev");
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                results.add(executor.submit(() -> {
                    start.await();
                    return register(json).andReturn().getResponse().getStatus();
                }));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> result : results) {
                statuses.add(result.get(30, TimeUnit.SECONDS));
            }
            assertThat(statuses).containsExactlyInAnyOrder(201, 409);
        } finally {
            executor.shutdownNow();
        }

        assertThat(countUsers()).isEqualTo(1);
        assertThat(output.getAll()).doesNotContain("corrida@exemplo.dev");
    }

    @Test
    void scn_rf01_10_passwordLimitIsCheckedInUtf8Bytes() throws Exception {
        register(body("Ana Souza", "ana@exemplo.dev", "á".repeat(72), true, term, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.password").exists());

        register(body("Ana Souza", "ana@exemplo.dev", "á".repeat(36), true, term, null))
                .andExpect(status().isCreated());
    }

    @Test
    void scn_rf01_12_purposeTermAcceptanceIsRecorded() throws Exception {
        register(validBody("ana@exemplo.dev")).andExpect(status().isCreated());

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT purpose_term_version, purpose_term_accepted_at, created_at, updated_at FROM users");
        assertThat(row.get("purpose_term_version")).isEqualTo(term);
        assertThat(((Timestamp) row.get("purpose_term_accepted_at")).toInstant()).isEqualTo(NOW);
        assertThat(((Timestamp) row.get("created_at")).toInstant()).isEqualTo(NOW);
        assertThat(((Timestamp) row.get("updated_at")).toInstant()).isEqualTo(NOW);
    }

    @Test
    void scn_rf01_13_logsContainNoPersonalData(CapturedOutput output) throws Exception {
        String json = body("Beatriz Privada", "beatriz.privada@exemplo.dev", "senha-secreta-987", true, term, null);

        register(json).andExpect(status().isCreated());
        register(json).andExpect(status().isConflict());

        assertThat(output.getAll())
                .contains("EMAIL_ALREADY_REGISTERED")
                .doesNotContain("Beatriz Privada", "beatriz.privada@exemplo.dev", "senha-secreta-987");
    }
}
