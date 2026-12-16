package com.cielo.portabilidade.repository;

import java.time.Instant;
import java.util.UUID;

public record SolicitacaoStatusSnapshot(
        UUID solicitacaoId,
        Instant dataSolicitacao,
        UUID beneficiarioId,
        String convenioId
) {
}
