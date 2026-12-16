package com.cielo.portabilidade.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record PortabilityAuthorizationRequest(
        @NotNull UUID beneficiarioId,
        @NotBlank String convenioId
) {
}
