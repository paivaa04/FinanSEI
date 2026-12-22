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

import com.finansei.TesteDeIntegracao;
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

@TesteDeIntegracao
class RotasProtegidasTest {

    private static final Duration UMA_HORA = Duration.ofHours(1);

    @Autowired MockMvc mvc;
    @Value("${JWT_SEGREDO}") String segredo;

    @Test
    void recusaSemToken() throws Exception {
        mvc.perform(get("/transacoes"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Token ausente, inválido ou expirado."));
    }

    @Test
    void aceitaTokenValido() throws Exception {
        // Controle dos testes abaixo: o mesmo token, sem defeito, passa pela segurança
        esperarStatus(assinar(segredo, "finansei", UMA_HORA), 404);
    }

    @Test
    void recusaTokenMalformado() throws Exception {
        esperarStatus("isto-nao-e-um-token", 401);
    }

    @Test
    void recusaTokenVencido() throws Exception {
        esperarStatus(assinar(segredo, "finansei", UMA_HORA.negated()), 401);
    }

    @Test
    void recusaTokenAssinadoComOutraChave() throws Exception {
        esperarStatus(assinar("outra-chave-qualquer-com-mais-de-32-bytes", "finansei", UMA_HORA), 401);
    }

    @Test
    void recusaTokenDeOutroEmissor() throws Exception {
        esperarStatus(assinar(segredo, "outro-sistema", UMA_HORA), 401);
    }

    @Test
    void recusaTokenSemAssinatura() throws Exception {
        esperarStatus(new PlainJWT(conteudo("finansei", UMA_HORA)).serialize(), 401);
    }

    private void esperarStatus(String token, int esperado) throws Exception {
        mvc.perform(get("/rota-inexistente").header("Authorization", "Bearer " + token))
                .andExpect(status().is(esperado))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    private static String assinar(String chave, String emissor, Duration validade) throws Exception {
        var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), conteudo(emissor, validade));
        jwt.sign(new MACSigner(chave.getBytes(StandardCharsets.UTF_8)));
        return jwt.serialize();
    }

    private static JWTClaimsSet conteudo(String emissor, Duration validade) {
        return new JWTClaimsSet.Builder().subject("1").issuer(emissor)
                .expirationTime(Date.from(Instant.now().plus(validade))).build();
    }
}
