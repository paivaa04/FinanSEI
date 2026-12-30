package com.finansei.auth;

import java.time.Instant;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
class TokenService {

    private final JwtEncoder codificador;
    private final JwtProperties config;

    TokenService(JwtEncoder codificador, JwtProperties config) {
        this.codificador = codificador;
        this.config = config;
    }

    TokenResponse emitir(Long usuarioId) {
        Instant agora = Instant.now();
        var conteudo = JwtClaimsSet.builder()
                .issuer(JwtProperties.EMISSOR)
                .subject(usuarioId.toString())
                .issuedAt(agora)
                .expiresAt(agora.plus(config.validade()))
                .build();
        var cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = codificador.encode(JwtEncoderParameters.from(cabecalho, conteudo)).getTokenValue();
        return new TokenResponse(token, "Bearer", config.validade().toSeconds());
    }
}
