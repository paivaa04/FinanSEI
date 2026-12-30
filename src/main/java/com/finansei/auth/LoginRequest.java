package com.finansei.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

record LoginRequest(
        @NotBlank(message = "Informe o e-mail.")
        @Email(message = "Informe um e-mail válido.")
        String email,

        @NotBlank(message = "Informe a senha.")
        String password) {

    LoginRequest {
        email = EmailNormalizer.normalize(email);
    }

    // deixa a senha fora dos logs
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + "]";
    }
}
