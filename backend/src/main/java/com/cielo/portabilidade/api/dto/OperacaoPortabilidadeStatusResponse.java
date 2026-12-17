package com.cielo.portabilidade.api.dto;

import com.cielo.portabilidade.entity.StatusSolicitacaoPortabilidade;

public record OperacaoPortabilidadeStatusResponse(
        StatusSolicitacaoPortabilidade status,
        String motivoRejeicao
) {
}
