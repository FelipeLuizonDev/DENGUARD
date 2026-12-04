package com.denguard.purposeterm.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

/**
 * O texto do termo é carregado na subida: versão sem texto impede a aplicação de iniciar (T1.01).
 */
class PurposeTermServiceTest {

    @Test
    void scn_rf01_9_missingTextForConfiguredVersionFailsFast() {
        assertThatThrownBy(() -> new PurposeTermService("1999-01-v9", new DefaultResourceLoader()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("1999-01-v9");
    }
}
