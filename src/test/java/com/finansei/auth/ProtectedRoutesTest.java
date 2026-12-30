package com.finansei.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import com.finansei.IntegrationTest;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class ProtectedRoutesTest {

    private static final Duration ONE_HOUR = Duration.ofHours(1);

    @Autowired MockMvc mvc;
    @Value("${JWT_SECRET}") String secret;

    @Test
    void rejectsMissingToken() throws Exception {
        mvc.perform(get("/transacoes"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Token ausente, inválido ou expirado."));
    }

    @Test
    void acceptsValidToken() throws Exception {
        // 404 = passou pela segurança, a rota não existe
        expectStatus(sign(secret, "finansei", ONE_HOUR), 404);
    }

    @Test
    void rejectsMalformedToken() throws Exception {
        expectStatus("not-a-token", 401);
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        expectStatus(sign(secret, "finansei", ONE_HOUR.negated()), 401);
    }

    @Test
    void rejectsTokenSignedWithAnotherKey() throws Exception {
        expectStatus(sign("another-key-with-more-than-32-bytes-long", "finansei", ONE_HOUR), 401);
    }

    @Test
    void rejectsTokenFromAnotherIssuer() throws Exception {
        expectStatus(sign(secret, "another-system", ONE_HOUR), 401);
    }

    @Test
    void rejectsUnsignedToken() throws Exception {
        expectStatus(new PlainJWT(claims("finansei", ONE_HOUR)).serialize(), 401);
    }

    private void expectStatus(String token, int expected) throws Exception {
        mvc.perform(get("/unknown").header("Authorization", "Bearer " + token))
                .andExpect(status().is(expected))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    private static String sign(String key, String issuer, Duration expiration) throws Exception {
        var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims(issuer, expiration));
        jwt.sign(new MACSigner(key.getBytes(StandardCharsets.UTF_8)));
        return jwt.serialize();
    }

    private static JWTClaimsSet claims(String issuer, Duration expiration) {
        return new JWTClaimsSet.Builder().subject("1").issuer(issuer)
                .expirationTime(Date.from(Instant.now().plus(expiration))).build();
    }
}
