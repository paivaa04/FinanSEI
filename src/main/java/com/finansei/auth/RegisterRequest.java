package com.finansei.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

record RegisterRequest(
        @NotBlank(message = "Informe o nome.")
        @Size(max = 100, message = "O nome pode ter no máximo 100 caracteres.")
        @Pattern(regexp = "\\P{Cntrl}*", message = "O nome tem caracteres inválidos.")
        String name,

        @NotBlank(message = "Informe o e-mail.")
        @Size(max = 254, message = "O e-mail pode ter no máximo 254 caracteres.")
        @Email(message = "Informe um e-mail válido.")
        String email,

        // 72 bytes é o limite do BCrypt
        @NotNull(message = "Informe a senha.")
        @Size(min = 8, message = "A senha precisa ter pelo menos 8 caracteres.")
        @MaxBytes(value = 72, message = "A senha é longa demais (máximo de 72 bytes).")
        String password) {

    RegisterRequest {
        email = EmailNormalizer.normalize(email);
    }

    // deixa a senha fora dos logs
    @Override
    public String toString() {
        return "RegisterRequest[email=" + email + "]";
    }
}
