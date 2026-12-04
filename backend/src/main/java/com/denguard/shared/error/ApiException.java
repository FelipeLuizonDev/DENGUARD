package com.denguard.shared.error;

import java.util.Map;

/**
 * Base das exceções de negócio que viram resposta de erro padronizada.
 * A mensagem ao usuário vem de {@code messages.properties}; a mensagem da exceção é só para log
 * e não deve conter dado pessoal.
 */
public class ApiException extends RuntimeException {

    private final ErrorCode code;
    private final Map<String, String> fields;

    public ApiException(ErrorCode code) {
        this(code, Map.of());
    }

    public ApiException(ErrorCode code, Map<String, String> fields) {
        super(code.name());
        this.code = code;
        this.fields = Map.copyOf(fields);
    }

    public ErrorCode code() {
        return code;
    }

    public Map<String, String> fields() {
        return fields;
    }
}
