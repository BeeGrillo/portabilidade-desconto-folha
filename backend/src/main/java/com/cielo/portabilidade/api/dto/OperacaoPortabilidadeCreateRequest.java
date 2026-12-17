package com.cielo.portabilidade.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record OperacaoPortabilidadeCreateRequest(
        @NotNull UUID beneficiarioId,
        @NotEmpty List<@NotNull UUID> parcelas,
        @NotBlank String credorCessionario,
        @NotNull @Valid ContaRecebimentoRequest contaRecebimento,
        @NotBlank String assinatura
) {
}
