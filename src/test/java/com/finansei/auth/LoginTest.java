package com.finansei.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.finansei.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class LoginTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void registerUser() throws Exception {
        jdbc.update("DELETE FROM usuario");
        mvc.perform(post("/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content("""
                {"name": "Ana", "email": "ana@exemplo.com", "password": "senha-segura"}"""))
                .andExpect(status().isCreated());
    }

    @Test
    void returnsTokenAcceptedByProtectedRoutes() throws Exception {
        String response = login("ana@exemplo.com", "senha-segura")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("Bearer"))
                .andExpect(jsonPath("$.expiresInSeconds").value(3600))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(response, "$.token");

        // 404 = passou pela segurança, a rota não existe
        mvc.perform(get("/unknown").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void ignoresEmailCase() throws Exception {
        login("ANA@exemplo.com", "senha-segura").andExpect(status().isOk());
    }

    @Test
    void wrongPasswordAndUnknownEmailGetSameResponse() throws Exception {
        String wrongPassword = login("ana@exemplo.com", "senha-errada")
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("E-mail ou senha incorretos."))
                .andReturn().getResponse().getContentAsString();
        String unknownEmail = login("ninguem@exemplo.com", "senha-errada")
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        assertThat(unknownEmail).isEqualTo(wrongPassword);
    }

    @Test
    void passwordOverBCryptLimitIsJustWrong() throws Exception {
        login("ana@exemplo.com", "x".repeat(200)).andExpect(status().isUnauthorized());
    }

    @Test
    void requiresEmailAndPassword() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.length()").value(2));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email": "%s", "password": "%s"}""".formatted(email, password)));
    }
}
