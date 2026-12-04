package com.denguard.purposeterm.service;

import com.denguard.config.DenguardProperties;
import com.denguard.purposeterm.dto.PurposeTermResponse;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;

/**
 * Fornece o termo de finalidade vigente. O texto é lido uma vez, na subida: se a versão configurada
 * não tiver texto, a aplicação não inicia.
 */
@Service
public class PurposeTermService {

    private final PurposeTermResponse current;

    @Autowired
    public PurposeTermService(DenguardProperties properties, ResourceLoader resourceLoader) {
        this(properties.purposeTerm().version(), resourceLoader);
    }

    PurposeTermService(String version, ResourceLoader resourceLoader) {
        this.current = new PurposeTermResponse(version, loadText(version, resourceLoader));
    }

    /** Termo vigente (versão e texto). */
    public PurposeTermResponse current() {
        return current;
    }

    /** Versão vigente, que o cidadão precisa informar ao se cadastrar. */
    public String currentVersion() {
        return current.version();
    }

    private static String loadText(String version, ResourceLoader resourceLoader) {
        Resource resource = resourceLoader.getResource("classpath:purpose-term/" + version + ".md");
        if (!resource.exists()) {
            throw new IllegalStateException("Texto do termo de finalidade não encontrado para a versão " + version);
        }
        try {
            String text = resource.getContentAsString(StandardCharsets.UTF_8).strip();
            if (text.isEmpty()) {
                throw new IllegalStateException("Texto do termo de finalidade vazio para a versão " + version);
            }
            return text;
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao ler o termo de finalidade da versão " + version, e);
        }
    }
}
