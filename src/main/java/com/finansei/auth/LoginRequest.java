package com.finansei.auth;

import jakarta.validation.constraints.NotBlank;

record LoginRequest(
        @NotBlank(message = "Informe o e-mail.")
        @jakarta.validation.constraints.Email(message = "Informe um e-mail válido.")
        String email,

        @NotBlank(message = "Informe a senha.")
        String senha) {

    LoginRequest {
        email = Email.normalizar(email);
    }

    @Override
    public String toString() {
        return "LoginRequest[email=" + email + "]"; // sem a senha, para ela não parar em logs
    }
}
