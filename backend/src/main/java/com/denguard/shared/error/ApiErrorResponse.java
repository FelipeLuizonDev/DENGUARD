package com.denguard.shared.error;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

/**
 * Corpo padrão de toda resposta de erro da API.
 *
 * @param status    código HTTP da resposta
 * @param code      código do erro ({@link ErrorCode})
 * @param message   mensagem em português para o usuário
 * @param fields    erros por campo; vazio quando o erro não é de campo
 * @param requestId identificador de correlação, igual ao cabeçalho {@code X-Request-Id}
 */
public record ApiErrorResponse(
        int status,
        String code,
        String message,
        Map<String, String> fields,
        @JsonInclude(JsonInclude.Include.NON_NULL) String requestId) {

    public ApiErrorResponse {
        fields = fields == null ? Map.of() : Map.copyOf(fields);
    }
}
