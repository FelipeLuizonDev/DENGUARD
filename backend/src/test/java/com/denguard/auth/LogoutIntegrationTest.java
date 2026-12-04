package com.denguard.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.denguard.TestcontainersConfiguration;
import com.denguard.purposeterm.service.PurposeTermService;
import com.denguard.support.ApiTestClient;
import com.denguard.support.MutableClock;
import com.denguard.support.MutableClockConfiguration;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.Map;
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
 * Logout com {@code token_version} (RF02, ADR 0004, T1.02).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class LogoutIntegrationTest {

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
    void setUp() throws Exception {
        clock.set(MutableClockConfiguration.START);
        jdbcTemplate.update("DELETE FROM users");
        api = new ApiTestClient(mockMvc, purposeTermService.currentVersion());
        api.register("Ana Souza", "ana.logout@exemplo.dev", PASSWORD);
    }

    private ResultActions callProtected(String token) throws Exception {
        return mockMvc.perform(get("/api/test/param").param("page", "1")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    @Test
    void scn_rf02_3_logoutInvalidatesEveryPreviousToken() throws Exception {
        String phoneToken = api.token("ana.logout@exemplo.dev", PASSWORD);
        clock.advance(Duration.ofSeconds(5));
        String webToken = api.token("ana.logout@exemplo.dev", PASSWORD);
        callProtected(phoneToken).andExpect(status().isOk());
        callProtected(webToken).andExpect(status().isOk());

        clock.advance(Duration.ofSeconds(5));
        api.logout(phoneToken)
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        callProtected(phoneToken).andExpect(status().isUnauthorized());
        callProtected(webToken).andExpect(status().isUnauthorized());
        api.logout(phoneToken)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));

        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT token_version, updated_at FROM users");
        assertThat(row.get("token_version")).isEqualTo(1);
        assertThat(((Timestamp) row.get("updated_at")).toInstant())
                .isEqualTo(MutableClockConfiguration.START.plusSeconds(10));

        String newToken = api.token("ana.logout@exemplo.dev", PASSWORD);
        callProtected(newToken).andExpect(status().isOk());
    }

    @Test
    void scn_rf02_3_logoutWithoutTokenIsRejected() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }
}
