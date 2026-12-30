package com.finansei.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class JwtPropertiesTest {

    @Test
    void recusaSegredoCurto() {
        assertThatThrownBy(() -> new JwtProperties("x".repeat(31), Duration.ofHours(1)))
                .hasMessageContaining("JWT_SEGREDO");
    }

    @Test
    void recusaValidadeZerada() {
        assertThatThrownBy(() -> new JwtProperties("x".repeat(32), Duration.ZERO))
                .hasMessageContaining("JWT_VALIDADE");
    }

    @Test
    void naoMostraOSegredoComoTexto() {
        assertThat(new JwtProperties("x".repeat(32), Duration.ofHours(1)).toString()).doesNotContain("xxx");
    }
}
