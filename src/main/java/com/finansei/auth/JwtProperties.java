package com.finansei.auth;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("finansei.jwt")
record JwtProperties(String segredo, Duration validade) {

    static final String EMISSOR = "finansei";

    JwtProperties {
        if (segredo == null || segredo.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("JWT_SEGREDO precisa ter pelo menos 32 caracteres.");
        }
        if (validade == null || !validade.isPositive()) {
            throw new IllegalArgumentException("JWT_VALIDADE precisa ser maior que zero.");
        }
    }

    SecretKey chave() {
        return new SecretKeySpec(segredo.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Override
    public String toString() {
        return "JwtProperties[validade=" + validade + "]"; // sem o segredo, para ele não parar em logs
    }
}
