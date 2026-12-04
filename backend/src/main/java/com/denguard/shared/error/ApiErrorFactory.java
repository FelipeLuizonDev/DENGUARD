package com.denguard.shared.error;

import java.util.Locale;
import java.util.Map;
import org.slf4j.MDC;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

/**
 * Monta o corpo de erro padronizado: mensagem em português e identificador da requisição.
 */
@Component
public class ApiErrorFactory {

    /** Chave do identificador da requisição no MDC (preenchida pelo filtro de correlação). */
    public static final String REQUEST_ID_KEY = "requestId";

    /** Idioma fixo das mensagens ao usuário (R4 da T0.02). */
    private static final Locale PT_BR = Locale.of("pt", "BR");

    private final MessageSource messageSource;

    public ApiErrorFactory(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    public ApiErrorResponse create(ErrorCode code) {
        return create(code, Map.of());
    }

    public ApiErrorResponse create(ErrorCode code, Map<String, String> fields) {
        String message = messageSource.getMessage(code.messageKey(), null, code.name(), PT_BR);
        return new ApiErrorResponse(code.status().value(), code.name(), message, fields, MDC.get(REQUEST_ID_KEY));
    }
}
