package com.finansei.auth;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class InvalidCredentialsException extends ResponseStatusException {

    // mesma mensagem nos dois casos pra não revelar quem tem conta
    InvalidCredentialsException() {
        super(HttpStatus.UNAUTHORIZED, "E-mail ou senha incorretos.");
    }
}
