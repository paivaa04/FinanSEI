package com.finansei.auth;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** A mensagem é a mesma para senha errada e e-mail inexistente, para não revelar quem tem conta. */
class CredenciaisInvalidasException extends ResponseStatusException {

    CredenciaisInvalidasException() {
        super(HttpStatus.UNAUTHORIZED, "E-mail ou senha incorretos.");
    }
}
