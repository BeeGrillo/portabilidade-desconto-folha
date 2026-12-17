package com.cielo.portabilidade.api.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record SolicitacaoCreateRequest(
        @NotNull UUID beneficiarioId,
        @NotNull UUID convenioId
) {
}
