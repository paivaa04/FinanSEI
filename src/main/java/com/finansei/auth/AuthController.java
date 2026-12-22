package com.finansei.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@Tag(name = "Autenticação")
@SecurityRequirements // rotas públicas: não pedem token no Swagger
class AuthController {

    private final AuthService auth;

    AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastra um usuário")
    UsuarioResponse cadastrar(@Valid @RequestBody CadastroRequest dados) {
        return auth.cadastrar(dados);
    }

    @PostMapping("/login")
    @Operation(summary = "Confere e-mail e senha e devolve um token JWT")
    TokenResponse entrar(@Valid @RequestBody LoginRequest dados) {
        return auth.entrar(dados);
    }
}
