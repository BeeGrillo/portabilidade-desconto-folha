package com.cielo.portabilidade.api.dto;

import jakarta.validation.constraints.NotBlank;

public record AuthorizationSearchRequest(
        @NotBlank String beneficiarioId,
        @NotBlank String convenioId
) {
}
