package com.cielo.portabilidade.api.dto;

import com.cielo.portabilidade.entity.StatusParcela;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record AgendaParcelaResponse(
        UUID parcelaId,
        String convenioId,
        BigDecimal valor,
        LocalDate dataDesconto,
        StatusParcela status
) {
}
