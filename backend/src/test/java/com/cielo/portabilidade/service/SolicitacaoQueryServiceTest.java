package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.SolicitacaoResponse;
import com.cielo.portabilidade.entity.Beneficiario;
import com.cielo.portabilidade.entity.SolicitacaoPortabilidade;
import com.cielo.portabilidade.entity.StatusSolicitacaoPortabilidade;
import com.cielo.portabilidade.repository.SolicitacaoPortabilidadeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SolicitacaoQueryServiceTest {

    @Test
    void mapsTheFiveMostRecentlyUpdatedSolicitationsToDashboardResponses() {
        UUID beneficiarioId = UUID.fromString("48f89b17-e670-4db4-b0cc-a0e16f18cc74");
        SolicitacaoPortabilidade solicitacao = new SolicitacaoPortabilidade(
                "PRT-123",
                new Beneficiario(beneficiarioId, "Teste"),
                "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",
                StatusSolicitacaoPortabilidade.CONFIRMADA
        );
        Instant dataSolicitacao = Instant.parse("2026-12-10T12:00:00Z");
        Instant dataAtualizacao = Instant.parse("2026-12-15T12:00:00Z");
        ReflectionTestUtils.setField(solicitacao, "dataSolicitacao", dataSolicitacao);
        ReflectionTestUtils.setField(solicitacao, "dataAtualizacao", dataAtualizacao);

        SolicitacaoPortabilidadeRepository repository =
                mock(SolicitacaoPortabilidadeRepository.class);
        when(repository.findTop5ByOrderByDataAtualizacaoDescIdAsc())
                .thenReturn(List.of(solicitacao));
        SolicitacaoQueryService service = new SolicitacaoQueryService(repository);

        List<SolicitacaoResponse> results = service.getSolicitacoesRecentes();

        assertEquals(1, results.size());
        assertEquals(
                new SolicitacaoResponse(
                        "PRT-123",
                        beneficiarioId,
                        "Teste",
                        UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"),
                        dataSolicitacao,
                        dataAtualizacao,
                        StatusSolicitacaoPortabilidade.CONFIRMADA,
                        null
                ),
                results.getFirst()
        );
        verify(repository).findTop5ByOrderByDataAtualizacaoDescIdAsc();
    }

    @Test
    void looksUpSolicitationByProtocol() {
        UUID beneficiarioId = UUID.fromString("48f89b17-e670-4db4-b0cc-a0e16f18cc74");
        SolicitacaoPortabilidade solicitacao = new SolicitacaoPortabilidade(
                "PRT-123",
                new Beneficiario(beneficiarioId, "Teste"),
                "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",
                StatusSolicitacaoPortabilidade.REJEITADA
        );
        solicitacao.setMotivoRejeicao("Pendência de documentos");
        Instant dataSolicitacao = Instant.parse("2026-12-10T12:00:00Z");
        Instant dataAtualizacao = Instant.parse("2026-12-15T12:00:00Z");
        ReflectionTestUtils.setField(solicitacao, "dataSolicitacao", dataSolicitacao);
        ReflectionTestUtils.setField(solicitacao, "dataAtualizacao", dataAtualizacao);

        SolicitacaoPortabilidadeRepository repository =
                mock(SolicitacaoPortabilidadeRepository.class);
        when(repository.findByProtocolo("PRT-123")).thenReturn(Optional.of(solicitacao));
        SolicitacaoQueryService service = new SolicitacaoQueryService(repository);

        SolicitacaoResponse result = service.getSolicitacaoPorProtocolo("PRT-123");

        assertEquals(
                new SolicitacaoResponse(
                        "PRT-123",
                        beneficiarioId,
                        "Teste",
                        UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"),
                        dataSolicitacao,
                        dataAtualizacao,
                        StatusSolicitacaoPortabilidade.REJEITADA,
                        "Pendência de documentos"
                ),
                result
        );
        verify(repository).findByProtocolo("PRT-123");
    }

    @Test
    void throwsNotFoundForUnknownProtocol() {
        SolicitacaoPortabilidadeRepository repository =
                mock(SolicitacaoPortabilidadeRepository.class);
        when(repository.findByProtocolo("missing")).thenReturn(Optional.empty());
        SolicitacaoQueryService service = new SolicitacaoQueryService(repository);

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.getSolicitacaoPorProtocolo("missing")
        );
    }
}
