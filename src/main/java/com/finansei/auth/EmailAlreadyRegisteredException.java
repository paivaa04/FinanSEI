package com.finansei.auth;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class EmailAlreadyRegisteredException extends ResponseStatusException {

    EmailAlreadyRegisteredException() {
        super(HttpStatus.CONFLICT, "Este e-mail já está cadastrado.");
    }
}
