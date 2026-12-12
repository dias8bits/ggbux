package com.dominio.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordPutRequest(
        @NotBlank(message = "informe a senha atual")
        @Size(max = 200)
        String currentPassword,

        @NotBlank(message = "informe a nova senha")
        @Size(min = 12, max = 64, message = "a nova senha deve ter entre 12 e 64 caracteres")
        String newPassword) {
}
