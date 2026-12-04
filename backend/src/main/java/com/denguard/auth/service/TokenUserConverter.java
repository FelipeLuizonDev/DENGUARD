package com.denguard.auth.service;

import com.denguard.shared.security.AuthenticatedUser;
import com.denguard.user.domain.User;
import com.denguard.user.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

/**
 * Último passo da validação do JWT (ADR 0004): o usuário de {@code sub} existe, está ativo e tem o mesmo
 * {@code token_version}. O papel usado na autorização vem do banco, nunca do claim. Qualquer falha vira 401.
 */
@Component
public class TokenUserConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserRepository userRepository;

    public TokenUserConverter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        User user = parseId(jwt.getSubject())
                .flatMap(userRepository::findById)
                .filter(User::isActive)
                .filter(found -> sameVersion(jwt.getClaim(TokenService.TOKEN_VERSION_CLAIM), found))
                .orElseThrow(() -> new InvalidBearerTokenException("Token inválido"));
        AuthenticatedUser principal = new AuthenticatedUser(user.getId(), user.getRole());
        return UsernamePasswordAuthenticationToken.authenticated(principal, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())));
    }

    private static Optional<UUID> parseId(String subject) {
        try {
            return Optional.of(UUID.fromString(subject));
        } catch (IllegalArgumentException | NullPointerException e) {
            return Optional.empty();
        }
    }

    private static boolean sameVersion(Object claim, User user) {
        return claim instanceof Number version
                && version.doubleValue() == version.longValue()
                && version.longValue() == user.getTokenVersion();
    }
}
