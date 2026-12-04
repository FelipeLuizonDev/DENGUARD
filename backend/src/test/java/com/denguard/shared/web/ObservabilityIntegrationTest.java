package com.denguard.shared.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.denguard.TestcontainersConfiguration;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Health check, identificador de requisição e logs sem dado pessoal (RNF16, T0.02).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class ObservabilityIntegrationTest {

    private static final String UUID_PATTERN =
            "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void scn_rnf16_3_healthIsPublicAndShowsNoDetails() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist())
                .andExpect(jsonPath("$.details").doesNotExist());

        for (String endpoint : new String[] {"/actuator/env", "/actuator/info", "/actuator/beans"}) {
            assertThat(mockMvc.perform(get(endpoint)).andReturn().getResponse().getStatus())
                    .as(endpoint + " sem credencial").isNotEqualTo(200);
            assertThat(mockMvc.perform(get(endpoint).with(user("agente"))).andReturn().getResponse().getStatus())
                    .as(endpoint + " autenticado").isEqualTo(404);
        }
    }

    @Test
    void scn_rnf16_4_requestIdIsGeneratedEchoedOrReplaced() throws Exception {
        String generated = mockMvc.perform(get("/actuator/health"))
                .andReturn().getResponse().getHeader("X-Request-Id");
        assertThat(generated).matches(UUID_PATTERN);

        mockMvc.perform(get("/actuator/health").header("X-Request-Id", "app-android-123"))
                .andExpect(header().string("X-Request-Id", "app-android-123"));

        for (String invalid : new String[] {"<script>", "a".repeat(65), "com espaço"}) {
            String replaced = mockMvc.perform(get("/actuator/health").header("X-Request-Id", invalid))
                    .andReturn().getResponse().getHeader("X-Request-Id");
            assertThat(replaced).as(invalid).matches(UUID_PATTERN);
        }

        MockHttpServletResponse unauthorized = mockMvc.perform(get("/api/test/param").param("page", "1"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse();
        assertThat(unauthorized.getContentAsString())
                .contains("\"requestId\":\"" + unauthorized.getHeader("X-Request-Id") + "\"");
    }

    @Test
    void scn_rnf16_5_logsContainNoPersonalDataAndOneAccessLine(CapturedOutput output) throws Exception {
        mockMvc.perform(post("/api/test/validation")
                        .with(user("agente"))
                        .param("email", "maria.silva@exemplo.dev")
                        .header("X-Request-Id", "rnf16-5-req")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Maria Silva Souza\",\"email\":\"maria.silva@exemplo.dev\","
                                + "\"age\":0,\"password\":\"Senha-Super-Secreta\"}"))
                .andExpect(status().isBadRequest());

        assertThat(output.getAll()).doesNotContain("maria.silva", "Maria Silva", "Senha-Super-Secreta");
        assertThat(linesWith(output, "rnf16-5-req"))
                .anySatisfy(line -> assertThat(line).contains("POST", "/api/test/validation", "400", "ms"));
    }

    @Test
    void scn_rnf16_2_unexpectedErrorIsLoggedWithRequestId(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/api/test/boom").with(user("agente")).header("X-Request-Id", "rnf16-2-req"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.requestId").value("rnf16-2-req"));

        assertThat(linesWith(output, "rnf16-2-req")).anySatisfy(line -> assertThat(line).contains("ERROR"));
        assertThat(output.getAll()).contains("IllegalStateException");
    }

    private static List<String> linesWith(CapturedOutput output, String token) {
        return Arrays.stream(output.getAll().split("\\R")).filter(line -> line.contains(token)).toList();
    }
}
