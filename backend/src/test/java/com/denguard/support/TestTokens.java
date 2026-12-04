package com.denguard.support;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;

/**
 * Monta tokens arbitrários nos testes, inclusive forjados, para provar que o servidor os rejeita.
 */
public final class TestTokens {

    private TestTokens() {
    }

    /** Claims de um token válido segundo o ADR 0004. */
    public static JWTClaimsSet.Builder validClaims(String userId, String role, int tokenVersion, Instant issuedAt) {
        return new JWTClaimsSet.Builder()
                .subject(userId)
                .issuer("denguard-api")
                .audience(List.of("denguard-clients"))
                .claim("role", role)
                .claim("token_version", tokenVersion)
                .issueTime(Date.from(issuedAt))
                .expirationTime(Date.from(issuedAt.plus(Duration.ofMinutes(30))));
    }

    /** Assina com HS256. */
    public static String sign(JWTClaimsSet claims, String secret) {
        try {
            SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
            jwt.sign(new MACSigner(secret.getBytes(StandardCharsets.UTF_8)));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Token sem assinatura ({@code alg: none}). */
    public static String unsigned(JWTClaimsSet claims) {
        return new PlainJWT(claims).serialize();
    }

    /** Troca um caractere no meio da assinatura. */
    public static String tamperSignature(String token) {
        int dot = token.lastIndexOf('.');
        int index = dot + (token.length() - dot) / 2;
        char replacement = token.charAt(index) == 'A' ? 'B' : 'A';
        return token.substring(0, index) + replacement + token.substring(index + 1);
    }
}
