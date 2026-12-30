package com.finansei.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.finansei.TesteDeIntegracao;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@TesteDeIntegracao
class LoginTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void cadastrarAna() throws Exception {
        jdbc.update("DELETE FROM usuario");
        mvc.perform(post("/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content("""
                {"nome": "Ana", "email": "ana@exemplo.com", "senha": "senha-segura"}"""))
                .andExpect(status().isCreated());
    }

    @Test
    void devolveUmTokenQueAbreAsRotasProtegidas() throws Exception {
        String resposta = login("ana@exemplo.com", "senha-segura")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEmSegundos").value(3600))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(resposta, "$.token");

        // A rota não existe: 404 mostra que o token passou pela segurança
        mvc.perform(get("/rota-inexistente").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void ignoraMaiusculasNoEmail() throws Exception {
        login("ANA@exemplo.com", "senha-segura").andExpect(status().isOk());
    }

    @Test
    void senhaErradaEEmailInexistenteTemAMesmaResposta() throws Exception {
        String senhaErrada = login("ana@exemplo.com", "senha-errada")
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("E-mail ou senha incorretos."))
                .andReturn().getResponse().getContentAsString();
        String emailInexistente = login("ninguem@exemplo.com", "senha-errada")
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        assertThat(emailInexistente).isEqualTo(senhaErrada);
    }

    @Test
    void senhaMaiorQueOLimiteDoBCryptEApenasSenhaErrada() throws Exception {
        login("ana@exemplo.com", "x".repeat(200)).andExpect(status().isUnauthorized());
    }

    @Test
    void exigeEmailESenha() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.length()").value(2));
    }

    private ResultActions login(String email, String senha) throws Exception {
        return mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email": "%s", "senha": "%s"}""".formatted(email, senha)));
    }
}
