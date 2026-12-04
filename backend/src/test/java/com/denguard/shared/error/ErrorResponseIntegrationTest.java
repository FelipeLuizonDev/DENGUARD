package com.denguard.shared.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.denguard.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Todas as falhas da API voltam no corpo padrão {status, code, message, fields, requestId} (T0.02).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@WithMockUser
class ErrorResponseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void scn_rnf11_3_invalidFieldsReturn400WithEveryField() throws Exception {
        mockMvc.perform(post("/api/test/validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"nao-e-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").value("Há campos inválidos."))
                .andExpect(jsonPath("$.fields.name").exists())
                .andExpect(jsonPath("$.fields.email").value(containsString("e-mail")))
                .andExpect(jsonPath("$.fields.age").exists());
    }

    @Test
    void scn_rnf11_4_malformedRequestReturns400WithoutEchoingInput() throws Exception {
        expectMalformed(mockMvc.perform(post("/api/test/validation")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"segredo-do-corpo\"")));
        expectMalformed(mockMvc.perform(post("/api/test/validation")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"ana\",\"email\":\"a@b.dev\",\"age\":\"segredo-do-corpo\"}")));
        expectMalformed(mockMvc.perform(get("/api/test/param")));
        expectMalformed(mockMvc.perform(get("/api/test/items/segredo-do-corpo")));
    }

    @Test
    void scn_rnf11_5_messagesStayInPortugueseRegardlessOfAcceptLanguage() throws Exception {
        mockMvc.perform(post("/api/test/validation")
                        .header("Accept-Language", "en-US")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"ana\",\"email\":\"nao-e-email\",\"age\":3}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Há campos inválidos."))
                .andExpect(jsonPath("$.fields.email").value(containsString("e-mail")));
    }

    @Test
    void scn_rnf16_1_unknownRouteWrongMethodAndUnsupportedMediaType() throws Exception {
        expectError(mockMvc.perform(get("/api/test/rota-inexistente")), 404, "RESOURCE_NOT_FOUND");
        expectError(mockMvc.perform(delete("/api/test/validation")), 405, "METHOD_NOT_ALLOWED");
        expectError(mockMvc.perform(post("/api/test/validation")
                .contentType(MediaType.TEXT_PLAIN)
                .content("texto")), 415, "UNSUPPORTED_MEDIA_TYPE");
    }

    @Test
    void scn_rnf16_2_unexpectedErrorReturnsGeneric500() throws Exception {
        String body = expectError(mockMvc.perform(get("/api/test/boom")), 500, "INTERNAL_ERROR")
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain("IllegalStateException", "select", "users", "at com.", "trace");
    }

    private void expectMalformed(ResultActions result) throws Exception {
        String body = expectError(result, 400, "MALFORMED_REQUEST")
                .andExpect(jsonPath("$.fields").isEmpty())
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain("segredo-do-corpo");
    }

    private static ResultActions expectError(ResultActions result, int status, String code) throws Exception {
        return result
                .andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.fields").isMap());
    }
}
