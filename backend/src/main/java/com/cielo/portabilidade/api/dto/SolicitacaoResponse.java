package com.cielo.portabilidade.api.dto;

import com.cielo.portabilidade.entity.StatusSolicitacaoPortabilidade;

import java.time.Instant;
import java.util.UUID;

public record SolicitacaoResponse(
        String protocolo,
        UUID beneficiarioId,
        String nomeBeneficiario,
        UUID convenioId,
        Instant dataSolicitacao,
        Instant dataAtualizacao,
        StatusSolicitacaoPortabilidade status,
        String motivoRejeicao
) {
}
