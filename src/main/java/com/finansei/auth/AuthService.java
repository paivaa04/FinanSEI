package com.finansei.auth;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
class AuthService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder senhas;
    private final TokenService tokens;
    private final String hashDeComparacao;

    AuthService(UsuarioRepository usuarios, PasswordEncoder senhas, TokenService tokens) {
        this.usuarios = usuarios;
        this.senhas = senhas;
        this.tokens = tokens;
        this.hashDeComparacao = senhas.encode("usuario-inexistente");
    }

    UsuarioResponse cadastrar(CadastroRequest dados) {
        if (usuarios.existsByEmail(dados.email())) {
            throw new EmailJaCadastradoException();
        }
        var usuario = new Usuario(dados.nome().strip(), dados.email(), senhas.encode(dados.senha()));
        try {
            return UsuarioResponse.de(usuarios.saveAndFlush(usuario));
        } catch (DataIntegrityViolationException e) {
            // Outro cadastro com o mesmo e-mail entrou entre a consulta e a gravação
            throw new EmailJaCadastradoException();
        }
    }

    TokenResponse entrar(LoginRequest dados) {
        var usuario = usuarios.findByEmail(dados.email());
        // Confere uma senha mesmo sem usuário: sem isso, a resposta mais rápida revelaria que o e-mail não existe
        String hash = usuario.map(Usuario::getSenhaHash).orElse(hashDeComparacao);
        boolean senhaCorreta = senhas.matches(dados.senha(), hash);
        if (usuario.isEmpty() || !senhaCorreta) {
            throw new CredenciaisInvalidasException();
        }
        return tokens.emitir(usuario.get().getId());
    }
}
