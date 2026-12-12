package com.dominio.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record SettingsPutRequest(
        @NotNull Boolean open,
        @NotNull @PositiveOrZero Long stock,
        @NotNull @Positive Long priceCentsPerThousand,
        @NotNull @Positive Integer minQuantity,
        @NotBlank @Size(max = 500) String closedMessage) {
}
