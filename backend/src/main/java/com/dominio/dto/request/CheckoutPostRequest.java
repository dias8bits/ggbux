package com.dominio.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CheckoutPostRequest(
        @NotNull(message = "informe a quantidade")
        @Positive(message = "a quantidade deve ser maior que zero")
        Integer quantity,

        @NotBlank(message = "informe o e-mail")
        @Email(message = "e-mail inválido")
        @Size(max = 254, message = "e-mail muito longo")
        String email,

        @NotBlank(message = "informe o usuário do Discord")
        @Pattern(regexp = "^(?!.*\\.\\.)[A-Za-z0-9_.]{2,32}$", message = "usuário do Discord inválido")
        String discord,

        @NotBlank(message = "informe o nick no jogo")
        @Pattern(regexp = "^[\\p{L}\\p{N}_\\-. ]{2,32}$", message = "nick inválido")
        String gameNick) {
}
