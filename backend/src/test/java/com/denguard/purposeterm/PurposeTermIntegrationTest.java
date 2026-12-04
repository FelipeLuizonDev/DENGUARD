package com.denguard.purposeterm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.denguard.TestcontainersConfiguration;
import com.denguard.config.DenguardProperties;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Termo de finalidade público (RNF09, T1.01).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class PurposeTermIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DenguardProperties properties;

    @Test
    void scn_rf01_9_purposeTermIsPublicAndMatchesConfiguration() throws Exception {
        String version = properties.purposeTerm().version();
        String text = new ClassPathResource("purpose-term/" + version + ".md")
                .getContentAsString(StandardCharsets.UTF_8).strip();
        assertThat(text).isNotBlank();

        mockMvc.perform(get("/api/public/purpose-term"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(version))
                .andExpect(jsonPath("$.text").value(text));
    }
}
