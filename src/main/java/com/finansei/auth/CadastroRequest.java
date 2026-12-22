package com.finansei.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

record CadastroRequest(
        @NotBlank(message = "Informe o nome.")
        @Size(max = 100, message = "O nome pode ter no máximo 100 caracteres.")
        @Pattern(regexp = "\\P{Cntrl}*", message = "O nome tem caracteres inválidos.")
        String nome,

        @NotBlank(message = "Informe o e-mail.")
        @Size(max = 254, message = "O e-mail pode ter no máximo 254 caracteres.")
        @jakarta.validation.constraints.Email(message = "Informe um e-mail válido.")
        String email,

        @NotNull(message = "Informe a senha.")
        @Size(min = 8, message = "A senha precisa ter pelo menos 8 caracteres.")
        @MaximoDeBytes(value = 72, message = "A senha é longa demais (máximo de 72 bytes).")
        String senha) {

    CadastroRequest {
        email = Email.normalizar(email);
    }

    @Override
    public String toString() {
        return "CadastroRequest[email=" + email + "]"; // sem a senha, para ela não parar em logs
    }
}
