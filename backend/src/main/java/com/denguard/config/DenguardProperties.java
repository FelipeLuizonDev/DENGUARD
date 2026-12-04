package com.denguard.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuração própria do Denguard ({@code denguard.*}), validada na subida:
 * configuração inválida impede a aplicação de iniciar.
 */
@Validated
@ConfigurationProperties("denguard")
public record DenguardProperties(
        @Valid @NotNull Jwt jwt,
        @Valid @NotNull Storage storage,
        @Valid @NotNull Cors cors,
        @Valid @NotNull PurposeTerm purposeTerm) {

    /** Tamanho mínimo do segredo HS256 (ADR 0004). */
    public static final int MIN_SECRET_LENGTH = 32;

    /**
     * Parâmetros do JWT. O segredo é conferido no construtor, e não por Bean Validation,
     * porque a mensagem de Bean Validation inclui o valor rejeitado.
     */
    public record Jwt(String secret, @NotBlank String issuer, @NotBlank String audience, @NotNull Duration ttl) {

        public Jwt {
            if (secret == null || secret.length() < MIN_SECRET_LENGTH) {
                throw new IllegalArgumentException(
                        "denguard.jwt.secret é obrigatória e deve ter ao menos " + MIN_SECRET_LENGTH + " caracteres");
            }
        }

        @AssertTrue(message = "deve ser uma duração positiva")
        public boolean isTtlPositive() {
            return ttl == null || ttl.isPositive();
        }

        /** Nunca expõe o segredo em logs (CLAUDE.md §8.4). */
        @Override
        public String toString() {
            return "Jwt[secret=***, issuer=" + issuer + ", audience=" + audience + ", ttl=" + ttl + "]";
        }
    }

    /** Pasta das fotos. */
    public record Storage(@NotBlank String dir) {
    }

    /**
     * Versão vigente do termo de finalidade (RNF09). Cabe na coluna users.purpose_term_version
     * e também é o nome do arquivo do texto, por isso só aceita letras, dígitos, ponto, hífen e sublinhado.
     */
    public record PurposeTerm(@NotBlank @Pattern(regexp = "^[A-Za-z0-9][A-Za-z0-9._-]{0,29}$",
            message = "deve ter até 30 caracteres: letras, dígitos, ponto, hífen ou sublinhado") String version) {
    }

    /** Origens permitidas no CORS: esquema, host e porta, sem curinga. */
    public record Cors(List<@Pattern(regexp = "^https?://[A-Za-z0-9.-]+(:\\d{1,5})?$",
            message = "deve ser uma origem http(s)://host[:porta] sem curinga") String> allowedOrigins) {

        public Cors {
            allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
        }
    }
}
