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

import com.finansei.TesteDeIntegracao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@TesteDeIntegracao
class CadastroTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void limpar() {
        jdbc.update("DELETE FROM usuario");
    }

    @Test
    void cadastraEDevolveOsDadosSemASenha() throws Exception {
        cadastrar("Ana", "ana@exemplo.com", "senha-segura")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value("Ana"))
                .andExpect(jsonPath("$.email").value("ana@exemplo.com"))
                .andExpect(jsonPath("$.criadoEm").isNotEmpty())
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.senhaHash").doesNotExist());
    }

    @Test
    void guardaASenhaComoHashBCrypt() throws Exception {
        cadastrar("Ana", "ana@exemplo.com", "senha-segura").andExpect(status().isCreated());

        assertThat(jdbc.queryForObject("SELECT senha_hash FROM usuario", String.class)).startsWith("$2");
    }

    @Test
    void recusaEmailRepetidoMesmoComMaiusculas() throws Exception {
        cadastrar("Ana", "ana@exemplo.com", "senha-segura").andExpect(status().isCreated());

        cadastrar("Outra", "ANA@Exemplo.com", "outra-senha")
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Este e-mail já está cadastrado."));
    }

    @Test
    void cadastrosSimultaneosDoMesmoEmailCriamUmSoUsuario() throws Exception {
        Callable<Integer> tentativa = () -> cadastrar("Ana", "ana@exemplo.com", "senha-segura")
                .andReturn().getResponse().getStatus();

        try (var executor = Executors.newFixedThreadPool(4)) {
            List<Integer> respostas = executor.invokeAll(List.of(tentativa, tentativa, tentativa, tentativa))
                    .stream().map(Future::resultNow).toList();

            assertThat(respostas).containsExactlyInAnyOrder(201, 409, 409, 409);
        }
    }

    @Test
    void apontaTodosOsCamposInvalidos() throws Exception {
        cadastrar(" ", "nao-e-email", "curta")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.campos[*].campo", containsInAnyOrder("nome", "email", "senha")));
    }

    @Test
    void recusaSenhaAcimaDoLimiteDoBCryptContandoBytes() throws Exception {
        cadastrar("Ana", "ana@exemplo.com", "ç".repeat(37)) // 37 caracteres, 74 bytes
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].campo").value("senha"));
    }

    @Test
    void recusaNomeComCaractereDeControle() throws Exception {
        cadastrar("Ana\\u0000", "ana@exemplo.com", "senha-segura")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].campo").value("nome"));
    }

    private ResultActions cadastrar(String nome, String email, String senha) throws Exception {
        return mvc.perform(post("/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content("""
                {"nome": "%s", "email": "%s", "senha": "%s"}""".formatted(nome, email, senha)));
    }
}
