package com.cielo.portabilidade.api.dto;

import jakarta.validation.constraints.NotBlank;

public record ContaRecebimentoRequest(
        @NotBlank String banco,
        @NotBlank String agencia,
        @NotBlank String conta
) {
}
