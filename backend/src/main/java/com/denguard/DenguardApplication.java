package com.denguard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Ponto de entrada da API do Denguard.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class DenguardApplication {

    public static void main(String[] args) {
        SpringApplication.run(DenguardApplication.class, args);
    }
}
