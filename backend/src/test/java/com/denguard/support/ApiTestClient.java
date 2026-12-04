package com.denguard.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Atalhos de teste para cadastrar e entrar pela própria API.
 */
public final class ApiTestClient {

    private final MockMvc mockMvc;
    private final String termVersion;

    public ApiTestClient(MockMvc mockMvc, String termVersion) {
        this.mockMvc = mockMvc;
        this.termVersion = termVersion;
    }

    /** Cadastra um cidadão e devolve o ID criado. */
    public String register(String name, String email, String password) throws Exception {
        String json = "{\"name\":\"" + name + "\",\"email\":\"" + email + "\",\"password\":\"" + password
                + "\",\"purposeTermAccepted\":true,\"termVersion\":\"" + termVersion + "\"}";
        String body = postJson("/api/auth/register", json).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.read(body, "$.id");
    }

    public ResultActions login(String email, String password) throws Exception {
        return postJson("/api/auth/login", "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
    }

    /** Entra e devolve o token emitido. */
    public String token(String email, String password) throws Exception {
        String body = login(email, password).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.read(body, "$.token");
    }

    public ResultActions logout(String token) throws Exception {
        return mockMvc.perform(post("/api/auth/logout").header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    public ResultActions postJson(String path, String json) throws Exception {
        return mockMvc.perform(post(path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.getBytes(StandardCharsets.UTF_8)));
    }
}
