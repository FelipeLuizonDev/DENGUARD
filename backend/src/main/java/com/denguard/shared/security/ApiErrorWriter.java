package com.denguard.shared.security;

import com.denguard.shared.error.ApiErrorFactory;
import com.denguard.shared.error.ErrorCode;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * Escreve o corpo de erro padronizado direto na resposta, para falhas que acontecem
 * nos filtros de segurança, antes de chegar aos controllers.
 */
@Component
public class ApiErrorWriter {

    private final ApiErrorFactory errors;
    private final ObjectMapper objectMapper;

    public ApiErrorWriter(ApiErrorFactory errors, ObjectMapper objectMapper) {
        this.errors = errors;
        this.objectMapper = objectMapper;
    }

    public void write(HttpServletResponse response, ErrorCode code) throws IOException {
        response.setStatus(code.status().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getOutputStream(), errors.create(code));
    }
}
