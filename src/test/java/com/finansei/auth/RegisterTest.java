package com.finansei.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.finansei.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class RegisterTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void cleanUp() {
        jdbc.update("DELETE FROM usuario");
    }

    @Test
    void returnsUserWithoutPassword() throws Exception {
        register("Ana", "ana@exemplo.com", "senha-segura")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Ana"))
                .andExpect(jsonPath("$.email").value("ana@exemplo.com"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void storesPasswordAsBCryptHash() throws Exception {
        register("Ana", "ana@exemplo.com", "senha-segura").andExpect(status().isCreated());

        assertThat(jdbc.queryForObject("SELECT senha_hash FROM usuario", String.class)).startsWith("$2");
    }

    @Test
    void rejectsDuplicateEmailIgnoringCase() throws Exception {
        register("Ana", "ana@exemplo.com", "senha-segura").andExpect(status().isCreated());

        register("Outra", "ANA@Exemplo.com", "outra-senha")
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Este e-mail já está cadastrado."));
    }

    @Test
    void concurrentRegistrationsCreateSingleUser() throws Exception {
        Callable<Integer> attempt = () -> register("Ana", "ana@exemplo.com", "senha-segura")
                .andReturn().getResponse().getStatus();

        try (var executor = Executors.newFixedThreadPool(4)) {
            List<Integer> statuses = executor.invokeAll(List.of(attempt, attempt, attempt, attempt))
                    .stream().map(Future::resultNow).toList();

            assertThat(statuses).containsExactlyInAnyOrder(201, 409, 409, 409);
        }
    }

    @Test
    void reportsAllInvalidFields() throws Exception {
        register(" ", "nao-e-email", "curta")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.fields[*].field", containsInAnyOrder("name", "email", "password")));
    }

    @Test
    void rejectsPasswordOverBCryptByteLimit() throws Exception {
        register("Ana", "ana@exemplo.com", "ç".repeat(37)) // 74 bytes
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0].field").value("password"));
    }

    @Test
    void rejectsNameWithControlCharacter() throws Exception {
        register("Ana\\u0000", "ana@exemplo.com", "senha-segura")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0].field").value("name"));
    }

    private ResultActions register(String name, String email, String password) throws Exception {
        return mvc.perform(post("/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content("""
                {"name": "%s", "email": "%s", "password": "%s"}""".formatted(name, email, password)));
    }
}
