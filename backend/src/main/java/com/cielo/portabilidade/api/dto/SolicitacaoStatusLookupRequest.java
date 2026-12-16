package com.cielo.portabilidade.api.dto;

import java.time.Instant;
import java.util.UUID;

public record SolicitacaoStatusLookupRequest(UUID solicitacaoId, Instant dataSolicitacao) {
}
