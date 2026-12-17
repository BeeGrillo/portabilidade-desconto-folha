package com.cielo.portabilidade.service;

import com.cielo.portabilidade.api.dto.AgendaParcelaResponse;
import com.cielo.portabilidade.api.dto.SolicitacaoStatusLookupRequest;
import com.cielo.portabilidade.entity.StatusParcela;
import com.cielo.portabilidade.entity.StatusSolicitacaoPortabilidade;
import com.cielo.portabilidade.repository.SolicitacaoPortabilidadeRepository;
import com.cielo.portabilidade.repository.SolicitacaoStatusSnapshot;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;

class SolicitacaoStatusProcessorTest {

    private static final UUID SOLICITACAO_ID =
            UUID.fromString("7b6fc28e-313a-45d7-b67a-38f5bfc9df04");
    private static final UUID BENEFICIARIO_ID =
            UUID.fromString("48f89b17-e670-4db4-b0cc-a0e16f18cc74");
    private static final String CONVENIO_ID = "conv_bradesco_01";
    private static final Instant DATA_SOLICITACAO = Instant.parse("2026-01-10T12:00:00Z");

    private final SolicitacaoPortabilidadeRepository solicitacaoRepository =
            mock(SolicitacaoPortabilidadeRepository.class);
    private final AuthorizationMockClient mockClient = mock(AuthorizationMockClient.class);
    private final AgendaService agendaService = mock(AgendaService.class);
    private final SolicitacaoStatusPersistenceService persistenceService =
            mock(SolicitacaoStatusPersistenceService.class);
    private final SolicitacaoStatusProcessor processor = new SolicitacaoStatusProcessor(
            solicitacaoRepository,
            mockClient,
            agendaService,
            persistenceService
    );

    @BeforeEach
    void setUp() {
        when(solicitacaoRepository.findPendingStatusSnapshotById(
                SOLICITACAO_ID,
                StatusSolicitacaoPortabilidade.PENDENTE
        )).thenReturn(Optional.of(new SolicitacaoStatusSnapshot(
                SOLICITACAO_ID,
                DATA_SOLICITACAO,
                BENEFICIARIO_ID,
                CONVENIO_ID
        )));
    }

    @Test
    void keepsPendingSolicitationUnchanged() throws Exception {
        mockStatus("""
                {"solicitacaoId":"%s","status":"PENDENTE","motivoRejeicao":null}
                """.formatted(SOLICITACAO_ID));

        processor.processar(SOLICITACAO_ID);

        verify(persistenceService, never()).aplicarResultado(any(), any(), any(), any());
        verify(agendaService, never()).getAgenda(any(), any());
    }

    @Test
    void fetchesStatusAndAgendaBeforePersistingConfirmedSolicitation() throws Exception {
        mockStatus("""
                {"solicitacaoId":"%s","status":"CONFIRMADA"}
                """.formatted(SOLICITACAO_ID));
        List<AgendaParcelaResponse> agenda = List.of(new AgendaParcelaResponse(
                UUID.fromString("f4915038-4a63-4a6e-9ef7-04bd4a8f3da1"),
                CONVENIO_ID,
                new BigDecimal("125.50"),
                LocalDate.parse("2027-01-10"),
                StatusParcela.ABERTA
        ));
        when(agendaService.getAgenda(BENEFICIARIO_ID.toString(), CONVENIO_ID))
                .thenReturn(agenda);

        processor.processar(SOLICITACAO_ID);

        var calls = inOrder(mockClient, agendaService, persistenceService);
        calls.verify(mockClient).postSignedJson(
                eq("/solicitacoes/status"),
                any(SolicitacaoStatusLookupRequest.class),
                eq(200)
        );
        calls.verify(agendaService).getAgenda(BENEFICIARIO_ID.toString(), CONVENIO_ID);
        calls.verify(persistenceService).aplicarResultado(
                SOLICITACAO_ID,
                StatusSolicitacaoPortabilidade.CONFIRMADA,
                null,
                agenda
        );
    }

    @Test
    void persistsOnlyInstallmentsSelectedForTheOperation() throws Exception {
        UUID selectedParcelaId =
                UUID.fromString("f4915038-4a63-4a6e-9ef7-04bd4a8f3da1");
        UUID otherParcelaId =
                UUID.fromString("95ce91c7-b34d-46c8-9f4b-5ed1bab2c12f");
        mockStatus("""
                {"solicitacaoId":"%s","status":"CONFIRMADA"}
                """.formatted(SOLICITACAO_ID));
        when(solicitacaoRepository.findSelectedParcelaIdsBySolicitacaoId(SOLICITACAO_ID))
                .thenReturn(List.of(selectedParcelaId));
        List<AgendaParcelaResponse> agenda = List.of(
                new AgendaParcelaResponse(
                        selectedParcelaId,
                        CONVENIO_ID,
                        new BigDecimal("125.50"),
                        LocalDate.parse("2027-01-10"),
                        StatusParcela.ABERTA
                ),
                new AgendaParcelaResponse(
                        otherParcelaId,
                        CONVENIO_ID,
                        new BigDecimal("125.50"),
                        LocalDate.parse("2027-02-10"),
                        StatusParcela.ABERTA
                )
        );
        when(agendaService.getAgenda(BENEFICIARIO_ID.toString(), CONVENIO_ID))
                .thenReturn(agenda);

        processor.processar(SOLICITACAO_ID);

        verify(persistenceService).aplicarResultado(
                SOLICITACAO_ID,
                StatusSolicitacaoPortabilidade.CONFIRMADA,
                null,
                List.of(agenda.getFirst())
        );
    }

    @Test
    void sendsRejectionToPersistenceWithoutFetchingAgenda() throws Exception {
        mockStatus("""
                {"solicitacaoId":"%s","status":"REJEITADA",
                 "motivoRejeicao":"Pendência de documentos"}
                """.formatted(SOLICITACAO_ID));

        processor.processar(SOLICITACAO_ID);

        verify(persistenceService).aplicarResultado(
                SOLICITACAO_ID,
                StatusSolicitacaoPortabilidade.REJEITADA,
                "Pendência de documentos",
                List.of()
        );
        verify(agendaService, never()).getAgenda(any(), any());
    }

    @Test
    void skipsMockCallsWhenSolicitationIsNotPending() {
        when(solicitacaoRepository.findPendingStatusSnapshotById(
                SOLICITACAO_ID,
                StatusSolicitacaoPortabilidade.PENDENTE
        )).thenReturn(Optional.empty());

        processor.processar(SOLICITACAO_ID);

        verify(mockClient, never()).postSignedJson(any(), any(), anyInt());
        verify(persistenceService, never()).aplicarResultado(any(), any(), any(), any());
    }

    private void mockStatus(String json) throws Exception {
        when(mockClient.postSignedJson(
                eq("/solicitacoes/status"),
                any(SolicitacaoStatusLookupRequest.class),
                eq(200)
        )).thenReturn(new AuthorizationMockClient.SignedJsonResponse(
                json.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                new ObjectMapper().readTree(json)
        ));
    }
}
