package com.finansei.auth;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("finansei.jwt")
record JwtProperties(String secret, Duration expiration) {

    static final String ISSUER = "finansei";

    JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("JWT_SECRET precisa ter pelo menos 32 caracteres.");
        }
        if (expiration == null || !expiration.isPositive()) {
            throw new IllegalArgumentException("JWT_EXPIRATION precisa ser maior que zero.");
        }
    }

    SecretKey key() {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    // deixa o segredo fora dos logs
    @Override
    public String toString() {
        return "JwtProperties[expiration=" + expiration + "]";
    }
}
