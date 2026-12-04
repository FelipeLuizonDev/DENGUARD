package com.denguard.shared.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;

/**
 * Cada código de erro tem status HTTP fixo e mensagem em português (T0.02). Sem Spring.
 */
class ErrorCodeTest {

    @Test
    void scn_rnf16_10_everyErrorCodeHasStatusAndPortugueseMessage() throws IOException {
        Map<ErrorCode, HttpStatus> expected = Map.of(
                ErrorCode.VALIDATION_FAILED, HttpStatus.BAD_REQUEST,
                ErrorCode.MALFORMED_REQUEST, HttpStatus.BAD_REQUEST,
                ErrorCode.UNAUTHENTICATED, HttpStatus.UNAUTHORIZED,
                ErrorCode.ACCESS_DENIED, HttpStatus.FORBIDDEN,
                ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND,
                ErrorCode.METHOD_NOT_ALLOWED, HttpStatus.METHOD_NOT_ALLOWED,
                ErrorCode.EMAIL_ALREADY_REGISTERED, HttpStatus.CONFLICT,
                ErrorCode.UNSUPPORTED_MEDIA_TYPE, HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                ErrorCode.INTERNAL_ERROR, HttpStatus.INTERNAL_SERVER_ERROR);
        Properties messages = new Properties();
        try (Reader reader = new InputStreamReader(
                new ClassPathResource("messages.properties").getInputStream(), StandardCharsets.UTF_8)) {
            messages.load(reader);
        }

        assertThat(ErrorCode.values()).containsExactlyInAnyOrderElementsOf(expected.keySet());
        for (ErrorCode code : ErrorCode.values()) {
            assertThat(code.status()).as(code.name()).isEqualTo(expected.get(code));
            assertThat(messages.getProperty(code.messageKey())).as(code.messageKey()).isNotBlank();
        }
    }
}
