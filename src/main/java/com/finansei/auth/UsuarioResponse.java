package com.finansei.auth;

import java.time.Instant;

record UsuarioResponse(Long id, String nome, String email, Instant criadoEm) {

    static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getCriadoEm());
    }
}
