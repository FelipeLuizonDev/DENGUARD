package com.denguard.shared.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Com LOG_FORMAT=ecs, cada linha de log é um JSON com o requestId (RNF16, T0.02).
 */
@SpringBootTest(properties = "LOG_FORMAT=ecs")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class StructuredLoggingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void scn_rnf16_6_structuredLogLinesAreJsonWithRequestId(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/actuator/health").header("X-Request-Id", "rnf16-6-req"))
                .andExpect(status().isOk());

        List<String> lines = Arrays.stream(output.getAll().split("\\R"))
                .filter(line -> line.contains("rnf16-6-req"))
                .toList();
        assertThat(lines).isNotEmpty();
        JsonMapper json = JsonMapper.builder().build();
        for (String line : lines) {
            JsonNode node = json.readTree(line);
            assertThat(node.isObject()).as(line).isTrue();
            assertThat(node.path("requestId").asString()).as(line).isEqualTo("rnf16-6-req");
        }
    }
}
