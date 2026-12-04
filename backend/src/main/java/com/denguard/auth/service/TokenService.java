package com.denguard.auth.service;

import com.denguard.config.DenguardProperties;
import com.denguard.user.domain.User;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * Emite o JWT de um usuário (ADR 0004): HS256, claims {@code sub}, {@code role}, {@code iss}, {@code aud},
 * {@code token_version}, {@code iat} e {@code exp}.
 */
@Service
public class TokenService {

    /** Nome do claim com a versão de token do usuário, incrementada no logout. */
    public static final String TOKEN_VERSION_CLAIM = "token_version";
    public static final String ROLE_CLAIM = "role";

    private final JwtEncoder encoder;
    private final DenguardProperties.Jwt jwt;
    private final Clock clock;

    public TokenService(JwtEncoder encoder, DenguardProperties properties, Clock clock) {
        this.encoder = encoder;
        this.jwt = properties.jwt();
        this.clock = clock;
    }

    /** Token emitido e o instante em que expira. O {@link #toString()} não mostra o token. */
    public record IssuedToken(String value, Instant expiresAt) {

        @Override
        public String toString() {
            return "IssuedToken[value=***, expiresAt=" + expiresAt + "]";
        }
    }

    public IssuedToken issue(User user) {
        // O JWT guarda segundos; truncar mantém expiresAt da resposta igual ao exp do token
        Instant issuedAt = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        Instant expiresAt = issuedAt.plus(jwt.ttl());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(jwt.issuer())
                .audience(List.of(jwt.audience()))
                .subject(user.getId().toString())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim(ROLE_CLAIM, user.getRole().name())
                .claim(TOKEN_VERSION_CLAIM, user.getTokenVersion())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String value = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(value, expiresAt);
    }
}
